package com.notalarm.app.system.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.notalarm.app.MainActivity
import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.database.repository.AlarmRepository
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.domain.alarm.AlarmSchedulingPort
import com.notalarm.app.domain.alarm.NextTriggerCalculator
import com.notalarm.app.system.alarm.DirectBootAlarmMirror.Companion.toFallbackEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

object AlarmContracts {
    const val ACTION_ALARM_TRIGGER = "com.notalarm.app.ACTION_ALARM_TRIGGER"
    const val ACTION_START_ALARM = "com.notalarm.app.ACTION_START_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.notalarm.app.ACTION_SNOOZE_ALARM"
    const val ACTION_DISMISS_ALARM = "com.notalarm.app.ACTION_DISMISS_ALARM"
    const val ACTION_ALARM_RING_FINISHED = "com.notalarm.app.ACTION_ALARM_RING_FINISHED"

    const val ACTION_NOTIF_COMPLETE = "com.notalarm.app.ACTION_NOTIF_COMPLETE"
    const val ACTION_NOTIF_SNOOZE_15 = "com.notalarm.app.ACTION_NOTIF_SNOOZE_15"
    const val ACTION_NOTIF_PROMOTE_ALARM = "com.notalarm.app.ACTION_NOTIF_PROMOTE_ALARM"

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_IS_ESCALATION = "extra_is_escalation"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_ALARM_HOUR = "extra_alarm_hour"
    const val EXTRA_ALARM_MINUTE = "extra_alarm_minute"
    const val EXTRA_NOTE_SNIPPET = "extra_note_snippet"
    const val EXTRA_LAUNCH_ROUTINE_ID = "extra_launch_routine_id"
    const val EXTRA_OPEN_NOTE_ID = "extra_open_note_id"
}

@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alarmRepository: AlarmRepository,
    private val directBootMirror: DirectBootAlarmMirror
) : AlarmSchedulingPort {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override suspend fun syncAlarm(alarm: AlarmEntity) {
        if (!alarm.isEnabled || alarm.id <= 0L) {
            cancelAlarm(alarm.id)
            return
        }
        val triggerAt = NextTriggerCalculator.computeNextTrigger(
            hour = alarm.hour,
            minute = alarm.minute,
            repeatDaysMask = alarm.repeatDaysMask,
            explicitTriggerAtEpochMs = alarm.triggerAtEpochMs
        )
        if (alarm.triggerAtEpochMs != triggerAt) {
            alarmRepository.updateTriggerState(
                alarmId = alarm.id,
                triggerAtEpochMs = triggerAt,
                snoozeCount = alarm.currentSnoozeCount,
                enabled = true
            )
        }
        scheduleTriggerInternal(
            alarmId = alarm.id,
            triggerAtEpochMs = triggerAt,
            useAlarmClock = alarm.deliveryType == AlarmDeliveryType.ALARM,
            isEscalation = false
        )
        directBootMirror.upsertEntry(DirectBootAlarmMirror.fromEntity(alarm, triggerAt))
    }

    override suspend fun cancelAlarm(alarmId: Long) {
        if (alarmId <= 0L) return
        alarmManager.cancel(buildTriggerPendingIntent(alarmId, isEscalation = false))
        alarmManager.cancel(buildTriggerPendingIntent(alarmId, isEscalation = true))
        directBootMirror.removeEntry(alarmId)
    }

    suspend fun scheduleSnooze(alarm: AlarmEntity, snoozeMinutes: Int): Long {
        val triggerAt = NextTriggerCalculator.computeSnoozeTrigger(
            nowEpochMs = System.currentTimeMillis(),
            snoozeMinutes = snoozeMinutes
        )
        val nextCount = alarm.currentSnoozeCount + 1
        alarmRepository.updateTriggerState(
            alarmId = alarm.id,
            triggerAtEpochMs = triggerAt,
            snoozeCount = nextCount,
            enabled = true
        )
        scheduleTriggerInternal(
            alarmId = alarm.id,
            triggerAtEpochMs = triggerAt,
            useAlarmClock = true,
            isEscalation = false
        )
        directBootMirror.upsertEntry(
            DirectBootAlarmMirror.fromEntity(alarm.copy(currentSnoozeCount = nextCount), triggerAt)
        )
        return triggerAt
    }

    fun scheduleEscalation(alarmId: Long, delayMinutes: Int) {
        val triggerAt = NextTriggerCalculator.computeEscalationTrigger(
            nowEpochMs = System.currentTimeMillis(),
            escalateAfterMinutes = delayMinutes
        )
        scheduleTriggerInternal(
            alarmId = alarmId,
            triggerAtEpochMs = triggerAt,
            useAlarmClock = true,
            isEscalation = true
        )
    }

    fun cancelEscalation(alarmId: Long) {
        alarmManager.cancel(buildTriggerPendingIntent(alarmId, isEscalation = true))
    }

    suspend fun rescheduleAllFromDb() {
        val enabled = alarmRepository.getEnabledAlarms()
        val mirrorList = mutableListOf<MirrorAlarmEntry>()
        enabled.forEach { alarm ->
            val triggerAt = NextTriggerCalculator.computeNextTrigger(
                hour = alarm.hour,
                minute = alarm.minute,
                repeatDaysMask = alarm.repeatDaysMask,
                explicitTriggerAtEpochMs = alarm.triggerAtEpochMs
            )
            if (alarm.triggerAtEpochMs != triggerAt) {
                alarmRepository.updateTriggerState(
                    alarmId = alarm.id,
                    triggerAtEpochMs = triggerAt,
                    snoozeCount = alarm.currentSnoozeCount,
                    enabled = true
                )
            }
            scheduleTriggerInternal(
                alarmId = alarm.id,
                triggerAtEpochMs = triggerAt,
                useAlarmClock = alarm.deliveryType == AlarmDeliveryType.ALARM,
                isEscalation = false
            )
            mirrorList.add(DirectBootAlarmMirror.fromEntity(alarm, triggerAt))
        }
        directBootMirror.saveMirror(mirrorList)
    }

    fun rescheduleFromDirectBootMirror() {
        val nowMs = System.currentTimeMillis()
        val entries = directBootMirror.loadMirror()
        val refreshed = entries.map { entry ->
            val entity = entry.toFallbackEntity()
            val triggerAt = if (entry.triggerAtEpochMs > nowMs) {
                entry.triggerAtEpochMs
            } else if (entry.repeatDaysMask != 0) {
                NextTriggerCalculator.computeNextTrigger(
                    hour = entity.hour,
                    minute = entity.minute,
                    repeatDaysMask = entity.repeatDaysMask
                )
            } else {
                entry.triggerAtEpochMs
            }
            if (triggerAt > nowMs || entry.repeatDaysMask != 0) {
                scheduleTriggerInternal(
                    alarmId = entry.id,
                    triggerAtEpochMs = triggerAt,
                    useAlarmClock = entity.deliveryType == AlarmDeliveryType.ALARM,
                    isEscalation = false
                )
            }
            entry.copy(triggerAtEpochMs = triggerAt)
        }
        directBootMirror.saveMirror(refreshed)
    }

    private fun scheduleTriggerInternal(
        alarmId: Long,
        triggerAtEpochMs: Long,
        useAlarmClock: Boolean,
        isEscalation: Boolean
    ) {
        val operation = buildTriggerPendingIntent(alarmId, isEscalation)
        if (useAlarmClock) {
            val showIntent = PendingIntent.getActivity(
                context,
                (alarmId * 10 + 9).toInt(),
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val info = AlarmManager.AlarmClockInfo(triggerAtEpochMs, showIntent)
            runCatching {
                alarmManager.setAlarmClock(info, operation)
            }.onFailure {
                scheduleExactOrFallback(triggerAtEpochMs, operation)
            }
        } else {
            scheduleExactOrFallback(triggerAtEpochMs, operation)
        }
    }

    private fun scheduleExactOrFallback(triggerAtEpochMs: Long, operation: PendingIntent) {
        if (canScheduleExactAlarms()) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtEpochMs,
                    operation
                )
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtEpochMs,
                    operation
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtEpochMs,
                operation
            )
        }
    }

    private fun buildTriggerPendingIntent(alarmId: Long, isEscalation: Boolean): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmContracts.ACTION_ALARM_TRIGGER
            putExtra(AlarmContracts.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmContracts.EXTRA_IS_ESCALATION, isEscalation)
        }
        val requestCode = (alarmId * 10 + if (isEscalation) 2 else 1).toInt()
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
