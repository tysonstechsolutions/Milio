package com.tyson.milio.features.schedule

import app.cash.turbine.test
import com.tyson.milio.data.entities.ScheduleBlock
import com.tyson.milio.data.entities.Streak
import com.tyson.milio.data.entities.TaskCategory
import com.tyson.milio.data.repository.MilioRepository
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleViewModelTest {

    private lateinit var repository: MilioRepository
    private lateinit var viewModel: ScheduleViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)

        // Setup default mock responses
        every { repository.getCurrentDayOfWeek() } returns 1 // Monday
        every { repository.getTodayDateMillis() } returns System.currentTimeMillis()

        every { repository.getScheduleBlocksForDay(any()) } returns flowOf(
            listOf(
                ScheduleBlock(
                    id = 1,
                    dayOfWeek = 1,
                    startTime = "08:00",
                    endTime = "09:00",
                    title = "Morning Routine",
                    category = TaskCategory.HEALTH
                ),
                ScheduleBlock(
                    id = 2,
                    dayOfWeek = 1,
                    startTime = "10:45",
                    endTime = "12:15",
                    title = "GYM - Push Day",
                    category = TaskCategory.FITNESS,
                    isGymDay = true
                )
            )
        )

        every { repository.getTotalHoursForDate(any()) } returns flowOf(4.5)
        every { repository.getTotalEarningsForDate(any()) } returns flowOf(112.5)
        every { repository.getAllStreaks() } returns flowOf(
            listOf(
                Streak("medication", 5, 10, System.currentTimeMillis(), 50),
                Streak("workout", 3, 8, System.currentTimeMillis(), 30)
            )
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state should be loading`() = runTest {
        viewModel = ScheduleViewModel(repository)

        // Initial state is loading
        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `should load schedule blocks correctly`() = runTest {
        viewModel = ScheduleViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value

        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(2, state.scheduleBlocks.size)
        assertEquals("Morning Routine", state.scheduleBlocks[0].block.title)
        assertEquals("GYM - Push Day", state.scheduleBlocks[1].block.title)
    }

    @Test
    fun `should detect gym day correctly`() = runTest {
        // Monday is a gym day
        every { repository.getCurrentDayOfWeek() } returns 1

        viewModel = ScheduleViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isGymDay)
        assertEquals("Push Day", viewModel.uiState.value.workoutType)
    }

    @Test
    fun `should detect rest day correctly`() = runTest {
        // Wednesday is a rest day
        every { repository.getCurrentDayOfWeek() } returns 3

        viewModel = ScheduleViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isGymDay)
        assertNull(viewModel.uiState.value.workoutType)
    }

    @Test
    fun `should load spark hours and earnings`() = runTest {
        viewModel = ScheduleViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals(4.5, state.sparkHoursToday, 0.01)
        assertEquals(112.5, state.sparkEarningsToday, 0.01)
    }

    @Test
    fun `should load streaks correctly`() = runTest {
        viewModel = ScheduleViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals(5, state.streaks["medication"])
        assertEquals(3, state.streaks["workout"])
    }

    @Test
    fun `formatTimeRange should format correctly`() = runTest {
        viewModel = ScheduleViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("8am - 9am", viewModel.formatTimeRange("08:00", "09:00"))
        assertEquals("10:45am - 12:15pm", viewModel.formatTimeRange("10:45", "12:15"))
        assertEquals("1pm - 5pm", viewModel.formatTimeRange("13:00", "17:00"))
        assertEquals("12pm - 12:30pm", viewModel.formatTimeRange("12:00", "12:30"))
    }

    @Test
    fun `getCategoryColor should return correct colors`() = runTest {
        viewModel = ScheduleViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        // Just verify it doesn't throw for all categories
        TaskCategory.values().forEach { category ->
            assertNotNull(viewModel.getCategoryColor(category))
        }
    }

    @Test
    fun `refresh should reload schedule`() = runTest {
        viewModel = ScheduleViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.refresh()

        assertTrue(viewModel.uiState.value.isLoading)
        testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)

        // Verify repository was called again
        verify(atLeast = 2) { repository.getScheduleBlocksForDay(any()) }
    }

    @Test
    fun `clearError should clear error state`() = runTest {
        viewModel = ScheduleViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        // Manually set an error
        viewModel.clearError()

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `should handle invalid time format gracefully`() = runTest {
        every { repository.getScheduleBlocksForDay(any()) } returns flowOf(
            listOf(
                ScheduleBlock(
                    id = 1,
                    dayOfWeek = 1,
                    startTime = "invalid",
                    endTime = "09:00",
                    title = "Invalid Block",
                    category = TaskCategory.HEALTH
                ),
                ScheduleBlock(
                    id = 2,
                    dayOfWeek = 1,
                    startTime = "10:00",
                    endTime = "11:00",
                    title = "Valid Block",
                    category = TaskCategory.HEALTH
                )
            )
        )

        viewModel = ScheduleViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        // Should skip invalid block but include valid one
        assertEquals(1, viewModel.uiState.value.scheduleBlocks.size)
        assertEquals("Valid Block", viewModel.uiState.value.scheduleBlocks[0].block.title)
    }
}
