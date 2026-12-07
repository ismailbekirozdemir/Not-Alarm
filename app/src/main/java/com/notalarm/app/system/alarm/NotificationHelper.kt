package com.notalarm.app.system.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.notalarm.app.MainActivity
import com.notalarm.app.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureChannelsCreated() {
        val alarmChannel = NotificationChannel(
            CHANNEL_ALARMS_URGENT,
            "Alarmlar",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Tam ekran çalan alarmlar"
            setSound(null, null)
            enableVibration(false)
            enableLights(true)
            setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val reminderStandard = NotificationChannel(
            CHANNEL_REMINDERS_STANDARD,
            "Hatırlatıcılar",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Sesli ve aksiyonlu not ve rutin hatırlatıcıları"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val reminderSilent = NotificationChannel(
            CHANNEL_REMINDERS_SILENT,
            "Sessiz Hatırlatıcılar",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Sessiz bilgilendirme hatırlatıcıları"
        }

        val routineChannel = NotificationChannel(
            CHANNEL_ROUTINE_ACTIVE,
            "Aktif Rutinler",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Devam eden rutin zamanlayıcısı"
        }

        manager.createNotificationChannels(
            listOf(alarmChannel, reminderStandard, reminderSilent, routineChannel)
        )
    }

    fun buildAlarmForegroundNotification(
        alarmId: Long,
        label: String,
        hour: Int,
        minute: Int,
        noteSnippet: String?
    ): Notification {
        ensureChannelsCreated()
        val ringIntent = Intent(context, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(AlarmContracts.EXTRA_ALARM_ID, alarmId)
        }
        val ringPending = PendingIntent.getActivity(
            context,
            (alarmId * 10 + 3).toInt(),
            ringIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, AlarmForegroundService::class.java).apply {
            action = AlarmContracts.ACTION_SNOOZE_ALARM
            putExtra(AlarmContracts.EXTRA_ALARM_ID, alarmId)
        }
        val snoozePending = PendingIntent.getService(
            context,
            (alarmId * 10 + 4).toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeText = String.format(Locale.US, "%02d:%02d", hour, minute)
        val title = if (label.isNotBlank()) "$timeText • $label" else "$timeText • Alarm"
        val body = noteSnippet?.takeIf { it.isNotBlank() } ?: "Kapatmak veya ertelemek için dokunun"

        return NotificationCompat.Builder(context, CHANNEL_ALARMS_URGENT)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setTicker(title)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(ringPending)
            .setFullScreenIntent(ringPending, true)
            .addAction(0, "Ertele", snoozePending)
            .addAction(0, "Aç", ringPending)
            .build()
    }

    fun showReminderNotification(
        alarmId: Long,
        title: String,
        body: String,
        noteId: Long?,
        escalateAfterMinutes: Int?
    ) {
        ensureChannelsCreated()
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (noteId != null) {
                putExtra(AlarmContracts.EXTRA_OPEN_NOTE_ID, noteId)
            }
        }
        val contentPending = PendingIntent.getActivity(
            context,
            (alarmId * 10 + 5).toInt(),
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = AlarmContracts.ACTION_NOTIF_COMPLETE
            putExtra(AlarmContracts.EXTRA_ALARM_ID, alarmId)
        }
        val completePending = PendingIntent.getBroadcast(
            context,
            (alarmId * 10 + 6).toInt(),
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = AlarmContracts.ACTION_NOTIF_SNOOZE_15
            putExtra(AlarmContracts.EXTRA_ALARM_ID, alarmId)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            (alarmId * 10 + 7).toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val promoteIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = AlarmContracts.ACTION_NOTIF_PROMOTE_ALARM
            putExtra(AlarmContracts.EXTRA_ALARM_ID, alarmId)
        }
        val promotePending = PendingIntent.getBroadcast(
            context,
            (alarmId * 10 + 8).toInt(),
            promoteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val finalBody = if (escalateAfterMinutes != null) {
            "$body ($escalateAfterMinutes dk içinde işlem yapılmazsa alarm çalar)"
        } else {
            body
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS_STANDARD)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(finalBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(finalBody))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .addAction(0, "Tamamla", completePending)
            .addAction(0, "15 dk Ertele", snoozePending)
            .addAction(0, "Alarma Çevir", promotePending)
            .build()

        runCatching {
            manager.notify(reminderNotificationId(alarmId), notification)
        }
    }

    fun cancelReminderNotification(alarmId: Long) {
        manager.cancel(reminderNotificationId(alarmId))
    }

    fun cancelAlarmNotification(alarmId: Long) {
        manager.cancel(alarmForegroundNotificationId(alarmId))
    }

    fun showMissedAlarmNotification(
        alarmId: Long,
        label: String,
        hour: Int,
        minute: Int
    ) {
        ensureChannelsCreated()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            (alarmId * 10 + 11).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val timeText = String.format(Locale.US, "%02d:%02d", hour, minute)
        val title = if (label.isNotBlank()) "Kaçırılan Alarm — $timeText • $label" else "Kaçırılan Alarm — $timeText"
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS_STANDARD)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText("Pil tasarrufu için 10 dakika sonunda otomatik susturuldu")
            .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        runCatching {
            manager.notify(missedNotificationId(alarmId), notification)
        }
    }

    companion object {
        const val CHANNEL_ALARMS_URGENT = "alarms_ringing_v2"
        const val CHANNEL_REMINDERS_STANDARD = "reminders_standard"
        const val CHANNEL_REMINDERS_SILENT = "reminders_silent"
        const val CHANNEL_ROUTINE_ACTIVE = "routine_active"

        fun alarmForegroundNotificationId(alarmId: Long): Int = (10_000 + (alarmId % 50_000)).toInt()
        fun reminderNotificationId(alarmId: Long): Int = (70_000 + (alarmId % 50_000)).toInt()
        fun missedNotificationId(alarmId: Long): Int = (130_000 + (alarmId % 50_000)).toInt()
    }
}
