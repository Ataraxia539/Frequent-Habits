package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * One record represents a sleep night. Minutes are local clock minutes after midnight.
 * target values are snapshots so later preference changes never rewrite history.
 */
@Entity(tableName = "sleep_logs", indices = [Index(value = ["sleepDate"], unique = true)])
data class SleepLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sleepDate: String,
    val trackingMode: String,
    val bedtimeMinutes: Int? = null,
    val wakeTimeMinutes: Int? = null,
    val bedtimeTargetMinutes: Int? = null,
    val wakeTargetMinutes: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_books", indices = [Index(value = ["normalizedName"], unique = true)])
data class ReadingBook(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val normalizedName: String
)

@Entity(tableName = "reading_days")
data class ReadingDayGoal(
    @PrimaryKey val readingDate: String,
    val goalMode: String,
    val pageGoal: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_sessions", indices = [Index(value = ["readingDate"]), Index(value = ["bookId"])])
data class ReadingSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val readingDate: String,
    val bookId: Int,
    val bookName: String,
    val fromPage: Int,
    val toPage: Int,
    val pagesRead: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface SleepReadingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSleepLog(log: SleepLog): Long

    @Query("SELECT * FROM sleep_logs WHERE sleepDate = :date LIMIT 1")
    fun observeSleepLog(date: String): Flow<SleepLog?>

    @Query("SELECT * FROM sleep_logs WHERE sleepDate = :date LIMIT 1")
    suspend fun getSleepLog(date: String): SleepLog?

    @Query("SELECT * FROM sleep_logs ORDER BY sleepDate DESC")
    fun observeSleepLogs(): Flow<List<SleepLog>>

    @Query("SELECT * FROM sleep_logs ORDER BY sleepDate DESC")
    suspend fun getAllSleepLogs(): List<SleepLog>

    @Query("DELETE FROM sleep_logs WHERE sleepDate = :date")
    suspend fun deleteSleepLog(date: String)

    @Query("DELETE FROM sleep_logs")
    suspend fun deleteAllSleepLogs()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBook(book: ReadingBook): Long

    @Query("SELECT * FROM reading_books ORDER BY name COLLATE NOCASE ASC")
    fun observeBooks(): Flow<List<ReadingBook>>

    @Query("SELECT * FROM reading_books ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllBooks(): List<ReadingBook>

    @Query("SELECT * FROM reading_books WHERE normalizedName = :normalizedName LIMIT 1")
    suspend fun getBookByNormalizedName(normalizedName: String): ReadingBook?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveReadingDayGoal(goal: ReadingDayGoal)

    @Query("SELECT * FROM reading_days WHERE readingDate = :date LIMIT 1")
    fun observeReadingDayGoal(date: String): Flow<ReadingDayGoal?>

    @Query("SELECT * FROM reading_days WHERE readingDate = :date LIMIT 1")
    suspend fun getReadingDayGoal(date: String): ReadingDayGoal?

    @Query("SELECT * FROM reading_days ORDER BY readingDate DESC")
    suspend fun getAllReadingDayGoals(): List<ReadingDayGoal?>

    @Query("DELETE FROM reading_days")
    suspend fun clearReadingDayGoals()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingSession(session: ReadingSession): Long

    @Query("SELECT * FROM reading_sessions WHERE readingDate = :date ORDER BY createdAt DESC")
    fun observeReadingSessions(date: String): Flow<List<ReadingSession>>

    @Query("SELECT * FROM reading_sessions ORDER BY readingDate DESC, createdAt DESC")
    fun observeAllReadingSessions(): Flow<List<ReadingSession>>

    @Query("SELECT * FROM reading_sessions ORDER BY readingDate DESC, createdAt DESC")
    suspend fun getAllReadingSessions(): List<ReadingSession>

    @Query("DELETE FROM reading_sessions WHERE id = :id")
    suspend fun deleteReadingSession(id: Int)

    @Query("DELETE FROM reading_sessions")
    suspend fun clearReadingSessions()

    @Query("DELETE FROM reading_books")
    suspend fun clearBooks()
}
