package com.notalarm.app.feature.alarms.ring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.database.entity.NoteWithDetails
import com.notalarm.app.core.database.entity.RoutineEntity
import com.notalarm.app.core.database.repository.AlarmRepository
import com.notalarm.app.core.database.repository.NoteRepository
import com.notalarm.app.core.database.repository.RoutineRepository
import com.notalarm.app.core.datastore.UserPreferences
import com.notalarm.app.core.datastore.UserPreferencesRepository
import com.notalarm.app.domain.alarm.DismissChallenge
import com.notalarm.app.domain.alarm.MathChallengeGenerator
import com.notalarm.app.domain.alarm.MathProblem
import com.notalarm.app.system.alarm.DirectBootAlarmMirror
import com.notalarm.app.system.alarm.DirectBootAlarmMirror.Companion.toFallbackEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AlarmRingUiState(
    val alarm: AlarmEntity? = null,
    val linkedNote: NoteWithDetails? = null,
    val linkedRoutine: RoutineEntity? = null,
    val challenge: DismissChallenge = DismissChallenge.Swipe,
    val mathProblems: List<MathProblem> = emptyList(),
    val isLoaded: Boolean = false
)

@HiltViewModel
class AlarmRingViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository,
    private val noteRepository: NoteRepository,
    private val routineRepository: RoutineRepository,
    private val directBootMirror: DirectBootAlarmMirror,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlarmRingUiState())
    val uiState: StateFlow<AlarmRingUiState> = _uiState.asStateFlow()

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    fun loadAlarm(alarmId: Long, isUserUnlocked: Boolean) {
        viewModelScope.launch {
            val alarm = if (isUserUnlocked) {
                runCatching { alarmRepository.getAlarmById(alarmId) }.getOrNull()
                    ?: directBootMirror.findEntry(alarmId)?.toFallbackEntity()
            } else {
                directBootMirror.findEntry(alarmId)?.toFallbackEntity()
            }

            if (alarm == null) {
                _uiState.value = AlarmRingUiState(isLoaded = true)
                return@launch
            }

            val note = if (isUserUnlocked && alarm.noteId != null) {
                runCatching { noteRepository.getNoteById(alarm.noteId) }.getOrNull()
            } else {
                null
            }

            val routine = if (isUserUnlocked && alarm.linkedRoutineId != null) {
                runCatching { routineRepository.getRoutineById(alarm.linkedRoutineId)?.routine }.getOrNull()
            } else {
                null
            }

            val challenge = DismissChallenge.fromAlarm(
                alarm = alarm,
                linkedNoteTitle = note?.note?.title
            )
            val mathProblems = if (challenge is DismissChallenge.Math) {
                MathChallengeGenerator.generateBatch(challenge.difficulty, challenge.count)
            } else {
                emptyList()
            }

            _uiState.value = AlarmRingUiState(
                alarm = alarm,
                linkedNote = note,
                linkedRoutine = routine,
                challenge = challenge,
                mathProblems = mathProblems,
                isLoaded = true
            )
        }
    }
}
