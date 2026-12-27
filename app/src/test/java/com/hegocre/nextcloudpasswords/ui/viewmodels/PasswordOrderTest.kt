package com.hegocre.nextcloudpasswords.ui.viewmodels

import com.hegocre.nextcloudpasswords.data.password.Password
import com.hegocre.nextcloudpasswords.data.password.toUpdatedPassword
import com.hegocre.nextcloudpasswords.ui.components.SortKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordOrderTest {
    private fun password(label: String, username: String, url: String, status: Int, edited: Int) = Password(
        id = "id-$label", label = label, username = username, password = "secret", url = url,
        notes = "note", customFields = "[]", status = status, statusCode = "", hash = "abc",
        folder = "folder", revision = "rev", share = null, shared = false, cseType = "CSEv1r1",
        cseKey = "key", sseType = "", client = "", hidden = false, trashed = false,
        favorite = false, editable = true, edited = edited, created = 1, updated = 2
    )

    private val passwords = listOf(
        password("b", "zoe", "a.example", status = 0, edited = 10),
        password("A", "", "c.example", status = 3, edited = 30),
        password("c", "Adam", "", status = 2, edited = 20),
        password("d", "bob", "B.example", status = 1, edited = 40)
    )

    private fun sorted(orderBy: String) = passwords
        .sortedWith(PasswordsViewModel.passwordComparator(orderBy)).joinToString("") { it.label }

    @Test
    fun everyKeySortsBothWays() {
        val expected = mapOf(
            SortKey.Name to ("Abcd" to "dcbA"),
            SortKey.Updated to ("dAcb" to "bcAd"),
            // Entries without a username or website come last
            SortKey.Username to ("cdbA" to "Abdc"),
            SortKey.Url to ("bdAc" to "cAdb"),
            // The most urgent ones come first
            SortKey.Security to ("cdbA" to "Abdc")
        )
        assertEquals(SortKey.entries.toSet(), expected.keys)
        for ((key, order) in expected) {
            assertEquals(key.name, order.first, sorted(key.order))
            assertEquals("${key.name} reversed", order.second, sorted(key.reversedOrder))
        }
    }

    @Test
    fun pickingTheSameKeyAgainReversesTheOrder() {
        for (key in SortKey.entries) {
            assertEquals(key.reversedOrder, key.orderAfterClick(key.order))
            assertEquals(key.order, key.orderAfterClick(key.reversedOrder))
            for (other in SortKey.entries - key) {
                assertEquals(key.order, key.orderAfterClick(other.order))
                assertFalse(other.order in key)
            }
            assertTrue(key.reversedOrder in key)
        }
    }

    @Test
    fun togglingFavoriteKeepsEverythingElse() {
        val original = passwords[0]
        val update = original.toUpdatedPassword(favorite = true)
        assertTrue(update.favorite)
        assertEquals(
            listOf(original.id, original.revision, original.label, original.username, original.password,
                original.url, original.notes, original.customFields, original.hash, original.folder),
            listOf(update.id, update.revision, update.label, update.username, update.password,
                update.url, update.notes, update.customFields, update.hash, update.folder)
        )
        assertEquals(original.edited, update.edited)
        // The values are the decrypted ones, so they must not be labelled as encrypted
        assertEquals("none", update.cseType)
        assertEquals("", update.cseKey)
    }
}
