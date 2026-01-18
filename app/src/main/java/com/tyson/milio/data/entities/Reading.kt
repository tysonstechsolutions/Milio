package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * A book being tracked for reading.
 */
@Serializable
@Entity(tableName = "books")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val totalPages: Int,
    val currentPage: Int = 0,
    val coverUrl: String? = null,
    val isbn: String? = null,
    val genre: String? = null,
    val status: BookStatus = BookStatus.READING,
    val startedAt: Long? = null,
    val finishedAt: Long? = null,
    val rating: Int? = null,            // 1-5 stars
    val notes: String? = null,
    val dailyPageGoal: Int = 20,        // Target pages per day
    val createdAt: Long = System.currentTimeMillis()
) {
    val progressPercent: Float
        get() = if (totalPages > 0) (currentPage.toFloat() / totalPages) * 100 else 0f

    val pagesRemaining: Int
        get() = totalPages - currentPage

    val estimatedDaysToFinish: Int
        get() = if (dailyPageGoal > 0) (pagesRemaining + dailyPageGoal - 1) / dailyPageGoal else 0
}

enum class BookStatus {
    WANT_TO_READ,
    READING,
    FINISHED,
    ABANDONED
}

/**
 * Log of reading sessions.
 */
@Serializable
@Entity(tableName = "reading_logs")
data class ReadingLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val date: Long,                      // Date of reading session
    val pagesRead: Int,
    val startPage: Int,
    val endPage: Int,
    val durationMinutes: Int? = null,    // How long the session was
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Reading goals and streaks.
 */
@Serializable
@Entity(tableName = "reading_goals")
data class ReadingGoal(
    @PrimaryKey val id: Long = 1,        // Single row for global goals
    val dailyPageGoal: Int = 20,
    val dailyMinutesGoal: Int = 30,
    val weeklyBooksGoal: Int = 0,        // 0 = no weekly goal
    val yearlyBooksGoal: Int = 12,       // One book per month
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastReadDate: Long? = null,
    val booksFinishedThisYear: Int = 0
)
