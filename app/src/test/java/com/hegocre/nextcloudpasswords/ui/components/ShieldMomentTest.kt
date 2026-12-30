package com.hegocre.nextcloudpasswords.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShieldMomentTest {
    @Test
    fun startsAndEndsWithAWholeShieldAndAnOpenLock() {
        for (time in listOf(0f, 1f)) {
            val moment = ShieldMoment.at(time)
            assertEquals(0f, moment.lineStart, 0.001f)
            assertEquals(1f, moment.lineEnd, 0.001f)
            assertEquals(0f, moment.closed, 0.001f)
        }
    }

    @Test
    fun theLockIsShutBeforeTheLineIsDrawnAgain() {
        assertEquals(1f, ShieldMoment.at(0.3f).closed, 0.001f)
    }

    @Test
    fun theLineNeverRunsBackwards() {
        for (step in 0..200) {
            val moment = ShieldMoment.at(step / 200f)
            assertTrue("at $step", moment.lineStart in 0f..1f && moment.lineEnd in 0f..1f)
            assertTrue("at $step", moment.lineStart <= moment.lineEnd)
        }
    }

    @Test
    fun isShutAndFilledWhenDone() {
        for (time in listOf(0f, 0.12f, 0.5f, 0.66f, 0.9f)) {
            assertEquals(ShieldMoment(closed = 1f, filled = 1f), ShieldMoment.at(time).towardsDone(1f))
            assertEquals(ShieldMoment(closed = 0f, filled = 1f), ShieldMoment.at(time).towardsDone(1f, closedWhenDone = 0f))
        }
    }
}
