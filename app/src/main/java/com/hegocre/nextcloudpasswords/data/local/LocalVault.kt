package com.hegocre.nextcloudpasswords.data.local

import androidx.room.withTransaction
import com.hegocre.nextcloudpasswords.api.FoldersApi
import com.hegocre.nextcloudpasswords.api.encryption.CSEv1Keychain
import com.hegocre.nextcloudpasswords.data.folder.DeletedFolder
import com.hegocre.nextcloudpasswords.data.folder.Folder
import com.hegocre.nextcloudpasswords.data.folder.NewFolder
import com.hegocre.nextcloudpasswords.data.folder.UpdatedFolder
import com.hegocre.nextcloudpasswords.data.password.DeletedPassword
import com.hegocre.nextcloudpasswords.data.password.NewPassword
import com.hegocre.nextcloudpasswords.data.password.Password
import com.hegocre.nextcloudpasswords.data.password.UpdatedPassword
import com.hegocre.nextcloudpasswords.data.serversettings.ServerSettings
import com.hegocre.nextcloudpasswords.data.tag.NewTag
import com.hegocre.nextcloudpasswords.data.tag.Tag
import com.hegocre.nextcloudpasswords.databases.AppDatabase
import com.hegocre.nextcloudpasswords.utils.crypto.encryptValue
import java.util.UUID

/**
 * Does what the server does for its users, for those who keep their entries on this phone only. The
 * [database] is then not a copy of the entries, but the only place where they are.
 *
 * The entries are encrypted in the same way as with the end-to-end encryption of the server, with the
 * key of [keychain]. Nothing is saved while there is no key.
 */
class LocalVault(
    private val database: AppDatabase,
    private val keychain: () -> CSEv1Keychain?
) {
    private val passwordDao = database.passwordDao
    private val folderDao = database.folderDao
    private val tagDao = database.tagDao

    suspend fun createPassword(newPassword: NewPassword): Boolean {
        val new = if (newPassword.cseType != "none") newPassword else {
            val keychain = keychain() ?: return false
            newPassword.encrypt(keychain.current, keychain)
        }
        val now = now()
        passwordDao.insertPassword(
            Password(
                id = newId(),
                label = new.label,
                username = new.username,
                password = new.password,
                url = new.url,
                notes = new.notes,
                customFields = new.customFields,
                status = STATUS_NOT_CHECKED,
                statusCode = "NOT_CHECKED",
                // A hash would help with guessing the password
                hash = "",
                folder = existingFolder(new.folder),
                revision = newId(),
                share = null,
                shared = false,
                cseType = new.cseType,
                cseKey = new.cseKey,
                sseType = "none",
                client = CLIENT,
                hidden = new.hidden,
                trashed = false,
                favorite = new.favorite,
                editable = true,
                edited = new.edited.orNow(now),
                created = now,
                updated = now,
                tags = new.tags.orEmpty().filter { it.isNotEmpty() }
            )
        )
        return true
    }

    suspend fun updatePassword(updatedPassword: UpdatedPassword): Boolean {
        val update = if (updatedPassword.cseType != "none") updatedPassword else {
            val keychain = keychain() ?: return false
            updatedPassword.encrypt(keychain.current, keychain)
        }
        return changePassword(update.id) {
            it.copy(
                label = update.label,
                username = update.username,
                password = update.password,
                url = update.url,
                notes = update.notes,
                customFields = update.customFields,
                cseType = update.cseType,
                cseKey = update.cseKey,
                folder = existingFolder(update.folder),
                edited = update.edited.orNow(now()),
                hidden = update.hidden,
                favorite = update.favorite,
                // No list leaves the tags as they are, see tagsToSend for the empty id
                tags = update.tags?.filter { id -> id.isNotEmpty() } ?: it.tags
            )
        }
    }

    /** Moves an entry to the trash, or deletes it for good if it is there already. */
    suspend fun deletePassword(deletedPassword: DeletedPassword): Boolean = database.withTransaction {
        val password = passwordDao.getPassword(deletedPassword.id) ?: return@withTransaction false
        if (password.trashed) {
            passwordDao.deletePassword(password.id)
            true
        } else {
            changePassword(password.id) { it.copy(trashed = true) }
        }
    }

    suspend fun restorePassword(deletedPassword: DeletedPassword): Boolean =
        changePassword(deletedPassword.id) {
            it.copy(trashed = false, folder = existingFolder(it.folder))
        }

    private suspend fun changePassword(id: String, change: suspend (Password) -> Password): Boolean =
        database.withTransaction {
            val password = passwordDao.getPassword(id) ?: return@withTransaction false
            passwordDao.insertPassword(change(password).copy(revision = newId(), updated = now()))
            true
        }

    suspend fun createFolder(newFolder: NewFolder): Boolean {
        val keychain = keychain() ?: return false
        val isEncrypted = newFolder.cseType != "none"
        val now = now()
        folderDao.insertFolder(
            Folder(
                id = newId(),
                label = if (isEncrypted) newFolder.label
                else newFolder.label.encryptValue(keychain.current, keychain),
                parent = existingFolder(newFolder.parent),
                revision = newId(),
                cseType = CSE_TYPE,
                cseKey = if (isEncrypted) newFolder.cseKey else keychain.current,
                sseType = "none",
                client = CLIENT,
                hidden = newFolder.hidden,
                trashed = false,
                favorite = newFolder.favorite,
                created = now,
                updated = now,
                edited = newFolder.edited.orNow(now)
            )
        )
        return true
    }

    /** Gives false if the folder would end up inside of itself. */
    suspend fun updateFolder(updatedFolder: UpdatedFolder): Boolean {
        val keychain = keychain() ?: return false
        val isEncrypted = updatedFolder.cseType != "none"
        return database.withTransaction {
            val folder = folderDao.getFolder(updatedFolder.id) ?: return@withTransaction false
            if (updatedFolder.parent in withDescendants(folder.id, folderDao.getFolders())) {
                return@withTransaction false
            }
            val now = now()
            folderDao.insertFolder(
                folder.copy(
                    label = if (isEncrypted) updatedFolder.label
                    else updatedFolder.label.encryptValue(keychain.current, keychain),
                    parent = existingFolder(updatedFolder.parent),
                    revision = newId(),
                    cseType = CSE_TYPE,
                    cseKey = if (isEncrypted) updatedFolder.cseKey else keychain.current,
                    hidden = updatedFolder.hidden,
                    favorite = updatedFolder.favorite,
                    updated = now,
                    edited = updatedFolder.edited.orNow(now)
                )
            )
            true
        }
    }

    /** Deletes a folder and those inside of it. Their entries go to the trash, not away. */
    suspend fun deleteFolder(deletedFolder: DeletedFolder): Boolean = database.withTransaction {
        val folders = folderDao.getFolders()
        if (folders.none { it.id == deletedFolder.id }) return@withTransaction false
        val deletedIds = withDescendants(deletedFolder.id, folders)
        for (password in passwordDao.getPasswords()) {
            if (password.folder in deletedIds) changePassword(password.id) {
                it.copy(trashed = true, folder = FoldersApi.DEFAULT_FOLDER_UUID)
            }
        }
        deletedIds.forEach { folderDao.deleteFolder(it) }
        true
    }

    /** Creates a tag and gives its id, or null if there was an error. */
    suspend fun createTag(newTag: NewTag): String? {
        val new = if (newTag.cseType != "none") newTag else {
            val keychain = keychain() ?: return null
            newTag.encrypt(keychain.current, keychain)
        }
        val tag = Tag(
            id = newId(),
            label = new.label,
            color = new.color,
            cseType = new.cseType,
            cseKey = new.cseKey,
            hidden = new.hidden,
            trashed = false
        )
        tagDao.insertTags(listOf(tag))
        return tag.id
    }

    /**
     * All entries, decrypted.
     *
     * @throws IllegalStateException If one can't be decrypted, instead of leaving it out.
     */
    suspend fun export(): VaultContent {
        val keychain = checkNotNull(keychain()) { "There is no key" }
        return database.withTransaction {
            VaultContent(
                passwords = passwordDao.getPasswords().map {
                    checkNotNull(it.decrypt(keychain)).copy(cseType = "none", cseKey = "")
                },
                folders = folderDao.getFolders().map {
                    checkNotNull(it.decrypt(keychain)).copy(cseType = "none", cseKey = "")
                },
                tags = tagDao.getTags().map {
                    checkNotNull(it.decrypt(keychain)).copy(cseType = "none", cseKey = "")
                }
            )
        }
    }

    /**
     * Adds the entries of a backup. Nothing is deleted, and entries that were changed after the backup
     * was made are left as they are.
     *
     * @return How many passwords were added or changed.
     */
    suspend fun restore(content: VaultContent): Int {
        val keychain = checkNotNull(keychain()) { "There is no key" }
        val key = keychain.current
        return database.withTransaction {
            val savedFolders = folderDao.getFolders().associateBy { it.id }
            val restoredFolders = content.folders
                .filter { it.updated > (savedFolders[it.id]?.updated ?: -1) }
                .map {
                    it.copy(label = it.label.encryptValue(key, keychain), cseType = CSE_TYPE, cseKey = key)
                }
            val folders = withValidParents(
                (savedFolders + restoredFolders.associateBy { it.id }).values.toList()
            )
            for (folder in folders) if (folder != savedFolders[folder.id]) folderDao.insertFolder(folder)

            val savedTags = tagDao.getTags().map { it.id }.toSet()
            tagDao.insertTags(content.tags.filter { it.id !in savedTags }.distinctBy { it.id }.map {
                it.copy(
                    label = it.label.encryptValue(key, keychain),
                    color = it.color.encryptValue(key, keychain),
                    cseType = CSE_TYPE,
                    cseKey = key
                )
            })

            val folderIds = folders.map { it.id }.toSet()
            val savedPasswords = passwordDao.getPasswords().associateBy { it.id }
            val restoredPasswords = content.passwords
                .filter { it.updated > (savedPasswords[it.id]?.updated ?: -1) }
                .distinctBy { it.id }
            for (password in restoredPasswords) passwordDao.insertPassword(
                password.copy(
                    label = password.label.encryptValue(key, keychain),
                    username = password.username.encryptValue(key, keychain),
                    password = password.password.encryptValue(key, keychain),
                    url = password.url.encryptValue(key, keychain),
                    notes = password.notes.encryptValue(key, keychain),
                    customFields = password.customFields.encryptValue(key, keychain),
                    cseType = CSE_TYPE,
                    cseKey = key,
                    hash = "",
                    folder = password.folder.takeIf { it in folderIds } ?: FoldersApi.DEFAULT_FOLDER_UUID
                )
            )
            restoredPasswords.size
        }
    }

    private suspend fun existingFolder(id: String): String =
        if (folderDao.getFolder(id) != null) id else FoldersApi.DEFAULT_FOLDER_UUID

    private fun newId() = UUID.randomUUID().toString()

    private fun now() = (System.currentTimeMillis() / 1000).toInt()

    /** The app sends 0 for entries that were changed right now. */
    private fun Int.orNow(now: Int) = if (this == 0) now else this

    companion object {
        /** Makes the app encrypt everything before saving it, and not keep hashes of passwords. */
        val SETTINGS = ServerSettings(passwordSecurityHash = 0, encryptionCse = 1)

        private const val CSE_TYPE = "CSEv1r1"
        private const val CLIENT = "Android"
        private const val STATUS_NOT_CHECKED = 3

        /** The ids of a folder and of all folders below it. */
        fun withDescendants(id: String, folders: List<Folder>): Set<String> {
            val ids = mutableSetOf(id)
            do {
                val isAdded = ids.addAll(folders.filter { it.parent in ids }.map { it.id })
            } while (isAdded)
            return ids
        }

        /** Moves folders to the top level if their parent is missing or, in the end, themselves. */
        fun withValidParents(folders: List<Folder>): List<Folder> {
            val valid = folders.associateBy { it.id }.toMutableMap()
            for (folder in folders) {
                val seen = mutableSetOf(folder.id)
                var parent = folder.parent
                while (parent != FoldersApi.DEFAULT_FOLDER_UUID) {
                    val next = valid[parent]
                    if (next == null || !seen.add(parent)) {
                        valid[folder.id] = folder.copy(parent = FoldersApi.DEFAULT_FOLDER_UUID)
                        break
                    }
                    parent = next.parent
                }
            }
            return valid.values.toList()
        }
    }
}
