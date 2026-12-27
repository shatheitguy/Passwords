package com.hegocre.nextcloudpasswords.utils.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OpenableUrlTest {
    @Test
    fun webAddressesCanBeOpened() {
        assertEquals("https://example.com", openableUrl("https://example.com"))
        assertEquals("http://nas.local:8080/a", openableUrl("http://nas.local:8080/a"))
        assertEquals("https://example.com/login", openableUrl(" example.com/login "))
    }

    @Test
    fun anythingElseCanNot() {
        for (url in listOf("", "  ", "javascript:alert(1)", "file:///sdcard/a", "intent://a#Intent;end", "ftp://a.b")) {
            assertNull(url, openableUrl(url))
        }
    }
}
