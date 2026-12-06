package com.notalarm.app.domain.routine

import com.notalarm.app.core.database.entity.RoutineCompletionEntity
import com.notalarm.app.core.database.entity.RoutineEntity
import com.notalarm.app.core.database.entity.RoutineStepEntity
import com.notalarm.app.core.model.RoutineMode
import com.notalarm.app.domain.alarm.WeekdayMask
import java.time.LocalDate

enum class DayCompletionStatus {
    COMPLETED,
    PARTIAL,
    MISSED,
    NOT_SCHEDULED
}

data class RoutineDayProgress(
    val completedSteps: Int,
    val totalSteps: Int,
    val isCompletedToday: Boolean,
    val completedStepIds: Set<Long>
) {
    val ratio: Float
        get() = when {
            isCompletedToday -> 1f
            totalSteps <= 0 -> 0f
            else -> (completedSteps.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
        }
}

object RoutineScheduleEvaluator {

    fun isScheduledOn(
        repeatDaysMask: Int,
        date: LocalDate
    ): Boolean {
        val masked = repeatDaysMask and WeekdayMask.EVERYDAY
        if (masked == WeekdayMask.NONE) return false
        return WeekdayMask.matches(masked, date.dayOfWeek)
    }

    fun evaluateDailyStatus(
        routine: RoutineEntity,
        steps: List<RoutineStepEntity>,
        completions: List<RoutineCompletionEntity>,
        date: LocalDate = LocalDate.now()
    ): RoutineDayProgress {
        val epochDay = date.toEpochDay()
        val dayCompletions = completions.filter {
            it.routineId == routine.id && it.dateEpochDay == epochDay
        }

        val hasWholeCompletion = dayCompletions.any { it.stepId == null }
        val completedStepIds = dayCompletions.mapNotNull { it.stepId }.toSet()
        val totalSteps = steps.size

        return when (routine.mode) {
            RoutineMode.GUIDED_SEQUENCE -> {
                val done = hasWholeCompletion || (totalSteps > 0 && steps.all { it.id in completedStepIds })
                val doneCount = if (done) totalSteps else completedStepIds.count { id -> steps.any { it.id == id } }
                RoutineDayProgress(
                    completedSteps = doneCount,
                    totalSteps = totalSteps,
                    isCompletedToday = done,
                    completedStepIds = if (done && totalSteps > 0) steps.map { it.id }.toSet() else completedStepIds
                )
            }

            RoutineMode.DAILY_CHECKLIST -> {
                val validStepIds = steps.map { it.id }.toSet()
                val matchedIds = completedStepIds.intersect(validStepIds)
                val done = hasWholeCompletion || (totalSteps > 0 && matchedIds.size == totalSteps)
                RoutineDayProgress(
                    completedSteps = matchedIds.size,
                    totalSteps = totalSteps,
                    isCompletedToday = done,
                    completedStepIds = matchedIds
                )
            }
        }
    }

    fun buildHistoryDots(
        routine: RoutineEntity,
        steps: List<RoutineStepEntity>,
        completions: List<RoutineCompletionEntity>,
        endDate: LocalDate = LocalDate.now(),
        days: Int = 7
    ): List<DayCompletionStatus> {
        val safeDays = days.coerceIn(1, 90)
        val createdEpochDay = java.time.Instant.ofEpochMilli(routine.createdAt)
            .atZone(java.time.ZoneId.systemDefault())
            .toLocalDate()
            .toEpochDay()

        return (safeDays - 1 downTo 0).map { offset ->
            val targetDate = endDate.minusDays(offset.toLong())
            val epochDay = targetDate.toEpochDay()
            val progress = evaluateDailyStatus(routine, steps, completions, targetDate)

            when {
                progress.isCompletedToday -> DayCompletionStatus.COMPLETED
                progress.completedSteps > 0 -> DayCompletionStatus.PARTIAL
                epochDay < createdEpochDay -> DayCompletionStatus.NOT_SCHEDULED
                !isScheduledOn(routine.repeatDaysMask, targetDate) -> DayCompletionStatus.NOT_SCHEDULED
                else -> DayCompletionStatus.MISSED
            }
        }
    }

    fun formatWindowTr(startMinute: Int?, endMinute: Int?): String? {
        if (startMinute == null || endMinute == null) return null
        fun fmt(m: Int): String {
            val safe = m.coerceIn(0, 1439)
            return "%02d:%02d".format(safe / 60, safe % 60)
        }
        return "${fmt(startMinute)} – ${fmt(endMinute)}"
    }
}
