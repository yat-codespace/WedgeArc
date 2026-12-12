package com.kookyphantom.wedgearc.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {

    @Transaction
    @Query("SELECT * FROM routines ORDER BY isTemplate DESC, createdAtMillis ASC")
    fun observeRoutinesWithSteps(): Flow<List<RoutineWithSteps>>

    @Insert
    suspend fun insertRoutine(routine: RoutineEntity): Long

    @Insert
    suspend fun insertSteps(steps: List<RoutineStepEntity>)

    @Transaction
    suspend fun insertRoutineWithSteps(
        name: String,
        isTemplate: Boolean,
        steps: List<Pair<String, Int>>,
    ): Long {
        val routineId = insertRoutine(
            RoutineEntity(
                name = name,
                isTemplate = isTemplate,
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
        val stepEntities = steps.mapIndexed { index, (title, minutes) ->
            RoutineStepEntity(
                routineId = routineId,
                stepOrder = index,
                title = title,
                durationMinutes = minutes,
            )
        }
        insertSteps(stepEntities)
        return routineId
    }

    @Query("DELETE FROM routines WHERE id = :routineId")
    suspend fun deleteRoutineById(routineId: Long)
}
