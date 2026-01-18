package com.tyson.milio.data.repository

import com.tyson.milio.core.Constants
import com.tyson.milio.data.MilioDatabase
import com.tyson.milio.data.dao.*
import com.tyson.milio.data.entities.*
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.*

@OptIn(ExperimentalCoroutinesApi::class)
class MilioRepositoryTest {

    private lateinit var database: MilioDatabase
    private lateinit var taskDao: TaskDao
    private lateinit var scheduleBlockDao: ScheduleBlockDao
    private lateinit var sparkShiftDao: SparkShiftDao
    private lateinit var streakDao: StreakDao
    private lateinit var quickWinDao: QuickWinDao
    private lateinit var cleaningTaskDao: CleaningTaskDao
    private lateinit var energyLogDao: EnergyLogDao
    private lateinit var medicationDao: MedicationDao
    private lateinit var repository: MilioRepository

    @Before
    fun setup() {
        database = mockk()
        taskDao = mockk(relaxed = true)
        scheduleBlockDao = mockk(relaxed = true)
        sparkShiftDao = mockk(relaxed = true)
        streakDao = mockk(relaxed = true)
        quickWinDao = mockk(relaxed = true)
        cleaningTaskDao = mockk(relaxed = true)
        energyLogDao = mockk(relaxed = true)
        medicationDao = mockk(relaxed = true)

        every { database.taskDao() } returns taskDao
        every { database.scheduleBlockDao() } returns scheduleBlockDao
        every { database.sparkShiftDao() } returns sparkShiftDao
        every { database.streakDao() } returns streakDao
        every { database.quickWinDao() } returns quickWinDao
        every { database.cleaningTaskDao() } returns cleaningTaskDao
        every { database.energyLogDao() } returns energyLogDao
        every { database.medicationDao() } returns medicationDao

        repository = MilioRepository(database)
    }

    @Test
    fun `getTasksForDate should return tasks from dao`() = runTest {
        val testDate = System.currentTimeMillis()
        val expectedTasks = listOf(
            Task(id = 1, title = "Task 1", scheduledDate = testDate),
            Task(id = 2, title = "Task 2", scheduledDate = testDate)
        )
        every { taskDao.getTasksForDate(testDate) } returns flowOf(expectedTasks)

        val result = repository.getTasksForDate(testDate).first()

        assertEquals(2, result.size)
        assertEquals("Task 1", result[0].title)
        verify { taskDao.getTasksForDate(testDate) }
    }

    @Test
    fun `getScheduleBlocksForDay should return blocks for specific day`() = runTest {
        val dayOfWeek = 1 // Monday
        val expectedBlocks = listOf(
            ScheduleBlock(id = 1, dayOfWeek = dayOfWeek, startTime = "08:00", endTime = "09:00", title = "Morning", category = TaskCategory.HEALTH),
            ScheduleBlock(id = 2, dayOfWeek = dayOfWeek, startTime = "10:00", endTime = "11:00", title = "Gym", category = TaskCategory.FITNESS)
        )
        every { scheduleBlockDao.getBlocksForDay(dayOfWeek) } returns flowOf(expectedBlocks)

        val result = repository.getScheduleBlocksForDay(dayOfWeek).first()

        assertEquals(2, result.size)
        verify { scheduleBlockDao.getBlocksForDay(dayOfWeek) }
    }

    @Test
    fun `calculateEarnings should use correct hourly rate`() {
        val hours = 5.0
        val expectedEarnings = hours * Constants.Spark.HOURLY_RATE

        val result = repository.calculateEarnings(hours)

        assertEquals(expectedEarnings, result, 0.01)
    }

    @Test
    fun `isGymDay should return true for gym days`() {
        // Mock current day as Monday (1)
        mockkStatic(Calendar::class)
        val calendar = mockk<Calendar>()
        every { Calendar.getInstance() } returns calendar
        every { calendar.get(Calendar.DAY_OF_WEEK) } returns Calendar.MONDAY

        val result = repository.isGymDay()

        assertTrue(result) // Monday is a gym day

        unmockkStatic(Calendar::class)
    }

    @Test
    fun `isGymDay should return false for rest days`() {
        // Mock current day as Wednesday (4)
        mockkStatic(Calendar::class)
        val calendar = mockk<Calendar>()
        every { Calendar.getInstance() } returns calendar
        every { calendar.get(Calendar.DAY_OF_WEEK) } returns Calendar.WEDNESDAY

        val result = repository.isGymDay()

        assertFalse(result) // Wednesday is a rest day

        unmockkStatic(Calendar::class)
    }

    @Test
    fun `getAllStreaks should return streaks from dao`() = runTest {
        val expectedStreaks = listOf(
            Streak("medication", 5, 10, System.currentTimeMillis(), 50),
            Streak("workout", 3, 8, System.currentTimeMillis(), 30)
        )
        every { streakDao.getAllStreaks() } returns flowOf(expectedStreaks)

        val result = repository.getAllStreaks().first()

        assertEquals(2, result.size)
        assertEquals("medication", result[0].habitName)
        assertEquals(5, result[0].currentStreak)
    }

    @Test
    fun `getRandomQuickWin should return random quick win`() = runTest {
        val expectedQuickWin = QuickWin(
            id = 1,
            title = "Drink water",
            estimatedSeconds = 30,
            category = TaskCategory.HEALTH
        )
        coEvery { quickWinDao.getRandomQuickWin() } returns expectedQuickWin

        val result = repository.getRandomQuickWin()

        assertNotNull(result)
        assertEquals("Drink water", result?.title)
    }

    @Test
    fun `insertTask should return new task id`() = runTest {
        val task = Task(title = "New Task", scheduledDate = System.currentTimeMillis())
        coEvery { taskDao.insert(task) } returns 123L

        val result = repository.insertTask(task)

        assertEquals(123L, result)
        coVerify { taskDao.insert(task) }
    }

    @Test
    fun `logEnergy should validate energy level range`() = runTest {
        // Test with out-of-range value
        val invalidEnergyLevel = 15 // Max is 10
        coEvery { energyLogDao.insert(any()) } returns 1L

        repository.logEnergy(energyLevel = invalidEnergyLevel)

        // Verify the inserted value is coerced to max (10)
        coVerify {
            energyLogDao.insert(match { it.energyLevel == Constants.EnergyTracking.MAX_LEVEL })
        }
    }

    @Test
    fun `getCleaningTasksForDay should return tasks for that day`() = runTest {
        val dayOfWeek = 1 // Monday
        val expectedTasks = listOf(
            CleaningTask(id = 1, dayOfWeek = dayOfWeek, areaName = "Kitchen", taskDescription = "Clean counter", estimatedMinutes = 5, sortOrder = 0)
        )
        every { cleaningTaskDao.getTasksForDay(dayOfWeek) } returns flowOf(expectedTasks)

        val result = repository.getCleaningTasksForDay(dayOfWeek).first()

        assertEquals(1, result.size)
        assertEquals("Kitchen", result[0].areaName)
    }

    @Test
    fun `getTodayDateMillis should return start of day`() {
        val result = repository.getTodayDateMillis()
        val calendar = Calendar.getInstance().apply { timeInMillis = result }

        assertEquals(0, calendar.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, calendar.get(Calendar.MINUTE))
        assertEquals(0, calendar.get(Calendar.SECOND))
        assertEquals(0, calendar.get(Calendar.MILLISECOND))
    }

    @Test
    fun `getCurrentDayOfWeek should return 0-6 range`() {
        val result = repository.getCurrentDayOfWeek()

        assertTrue(result in 0..6)
    }
}
