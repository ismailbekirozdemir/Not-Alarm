package com.notalarm.app.core.database.repository

import com.notalarm.app.core.database.dao.RoutineDao
import com.notalarm.app.core.database.entity.RoutineCompletionEntity
import com.notalarm.app.core.database.entity.RoutineEntity
import com.notalarm.app.core.database.entity.RoutineStepEntity
import com.notalarm.app.core.database.entity.RoutineWithSteps
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoutineRepository @Inject constructor(
    private val routineDao: RoutineDao
) {
    fun observeRoutines(): Flow<List<RoutineWithSteps>> = routineDao.observeRoutinesWithSteps()

    fun observeRoutineById(routineId: Long): Flow<RoutineWithSteps?> =
        routineDao.observeRoutineById(routineId)

    suspend fun getRoutineById(routineId: Long): RoutineWithSteps? =
        routineDao.getRoutineById(routineId)

    fun observeCompletionsSince(minEpochDay: Long): Flow<List<RoutineCompletionEntity>> =
        routineDao.observeCompletionsSince(minEpochDay)

    fun observeCompletionsForRoutineSince(
        routineId: Long,
        minEpochDay: Long
    ): Flow<List<RoutineCompletionEntity>> =
        routineDao.observeCompletionsForRoutineSince(routineId, minEpochDay)

    suspend fun saveRoutine(
        routine: RoutineEntity,
        steps: List<RoutineStepEntity>
    ): Long {
        return routineDao.upsertRoutineWithSteps(routine, steps)
    }

    suspend fun setStepCompleted(
        routineId: Long,
        stepId: Long,
        dateEpochDay: Long,
        completed: Boolean
    ) {
        if (completed) {
            routineDao.deleteStepCompletion(routineId, stepId, dateEpochDay)
            routineDao.insertCompletion(
                RoutineCompletionEntity(
                    routineId = routineId,
                    stepId = stepId,
                    dateEpochDay = dateEpochDay,
                    completedAt = System.currentTimeMillis()
                )
            )
        } else {
            routineDao.deleteStepCompletion(routineId, stepId, dateEpochDay)
        }
    }

    suspend fun markGuidedRoutineCompleted(
        routineId: Long,
        dateEpochDay: Long
    ) {
        routineDao.deleteWholeCompletion(routineId, dateEpochDay)
        routineDao.insertCompletion(
            RoutineCompletionEntity(
                routineId = routineId,
                stepId = null,
                dateEpochDay = dateEpochDay,
                completedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteRoutine(routineId: Long) {
        routineDao.deleteRoutineById(routineId)
    }
}
