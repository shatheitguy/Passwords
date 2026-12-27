package com.hegocre.nextcloudpasswords.services.autofill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OtpFieldsTest {
    private fun field(
        autofillHint: String? = null,
        html: List<Pair<String, String>> = emptyList(),
        id: String? = null,
        hint: String? = null
    ) = isOtpField(listOfNotNull(autofillHint), html, id, hint)

    @Test
    fun hintsGivenByTheAppOrSiteAreFollowed() {
        assertTrue(field(autofillHint = "one-time-code"))
        assertTrue(field(autofillHint = "2faAppOTPCode"))
        assertTrue(field(autofillHint = "smsOTPCode1"))
        assertTrue(field(html = listOf("autocomplete" to "section-login one-time-code")))
        assertFalse(field(autofillHint = "password", id = "otp"))
        assertFalse(field(autofillHint = "emailOTPCode"))
    }

    @Test
    fun namesOfCodeFieldsAreRecognised() {
        for (name in listOf("otp", "totp_code", "otpCode", "app-otp", "mfa", "input_2fa", "otpcode", "OTPCode", "totppin",
            "oneTimeCode", "one-time-password", "twoFactorToken", "two_step", "authenticatorCode",
            "authentication_app_code", "verificationCode", "loginOtp")) {
            assertTrue(name, field(id = name))
            assertTrue(name, field(html = listOf("name" to name)))
        }
        assertTrue(field(hint = "Enter verification code"))
    }

    @Test
    fun otherFieldsAreLeftAlone() {
        for (name in listOf("username", "email", "password", "photo", "hotpink", "laptop", "postcode",
            "zip_code", "promoCode", "search", "stop", "options", "")) {
            assertFalse(name, field(id = name))
            assertFalse(name, field(html = listOf("name" to name)))
        }
    }

    @Test
    fun codeIsSplitOnlyWhenThereIsOneFieldPerDigit() {
        assertEquals(listOf("1", "2", "3", "4", "5", "6"), splitOtp("123456", 6))
        assertEquals(listOf("123456"), splitOtp("123456", 1))
        assertEquals(listOf("123456", null), splitOtp("123456", 2))
        assertEquals(emptyList<String?>(), splitOtp("123456", 0))
    }
}
