package com.hegocre.nextcloudpasswords.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class QrCodeSampleSizeTest {
    @Test
    fun smallPicturesKeepTheirSize() = assertEquals(1, qrCodeSampleSize(1080, 2400))

    @Test
    fun largePhotosAreReduced() = assertEquals(4, qrCodeSampleSize(6000, 8000))
}
