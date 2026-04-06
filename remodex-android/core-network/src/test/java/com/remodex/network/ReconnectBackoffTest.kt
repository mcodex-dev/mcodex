package com.remodex.network

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReconnectBackoffTest {
    @Test
    fun `backoff grows exponentially and caps at five seconds`() {
        val policy = ReconnectPolicy(jitterRatio = 0.0)

        assertEquals(1_000, policy.nextDelayMillis(1))
        assertEquals(2_000, policy.nextDelayMillis(2))
        assertEquals(4_000, policy.nextDelayMillis(3))
        assertEquals(5_000, policy.nextDelayMillis(4))
        assertEquals(5_000, policy.nextDelayMillis(8))
    }

    @Test
    fun `backoff applies jitter within twenty percent window`() {
        val policy = ReconnectPolicy(jitterRatio = 0.2, random = Random(1234))
        val delay = policy.nextDelayMillis(3)

        assertTrue(delay in 3_200..4_800)
    }
}
