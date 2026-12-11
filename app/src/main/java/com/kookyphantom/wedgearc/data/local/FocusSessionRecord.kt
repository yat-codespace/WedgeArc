package com.kookyphantom.wedgearc.data.local

/**
 * Local persistence model representing a completed or interrupted focus session.
 */
data class FocusSessionRecord(
    val id: Long = 0L,
    val taskName: String,
    val plannedDurationSeconds: Int,
    val completedDurationSeconds: Int,
    val completedAtEpochMillis: Long,
)

/**
 * Contract for local persistence of focus sessions.
 */
interface FocusSessionLocalDataSource {
    suspend fun saveSession(record: FocusSessionRecord)
    suspend fun getRecentSessions(limit: Int = 20): List<FocusSessionRecord>
}
