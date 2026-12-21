package com.example.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * FCM-free local notification manager.
 * Works together with real-time SSE and periodic WorkManager background sync.
 */
object AppNotificationHelper {
    const val CHANNEL_MESSAGES = "dark_chat_messages"
    const val CHANNEL_GROUPS = "dark_chat_groups"
    const val CHANNEL_CALLS = "dark_chat_calls"
    const val CHANNEL_UPDATES = "dark_chat_updates"
    const val EXTRA_OPEN_CONVERSATION_ID = "extra_open_conversation_id"
    const val EXTRA_OPEN_INVITE_URL = "extra_open_invite_url"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val channels = listOf(
            NotificationChannel(CHANNEL_MESSAGES, "الرسائل الفردية / Messages", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "New direct Dark Chat messages (SSE / background sync)"
                enableVibration(true)
            },
            NotificationChannel(CHANNEL_GROUPS, "المجموعات والفعاليات / Groups", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Group messages, mentions, and event reminders"
                enableVibration(true)
            },
            NotificationChannel(CHANNEL_CALLS, "المكالمات الواردة / Calls", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Incoming voice and video calls via LiveKit signaling"
                enableVibration(true)
            },
            NotificationChannel(CHANNEL_UPDATES, "القنوات والتحديثات / Updates", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Channel announcements and status updates"
            }
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    private fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showMessageNotification(
        context: Context,
        conversationId: String,
        title: String,
        body: String,
        isGroup: Boolean = false
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_CONVERSATION_ID, conversationId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            conversationId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = if (isGroup) CHANNEL_GROUPS else CHANNEL_MESSAGES
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_darkchat)
            .setContentTitle(title.ifBlank { "Dark Chat" })
            .setContentText(body.ifBlank { "رسالة جديدة" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(body.ifBlank { "رسالة جديدة" }))
            .setPriority(if (isGroup) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(conversationId.hashCode(), notification)
        }
    }

    fun showIncomingCallNotification(
        context: Context,
        callId: String,
        peerName: String,
        callType: String
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            callId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val label = if (callType == "video") "مكالمة فيديو واردة • Incoming video" else "مكالمة صوتية واردة • Incoming voice"
        val notification = NotificationCompat.Builder(context, CHANNEL_CALLS)
            .setSmallIcon(R.drawable.ic_stat_darkchat)
            .setContentTitle(peerName.ifBlank { "Dark Chat" })
            .setContentText(label)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(callId.hashCode(), notification)
        }
    }
}
