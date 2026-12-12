package com.keydesk.launcher.ui.theme

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.keydesk.launcher.data.ColorToneMode
import com.keydesk.launcher.data.KeyboardAppearanceConfig

data class ResolvedKeyPalette(
    val isDarkText: Boolean,
    val textColor: Color,
    val secondaryTextColor: Color,
    val shadowColor: Color,
    val keyBgColor: Color,
    val keyPressedBgColor: Color,
    val keyBorderColor: Color,
    val accentColor: Color,
    val dangerColor: Color,
    val pillBgColor: Color,
    val pillTextColor: Color
)

@Composable
fun rememberWallpaperPalette(config: KeyboardAppearanceConfig): ResolvedKeyPalette {
    val context = LocalContext.current
    var wallpaperColors by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                runCatching {
                    WallpaperManager.getInstance(context)
                        .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                }.getOrNull()
            } else {
                null
            }
        )
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        DisposableEffect(context) {
            val wm = WallpaperManager.getInstance(context)
            val handler = Handler(Looper.getMainLooper())
            val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
                if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                    wallpaperColors = colors
                }
            }
            runCatching { wm.addOnColorsChangedListener(listener, handler) }
            onDispose {
                runCatching { wm.removeOnColorsChangedListener(listener) }
            }
        }
    }

    return remember(config, wallpaperColors) {
        resolvePalette(config, wallpaperColors)
    }
}

private fun resolvePalette(
    config: KeyboardAppearanceConfig,
    wallpaperColors: WallpaperColors?
): ResolvedKeyPalette {
    val supportsDarkText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && wallpaperColors != null) {
        (wallpaperColors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
    } else {
        false
    }

    val isDarkText = when (config.colorToneMode) {
        ColorToneMode.AUTO_WALLPAPER -> supportsDarkText
        ColorToneMode.LIGHT_TEXT -> false
        ColorToneMode.DARK_TEXT -> true
    }

    val rawPrimary = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && wallpaperColors != null) {
        Color(wallpaperColors.primaryColor.toArgb())
    } else {
        null
    }

    val accentColor = if (isDarkText) {
        if (rawPrimary != null && rawPrimary.luminance() < 0.45f) {
            rawPrimary.copy(alpha = 0.92f)
        } else {
            Color(0xFF047857)
        }
    } else {
        if (rawPrimary != null && rawPrimary.luminance() > 0.35f) {
            rawPrimary.copy(alpha = 0.95f)
        } else {
            Color(0xFF6EE7B7)
        }
    }

    return if (isDarkText) {
        ResolvedKeyPalette(
            isDarkText = true,
            textColor = Color(0xFF0F172A).copy(alpha = config.keyTextAlpha),
            secondaryTextColor = Color(0xFF334155).copy(alpha = (config.keyTextAlpha * 0.85f).coerceIn(0.15f, 1f)),
            shadowColor = Color.White.copy(alpha = 0.72f),
            keyBgColor = Color.White.copy(alpha = config.keyBgAlpha),
            keyPressedBgColor = Color(0xFF0F172A).copy(alpha = 0.16f),
            keyBorderColor = Color(0xFF0F172A).copy(alpha = config.keyBorderAlpha),
            accentColor = accentColor,
            dangerColor = Color(0xFFDC2626),
            pillBgColor = Color(0xF0FFFFFF),
            pillTextColor = Color(0xFF0F172A)
        )
    } else {
        ResolvedKeyPalette(
            isDarkText = false,
            textColor = Color(0xFFF8FAFC).copy(alpha = config.keyTextAlpha),
            secondaryTextColor = Color(0xFFE2E8F0).copy(alpha = (config.keyTextAlpha * 0.85f).coerceIn(0.15f, 1f)),
            shadowColor = Color.Black.copy(alpha = 0.78f),
            keyBgColor = Color.Black.copy(alpha = config.keyBgAlpha),
            keyPressedBgColor = Color.White.copy(alpha = 0.22f),
            keyBorderColor = Color.White.copy(alpha = config.keyBorderAlpha),
            accentColor = accentColor,
            dangerColor = Color(0xFFF87171),
            pillBgColor = Color(0xCC0F172A),
            pillTextColor = Color(0xFFF8FAFC)
        )
    }
}
