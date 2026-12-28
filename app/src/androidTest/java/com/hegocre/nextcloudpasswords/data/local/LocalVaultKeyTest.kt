package com.hegocre.nextcloudpasswords.data.local

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalVaultKeyTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun open() = LocalVaultKey(context, "test_vault")

    @After
    fun tearDown() = open().delete()

    @Test
    fun staysTheSame() {
        assertFalse(open().exists)
        open().create()
        assertTrue(open().exists)
        val keychain = open().load()
        assertEquals(64, keychain.keys.getValue(keychain.current).length)
        assertEquals(keychain, open().load())
    }

    @Test
    fun isNeverReplaced() {
        open().create()
        val keychain = open().load()
        assertThrows(IllegalStateException::class.java) { open().create() }
        assertEquals(keychain, open().load())
    }

    @Test
    fun isAnotherOneAfterDeleting() {
        open().create()
        val keychain = open().load()
        open().delete()
        assertFalse(open().exists)
        assertThrows(IllegalStateException::class.java) { open().load() }
        open().create()
        assertNotEquals(keychain, open().load())
    }

    @Test
    fun isNotSavedInTheClear() {
        open().create()
        val keychain = open().load()
        val saved = context.getSharedPreferences("test_vault", Context.MODE_PRIVATE).all.toString()
        assertFalse(keychain.keys.getValue(keychain.current) in saved)
    }
}
