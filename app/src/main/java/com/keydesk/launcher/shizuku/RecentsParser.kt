package com.keydesk.launcher.shizuku

data class RecentTaskEntry(
    val taskId: Int,
    val packageName: String,
    val taskType: String,
    val userId: Int
)

object RecentsParser {
    private val TASK_HEADER_REGEX = Regex("""(?:Task|TaskRecord)\{[^}]*?#(\d+)([^}]*)\}""")
    private val TYPE_REGEX = Regex("""\btype=([a-zA-Z0-9_-]+)""")
    private val AFFINITY_REGEX = Regex("""\bA=(?:\d+:)?([a-zA-Z0-9._]+)""")
    private val INTENT_PKG_REGEX = Regex("""\bI=([a-zA-Z0-9._]+)/""")
    private val USER_SHORT_REGEX = Regex("""\bU=(\d+)""")
    private val USER_LONG_REGEX = Regex("""\buserId=(\d+)""")
    private val REAL_ACTIVITY_REGEX = Regex("""\brealActivity=([a-zA-Z0-9._]+)/""")
    private val BASE_ACTIVITY_REGEX = Regex("""\bbaseActivity=\{?([a-zA-Z0-9._]+)/""")
    private val CMP_ACTIVITY_REGEX = Regex("""\bcmp=([a-zA-Z0-9._]+)/""")

    private val NON_REMOVABLE_TYPES = setOf("home", "recents", "assistant", "dream")
    private val HARD_PROTECTED_SUBSTRINGS = listOf(
        "shizuku",
        "homesnap",
        "systemui",
        "inputmethod",
        "wallpaper"
    )

    fun parseDumpsys(dumpOutput: String): List<RecentTaskEntry> {
        val entries = mutableListOf<RecentTaskEntry>()
        var currentTaskId: Int? = null
        var currentPkg = ""
        var currentType = "standard"
        var currentUserId = 0

        fun flushCurrent() {
            val id = currentTaskId ?: return
            if (currentPkg.isNotBlank()) {
                entries.add(
                    RecentTaskEntry(
                        taskId = id,
                        packageName = currentPkg,
                        taskType = currentType,
                        userId = currentUserId
                    )
                )
            }
            currentTaskId = null
            currentPkg = ""
            currentType = "standard"
            currentUserId = 0
        }

        for (rawLine in dumpOutput.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            val headerMatch = TASK_HEADER_REGEX.find(line)
            if (headerMatch != null && (line.startsWith("* Recent #") || line.startsWith("Task{") || line.startsWith("TaskRecord{"))) {
                flushCurrent()
                currentTaskId = headerMatch.groupValues[1].toIntOrNull()
                val body = headerMatch.groupValues[2]
                currentType = TYPE_REGEX.find(body)?.groupValues?.get(1)?.lowercase() ?: "standard"
                currentUserId = USER_SHORT_REGEX.find(body)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                currentPkg = AFFINITY_REGEX.find(body)?.groupValues?.get(1)
                    ?: INTENT_PKG_REGEX.find(body)?.groupValues?.get(1)
                    ?: ""
                continue
            }

            if (currentTaskId != null) {
                if (currentUserId == 0) {
                    USER_LONG_REGEX.find(line)?.groupValues?.get(1)?.toIntOrNull()?.let {
                        currentUserId = it
                    }
                }
                val activityPkg = REAL_ACTIVITY_REGEX.find(line)?.groupValues?.get(1)
                    ?: BASE_ACTIVITY_REGEX.find(line)?.groupValues?.get(1)
                    ?: CMP_ACTIVITY_REGEX.find(line)?.groupValues?.get(1)
                if (!activityPkg.isNullOrBlank()) {
                    currentPkg = activityPkg
                }
            }
        }
        flushCurrent()

        return entries.distinctBy { it.taskId }
    }

    fun filterRemovableTasks(
        tasks: List<RecentTaskEntry>,
        protectedPackages: Set<String>
    ): List<RecentTaskEntry> {
        val normalizedProtected = protectedPackages.map { it.trim().lowercase() }.toSet()
        return tasks.filter { task ->
            val typeLower = task.taskType.lowercase()
            val pkgLower = task.packageName.lowercase()
            if (typeLower in NON_REMOVABLE_TYPES) return@filter false
            if (pkgLower in normalizedProtected) return@filter false
            if (HARD_PROTECTED_SUBSTRINGS.any { sub -> pkgLower.contains(sub) }) return@filter false
            true
        }
    }
}
