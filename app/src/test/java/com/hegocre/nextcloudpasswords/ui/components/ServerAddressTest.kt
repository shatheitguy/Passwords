package com.hegocre.nextcloudpasswords.ui.components

import com.hegocre.nextcloudpasswords.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServerAddressTest {
    @Test
    fun acceptsAddresses() {
        for (address in listOf(
            "cloud.example.com", "cloud.example.com/", "example.com/nextcloud", "10.0.2.2:8443",
            "[::1]:8443", "nas"
        )) assertNull(address, serverAddressError(address))
    }

    @Test
    fun rejectsEverythingElse() {
        assertEquals(R.string.error_url_cannot_be_empty, serverAddressError(""))
        assertEquals(R.string.error_url_cannot_be_empty, serverAddressError("  "))
        assertEquals(R.string.error_url_must_start_https, serverAddressError("http://cloud.example.com"))
        assertEquals(R.string.error_url_must_start_https, serverAddressError("HTTP://cloud.example.com"))
        for (address in listOf("my cloud", "cloud.example.com:port", "/", "https://", "htps://cloud.example.com")) {
            assertEquals(address, R.string.error_enter_valid_url, serverAddressError(address))
        }
    }
}
