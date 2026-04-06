package com.remodex.network

import kotlin.math.min
import kotlin.random.Random

class ReconnectPolicy(
    private val baseDelayMillis: Long = 1_000,
    private val maxDelayMillis: Long = 5_000,
    private val jitterRatio: Double = 0.2,
    private val random: Random = Random.Default,
) {
    fun nextDelayMillis(attempt: Int): Long {
        require(attempt >= 1) { "attempt must be >= 1" }

        val exponential = min(baseDelayMillis * (1L shl (attempt - 1).coerceAtMost(16)), maxDelayMillis)
        val jitterWindow = (exponential * jitterRatio).toLong()
        if (jitterWindow <= 0) {
            return exponential
        }

        val jittered = exponential + random.nextLong(from = -jitterWindow, until = jitterWindow + 1)
        return jittered.coerceAtMost(maxDelayMillis).coerceAtLeast(0)
    }
}
