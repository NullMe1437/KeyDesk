package com.keydesk.launcher.domain

import com.keydesk.launcher.data.AppLanguage
import java.util.Locale

object AppLanguageResolver {

    fun resolveLocale(
        language: AppLanguage,
        systemLocale: Locale = Locale.getDefault()
    ): Locale {
        return when (language) {
            AppLanguage.ZH_HANS -> Locale.SIMPLIFIED_CHINESE
            AppLanguage.ZH_HANT -> Locale.TRADITIONAL_CHINESE
            AppLanguage.EN -> Locale.ENGLISH
            AppLanguage.JA -> Locale.JAPANESE
            AppLanguage.SYSTEM -> {
                val lang = systemLocale.language.lowercase(Locale.ROOT)
                when (lang) {
                    "ja" -> Locale.JAPANESE
                    "zh" -> {
                        val script = systemLocale.script
                        val country = systemLocale.country.uppercase(Locale.ROOT)
                        if (script.equals("Hant", ignoreCase = true) ||
                            country in setOf("TW", "HK", "MO")
                        ) {
                            Locale.TRADITIONAL_CHINESE
                        } else {
                            Locale.SIMPLIFIED_CHINESE
                        }
                    }

                    else -> Locale.ENGLISH
                }
            }
        }
    }
}
