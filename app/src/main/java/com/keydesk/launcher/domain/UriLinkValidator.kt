package com.keydesk.launcher.domain

import java.util.Locale

enum class UriPresetId {
    ALIPAY_SCAN,
    ALIPAY_PAY,
    ALIPAY_TRANSIT,
    BILIBILI_WEB
}

data class UriLinkPreset(
    val id: UriPresetId,
    val title: String,
    val uri: String
)

enum class UriErrorCode {
    EMPTY,
    TOO_LONG,
    HAS_WHITESPACE,
    BLOCKED_SCHEME,
    INCOMPLETE_URI,
    INVALID_FORMAT
}

sealed class UriValidationResult {
    data class Valid(val normalizedUri: String, val scheme: String) : UriValidationResult()
    data class Invalid(
        val reason: String,
        val code: UriErrorCode = UriErrorCode.INVALID_FORMAT,
        val blockedScheme: String = ""
    ) : UriValidationResult()
}

object UriLinkValidator {

    private val BLOCKED_SCHEMES = setOf(
        "file",
        "content",
        "javascript",
        "data",
        "blob",
        "about",
        "intent",
        "android-app"
    )

    private val SCHEME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*$")

    val presets: List<UriLinkPreset> = listOf(
        UriLinkPreset(UriPresetId.ALIPAY_SCAN, "支付宝扫一扫", "alipayqr://platformapi/startapp?saId=10000007"),
        UriLinkPreset(UriPresetId.ALIPAY_PAY, "支付宝付款码", "alipayqr://platformapi/startapp?saId=20000056"),
        UriLinkPreset(UriPresetId.ALIPAY_TRANSIT, "支付宝乘车码", "alipayqr://platformapi/startapp?saId=200011235"),
        UriLinkPreset(UriPresetId.BILIBILI_WEB, "B站网页", "https://www.bilibili.com")
    )

    fun validateAndNormalize(raw: String): UriValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return UriValidationResult.Invalid("链接不能为空", UriErrorCode.EMPTY)
        }
        if (trimmed.length > 1024) {
            return UriValidationResult.Invalid("链接过长（最多 1024 字符）", UriErrorCode.TOO_LONG)
        }
        if (trimmed.any { it.isISOControl() || it.isWhitespace() }) {
            return UriValidationResult.Invalid("链接不能包含空格或换行", UriErrorCode.HAS_WHITESPACE)
        }

        val colonIdx = trimmed.indexOf(':')
        if (colonIdx > 0) {
            val prefix = trimmed.substring(0, colonIdx)
            val remainder = trimmed.substring(colonIdx + 1)
            if (SCHEME_REGEX.matches(prefix)) {
                val scheme = prefix.lowercase(Locale.ROOT)
                if (scheme in BLOCKED_SCHEMES) {
                    return UriValidationResult.Invalid(
                        reason = "出于安全限制，不支持 $scheme: 协议",
                        code = UriErrorCode.BLOCKED_SCHEME,
                        blockedScheme = scheme
                    )
                }
                if (remainder.isBlank() || remainder == "//") {
                    return UriValidationResult.Invalid("协议链接内容不完整", UriErrorCode.INCOMPLETE_URI)
                }
                return UriValidationResult.Valid(trimmed, scheme)
            }
        }

        if (colonIdx == -1 && trimmed.contains('.') && !trimmed.startsWith('.') && !trimmed.startsWith('/')) {
            return UriValidationResult.Valid("https://$trimmed", "https")
        }

        return UriValidationResult.Invalid(
            reason = "请输入有效网址（https://...）或应用协议（如 alipayqr://...）",
            code = UriErrorCode.INVALID_FORMAT
        )
    }
}
