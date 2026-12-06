package com.notalarm.app.routines

import com.notalarm.app.core.database.entity.RoutineStepEntity
import com.notalarm.app.feature.routines.RoutineRunnerReducer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineRunnerReducerTest {

    private val steps = listOf(
        RoutineStepEntity(id = 1L, routineId = 10L, title = "Su iç", durationSeconds = 60, position = 0),
        RoutineStepEntity(id = 2L, routineId = 10L, title = "Plan yaz", durationSeconds = null, position = 1)
    )

    @Test
    fun runner_advancesTicksExtendsAndCompletesCleanly() {
        var state = RoutineRunnerReducer.initialize(10L, "Sabah Akışı", steps)
        assertTrue(state.isTimerRunning)
        assertEquals(60, state.remainingSeconds)
        assertEquals(0, state.currentStepIndex)

        state = RoutineRunnerReducer.tickOneSecond(state)
        assertEquals(59, state.remainingSeconds)

        state = RoutineRunnerReducer.addExtraSeconds(state, 60)
        assertEquals(119, state.remainingSeconds)

        state = RoutineRunnerReducer.advanceStep(state, markDone = true)
        assertEquals(1, state.currentStepIndex)
        assertEquals(1, state.completedStepsCount)
        assertFalse(state.isTimerRunning) // step 2 is untimed

        state = RoutineRunnerReducer.advanceStep(state, markDone = false)
        assertTrue(state.isFinished)
        assertEquals(1, state.completedStepsCount)
    }
}
