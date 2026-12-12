package com.keydesk.launcher.shizuku

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentsParserTest {

    private val sampleDumpsys = """
        ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)
          * Recent #0: Task{a1b2c3d #412 type=standard A=10256:com.tencent.mm U=0 visible=false sz=1}
            userId=0 effectiveUid=u0a256
            realActivity=com.tencent.mm/.ui.LauncherUI
          * Recent #1: Task{e5f6a7b #413 type=standard A=99910256:com.tencent.mm U=999 visible=false sz=1}
            userId=999 effectiveUid=u999a256
            realActivity=com.tencent.mm/.ui.LauncherUI
          * Recent #2: Task{9988776 #414 type=standard A=10311:com.ss.android.ugc.aweme U=0 visible=false sz=1}
            realActivity=com.ss.android.ugc.aweme/.splash.SplashActivity
          * Recent #3: Task{1122334 #1 type=home I=com.keydesk.launcher/.ui.home.HomeActivity U=0 visible=true sz=1}
          * Recent #4: Task{4455667 #2 type=recents A=com.android.systemui U=0 sz=1}
          * Recent #5: Task{7788990 #415 type=standard A=10400:moe.shizuku.privileged.api U=0 sz=1}
          * Recent #6: Task{8899001 #416 type=standard A=10401:com.example.homesnap U=0 sz=1}
    """.trimIndent()

    @Test
    fun parsesPrimaryClonedHomeAndSystemTasks() {
        val tasks = RecentsParser.parseDumpsys(sampleDumpsys)
        assertEquals(7, tasks.size)

        assertEquals(412, tasks[0].taskId)
        assertEquals("com.tencent.mm", tasks[0].packageName)
        assertEquals(0, tasks[0].userId)

        assertEquals(413, tasks[1].taskId)
        assertEquals("com.tencent.mm", tasks[1].packageName)
        assertEquals(999, tasks[1].userId)

        assertEquals("home", tasks[3].taskType)
        assertEquals("recents", tasks[4].taskType)
    }

    @Test
    fun filterRespectsHomeSystemCoreAndUserWhitelist() {
        val tasks = RecentsParser.parseDumpsys(sampleDumpsys)
        val filtered = RecentsParser.filterRemovableTasks(
            tasks = tasks,
            protectedPackages = setOf("com.keydesk.launcher", "com.tencent.mm")
        )

        assertEquals(1, filtered.size)
        assertEquals(414, filtered[0].taskId)
        assertEquals("com.ss.android.ugc.aweme", filtered[0].packageName)
    }
}
