package com.kookyphantom.wedgearc.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Room entity representing a multi-step focus routine template or custom routine.
 */
@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val isTemplate: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

/**
 * Room entity representing an ordered micro-step belonging to a [RoutineEntity].
 */
@Entity(
    tableName = "routine_steps",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["routineId"])],
)
data class RoutineStepEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val routineId: Long,
    val stepOrder: Int,
    val title: String,
    val durationMinutes: Int,
)

/**
 * Combined view of a [RoutineEntity] and its ordered [RoutineStepEntity] list.
 */
data class RoutineWithSteps(
    @Embedded val routine: RoutineEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "routineId",
    )
    val steps: List<RoutineStepEntity>,
) {
    val orderedSteps: List<RoutineStepEntity>
        get() = steps.sortedBy { it.stepOrder }

    val totalMinutes: Int
        get() = steps.sumOf { it.durationMinutes }
}
