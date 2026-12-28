package com.hegocre.nextcloudpasswords.data.otp

import com.hegocre.nextcloudpasswords.data.password.CustomField
import kotlinx.serialization.json.Json

/**
 * The code to use now for a login with the given [customFields] JSON.
 *
 * @return The code and the time it expires, in epoch milliseconds. The time is null for
 * counter-based codes, and both are null if there is no usable code.
 */
fun currentOtp(customFields: String): Pair<String?, Long?> {
    return try {
        CustomField.listFrom(customFields)
            .find { it.label == OTP.CUSTOM_FIELD_LABEL }
            ?.let { Json.decodeFromString<OTP>(it.value).getCurrent() }
    } catch (_: Exception) {
        null
    } ?: Pair(null, null)
}
