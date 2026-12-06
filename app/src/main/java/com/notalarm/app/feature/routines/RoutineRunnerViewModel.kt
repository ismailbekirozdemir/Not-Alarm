package com.notalarm.app.feature.routines

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.notalarm.app.core.database.entity.RoutineStepEntity
import com.notalarm.app.core.database.repository.RoutineRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class RoutineRunnerUiState(
    val routineId: Long = 0L,
    val routineName: String = "",
    val steps: List<RoutineStepEntity> = emptyList(),
    val currentStepIndex: Int = 0,
    val remainingSeconds: Int = 0,
    val stepTotalSeconds: Int = 0,
    val isTimerRunning: Boolean = false,
    val isFinished: Boolean = false,
    val isLoaded: Boolean = false,
    val completedStepsCount: Int = 0
) {
    val currentStep: RoutineStepEntity?
        get() = steps.getOrNull(currentStepIndex)

    val nextStep: RoutineStepEntity?
        get() = steps.getOrNull(currentStepIndex + 1)
}

object RoutineRunnerReducer {

    fun initialize(
        routineId: Long,
        routineName: String,
        steps: List<RoutineStepEntity>
    ): RoutineRunnerUiState {
        val sorted = steps.sortedBy { it.position }
        if (sorted.isEmpty()) {
            return RoutineRunnerUiState(
                routineId = routineId,
                routineName = routineName,
                isFinished = true,
                isLoaded = true
            )
        }
        val firstDuration = sorted.first().durationSeconds ?: 0
        return RoutineRunnerUiState(
            routineId = routineId,
            routineName = routineName,
            steps = sorted,
            currentStepIndex = 0,
            remainingSeconds = firstDuration,
            stepTotalSeconds = firstDuration,
            isTimerRunning = firstDuration > 0,
            isFinished = false,
            isLoaded = true,
            completedStepsCount = 0
        )
    }

    fun tickOneSecond(state: RoutineRunnerUiState): RoutineRunnerUiState {
        if (!state.isTimerRunning || state.isFinished || state.remainingSeconds <= 0) return state
        val next = (state.remainingSeconds - 1).coerceAtLeast(0)
        return state.copy(
            remainingSeconds = next,
            isTimerRunning = next > 0
        )
    }

    fun addExtraSeconds(state: RoutineRunnerUiState, deltaSeconds: Int): RoutineRunnerUiState {
        if (state.isFinished) return state
        return state.copy(
            remainingSeconds = (state.remainingSeconds + deltaSeconds).coerceAtLeast(0),
            stepTotalSeconds = (state.stepTotalSeconds + deltaSeconds).coerceAtLeast(1)
        )
    }

    fun advanceStep(state: RoutineRunnerUiState, markDone: Boolean): RoutineRunnerUiState {
        if (state.isFinished) return state
        val nextCompleted = if (markDone) state.completedStepsCount + 1 else state.completedStepsCount
        val nextIndex = state.currentStepIndex + 1
        if (nextIndex >= state.steps.size) {
            return state.copy(
                isTimerRunning = false,
                isFinished = true,
                completedStepsCount = nextCompleted,
                remainingSeconds = 0
            )
        }
        val nextDuration = state.steps[nextIndex].durationSeconds ?: 0
        return state.copy(
            currentStepIndex = nextIndex,
            remainingSeconds = nextDuration,
            stepTotalSeconds = nextDuration,
            isTimerRunning = nextDuration > 0,
            completedStepsCount = nextCompleted
        )
    }
}

@HiltViewModel
class RoutineRunnerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val routineRepository: RoutineRepository
) : ViewModel() {

    private val argRoutineId: Long = savedStateHandle.get<Long>("routineId") ?: 0L

    private val _uiState = MutableStateFlow(RoutineRunnerUiState())
    val uiState: StateFlow<RoutineRunnerUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    init {
        loadRoutine(argRoutineId)
    }

    private fun loadRoutine(routineId: Long) {
        viewModelScope.launch {
            val detail = routineRepository.getRoutineById(routineId)
            if (detail == null) {
                _uiState.value = RoutineRunnerUiState(isLoaded = true, isFinished = true)
                return@launch
            }
            val initial = RoutineRunnerReducer.initialize(
                routineId = detail.routine.id,
                routineName = detail.routine.name,
                steps = detail.steps
            )
            _uiState.value = initial
            if (initial.isTimerRunning) startTicker()
        }
    }

    fun toggleTimer() {
        val current = _uiState.value
        if (current.isFinished || current.remainingSeconds <= 0) return
        val nextRunning = !current.isTimerRunning
        _uiState.update { it.copy(isTimerRunning = nextRunning) }
        if (nextRunning) startTicker() else timerJob?.cancel()
    }

    fun addOneMinute() {
        _uiState.update { RoutineRunnerReducer.addExtraSeconds(it, 60) }
    }

    fun completeCurrentStep() {
        advanceInternal(markDone = true)
    }

    fun skipCurrentStep() {
        advanceInternal(markDone = false)
    }

    private fun advanceInternal(markDone: Boolean) {
        timerJob?.cancel()
        val nextState = RoutineRunnerReducer.advanceStep(_uiState.value, markDone)
        _uiState.value = nextState
        if (nextState.isFinished) {
            persistCompletion(nextState.routineId)
        } else if (nextState.isTimerRunning) {
            startTicker()
        }
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive && _uiState.value.isTimerRunning) {
                delay(1_000L)
                _uiState.update { RoutineRunnerReducer.tickOneSecond(it) }
            }
        }
    }

    private fun persistCompletion(routineId: Long) {
        if (routineId <= 0L) return
        viewModelScope.launch {
            routineRepository.markGuidedRoutineCompleted(
                routineId = routineId,
                dateEpochDay = LocalDate.now().toEpochDay()
            )
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
