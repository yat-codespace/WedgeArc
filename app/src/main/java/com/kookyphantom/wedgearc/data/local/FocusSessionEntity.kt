package com.kookyphantom.wedgearc.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity storing completed or recorded focus wedge sessions.
 */
@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val taskName: String,
    val durationMinutes: Int,
    val completedAtMillis: Long,
    val isCompleted: Boolean = true,
)
