package com.tyson.milio.services

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tyson.milio.data.entities.MealType
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class MorningRoutineWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lifeAutopilot: LifeAutopilotService
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        lifeAutopilot.sendMorningRoutineStep(0)
        return Result.success()
    }
}

@HiltWorker
class BedtimeRoutineWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lifeAutopilot: LifeAutopilotService
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        lifeAutopilot.sendBedtimeReminder(0)
        return Result.success()
    }
}

@HiltWorker
class MedicationCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lifeAutopilot: LifeAutopilotService
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        lifeAutopilot.checkMedications()
        return Result.success()
    }
}

@HiltWorker
class HydrationReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lifeAutopilot: LifeAutopilotService
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        lifeAutopilot.sendHydrationReminder()
        return Result.success()
    }
}

@HiltWorker
class MealReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lifeAutopilot: LifeAutopilotService
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val hour = inputData.getInt("meal_hour", 12)
        val mealType = when (hour) {
            8 -> MealType.BREAKFAST
            12 -> MealType.LUNCH
            18 -> MealType.DINNER
            else -> MealType.SNACK
        }
        lifeAutopilot.sendMealReminder(mealType)
        return Result.success()
    }
}

@HiltWorker
class CleaningTaskWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lifeAutopilot: LifeAutopilotService
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        lifeAutopilot.suggestCleaningTask()
        return Result.success()
    }
}

@HiltWorker
class BusinessFollowUpWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lifeAutopilot: LifeAutopilotService
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        lifeAutopilot.checkBusinessFollowUps()
        return Result.success()
    }
}

@HiltWorker
class RelationshipCheckInWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lifeAutopilot: LifeAutopilotService
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        lifeAutopilot.checkRelationshipCheckIns()
        return Result.success()
    }
}

@HiltWorker
class MaintenanceCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lifeAutopilot: LifeAutopilotService
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        lifeAutopilot.checkMaintenanceReminders()
        return Result.success()
    }
}

@HiltWorker
class GymDayWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lifeAutopilot: LifeAutopilotService
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        lifeAutopilot.sendGymReminder()
        return Result.success()
    }
}

@HiltWorker
class TrashDayWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lifeAutopilot: LifeAutopilotService
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        lifeAutopilot.sendTrashDayReminder()
        return Result.success()
    }
}

@HiltWorker
class ProactiveCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val lifeAutopilot: LifeAutopilotService
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        lifeAutopilot.runProactiveCheck()
        return Result.success()
    }
}
