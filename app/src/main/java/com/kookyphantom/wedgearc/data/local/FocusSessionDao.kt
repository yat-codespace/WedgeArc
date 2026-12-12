package com.kookyphantom.wedgearc.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity): Long

    @Query("SELECT * FROM focus_sessions WHERE isCompleted = 1 ORDER BY completedAtMillis DESC")
    fun observeCompletedSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY completedAtMillis DESC LIMIT :limit")
    fun observeRecentSessions(limit: Int = 25): Flow<List<FocusSessionEntity>>
}
