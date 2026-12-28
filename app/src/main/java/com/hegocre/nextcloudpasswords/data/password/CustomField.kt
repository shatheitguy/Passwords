package com.hegocre.nextcloudpasswords.data.password

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Data class representing a custom field of a [Password].
 *
 * @property label The name of the field.
 * @property type The [field type](https://git.mdns.eu/nextcloud/passwords/-/wikis/Developers/Api/Password-Api#field-types).
 * @property value The value for the field.
 */
@Serializable
data class CustomField(
    val label: String,
    val type: String,
    val value: String
) {
    /**
     * Whether this field holds a secret value. Secret fields are masked in the UI and
     * should be marked as sensitive when copied, so the system keeps them out of the
     * clipboard preview and history (Android 13+), just like the account password.
     */
    val isSensitive: Boolean
        get() = type == TYPE_SECRET

    companion object {
        const val TYPE_TEXT = "text"
        const val TYPE_SECRET = "secret"
        const val TYPE_EMAIL = "email"
        const val TYPE_URL = "url"
        const val TYPE_FILE = "file"
        const val TYPE_DATA = "data"

        /**
         * Reads the custom fields of a [Password] by the same rules as the iPhone app: fields without a
         * label, type or value are left out instead of losing all of them, and the form that old servers
         * used, an object with the labels as names, is still understood.
         */
        fun listFrom(json: String): List<CustomField> {
            val fields = try {
                Json.parseToJsonElement(json)
            } catch (_: IllegalArgumentException) {
                return emptyList()
            }
            return when (fields) {
                is JsonArray -> fields.mapNotNull { it.toCustomField() }
                is JsonObject -> fields.mapNotNull { (name, field) ->
                    // Names of hidden fields started with an underscore
                    if (name.startsWith("_")) field.toCustomField(name.drop(1), TYPE_DATA)
                    else field.toCustomField(name)
                }
                else -> emptyList()
            }
        }

        private fun JsonElement.toCustomField(label: String? = null, type: String? = null): CustomField? {
            val field = this as? JsonObject ?: return null
            fun string(key: String) = (field[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
            return CustomField(
                label = label ?: string("label") ?: return null,
                type = type ?: string("type") ?: return null,
                value = string("value") ?: return null
            )
        }
    }
}
