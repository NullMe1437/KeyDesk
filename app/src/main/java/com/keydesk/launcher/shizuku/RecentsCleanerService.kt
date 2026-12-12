package com.keydesk.launcher.shizuku

import android.annotation.SuppressLint
import android.content.Context
import androidx.annotation.Keep
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

@Keep
class RecentsCleanerService : IRecentsCleanerService.Stub {

    @Keep
    constructor() : super()

    @Keep
    constructor(@Suppress("UNUSED_PARAMETER") context: Context) : super()

    override fun destroy() {
        exitProcess(0)
    }

    override fun clearRecents(protectedPackages: Array<String>?): String {
        return try {
            val dumpOutput = runCommand("dumpsys", "activity", "recents")
                ?: return "ERR:dumpsys_failed"

            val tasks = RecentsParser.parseDumpsys(dumpOutput)
            val protectedSet = protectedPackages?.toSet().orEmpty()
            val candidates = RecentsParser.filterRemovableTasks(tasks, protectedSet)

            if (candidates.isEmpty()) {
                return "OK:0:0"
            }

            var removedCount = 0
            var lastError = ""
            for (task in candidates) {
                val r1 = removeTaskViaActivityTaskManager(task.taskId)
                val r2 = if (!r1.first) removeTaskViaActivityManager(task.taskId) else r1
                val r3 = if (!r2.first) removeTaskViaCmd(task.taskId) else r2
                val r4 = if (!r3.first) removeTaskViaAmStack(task.taskId) else r3
                if (r4.first) {
                    removedCount++
                } else if (r4.second.isNotBlank()) {
                    lastError = r4.second
                }
            }
            if (removedCount == 0) {
                "ERR:found_${candidates.size}_removed_0:${lastError.ifBlank { "no_detail" }}"
            } else {
                "OK:$removedCount:${candidates.size}"
            }
        } catch (t: Throwable) {
            "ERR:${t.javaClass.simpleName}:${t.message ?: "unknown"}"
        }
    }

    @SuppressLint("PrivateApi")
    private fun removeTaskViaActivityTaskManager(taskId: Int): Pair<Boolean, String> {
        return try {
            val atmClass = Class.forName("android.app.ActivityTaskManager")
            val getService = atmClass.getMethod("getService")
            val service = getService.invoke(null) ?: return false to "atm_null"
            val removeMethod = service.javaClass.getMethod("removeTask", Int::class.javaPrimitiveType)
            val ok = (removeMethod.invoke(service, taskId) as? Boolean) ?: true
            ok to if (ok) "" else "atm_false"
        } catch (t: Throwable) {
            false to "atm:${t.javaClass.simpleName}:${t.cause?.message ?: t.message}"
        }
    }

    @SuppressLint("PrivateApi")
    private fun removeTaskViaActivityManager(taskId: Int): Pair<Boolean, String> {
        return try {
            val amClass = Class.forName("android.app.ActivityManager")
            val getService = amClass.getMethod("getService")
            val service = getService.invoke(null) ?: return false to "am_null"
            val removeMethod = service.javaClass.getMethod("removeTask", Int::class.javaPrimitiveType)
            val ok = (removeMethod.invoke(service, taskId) as? Boolean) ?: true
            ok to if (ok) "" else "am_false"
        } catch (t: Throwable) {
            false to "am:${t.javaClass.simpleName}:${t.cause?.message ?: t.message}"
        }
    }

    private fun removeTaskViaCmd(taskId: Int): Pair<Boolean, String> {
        return runShellRemove("cmd", "activity", "task", "remove", taskId.toString())
    }

    private fun removeTaskViaAmStack(taskId: Int): Pair<Boolean, String> {
        return runShellRemove("am", "stack", "remove", taskId.toString())
    }

    private fun runShellRemove(vararg command: String): Pair<Boolean, String> {
        val process = runCatching {
            ProcessBuilder(*command)
                .redirectErrorStream(true)
                .start()
        }.getOrElse { return false to "start:${it.message}" }

        return try {
            val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
            val finished = process.waitFor(2, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                false to "timeout"
            } else if (process.exitValue() == 0) {
                true to ""
            } else {
                false to "exit_${process.exitValue()}:$output"
            }
        } catch (t: Throwable) {
            false to "shell:${t.message}"
        }
    }

    private fun runCommand(vararg command: String): String? {
        val process = runCatching {
            ProcessBuilder(*command)
                .redirectErrorStream(true)
                .start()
        }.getOrNull() ?: return null

        return runCatching {
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val finished = process.waitFor(3, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                null
            } else {
                output
            }
        }.getOrNull()
    }
}
