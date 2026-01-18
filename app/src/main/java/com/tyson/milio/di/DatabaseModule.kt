package com.tyson.milio.di

import android.content.Context
import androidx.room.Room
import com.tyson.milio.core.Constants
import com.tyson.milio.data.MilioDatabase
import com.tyson.milio.data.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MilioDatabase {
        return MilioDatabase.getDatabase(context)
    }

    // Core DAOs
    @Provides
    fun provideTaskDao(database: MilioDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideScheduleBlockDao(database: MilioDatabase): ScheduleBlockDao = database.scheduleBlockDao()

    @Provides
    fun provideMedicationDao(database: MilioDatabase): MedicationDao = database.medicationDao()

    @Provides
    fun provideWorkShiftDao(database: MilioDatabase): WorkShiftDao = database.workShiftDao()

    @Provides
    fun provideStreakDao(database: MilioDatabase): StreakDao = database.streakDao()

    @Provides
    fun provideQuickWinDao(database: MilioDatabase): QuickWinDao = database.quickWinDao()

    @Provides
    fun provideEnergyLogDao(database: MilioDatabase): EnergyLogDao = database.energyLogDao()

    @Provides
    fun provideCleaningTaskDao(database: MilioDatabase): CleaningTaskDao = database.cleaningTaskDao()

    @Provides
    fun provideInventoryDao(database: MilioDatabase): InventoryDao = database.inventoryDao()

    @Provides
    fun provideBankingDao(database: MilioDatabase): BankingDao = database.bankingDao()

    @Provides
    fun provideLifeAutopilotDao(database: MilioDatabase): LifeAutopilotDao = database.lifeAutopilotDao()

    // Business DAOs
    @Provides
    fun provideProspectDao(database: MilioDatabase): ProspectDao = database.prospectDao()

    // Finance DAOs
    @Provides
    fun provideSavingsDao(database: MilioDatabase): SavingsDao = database.savingsDao()

    @Provides
    fun provideDebtDao(database: MilioDatabase): DebtDao = database.debtDao()

    @Provides
    fun provideGolfDao(database: MilioDatabase): GolfDao = database.golfDao()

    @Provides
    fun provideExpenseDao(database: MilioDatabase): ExpenseDao = database.expenseDao()

    // Fitness DAOs
    @Provides
    fun provideWorkoutDao(database: MilioDatabase): WorkoutDao = database.workoutDao()

    @Provides
    fun provideMealDao(database: MilioDatabase): MealDao = database.mealDao()

    @Provides
    fun provideWeeklyReviewDao(database: MilioDatabase): WeeklyReviewDao = database.weeklyReviewDao()

    // ADHD Support DAOs
    @Provides
    fun provideBodyDoublingDao(database: MilioDatabase): BodyDoublingDao = database.bodyDoublingDao()

    @Provides
    fun providePanicButtonDao(database: MilioDatabase): PanicButtonDao = database.panicButtonDao()

    @Provides
    fun provideTimeWarningDao(database: MilioDatabase): TimeWarningDao = database.timeWarningDao()

    @Provides
    fun provideHyperfocusAlertDao(database: MilioDatabase): HyperfocusAlertDao = database.hyperfocusAlertDao()

    // Chat & Settings
    @Provides
    fun provideChatDao(database: MilioDatabase): ChatDao = database.chatDao()

    // Receipts
    @Provides
    fun provideReceiptDao(database: MilioDatabase): ReceiptDao = database.receiptDao()
}
