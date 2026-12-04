package com.example.connect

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

object SchoolNotificationHelper {

    const val CHANNEL_ID = "school_connect_alerts"
    const val EXTRA_OPEN_CONNECT = "extra_open_school_connect"
    const val EXTRA_TARGET_ROLE = "extra_target_role"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_description)
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postAppNotification(context: Context, notification: AppNotification) {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)
        if (!hasNotificationPermission(appContext)) return

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_CONNECT, true)
            putExtra(EXTRA_TARGET_ROLE, notification.recipientRole)
        }
        val requestCode = (notification.id.toInt() xor notification.recipientRole.hashCode())
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val categoryLabel = when (notification.typeEnum()) {
            NotificationType.STUDENT_ADDED -> "Parent Alert · Student Added"
            NotificationType.COMPLAINT_SENT -> "${notification.senderRoleEnum().label} -> ${notification.recipientRoleEnum().label}"
            NotificationType.COMPLAINT_REPLY -> "Update for ${notification.recipientRoleEnum().label}"
        }

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.school_logo)
            .setContentTitle(notification.title)
            .setContentText(notification.body)
            .setSubText(categoryLabel)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notification.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        runCatching {
            val notifyId = if (notification.id != 0L) {
                notification.id.toInt()
            } else {
                System.currentTimeMillis().toInt()
            }
            NotificationManagerCompat.from(appContext).notify(notifyId, builder.build())
        }
    }
}
