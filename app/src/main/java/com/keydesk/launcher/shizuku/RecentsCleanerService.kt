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
            for (task in candidates) {
                val removed = removeTaskViaActivityTaskManager(task.taskId)
                    || removeTaskViaActivityManager(task.taskId)
                    || removeTaskViaCmd(task.taskId)
                if (removed) {
                    removedCount++
                }
            }
            "OK:$removedCount:${candidates.size}"
        } catch (t: Throwable) {
            "ERR:${t.javaClass.simpleName}:${t.message ?: "unknown"}"
        }
    }

    @SuppressLint("PrivateApi")
    private fun removeTaskViaActivityTaskManager(taskId: Int): Boolean {
        return runCatching {
            val atmClass = Class.forName("android.app.ActivityTaskManager")
            val getService = atmClass.getMethod("getService")
            val service = getService.invoke(null) ?: return false
            val removeMethod = service.javaClass.getMethod("removeTask", Int::class.javaPrimitiveType)
            (removeMethod.invoke(service, taskId) as? Boolean) ?: true
        }.getOrDefault(false)
    }

    @SuppressLint("PrivateApi")
    private fun removeTaskViaActivityManager(taskId: Int): Boolean {
        return runCatching {
            val amClass = Class.forName("android.app.ActivityManager")
            val getService = amClass.getMethod("getService")
            val service = getService.invoke(null) ?: return false
            val removeMethod = service.javaClass.getMethod("removeTask", Int::class.javaPrimitiveType)
            (removeMethod.invoke(service, taskId) as? Boolean) ?: true
        }.getOrDefault(false)
    }

    private fun removeTaskViaCmd(taskId: Int): Boolean {
        val process = runCatching {
            ProcessBuilder("cmd", "activity", "task", "remove", taskId.toString())
                .redirectErrorStream(true)
                .start()
        }.getOrNull() ?: return false

        return runCatching {
            val finished = process.waitFor(2, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                false
            } else {
                process.exitValue() == 0
            }
        }.getOrDefault(false)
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
