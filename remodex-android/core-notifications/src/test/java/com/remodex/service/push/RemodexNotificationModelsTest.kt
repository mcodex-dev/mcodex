package com.remodex.service.push

import androidx.core.app.NotificationCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RemodexNotificationModelsTest {
    @Test
    fun `run completion payload uses production schema`() {
        val payload = RemodexNotificationPayload.fromRemoteData(
            mapOf(
                EXTRA_SOURCE to RemodexNotificationSource.RunCompletion.wireValue,
                EXTRA_THREAD_ID to "thread-1",
                EXTRA_TURN_ID to "turn-9",
                EXTRA_RESULT to RemodexRunCompletionResult.Completed.wireValue,
            ),
        )

        assertNotNull(payload)
        assertEquals(RemodexNotificationSource.RunCompletion, payload?.source)
        assertEquals(RemodexRunCompletionResult.Completed, payload?.result)
        assertEquals("turn/thread-1", payload?.navigationTarget?.route)
    }

    @Test
    fun `structured input payload maps to attention channel`() {
        val displaySpec = createNotificationDisplaySpec(
            data = mapOf(
                EXTRA_SOURCE to RemodexNotificationSource.StructuredUserInput.wireValue,
                EXTRA_THREAD_ID to "thread-2",
            ),
            remoteTitle = null,
            remoteBody = null,
        )

        assertEquals(RemodexMessagingService.CHANNEL_NEEDS_ATTENTION, displaySpec?.channelId)
        assertEquals(NotificationCompat.PRIORITY_HIGH, displaySpec?.priority)
    }

    @Test
    fun `missing thread id is rejected`() {
        val payload = RemodexNotificationPayload.fromRemoteData(
            mapOf(EXTRA_SOURCE to RemodexNotificationSource.RunCompletion.wireValue),
        )

        assertNull(payload)
    }

    @Test
    fun `navigation target only resolves turn destination`() {
        assertNull(NotificationNavigationTarget.fromValues(destination = "home", threadId = "thread-3", turnId = null))
        assertEquals(
            "turn/thread-3",
            NotificationNavigationTarget.fromValues(destination = "turn", threadId = "thread-3", turnId = "turn-1")?.route,
        )
    }
}
