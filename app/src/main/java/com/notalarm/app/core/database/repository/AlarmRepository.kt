package com.notalarm.app.core.database.repository

import com.notalarm.app.core.database.dao.AlarmDao
import com.notalarm.app.core.database.entity.AlarmEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmRepository @Inject constructor(
    private val alarmDao: AlarmDao
) {
    fun observeAllAlarms(): Flow<List<AlarmEntity>> = alarmDao.observeAllAlarms()

    fun observeAlarmsForNote(noteId: Long): Flow<List<AlarmEntity>> =
        alarmDao.observeAlarmsForNote(noteId)

    fun observeAlarmsForRoutine(routineId: Long): Flow<List<AlarmEntity>> =
        alarmDao.observeAlarmsForRoutine(routineId)

    suspend fun getEnabledAlarms(): List<AlarmEntity> = alarmDao.getEnabledAlarms()

    suspend fun getAlarmById(alarmId: Long): AlarmEntity? = alarmDao.getAlarmById(alarmId)

    suspend fun saveAlarm(alarm: AlarmEntity): Long {
        return if (alarm.id == 0L) {
            alarmDao.insertAlarm(alarm)
        } else {
            alarmDao.updateAlarm(alarm)
            alarm.id
        }
    }

    suspend fun setEnabled(alarmId: Long, enabled: Boolean, triggerAtEpochMs: Long?) {
        alarmDao.setEnabled(alarmId, enabled, triggerAtEpochMs)
    }

    suspend fun updateTriggerState(
        alarmId: Long,
        triggerAtEpochMs: Long?,
        snoozeCount: Int,
        enabled: Boolean
    ) {
        alarmDao.updateTriggerState(alarmId, triggerAtEpochMs, snoozeCount, enabled)
    }

    suspend fun deleteAlarm(alarmId: Long) {
        alarmDao.deleteAlarmById(alarmId)
    }
}
