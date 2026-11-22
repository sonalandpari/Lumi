package com.example.lumi.routine

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [RoutineSession::class, ProgressRecord::class, TrackedEntry::class],
    version = 2,
    exportSchema = false
)
abstract class RoutinesDatabase : RoomDatabase() {
    abstract fun routineDao(): RoutineDao

    companion object {
        @Volatile
        private var instance: RoutinesDatabase? = null

        fun get(context: Context): RoutinesDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RoutinesDatabase::class.java,
                    "routines.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build().also { instance = it }
            }
    }
}

// Writes a test session, reads it back, then deletes it again.
suspend fun runRoutinesSelfTest(context: Context): String {
    val dao = RoutinesDatabase.get(context).routineDao()
    val sessionId = dao.insertSession(RoutineSession(routineId = RoutineCatalog.morning.id))
    dao.insertProgress(
        ProgressRecord(
            sessionId = sessionId,
            activityId = "get_out_of_bed",
            status = ProgressStatus.DONE,
            completedAt = System.currentTimeMillis()
        )
    )
    dao.insertProgress(
        ProgressRecord(
            sessionId = sessionId,
            activityId = "shower",
            stepId = "hair_wash",
            status = ProgressStatus.SKIPPED,
            skipReason = "No time"
        )
    )
    dao.insertTracked(TrackedEntry(trackedKey = "selftest", sessionId = sessionId))

    val session = dao.getSession(sessionId)
    val progress = dao.getProgress(sessionId)
    val tracked = dao.lastTracked("selftest")

    dao.deleteProgressFor(sessionId)
    dao.deleteSession(sessionId)
    dao.deleteTracked("selftest")

    return "Session ${session?.status}, ${progress.size} progress rows, tracked ok = ${tracked != null}"
}