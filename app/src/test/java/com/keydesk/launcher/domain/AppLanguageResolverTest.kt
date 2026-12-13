package com.keydesk.launcher.domain

import com.keydesk.launcher.data.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppLanguageResolverTest {

    @Test
    fun explicitLanguagesIgnoreSystemLocale() {
        val us = Locale.US
        assertEquals(Locale.SIMPLIFIED_CHINESE, AppLanguageResolver.resolveLocale(AppLanguage.ZH_HANS, us))
        assertEquals(Locale.TRADITIONAL_CHINESE, AppLanguageResolver.resolveLocale(AppLanguage.ZH_HANT, us))
        assertEquals(Locale.ENGLISH, AppLanguageResolver.resolveLocale(AppLanguage.EN, Locale.JAPAN))
        assertEquals(Locale.JAPANESE, AppLanguageResolver.resolveLocale(AppLanguage.JA, Locale.CHINA))
    }

    @Test
    fun systemLanguageResolvesChineseVariantsJapaneseAndEnglishFallback() {
        assertEquals(
            Locale.SIMPLIFIED_CHINESE,
            AppLanguageResolver.resolveLocale(AppLanguage.SYSTEM, Locale.CHINA)
        )
        assertEquals(
            Locale.SIMPLIFIED_CHINESE,
            AppLanguageResolver.resolveLocale(AppLanguage.SYSTEM, Locale("zh", "SG"))
        )
        assertEquals(
            Locale.TRADITIONAL_CHINESE,
            AppLanguageResolver.resolveLocale(AppLanguage.SYSTEM, Locale.TAIWAN)
        )
        assertEquals(
            Locale.TRADITIONAL_CHINESE,
            AppLanguageResolver.resolveLocale(AppLanguage.SYSTEM, Locale("zh", "HK"))
        )
        assertEquals(
            Locale.TRADITIONAL_CHINESE,
            AppLanguageResolver.resolveLocale(
                AppLanguage.SYSTEM,
                Locale.Builder().setLanguage("zh").setScript("Hant").build()
            )
        )
        assertEquals(
            Locale.JAPANESE,
            AppLanguageResolver.resolveLocale(AppLanguage.SYSTEM, Locale.JAPAN)
        )
        assertEquals(
            Locale.ENGLISH,
            AppLanguageResolver.resolveLocale(AppLanguage.SYSTEM, Locale.US)
        )
        assertEquals(
            Locale.ENGLISH,
            AppLanguageResolver.resolveLocale(AppLanguage.SYSTEM, Locale.GERMANY)
        )
    }
}
