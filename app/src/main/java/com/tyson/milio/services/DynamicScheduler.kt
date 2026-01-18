package com.tyson.milio.services

import android.util.Log
import com.tyson.milio.core.Constants
import com.tyson.milio.data.entities.*
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "DynamicScheduler"

/**
 * Priority level for tasks using Eisenhower Matrix
 */
enum class TaskPriority {
    URGENT_IMPORTANT,      // Do first - Critical deadlines, health emergencies
    NOT_URGENT_IMPORTANT,  // Schedule - Goals, planning, self-care
    URGENT_NOT_IMPORTANT,  // Delegate/quick - Interruptions, some calls
    NOT_URGENT_NOT_IMPORTANT  // Eliminate/last - Time wasters
}

/**
 * Context for when a task is best suited
 */
enum class TaskContext {
    MORNING,       // Best done when fresh (medication, planning)
    AFTERNOON,     // Good for focused work
    EVENING,       // Wind-down activities
    ANYTIME,       // No specific preference
    HIGH_ENERGY,   // Requires motivation/energy
    LOW_ENERGY,    // Can do when tired
    OUTSIDE,       // Requires leaving home
    HOME           // Must be done at home
}

/**
 * A smart task suggestion with reasoning
 */
data class SmartTaskSuggestion(
    val task: Task? = null,
    val scheduleBlock: ScheduleBlock? = null,
    val cleaningTask: CleaningTask? = null,
    val quickWin: QuickWin? = null,
    val title: String,
    val description: String,
    val estimatedMinutes: Int,
    val priority: TaskPriority,
    val category: TaskCategory,
    val reason: String,  // Why this task is suggested now
    val microSteps: List<String> = emptyList()  // ADHD-friendly breakdown
)

/**
 * Current user context for task selection
 */
data class UserContext(
    val currentTime: Calendar = Calendar.getInstance(),
    val energyLevel: Int = 5,  // 1-10
    val isAtHome: Boolean = true,
    val hasTimeConstraint: Boolean = false,  // Do they need to leave soon?
    val nextAppointmentMinutes: Int? = null,
    val dayOfWeek: Int = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1,  // 0-6
    val tasksCompletedToday: Int = 0,
    val isInTaskParalysis: Boolean = false  // Panic button pressed?
)

/**
 * DynamicScheduler generates personalized task suggestions based on:
 * - What needs to be done (pending tasks, overdue items, recurring needs)
 * - When it needs to be done (deadlines, time-sensitive items)
 * - User's current state (energy, location, time available)
 * - ADHD-friendly principles (small wins, momentum, no overwhelm)
 */
@Singleton
class DynamicScheduler @Inject constructor() {

    /**
     * Generate the "What should I do right now?" suggestion
     * This is the key ADHD-friendly feature - one thing at a time
     */
    fun getNextTask(
        context: UserContext,
        pendingTasks: List<Task>,
        todaysCleaningTasks: List<CleaningTask>,
        availableQuickWins: List<QuickWin>,
        upcomingBlocks: List<ScheduleBlock>,
        overdueItems: List<Task> = emptyList(),
        medicationTaken: Boolean = false,
        streaks: Map<String, Int> = emptyMap()
    ): SmartTaskSuggestion {
        Log.d(TAG, "Getting next task. Context: paralysis=${context.isInTaskParalysis}, energy=${context.energyLevel}")

        // PANIC MODE: User is in task paralysis
        if (context.isInTaskParalysis) {
            return getPanicModeTask(availableQuickWins, context)
        }

        // Check for CRITICAL items first (health/safety)
        getCriticalTask(medicationTaken, context)?.let { return it }

        // Check time-sensitive items (appointment coming up)
        context.nextAppointmentMinutes?.let { minutes ->
            if (minutes <= 30) {
                return getPreAppointmentTask(minutes, availableQuickWins)
            }
        }

        // LOW ENERGY: Suggest easy wins
        if (context.energyLevel <= 3) {
            return getLowEnergyTask(availableQuickWins, todaysCleaningTasks, context)
        }

        // NORMAL FLOW: Prioritize based on time of day and pending work
        val timeOfDay = getTimeOfDay(context.currentTime)

        return when (timeOfDay) {
            TimeOfDay.MORNING -> getMorningTask(pendingTasks, todaysCleaningTasks, context, streaks)
            TimeOfDay.MIDDAY -> getMiddayTask(pendingTasks, upcomingBlocks, context)
            TimeOfDay.AFTERNOON -> getAfternoonTask(pendingTasks, todaysCleaningTasks, context)
            TimeOfDay.EVENING -> getEveningTask(pendingTasks, todaysCleaningTasks, context, streaks)
            TimeOfDay.NIGHT -> getNightTask(context)
        }
    }

    /**
     * Generate a full day's schedule based on pending tasks and priorities
     */
    fun generateDailySchedule(
        context: UserContext,
        pendingTasks: List<Task>,
        fixedBlocks: List<ScheduleBlock>,  // Gym, work, golf - these are fixed
        cleaningTasks: List<CleaningTask>,
        recurringNeeds: RecurringNeeds
    ): List<SmartTaskSuggestion> {
        val schedule = mutableListOf<SmartTaskSuggestion>()

        // Start with fixed blocks (gym, golf, work shifts)
        fixedBlocks.forEach { block ->
            schedule.add(SmartTaskSuggestion(
                scheduleBlock = block,
                title = block.title,
                description = block.notes ?: "",
                estimatedMinutes = calculateBlockDuration(block),
                priority = TaskPriority.NOT_URGENT_IMPORTANT,
                category = block.category,
                reason = "Scheduled ${block.category.name.lowercase()} time"
            ))
        }

        // Add health essentials
        if (recurringNeeds.needsMedication) {
            schedule.add(createMedicationTask())
        }

        // Add cleaning for today
        cleaningTasks.take(5).forEach { task ->
            schedule.add(SmartTaskSuggestion(
                cleaningTask = task,
                title = task.taskDescription,
                description = "Part of ${task.areaName} cleaning",
                estimatedMinutes = task.estimatedMinutes,
                priority = TaskPriority.NOT_URGENT_IMPORTANT,
                category = TaskCategory.HOME,
                reason = "Today's cleaning focus: ${task.areaName}",
                microSteps = generateCleaningMicroSteps(task)
            ))
        }

        // Add pending tasks by priority
        pendingTasks
            .sortedBy { calculateTaskPriority(it) }
            .take(5)
            .forEach { task ->
                schedule.add(SmartTaskSuggestion(
                    task = task,
                    title = task.title,
                    description = task.description ?: "",
                    estimatedMinutes = task.estimatedMinutes,
                    priority = calculateTaskPriority(task),
                    category = task.category,
                    reason = getTaskReason(task),
                    microSteps = generateTaskMicroSteps(task)
                ))
            }

        return schedule.sortedBy { it.priority.ordinal }
    }

    /**
     * Get a task for panic/paralysis mode - ultra simple, immediate dopamine
     */
    private fun getPanicModeTask(quickWins: List<QuickWin>, context: UserContext): SmartTaskSuggestion {
        // Filter to the easiest, shortest tasks
        val easyWins = quickWins
            .filter { it.estimatedSeconds <= 60 }
            .shuffled()
            .firstOrNull()

        return if (easyWins != null) {
            SmartTaskSuggestion(
                quickWin = easyWins,
                title = easyWins.title,
                description = "Just this one tiny thing. Nothing else matters right now.",
                estimatedMinutes = 1,
                priority = TaskPriority.URGENT_IMPORTANT,
                category = easyWins.category,
                reason = "You're in freeze mode. This takes less than 60 seconds. Just start.",
                microSteps = listOf(
                    "Stand up",
                    "Walk towards it",
                    "Do the thing",
                    "Done. You did it."
                )
            )
        } else {
            // Ultimate fallback
            SmartTaskSuggestion(
                title = "Drink water",
                description = "Fill a glass. Drink it. That's all.",
                estimatedMinutes = 1,
                priority = TaskPriority.URGENT_IMPORTANT,
                category = TaskCategory.HEALTH,
                reason = "Your brain is stuck. Water helps. Just do this.",
                microSteps = listOf(
                    "Walk to sink",
                    "Get glass",
                    "Fill with water",
                    "Drink"
                )
            )
        }
    }

    /**
     * Check for critical health/safety tasks
     */
    private fun getCriticalTask(medicationTaken: Boolean, context: UserContext): SmartTaskSuggestion? {
        val hour = context.currentTime.get(Calendar.HOUR_OF_DAY)

        // Medication reminder (morning window 8-10am)
        if (!medicationTaken && hour in 8..10) {
            return createMedicationTask()
        }

        return null
    }

    private fun createMedicationTask(): SmartTaskSuggestion {
        return SmartTaskSuggestion(
            title = "Take medication",
            description = "Daily ADHD medication - this affects your whole day",
            estimatedMinutes = 2,
            priority = TaskPriority.URGENT_IMPORTANT,
            category = TaskCategory.HEALTH,
            reason = "Medication is most effective when taken consistently at the same time",
            microSteps = listOf(
                "Walk to where pills are",
                "Get a glass of water",
                "Take pill from container",
                "Swallow with water",
                "Log in app"
            )
        )
    }

    /**
     * Task suggestions when there's an appointment coming up
     */
    private fun getPreAppointmentTask(minutesUntil: Int, quickWins: List<QuickWin>): SmartTaskSuggestion {
        val appropriateWins = quickWins.filter { it.estimatedSeconds / 60 < minutesUntil - 5 }
        val win = appropriateWins.shuffled().firstOrNull()

        return if (win != null) {
            SmartTaskSuggestion(
                quickWin = win,
                title = win.title,
                description = "Quick win before you need to leave",
                estimatedMinutes = win.estimatedSeconds / 60,
                priority = TaskPriority.URGENT_NOT_IMPORTANT,
                category = win.category,
                reason = "You have $minutesUntil minutes. Perfect for a quick win."
            )
        } else {
            SmartTaskSuggestion(
                title = "Prepare to leave",
                description = "Get ready for your next thing",
                estimatedMinutes = minutesUntil,
                priority = TaskPriority.URGENT_IMPORTANT,
                category = TaskCategory.PERSONAL,
                reason = "You need to leave in $minutesUntil minutes",
                microSteps = listOf(
                    "Check you have keys",
                    "Check you have phone",
                    "Check you have wallet",
                    "Use bathroom if needed",
                    "Head out"
                )
            )
        }
    }

    /**
     * Low energy task suggestions - minimal effort required
     */
    private fun getLowEnergyTask(
        quickWins: List<QuickWin>,
        cleaningTasks: List<CleaningTask>,
        context: UserContext
    ): SmartTaskSuggestion {
        // Suggest something that can be done sitting or with minimal movement
        val lowEffortWins = quickWins.filter {
            it.category in listOf(TaskCategory.PERSONAL, TaskCategory.MONEY) ||
                    it.title.contains("Delete", ignoreCase = true) ||
                    it.title.contains("Check", ignoreCase = true)
        }.shuffled().firstOrNull()

        return if (lowEffortWins != null) {
            SmartTaskSuggestion(
                quickWin = lowEffortWins,
                title = lowEffortWins.title,
                description = "Low energy? No problem. This one's easy.",
                estimatedMinutes = lowEffortWins.estimatedSeconds / 60,
                priority = TaskPriority.NOT_URGENT_NOT_IMPORTANT,
                category = lowEffortWins.category,
                reason = "Your energy is at ${context.energyLevel}/10. This doesn't require much."
            )
        } else {
            SmartTaskSuggestion(
                title = "Rest and recover",
                description = "Low energy is a signal. Take care of yourself.",
                estimatedMinutes = 15,
                priority = TaskPriority.NOT_URGENT_IMPORTANT,
                category = TaskCategory.HEALTH,
                reason = "Energy at ${context.energyLevel}/10 - rest is productive too",
                microSteps = listOf(
                    "Drink water",
                    "Sit or lie down comfortably",
                    "Close eyes for 10 min",
                    "Set a timer if worried about oversleeping"
                )
            )
        }
    }

    private fun getMorningTask(
        pendingTasks: List<Task>,
        cleaningTasks: List<CleaningTask>,
        context: UserContext,
        streaks: Map<String, Int>
    ): SmartTaskSuggestion {
        // Morning: Focus on routine and momentum
        val morningRoutineStreak = streaks[Constants.Habits.MORNING_ROUTINE] ?: 0

        return SmartTaskSuggestion(
            title = "Complete morning routine",
            description = "Set yourself up for a good day",
            estimatedMinutes = 30,
            priority = TaskPriority.NOT_URGENT_IMPORTANT,
            category = TaskCategory.HEALTH,
            reason = if (morningRoutineStreak > 0) "You're on a $morningRoutineStreak day streak!" else "Starting fresh today",
            microSteps = listOf(
                "Hydrate - drink water",
                "Take medication",
                "Quick hygiene - face, teeth",
                "Eat something",
                "Review today's plan"
            )
        )
    }

    private fun getMiddayTask(
        pendingTasks: List<Task>,
        upcomingBlocks: List<ScheduleBlock>,
        context: UserContext
    ): SmartTaskSuggestion {
        // Midday: Peak productivity time - tackle important tasks
        val importantTask = pendingTasks
            .filter { it.category in listOf(TaskCategory.MONEY, TaskCategory.BUSINESS) }
            .firstOrNull()

        return if (importantTask != null) {
            SmartTaskSuggestion(
                task = importantTask,
                title = importantTask.title,
                description = importantTask.description ?: "Focus work",
                estimatedMinutes = importantTask.estimatedMinutes,
                priority = TaskPriority.URGENT_IMPORTANT,
                category = importantTask.category,
                reason = "Midday is peak focus time. Tackle this now.",
                microSteps = generateTaskMicroSteps(importantTask)
            )
        } else {
            SmartTaskSuggestion(
                title = "Start work driving",
                description = "Prime earning hours",
                estimatedMinutes = 240,
                priority = TaskPriority.URGENT_IMPORTANT,
                category = TaskCategory.MONEY,
                reason = "Lunch rush starts soon - good earning potential"
            )
        }
    }

    private fun getAfternoonTask(
        pendingTasks: List<Task>,
        cleaningTasks: List<CleaningTask>,
        context: UserContext
    ): SmartTaskSuggestion {
        // Afternoon: Good time for cleaning and home tasks
        val cleaningTask = cleaningTasks.firstOrNull()

        return if (cleaningTask != null) {
            SmartTaskSuggestion(
                cleaningTask = cleaningTask,
                title = cleaningTask.taskDescription,
                description = "Today's cleaning: ${cleaningTask.areaName}",
                estimatedMinutes = cleaningTask.estimatedMinutes,
                priority = TaskPriority.NOT_URGENT_IMPORTANT,
                category = TaskCategory.HOME,
                reason = "Afternoon energy dip? Movement helps. Clean one thing.",
                microSteps = generateCleaningMicroSteps(cleaningTask)
            )
        } else {
            SmartTaskSuggestion(
                title = "5-minute tidy",
                description = "Quick reset of one area",
                estimatedMinutes = 5,
                priority = TaskPriority.NOT_URGENT_NOT_IMPORTANT,
                category = TaskCategory.HOME,
                reason = "Small cleaning wins add up"
            )
        }
    }

    private fun getEveningTask(
        pendingTasks: List<Task>,
        cleaningTasks: List<CleaningTask>,
        context: UserContext,
        streaks: Map<String, Int>
    ): SmartTaskSuggestion {
        // Evening: Wind down, prep for tomorrow
        return SmartTaskSuggestion(
            title = "Evening wrap-up",
            description = "Prepare for tomorrow's success",
            estimatedMinutes = 15,
            priority = TaskPriority.NOT_URGENT_IMPORTANT,
            category = TaskCategory.PERSONAL,
            reason = "A good evening routine = easier morning",
            microSteps = listOf(
                "Log today's earnings/progress",
                "Check tomorrow's schedule",
                "Set out clothes for tomorrow",
                "Prep any bags/items needed",
                "Cat care - food/water/litter"
            )
        )
    }

    private fun getNightTask(context: UserContext): SmartTaskSuggestion {
        return SmartTaskSuggestion(
            title = "Bedtime routine",
            description = "Sleep is crucial for ADHD management",
            estimatedMinutes = 20,
            priority = TaskPriority.NOT_URGENT_IMPORTANT,
            category = TaskCategory.HEALTH,
            reason = "It's late. Sleep is the most important thing now.",
            microSteps = listOf(
                "Put phone on charger (away from bed)",
                "Brush teeth",
                "Wash face",
                "Use bathroom",
                "Get in bed",
                "Lights out"
            )
        )
    }

    // Helper functions

    private enum class TimeOfDay { MORNING, MIDDAY, AFTERNOON, EVENING, NIGHT }

    private fun getTimeOfDay(calendar: Calendar): TimeOfDay {
        return when (calendar.get(Calendar.HOUR_OF_DAY)) {
            in 5..9 -> TimeOfDay.MORNING
            in 10..13 -> TimeOfDay.MIDDAY
            in 14..17 -> TimeOfDay.AFTERNOON
            in 18..22 -> TimeOfDay.EVENING
            else -> TimeOfDay.NIGHT
        }
    }

    private fun calculateBlockDuration(block: ScheduleBlock): Int {
        val start = parseTime(block.startTime)
        val end = parseTime(block.endTime)
        return (end - start)
    }

    private fun parseTime(time: String): Int {
        val parts = time.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    private fun calculateTaskPriority(task: Task): TaskPriority {
        val now = System.currentTimeMillis()
        val dayInMillis = 24 * 60 * 60 * 1000L

        return when {
            // Overdue = urgent
            task.scheduledDate < now - dayInMillis -> TaskPriority.URGENT_IMPORTANT
            // Due today = important
            task.scheduledDate < now + dayInMillis -> TaskPriority.NOT_URGENT_IMPORTANT
            // Money/Business = usually important
            task.category in listOf(TaskCategory.MONEY, TaskCategory.BUSINESS) -> TaskPriority.NOT_URGENT_IMPORTANT
            // Everything else
            else -> TaskPriority.NOT_URGENT_NOT_IMPORTANT
        }
    }

    private fun getTaskReason(task: Task): String {
        val now = System.currentTimeMillis()
        val dayInMillis = 24 * 60 * 60 * 1000L

        return when {
            task.scheduledDate < now -> "Overdue - let's get this done"
            task.scheduledDate < now + dayInMillis -> "Due today"
            task.isRecurring -> "Part of your regular routine"
            else -> "On your list"
        }
    }

    private fun generateTaskMicroSteps(task: Task): List<String> {
        // Generic micro-steps for any task
        return listOf(
            "Open/go to where you need to be",
            "Start with just the first tiny action",
            "Keep going for 2 minutes",
            "If stuck, take a 30-second break",
            "Complete and check off"
        )
    }

    private fun generateCleaningMicroSteps(task: CleaningTask): List<String> {
        // More specific based on the task description
        return listOf(
            "Walk to ${task.areaName}",
            "Look at one spot that needs attention",
            task.taskDescription,
            "Step back and look at the improvement",
            "Move to the next micro-task"
        )
    }

    data class RecurringNeeds(
        val needsMedication: Boolean = false,
        val needsMorningRoutine: Boolean = false,
        val needsCatCare: Boolean = false,
        val needsCleaning: Boolean = false,
        val needsWorkDriving: Boolean = false
    )
}
