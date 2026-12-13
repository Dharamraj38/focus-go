package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.FocusSession
import com.example.data.model.FocusTag
import com.example.data.model.FocusTask
import com.example.data.model.PomodoroConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [FocusSession::class, PomodoroConfig::class, FocusTag::class, FocusTask::class],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun focusDao(): FocusDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Version 4 -> 5: adds new preference columns, per-session focus rating / task link
         * and the tasks table. Uses ALTER TABLE so existing focus history is preserved
         * (previously any schema change wiped the database).
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pomodoro_config ADD COLUMN keepScreenOn INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE pomodoro_config ADD COLUMN dndDuringFocus INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE pomodoro_config ADD COLUMN dailyReminderEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE pomodoro_config ADD COLUMN dailyReminderHour INTEGER NOT NULL DEFAULT 9")
                db.execSQL("ALTER TABLE pomodoro_config ADD COLUMN dailyReminderMinute INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE pomodoro_config ADD COLUMN askFocusRating INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE focus_sessions ADD COLUMN focusRating INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE focus_sessions ADD COLUMN taskId INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `focus_tasks` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`tag` TEXT NOT NULL, " +
                        "`estimatedPomodoros` INTEGER NOT NULL, " +
                        "`completedPomodoros` INTEGER NOT NULL, " +
                        "`isDone` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`completedAt` INTEGER NOT NULL)"
                )
            }
        }

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pomodoro_focus_database"
                )
                    .addCallback(DatabaseCallback(scope))
                    .addMigrations(MIGRATION_4_5)
                    // Only used for very old pre-release schemas (v1-v3) that have no migration path.
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        val dao = database.focusDao()
                        // Populate default settings
                        dao.saveConfig(PomodoroConfig())
                        // Populate default tags
                        dao.insertTags(FocusTag.DEFAULT_TAGS)
                    }
                }
            }
        }
    }
}
