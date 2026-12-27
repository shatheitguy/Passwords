package com.hegocre.nextcloudpasswords.ui.components

import android.net.Uri
import androidx.core.net.toUri
import androidx.test.platform.app.InstrumentationRegistry
import com.hegocre.nextcloudpasswords.data.otp.OTP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class QrCodeInPictureTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    private fun picture(name: String): Uri {
        val file = File(context.cacheDir, name)
        instrumentation.context.assets.open(name).use { input -> file.outputStream().use(input::copyTo) }
        return file.toUri()
    }

    @Test
    fun codeInAPictureIsRead() {
        val otp = OTP.fromUrl(context.readQrCode(picture("qr-code.png"))!!)

        assertEquals("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", otp.secret)
        assertEquals("Testbank", otp.issuer)
        assertEquals("alice", otp.accountName)
    }

    @Test
    fun pictureWithoutACodeGivesNothing() = assertNull(context.readQrCode(picture("no-qr-code.png")))

    @Test
    fun missingPictureGivesNothing() =
        assertNull(context.readQrCode(File(context.cacheDir, "does-not-exist.png").toUri()))
}
