package com.example.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.R

object CallReminderScheduler {
    const val CHANNEL_ID = "call_reminder_channel"
    private const val REQUEST_CODE = 46361
    const val ONE_HOUR_MILLIS = 60L * 60L * 1000L

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.reminder_channel_desc)
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)
    }

    /**
     * Schedules an inexact allow-while-idle reminder 1 hour from now.
     * Avoids requiring restricted SCHEDULE_EXACT_ALARM permission.
     */
    fun scheduleOneHourReminder(context: Context): Long {
        ensureChannel(context)
        val triggerAt = System.currentTimeMillis() + ONE_HOUR_MILLIS
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = buildPendingIntent(context)
        alarmManager?.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent,
        )
        return triggerAt
    }

    fun cancelReminder(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = buildPendingIntent(context)
        alarmManager?.cancel(pendingIntent)
        pendingIntent.cancel()
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.cancel(CallReminderReceiver.NOTIFICATION_ID)
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, CallReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
