package com.keydesk.launcher.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.keydesk.launcher.R
import com.keydesk.launcher.data.KeyFontId

data class KeyFontOption(
    val id: KeyFontId,
    val label: String,
    val category: String,
    val previewSample: String,
    val family: FontFamily
)

object KeyFontRegistry {
    val options: List<KeyFontOption> by lazy {
        listOf(
            KeyFontOption(KeyFontId.SYSTEM_SANS, "系统默认", "基础", "Abc 12", FontFamily.SansSerif),
            KeyFontOption(KeyFontId.SYSTEM_MONO, "系统等宽", "基础", "Abc 12", FontFamily.Monospace),
            KeyFontOption(KeyFontId.SYSTEM_SERIF, "系统衬线", "基础", "Abc 12", FontFamily.Serif),
            KeyFontOption(KeyFontId.JETBRAINS_MONO, "JetBrains", "科技", "Abc 12", FontFamily(Font(R.font.font_jetbrains_mono))),
            KeyFontOption(KeyFontId.ORBITRON, "科幻几何", "科技", "ABC 12", FontFamily(Font(R.font.font_orbitron))),
            KeyFontOption(KeyFontId.AUDIOWIDE, "赛博流线", "科技", "ABC 12", FontFamily(Font(R.font.font_audiowide))),
            KeyFontOption(KeyFontId.CINZEL, "古典罗马", "优雅", "ABC 12", FontFamily(Font(R.font.font_cinzel))),
            KeyFontOption(KeyFontId.FREDOKA, "圆润柔和", "优雅", "Abc 12", FontFamily(Font(R.font.font_fredoka))),
            KeyFontOption(KeyFontId.DANCING_SCRIPT, "灵动手写", "花体", "Abc 12", FontFamily(Font(R.font.font_dancing_script))),
            KeyFontOption(KeyFontId.PACIFICO, "复古笔刷", "花体", "Abc 12", FontFamily(Font(R.font.font_pacifico))),
            KeyFontOption(KeyFontId.GREAT_VIBES, "优雅花体", "花体", "Abc 12", FontFamily(Font(R.font.font_great_vibes))),
            KeyFontOption(KeyFontId.UNIFRAKTUR, "哥特黑体", "花体", "Abc 12", FontFamily(Font(R.font.font_unifraktur))),
            KeyFontOption(KeyFontId.SILKSCREEN, "复古像素", "像素", "ABC 12", FontFamily(Font(R.font.font_silkscreen)))
        )
    }

    private val byId: Map<KeyFontId, FontFamily> by lazy {
        options.associate { it.id to it.family }
    }

    fun resolve(id: KeyFontId): FontFamily {
        return byId[id] ?: FontFamily.SansSerif
    }
}
