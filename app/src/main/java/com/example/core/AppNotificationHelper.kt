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

object AppNotificationHelper {
    const val CHANNEL_MESSAGES = "digital_chat_messages"
    const val CHANNEL_GROUPS = "digital_chat_groups"
    const val CHANNEL_CALLS = "digital_chat_calls"
    const val CHANNEL_UPDATES = "digital_chat_updates"
    const val EXTRA_OPEN_CONVERSATION_ID = "extra_open_conversation_id"
    const val EXTRA_OPEN_INVITE_URL = "extra_open_invite_url"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val channels = listOf(
            NotificationChannel(CHANNEL_MESSAGES, "الرسائل / Messages", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "إشعارات الرسائل المباشرة الجديدة"
                enableVibration(true)
            },
            NotificationChannel(CHANNEL_GROUPS, "المجموعات / Groups", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "إشعارات رسائل المجموعات والفعاليات"
                enableVibration(true)
            },
            NotificationChannel(CHANNEL_CALLS, "المكالمات / Calls", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "تنبيهات المكالمات الصوتية والمرئية الواردة"
                enableVibration(true)
            },
            NotificationChannel(CHANNEL_UPDATES, "التحديثات / Updates", NotificationManager.IMPORTANCE_LOW).apply {
                description = "تنبيهات القنوات والتحديثات"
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
        isGroup: Boolean = false,
        vibrate: Boolean = true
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
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_darkchat)
            .setContentTitle(title.ifBlank { "ديجيتال شات" })
            .setContentText(body.ifBlank { "رسالة جديدة" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(body.ifBlank { "رسالة جديدة" }))
            .setPriority(if (isGroup) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (!vibrate) {
            builder.setSilent(true)
            builder.setVibrate(null)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(conversationId.hashCode(), builder.build())
        }
    }

    fun showIncomingCallNotification(
        context: Context,
        callId: String,
        peerName: String,
        callType: String,
        vibrate: Boolean = true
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
        val builder = NotificationCompat.Builder(context, CHANNEL_CALLS)
            .setSmallIcon(R.drawable.ic_stat_darkchat)
            .setContentTitle(peerName.ifBlank { "ديجيتال شات" })
            .setContentText(label)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (!vibrate) {
            builder.setSilent(true)
            builder.setVibrate(null)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(callId.hashCode(), builder.build())
        }
    }
}
