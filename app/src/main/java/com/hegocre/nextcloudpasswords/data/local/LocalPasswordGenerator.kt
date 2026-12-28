package com.hegocre.nextcloudpasswords.data.local

import com.hegocre.nextcloudpasswords.data.password.RequestedPassword
import java.security.SecureRandom

/** Makes random passwords on the phone, for those who have no server to ask for one. */
object LocalPasswordGenerator {
    // Without characters that look alike, for when a password has to be typed: I, l, 1, O and 0
    private const val LOWERCASE = "abcdefghijkmnopqrstuvwxyz"
    private const val UPPERCASE = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val DIGITS = "23456789"
    private const val SYMBOLS = "!#$%&*+-=?@_"

    fun lengthOf(strength: Int): Int = when (strength) {
        RequestedPassword.STRENGTH_LOW -> 12
        RequestedPassword.STRENGTH_STANDARD -> 16
        RequestedPassword.STRENGTH_MEDIUM -> 20
        RequestedPassword.STRENGTH_HIGH -> 24
        else -> 32
    }

    /** A password with at least one character of each chosen kind, which many websites ask for. */
    fun generate(
        strength: Int,
        includeDigits: Boolean,
        includeSymbols: Boolean,
        random: SecureRandom = SecureRandom()
    ): String {
        val kinds = listOfNotNull(
            LOWERCASE,
            UPPERCASE,
            DIGITS.takeIf { includeDigits },
            SYMBOLS.takeIf { includeSymbols }
        )
        val all = kinds.joinToString("")
        val required = kinds.map { it[random.nextInt(it.length)] }
        val others = List(lengthOf(strength) - required.size) { all[random.nextInt(all.length)] }
        return (required + others).shuffled(random).joinToString("")
    }
}
