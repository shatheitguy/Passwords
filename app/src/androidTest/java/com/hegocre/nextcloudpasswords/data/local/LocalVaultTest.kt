package com.hegocre.nextcloudpasswords.data.local

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.hegocre.nextcloudpasswords.api.FoldersApi
import com.hegocre.nextcloudpasswords.api.encryption.CSEv1Keychain
import com.hegocre.nextcloudpasswords.data.folder.DeletedFolder
import com.hegocre.nextcloudpasswords.data.folder.Folder
import com.hegocre.nextcloudpasswords.data.folder.NewFolder
import com.hegocre.nextcloudpasswords.data.folder.UpdatedFolder
import com.hegocre.nextcloudpasswords.data.password.DeletedPassword
import com.hegocre.nextcloudpasswords.data.password.NewPassword
import com.hegocre.nextcloudpasswords.data.password.Password
import com.hegocre.nextcloudpasswords.data.password.toUpdatedPassword
import com.hegocre.nextcloudpasswords.data.tag.NewTag
import com.hegocre.nextcloudpasswords.databases.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom
import java.util.UUID

class LocalVaultTest {
    private class Phone {
        val database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext, AppDatabase::class.java
        ).build()
        var keychain: CSEv1Keychain? = UUID.randomUUID().toString().let { id ->
            val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
            CSEv1Keychain(mapOf(id to key.joinToString("") { "%02x".format(it) }), id)
        }
        val vault = LocalVault(database) { keychain }

        suspend fun passwords() = database.passwordDao.getPasswords().map { it.decrypt(keychain)!! }
        suspend fun password(label: String) = passwords().single { it.label == label }
        suspend fun folders() = database.folderDao.getFolders().map { it.decrypt(keychain)!! }
        suspend fun folder(label: String) = folders().single { it.label == label }

        suspend fun addPassword(label: String, folder: String = root, tags: List<String>? = null): Password {
            assertTrue(vault.createPassword(newPassword(label, folder, tags)))
            return password(label)
        }

        suspend fun addFolder(label: String, parent: String = root): Folder {
            assertTrue(vault.createFolder(NewFolder(label, parent, "none", "", 0, false, false)))
            return folder(label)
        }
    }

    private val phone = Phone()
    private val otherPhone = Phone()

    @After
    fun tearDown() {
        phone.database.close()
        otherPhone.database.close()
    }

    @Test
    fun savesPasswordsEncrypted() = runBlocking {
        val password = phone.addPassword("Bank")
        assertEquals("user-Bank", password.username)
        assertEquals("secret-Bank", password.password)
        assertEquals("https://Bank.example", password.url)
        assertEquals("notes-Bank", password.notes)
        assertTrue(password.edited > 0 && password.created > 0)

        val stored = phone.database.passwordDao.getPasswords().single()
        assertEquals("CSEv1r1", stored.cseType)
        assertFalse("Bank" in stored.toString())
        // Not even something that a guess can be compared with
        assertEquals("", stored.hash)
        assertNull(stored.decrypt(otherPhone.keychain))
    }

    @Test
    fun savesNothingWithoutAKey() = runBlocking {
        phone.keychain = null
        assertFalse(phone.vault.createPassword(newPassword("Bank")))
        assertFalse(phone.vault.createFolder(NewFolder("Work", root, "none", "", 0, false, false)))
        assertNull(phone.vault.createTag(newTag("Family")))
        assertEquals(0, phone.database.passwordDao.getPasswords().size)
    }

    @Test
    fun changesPasswords() = runBlocking {
        val before = phone.addPassword("Bank", tags = listOf("tag"))
        assertTrue(phone.vault.updatePassword(before.toUpdatedPassword(favorite = true).copy(password = "new")))
        val after = phone.password("Bank")
        assertEquals("new", after.password)
        assertTrue(after.favorite)
        assertEquals(before.id, after.id)
        assertEquals(before.created, after.created)
        assertNotEquals(before.revision, after.revision)
        assertEquals(listOf("tag"), after.tags)

        phone.vault.updatePassword(after.toUpdatedPassword(tags = emptyList()))
        assertEquals(emptyList<String>(), phone.password("Bank").tags)
        assertFalse(phone.vault.updatePassword(after.toUpdatedPassword().copy(id = "unknown")))
        assertEquals(1, phone.passwords().size)
    }

    @Test
    fun deletesOnlyWhatIsInTheTrash() = runBlocking {
        val deleted = phone.addPassword("Bank").let { DeletedPassword(it.id, it.revision) }
        assertTrue(phone.vault.deletePassword(deleted))
        assertTrue(phone.password("Bank").trashed)
        assertTrue(phone.vault.restorePassword(deleted))
        assertFalse(phone.password("Bank").trashed)
        phone.vault.deletePassword(deleted)
        assertTrue(phone.vault.deletePassword(deleted))
        assertEquals(0, phone.passwords().size)
        assertFalse(phone.vault.deletePassword(deleted))
    }

    @Test
    fun deletingAFolderKeepsItsPasswordsInTheTrash() = runBlocking {
        val work = phone.addFolder("Work")
        val servers = phone.addFolder("Servers", work.id)
        phone.addFolder("Home")
        phone.addPassword("Router", servers.id)
        phone.addPassword("Bank")
        assertEquals("Work", work.label)

        assertTrue(phone.vault.deleteFolder(DeletedFolder(work.id, work.revision)))
        assertEquals(listOf("Home"), phone.folders().map { it.label })
        val router = phone.password("Router")
        assertTrue(router.trashed)
        assertEquals(root, router.folder)
        assertFalse(phone.password("Bank").trashed)
    }

    @Test
    fun foldersCannotBeInsideOfThemselves() = runBlocking {
        val work = phone.addFolder("Work")
        val servers = phone.addFolder("Servers", work.id)
        fun Folder.movedTo(parent: String) =
            UpdatedFolder(id, revision, label, "none", "", parent, 0, hidden, favorite)
        assertFalse(phone.vault.updateFolder(work.movedTo(servers.id)))
        assertFalse(phone.vault.updateFolder(work.movedTo(work.id)))
        assertTrue(phone.vault.updateFolder(servers.movedTo(root)))
        assertEquals(root, phone.folder("Servers").parent)
        assertEquals(root, phone.folder("Work").parent)
    }

    @Test
    fun aBackupOpensOnAnotherPhone() = runBlocking {
        val tag = phone.vault.createTag(newTag("Family"))!!
        val work = phone.addFolder("Work")
        phone.addPassword("Router", work.id, listOf(tag))
        phone.addPassword("Bank")
        val deleted = phone.addPassword("Old").let { DeletedPassword(it.id, it.revision) }
        phone.vault.deletePassword(deleted)

        val file = VaultBackup.seal(phone.vault.export(), "correct horse")
        assertEquals(3, otherPhone.vault.restore(VaultBackup.open(file, "correct horse")))

        fun List<Password>.withoutKey() = map { it.copy(cseKey = "") }.toSet()
        assertEquals(phone.passwords().withoutKey(), otherPhone.passwords().withoutKey())
        assertEquals(work.id, otherPhone.password("Router").folder)
        assertEquals("Work", otherPhone.folder("Work").label)
        assertEquals("Family", otherPhone.database.tagDao.getTags().single().decrypt(otherPhone.keychain)!!.label)
        assertTrue(otherPhone.password("Old").trashed)
        // Encrypted with the key of the new phone
        assertTrue(otherPhone.database.passwordDao.getPasswords().all { it.cseKey == otherPhone.keychain!!.current })
    }

    @Test
    fun restoringTwiceChangesNothing() = runBlocking {
        phone.addFolder("Work")
        phone.vault.createTag(newTag("Family"))
        phone.addPassword("Bank")
        val backup = phone.vault.export()
        val before = phone.database.passwordDao.getPasswords()
        assertEquals(0, phone.vault.restore(backup))
        assertEquals(before, phone.database.passwordDao.getPasswords())
        assertEquals(1, phone.folders().size)
        assertEquals(1, phone.database.tagDao.getTags().size)
    }

    @Test
    fun restoringKeepsNewerChangesAndAddsWhatIsMissing() = runBlocking {
        val bank = phone.addPassword("Bank")
        val shop = phone.addPassword("Shop")
        val backup = phone.vault.export()

        phone.database.passwordDao.insertPassword(
            phone.database.passwordDao.getPassword(bank.id)!!.copy(updated = bank.updated + 60, favorite = true)
        )
        phone.vault.deletePassword(DeletedPassword(shop.id, shop.revision))
        phone.vault.deletePassword(DeletedPassword(shop.id, shop.revision))
        phone.addPassword("New")

        assertEquals(1, phone.vault.restore(backup))
        assertTrue(phone.password("Bank").favorite)
        assertEquals("secret-Shop", phone.password("Shop").password)
        assertEquals(setOf("Bank", "Shop", "New"), phone.passwords().map { it.label }.toSet())
    }

    private companion object {
        const val root = FoldersApi.DEFAULT_FOLDER_UUID

        fun newPassword(label: String, folder: String = root, tags: List<String>? = null) = NewPassword(
            password = "secret-$label", label = label, username = "user-$label",
            url = "https://$label.example", notes = "notes-$label", customFields = "[]",
            hash = "hash-$label", cseType = "none", cseKey = "", folder = folder, edited = 0,
            hidden = false, favorite = false, tags = tags
        )

        fun newTag(label: String) = NewTag(label, "#F44336", "none", "", 0, false, false)
    }
}
