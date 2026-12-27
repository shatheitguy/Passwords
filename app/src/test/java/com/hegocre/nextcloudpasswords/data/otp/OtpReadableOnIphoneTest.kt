package com.hegocre.nextcloudpasswords.data.otp

import com.hegocre.nextcloudpasswords.data.password.CustomField
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Codes saved by other Android versions are rewritten, as the iPhone app would lose them. */
class OtpReadableOnIphoneTest {
    private val note = CustomField("Branch", CustomField.TYPE_TEXT, "Main street")

    private fun otpField(value: String, type: String = CustomField.TYPE_DATA) =
        CustomField(OTP.CUSTOM_FIELD_LABEL, type, value)

    private fun rewrite(value: String, type: String = CustomField.TYPE_DATA) =
        listOf(note, otpField(value, type)).withOtpReadableOnIphone()

    @Test
    fun `a code without a type gets one and the rest stays`() {
        val before = """{"secret":"JBSWY3DPEHPK3PXP","issuer":"Shop","accountName":"alice"}"""
        val after = rewrite(before)!!
        assertEquals(note, after[0])
        assertTrue(after[1].isOtpReadableOnIphone())
        assertEquals(Json.decodeFromString<OTP>(before), Json.decodeFromString<OTP>(after[1].value))
    }

    @Test
    fun `lower case algorithms and spaced secrets are rewritten`() {
        val after = rewrite("""{"secret":"jbsw y3dp-ehpk 3pxp","algorithm":"sha256","digits":8,"period":60}""")!!
        assertEquals(
            """{"secret":"JBSWY3DPEHPK3PXP","type":"totp","algorithm":"SHA256","digits":8,"period":60}""",
            after[1].value
        )
    }

    @Test
    fun `counter based codes keep their counter`() {
        val after = rewrite("""{"secret":"JBSW Y3DP EHPK 3PXP","type":"hotp","counter":7}""")!!
        assertEquals(7, Json.decodeFromString<OTP>(after[1].value).counter)
    }

    @Test
    fun `a code in another kind of field is moved to the right kind`() {
        val after = rewrite("""{"secret":"JBSWY3DPEHPK3PXP","type":"totp"}""", CustomField.TYPE_TEXT)!!
        assertEquals(CustomField.TYPE_DATA, after[1].type)
    }

    @Test
    fun `what the iPhone app writes is left alone`() {
        assertNull(rewrite("""{"type":"totp","secret":"JBSWY3DPEHPK3PXP"}"""))
        assertNull(rewrite("""{"type":"totp","algorithm":"SHA1","secret":"JBSWY3DPEHPK3PXP","digits":6,"period":30}"""))
        assertNull(rewrite("""{"type":"hotp","algorithm":"SHA512","secret":"JBSWY3DPEHPK3PXP","counter":7}"""))
    }

    @Test
    fun `what the rewritten form could not hold is left alone`() {
        assertNull(rewrite("""{"secret":"JBSWY3DPEHPK3PXP","digits":9}"""))
        assertNull(rewrite("""{"secret":"not base32!"}"""))
        assertNull(rewrite("""{"secret":"JBSWY3DPEHPK3PXP","algorithm":"md5"}"""))
        assertNull(rewrite("no json"))
        assertNull(listOf(note).withOtpReadableOnIphone())
        assertNull(emptyList<CustomField>().withOtpReadableOnIphone())
    }

    @Test
    fun `rewriting twice changes nothing more`() {
        assertNull(rewrite("""{"secret":"JBSWY3DPEHPK3PXP"}""")!!.withOtpReadableOnIphone())
    }
}
