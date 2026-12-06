package com.notalarm.app.feature.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.database.entity.RoutineStepEntity
import com.notalarm.app.core.database.entity.RoutineWithSteps
import com.notalarm.app.core.database.repository.AlarmRepository
import com.notalarm.app.core.database.repository.RoutineRepository
import com.notalarm.app.domain.alarm.AlarmSchedulingPort
import com.notalarm.app.domain.routine.DayCompletionStatus
import com.notalarm.app.domain.routine.RoutineDayProgress
import com.notalarm.app.domain.routine.RoutineScheduleEvaluator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class RoutineCardModel(
    val routineWithSteps: RoutineWithSteps,
    val sortedSteps: List<RoutineStepEntity>,
    val todayProgress: RoutineDayProgress,
    val last7Days: List<DayCompletionStatus>,
    val last28Days: List<DayCompletionStatus>,
    val scheduledToday: Boolean,
    val windowLabel: String?,
    val linkedAlarms: List<AlarmEntity>
)

data class RoutinesUiState(
    val todayRoutines: List<RoutineCardModel> = emptyList(),
    val otherRoutines: List<RoutineCardModel> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class RoutinesViewModel @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val alarmRepository: AlarmRepository,
    private val alarmSchedulingPort: AlarmSchedulingPort
) : ViewModel() {

    private val today = LocalDate.now()
    private val minEpochDay = today.minusDays(27).toEpochDay()

    val uiState: StateFlow<RoutinesUiState> = combine(
        routineRepository.observeRoutines(),
        routineRepository.observeCompletionsSince(minEpochDay),
        alarmRepository.observeAllAlarms()
    ) { routines, completions, alarms ->
        val currentToday = LocalDate.now()
        val cards = routines.map { rws ->
            val sortedSteps = rws.steps.sortedBy { it.position }
            val progress = RoutineScheduleEvaluator.evaluateDailyStatus(
                routine = rws.routine,
                steps = sortedSteps,
                completions = completions,
                date = currentToday
            )
            val dots7 = RoutineScheduleEvaluator.buildHistoryDots(
                routine = rws.routine,
                steps = sortedSteps,
                completions = completions,
                endDate = currentToday,
                days = 7
            )
            val dots28 = RoutineScheduleEvaluator.buildHistoryDots(
                routine = rws.routine,
                steps = sortedSteps,
                completions = completions,
                endDate = currentToday,
                days = 28
            )
            val scheduled = RoutineScheduleEvaluator.isScheduledOn(
                repeatDaysMask = rws.routine.repeatDaysMask,
                date = currentToday
            )
            val relatedAlarms = alarms.filter {
                it.routineId == rws.routine.id || it.linkedRoutineId == rws.routine.id
            }
            RoutineCardModel(
                routineWithSteps = rws,
                sortedSteps = sortedSteps,
                todayProgress = progress,
                last7Days = dots7,
                last28Days = dots28,
                scheduledToday = scheduled,
                windowLabel = RoutineScheduleEvaluator.formatWindowTr(
                    rws.routine.windowStartMinute,
                    rws.routine.windowEndMinute
                ),
                linkedAlarms = relatedAlarms
            )
        }

        val todayList = cards.filter { it.scheduledToday || it.todayProgress.completedSteps > 0 }
        val otherList = cards.filterNot { it in todayList }

        RoutinesUiState(
            todayRoutines = todayList,
            otherRoutines = otherList,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RoutinesUiState()
    )

    fun toggleStepCompletion(routineId: Long, stepId: Long, currentlyDone: Boolean) {
        viewModelScope.launch {
            routineRepository.setStepCompleted(
                routineId = routineId,
                stepId = stepId,
                dateEpochDay = LocalDate.now().toEpochDay(),
                completed = !currentlyDone
            )
        }
    }

    fun deleteRoutine(routineId: Long) {
        viewModelScope.launch {
            val all = alarmRepository.getEnabledAlarms()
            all.filter { it.routineId == routineId || it.linkedRoutineId == routineId }
                .forEach { alarm ->
                    alarmSchedulingPort.cancelAlarm(alarm.id)
                    if (alarm.routineId == routineId && alarm.noteId == null) {
                        alarmRepository.deleteAlarm(alarm.id)
                    }
                }
            routineRepository.deleteRoutine(routineId)
        }
    }
}
