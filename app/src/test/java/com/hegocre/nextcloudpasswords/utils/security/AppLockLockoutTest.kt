package com.hegocre.nextcloudpasswords.utils.security

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class AppLockLockoutTest {
    @Test
    fun waitGrowsWithEveryWrongPasscodeAfterTheFourth() {
        for (attempts in 0..4) assertEquals(Duration.ZERO, AppLockHelper.lockoutAfter(attempts))
        assertEquals(30.seconds, AppLockHelper.lockoutAfter(5))
        assertEquals(1.minutes, AppLockHelper.lockoutAfter(6))
        assertEquals(8.minutes, AppLockHelper.lockoutAfter(9))
        for (attempts in listOf(10, 11, 50, Int.MAX_VALUE)) {
            assertEquals(15.minutes, AppLockHelper.lockoutAfter(attempts))
        }
    }
}
