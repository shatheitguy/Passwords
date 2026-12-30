package com.hegocre.nextcloudpasswords.utils.common

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

private const val MAX_ATTEMPTS = 3
private const val RETRY_MILLIS = 1_000L

/**
 * Does all [steps] at the same time. Those that fail are tried again, because a single answer can get
 * lost on the way. If nothing works at all there is no connection, and trying again would only take
 * longer.
 *
 * @param steps Each returns whether it worked.
 * @return Whether every step worked in the end.
 */
suspend fun completeAll(vararg steps: suspend () -> Boolean): Boolean {
    var remaining = steps.toList()
    repeat(MAX_ATTEMPTS) { attempt ->
        if (attempt > 0) delay(RETRY_MILLIS)
        val current = remaining
        val worked = coroutineScope { current.map { step -> async { step() } }.awaitAll() }
        remaining = current.filterIndexed { index, _ -> !worked[index] }
        if (remaining.isEmpty()) return true
        if (remaining.size == steps.size) return false
    }
    return false
}
