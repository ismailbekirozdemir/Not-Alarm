package com.notalarm.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.notalarm.app.core.database.entity.RoutineCompletionEntity
import com.notalarm.app.core.database.entity.RoutineEntity
import com.notalarm.app.core.database.entity.RoutineStepEntity
import com.notalarm.app.core.database.entity.RoutineWithSteps
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {

    @Transaction
    @Query("SELECT * FROM routines ORDER BY position ASC, id ASC")
    fun observeRoutinesWithSteps(): Flow<List<RoutineWithSteps>>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :routineId")
    fun observeRoutineById(routineId: Long): Flow<RoutineWithSteps?>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :routineId")
    suspend fun getRoutineById(routineId: Long): RoutineWithSteps?

    @Transaction
    @Query("SELECT * FROM routines ORDER BY id ASC")
    suspend fun getAllRoutinesSnapshot(): List<RoutineWithSteps>

    @Query("SELECT * FROM routine_completions WHERE dateEpochDay >= :minEpochDay ORDER BY dateEpochDay ASC")
    fun observeCompletionsSince(minEpochDay: Long): Flow<List<RoutineCompletionEntity>>

    @Query("SELECT * FROM routine_completions WHERE routineId = :routineId AND dateEpochDay >= :minEpochDay ORDER BY dateEpochDay ASC")
    fun observeCompletionsForRoutineSince(routineId: Long, minEpochDay: Long): Flow<List<RoutineCompletionEntity>>

    @Query("SELECT * FROM routine_completions ORDER BY id ASC")
    suspend fun getAllCompletionsSnapshot(): List<RoutineCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: RoutineEntity): Long

    @Update
    suspend fun updateRoutine(routine: RoutineEntity)

    @Query("DELETE FROM routines WHERE id = :routineId")
    suspend fun deleteRoutineById(routineId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<RoutineStepEntity>)

    @Query("DELETE FROM routine_steps WHERE routineId = :routineId")
    suspend fun deleteStepsForRoutine(routineId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletion(completion: RoutineCompletionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletions(completions: List<RoutineCompletionEntity>)

    @Query("DELETE FROM routine_completions WHERE routineId = :routineId AND stepId = :stepId AND dateEpochDay = :dateEpochDay")
    suspend fun deleteStepCompletion(routineId: Long, stepId: Long, dateEpochDay: Long)

    @Query("DELETE FROM routine_completions WHERE routineId = :routineId AND stepId IS NULL AND dateEpochDay = :dateEpochDay")
    suspend fun deleteWholeCompletion(routineId: Long, dateEpochDay: Long)

    @Query("DELETE FROM routines")
    suspend fun deleteAllRoutines()

    @Transaction
    suspend fun upsertRoutineWithSteps(
        routine: RoutineEntity,
        steps: List<RoutineStepEntity>
    ): Long {
        val routineId = if (routine.id == 0L) {
            insertRoutine(routine)
        } else {
            updateRoutine(routine)
            routine.id
        }
        deleteStepsForRoutine(routineId)
        if (steps.isNotEmpty()) {
            insertSteps(
                steps.mapIndexed { idx, step ->
                    step.copy(id = 0L, routineId = routineId, position = idx)
                }
            )
        }
        return routineId
    }
}
