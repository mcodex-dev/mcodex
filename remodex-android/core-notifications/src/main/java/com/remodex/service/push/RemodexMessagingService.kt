package com.remodex.service.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.ActivityManager
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class RemodexMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var notificationManager: NotificationManagerCompat

    @Inject
    lateinit var androidNotificationManager: NotificationManager

    @Inject
    lateinit var pushTokenStore: PushTokenStore

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        pushTokenStore.storeToken(token)
        Timber.d("Stored refreshed FCM token")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val displaySpec = createNotificationDisplaySpec(
            data = message.data,
            remoteTitle = message.notification?.title,
            remoteBody = message.notification?.body,
        ) ?: return

        if (isAppInForeground()) {
            Timber.d("Skipping system notification while app is in foreground")
            return
        }

        if (!notificationManager.areNotificationsEnabled()) {
            Timber.d("Skipping system notification because notifications are disabled")
            return
        }

        ensureNotificationChannels()
        showNotification(displaySpec)
    }

    private fun showNotification(displaySpec: RemodexNotificationDisplaySpec) {
        val pendingIntent = displaySpec.navigationTarget?.let { target ->
            PendingIntent.getActivity(
                this,
                displaySpec.notificationId,
                buildLaunchIntent(target, displaySpec.source, displaySpec.result),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val notification = NotificationCompat.Builder(this, displaySpec.channelId)
            .setSmallIcon(
                if (displaySpec.priority == NotificationCompat.PRIORITY_HIGH) {
                    android.R.drawable.ic_dialog_alert
                } else {
                    android.R.drawable.ic_dialog_info
                },
            )
            .setContentTitle(displaySpec.title)
            .setContentText(displaySpec.body)
            .setPriority(displaySpec.priority)
            .setAutoCancel(true)
            .apply {
                pendingIntent?.let(::setContentIntent)
            }
            .build()

        notificationManager.notify(displaySpec.notificationId, notification)
    }

    private fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            androidNotificationManager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_TURN_COMPLETED,
                    "Completed Tasks",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Notifications when Codex completes a task"
                },
            )
            androidNotificationManager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_NEEDS_ATTENTION,
                    "Needs Attention",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Notifications when Codex needs your input"
                },
            )
            androidNotificationManager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_GENERAL,
                    "General",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "General notifications from Remodex"
                },
            )
        }
    }

    private fun buildLaunchIntent(
        target: NotificationNavigationTarget,
        source: RemodexNotificationSource?,
        result: RemodexRunCompletionResult?,
    ): Intent {
        return packageManager.getLaunchIntentForPackage(packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            target.extras().forEach { (key, value) -> putExtra(key, value) }
            source?.let { putExtra(EXTRA_SOURCE, it.wireValue) }
            result?.let { putExtra(EXTRA_RESULT, it.wireValue) }
        } ?: Intent(Intent.ACTION_MAIN).apply {
            setPackage(packageName)
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            target.extras().forEach { (key, value) -> putExtra(key, value) }
            source?.let { putExtra(EXTRA_SOURCE, it.wireValue) }
            result?.let { putExtra(EXTRA_RESULT, it.wireValue) }
        }
    }

    private fun isAppInForeground(): Boolean {
        val processInfo = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(processInfo)
        return processInfo.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }

    companion object {
        const val CHANNEL_TURN_COMPLETED = "turn_completed"
        const val CHANNEL_NEEDS_ATTENTION = "needs_attention"
        const val CHANNEL_GENERAL = "general"
    }
}
