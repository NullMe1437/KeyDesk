package com.keydesk.launcher.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.keydesk.launcher.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import kotlin.coroutines.resume

enum class ShizukuAvailability {
    NOT_INSTALLED,
    NOT_RUNNING,
    PERMISSION_REQUIRED,
    READY
}

sealed class ClearRecentsResult {
    data class Success(val removedCount: Int, val totalCandidates: Int) : ClearRecentsResult()
    data object ShizukuNotRunning : ClearRecentsResult()
    data object PermissionRequired : ClearRecentsResult()
    data class Failed(val reason: String) : ClearRecentsResult()
}

object ShizukuRecentsClient {
    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    private const val REQUEST_CODE_SHIZUKU = 1001

    private val CORE_PROTECTED_PACKAGES = setOf(
        SHIZUKU_PACKAGE,
        "com.android.systemui",
        "com.android.launcher",
        "com.oppo.launcher",
        "com.coloros.launcher",
        "com.oplus.launcher"
    )

    fun getAvailability(context: Context): ShizukuAvailability {
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!binderAlive) {
            val installed = runCatching {
                context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
                true
            }.getOrDefault(false)
            return if (installed) ShizukuAvailability.NOT_RUNNING else ShizukuAvailability.NOT_INSTALLED
        }

        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        return if (granted) {
            ShizukuAvailability.READY
        } else {
            ShizukuAvailability.PERMISSION_REQUIRED
        }
    }

    fun requestPermission(): Boolean {
        return runCatching {
            if (!Shizuku.pingBinder()) return false
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) return true
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            true
        }.getOrDefault(false)
    }

    suspend fun clearRecentsOnDemand(
        context: Context,
        userProtectedPackages: Collection<String>
    ): ClearRecentsResult {
        when (getAvailability(context)) {
            ShizukuAvailability.NOT_INSTALLED,
            ShizukuAvailability.NOT_RUNNING -> return ClearRecentsResult.ShizukuNotRunning

            ShizukuAvailability.PERMISSION_REQUIRED -> return ClearRecentsResult.PermissionRequired
            ShizukuAvailability.READY -> Unit
        }

        val args = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, RecentsCleanerService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("recents_cleaner")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)

        var activeConnection: ServiceConnection? = null
        return try {
            val boundPair = withTimeoutOrNull(4500L) {
                suspendCancellableCoroutine<Pair<IRecentsCleanerService, ServiceConnection>?> { cont ->
                    val conn = object : ServiceConnection {
                        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                            if (service == null) {
                                if (cont.isActive) cont.resume(null)
                                return
                            }
                            val iface = IRecentsCleanerService.Stub.asInterface(service)
                            if (cont.isActive) cont.resume(iface to this)
                        }

                        override fun onServiceDisconnected(name: ComponentName?) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                    activeConnection = conn
                    try {
                        Shizuku.bindUserService(args, conn)
                    } catch (_: Throwable) {
                        if (cont.isActive) cont.resume(null)
                    }
                    cont.invokeOnCancellation {
                        runCatching { Shizuku.unbindUserService(args, conn, true) }
                    }
                }
            } ?: return ClearRecentsResult.Failed("timeout")

            val (service, conn) = boundPair
            activeConnection = conn

            val allProtected = (CORE_PROTECTED_PACKAGES + context.packageName + userProtectedPackages)
                .toTypedArray()

            val response = withContext(Dispatchers.IO) {
                runCatching { service.clearRecents(allProtected) }.getOrNull()
            } ?: return ClearRecentsResult.Failed("exec_failed")

            parseServiceResponse(response)
        } catch (t: Throwable) {
            ClearRecentsResult.Failed(t.message ?: "unknown")
        } finally {
            activeConnection?.let { conn ->
                runCatching { Shizuku.unbindUserService(args, conn, true) }
            }
        }
    }

    private fun parseServiceResponse(response: String): ClearRecentsResult {
        if (response.startsWith("OK:")) {
            val parts = response.split(":")
            val removed = parts.getOrNull(1)?.toIntOrNull() ?: 0
            val total = parts.getOrNull(2)?.toIntOrNull() ?: removed
            return ClearRecentsResult.Success(removed, total)
        }
        val err = response.removePrefix("ERR:")
        return ClearRecentsResult.Failed(err.ifBlank { "unknown" })
    }
}
