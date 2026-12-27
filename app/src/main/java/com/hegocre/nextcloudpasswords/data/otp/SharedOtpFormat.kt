package com.hegocre.nextcloudpasswords.data.otp

import com.hegocre.nextcloudpasswords.data.otp.OTP.Companion.isValidSecret
import com.hegocre.nextcloudpasswords.data.password.CustomField
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/*
 * The iPhone app and this app keep the one-time code in the same field, but the iPhone app is strict
 * about its contents. Codes saved by other Android versions have no "type", so the iPhone app does
 * not show them, and drops them when the entry is saved there.
 */

/**
 * These fields with the one-time code rewritten so that the iPhone app can read it, or null if there
 * is nothing to rewrite. The code itself stays the same.
 */
fun List<CustomField>.withOtpReadableOnIphone(): List<CustomField>? {
    val index = indexOfFirst { it.label == OTP.CUSTOM_FIELD_LABEL }
    val field = getOrNull(index) ?: return null
    if (field.isOtpReadableOnIphone()) return null

    val otp = try {
        Json.decodeFromString<OTP>(field.value)
    } catch (_: IllegalArgumentException) {
        return null
    }
    // Anything else would not give the same codes on both
    if (!otp.secret.isValidSecret()) return null

    val rewritten = CustomField(
        label = OTP.CUSTOM_FIELD_LABEL,
        type = CustomField.TYPE_DATA,
        value = Json.encodeToString(otp)
    )
    return if (rewritten.isOtpReadableOnIphone()) toMutableList().apply { set(index, rewritten) } else null
}

/** Follows `OTP.init(from:)` and `CustomField.isOtpField` of the iPhone app. */
internal fun CustomField.isOtpReadableOnIphone(): Boolean {
    if (type != CustomField.TYPE_DATA) return false
    val json = try {
        Json.parseToJsonElement(value).jsonObject
    } catch (_: IllegalArgumentException) {
        return false
    }

    if (json.string("type") !in listOf(OTP.Companion.Type.TOTP, OTP.Companion.Type.HOTP)) return false
    if (json.string("secret")?.uppercase()?.matches(Regex("[A-Z2-7=]+")) != true) return false
    return json.isAbsentOr("algorithm") { it.isString && it.content in listOf("SHA1", "SHA256", "SHA512") }
            && json.isAbsentOr("digits") { it.intOrNull in 6..8 }
            && json.isAbsentOr("counter") { (it.longOrNull ?: -1) >= 0 }
            && json.isAbsentOr("period") { (it.intOrNull ?: 0) > 0 }
}

private fun JsonObject.string(key: String) = (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content

private fun JsonObject.isAbsentOr(key: String, check: (JsonPrimitive) -> Boolean): Boolean =
    when (val value = get(key)) {
        null, JsonNull -> true
        is JsonPrimitive -> check(value)
        else -> false
    }
