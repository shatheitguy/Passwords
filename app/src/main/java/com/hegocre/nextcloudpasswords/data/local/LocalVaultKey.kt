package com.hegocre.nextcloudpasswords.data.local

import android.content.Context
import androidx.core.content.edit
import com.hegocre.nextcloudpasswords.api.encryption.CSEv1Keychain
import com.hegocre.nextcloudpasswords.utils.crypto.KeystoreCipher
import java.security.SecureRandom
import java.util.UUID

/**
 * The key of the entries that are only kept on this phone, see [LocalVault]. It is random, and stored
 * encrypted by a [KeystoreCipher].
 *
 * It has a file of its own, because the encrypted preferences are erased when they can't be read.
 * Without this key, all entries would be lost.
 */
class LocalVaultKey(context: Context, name: String = "local_vault") {
    private val preferences = context.getSharedPreferences(name, Context.MODE_PRIVATE)
    private val cipher = KeystoreCipher("${context.packageName}.$name")

    val exists: Boolean
        get() = preferences.contains(WRAPPED_KEY)

    fun create() {
        check(!exists) { "There is a key already" }
        val key = ByteArray(KEY_BYTES).also { SecureRandom().nextBytes(it) }
        val isSaved = preferences.edit()
            .putString(KEY_ID, UUID.randomUUID().toString())
            .putString(WRAPPED_KEY, cipher.encrypt(key))
            .commit()
        // The preferences keep the key in memory, even if there was no space to save it
        if (!isSaved) delete()
        check(isSaved) { "Could not save the key" }
    }

    /** @throws Exception If there is no key, or the Android Keystore can't decrypt it. */
    fun load(): CSEv1Keychain {
        val id = checkNotNull(preferences.getString(KEY_ID, null)) { "There is no key" }
        val key = cipher.decrypt(checkNotNull(preferences.getString(WRAPPED_KEY, null)))
        return CSEv1Keychain(
            keys = mapOf(id to key.joinToString("") { "%02x".format(it) }),
            current = id
        )
    }

    fun delete() {
        preferences.edit(commit = true) { clear() }
        cipher.deleteKey()
    }

    private companion object {
        const val KEY_BYTES = 32
        const val KEY_ID = "KEY_ID"
        const val WRAPPED_KEY = "WRAPPED_KEY"
    }
}
