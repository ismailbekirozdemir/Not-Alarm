package com.notalarm.app.domain.alarm

import com.notalarm.app.core.database.entity.AlarmEntity
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Decouples note/routine editors from Android AlarmManager scheduling details.
 * Bound to a no-op implementation in Faz 3 and replaced by SystemAlarmScheduler in Faz 4.
 */
interface AlarmSchedulingPort {
    suspend fun syncAlarm(alarm: AlarmEntity)
    suspend fun cancelAlarm(alarmId: Long)
}

@Singleton
class NoOpAlarmSchedulingPort @Inject constructor() : AlarmSchedulingPort {
    override suspend fun syncAlarm(alarm: AlarmEntity) = Unit
    override suspend fun cancelAlarm(alarmId: Long) = Unit
}
