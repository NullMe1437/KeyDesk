package com.keydesk.launcher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UriLinkValidatorTest {

    @Test
    fun acceptsHttpHttpsAndCustomAppSchemes() {
        val https = UriLinkValidator.validateAndNormalize("https://www.bilibili.com/video/BV1xx411c7mD")
        assertEquals(
            UriValidationResult.Valid("https://www.bilibili.com/video/BV1xx411c7mD", "https"),
            https
        )

        val http = UriLinkValidator.validateAndNormalize("  http://example.com  ")
        assertEquals(
            UriValidationResult.Valid("http://example.com", "http"),
            http
        )

        val alipay = UriLinkValidator.validateAndNormalize("alipayqr://platformapi/startapp?saId=10000007")
        assertEquals(
            UriValidationResult.Valid("alipayqr://platformapi/startapp?saId=10000007", "alipayqr"),
            alipay
        )

        val tel = UriLinkValidator.validateAndNormalize("tel:10086")
        assertEquals(UriValidationResult.Valid("tel:10086", "tel"), tel)
    }

    @Test
    fun normalizesBareDomainsToHttps() {
        val domain = UriLinkValidator.validateAndNormalize("github.com/NullMe1437")
        assertEquals(
            UriValidationResult.Valid("https://github.com/NullMe1437", "https"),
            domain
        )
    }

    @Test
    fun rejectsBlockedAndMalformedUris() {
        val blockedCases = listOf(
            "file:///sdcard/secret.txt",
            "javascript:alert(1)",
            "JAVASCRIPT:alert(1)",
            "content://com.android.contacts/contacts",
            "data:text/html,hello",
            "intent:#Intent;package=com.tencent.mm;end",
            "android-app://com.tencent.mm"
        )
        for (uri in blockedCases) {
            assertTrue("Expected $uri to be rejected", UriLinkValidator.validateAndNormalize(uri) is UriValidationResult.Invalid)
        }

        val invalidCases = listOf(
            "",
            "   ",
            "https://example.com/with space",
            "https://example.com\nnewline",
            "alipayqr://",
            "not_a_domain",
            "https://" + "a".repeat(1030)
        )
        for (uri in invalidCases) {
            assertTrue("Expected '$uri' to be invalid", UriLinkValidator.validateAndNormalize(uri) is UriValidationResult.Invalid)
        }
    }
}
