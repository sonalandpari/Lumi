package com.example.lumi.routine

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

object SessionStatus {
    const val ACTIVE = "ACTIVE"
    const val COMPLETED = "COMPLETED"
    const val ABANDONED = "ABANDONED"
}

object ProgressStatus {
    const val PENDING = "PENDING"
    const val DONE = "DONE"
    const val SKIPPED = "SKIPPED"
}

// One run of a routine, e.g. "this morning's Morning Routine"
@Entity(tableName = "routine_sessions")
data class RoutineSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: String,
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val status: String = SessionStatus.ACTIVE
)

// Progress on one activity (stepId = null) or one checklist step inside it
@Entity(tableName = "progress_records", indices = [Index("sessionId")])
data class ProgressRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val activityId: String,
    val stepId: String? = null,
    val status: String = ProgressStatus.PENDING,
    val skipReason: String? = null,
    val choice: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

// Long-term history for tracked activities, e.g. Hair Wash
@Entity(tableName = "tracked_entries")
data class TrackedEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackedKey: String,
    val performedAt: Long = System.currentTimeMillis(),
    val sessionId: Long? = null,
    val detail: String = ""
)

@Dao
interface RoutineDao {
    @Insert
    suspend fun insertSession(session: RoutineSession): Long

    @Query("SELECT * FROM routine_sessions WHERE id = :id")
    suspend fun getSession(id: Long): RoutineSession?

    @Query("SELECT * FROM routine_sessions WHERE routineId = :routineId AND status = 'ACTIVE' ORDER BY startedAt DESC LIMIT 1")
    fun observeActiveSession(routineId: String): Flow<RoutineSession?>

    @Query("SELECT * FROM routine_sessions WHERE routineId = :routineId AND status = 'ACTIVE' ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActiveSession(routineId: String): RoutineSession?

    @Update
    suspend fun updateSession(session: RoutineSession)

    @Insert
    suspend fun insertProgress(record: ProgressRecord): Long

    @Query("SELECT * FROM progress_records WHERE sessionId = :sessionId")
    suspend fun getProgress(sessionId: Long): List<ProgressRecord>

    @Query("SELECT * FROM progress_records WHERE sessionId = :sessionId")
    fun observeProgress(sessionId: Long): Flow<List<ProgressRecord>>

    @Update
    suspend fun updateProgress(record: ProgressRecord)

    @Insert
    suspend fun insertTracked(entry: TrackedEntry): Long

    @Query("SELECT * FROM tracked_entries WHERE trackedKey = :key ORDER BY performedAt DESC LIMIT 1")
    suspend fun lastTracked(key: String): TrackedEntry?

    @Query("DELETE FROM progress_records WHERE sessionId = :sessionId")
    suspend fun deleteProgressFor(sessionId: Long)

    @Query("DELETE FROM routine_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("DELETE FROM tracked_entries WHERE trackedKey = :key")
    suspend fun deleteTracked(key: String)

    @Query("DELETE FROM tracked_entries WHERE trackedKey = :key AND sessionId = :sessionId")
    suspend fun deleteTrackedForSession(key: String, sessionId: Long)
}