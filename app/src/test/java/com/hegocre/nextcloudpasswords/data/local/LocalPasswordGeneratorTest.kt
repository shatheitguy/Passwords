package com.hegocre.nextcloudpasswords.data.local

import com.hegocre.nextcloudpasswords.data.password.RequestedPassword
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalPasswordGeneratorTest {
    private val strengths = RequestedPassword.STRENGTH_LOW..RequestedPassword.STRENGTH_ULTRA

    @Test
    fun strongerPasswordsAreLonger() {
        val lengths = strengths.map { LocalPasswordGenerator.generate(it, true, true).length }
        assertEquals(listOf(12, 16, 20, 24, 32), lengths)
    }

    @Test
    fun containsEveryChosenKind() = repeat(500) {
        val password = LocalPasswordGenerator.generate(RequestedPassword.STRENGTH_LOW, true, true)
        assertTrue(password, password.any { it.isLowerCase() })
        assertTrue(password, password.any { it.isUpperCase() })
        assertTrue(password, password.any { it.isDigit() })
        assertTrue(password, password.any { !it.isLetterOrDigit() })
    }

    @Test
    fun containsNothingElse() = repeat(500) {
        val letters = LocalPasswordGenerator.generate(RequestedPassword.STRENGTH_ULTRA, false, false)
        assertTrue(letters, letters.all { it in 'a'..'z' || it in 'A'..'Z' })
        val withDigits = LocalPasswordGenerator.generate(RequestedPassword.STRENGTH_ULTRA, true, false)
        assertTrue(withDigits, withDigits.all { it.isLetterOrDigit() })
    }

    @Test
    fun neverTheSameTwice() {
        val passwords = List(1000) { LocalPasswordGenerator.generate(RequestedPassword.STRENGTH_LOW, true, true) }
        assertEquals(1000, passwords.toSet().size)
    }

    @Test
    fun requiredCharactersAreNotAlwaysInFront() {
        val firstIsDigit = List(500) {
            LocalPasswordGenerator.generate(RequestedPassword.STRENGTH_LOW, true, true).first().isDigit()
        }
        assertTrue(true in firstIsDigit && false in firstIsDigit)
    }
}
