package com.notalarm.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.notalarm.app.core.database.entity.AlarmEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {

    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAllAlarms(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE noteId = :noteId ORDER BY hour ASC, minute ASC")
    fun observeAlarmsForNote(noteId: Long): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE routineId = :routineId OR linkedRoutineId = :routineId ORDER BY hour ASC, minute ASC")
    fun observeAlarmsForRoutine(routineId: Long): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE isEnabled = 1 ORDER BY hour ASC, minute ASC")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms ORDER BY id ASC")
    suspend fun getAllAlarmsSnapshot(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :alarmId")
    suspend fun getAlarmById(alarmId: Long): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: AlarmEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarms(alarms: List<AlarmEntity>)

    @Update
    suspend fun updateAlarm(alarm: AlarmEntity)

    @Query("UPDATE alarms SET isEnabled = :enabled, triggerAtEpochMs = :triggerAtEpochMs, currentSnoozeCount = 0 WHERE id = :alarmId")
    suspend fun setEnabled(alarmId: Long, enabled: Boolean, triggerAtEpochMs: Long?)

    @Query("UPDATE alarms SET triggerAtEpochMs = :triggerAtEpochMs, currentSnoozeCount = :snoozeCount, isEnabled = :enabled WHERE id = :alarmId")
    suspend fun updateTriggerState(alarmId: Long, triggerAtEpochMs: Long?, snoozeCount: Int, enabled: Boolean)

    @Query("DELETE FROM alarms WHERE id = :alarmId")
    suspend fun deleteAlarmById(alarmId: Long)

    @Query("DELETE FROM alarms")
    suspend fun deleteAllAlarms()
}
