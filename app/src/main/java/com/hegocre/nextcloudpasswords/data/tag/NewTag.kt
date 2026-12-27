package com.hegocre.nextcloudpasswords.data.tag

import com.hegocre.nextcloudpasswords.api.encryption.CSEv1Keychain
import com.hegocre.nextcloudpasswords.utils.crypto.encryptValue
import kotlinx.serialization.Serializable

/** What the server needs to create a [Tag]. [edited] is a Unix timestamp. */
@Serializable
data class NewTag(
    val label: String,
    val color: String,
    val cseType: String,
    val cseKey: String,
    val edited: Int,
    val hidden: Boolean,
    val favorite: Boolean
) {
    fun encrypt(cseKey: String, keychain: CSEv1Keychain): NewTag = copy(
        label = label.encryptValue(cseKey, keychain),
        color = color.encryptValue(cseKey, keychain),
        cseType = "CSEv1r1",
        cseKey = cseKey
    )
}
