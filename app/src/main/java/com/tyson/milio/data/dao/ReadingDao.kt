package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.Book
import com.tyson.milio.data.entities.BookStatus
import com.tyson.milio.data.entities.ReadingGoal
import com.tyson.milio.data.entities.ReadingLog
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingDao {
    // Books
    @Query("SELECT * FROM books WHERE status = :status ORDER BY createdAt DESC")
    fun getBooksByStatus(status: BookStatus): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE status = 'READING' ORDER BY createdAt DESC")
    fun getCurrentlyReading(): Flow<List<Book>>

    @Query("SELECT * FROM books ORDER BY createdAt DESC")
    fun getAllBooks(): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getBookById(id: Long): Book?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: Book): Long

    @Update
    suspend fun updateBook(book: Book)

    @Delete
    suspend fun deleteBook(book: Book)

    @Query("UPDATE books SET currentPage = :page WHERE id = :bookId")
    suspend fun updateProgress(bookId: Long, page: Int)

    @Query("UPDATE books SET status = :status, finishedAt = :finishedAt WHERE id = :bookId")
    suspend fun updateStatus(bookId: Long, status: BookStatus, finishedAt: Long? = null)

    // Reading Logs
    @Query("SELECT * FROM reading_logs WHERE bookId = :bookId ORDER BY date DESC")
    fun getLogsForBook(bookId: Long): Flow<List<ReadingLog>>

    @Query("SELECT * FROM reading_logs WHERE date = :date ORDER BY createdAt DESC")
    fun getLogsForDate(date: Long): Flow<List<ReadingLog>>

    @Query("SELECT * FROM reading_logs WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC")
    fun getLogsForDateRange(startDate: Long, endDate: Long): Flow<List<ReadingLog>>

    @Query("SELECT SUM(pagesRead) FROM reading_logs WHERE date = :date")
    suspend fun getTotalPagesForDate(date: Long): Int?

    @Query("SELECT SUM(durationMinutes) FROM reading_logs WHERE date = :date")
    suspend fun getTotalMinutesForDate(date: Long): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ReadingLog): Long

    @Delete
    suspend fun deleteLog(log: ReadingLog)

    // Reading Goals
    @Query("SELECT * FROM reading_goals WHERE id = 1")
    fun getReadingGoal(): Flow<ReadingGoal?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: ReadingGoal)

    @Query("UPDATE reading_goals SET currentStreak = :streak, lastReadDate = :date WHERE id = 1")
    suspend fun updateStreak(streak: Int, date: Long)

    @Query("UPDATE reading_goals SET booksFinishedThisYear = booksFinishedThisYear + 1 WHERE id = 1")
    suspend fun incrementBooksFinished()

    // Stats
    @Query("SELECT COUNT(*) FROM books WHERE status = 'FINISHED' AND finishedAt >= :startOfYear")
    suspend fun getBooksFinishedThisYear(startOfYear: Long): Int

    @Query("SELECT SUM(pagesRead) FROM reading_logs WHERE date >= :startDate")
    suspend fun getTotalPagesRead(startDate: Long): Int?
}
