package com.notalarm.app.system.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.notalarm.app.core.database.repository.AlarmRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmContracts.EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0L) return
        val action = intent.action ?: return

        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                notificationHelper.cancelReminderNotification(alarmId)
                alarmScheduler.cancelEscalation(alarmId)

                when (action) {
                    AlarmContracts.ACTION_NOTIF_COMPLETE -> {
                        val alarm = alarmRepository.getAlarmById(alarmId)
                        if (alarm != null && alarm.repeatDaysMask == 0) {
                            alarmRepository.setEnabled(alarmId, false, null)
                            alarmScheduler.cancelAlarm(alarmId)
                        }
                    }

                    AlarmContracts.ACTION_NOTIF_SNOOZE_15 -> {
                        val alarm = alarmRepository.getAlarmById(alarmId) ?: return@launch
                        alarmScheduler.scheduleSnooze(alarm, snoozeMinutes = 15)
                    }

                    AlarmContracts.ACTION_NOTIF_PROMOTE_ALARM -> {
                        val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
                            this.action = AlarmContracts.ACTION_START_ALARM
                            putExtra(AlarmContracts.EXTRA_ALARM_ID, alarmId)
                        }
                        ContextCompat.startForegroundService(context, serviceIntent)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
