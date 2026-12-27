package com.hegocre.nextcloudpasswords.data.otp

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** The stored form of [OTP] is shared with the iPhone app through the server. */
class OtpSharedFormatTest {

    private fun stored(otp: OTP) = Json.parseToJsonElement(Json.encodeToString(otp)).jsonObject
        .mapValues { it.value.jsonPrimitive.content }

    @Test
    fun typeIsAlwaysStored() {
        assertEquals(
            mapOf("secret" to "JBSWY3DPEHPK3PXP", "type" to "totp"),
            stored(OTP(secret = "JBSWY3DPEHPK3PXP"))
        )
    }

    @Test
    fun algorithmIsStoredInUpperCase() {
        assertEquals("SHA256", stored(OTP("JBSWY3DPEHPK3PXP", algorithm = "sha256"))["algorithm"])
        assertEquals("SHA512", stored(OTP("JBSWY3DPEHPK3PXP", algorithm = "sha512"))["algorithm"])
    }

    @Test
    fun secretIsStoredAsBareBase32() {
        assertEquals("JBSWY3DPEHPK3PXP", stored(OTP("jbsw y3dp-ehpk 3pxp=="))["secret"])
    }

    @Test
    fun readsWhatTheIphoneAppStores() {
        assertEquals(
            OTP("JBSWY3DPEHPK3PXP"),
            Json.decodeFromString<OTP>("""{"type":"totp","secret":"JBSWY3DPEHPK3PXP"}""")
        )
        assertEquals(
            OTP("JBSWY3DPEHPK3PXP", algorithm = "sha512", digits = 8, period = 60),
            Json.decodeFromString<OTP>(
                """{"type":"totp","algorithm":"SHA512","secret":"JBSWY3DPEHPK3PXP","digits":8,"period":60}"""
            )
        )
        assertEquals(
            OTP("JBSWY3DPEHPK3PXP", type = "hotp", counter = 7),
            Json.decodeFromString<OTP>("""{"type":"hotp","secret":"JBSWY3DPEHPK3PXP","counter":7}""")
        )
    }

    @Test
    fun iphoneAlgorithmGivesADifferentCodeThanSha1() {
        // Before the shared format was handled, "SHA256" silently fell back to SHA1.
        val hotp = """{"type":"hotp","algorithm":"%s","secret":"GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ","counter":1}"""
        val sha1 = Json.decodeFromString<OTP>(hotp.format("SHA1")).getCurrent().first
        val sha256 = Json.decodeFromString<OTP>(hotp.format("SHA256")).getCurrent().first
        assertEquals("287082", sha1) // RFC 4226 test vector
        assertFalse(sha1 == sha256)
    }

    @Test
    fun readsCodesStoredByEarlierVersions() {
        assertEquals(
            OTP("jbsw y3dp", algorithm = "sha256"),
            Json.decodeFromString<OTP>("""{"secret":"jbsw y3dp","algorithm":"sha256"}""")
        )
    }

    @Test
    fun upcomingCodeIsTheOneOfTheNextPeriod() {
        // Secret and times of the test vectors in RFC 6238
        val otp = OTP(secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", digits = 8)
        assertEquals("94287082", otp.getUpcoming(timestamp = 0L))
        assertEquals("94287082", otp.getUpcoming(timestamp = 29_999L))
        assertEquals("07081804", otp.getUpcoming(timestamp = 1_111_111_079_000L))
    }
}
