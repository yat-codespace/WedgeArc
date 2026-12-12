package com.kookyphantom.wedgearc.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FocusSessionEntity::class,
        RoutineEntity::class,
        RoutineStepEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class WedgeArcDatabase : RoomDatabase() {

    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun routineDao(): RoutineDao

    companion object {
        private const val DATABASE_NAME = "wedgearc.db"

        @Volatile
        private var instance: WedgeArcDatabase? = null

        fun getInstance(context: Context): WedgeArcDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(appContext: Context): WedgeArcDatabase {
            return Room.databaseBuilder(
                appContext,
                WedgeArcDatabase::class.java,
                DATABASE_NAME,
            )
                .addCallback(
                    object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            seedDefaultRoutines(db)
                        }
                    },
                )
                .build()
        }

        private fun seedDefaultRoutines(db: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()

            db.execSQL(
                "INSERT INTO routines (id, name, isTemplate, createdAtMillis) VALUES (1, 'Morning Launch', 1, ?)",
                arrayOf(now),
            )
            db.execSQL(
                "INSERT INTO routine_steps (routineId, stepOrder, title, durationMinutes) VALUES (1, 0, 'Hydrate & Clear Desk', 2)",
            )
            db.execSQL(
                "INSERT INTO routine_steps (routineId, stepOrder, title, durationMinutes) VALUES (1, 1, 'Quick Win', 15)",
            )
            db.execSQL(
                "INSERT INTO routine_steps (routineId, stepOrder, title, durationMinutes) VALUES (1, 2, 'Stretch', 5)",
            )

            db.execSQL(
                "INSERT INTO routines (id, name, isTemplate, createdAtMillis) VALUES (2, 'Deep Work Sprint', 1, ?)",
                arrayOf(now + 1),
            )
            db.execSQL(
                "INSERT INTO routine_steps (routineId, stepOrder, title, durationMinutes) VALUES (2, 0, 'Brain Dump', 5)",
            )
            db.execSQL(
                "INSERT INTO routine_steps (routineId, stepOrder, title, durationMinutes) VALUES (2, 1, 'Deep Focus', 25)",
            )
            db.execSQL(
                "INSERT INTO routine_steps (routineId, stepOrder, title, durationMinutes) VALUES (2, 2, 'Break', 5)",
            )
        }
    }
}
