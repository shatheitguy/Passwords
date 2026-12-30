package com.hegocre.nextcloudpasswords.utils.common

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompleteAllTest {
    /** Fails a few times before it works. */
    private class Step(private val failures: Int) : suspend () -> Boolean {
        var calls = 0
        override suspend fun invoke() = ++calls > failures
    }

    @Test
    fun everythingWorks() {
        val steps = listOf(Step(0), Step(0))
        assertTrue(runBlocking { completeAll(steps[0], steps[1]) })
        assertEquals(listOf(1, 1), steps.map { it.calls })
    }

    @Test
    fun onlyWhatFailedIsTriedAgain() {
        val steps = listOf(Step(1), Step(0), Step(2))
        assertTrue(runBlocking { completeAll(steps[0], steps[1], steps[2]) })
        assertEquals(listOf(2, 1, 3), steps.map { it.calls })
    }

    @Test
    fun givesUpAfterThreeTimes() {
        val steps = listOf(Step(9), Step(0))
        assertFalse(runBlocking { completeAll(steps[0], steps[1]) })
        assertEquals(listOf(3, 1), steps.map { it.calls })
    }

    @Test
    fun withoutAnyConnectionItIsNotTriedAgain() {
        val steps = listOf(Step(9), Step(9))
        assertFalse(runBlocking { completeAll(steps[0], steps[1]) })
        assertEquals(listOf(1, 1), steps.map { it.calls })
    }
}
