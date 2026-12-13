package com.keydesk.launcher.ui.theme

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.keydesk.launcher.R
import com.keydesk.launcher.data.CustomFontManager
import com.keydesk.launcher.data.KeyFontId

data class KeyFontOption(
    val id: KeyFontId,
    @StringRes val labelRes: Int,
    val previewSample: String,
    val family: FontFamily
)

object KeyFontRegistry {
    val options: List<KeyFontOption> by lazy {
        listOf(
            KeyFontOption(KeyFontId.SYSTEM_SANS, R.string.font_system_sans, "Abc 12", FontFamily.SansSerif),
            KeyFontOption(KeyFontId.SYSTEM_MONO, R.string.font_system_mono, "Abc 12", FontFamily.Monospace),
            KeyFontOption(KeyFontId.SYSTEM_SERIF, R.string.font_system_serif, "Abc 12", FontFamily.Serif),
            KeyFontOption(KeyFontId.JETBRAINS_MONO, R.string.font_jetbrains, "Abc 12", FontFamily(Font(R.font.font_jetbrains_mono))),
            KeyFontOption(KeyFontId.ORBITRON, R.string.font_orbitron, "ABC 12", FontFamily(Font(R.font.font_orbitron))),
            KeyFontOption(KeyFontId.AUDIOWIDE, R.string.font_audiowide, "ABC 12", FontFamily(Font(R.font.font_audiowide))),
            KeyFontOption(KeyFontId.CINZEL, R.string.font_cinzel, "ABC 12", FontFamily(Font(R.font.font_cinzel))),
            KeyFontOption(KeyFontId.FREDOKA, R.string.font_fredoka, "Abc 12", FontFamily(Font(R.font.font_fredoka))),
            KeyFontOption(KeyFontId.DANCING_SCRIPT, R.string.font_dancing_script, "Abc 12", FontFamily(Font(R.font.font_dancing_script))),
            KeyFontOption(KeyFontId.PACIFICO, R.string.font_pacifico, "Abc 12", FontFamily(Font(R.font.font_pacifico))),
            KeyFontOption(KeyFontId.GREAT_VIBES, R.string.font_great_vibes, "Abc 12", FontFamily(Font(R.font.font_great_vibes))),
            KeyFontOption(KeyFontId.UNIFRAKTUR, R.string.font_unifraktur, "Abc 12", FontFamily(Font(R.font.font_unifraktur))),
            KeyFontOption(KeyFontId.SILKSCREEN, R.string.font_silkscreen, "ABC 12", FontFamily(Font(R.font.font_silkscreen)))
        )
    }

    private val byId: Map<KeyFontId, FontFamily> by lazy {
        options.associate { it.id to it.family }
    }

    @Volatile
    private var cachedRevision: Long = -1L

    @Volatile
    private var cachedCustomFamily: FontFamily? = null

    fun resolve(id: KeyFontId): FontFamily {
        return byId[id] ?: FontFamily.SansSerif
    }

    fun resolve(context: Context, id: KeyFontId, customFontRevision: Long = 0L): FontFamily {
        if (id != KeyFontId.CUSTOM_LOCAL) {
            return resolve(id)
        }
        return loadCustomFontFamily(context, customFontRevision) ?: FontFamily.SansSerif
    }

    fun loadCustomFontFamily(context: Context, revision: Long): FontFamily? {
        if (cachedRevision == revision && cachedCustomFamily != null) {
            return cachedCustomFamily
        }
        val file = CustomFontManager.getCustomFontFile(context) ?: return null
        val loaded = runCatching {
            FontFamily(
                Font(file = file, weight = FontWeight.Normal),
                Font(file = file, weight = FontWeight.Medium),
                Font(file = file, weight = FontWeight.SemiBold)
            )
        }.getOrNull()
        if (loaded != null) {
            cachedRevision = revision
            cachedCustomFamily = loaded
        }
        return loaded
    }
}
