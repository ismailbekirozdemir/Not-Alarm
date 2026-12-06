package com.notalarm.app.domain

import com.notalarm.app.core.database.entity.RoutineCompletionEntity
import com.notalarm.app.core.database.entity.RoutineEntity
import com.notalarm.app.core.database.entity.RoutineStepEntity
import com.notalarm.app.core.model.RoutineMode
import com.notalarm.app.domain.alarm.WeekdayMask
import com.notalarm.app.domain.routine.DayCompletionStatus
import com.notalarm.app.domain.routine.RoutineScheduleEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class RoutineScheduleEvaluatorTest {

    private val createdDate = LocalDate.of(2026, 5, 1)
    private val createdMs = createdDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun dailyChecklist_tracksProgressAndResetsOnNewDay() {
        val routine = RoutineEntity(
            id = 1L,
            name = "Akşam Rutini",
            mode = RoutineMode.DAILY_CHECKLIST,
            repeatDaysMask = WeekdayMask.EVERYDAY,
            createdAt = createdMs
        )
        val steps = listOf(
            RoutineStepEntity(id = 10L, routineId = 1L, title = "Su iç", position = 0),
            RoutineStepEntity(id = 11L, routineId = 1L, title = "Yarını planla", position = 1)
        )
        val day1 = LocalDate.of(2026, 5, 4)
        val day2 = LocalDate.of(2026, 5, 5)

        val completions = listOf(
            RoutineCompletionEntity(id = 1L, routineId = 1L, stepId = 10L, dateEpochDay = day1.toEpochDay(), completedAt = createdMs),
            RoutineCompletionEntity(id = 2L, routineId = 1L, stepId = 11L, dateEpochDay = day1.toEpochDay(), completedAt = createdMs)
        )

        val statusDay1 = RoutineScheduleEvaluator.evaluateDailyStatus(routine, steps, completions, day1)
        assertTrue(statusDay1.isCompletedToday)
        assertEquals(2, statusDay1.completedSteps)

        val statusDay2 = RoutineScheduleEvaluator.evaluateDailyStatus(routine, steps, completions, day2)
        assertFalse(statusDay2.isCompletedToday)
        assertEquals(0, statusDay2.completedSteps)
    }

    @Test
    fun historyDots_marksCompletedPartialMissedAndNotScheduled() {
        val routine = RoutineEntity(
            id = 2L,
            name = "Hafta İçi Odak",
            mode = RoutineMode.DAILY_CHECKLIST,
            repeatDaysMask = WeekdayMask.WEEKDAYS,
            createdAt = createdMs
        )
        val steps = listOf(
            RoutineStepEntity(id = 20L, routineId = 2L, title = "Adım 1", position = 0),
            RoutineStepEntity(id = 21L, routineId = 2L, title = "Adım 2", position = 1)
        )

        // End date: Sunday 2026-05-10 (7 days: Mon May 4 .. Sun May 10)
        val mon = LocalDate.of(2026, 5, 4)
        val tue = LocalDate.of(2026, 5, 5)
        val sun = LocalDate.of(2026, 5, 10)

        val completions = listOf(
            RoutineCompletionEntity(id = 1L, routineId = 2L, stepId = 20L, dateEpochDay = mon.toEpochDay(), completedAt = createdMs),
            RoutineCompletionEntity(id = 2L, routineId = 2L, stepId = 21L, dateEpochDay = mon.toEpochDay(), completedAt = createdMs),
            RoutineCompletionEntity(id = 3L, routineId = 2L, stepId = 20L, dateEpochDay = tue.toEpochDay(), completedAt = createdMs)
        )

        val dots = RoutineScheduleEvaluator.buildHistoryDots(routine, steps, completions, endDate = sun, days = 7)
        assertEquals(7, dots.size)
        assertEquals(DayCompletionStatus.COMPLETED, dots[0]) // Mon
        assertEquals(DayCompletionStatus.PARTIAL, dots[1])   // Tue
        assertEquals(DayCompletionStatus.MISSED, dots[2])    // Wed
        assertEquals(DayCompletionStatus.MISSED, dots[3])    // Thu
        assertEquals(DayCompletionStatus.MISSED, dots[4])    // Fri
        assertEquals(DayCompletionStatus.NOT_SCHEDULED, dots[5]) // Sat
        assertEquals(DayCompletionStatus.NOT_SCHEDULED, dots[6]) // Sun
    }

    @Test
    fun guidedSequence_completesWithWholeRecord() {
        val routine = RoutineEntity(
            id = 3L,
            name = "Sabah Akışı",
            mode = RoutineMode.GUIDED_SEQUENCE,
            repeatDaysMask = WeekdayMask.EVERYDAY,
            createdAt = createdMs
        )
        val steps = listOf(
            RoutineStepEntity(id = 30L, routineId = 3L, title = "Esneme", durationSeconds = 120, position = 0),
            RoutineStepEntity(id = 31L, routineId = 3L, title = "Planlama", durationSeconds = 180, position = 1)
        )
        val today = LocalDate.of(2026, 5, 6)
        val completions = listOf(
            RoutineCompletionEntity(id = 5L, routineId = 3L, stepId = null, dateEpochDay = today.toEpochDay(), completedAt = createdMs)
        )

        val status = RoutineScheduleEvaluator.evaluateDailyStatus(routine, steps, completions, today)
        assertTrue(status.isCompletedToday)
        assertEquals(2, status.completedSteps)
        assertEquals(1f, status.ratio)
    }
}
