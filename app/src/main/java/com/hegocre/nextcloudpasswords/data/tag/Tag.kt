package com.hegocre.nextcloudpasswords.data.tag

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.hegocre.nextcloudpasswords.api.encryption.CSEv1Keychain
import com.hegocre.nextcloudpasswords.utils.crypto.decryptValue
import kotlinx.serialization.Serializable

/**
 * A [Tag Object](https://git.mdns.eu/nextcloud/passwords/-/wikis/Developers/Api/Tag-Api#the-tag-object).
 *
 * @property id The UUID of the tag.
 * @property label User defined name of the tag.
 * @property color Color of the tag, as #RRGGBB.
 * @property cseType Type of the used client side encryption.
 * @property cseKey UUID of the key used for client side encryption.
 * @property hidden Hides the tag in list / find actions.
 * @property trashed True if the tag is in the trash.
 */
@Serializable
@Entity(tableName = "tags")
data class Tag(
    @PrimaryKey
    val id: String,
    val label: String,
    val color: String,
    val cseType: String,
    val cseKey: String,
    val hidden: Boolean,
    val trashed: Boolean
) {
    /** A copy with the encrypted fields decrypted, or null if [keychain] doesn't have the key. */
    fun decrypt(keychain: CSEv1Keychain?): Tag? {
        if (cseType == "none") return this
        if (keychain == null || cseKey !in keychain.keys) return null
        return copy(
            label = label.decryptValue(cseKey, keychain),
            color = color.decryptValue(cseKey, keychain)
        )
    }

    companion object {
        /** The colors for new tags, the same as on the website and in the iPhone app. */
        val COLORS = listOf(
            "#F44336", "#E91E63", "#9C27B0", "#673AB7", "#3F51B5", "#2196F3", "#03A9F4",
            "#00BCD4", "#009688", "#4CAF50", "#8BC34A", "#CDDC39", "#FFEB3B", "#FFC107",
            "#FF9800", "#FF5722", "#795548", "#9E9E9E", "#607D8B"
        )
    }
}
