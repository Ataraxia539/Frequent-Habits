package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private fun safeAddColumn(db: SupportSQLiteDatabase, table: String, column: String, type: String) {
    try {
        var columnExists = false
        val cursor = db.query("PRAGMA table_info(`$table`)")
        cursor.use { c ->
            val nameIndex = c.getColumnIndex("name")
            if (nameIndex != -1) {
                while (c.moveToNext()) {
                    if (c.getString(nameIndex).equals(column, ignoreCase = true)) {
                        columnExists = true
                        break
                    }
                }
            }
        }
        if (!columnExists) {
            db.execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $type")
        }
    } catch (_: Exception) {
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "isNegative", "INTEGER NOT NULL DEFAULT 0")
        safeAddColumn(db, "habits", "type", "TEXT NOT NULL DEFAULT 'BINARY'")
        safeAddColumn(db, "habits", "unit", "TEXT NOT NULL DEFAULT ''")
        safeAddColumn(db, "habits", "targetValue", "REAL NOT NULL DEFAULT 1.0")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "frequency", "TEXT NOT NULL DEFAULT 'DAILY'")
        safeAddColumn(db, "habits", "specificDays", "TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "reminderEnabled", "INTEGER NOT NULL DEFAULT 0")
        safeAddColumn(db, "habits", "reminderHour", "INTEGER NOT NULL DEFAULT 18")
        safeAddColumn(db, "habits", "reminderMinute", "INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habit_logs", "isPaused", "INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "isArchived", "INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "customReminders", "TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "description", "TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `time_capsule_notes` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                `type` TEXT NOT NULL, 
                `targetPeriod` TEXT NOT NULL, 
                `content` TEXT NOT NULL, 
                `createdAt` INTEGER NOT NULL
            )
        """.trimIndent())
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `milestone_rewards` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                `habitId` INTEGER NOT NULL, 
                `rewardText` TEXT NOT NULL, 
                `isRedeemed` INTEGER NOT NULL, 
                `unlockedAt` INTEGER NOT NULL, 
                `conditionType` TEXT NOT NULL, 
                `conditionValue` INTEGER NOT NULL, 
                `trophyId` TEXT NOT NULL, 
                FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_milestone_rewards_habitId` ON `milestone_rewards` (`habitId`)")
    }
}

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "clickIncrement", "REAL NOT NULL DEFAULT 1.0")
    }
}

val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "milestone_rewards", "description", "TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "minimalViableValue", "REAL")
        safeAddColumn(db, "habits", "minimalViableText", "TEXT NOT NULL DEFAULT ''")
        safeAddColumn(db, "habit_logs", "isMinimalViable", "INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "why", "TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "stackedOnHabitId", "INTEGER")
    }
}

val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "isFinishable", "INTEGER NOT NULL DEFAULT 0")
        safeAddColumn(db, "habits", "totalTargetValue", "REAL")
        safeAddColumn(db, "habits", "isCompletedGoal", "INTEGER NOT NULL DEFAULT 0")
        safeAddColumn(db, "habits", "completedAt", "INTEGER")
        safeAddColumn(db, "habits", "completionNote", "TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "difficulty", "TEXT NOT NULL DEFAULT 'MEDIUM'")
    }
}

val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "challengeMode", "TEXT NOT NULL DEFAULT 'ACCUMULATE'")
        safeAddColumn(db, "habits", "challengeSuccessRate", "INTEGER NOT NULL DEFAULT 90")
    }
}

val MIGRATION_18_19 = object : Migration(18, 19) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "folderId", "INTEGER")
    }
}

val MIGRATION_19_20 = object : Migration(19, 20) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Schema hash alignment for Habit defaultValue annotations
        safeAddColumn(db, "habits", "folderId", "INTEGER")
    }
}

val MIGRATION_20_21 = object : Migration(20, 21) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS `sleep_logs` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `sleepDate` TEXT NOT NULL,
            `trackingMode` TEXT NOT NULL,
            `bedtimeMinutes` INTEGER,
            `wakeTimeMinutes` INTEGER,
            `bedtimeTargetMinutes` INTEGER,
            `wakeTargetMinutes` INTEGER,
            `createdAt` INTEGER NOT NULL,
            `updatedAt` INTEGER NOT NULL
        )""".trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_sleep_logs_sleepDate` ON `sleep_logs` (`sleepDate`)")
        db.execSQL("""CREATE TABLE IF NOT EXISTS `reading_books` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `name` TEXT NOT NULL,
            `normalizedName` TEXT NOT NULL
        )""".trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_reading_books_normalizedName` ON `reading_books` (`normalizedName`)")
        db.execSQL("""CREATE TABLE IF NOT EXISTS `reading_sessions` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `readingDate` TEXT NOT NULL,
            `bookId` INTEGER NOT NULL,
            `bookName` TEXT NOT NULL,
            `fromPage` INTEGER NOT NULL,
            `toPage` INTEGER NOT NULL,
            `pagesRead` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL
        )""".trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_reading_sessions_readingDate` ON `reading_sessions` (`readingDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_reading_sessions_bookId` ON `reading_sessions` (`bookId`)")
    }
}

val MIGRATION_22_23 = object : Migration(22, 23) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "habitKind", "TEXT NOT NULL DEFAULT 'NORMAL'")
        safeAddColumn(db, "habits", "sleepMode", "TEXT NOT NULL DEFAULT 'BOTH'")
        safeAddColumn(db, "habits", "bedtimeTargetMinutes", "INTEGER NOT NULL DEFAULT 1320")
        safeAddColumn(db, "habits", "wakeTargetMinutes", "INTEGER NOT NULL DEFAULT 420")
        safeAddColumn(db, "habits", "readingGoalPolicy", "TEXT NOT NULL DEFAULT 'DAILY_GOAL'")
        safeAddColumn(db, "habits", "readingPageGoal", "INTEGER NOT NULL DEFAULT 20")
    }
}

val MIGRATION_21_22 = object : Migration(21, 22) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS `reading_days` (
            `readingDate` TEXT NOT NULL,
            `goalMode` TEXT NOT NULL,
            `pageGoal` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL,
            PRIMARY KEY(`readingDate`)
        )""".trimIndent())
    }
}

val MIGRATION_23_24 = object : Migration(23, 24) {
    override fun migrate(db: SupportSQLiteDatabase) {
        safeAddColumn(db, "habits", "metricType", "TEXT NOT NULL DEFAULT 'STANDARD'")
        safeAddColumn(db, "habits", "timeTargetMinutes", "INTEGER NOT NULL DEFAULT 780")
        safeAddColumn(db, "habits", "timeRule", "TEXT NOT NULL DEFAULT 'BEFORE'")
        db.execSQL("""CREATE TABLE IF NOT EXISTS `habit_metric_entries` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `habitId` INTEGER NOT NULL,
            `date` TEXT NOT NULL,
            `metricType` TEXT NOT NULL,
            `timeMinutes` INTEGER,
            `amount` REAL,
            `label` TEXT NOT NULL,
            `rangeStart` INTEGER,
            `rangeEnd` INTEGER,
            `targetSnapshot` REAL,
            `timeTargetMinutesSnapshot` INTEGER,
            `timeRuleSnapshot` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL,
            FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )""".trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_metric_entries_habitId` ON `habit_metric_entries` (`habitId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_metric_entries_date` ON `habit_metric_entries` (`date`)")
    }
}

@Database(entities = [Habit::class, HabitLog::class, HabitMetricEntry::class, DailyNote::class, TimeCapsuleNote::class, MilestoneReward::class, SleepLog::class, ReadingBook::class, ReadingSession::class, ReadingDayGoal::class], version = 24, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun sleepReadingDao(): SleepReadingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "habits_database"
            )
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
                MIGRATION_12_13,
                MIGRATION_13_14,
                MIGRATION_14_15,
                MIGRATION_15_16,
                MIGRATION_16_17,
                MIGRATION_17_18,
                MIGRATION_18_19,
                MIGRATION_19_20,
                MIGRATION_20_21,
                MIGRATION_21_22,
                MIGRATION_22_23,
                MIGRATION_23_24
            )
            .fallbackToDestructiveMigration()
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                if (INSTANCE != null) return INSTANCE!!
                val db = try {
                    buildDatabase(context)
                } catch (e: Throwable) {
                    android.util.Log.e("AppDatabase", "Failed to build Room DB, trying reset", e)
                    try {
                        context.deleteDatabase("habits_database")
                        buildDatabase(context)
                    } catch (e2: Throwable) {
                        android.util.Log.e("AppDatabase", "Fatal DB build failure, using in-memory database", e2)
                        Room.inMemoryDatabaseBuilder(context.applicationContext, AppDatabase::class.java)
                            .fallbackToDestructiveMigration()
                            .fallbackToDestructiveMigrationOnDowngrade()
                            .build()
                    }
                }
                INSTANCE = db
                db
            }
        }
    }
}
