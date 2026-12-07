package com.notalarm.app.system.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import androidx.core.content.ContextCompat
import com.notalarm.app.core.database.repository.AlarmRepository
import com.notalarm.app.core.database.repository.NoteRepository
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.domain.alarm.NextTriggerCalculator
import com.notalarm.app.system.alarm.DirectBootAlarmMirror.Companion.toFallbackEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var noteRepository: NoteRepository
    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var directBootMirror: DirectBootAlarmMirror
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmContracts.ACTION_ALARM_TRIGGER) return
        val alarmId = intent.getLongExtra(AlarmContracts.EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0L) return
        val isEscalation = intent.getBooleanExtra(AlarmContracts.EXTRA_IS_ESCALATION, false)

        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
                val unlocked = userManager.isUserUnlocked

                val alarm = if (unlocked) {
                    alarmRepository.getAlarmById(alarmId)
                } else {
                    directBootMirror.findEntry(alarmId)?.toFallbackEntity()
                } ?: return@launch

                if (!alarm.isEnabled && !isEscalation) return@launch

                if (alarm.deliveryType == AlarmDeliveryType.ALARM || isEscalation) {
                    alarmScheduler.cancelEscalation(alarmId)
                    notificationHelper.cancelReminderNotification(alarmId)
                    val linkedNote = if (unlocked && alarm.noteId != null) {
                        noteRepository.getNoteById(alarm.noteId)
                    } else {
                        null
                    }
                    val noteSnippet = linkedNote?.note?.title?.ifBlank {
                        linkedNote.note.body.ifBlank {
                            linkedNote.checklistItems.firstOrNull()?.text.orEmpty()
                        }
                    }?.takeIf { it.isNotBlank() }

                    val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
                        action = AlarmContracts.ACTION_START_ALARM
                        putExtra(AlarmContracts.EXTRA_ALARM_ID, alarmId)
                        putExtra(AlarmContracts.EXTRA_ALARM_LABEL, alarm.label)
                        putExtra(AlarmContracts.EXTRA_ALARM_HOUR, alarm.hour)
                        putExtra(AlarmContracts.EXTRA_ALARM_MINUTE, alarm.minute)
                        if (noteSnippet != null) {
                            putExtra(AlarmContracts.EXTRA_NOTE_SNIPPET, noteSnippet)
                        }
                    }
                    ContextCompat.startForegroundService(context, serviceIntent)
                } else {
                    val linkedNote = if (unlocked && alarm.noteId != null) {
                        noteRepository.getNoteById(alarm.noteId)
                    } else {
                        null
                    }
                    val title = alarm.label.ifBlank { linkedNote?.note?.title?.ifBlank { null } ?: "Hatırlatıcı" }
                    val body = linkedNote?.note?.body?.takeIf { it.isNotBlank() }
                        ?: linkedNote?.checklistItems?.take(2)?.joinToString(" • ") { it.text }
                            ?.takeIf { it.isNotBlank() }
                        ?: "Planlanan hatırlatıcı zamanı geldi"

                    notificationHelper.showReminderNotification(
                        alarmId = alarmId,
                        title = title,
                        body = body,
                        noteId = alarm.noteId,
                        escalateAfterMinutes = alarm.escalateAfterMinutes
                    )

                    if (alarm.escalateAfterMinutes != null) {
                        alarmScheduler.scheduleEscalation(alarmId, alarm.escalateAfterMinutes)
                    }

                    if (unlocked) {
                        if (alarm.repeatDaysMask != 0) {
                            val next = NextTriggerCalculator.computeNextTrigger(
                                hour = alarm.hour,
                                minute = alarm.minute,
                                repeatDaysMask = alarm.repeatDaysMask
                            )
                            alarmRepository.updateTriggerState(alarmId, next, 0, true)
                            alarmScheduler.syncAlarm(alarm.copy(triggerAtEpochMs = next, currentSnoozeCount = 0))
                        } else {
                            alarmRepository.setEnabled(alarmId, false, null)
                            directBootMirror.removeEntry(alarmId)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
