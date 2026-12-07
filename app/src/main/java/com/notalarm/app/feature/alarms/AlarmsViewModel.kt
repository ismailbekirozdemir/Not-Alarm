package com.notalarm.app.feature.alarms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.database.repository.AlarmRepository
import com.notalarm.app.core.database.repository.NoteRepository
import com.notalarm.app.core.database.repository.RoutineRepository
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.domain.alarm.AlarmSchedulingPort
import com.notalarm.app.domain.alarm.NextTriggerCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AlarmListFilter(val labelTr: String) {
    ALL("Tümü"),
    ALARMS_ONLY("Alarmlar"),
    NOTE_REMINDERS("Not Hatırlatıcıları")
}

data class AlarmListItem(
    val alarm: AlarmEntity,
    val noteTitle: String?,
    val linkedRoutineName: String?,
    val countdownTr: String?
)

data class AlarmsUiState(
    val items: List<AlarmListItem> = emptyList(),
    val filter: AlarmListFilter = AlarmListFilter.ALL,
    val nextAlarmLabel: String? = null,
    val exactAlarmsAllowed: Boolean = true,
    val ringingAlarmId: Long? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class AlarmsViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository,
    private val noteRepository: NoteRepository,
    private val routineRepository: RoutineRepository,
    private val alarmSchedulingPort: AlarmSchedulingPort,
    private val alarmScheduler: com.notalarm.app.system.alarm.AlarmScheduler,
    activeAlarmState: com.notalarm.app.system.alarm.ActiveAlarmState
) : ViewModel() {

    private val filter = MutableStateFlow(AlarmListFilter.ALL)

    val uiState: StateFlow<AlarmsUiState> = combine(
        alarmRepository.observeAllAlarms(),
        noteRepository.observeActiveNotes(),
        routineRepository.observeRoutines(),
        filter,
        activeAlarmState.ringingAlarmId
    ) { alarms, notes, routines, activeFilter, ringingId ->
        val noteTitles = notes.associate { it.note.id to it.note.title }
        val routineNames = routines.associate { it.routine.id to it.routine.name }
        val nowMs = System.currentTimeMillis()

        val filtered = when (activeFilter) {
            AlarmListFilter.ALL -> alarms
            AlarmListFilter.ALARMS_ONLY -> alarms.filter { it.deliveryType == AlarmDeliveryType.ALARM }
            AlarmListFilter.NOTE_REMINDERS -> alarms.filter { it.noteId != null }
        }

        val mapped = filtered.map { alarm ->
            val triggerAt = if (alarm.isEnabled) {
                alarm.triggerAtEpochMs?.takeIf { it > nowMs }
                    ?: NextTriggerCalculator.computeNextTrigger(
                        hour = alarm.hour,
                        minute = alarm.minute,
                        repeatDaysMask = alarm.repeatDaysMask
                    )
            } else {
                null
            }
            AlarmListItem(
                alarm = alarm,
                noteTitle = alarm.noteId?.let { noteTitles[it] },
                linkedRoutineName = alarm.linkedRoutineId?.let { routineNames[it] },
                countdownTr = triggerAt?.let { NextTriggerCalculator.formatTimeUntilTr(it, nowMs) }
            )
        }

        val nextGlobalTrigger = alarms
            .filter { it.isEnabled }
            .map { alarm ->
                alarm.triggerAtEpochMs?.takeIf { it > nowMs }
                    ?: NextTriggerCalculator.computeNextTrigger(
                        hour = alarm.hour,
                        minute = alarm.minute,
                        repeatDaysMask = alarm.repeatDaysMask
                    )
            }
            .minOrNull()

        val nextLabel = nextGlobalTrigger?.let {
            "Sonraki: ${NextTriggerCalculator.formatTimeUntilTr(it, nowMs)}"
        } ?: "Aktif alarm yok"

        AlarmsUiState(
            items = mapped,
            filter = activeFilter,
            nextAlarmLabel = nextLabel,
            exactAlarmsAllowed = alarmScheduler.canScheduleExactAlarms(),
            ringingAlarmId = ringingId,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlarmsUiState()
    )

    fun setFilter(newFilter: AlarmListFilter) {
        filter.value = newFilter
    }

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            val nextTrigger = if (enabled) {
                NextTriggerCalculator.computeNextTrigger(
                    hour = alarm.hour,
                    minute = alarm.minute,
                    repeatDaysMask = alarm.repeatDaysMask
                )
            } else {
                null
            }
            alarmRepository.setEnabled(alarm.id, enabled, nextTrigger)
            val updated = alarm.copy(isEnabled = enabled, triggerAtEpochMs = nextTrigger, currentSnoozeCount = 0)
            if (enabled) {
                alarmSchedulingPort.syncAlarm(updated)
            } else {
                alarmSchedulingPort.cancelAlarm(alarm.id)
            }
        }
    }

    fun deleteAlarm(alarmId: Long) {
        viewModelScope.launch {
            alarmSchedulingPort.cancelAlarm(alarmId)
            alarmRepository.deleteAlarm(alarmId)
        }
    }
}
