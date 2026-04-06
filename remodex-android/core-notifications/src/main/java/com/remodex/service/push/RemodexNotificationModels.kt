package com.remodex.service.push

const val EXTRA_NAVIGATE_TO = "navigate_to"
internal const val EXTRA_SOURCE = "source"
const val EXTRA_THREAD_ID = "threadId"
const val EXTRA_TURN_ID = "turnId"
internal const val EXTRA_RESULT = "result"
private const val DESTINATION_TURN = "turn"

enum class RemodexNotificationSource(val wireValue: String) {
    RunCompletion("codex.runCompletion"),
    StructuredUserInput("codex.structuredUserInput"),
}

enum class RemodexRunCompletionResult(val wireValue: String) {
    Completed("completed"),
    Failed("failed"),
}

data class NotificationNavigationTarget(
    val threadId: String,
    val turnId: String?,
) {
    val route: String = "turn/$threadId"

    fun extras(): Map<String, String> = buildMap {
        put(EXTRA_NAVIGATE_TO, DESTINATION_TURN)
        put(EXTRA_THREAD_ID, threadId)
        turnId?.let { put(EXTRA_TURN_ID, it) }
    }

    companion object {
        fun fromValues(destination: String?, threadId: String?, turnId: String?): NotificationNavigationTarget? {
            if (destination?.trim() != DESTINATION_TURN) {
                return null
            }

            val normalizedThreadId = threadId?.trim().orEmpty()
            if (normalizedThreadId.isEmpty()) {
                return null
            }

            val normalizedTurnId = turnId?.trim()?.takeIf { it.isNotEmpty() }
            return NotificationNavigationTarget(
                threadId = normalizedThreadId,
                turnId = normalizedTurnId,
            )
        }
    }
}

data class RemodexNotificationPayload(
    val source: RemodexNotificationSource,
    val threadId: String,
    val turnId: String?,
    val result: RemodexRunCompletionResult? = null,
) {
    val navigationTarget: NotificationNavigationTarget
        get() = NotificationNavigationTarget(threadId = threadId, turnId = turnId)

    companion object {
        fun fromRemoteData(data: Map<String, String>): RemodexNotificationPayload? {
            val source = parseSource(data)
            val threadId = data[EXTRA_THREAD_ID]?.trim().orEmpty()
            if (threadId.isEmpty()) {
                return null
            }

            val turnId = data[EXTRA_TURN_ID]?.trim()?.takeIf { it.isNotEmpty() }
            return when (source) {
                RemodexNotificationSource.RunCompletion -> RemodexNotificationPayload(
                    source = source,
                    threadId = threadId,
                    turnId = turnId,
                    result = parseResult(data[EXTRA_RESULT]),
                )

                RemodexNotificationSource.StructuredUserInput -> RemodexNotificationPayload(
                    source = source,
                    threadId = threadId,
                    turnId = turnId,
                )
            }
        }

        private fun parseSource(data: Map<String, String>): RemodexNotificationSource {
            return when (data[EXTRA_SOURCE]?.trim()) {
                RemodexNotificationSource.StructuredUserInput.wireValue -> RemodexNotificationSource.StructuredUserInput
                RemodexNotificationSource.RunCompletion.wireValue -> RemodexNotificationSource.RunCompletion
                else -> when (data["type"]?.trim()) {
                    "needs_attention" -> RemodexNotificationSource.StructuredUserInput
                    else -> RemodexNotificationSource.RunCompletion
                }
            }
        }

        private fun parseResult(value: String?): RemodexRunCompletionResult {
            return when (value?.trim()) {
                RemodexRunCompletionResult.Failed.wireValue -> RemodexRunCompletionResult.Failed
                else -> RemodexRunCompletionResult.Completed
            }
        }
    }
}

internal data class RemodexNotificationDisplaySpec(
    val channelId: String,
    val notificationId: Int,
    val title: String,
    val body: String,
    val priority: Int,
    val navigationTarget: NotificationNavigationTarget?,
    val source: RemodexNotificationSource?,
    val result: RemodexRunCompletionResult?,
)

internal fun createNotificationDisplaySpec(
    data: Map<String, String>,
    remoteTitle: String?,
    remoteBody: String?,
): RemodexNotificationDisplaySpec? {
    val payload = RemodexNotificationPayload.fromRemoteData(data)
    if (payload == null) {
        val title = remoteTitle?.trim().orEmpty()
        val body = remoteBody?.trim().orEmpty()
        if (title.isEmpty() && body.isEmpty()) {
            return null
        }
        return RemodexNotificationDisplaySpec(
            channelId = RemodexMessagingService.CHANNEL_GENERAL,
            notificationId = genericNotificationId(title, body),
            title = title.ifEmpty { "Remodex" },
            body = body.ifEmpty { "Open Remodex to review the latest update." },
            priority = androidx.core.app.NotificationCompat.PRIORITY_DEFAULT,
            navigationTarget = null,
            source = null,
            result = null,
        )
    }

    val (channelId, priority) = when (payload.source) {
        RemodexNotificationSource.RunCompletion -> RemodexMessagingService.CHANNEL_TURN_COMPLETED to androidx.core.app.NotificationCompat.PRIORITY_DEFAULT
        RemodexNotificationSource.StructuredUserInput -> RemodexMessagingService.CHANNEL_NEEDS_ATTENTION to androidx.core.app.NotificationCompat.PRIORITY_HIGH
    }

    val fallbackTitle = when (payload.source) {
        RemodexNotificationSource.RunCompletion -> when (payload.result) {
            RemodexRunCompletionResult.Failed -> "Codex needs attention"
            else -> "Codex completed"
        }

        RemodexNotificationSource.StructuredUserInput -> "Needs your attention"
    }
    val fallbackBody = when (payload.source) {
        RemodexNotificationSource.RunCompletion -> when (payload.result) {
            RemodexRunCompletionResult.Failed -> "A run failed. Tap to review the thread."
            else -> "Your task is finished."
        }

        RemodexNotificationSource.StructuredUserInput -> "Codex needs your input to continue."
    }

    return RemodexNotificationDisplaySpec(
        channelId = channelId,
        notificationId = notificationIdFor(payload),
        title = remoteTitle?.trim().takeUnless { it.isNullOrEmpty() } ?: fallbackTitle,
        body = remoteBody?.trim().takeUnless { it.isNullOrEmpty() } ?: fallbackBody,
        priority = priority,
        navigationTarget = payload.navigationTarget,
        source = payload.source,
        result = payload.result,
    )
}

private fun notificationIdFor(payload: RemodexNotificationPayload): Int {
    return listOf(
        payload.source.wireValue,
        payload.threadId,
        payload.turnId.orEmpty(),
        payload.result?.wireValue.orEmpty(),
    ).joinToString("|").hashCode()
}

private fun genericNotificationId(title: String, body: String): Int {
    return listOf(title, body).joinToString("|").hashCode()
}
