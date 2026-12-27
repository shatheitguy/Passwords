package com.hegocre.nextcloudpasswords.services.autofill

private val otpHints = setOf("2faAppOTPCode", "smsOTPCode", "one-time-code")

/** Words that mark a one-time code field, as whole words so that "hotpink" or "photo" don't count. */
private val otpWords = Regex(
    "(^|[^a-z])(otp|totp|2fa|mfa|tfa)(code|pin|token|input|field)?([^a-z]|$)" +
            "|one[-_ ]?time[-_ ]?(code|pass)" +
            "|two[-_ ]?(factor|step)" +
            "|authenticat(or|ion)[-_ ]?(app[-_ ]?)?code" +
            "|verification[-_ ]?code"
)

private val camelCaseBoundary = Regex("([a-z])([A-Z])")

private fun String.namesOtp() =
    otpWords.containsMatchIn(replace(camelCaseBoundary, "$1_$2").lowercase())

/**
 * Whether a text field asks for a one-time code. Codes sent by e-mail are left alone, as the saved
 * login can't know them.
 *
 * @param autofillHints Hints given by the app or by the browser (from the autocomplete attribute).
 * @param htmlAttributes Attributes of the HTML element, for fields in a web page.
 * @param idEntry Resource name of the view, for fields in an app.
 * @param hint Placeholder text shown in the field.
 */
internal fun isOtpField(
    autofillHints: List<String>,
    htmlAttributes: List<Pair<String, String>>,
    idEntry: String?,
    hint: String?
): Boolean {
    if (autofillHints.any { it in otpHints || it.startsWith("smsOTPCode") }) return true
    if (autofillHints.any { it.startsWith("emailOTPCode") }) return false
    if (autofillHints.isNotEmpty()) return autofillHints.any { it.namesOtp() }

    fun attribute(name: String) =
        htmlAttributes.firstOrNull { it.first.equals(name, ignoreCase = true) }?.second

    if (attribute("autocomplete")?.contains("one-time-code", ignoreCase = true) == true) return true

    return listOfNotNull(attribute("name"), attribute("id"), idEntry, hint).any { it.namesOtp() }
}

/** Splits [code] over [fieldCount] fields: pages often use one box per digit. */
internal fun splitOtp(code: String, fieldCount: Int): List<String?> = when (fieldCount) {
    code.length -> code.map { it.toString() }
    else -> List(fieldCount) { index -> code.takeIf { index == 0 } }
}
