package com.tyson.milio.features.reading

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.core.Constants
import com.tyson.milio.data.entities.Book
import com.tyson.milio.data.entities.BookStatus
import com.tyson.milio.data.entities.ReadingGoal
import com.tyson.milio.data.entities.ReadingLog
import com.tyson.milio.data.repository.MilioRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

data class ReadingUiState(
    val currentlyReading: List<Book> = emptyList(),
    val allBooks: List<Book> = emptyList(),
    val pagesReadToday: Int = 0,
    val dailyPageGoal: Int = Constants.Reading.DEFAULT_DAILY_PAGES,
    val currentStreak: Int = 0,
    val booksFinishedThisYear: Int = 0,
    val yearlyBooksGoal: Int = Constants.Reading.DEFAULT_YEARLY_BOOKS,
    val isLoading: Boolean = true
)

@HiltViewModel
class ReadingViewModel @Inject constructor(
    private val repository: MilioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReadingUiState())
    val uiState: StateFlow<ReadingUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            // Initialize reading goal if not exists
            repository.getReadingGoal().collect { goal ->
                if (goal == null) {
                    repository.insertReadingGoal(ReadingGoal())
                }
            }
        }

        viewModelScope.launch {
            combine(
                repository.getCurrentlyReading(),
                repository.getAllBooks(),
                repository.getReadingGoal()
            ) { reading, all, goal ->
                val today = getTodayMillis()
                val pagesReadToday = repository.getTotalPagesForDate(today) ?: 0

                ReadingUiState(
                    currentlyReading = reading,
                    allBooks = all,
                    pagesReadToday = pagesReadToday,
                    dailyPageGoal = goal?.dailyPageGoal ?: Constants.Reading.DEFAULT_DAILY_PAGES,
                    currentStreak = goal?.currentStreak ?: 0,
                    booksFinishedThisYear = goal?.booksFinishedThisYear ?: 0,
                    yearlyBooksGoal = goal?.yearlyBooksGoal ?: Constants.Reading.DEFAULT_YEARLY_BOOKS,
                    isLoading = false
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun addBook(title: String, author: String, totalPages: Int, status: BookStatus) {
        viewModelScope.launch {
            val book = Book(
                title = title,
                author = author,
                totalPages = totalPages,
                status = status,
                startedAt = if (status == BookStatus.READING) System.currentTimeMillis() else null
            )
            repository.insertBook(book)
        }
    }

    fun startReading(bookId: Long) {
        viewModelScope.launch {
            repository.getBookById(bookId)?.let { book ->
                repository.updateBook(
                    book.copy(
                        status = BookStatus.READING,
                        startedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun finishBook(bookId: Long) {
        viewModelScope.launch {
            repository.getBookById(bookId)?.let { book ->
                repository.updateBook(
                    book.copy(
                        status = BookStatus.FINISHED,
                        currentPage = book.totalPages,
                        finishedAt = System.currentTimeMillis()
                    )
                )
                repository.incrementBooksFinished()
            }
        }
    }

    fun logReading(bookId: Long, pagesRead: Int, notes: String?) {
        viewModelScope.launch {
            repository.getBookById(bookId)?.let { book ->
                val today = getTodayMillis()
                val newPage = (book.currentPage + pagesRead).coerceAtMost(book.totalPages)

                // Create reading log
                val log = ReadingLog(
                    bookId = bookId,
                    date = today,
                    pagesRead = pagesRead,
                    startPage = book.currentPage,
                    endPage = newPage,
                    notes = notes
                )
                repository.insertReadingLog(log)

                // Update book progress
                repository.updateBook(book.copy(currentPage = newPage))

                // Update streak
                repository.updateReadingStreak(today)
            }
        }
    }

    private fun getTodayMillis(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}
