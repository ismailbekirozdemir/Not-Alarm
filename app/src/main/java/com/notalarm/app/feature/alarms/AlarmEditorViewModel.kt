package com.notalarm.app.feature.alarms

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.database.entity.RoutineEntity
import com.notalarm.app.core.database.repository.AlarmRepository
import com.notalarm.app.core.database.repository.RoutineRepository
import com.notalarm.app.core.datastore.UserPreferencesRepository
import com.notalarm.app.core.model.AlarmDeliveryType
import com.notalarm.app.core.model.DismissChallengeType
import com.notalarm.app.core.model.MathDifficulty
import com.notalarm.app.domain.alarm.AlarmSchedulingPort
import com.notalarm.app.domain.alarm.NextTriggerCalculator
import com.notalarm.app.domain.alarm.WeekdayMask
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

data class AlarmEditorUiState(
    val alarmId: Long = 0L,
    val label: String = "",
    val hour: Int = 7,
    val minute: Int = 30,
    val deliveryType: AlarmDeliveryType = AlarmDeliveryType.ALARM,
    val escalateAfterMinutes: Int? = null,
    val repeatDaysMask: Int = WeekdayMask.NONE,
    val challengeType: DismissChallengeType = DismissChallengeType.SWIPE,
    val challengeDifficulty: MathDifficulty = MathDifficulty.EASY,
    val challengeCount: Int = 3,
    val challengeCustomText: String = "",
    val soundUri: String? = null,
    val vibrate: Boolean = true,
    val fadeInSeconds: Int = 15,
    val snoozeMinutes: Int = 10,
    val maxSnoozes: Int = 3,
    val noteId: Long? = null,
    val routineId: Long? = null,
    val linkedRoutineId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isLoaded: Boolean = false
)

@HiltViewModel
class AlarmEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val alarmRepository: AlarmRepository,
    routineRepository: RoutineRepository,
    private val alarmSchedulingPort: AlarmSchedulingPort,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val argAlarmId: Long = savedStateHandle.get<Long>("alarmId") ?: 0L

    private val _uiState = MutableStateFlow(AlarmEditorUiState())
    val uiState: StateFlow<AlarmEditorUiState> = _uiState.asStateFlow()

    val availableRoutines: StateFlow<List<RoutineEntity>> = routineRepository.observeRoutines()
        .map { list -> list.map { it.routine } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            if (argAlarmId > 0L) {
                val existing = alarmRepository.getAlarmById(argAlarmId)
                if (existing != null) {
                    _uiState.value = AlarmEditorUiState(
                        alarmId = existing.id,
                        label = existing.label,
                        hour = existing.hour,
                        minute = existing.minute,
                        deliveryType = existing.deliveryType,
                        escalateAfterMinutes = existing.escalateAfterMinutes,
                        repeatDaysMask = existing.repeatDaysMask,
                        challengeType = existing.challengeType,
                        challengeDifficulty = existing.challengeDifficulty,
                        challengeCount = existing.challengeCount,
                        challengeCustomText = existing.challengeCustomText,
                        soundUri = existing.soundUri,
                        vibrate = existing.vibrate,
                        fadeInSeconds = existing.fadeInSeconds,
                        snoozeMinutes = existing.snoozeMinutes,
                        maxSnoozes = existing.maxSnoozes,
                        noteId = existing.noteId,
                        routineId = existing.routineId,
                        linkedRoutineId = existing.linkedRoutineId,
                        createdAt = existing.createdAt,
                        isLoaded = true
                    )
                    return@launch
                }
            }
            val prefs = preferencesRepository.preferences.first()
            val nextDefault = LocalTime.now().plusHours(1)
            _uiState.value = AlarmEditorUiState(
                hour = nextDefault.hour,
                minute = (nextDefault.minute / 5) * 5,
                challengeType = prefs.defaultChallengeType,
                fadeInSeconds = prefs.defaultFadeInSeconds,
                snoozeMinutes = prefs.defaultSnoozeMinutes,
                isLoaded = true
            )
        }
    }

    fun updateTime(hour: Int, minute: Int) {
        _uiState.update { it.copy(hour = hour, minute = minute) }
    }

    fun updateLabel(label: String) {
        _uiState.update { it.copy(label = label) }
    }

    fun updateDeliveryType(type: AlarmDeliveryType) {
        _uiState.update {
            it.copy(
                deliveryType = type,
                escalateAfterMinutes = if (type == AlarmDeliveryType.NOTIFICATION) it.escalateAfterMinutes else null
            )
        }
    }

    fun updateEscalationMinutes(minutes: Int?) {
        _uiState.update { it.copy(escalateAfterMinutes = minutes) }
    }

    fun updateRepeatMask(mask: Int) {
        _uiState.update { it.copy(repeatDaysMask = mask) }
    }

    fun updateChallengeType(type: DismissChallengeType) {
        _uiState.update { it.copy(challengeType = type) }
    }

    fun updateChallengeDifficulty(difficulty: MathDifficulty) {
        _uiState.update { it.copy(challengeDifficulty = difficulty) }
    }

    fun updateChallengeCount(count: Int) {
        _uiState.update { it.copy(challengeCount = count) }
    }

    fun updateChallengeCustomText(text: String) {
        _uiState.update { it.copy(challengeCustomText = text) }
    }

    fun updateSoundUri(uri: String?) {
        _uiState.update { it.copy(soundUri = uri) }
    }

    fun updateVibrate(vibrate: Boolean) {
        _uiState.update { it.copy(vibrate = vibrate) }
    }

    fun updateFadeInSeconds(seconds: Int) {
        _uiState.update { it.copy(fadeInSeconds = seconds) }
    }

    fun updateSnoozeMinutes(minutes: Int) {
        _uiState.update { it.copy(snoozeMinutes = minutes) }
    }

    fun updateMaxSnoozes(max: Int) {
        _uiState.update { it.copy(maxSnoozes = max) }
    }

    fun updateLinkedRoutineId(routineId: Long?) {
        _uiState.update { it.copy(linkedRoutineId = routineId) }
    }

    fun saveAlarm(onSaved: () -> Unit) {
        val state = _uiState.value
        viewModelScope.launch {
            val triggerAt = NextTriggerCalculator.computeNextTrigger(
                hour = state.hour,
                minute = state.minute,
                repeatDaysMask = state.repeatDaysMask
            )
            val entity = AlarmEntity(
                id = state.alarmId,
                label = state.label.trim(),
                noteId = state.noteId,
                routineId = state.routineId,
                linkedRoutineId = state.linkedRoutineId,
                deliveryType = state.deliveryType,
                escalateAfterMinutes = state.escalateAfterMinutes,
                hour = state.hour,
                minute = state.minute,
                triggerAtEpochMs = triggerAt,
                repeatDaysMask = state.repeatDaysMask,
                isEnabled = true,
                challengeType = state.challengeType,
                challengeDifficulty = state.challengeDifficulty,
                challengeCount = state.challengeCount,
                challengeCustomText = state.challengeCustomText.trim(),
                soundUri = state.soundUri,
                vibrate = state.vibrate,
                fadeInSeconds = state.fadeInSeconds,
                snoozeMinutes = state.snoozeMinutes,
                maxSnoozes = state.maxSnoozes,
                currentSnoozeCount = 0,
                createdAt = state.createdAt
            )
            val id = alarmRepository.saveAlarm(entity)
            alarmSchedulingPort.syncAlarm(entity.copy(id = id))
            onSaved()
        }
    }

    fun deleteAlarm(onDeleted: () -> Unit) {
        val id = _uiState.value.alarmId
        if (id <= 0L) {
            onDeleted()
            return
        }
        viewModelScope.launch {
            alarmSchedulingPort.cancelAlarm(id)
            alarmRepository.deleteAlarm(id)
            onDeleted()
        }
    }
}
