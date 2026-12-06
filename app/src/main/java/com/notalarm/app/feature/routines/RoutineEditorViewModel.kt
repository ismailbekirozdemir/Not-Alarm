package com.notalarm.app.feature.routines

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.database.entity.RoutineEntity
import com.notalarm.app.core.database.entity.RoutineStepEntity
import com.notalarm.app.core.database.repository.AlarmRepository
import com.notalarm.app.core.database.repository.RoutineRepository
import com.notalarm.app.core.datastore.UserPreferencesRepository
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.RoutineMode
import com.notalarm.app.domain.alarm.AlarmSchedulingPort
import com.notalarm.app.domain.alarm.NextTriggerCalculator
import com.notalarm.app.domain.alarm.WeekdayMask
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditableRoutineStep(
    val localKey: Long,
    val title: String,
    val durationSeconds: Int?
)

data class RoutineEditorUiState(
    val routineId: Long = 0L,
    val name: String = "",
    val description: String = "",
    val mode: RoutineMode = RoutineMode.GUIDED_SEQUENCE,
    val repeatDaysMask: Int = WeekdayMask.EVERYDAY,
    val hasWindow: Boolean = false,
    val windowStartMinute: Int = 7 * 60,
    val windowEndMinute: Int = 9 * 60,
    val steps: List<EditableRoutineStep> = emptyList(),
    val linkedAlarms: List<AlarmEntity> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val isLoaded: Boolean = false,
    val validationError: String? = null
)

@HiltViewModel
class RoutineEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val routineRepository: RoutineRepository,
    private val alarmRepository: AlarmRepository,
    private val alarmSchedulingPort: AlarmSchedulingPort,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val argRoutineId: Long = savedStateHandle.get<Long>("routineId") ?: 0L
    private var nextKey = 1L

    private val _uiState = MutableStateFlow(RoutineEditorUiState())
    val uiState: StateFlow<RoutineEditorUiState> = _uiState.asStateFlow()

    init {
        if (argRoutineId > 0L) {
            loadExisting(argRoutineId)
        } else {
            _uiState.update {
                it.copy(
                    steps = listOf(
                        EditableRoutineStep(nextKey++, "Su iç", 60),
                        EditableRoutineStep(nextKey++, "Günün planına göz at", 180)
                    ),
                    isLoaded = true
                )
            }
        }
    }

    private fun loadExisting(routineId: Long) {
        viewModelScope.launch {
            val detail = routineRepository.getRoutineById(routineId)
            if (detail != null) {
                val r = detail.routine
                _uiState.update {
                    it.copy(
                        routineId = r.id,
                        name = r.name,
                        description = r.description,
                        mode = r.mode,
                        repeatDaysMask = r.repeatDaysMask,
                        hasWindow = r.windowStartMinute != null && r.windowEndMinute != null,
                        windowStartMinute = r.windowStartMinute ?: (7 * 60),
                        windowEndMinute = r.windowEndMinute ?: (9 * 60),
                        steps = detail.steps.sortedBy { s -> s.position }.map { s ->
                            EditableRoutineStep(nextKey++, s.title, s.durationSeconds)
                        },
                        createdAt = r.createdAt,
                        isLoaded = true
                    )
                }
                observeAlarms(routineId)
            } else {
                _uiState.update { it.copy(isLoaded = true) }
            }
        }
    }

    private fun observeAlarms(routineId: Long) {
        viewModelScope.launch {
            alarmRepository.observeAlarmsForRoutine(routineId).collect { list ->
                _uiState.update { it.copy(linkedAlarms = list) }
            }
        }
    }

    fun updateName(name: String) {
        _uiState.update { it.copy(name = name, validationError = null) }
    }

    fun updateDescription(desc: String) {
        _uiState.update { it.copy(description = desc) }
    }

    fun updateMode(mode: RoutineMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun updateRepeatMask(mask: Int) {
        _uiState.update { it.copy(repeatDaysMask = mask) }
    }

    fun setWindowEnabled(enabled: Boolean) {
        _uiState.update { it.copy(hasWindow = enabled) }
    }

    fun updateWindowStart(minuteOfDay: Int) {
        _uiState.update { it.copy(windowStartMinute = minuteOfDay.coerceIn(0, 1439)) }
    }

    fun updateWindowEnd(minuteOfDay: Int) {
        _uiState.update { it.copy(windowEndMinute = minuteOfDay.coerceIn(0, 1439)) }
    }

    fun addStep() {
        _uiState.update { state ->
            state.copy(
                steps = state.steps + EditableRoutineStep(
                    localKey = nextKey++,
                    title = "",
                    durationSeconds = if (state.mode == RoutineMode.GUIDED_SEQUENCE) 120 else null
                )
            )
        }
    }

    fun updateStepTitle(localKey: Long, title: String) {
        _uiState.update { state ->
            state.copy(
                steps = state.steps.map {
                    if (it.localKey == localKey) it.copy(title = title) else it
                }
            )
        }
    }

    fun updateStepDuration(localKey: Long, durationSeconds: Int?) {
        _uiState.update { state ->
            state.copy(
                steps = state.steps.map {
                    if (it.localKey == localKey) it.copy(durationSeconds = durationSeconds) else it
                }
            )
        }
    }

    fun moveStep(localKey: Long, delta: Int) {
        _uiState.update { state ->
            val list = state.steps.toMutableList()
            val idx = list.indexOfFirst { it.localKey == localKey }
            val target = idx + delta
            if (idx !in list.indices || target !in list.indices) return@update state
            val item = list.removeAt(idx)
            list.add(target, item)
            state.copy(steps = list)
        }
    }

    fun removeStep(localKey: Long) {
        _uiState.update { state ->
            state.copy(steps = state.steps.filterNot { it.localKey == localKey })
        }
    }

    fun attachRoutineAlarm(
        hour: Int,
        minute: Int,
        deliveryType: AlarmDeliveryType,
        autoLaunchRoutineOnDismiss: Boolean
    ) {
        viewModelScope.launch {
            val savedId = persistRoutineInternal() ?: return@launch
            val state = _uiState.value
            val prefs = preferencesRepository.preferences.first()
            val nextTrigger = NextTriggerCalculator.computeNextTrigger(
                hour = hour,
                minute = minute,
                repeatDaysMask = state.repeatDaysMask
            )
            val entity = AlarmEntity(
                label = state.name.trim().ifEmpty { "Rutin" },
                routineId = savedId,
                linkedRoutineId = if (autoLaunchRoutineOnDismiss && deliveryType == AlarmDeliveryType.ALARM) savedId else null,
                deliveryType = deliveryType,
                hour = hour,
                minute = minute,
                triggerAtEpochMs = nextTrigger,
                repeatDaysMask = state.repeatDaysMask,
                isEnabled = true,
                challengeType = prefs.defaultChallengeType,
                vibrate = true,
                fadeInSeconds = prefs.defaultFadeInSeconds,
                snoozeMinutes = prefs.defaultSnoozeMinutes,
                maxSnoozes = 3,
                createdAt = System.currentTimeMillis()
            )
            val alarmId = alarmRepository.saveAlarm(entity)
            alarmSchedulingPort.syncAlarm(entity.copy(id = alarmId))
        }
    }

    fun deleteRoutineAlarm(alarmId: Long) {
        viewModelScope.launch {
            alarmSchedulingPort.cancelAlarm(alarmId)
            alarmRepository.deleteAlarm(alarmId)
        }
    }

    fun saveRoutine(onSaved: () -> Unit) {
        viewModelScope.launch {
            val savedId = persistRoutineInternal()
            if (savedId != null) {
                onSaved()
            }
        }
    }

    private suspend fun persistRoutineInternal(): Long? {
        val state = _uiState.value
        val cleanName = state.name.trim()
        if (cleanName.isEmpty()) {
            _uiState.update { it.copy(validationError = "Rutin adı boş olamaz") }
            return null
        }
        val validSteps = state.steps.filter { it.title.isNotBlank() }
        if (validSteps.isEmpty()) {
            _uiState.update { it.copy(validationError = "En az 1 adım ekleyin") }
            return null
        }

        val entity = RoutineEntity(
            id = state.routineId,
            name = cleanName,
            description = state.description.trim(),
            mode = state.mode,
            repeatDaysMask = state.repeatDaysMask,
            windowStartMinute = if (state.hasWindow) state.windowStartMinute else null,
            windowEndMinute = if (state.hasWindow) state.windowEndMinute else null,
            createdAt = state.createdAt
        )
        val stepEntities = validSteps.mapIndexed { idx, s ->
            RoutineStepEntity(
                routineId = state.routineId,
                title = s.title.trim(),
                durationSeconds = s.durationSeconds,
                position = idx
            )
        }
        val savedId = routineRepository.saveRoutine(entity, stepEntities)
        val wasNew = state.routineId == 0L
        _uiState.update { it.copy(routineId = savedId, validationError = null) }
        if (wasNew) {
            observeAlarms(savedId)
        }
        return savedId
    }
}
