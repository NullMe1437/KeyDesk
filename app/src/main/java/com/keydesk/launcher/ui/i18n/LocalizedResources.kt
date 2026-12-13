package com.keydesk.launcher.ui.i18n

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.keydesk.launcher.R
import com.keydesk.launcher.data.AppLanguage
import com.keydesk.launcher.data.BindingTarget
import com.keydesk.launcher.data.FontImportErrorCode
import com.keydesk.launcher.data.InstalledAppItem
import com.keydesk.launcher.data.SystemActionId
import com.keydesk.launcher.domain.AppLanguageResolver
import com.keydesk.launcher.domain.UriErrorCode
import com.keydesk.launcher.domain.UriPresetId
import com.keydesk.launcher.domain.UriValidationResult
import com.keydesk.launcher.shizuku.ClearRecentsResult

val LocalLocalizedResources = staticCompositionLocalOf<Resources> {
    error("LocalLocalizedResources not provided")
}

object LocalizedResourcesFactory {
    fun create(context: Context, baseConfig: Configuration, language: AppLanguage): Resources {
        val sysLocale = baseConfig.locales[0]
        val targetLocale = AppLanguageResolver.resolveLocale(language, sysLocale)
        val overrideConfig = Configuration(baseConfig).apply {
            setLocale(targetLocale)
        }
        return context.createConfigurationContext(overrideConfig).resources
    }
}

@Composable
fun ProvideLocalizedResources(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val localizedResources = remember(context, baseConfig, language) {
        LocalizedResourcesFactory.create(context, baseConfig, language)
    }
    CompositionLocalProvider(LocalLocalizedResources provides localizedResources) {
        content()
    }
}

@Composable
@ReadOnlyComposable
fun str(@StringRes id: Int): String {
    return LocalLocalizedResources.current.getString(id)
}

@Composable
@ReadOnlyComposable
fun str(@StringRes id: Int, vararg formatArgs: Any): String {
    return LocalLocalizedResources.current.getString(id, *formatArgs)
}

fun SystemActionId.localizedTitle(res: Resources): String {
    return when (this) {
        SystemActionId.CLEAR_RECENTS -> res.getString(R.string.action_clear_recents)
        SystemActionId.OPEN_SETTINGS -> res.getString(R.string.action_open_settings)
    }
}

fun BindingTarget.localizedLabel(res: Resources): String {
    return when (this) {
        is BindingTarget.AppTarget -> if (
            isCloneProfile &&
            !cachedLabel.contains("分身") &&
            !cachedLabel.contains("双开") &&
            !cachedLabel.contains("Clone", ignoreCase = true) &&
            !cachedLabel.contains("クローン")
        ) {
            cachedLabel + res.getString(R.string.clone_label_suffix)
        } else {
            cachedLabel
        }

        is BindingTarget.SystemActionTarget -> actionId.localizedTitle(res)

        is BindingTarget.AppShortcutTarget -> {
            val owner = if (
                isCloneProfile &&
                !appLabel.contains("分身") &&
                !appLabel.contains("双开") &&
                !appLabel.contains("Clone", ignoreCase = true) &&
                !appLabel.contains("クローン")
            ) {
                appLabel + res.getString(R.string.clone_label_suffix)
            } else {
                appLabel
            }
            "$owner · $shortcutLabel"
        }

        is BindingTarget.UriLinkTarget -> title.ifBlank { uri }
    }
}

fun InstalledAppItem.localizedDisplayLabel(res: Resources): String {
    return if (
        isCloneProfile &&
        !rawLabel.contains("分身") &&
        !rawLabel.contains("双开") &&
        !rawLabel.contains("Clone", ignoreCase = true) &&
        !rawLabel.contains("クローン")
    ) {
        rawLabel + res.getString(R.string.clone_label_suffix)
    } else {
        rawLabel
    }
}

fun UriPresetId.localizedTitle(res: Resources): String {
    return when (this) {
        UriPresetId.ALIPAY_SCAN -> res.getString(R.string.uri_preset_alipay_scan)
        UriPresetId.ALIPAY_PAY -> res.getString(R.string.uri_preset_alipay_pay)
        UriPresetId.ALIPAY_TRANSIT -> res.getString(R.string.uri_preset_alipay_transit)
        UriPresetId.BILIBILI_WEB -> res.getString(R.string.uri_preset_bilibili_web)
    }
}

fun UriValidationResult.Invalid.localizedReason(res: Resources): String {
    return when (code) {
        UriErrorCode.EMPTY -> res.getString(R.string.uri_err_empty)
        UriErrorCode.TOO_LONG -> res.getString(R.string.uri_err_too_long)
        UriErrorCode.HAS_WHITESPACE -> res.getString(R.string.uri_err_whitespace)
        UriErrorCode.BLOCKED_SCHEME -> res.getString(R.string.uri_err_blocked_scheme, blockedScheme)
        UriErrorCode.INCOMPLETE_URI -> res.getString(R.string.uri_err_incomplete)
        UriErrorCode.INVALID_FORMAT -> res.getString(R.string.uri_err_invalid_format)
    }
}

fun FontImportErrorCode.localizedMessage(res: Resources): String {
    return when (this) {
        FontImportErrorCode.TOO_LARGE -> res.getString(R.string.font_err_too_large)
        FontImportErrorCode.UNREADABLE -> res.getString(R.string.font_err_unreadable)
        FontImportErrorCode.TOO_SMALL -> res.getString(R.string.font_err_too_small)
        FontImportErrorCode.UNSUPPORTED_FORMAT -> res.getString(R.string.font_err_unsupported)
        FontImportErrorCode.PARSE_FAILED -> res.getString(R.string.font_err_parse_failed)
    }
}

fun ClearRecentsResult.Failed.localizedReason(res: Resources): String {
    return when (reason) {
        "timeout" -> res.getString(R.string.recents_err_timeout)
        "exec_failed" -> res.getString(R.string.recents_err_exec_failed)
        "unknown" -> res.getString(R.string.recents_err_unknown)
        else -> reason
    }
}
