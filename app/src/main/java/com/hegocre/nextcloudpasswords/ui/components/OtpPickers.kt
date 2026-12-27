package com.hegocre.nextcloudpasswords.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.data.otp.OTP
import com.hegocre.nextcloudpasswords.data.otp.OtpParseException
import com.hegocre.nextcloudpasswords.ui.activities.ScannerActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zxingcpp.BarcodeReader
import java.io.IOException

/** Gives a function that opens the camera to scan the QR code of a one-time password. */
@Composable
fun rememberOtpScanner(onOtp: (OTP) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringExtra("SCAN_RESULT")?.let { context.readOtp(it, onOtp) }
        } else {
            result.data?.getStringExtra("EXCEPTION")?.let {
                Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            }
        }
    }
    return { launcher.launch(Intent(context, ScannerActivity::class.java)) }
}

/** Gives a function that lets the user pick a picture with the QR code of a one-time password. */
@Composable
fun rememberOtpPicturePicker(onOtp: (OTP) -> Unit): () -> Unit {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) coroutineScope.launch {
            val text = withContext(Dispatchers.IO) { context.readQrCode(uri) }
            if (text != null) {
                context.readOtp(text, onOtp)
            } else {
                Toast.makeText(context, R.string.error_no_qr_code_in_picture, Toast.LENGTH_LONG).show()
            }
        }
    }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

private fun Context.readOtp(url: String, onOtp: (OTP) -> Unit) {
    try {
        onOtp(OTP.fromUrl(url))
    } catch (e: OtpParseException) {
        Toast.makeText(this, e.stringResId, Toast.LENGTH_LONG).show()
    }
}

/** The text of the QR code in the picture, or null if there is none or it can't be opened. */
internal fun Context.readQrCode(picture: Uri): String? = try {
    val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    contentResolver.openInputStream(picture)?.use { BitmapFactory.decodeStream(it, null, size) }
    val options = BitmapFactory.Options().apply {
        inSampleSize = qrCodeSampleSize(size.outWidth, size.outHeight)
    }
    contentResolver.openInputStream(picture)
        ?.use { BitmapFactory.decodeStream(it, null, options) }
        ?.let(::readQrCode)
} catch (_: IOException) {
    null
} catch (_: SecurityException) {
    null
}

/** Large photos would not fit into memory. The largest side is kept between 1500 and 3000 pixels. */
internal fun qrCodeSampleSize(width: Int, height: Int): Int {
    var sampleSize = 1
    while (maxOf(width, height) / sampleSize > 3000) sampleSize *= 2
    return sampleSize
}

internal fun readQrCode(bitmap: Bitmap): String? = BarcodeReader(
    BarcodeReader.Options(
        formats = setOf(BarcodeReader.Format.QR_CODE),
        tryHarder = true,
        tryRotate = true,
        tryInvert = true,
        tryDownscale = true
    )
).read(bitmap).firstNotNullOfOrNull { it.text }
