package com.tyson.milio.data

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tyson.milio.core.Constants
import com.tyson.milio.data.dao.*
import com.tyson.milio.data.entities.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

private const val TAG = "MilioDatabase"

@Database(
    entities = [
        // Core Entities
        Task::class,
        ScheduleBlock::class,
        MedicationLog::class,
        MedicationSchedule::class,
        WorkShift::class,
        Streak::class,
        QuickWin::class,
        EnergyLog::class,
        CleaningTask::class,

        // Inventory & Shopping
        InventoryItem::class,
        ShoppingItem::class,
        StapleItem::class,
        ChecklistItem::class,

        // Business Prospects
        Prospect::class,

        // Finance
        SavingsGoal::class,
        SavingsTransaction::class,
        Debt::class,
        DebtPayment::class,
        GolfRound::class,
        GolfMembership::class,
        ExpenseEntry::class,

        // Fitness & Meals
        WorkoutLog::class,
        MealLog::class,
        WeeklyReview::class,

        // ADHD Support
        BodyDoublingSession::class,
        PanicButtonLog::class,
        TimeWarningLog::class,
        HyperfocusAlert::class,

        // Chat & Settings
        ChatMessage::class,
        AppSetting::class,

        // Autopilot - Bills & Banking
        Bill::class,
        BillPayment::class,
        MoneyBucket::class,
        MoneyTransfer::class,
        BankAccount::class,
        PlaidConnection::class,

        // Life Autopilot - Routines & Daily Living
        RoutineStep::class,
        RoutineCompletion::class,
        Medication::class,
        CleaningMicroTask::class,
        BusinessFollowUp::class,
        RelationshipCheckIn::class,
        MaintenanceReminder::class,
        HydrationLog::class,
        LifeStats::class,

        // Documents & Receipts
        Receipt::class,

        // Task Verification & Weather
        TaskVerification::class,
        WeatherCache::class,

        // Ideas & Reading
        MilioIdea::class,
        Book::class,
        ReadingLog::class,
        ReadingGoal::class
    ],
    version = Constants.Database.VERSION,
    exportSchema = true
)
abstract class MilioDatabase : RoomDatabase() {

    // Core DAOs
    abstract fun taskDao(): TaskDao
    abstract fun scheduleBlockDao(): ScheduleBlockDao
    abstract fun medicationDao(): MedicationDao
    abstract fun workShiftDao(): WorkShiftDao
    abstract fun streakDao(): StreakDao
    abstract fun quickWinDao(): QuickWinDao
    abstract fun energyLogDao(): EnergyLogDao
    abstract fun cleaningTaskDao(): CleaningTaskDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun bankingDao(): BankingDao
    abstract fun lifeAutopilotDao(): LifeAutopilotDao

    // Business
    abstract fun prospectDao(): ProspectDao

    // Finance
    abstract fun savingsDao(): SavingsDao
    abstract fun debtDao(): DebtDao
    abstract fun golfDao(): GolfDao
    abstract fun expenseDao(): ExpenseDao

    // Fitness
    abstract fun workoutDao(): WorkoutDao
    abstract fun mealDao(): MealDao
    abstract fun weeklyReviewDao(): WeeklyReviewDao

    // ADHD
    abstract fun bodyDoublingDao(): BodyDoublingDao
    abstract fun panicButtonDao(): PanicButtonDao
    abstract fun timeWarningDao(): TimeWarningDao
    abstract fun hyperfocusAlertDao(): HyperfocusAlertDao

    // Chat & Settings
    abstract fun chatDao(): ChatDao

    // Documents & Receipts
    abstract fun receiptDao(): ReceiptDao

    // Task Verification & Weather
    abstract fun taskVerificationDao(): TaskVerificationDao
    abstract fun weatherCacheDao(): WeatherCacheDao

    // Ideas & Reading
    abstract fun milioIdeaDao(): MilioIdeaDao
    abstract fun readingDao(): ReadingDao

    companion object {
        @Volatile
        private var INSTANCE: MilioDatabase? = null

        /**
         * Migration from version 1 to version 2.
         * Adds inventory, shopping, and staple item tables.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Log.i(TAG, "Migrating database from version 1 to 2 - Adding inventory tables")

                // Create inventory_items table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS inventory_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        quantity REAL NOT NULL DEFAULT 1.0,
                        unit TEXT NOT NULL DEFAULT 'count',
                        location TEXT NOT NULL DEFAULT 'Pantry',
                        minQuantity REAL NOT NULL DEFAULT 1.0,
                        expirationDate INTEGER,
                        lastRestocked INTEGER,
                        notes TEXT,
                        isStaple INTEGER NOT NULL DEFAULT 0
                    )
                """)

                // Create shopping_items table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS shopping_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        quantity REAL NOT NULL DEFAULT 1.0,
                        unit TEXT NOT NULL DEFAULT 'count',
                        estimatedPrice REAL,
                        store TEXT,
                        isPurchased INTEGER NOT NULL DEFAULT 0,
                        addedDate INTEGER NOT NULL,
                        purchasedDate INTEGER,
                        linkedInventoryId INTEGER,
                        isRecurring INTEGER NOT NULL DEFAULT 0,
                        notes TEXT,
                        priority INTEGER NOT NULL DEFAULT 0
                    )
                """)

                // Create staple_items table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS staple_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        defaultQuantity REAL NOT NULL DEFAULT 1.0,
                        unit TEXT NOT NULL DEFAULT 'count',
                        preferredStore TEXT,
                        estimatedPrice REAL,
                        restockFrequency INTEGER NOT NULL DEFAULT 7,
                        isActive INTEGER NOT NULL DEFAULT 1
                    )
                """)

                Log.i(TAG, "Migration 1->2 complete: inventory tables created")
            }
        }

        /**
         * Migration from version 2 to version 3.
         * Adds all new feature tables: prospects, finance, fitness, ADHD support.
         */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Log.i(TAG, "Migrating database from version 2 to 3 - Adding full feature set")

                // Prospects table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS prospects (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        businessName TEXT NOT NULL,
                        businessType TEXT NOT NULL,
                        contactName TEXT,
                        phone TEXT NOT NULL,
                        email TEXT,
                        address TEXT,
                        city TEXT NOT NULL,
                        website TEXT,
                        facebookPage TEXT,
                        notes TEXT,
                        status TEXT NOT NULL DEFAULT 'NEW',
                        lastContactDate INTEGER,
                        nextFollowUpDate INTEGER,
                        callAttempts INTEGER NOT NULL DEFAULT 0,
                        interestLevel INTEGER,
                        estimatedValue REAL,
                        callScript TEXT
                    )
                """)

                // Savings Goals
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS savings_goals (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        targetAmount REAL NOT NULL,
                        currentAmount REAL NOT NULL DEFAULT 0.0,
                        targetDate INTEGER,
                        monthlyContribution REAL NOT NULL DEFAULT 0.0,
                        priority INTEGER NOT NULL DEFAULT 0,
                        isActive INTEGER NOT NULL DEFAULT 1,
                        iconName TEXT NOT NULL DEFAULT 'savings'
                    )
                """)

                // Savings Transactions
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS savings_transactions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        goalId INTEGER NOT NULL,
                        amount REAL NOT NULL,
                        date INTEGER NOT NULL,
                        note TEXT
                    )
                """)

                // Debts
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS debts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        originalAmount REAL NOT NULL,
                        currentBalance REAL NOT NULL,
                        interestRate REAL NOT NULL DEFAULT 0.0,
                        minimumPayment REAL NOT NULL,
                        dueDay INTEGER NOT NULL,
                        isActive INTEGER NOT NULL DEFAULT 1
                    )
                """)

                // Debt Payments
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS debt_payments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        debtId INTEGER NOT NULL,
                        amount REAL NOT NULL,
                        date INTEGER NOT NULL,
                        note TEXT
                    )
                """)

                // Golf Rounds
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS golf_rounds (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        date INTEGER NOT NULL,
                        courseName TEXT NOT NULL,
                        cost REAL NOT NULL,
                        score INTEGER,
                        notes TEXT
                    )
                """)

                // Golf Membership
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS golf_membership (
                        id INTEGER PRIMARY KEY NOT NULL,
                        targetCost REAL NOT NULL DEFAULT 1200.0,
                        savedAmount REAL NOT NULL DEFAULT 0.0,
                        targetDate INTEGER NOT NULL,
                        monthlySavingsTarget REAL NOT NULL DEFAULT 400.0
                    )
                """)

                // Expense Entries
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS expense_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        category TEXT NOT NULL,
                        description TEXT NOT NULL,
                        amount REAL NOT NULL,
                        date INTEGER NOT NULL,
                        isRecurring INTEGER NOT NULL DEFAULT 0,
                        recurringDay INTEGER
                    )
                """)

                // Workout Logs
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS workout_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        date INTEGER NOT NULL,
                        workoutType TEXT NOT NULL,
                        duration INTEGER NOT NULL,
                        exercises TEXT NOT NULL,
                        notes TEXT,
                        energyLevel INTEGER,
                        completed INTEGER NOT NULL DEFAULT 0
                    )
                """)

                // Meal Logs
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS meal_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        date INTEGER NOT NULL,
                        mealType TEXT NOT NULL,
                        description TEXT NOT NULL,
                        calories INTEGER,
                        protein INTEGER,
                        photoUri TEXT,
                        wasMealPrepped INTEGER NOT NULL DEFAULT 0
                    )
                """)

                // Weekly Reviews
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS weekly_reviews (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        weekStartDate INTEGER NOT NULL,
                        workHoursTotal REAL NOT NULL DEFAULT 0.0,
                        workEarningsTotal REAL NOT NULL DEFAULT 0.0,
                        tasksCompleted INTEGER NOT NULL DEFAULT 0,
                        tasksTotal INTEGER NOT NULL DEFAULT 0,
                        workoutsCompleted INTEGER NOT NULL DEFAULT 0,
                        businessOutreachCount INTEGER NOT NULL DEFAULT 0,
                        whatWorked TEXT,
                        whatDidntWork TEXT,
                        nextWeekFocus TEXT,
                        overallRating INTEGER
                    )
                """)

                // Body Doubling Sessions
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS body_doubling_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        startTime INTEGER NOT NULL,
                        endTime INTEGER,
                        taskDescription TEXT NOT NULL,
                        checkInInterval INTEGER NOT NULL DEFAULT 5,
                        checkInsCompleted INTEGER NOT NULL DEFAULT 0,
                        isActive INTEGER NOT NULL DEFAULT 1,
                        notes TEXT
                    )
                """)

                // Panic Button Logs
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS panic_button_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        triggeredBy TEXT,
                        microStepGiven TEXT NOT NULL,
                        wasCompleted INTEGER NOT NULL DEFAULT 0,
                        completedAt INTEGER,
                        followUpSteps INTEGER NOT NULL DEFAULT 0,
                        notes TEXT
                    )
                """)

                // Time Warning Logs
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS time_warning_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        upcomingEvent TEXT NOT NULL,
                        minutesUntil INTEGER NOT NULL,
                        acknowledged INTEGER NOT NULL DEFAULT 0,
                        acknowledgedAt INTEGER,
                        wasOnTime INTEGER
                    )
                """)

                // Hyperfocus Alerts
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS hyperfocus_alerts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        activityType TEXT NOT NULL,
                        durationMinutes INTEGER NOT NULL,
                        wasAcknowledged INTEGER NOT NULL DEFAULT 0,
                        didTakeBreak INTEGER NOT NULL DEFAULT 0
                    )
                """)

                Log.i(TAG, "Migration 2->3 complete: all feature tables created")
            }
        }

        /**
         * Migration from version 3 to version 4.
         * Adds chat messages and app settings tables.
         */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Log.i(TAG, "Migrating database from version 3 to 4 - Adding chat and settings tables")

                // Create chat_messages table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS chat_messages (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        role TEXT NOT NULL,
                        content TEXT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        conversationId TEXT NOT NULL DEFAULT 'default'
                    )
                """)

                // Create app_settings table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS app_settings (
                        `key` TEXT PRIMARY KEY NOT NULL,
                        value TEXT NOT NULL
                    )
                """)

                Log.i(TAG, "Migration 3->4 complete: chat and settings tables created")
            }
        }

        /**
         * Migration from version 4 to version 5.
         * Adds checklist_items table for simple inventory checklist.
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Log.i(TAG, "Migrating database from version 4 to 5 - Adding checklist items table")

                // Create checklist_items table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS checklist_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL DEFAULT 'OTHER',
                        isInStock INTEGER NOT NULL DEFAULT 0,
                        notes TEXT
                    )
                """)

                // Migrate staple items to checklist items (as unchecked items)
                db.execSQL("""
                    INSERT INTO checklist_items (name, category, isInStock, notes)
                    SELECT name, category, 0, NULL FROM staple_items WHERE isActive = 1
                """)

                Log.i(TAG, "Migration 4->5 complete: checklist items table created and populated from staples")
            }
        }

        /**
         * Migration from version 5 to version 6.
         * Adds autopilot tables: bills, buckets, banking.
         */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Log.i(TAG, "Migrating database from version 5 to 6 - Adding autopilot tables")

                // Bills table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS bills (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        amount REAL NOT NULL,
                        dueDay INTEGER NOT NULL,
                        category TEXT NOT NULL,
                        payeeId TEXT,
                        accountNumber TEXT,
                        isAutoPay INTEGER NOT NULL DEFAULT 1,
                        isActive INTEGER NOT NULL DEFAULT 1,
                        lastPaidDate INTEGER,
                        lastPaidAmount REAL,
                        notes TEXT
                    )
                """)

                // Bill payments table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS bill_payments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        billId INTEGER NOT NULL,
                        amount REAL NOT NULL,
                        paidDate INTEGER NOT NULL,
                        wasAutoPay INTEGER NOT NULL DEFAULT 1,
                        confirmationNumber TEXT,
                        status TEXT NOT NULL DEFAULT 'COMPLETED',
                        notes TEXT
                    )
                """)

                // Money buckets table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS money_buckets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        targetAmount REAL NOT NULL,
                        currentAmount REAL NOT NULL DEFAULT 0.0,
                        monthlyAllocation REAL NOT NULL DEFAULT 0.0,
                        allocationPercentage REAL,
                        priority INTEGER NOT NULL DEFAULT 0,
                        iconName TEXT NOT NULL DEFAULT 'savings',
                        color TEXT NOT NULL DEFAULT '#4CAF50',
                        isActive INTEGER NOT NULL DEFAULT 1,
                        targetDate INTEGER,
                        notes TEXT
                    )
                """)

                // Money transfers table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS money_transfers (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        fromAccount TEXT NOT NULL,
                        toAccount TEXT NOT NULL,
                        amount REAL NOT NULL,
                        date INTEGER NOT NULL,
                        wasAutomatic INTEGER NOT NULL DEFAULT 1,
                        reason TEXT,
                        status TEXT NOT NULL DEFAULT 'COMPLETED'
                    )
                """)

                // Bank accounts table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS bank_accounts (
                        accountId TEXT PRIMARY KEY NOT NULL,
                        institutionName TEXT NOT NULL,
                        accountName TEXT NOT NULL,
                        accountType TEXT NOT NULL,
                        currentBalance REAL NOT NULL DEFAULT 0.0,
                        availableBalance REAL NOT NULL DEFAULT 0.0,
                        lastUpdated INTEGER NOT NULL,
                        isPrimary INTEGER NOT NULL DEFAULT 0,
                        accessToken TEXT
                    )
                """)

                // Plaid connections table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS plaid_connections (
                        itemId TEXT PRIMARY KEY NOT NULL,
                        institutionId TEXT NOT NULL,
                        institutionName TEXT NOT NULL,
                        accessToken TEXT NOT NULL,
                        lastUpdated INTEGER NOT NULL,
                        isActive INTEGER NOT NULL DEFAULT 1,
                        errorCode TEXT,
                        errorMessage TEXT
                    )
                """)

                // Insert default bills (Tyson's monthly bills)
                db.execSQL("""INSERT INTO bills (name, amount, dueDay, category, isAutoPay) VALUES ('Rent to Parents', 500.0, 1, 'RENT', 1)""")
                db.execSQL("""INSERT INTO bills (name, amount, dueDay, category, isAutoPay) VALUES ('Power Bill', 400.0, 15, 'UTILITIES', 1)""")
                db.execSQL("""INSERT INTO bills (name, amount, dueDay, category, isAutoPay) VALUES ('Phone Bill', 161.0, 1, 'PHONE', 1)""")
                db.execSQL("""INSERT INTO bills (name, amount, dueDay, category, isAutoPay) VALUES ('Truck Payment', 565.0, 15, 'DEBT', 1)""")
                db.execSQL("""INSERT INTO bills (name, amount, dueDay, category, isAutoPay) VALUES ('Car Insurance', 80.0, 1, 'INSURANCE', 1)""")
                db.execSQL("""INSERT INTO bills (name, amount, dueDay, category, isAutoPay) VALUES ('Business Insurance', 150.0, 1, 'INSURANCE', 1)""")
                db.execSQL("""INSERT INTO bills (name, amount, dueDay, category, isAutoPay) VALUES ('Gym Membership', 40.0, 1, 'SUBSCRIPTIONS', 1)""")
                db.execSQL("""INSERT INTO bills (name, amount, dueDay, category, isAutoPay) VALUES ('Credit Card Minimum', 50.0, 15, 'DEBT', 1)""")

                // Insert default money buckets
                db.execSQL("""INSERT INTO money_buckets (name, targetAmount, currentAmount, monthlyAllocation, priority, iconName, color) VALUES ('RV Travel Fund', 50000.0, 0.0, 200.0, 10, 'rv', '#2196F3')""")
                db.execSQL("""INSERT INTO money_buckets (name, targetAmount, currentAmount, monthlyAllocation, priority, iconName, color) VALUES ('Golf Membership', 1200.0, 0.0, 400.0, 9, 'golf', '#4CAF50')""")
                db.execSQL("""INSERT INTO money_buckets (name, targetAmount, currentAmount, monthlyAllocation, priority, iconName, color) VALUES ('Emergency Fund', 5000.0, 0.0, 100.0, 8, 'emergency', '#FF9800')""")
                db.execSQL("""INSERT INTO money_buckets (name, targetAmount, currentAmount, monthlyAllocation, priority, iconName, color) VALUES ('Gas Budget', 250.0, 0.0, 250.0, 7, 'gas', '#9C27B0')""")
                db.execSQL("""INSERT INTO money_buckets (name, targetAmount, currentAmount, monthlyAllocation, priority, iconName, color) VALUES ('Food Budget', 350.0, 0.0, 350.0, 6, 'food', '#E91E63')""")

                Log.i(TAG, "Migration 5->6 complete: autopilot tables created with initial data")
            }
        }

        /**
         * Migration from version 6 to version 7.
         * Adds life autopilot tables: routines, medications, cleaning micro-tasks,
         * business follow-ups, relationship check-ins, maintenance reminders.
         */
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Log.i(TAG, "Migrating database from version 6 to 7 - Adding life autopilot tables")

                // Routine steps table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS routine_steps (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        routineType TEXT NOT NULL,
                        orderIndex INTEGER NOT NULL,
                        estimatedMinutes INTEGER NOT NULL DEFAULT 5,
                        isRequired INTEGER NOT NULL DEFAULT 1,
                        isActive INTEGER NOT NULL DEFAULT 1
                    )
                """)

                // Routine completions table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS routine_completions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        routineStepId INTEGER NOT NULL,
                        completedAt INTEGER NOT NULL,
                        date INTEGER NOT NULL
                    )
                """)

                // Medications table (different from existing medication_logs)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS medications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        dosage TEXT NOT NULL DEFAULT '',
                        timesPerDay INTEGER NOT NULL DEFAULT 1,
                        scheduledTimes TEXT NOT NULL DEFAULT '08:00',
                        isActive INTEGER NOT NULL DEFAULT 1,
                        nagIntervalMinutes INTEGER NOT NULL DEFAULT 15,
                        maxNags INTEGER NOT NULL DEFAULT 4
                    )
                """)

                // Cleaning micro-tasks table (separate from day-based cleaning_tasks)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS cleaning_micro_tasks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        room TEXT NOT NULL,
                        estimatedMinutes INTEGER NOT NULL DEFAULT 5,
                        frequency TEXT NOT NULL DEFAULT 'DAILY',
                        lastCompleted INTEGER,
                        isActive INTEGER NOT NULL DEFAULT 1,
                        orderIndex INTEGER NOT NULL DEFAULT 0
                    )
                """)

                // Business follow-ups table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS business_followups (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        contactName TEXT NOT NULL,
                        businessName TEXT NOT NULL DEFAULT '',
                        contactMethod TEXT NOT NULL DEFAULT 'PHONE',
                        phone TEXT NOT NULL DEFAULT '',
                        email TEXT NOT NULL DEFAULT '',
                        lastContactDate INTEGER,
                        nextFollowUpDate INTEGER NOT NULL,
                        notes TEXT NOT NULL DEFAULT '',
                        priority TEXT NOT NULL DEFAULT 'NORMAL',
                        status TEXT NOT NULL DEFAULT 'PENDING',
                        timesContacted INTEGER NOT NULL DEFAULT 0
                    )
                """)

                // Relationship check-ins table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS relationship_checkins (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        personName TEXT NOT NULL,
                        relationship TEXT NOT NULL,
                        phone TEXT NOT NULL DEFAULT '',
                        preferredContactMethod TEXT NOT NULL DEFAULT 'PHONE',
                        frequencyDays INTEGER NOT NULL DEFAULT 7,
                        lastContactDate INTEGER,
                        nextCheckInDate INTEGER NOT NULL,
                        isImportant INTEGER NOT NULL DEFAULT 0,
                        notes TEXT NOT NULL DEFAULT ''
                    )
                """)

                // Maintenance reminders table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS maintenance_reminders (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        category TEXT NOT NULL,
                        frequencyType TEXT NOT NULL,
                        frequencyValue INTEGER NOT NULL,
                        lastCompleted INTEGER,
                        lastMileage REAL,
                        nextDueDate INTEGER,
                        nextDueMileage REAL,
                        estimatedCost REAL,
                        isActive INTEGER NOT NULL DEFAULT 1,
                        priority TEXT NOT NULL DEFAULT 'NORMAL'
                    )
                """)

                // Hydration logs table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS hydration_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        date INTEGER NOT NULL,
                        ouncesConsumed INTEGER NOT NULL,
                        drinkType TEXT NOT NULL DEFAULT 'Water'
                    )
                """)

                // Life stats table (singleton for gamification)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS life_stats (
                        id INTEGER PRIMARY KEY NOT NULL,
                        currentStreak INTEGER NOT NULL DEFAULT 0,
                        longestStreak INTEGER NOT NULL DEFAULT 0,
                        totalTasksCompleted INTEGER NOT NULL DEFAULT 0,
                        totalMedicationsTaken INTEGER NOT NULL DEFAULT 0,
                        totalCleaningMinutes INTEGER NOT NULL DEFAULT 0,
                        totalWorkEarnings REAL NOT NULL DEFAULT 0.0,
                        lastActiveDate INTEGER NOT NULL
                    )
                """)

                // Insert default morning routine steps
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('Take medication', 'Morning meds', 'MORNING', 1, 1)""")
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('Drink water', 'Start hydrating', 'MORNING', 2, 1)""")
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('Use bathroom', '', 'MORNING', 3, 5)""")
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('Brush teeth', '', 'MORNING', 4, 3)""")
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('Get dressed', '', 'MORNING', 5, 5)""")
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('Feed cat', '', 'MORNING', 6, 3)""")
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('Make breakfast', 'Protein + carbs', 'MORNING', 7, 10)""")
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('Check schedule', 'Review the day', 'MORNING', 8, 2)""")

                // Insert default bedtime routine steps
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('Set phone aside', 'No screens', 'BEDTIME', 1, 1)""")
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('Brush teeth', '', 'BEDTIME', 2, 3)""")
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('Wash face', '', 'BEDTIME', 3, 2)""")
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('Check locks/lights', '', 'BEDTIME', 4, 2)""")
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('Set alarm', '', 'BEDTIME', 5, 1)""")
                db.execSQL("""INSERT INTO routine_steps (name, description, routineType, orderIndex, estimatedMinutes) VALUES ('In bed by 11:30', 'Lights out!', 'BEDTIME', 6, 1)""")

                // Insert default cleaning micro-tasks
                db.execSQL("""INSERT INTO cleaning_micro_tasks (name, room, estimatedMinutes, frequency, orderIndex) VALUES ('Wipe counter', 'Kitchen', 2, 'DAILY', 1)""")
                db.execSQL("""INSERT INTO cleaning_micro_tasks (name, room, estimatedMinutes, frequency, orderIndex) VALUES ('Load/run dishwasher', 'Kitchen', 5, 'DAILY', 2)""")
                db.execSQL("""INSERT INTO cleaning_micro_tasks (name, room, estimatedMinutes, frequency, orderIndex) VALUES ('Take out trash', 'Kitchen', 3, 'DAILY', 3)""")
                db.execSQL("""INSERT INTO cleaning_micro_tasks (name, room, estimatedMinutes, frequency, orderIndex) VALUES ('Scoop litter box', 'Bathroom', 3, 'DAILY', 4)""")
                db.execSQL("""INSERT INTO cleaning_micro_tasks (name, room, estimatedMinutes, frequency, orderIndex) VALUES ('Make bed', 'Bedroom', 2, 'DAILY', 5)""")
                db.execSQL("""INSERT INTO cleaning_micro_tasks (name, room, estimatedMinutes, frequency, orderIndex) VALUES ('Put away 5 items', 'Living Room', 3, 'DAILY', 6)""")
                db.execSQL("""INSERT INTO cleaning_micro_tasks (name, room, estimatedMinutes, frequency, orderIndex) VALUES ('Wipe bathroom sink', 'Bathroom', 2, 'EVERY_OTHER_DAY', 7)""")
                db.execSQL("""INSERT INTO cleaning_micro_tasks (name, room, estimatedMinutes, frequency, orderIndex) VALUES ('Vacuum living room', 'Living Room', 10, 'WEEKLY', 8)""")
                db.execSQL("""INSERT INTO cleaning_micro_tasks (name, room, estimatedMinutes, frequency, orderIndex) VALUES ('Mop kitchen floor', 'Kitchen', 10, 'WEEKLY', 9)""")
                db.execSQL("""INSERT INTO cleaning_micro_tasks (name, room, estimatedMinutes, frequency, orderIndex) VALUES ('Change bed sheets', 'Bedroom', 15, 'WEEKLY', 10)""")
                db.execSQL("""INSERT INTO cleaning_micro_tasks (name, room, estimatedMinutes, frequency, orderIndex) VALUES ('Clean toilet', 'Bathroom', 5, 'WEEKLY', 11)""")
                db.execSQL("""INSERT INTO cleaning_micro_tasks (name, room, estimatedMinutes, frequency, orderIndex) VALUES ('Deep clean fridge', 'Kitchen', 20, 'MONTHLY', 12)""")

                // Insert relationship check-ins
                val weekFromNow = System.currentTimeMillis() + 7 * 24 * 60 * 60 * 1000L
                db.execSQL("""INSERT INTO relationship_checkins (personName, relationship, frequencyDays, nextCheckInDate, isImportant) VALUES ('Mom', 'Parent', 7, $weekFromNow, 1)""")
                db.execSQL("""INSERT INTO relationship_checkins (personName, relationship, frequencyDays, nextCheckInDate, isImportant) VALUES ('Dad', 'Parent', 7, $weekFromNow, 1)""")

                // Insert maintenance reminders
                val threeMonths = System.currentTimeMillis() + 90L * 24 * 60 * 60 * 1000
                db.execSQL("""INSERT INTO maintenance_reminders (name, description, category, frequencyType, frequencyValue, nextDueDate, priority) VALUES ('Oil Change', 'Change truck oil', 'CAR_OIL', 'MILES', 5000, $threeMonths, 'NORMAL')""")
                db.execSQL("""INSERT INTO maintenance_reminders (name, description, category, frequencyType, frequencyValue, nextDueDate, priority) VALUES ('Tire Rotation', 'Rotate tires', 'CAR_TIRES', 'MILES', 7500, $threeMonths, 'NORMAL')""")
                db.execSQL("""INSERT INTO maintenance_reminders (name, description, category, frequencyType, frequencyValue, nextDueDate, priority) VALUES ('Air Filter', 'Replace cabin and engine air filters', 'CAR_OTHER', 'MILES', 15000, $threeMonths, 'LOW')""")
                db.execSQL("""INSERT INTO maintenance_reminders (name, description, category, frequencyType, frequencyValue, nextDueDate, priority) VALUES ('HVAC Filter', 'Change home HVAC filter', 'HOME_HVAC', 'DAYS', 90, $threeMonths, 'NORMAL')""")

                // Initialize life stats
                db.execSQL("""INSERT INTO life_stats (id, currentStreak, longestStreak, totalTasksCompleted, totalMedicationsTaken, totalCleaningMinutes, totalWorkEarnings, lastActiveDate) VALUES (1, 0, 0, 0, 0, 0, 0.0, ${System.currentTimeMillis()})""")

                Log.i(TAG, "Migration 6->7 complete: life autopilot tables created with initial data")
            }
        }

        /**
         * Migration from version 7 to version 8.
         * Adds price, quantity, and store columns to checklist_items.
         */
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Log.i(TAG, "Migrating database from version 7 to 8 - Adding prices to checklist")

                // Add new columns to checklist_items
                db.execSQL("ALTER TABLE checklist_items ADD COLUMN price REAL")
                db.execSQL("ALTER TABLE checklist_items ADD COLUMN quantity INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE checklist_items ADD COLUMN store TEXT")

                // Update items with estimated prices based on staples
                db.execSQL("UPDATE checklist_items SET price = 5.99 WHERE name = 'Rice'")
                db.execSQL("UPDATE checklist_items SET price = 1.50 WHERE name = 'Pasta'")
                db.execSQL("UPDATE checklist_items SET price = 2.47 WHERE name = 'Pasta Sauce'")
                db.execSQL("UPDATE checklist_items SET price = 8.99 WHERE name = 'Olive Oil'")
                db.execSQL("UPDATE checklist_items SET price = 0.88 WHERE name = 'Salt'")
                db.execSQL("UPDATE checklist_items SET price = 2.97 WHERE name = 'Black Pepper'")
                db.execSQL("UPDATE checklist_items SET price = 2.47 WHERE name = 'Garlic Powder'")
                db.execSQL("UPDATE checklist_items SET price = 2.47 WHERE name = 'Italian Seasoning'")
                db.execSQL("UPDATE checklist_items SET price = 6.99 WHERE name = 'Chicken Breast'")
                db.execSQL("UPDATE checklist_items SET price = 9.98 WHERE name = 'Ground Beef'")
                db.execSQL("UPDATE checklist_items SET price = 4.28 WHERE name = 'Eggs'")
                db.execSQL("UPDATE checklist_items SET price = 24.99 WHERE name = 'Whey Protein'")
                db.execSQL("UPDATE checklist_items SET price = 24.99 WHERE name = 'Protein Bars'")
                db.execSQL("UPDATE checklist_items SET price = 4.48 WHERE name = 'Butter'")
                db.execSQL("UPDATE checklist_items SET price = 3.50 WHERE name = 'Milk'")
                db.execSQL("UPDATE checklist_items SET price = 15.00 WHERE name = 'Chuck Roast'")
                db.execSQL("UPDATE checklist_items SET price = 1.18 WHERE name = 'Ranch Seasoning'")
                db.execSQL("UPDATE checklist_items SET price = 0.98 WHERE name = 'Au Jus Packet'")
                db.execSQL("UPDATE checklist_items SET price = 2.98 WHERE name = 'Pepperoncini Jar'")
                db.execSQL("UPDATE checklist_items SET price = 1.98 WHERE name = 'Chicken Broth'")
                db.execSQL("UPDATE checklist_items SET price = 12.00 WHERE name = 'Cat Food'")
                db.execSQL("UPDATE checklist_items SET price = 8.97 WHERE name = 'Cat Litter'")
                db.execSQL("UPDATE checklist_items SET price = 7.97 WHERE name = 'Trash Bags'")
                db.execSQL("UPDATE checklist_items SET price = 5.97 WHERE name = 'Paper Towels'")
                db.execSQL("UPDATE checklist_items SET price = 6.97 WHERE name = 'Toilet Paper'")

                // Set Walmart as default store for most items
                db.execSQL("UPDATE checklist_items SET store = 'Walmart'")

                Log.i(TAG, "Migration 7->8 complete: checklist items now have prices")
            }
        }

        /**
         * Migration from version 8 to version 9.
         * Adds descriptive notes to schedule blocks for better clarity.
         */
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Log.i(TAG, "Migrating database from version 8 to 9 - Adding notes to schedule blocks")

                // Update morning blocks with helpful notes
                db.execSQL("UPDATE schedule_blocks SET notes = 'Drink water, stretch' WHERE title = 'Wake Up + Hydrate'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Food, water, litter' WHERE title LIKE 'Cat Care (Morning)%'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Eat something quick' WHERE title = 'Breakfast'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Shower, meds, get ready' WHERE title = 'Morning Routine'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Leads, follow-ups, quotes' WHERE title = 'Business Development'")

                // Update gym day blocks
                db.execSQL("UPDATE schedule_blocks SET notes = 'Chest, shoulders, triceps' WHERE title = 'GYM - Push Day'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Back, biceps, rear delts' WHERE title = 'GYM - Pull Day'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Quads, hams, glutes, calves' WHERE title = 'GYM - Leg Day'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Light compound movements' WHERE title = 'GYM - Full Body'")

                // Update work driving blocks
                db.execSQL("UPDATE schedule_blocks SET notes = 'Extra morning shift' WHERE title = 'Work Driving (Early)'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Target: 4+ hours' WHERE title = 'Work Driving (Main)'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Dinner rush - best tips!' WHERE title = 'Work Driving (Dinner Rush)'")

                // Update afternoon/evening blocks
                db.execSQL("UPDATE schedule_blocks SET notes = 'Refuel and rest' WHERE title = 'Lunch'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Decompress, snack' WHERE title = 'Break'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Track today''s income' WHERE title = 'Dinner + Log Earnings'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Food, water, quality time' WHERE title LIKE 'Cat Care (Evening)%'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Relax, gaming, reading' WHERE title = 'Free Time'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Wind down, brush teeth' WHERE title = 'Bedtime Routine'")
                db.execSQL("UPDATE schedule_blocks SET notes = 'Weekly reset day' WHERE title LIKE 'Grocery%'")

                Log.i(TAG, "Migration 8->9 complete: schedule blocks now have notes")
            }
        }

        /**
         * Migration from version 9 to version 10.
         * Adds receipts table for document scanning and expense tracking.
         */
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Log.i(TAG, "Migrating database from version 9 to 10 - Adding receipts table")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS receipts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        imagePath TEXT NOT NULL,
                        storeName TEXT,
                        storeAddress TEXT,
                        purchaseDate INTEGER,
                        subtotal REAL,
                        taxAmount REAL,
                        totalAmount REAL,
                        paymentMethod TEXT,
                        category TEXT NOT NULL DEFAULT 'OTHER',
                        itemsJson TEXT,
                        notes TEXT,
                        isProcessed INTEGER NOT NULL DEFAULT 0,
                        rawExtractedText TEXT,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """.trimIndent())

                Log.i(TAG, "Migration 9->10 complete: receipts table created")
            }
        }

        /**
         * Migration from version 10 to version 11.
         * Adds task verification and weather cache tables.
         */
        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Log.i(TAG, "Migrating database from version 10 to 11 - Adding verification and weather tables")

                // Task verifications table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS task_verifications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        scheduleBlockId INTEGER,
                        taskId INTEGER,
                        date INTEGER NOT NULL,
                        verificationType TEXT NOT NULL,
                        photoUri TEXT,
                        latitude REAL,
                        longitude REAL,
                        locationName TEXT,
                        verifiedAt INTEGER NOT NULL,
                        notes TEXT,
                        isVerified INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())

                // Weather cache table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS weather_cache (
                        date INTEGER PRIMARY KEY NOT NULL,
                        temperatureHigh REAL NOT NULL,
                        temperatureLow REAL NOT NULL,
                        condition TEXT NOT NULL,
                        precipitationChance INTEGER NOT NULL,
                        windSpeed REAL NOT NULL,
                        humidity INTEGER NOT NULL,
                        sunrise TEXT NOT NULL,
                        sunset TEXT NOT NULL,
                        hourlyForecast TEXT,
                        lastUpdated INTEGER NOT NULL
                    )
                """.trimIndent())

                Log.i(TAG, "Migration 10->11 complete: verification and weather tables created")
            }
        }

        /**
         * Migration from version 11 to version 12.
         * Adds ideas, reading tables, and travel time to schedule blocks.
         */
        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Log.i(TAG, "Migrating database from version 11 to 12 - Adding ideas, reading, travel time")

                // Milio Ideas table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS milio_ideas (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        category TEXT NOT NULL DEFAULT 'FEATURE',
                        priority TEXT NOT NULL DEFAULT 'MEDIUM',
                        createdAt INTEGER NOT NULL,
                        isImplemented INTEGER NOT NULL DEFAULT 0,
                        implementedAt INTEGER,
                        sourceContext TEXT,
                        voiceTranscript TEXT
                    )
                """.trimIndent())

                // Books table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS books (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        author TEXT NOT NULL,
                        totalPages INTEGER NOT NULL,
                        currentPage INTEGER NOT NULL DEFAULT 0,
                        coverUrl TEXT,
                        isbn TEXT,
                        genre TEXT,
                        status TEXT NOT NULL DEFAULT 'READING',
                        startedAt INTEGER,
                        finishedAt INTEGER,
                        rating INTEGER,
                        notes TEXT,
                        dailyPageGoal INTEGER NOT NULL DEFAULT 20,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                // Reading logs table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS reading_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        bookId INTEGER NOT NULL,
                        date INTEGER NOT NULL,
                        pagesRead INTEGER NOT NULL,
                        startPage INTEGER NOT NULL,
                        endPage INTEGER NOT NULL,
                        durationMinutes INTEGER,
                        notes TEXT,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                // Reading goals table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS reading_goals (
                        id INTEGER PRIMARY KEY NOT NULL,
                        dailyPageGoal INTEGER NOT NULL DEFAULT 20,
                        dailyMinutesGoal INTEGER NOT NULL DEFAULT 30,
                        weeklyBooksGoal INTEGER NOT NULL DEFAULT 0,
                        yearlyBooksGoal INTEGER NOT NULL DEFAULT 12,
                        currentStreak INTEGER NOT NULL DEFAULT 0,
                        longestStreak INTEGER NOT NULL DEFAULT 0,
                        lastReadDate INTEGER,
                        booksFinishedThisYear INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())

                // Add travel time columns to schedule_blocks
                db.execSQL("ALTER TABLE schedule_blocks ADD COLUMN travelTimeBefore INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE schedule_blocks ADD COLUMN travelTimeAfter INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE schedule_blocks ADD COLUMN locationName TEXT")
                db.execSQL("ALTER TABLE schedule_blocks ADD COLUMN requiresTravel INTEGER NOT NULL DEFAULT 0")

                Log.i(TAG, "Migration 11->12 complete: ideas, reading, and travel time added")
            }
        }

        /**
         * List of all migrations for the database.
         * Add new migrations here as the schema evolves.
         */
        private val ALL_MIGRATIONS = arrayOf(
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
            MIGRATION_11_12
        )

        fun getDatabase(context: Context): MilioDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MilioDatabase::class.java,
                    Constants.Database.NAME
                )
                    // Add migrations for schema updates
                    .addMigrations(*ALL_MIGRATIONS)
                    // Fallback to destructive migration only if no migration path exists
                    // This should be removed in production to prevent data loss
                    .fallbackToDestructiveMigration()
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                Log.i(TAG, "Database initialized: ${Constants.Database.NAME}")
                instance
            }
        }

        /**
         * Clear the database instance (useful for testing).
         */
        fun clearInstance() {
            INSTANCE = null
        }
    }

    private class DatabaseCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            Log.i(TAG, "Database created, populating initial data...")
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        populateDatabase(database)
                        Log.i(TAG, "Database population complete")
                    } catch (e: Exception) {
                        Log.e(TAG, "Error populating database", e)
                    }
                }
            }
        }

        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            Log.d(TAG, "Database opened")

            // Check and populate missing data on existing databases
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        ensureDataPopulated(database)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error ensuring data populated", e)
                    }
                }
            }
        }

        /**
         * Ensures all required data exists in the database.
         * This fixes the issue where databases created before certain features
         * were added would be missing the initial data.
         */
        private suspend fun ensureDataPopulated(database: MilioDatabase) {
            // Check and populate quick wins if missing
            val existingQuickWins = database.quickWinDao().getCount()
            if (existingQuickWins == 0) {
                Log.i(TAG, "Quick wins table empty, populating...")
                val quickWins = getInitialQuickWins()
                database.quickWinDao().insertAll(quickWins)
                Log.i(TAG, "Inserted ${quickWins.size} quick wins")
            } else {
                // Check if we need to add new quick wins (by comparing counts)
                val expectedCount = getInitialQuickWins().size
                if (existingQuickWins < expectedCount) {
                    Log.i(TAG, "Found $existingQuickWins quick wins, expected $expectedCount. Adding missing ones...")
                    // Insert with IGNORE conflict strategy - won't duplicate existing ones
                    val quickWins = getInitialQuickWins()
                    database.quickWinDao().insertAllIgnore(quickWins)
                    Log.i(TAG, "Quick wins updated")
                }
            }

            // Check and populate schedule blocks if missing
            val existingBlocks = database.scheduleBlockDao().getCount()
            if (existingBlocks == 0) {
                Log.i(TAG, "Schedule blocks table empty, populating...")
                val blocks = getInitialScheduleBlocks()
                database.scheduleBlockDao().insertAll(blocks)
                Log.i(TAG, "Inserted ${blocks.size} schedule blocks")
            }

            // Check and populate cleaning tasks if missing
            val existingCleaningTasks = database.cleaningTaskDao().getCount()
            if (existingCleaningTasks == 0) {
                Log.i(TAG, "Cleaning tasks table empty, populating...")
                val tasks = getInitialCleaningTasks()
                database.cleaningTaskDao().insertAll(tasks)
                Log.i(TAG, "Inserted ${tasks.size} cleaning tasks")
            }

            // Check and populate streaks if missing
            val existingStreaks = database.streakDao().getCount()
            if (existingStreaks == 0) {
                Log.i(TAG, "Streaks table empty, populating...")
                val defaultStreaks = listOf(
                    Streak(Constants.Habits.MEDICATION, 0, 0, null, 0),
                    Streak(Constants.Habits.WORKOUT, 0, 0, null, 0),
                    Streak(Constants.Habits.WORK_DRIVING, 0, 0, null, 0),
                    Streak(Constants.Habits.MORNING_ROUTINE, 0, 0, null, 0),
                    Streak(Constants.Habits.BEDTIME, 0, 0, null, 0)
                )
                defaultStreaks.forEach { database.streakDao().insert(it) }
                Log.i(TAG, "Inserted ${defaultStreaks.size} streaks")
            }
        }

        private suspend fun populateDatabase(database: MilioDatabase) {
            // Populate schedule blocks
            val scheduleBlocks = getInitialScheduleBlocks()
            database.scheduleBlockDao().insertAll(scheduleBlocks)
            Log.d(TAG, "Inserted ${scheduleBlocks.size} schedule blocks")

            // Populate quick wins
            val quickWins = getInitialQuickWins()
            database.quickWinDao().insertAll(quickWins)
            Log.d(TAG, "Inserted ${quickWins.size} quick wins")

            // Populate cleaning tasks
            val cleaningTasks = getInitialCleaningTasks()
            database.cleaningTaskDao().insertAll(cleaningTasks)
            Log.d(TAG, "Inserted ${cleaningTasks.size} cleaning tasks")

            // Initialize streaks
            val defaultStreaks = listOf(
                Streak(Constants.Habits.MEDICATION, 0, 0, null, 0),
                Streak(Constants.Habits.WORKOUT, 0, 0, null, 0),
                Streak(Constants.Habits.WORK_DRIVING, 0, 0, null, 0),
                Streak(Constants.Habits.MORNING_ROUTINE, 0, 0, null, 0),
                Streak(Constants.Habits.BEDTIME, 0, 0, null, 0)
            )
            defaultStreaks.forEach { database.streakDao().insert(it) }
            Log.d(TAG, "Inserted ${defaultStreaks.size} default streaks")

            // Populate staple items
            val staples = getInitialStaples()
            staples.forEach { database.inventoryDao().insertStaple(it) }
            Log.d(TAG, "Inserted ${staples.size} staple items")

            // Populate checklist items
            val checklistItems = getInitialChecklistItems()
            database.inventoryDao().insertChecklistItems(checklistItems)
            Log.d(TAG, "Inserted ${checklistItems.size} checklist items")

            // Populate business prospects
            val prospects = getInitialProspects()
            database.prospectDao().insertAll(prospects)
            Log.d(TAG, "Inserted ${prospects.size} prospects")

            // Initialize default savings goals
            val savingsGoals = getInitialSavingsGoals()
            savingsGoals.forEach { database.savingsDao().insertGoal(it) }
            Log.d(TAG, "Inserted ${savingsGoals.size} savings goals")

            // Initialize default debt
            val debts = getInitialDebts()
            debts.forEach { database.debtDao().insertDebt(it) }
            Log.d(TAG, "Inserted ${debts.size} debts")

            // Initialize golf membership
            val membership = getInitialGolfMembership()
            database.golfDao().insertMembership(membership)
            Log.d(TAG, "Inserted golf membership")

            // Initialize recurring expenses
            val expenses = getInitialExpenses()
            expenses.forEach { database.expenseDao().insert(it) }
            Log.d(TAG, "Inserted ${expenses.size} recurring expenses")
        }

        private fun getInitialProspects(): List<Prospect> = listOf(
            // HVAC Companies (High Value)
            Prospect(
                businessName = "Ernst Heating & Cooling",
                businessType = "HVAC",
                phone = "(618) 244-5912",
                city = "Mount Vernon",
                website = "https://www.ernstheatingandcooling.com",
                notes = "Family-owned since 1946. Good candidate for scheduling automation.",
                callScript = """Hi, this is Tyson from Tyson's Tech Solutions. I help local HVAC companies automate their scheduling and customer communication. I noticed you've been serving Mount Vernon for decades - impressive!

I'm curious - how are you currently handling after-hours service calls and appointment scheduling? [PAUSE FOR ANSWER]

The reason I ask is I've been helping contractors like yourself save 5-10 hours a week by automating those repetitive tasks. Would you be open to a quick 15-minute call to see if it might help your business too?"""
            ),
            Prospect(
                businessName = "Heinzmann's Heating & Air",
                businessType = "HVAC",
                phone = "(618) 532-5715",
                city = "Centralia",
                notes = "Serves Centralia and surrounding areas"
            ),
            Prospect(
                businessName = "Jacobs Air Conditioning & Heating",
                businessType = "HVAC",
                phone = "(618) 242-4328",
                city = "Mount Vernon",
                website = "https://jacobsairinc.com",
                notes = "Commercial and residential"
            ),

            // Plumbers (High Value)
            Prospect(
                businessName = "Garrison Plumbing",
                businessType = "Plumber",
                phone = "(618) 242-5855",
                city = "Mount Vernon",
                notes = "Emergency services - good chatbot candidate"
            ),
            Prospect(
                businessName = "Ben Franklin Plumbing",
                businessType = "Plumber",
                phone = "(618) 244-3488",
                city = "Mount Vernon",
                notes = "Part of franchise but locally operated"
            ),

            // Electricians
            Prospect(
                businessName = "Decker Electric",
                businessType = "Electrician",
                phone = "(618) 244-8498",
                city = "Mount Vernon"
            ),
            Prospect(
                businessName = "Harmon Electric",
                businessType = "Electrician",
                phone = "(618) 242-0307",
                city = "Mount Vernon"
            ),

            // Restaurants
            Prospect(
                businessName = "17th Street BBQ",
                businessType = "Restaurant",
                phone = "(618) 244-1717",
                city = "Mount Vernon",
                website = "https://17bbq.com",
                notes = "Award-winning BBQ. Could use ordering automation.",
                callScript = """Hi, I'm Tyson from Tyson's Tech Solutions. I help restaurants automate customer inquiries - things like hours, menu questions, and basic orders so your staff can focus on the food.

I'm a huge fan of your BBQ by the way. Quick question - do you get a lot of repeat phone calls asking the same questions? [PAUSE]

I've got a simple AI assistant that can handle those automatically. Would you be interested in seeing a quick demo?"""
            ),
            Prospect(
                businessName = "Seasons Lodge",
                businessType = "Restaurant",
                phone = "(618) 244-3300",
                city = "Mount Vernon"
            ),
            Prospect(
                businessName = "Monical's Pizza",
                businessType = "Restaurant",
                phone = "(618) 244-4444",
                city = "Mount Vernon"
            ),

            // Auto Services
            Prospect(
                businessName = "Midas",
                businessType = "Auto Repair",
                phone = "(618) 244-0056",
                city = "Mount Vernon",
                notes = "Franchise but could use local automation"
            ),

            // Other Contractors
            Prospect(
                businessName = "ServiceMaster",
                businessType = "Cleaning",
                phone = "(618) 242-9400",
                city = "Mount Vernon",
                notes = "Disaster restoration - high value leads"
            ),
            Prospect(
                businessName = "Terminix",
                businessType = "Pest Control",
                phone = "(618) 242-0050",
                city = "Mount Vernon"
            ),

            // Dental/Medical (High Value)
            Prospect(
                businessName = "Dental Care of Mt Vernon",
                businessType = "Dental",
                phone = "(618) 242-0234",
                city = "Mount Vernon",
                notes = "Appointment scheduling automation"
            ),
            Prospect(
                businessName = "Mt Vernon Family Dentistry",
                businessType = "Dental",
                phone = "(618) 244-4455",
                city = "Mount Vernon"
            ),

            // Insurance (High Value)
            Prospect(
                businessName = "State Farm - Local Agent",
                businessType = "Insurance",
                phone = "(618) 242-5151",
                city = "Mount Vernon",
                notes = "Lead qualification chatbot"
            ),

            // Surrounding cities
            Prospect(
                businessName = "Marion HVAC Services",
                businessType = "HVAC",
                phone = "(618) 993-2131",
                city = "Marion"
            ),
            Prospect(
                businessName = "Carbondale Heating & Air",
                businessType = "HVAC",
                phone = "(618) 549-8243",
                city = "Carbondale"
            )
        )

        private fun getInitialSavingsGoals(): List<SavingsGoal> {
            val april2025 = Calendar.getInstance().apply {
                set(2025, Calendar.APRIL, 1)
            }.timeInMillis

            return listOf(
                SavingsGoal(
                    name = "Golf Membership",
                    targetAmount = 1200.0,
                    currentAmount = 0.0,
                    targetDate = april2025,
                    monthlyContribution = 400.0,
                    priority = 1,
                    iconName = "golf"
                ),
                SavingsGoal(
                    name = "Emergency Fund",
                    targetAmount = 5000.0,
                    currentAmount = 0.0,
                    monthlyContribution = 100.0,
                    priority = 2,
                    iconName = "emergency"
                ),
                SavingsGoal(
                    name = "Long-term Savings",
                    targetAmount = 100000.0,
                    currentAmount = 0.0,
                    priority = 3,
                    iconName = "savings"
                )
            )
        }

        private fun getInitialDebts(): List<Debt> = listOf(
            Debt(
                name = "Credit Cards (Capital One)",
                originalAmount = 900.0,
                currentBalance = 900.0,
                interestRate = 24.99,
                minimumPayment = 50.0,
                dueDay = 15
            ),
            Debt(
                name = "Collections",
                originalAmount = 3000.0,
                currentBalance = 3000.0,
                interestRate = 0.0,
                minimumPayment = 100.0,
                dueDay = 1
            ),
            Debt(
                name = "Parents",
                originalAmount = 5000.0,
                currentBalance = 5000.0,
                interestRate = 0.0,
                minimumPayment = 100.0,
                dueDay = 1
            ),
            Debt(
                name = "Truck Loan",
                originalAmount = 20000.0,
                currentBalance = 20000.0,
                interestRate = 6.9,
                minimumPayment = 565.0,
                dueDay = 15
            )
            // Total: $28,900
        )

        private fun getInitialGolfMembership(): GolfMembership {
            val april2025 = Calendar.getInstance().apply {
                set(2025, Calendar.APRIL, 1)
            }.timeInMillis

            return GolfMembership(
                id = 1,
                targetCost = 1200.0,
                savedAmount = 0.0,
                targetDate = april2025,
                monthlySavingsTarget = 400.0
            )
        }

        private fun getInitialExpenses(): List<ExpenseEntry> {
            val now = System.currentTimeMillis()
            return listOf(
                ExpenseEntry(
                    category = ExpenseCategory.RENT,
                    description = "Rent to Parents",
                    amount = 500.0,
                    date = now,
                    isRecurring = true,
                    recurringDay = 1
                ),
                ExpenseEntry(
                    category = ExpenseCategory.OTHER,
                    description = "Power Bill",
                    amount = 400.0,
                    date = now,
                    isRecurring = true,
                    recurringDay = 15
                ),
                ExpenseEntry(
                    category = ExpenseCategory.OTHER,
                    description = "Truck Payment",
                    amount = 565.0,
                    date = now,
                    isRecurring = true,
                    recurringDay = 15
                ),
                ExpenseEntry(
                    category = ExpenseCategory.CAR_INSURANCE,
                    description = "Car Insurance",
                    amount = 80.0,
                    date = now,
                    isRecurring = true,
                    recurringDay = 1
                ),
                ExpenseEntry(
                    category = ExpenseCategory.OTHER,
                    description = "Business Insurance",
                    amount = 150.0,
                    date = now,
                    isRecurring = true,
                    recurringDay = 1
                ),
                ExpenseEntry(
                    category = ExpenseCategory.GAS,
                    description = "Gas for Work",
                    amount = 250.0,
                    date = now,
                    isRecurring = true,
                    recurringDay = 1
                ),
                ExpenseEntry(
                    category = ExpenseCategory.FOOD,
                    description = "Food Budget",
                    amount = 350.0,
                    date = now,
                    isRecurring = true,
                    recurringDay = 1
                ),
                ExpenseEntry(
                    category = ExpenseCategory.PHONE,
                    description = "Phone Bill",
                    amount = 161.0,
                    date = now,
                    isRecurring = true,
                    recurringDay = 1
                ),
                ExpenseEntry(
                    category = ExpenseCategory.OTHER,
                    description = "Credit Card Minimum",
                    amount = 50.0,
                    date = now,
                    isRecurring = true,
                    recurringDay = 15
                ),
                ExpenseEntry(
                    category = ExpenseCategory.GYM,
                    description = "Gym Membership",
                    amount = 40.0,
                    date = now,
                    isRecurring = true,
                    recurringDay = 1
                )
                // Total Fixed Expenses: $2,546/month
            )
        }

        private fun getInitialStaples(): List<StapleItem> = listOf(
            // Food - Pantry Staples
            StapleItem(name = "Rice", category = InventoryCategory.PANTRY, defaultQuantity = 1.0, unit = "bag", estimatedPrice = 5.99, restockFrequency = 30),
            StapleItem(name = "Pasta", category = InventoryCategory.PANTRY, defaultQuantity = 2.0, unit = "box", estimatedPrice = 1.50, restockFrequency = 14),
            StapleItem(name = "Pasta Sauce", category = InventoryCategory.PANTRY, defaultQuantity = 1.0, unit = "jar", estimatedPrice = 2.47, restockFrequency = 14),
            StapleItem(name = "Olive Oil", category = InventoryCategory.PANTRY, defaultQuantity = 1.0, unit = "bottle", estimatedPrice = 8.99, restockFrequency = 60),
            StapleItem(name = "Salt", category = InventoryCategory.PANTRY, defaultQuantity = 1.0, unit = "container", estimatedPrice = 0.88, restockFrequency = 90),
            StapleItem(name = "Black Pepper", category = InventoryCategory.PANTRY, defaultQuantity = 1.0, unit = "container", estimatedPrice = 2.97, restockFrequency = 90),
            StapleItem(name = "Garlic Powder", category = InventoryCategory.PANTRY, defaultQuantity = 1.0, unit = "container", estimatedPrice = 2.47, restockFrequency = 90),
            StapleItem(name = "Italian Seasoning", category = InventoryCategory.PANTRY, defaultQuantity = 1.0, unit = "container", estimatedPrice = 2.47, restockFrequency = 90),

            // Protein
            StapleItem(name = "Chicken Breast (frozen)", category = InventoryCategory.MEAT, defaultQuantity = 2.0, unit = "lbs", preferredStore = "Walmart", estimatedPrice = 6.99, restockFrequency = 7),
            StapleItem(name = "Ground Beef 85/15", category = InventoryCategory.MEAT, defaultQuantity = 2.0, unit = "lbs", preferredStore = "Walmart", estimatedPrice = 9.98, restockFrequency = 7),
            StapleItem(name = "Eggs (18 count)", category = InventoryCategory.DAIRY, defaultQuantity = 1.0, unit = "carton", preferredStore = "Walmart", estimatedPrice = 4.28, restockFrequency = 7),
            StapleItem(name = "Whey Protein", category = InventoryCategory.PANTRY, defaultQuantity = 1.0, unit = "tub", estimatedPrice = 24.99, restockFrequency = 14),
            StapleItem(name = "Quest Protein Bars", category = InventoryCategory.SNACKS, defaultQuantity = 1.0, unit = "box", estimatedPrice = 24.99, restockFrequency = 14),

            // Dairy
            StapleItem(name = "Butter", category = InventoryCategory.DAIRY, defaultQuantity = 1.0, unit = "pack", estimatedPrice = 4.48, restockFrequency = 21),

            // Crock Pot Items
            StapleItem(name = "Chuck Roast", category = InventoryCategory.MEAT, defaultQuantity = 3.0, unit = "lbs", estimatedPrice = 15.00, restockFrequency = 7),
            StapleItem(name = "Ranch Seasoning Packet", category = InventoryCategory.PANTRY, defaultQuantity = 1.0, unit = "packet", estimatedPrice = 1.18, restockFrequency = 7),
            StapleItem(name = "Au Jus Packet", category = InventoryCategory.PANTRY, defaultQuantity = 1.0, unit = "packet", estimatedPrice = 0.98, restockFrequency = 7),
            StapleItem(name = "Pepperoncini Jar", category = InventoryCategory.PANTRY, defaultQuantity = 1.0, unit = "jar", estimatedPrice = 2.98, restockFrequency = 7),
            StapleItem(name = "Chicken Broth", category = InventoryCategory.PANTRY, defaultQuantity = 1.0, unit = "carton", estimatedPrice = 1.98, restockFrequency = 7),

            // Cat Supplies
            StapleItem(name = "Cat Food", category = InventoryCategory.PET_SUPPLIES, defaultQuantity = 1.0, unit = "bag", preferredStore = "Walmart", estimatedPrice = 12.00, restockFrequency = 7),
            StapleItem(name = "Cat Litter", category = InventoryCategory.PET_SUPPLIES, defaultQuantity = 1.0, unit = "box", preferredStore = "Walmart", estimatedPrice = 8.97, restockFrequency = 14),

            // Household
            StapleItem(name = "Trash Bags (Kitchen)", category = InventoryCategory.PAPER_GOODS, defaultQuantity = 1.0, unit = "box", preferredStore = "Walmart", estimatedPrice = 7.97, restockFrequency = 30),
            StapleItem(name = "Paper Towels", category = InventoryCategory.PAPER_GOODS, defaultQuantity = 1.0, unit = "pack", preferredStore = "Walmart", estimatedPrice = 5.97, restockFrequency = 14),
            StapleItem(name = "Toilet Paper", category = InventoryCategory.PAPER_GOODS, defaultQuantity = 1.0, unit = "pack", preferredStore = "Walmart", estimatedPrice = 6.97, restockFrequency = 14)
        )

        private fun getInitialChecklistItems(): List<ChecklistItem> = listOf(
            // Food - Pantry Staples
            ChecklistItem(name = "Rice", category = InventoryCategory.PANTRY),
            ChecklistItem(name = "Pasta", category = InventoryCategory.PANTRY),
            ChecklistItem(name = "Pasta Sauce", category = InventoryCategory.PANTRY),
            ChecklistItem(name = "Olive Oil", category = InventoryCategory.PANTRY),
            ChecklistItem(name = "Salt", category = InventoryCategory.PANTRY),
            ChecklistItem(name = "Black Pepper", category = InventoryCategory.PANTRY),
            ChecklistItem(name = "Garlic Powder", category = InventoryCategory.PANTRY),
            ChecklistItem(name = "Italian Seasoning", category = InventoryCategory.PANTRY),

            // Protein
            ChecklistItem(name = "Chicken Breast", category = InventoryCategory.MEAT),
            ChecklistItem(name = "Ground Beef", category = InventoryCategory.MEAT),
            ChecklistItem(name = "Eggs", category = InventoryCategory.DAIRY),
            ChecklistItem(name = "Whey Protein", category = InventoryCategory.PANTRY),
            ChecklistItem(name = "Protein Bars", category = InventoryCategory.SNACKS),

            // Dairy
            ChecklistItem(name = "Butter", category = InventoryCategory.DAIRY),
            ChecklistItem(name = "Milk", category = InventoryCategory.DAIRY),

            // Crock Pot Items
            ChecklistItem(name = "Chuck Roast", category = InventoryCategory.MEAT),
            ChecklistItem(name = "Ranch Seasoning", category = InventoryCategory.PANTRY),
            ChecklistItem(name = "Au Jus Packet", category = InventoryCategory.PANTRY),
            ChecklistItem(name = "Pepperoncini Jar", category = InventoryCategory.PANTRY),
            ChecklistItem(name = "Chicken Broth", category = InventoryCategory.PANTRY),

            // Cat Supplies
            ChecklistItem(name = "Cat Food", category = InventoryCategory.PET_SUPPLIES),
            ChecklistItem(name = "Cat Litter", category = InventoryCategory.PET_SUPPLIES),

            // Household
            ChecklistItem(name = "Trash Bags", category = InventoryCategory.PAPER_GOODS),
            ChecklistItem(name = "Paper Towels", category = InventoryCategory.PAPER_GOODS),
            ChecklistItem(name = "Toilet Paper", category = InventoryCategory.PAPER_GOODS)
        )

        private fun getInitialScheduleBlocks(): List<ScheduleBlock> {
            val blocks = mutableListOf<ScheduleBlock>()
            val dailyBlock = Constants.Schedule.DAILY_BLOCK_INDICATOR

            // Morning (applies to all days, dayOfWeek = -1)
            blocks.add(ScheduleBlock(dayOfWeek = dailyBlock, startTime = "08:00", endTime = "08:10", title = "Wake Up + Hydrate", category = TaskCategory.HEALTH, notes = "Drink water, stretch"))
            blocks.add(ScheduleBlock(dayOfWeek = dailyBlock, startTime = "08:10", endTime = "08:20", title = "Cat Care (Morning)", category = TaskCategory.HOME, notes = "Food, water, litter"))
            blocks.add(ScheduleBlock(dayOfWeek = dailyBlock, startTime = "08:20", endTime = "08:35", title = "Breakfast", category = TaskCategory.FOOD, notes = "Eat something quick"))
            blocks.add(ScheduleBlock(dayOfWeek = dailyBlock, startTime = "08:35", endTime = "09:15", title = "Morning Routine", category = TaskCategory.HEALTH, notes = "Shower, meds, get ready"))
            blocks.add(ScheduleBlock(dayOfWeek = dailyBlock, startTime = "09:15", endTime = "10:45", title = "Business Development", category = TaskCategory.BUSINESS, notes = "Leads, follow-ups, quotes"))

            // GYM DAYS (Mon=1, Tue=2, Thu=4, Fri=5)
            blocks.add(ScheduleBlock(dayOfWeek = 1, startTime = "10:45", endTime = "12:15", title = "GYM - Push Day", category = TaskCategory.FITNESS, isGymDay = true, notes = "Chest, shoulders, triceps"))
            blocks.add(ScheduleBlock(dayOfWeek = 2, startTime = "10:45", endTime = "12:15", title = "GYM - Pull Day", category = TaskCategory.FITNESS, isGymDay = true, notes = "Back, biceps, rear delts"))
            blocks.add(ScheduleBlock(dayOfWeek = 4, startTime = "10:45", endTime = "12:15", title = "GYM - Leg Day", category = TaskCategory.FITNESS, isGymDay = true, notes = "Quads, hams, glutes, calves"))
            blocks.add(ScheduleBlock(dayOfWeek = 5, startTime = "10:45", endTime = "12:15", title = "GYM - Full Body", category = TaskCategory.FITNESS, isGymDay = true, notes = "Light compound movements"))

            // REST DAYS (Sun=0, Wed=3, Sat=6)
            // Sunday - Extra morning work
            blocks.add(ScheduleBlock(dayOfWeek = 0, startTime = "10:45", endTime = "12:15", title = "Work Driving", category = TaskCategory.MONEY, isGymDay = false, notes = "Extra morning shift"))

            // Wednesday - GOLF DAY (4 hours)
            blocks.add(ScheduleBlock(dayOfWeek = 3, startTime = "07:00", endTime = "11:00", title = "Golf", category = TaskCategory.GOLF, isGymDay = false, notes = "18 holes - early tee time", requiresTravel = true, travelTimeBefore = 20, locationName = "Golf Course"))

            // Saturday - GOLF DAY (4 hours)
            blocks.add(ScheduleBlock(dayOfWeek = 6, startTime = "07:00", endTime = "11:00", title = "Golf", category = TaskCategory.GOLF, isGymDay = false, notes = "18 holes - morning round", requiresTravel = true, travelTimeBefore = 20, locationName = "Golf Course"))

            // Afternoon (all days)
            blocks.add(ScheduleBlock(dayOfWeek = dailyBlock, startTime = "12:15", endTime = "12:45", title = "Lunch", category = TaskCategory.FOOD, notes = "Refuel and rest"))
            blocks.add(ScheduleBlock(dayOfWeek = dailyBlock, startTime = "12:45", endTime = "17:00", title = "Work Driving", category = TaskCategory.MONEY, notes = "Target: 4+ hours"))
            blocks.add(ScheduleBlock(dayOfWeek = dailyBlock, startTime = "17:00", endTime = "17:30", title = "Break", category = TaskCategory.PERSONAL, notes = "Decompress, snack"))
            blocks.add(ScheduleBlock(dayOfWeek = dailyBlock, startTime = "17:30", endTime = "21:00", title = "Work Driving", category = TaskCategory.MONEY, notes = "Dinner rush - best tips!"))

            // Evening (all days)
            blocks.add(ScheduleBlock(dayOfWeek = dailyBlock, startTime = "21:00", endTime = "21:30", title = "Dinner + Log Earnings", category = TaskCategory.FOOD, notes = "Track today's income"))
            blocks.add(ScheduleBlock(dayOfWeek = dailyBlock, startTime = "21:30", endTime = "21:40", title = "Cat Care (Evening)", category = TaskCategory.HOME, notes = "Food, water, quality time"))
            blocks.add(ScheduleBlock(dayOfWeek = dailyBlock, startTime = "22:05", endTime = "23:30", title = "Free Time", category = TaskCategory.PERSONAL, notes = "Relax, gaming, reading"))
            blocks.add(ScheduleBlock(dayOfWeek = dailyBlock, startTime = "23:30", endTime = "00:00", title = "Bedtime Routine", category = TaskCategory.HEALTH, notes = "Wind down, brush teeth"))

            // Sunday special
            blocks.add(ScheduleBlock(dayOfWeek = 0, startTime = "10:00", endTime = "13:00", title = "Grocery Shopping", category = TaskCategory.FOOD, notes = "Weekly reset day"))

            return blocks
        }

        private fun getInitialQuickWins(): List<QuickWin> = listOf(
            // === HEALTH - Basic Self Care ===
            QuickWin(title = "Fill water bottle", estimatedSeconds = 30, category = TaskCategory.HEALTH),
            QuickWin(title = "Take medication", estimatedSeconds = 30, category = TaskCategory.HEALTH),
            QuickWin(title = "Drink a glass of water", estimatedSeconds = 30, category = TaskCategory.HEALTH),
            QuickWin(title = "Log energy level (1-10)", estimatedSeconds = 15, category = TaskCategory.HEALTH),
            QuickWin(title = "Take 3 deep breaths", estimatedSeconds = 30, category = TaskCategory.HEALTH),
            QuickWin(title = "Stand up and stretch", estimatedSeconds = 45, category = TaskCategory.HEALTH),
            QuickWin(title = "Wash your face", estimatedSeconds = 60, category = TaskCategory.HEALTH),
            QuickWin(title = "Brush your teeth", estimatedSeconds = 120, category = TaskCategory.HEALTH),
            QuickWin(title = "Put on deodorant", estimatedSeconds = 15, category = TaskCategory.HEALTH),
            QuickWin(title = "Take a vitamin", estimatedSeconds = 15, category = TaskCategory.HEALTH),
            QuickWin(title = "Eat a piece of fruit", estimatedSeconds = 60, category = TaskCategory.HEALTH),
            QuickWin(title = "Splash cold water on face", estimatedSeconds = 20, category = TaskCategory.HEALTH),

            // === HOME - House Cleaning (Breaking paralysis) ===
            QuickWin(title = "Make bed", estimatedSeconds = 60, category = TaskCategory.HOME),
            QuickWin(title = "Put 3 things away", estimatedSeconds = 60, category = TaskCategory.HOME),
            QuickWin(title = "Put 5 things away", estimatedSeconds = 90, category = TaskCategory.HOME),
            QuickWin(title = "Wipe one counter", estimatedSeconds = 45, category = TaskCategory.HOME),
            QuickWin(title = "Empty one trash can", estimatedSeconds = 60, category = TaskCategory.HOME),
            QuickWin(title = "Scoop litter box", estimatedSeconds = 90, category = TaskCategory.HOME),
            QuickWin(title = "Refill cat water", estimatedSeconds = 45, category = TaskCategory.HOME),
            QuickWin(title = "Refill cat food", estimatedSeconds = 30, category = TaskCategory.HOME),
            QuickWin(title = "Put dirty clothes in hamper", estimatedSeconds = 60, category = TaskCategory.HOME),
            QuickWin(title = "Pick up trash from floor", estimatedSeconds = 60, category = TaskCategory.HOME),
            QuickWin(title = "Put dishes in sink", estimatedSeconds = 45, category = TaskCategory.HOME),
            QuickWin(title = "Rinse 3 dishes", estimatedSeconds = 90, category = TaskCategory.HOME),
            QuickWin(title = "Wipe bathroom sink", estimatedSeconds = 45, category = TaskCategory.HOME),
            QuickWin(title = "Flush toilet + close lid", estimatedSeconds = 10, category = TaskCategory.HOME),
            QuickWin(title = "Throw away expired food", estimatedSeconds = 60, category = TaskCategory.HOME),
            QuickWin(title = "Take out one bag of trash", estimatedSeconds = 90, category = TaskCategory.HOME),
            QuickWin(title = "Hang up one piece of clothing", estimatedSeconds = 30, category = TaskCategory.HOME),
            QuickWin(title = "Put shoes by the door", estimatedSeconds = 30, category = TaskCategory.HOME),
            QuickWin(title = "Stack papers into one pile", estimatedSeconds = 45, category = TaskCategory.HOME),
            QuickWin(title = "Close cabinet doors", estimatedSeconds = 20, category = TaskCategory.HOME),
            QuickWin(title = "Push in chairs", estimatedSeconds = 15, category = TaskCategory.HOME),
            QuickWin(title = "Pick up 5 items from floor", estimatedSeconds = 60, category = TaskCategory.HOME),
            QuickWin(title = "Throw away 3 pieces of junk mail", estimatedSeconds = 30, category = TaskCategory.HOME),
            QuickWin(title = "Clear one surface", estimatedSeconds = 90, category = TaskCategory.HOME),
            QuickWin(title = "Wipe door handles", estimatedSeconds = 45, category = TaskCategory.HOME),
            QuickWin(title = "Straighten couch cushions", estimatedSeconds = 30, category = TaskCategory.HOME),
            QuickWin(title = "Fold one blanket", estimatedSeconds = 30, category = TaskCategory.HOME),
            QuickWin(title = "Put remotes in one place", estimatedSeconds = 20, category = TaskCategory.HOME),
            QuickWin(title = "Throw away empty bottles/cans", estimatedSeconds = 60, category = TaskCategory.HOME),
            QuickWin(title = "Wipe light switch", estimatedSeconds = 15, category = TaskCategory.HOME),
            QuickWin(title = "Empty one drawer onto bed (start)", estimatedSeconds = 30, category = TaskCategory.HOME),
            QuickWin(title = "Open blinds/curtains", estimatedSeconds = 15, category = TaskCategory.HOME),
            QuickWin(title = "Gather dirty towels", estimatedSeconds = 45, category = TaskCategory.HOME),

            // === MONEY - Financial Quick Actions ===
            QuickWin(title = "Check bank balance", estimatedSeconds = 45, category = TaskCategory.MONEY),
            QuickWin(title = "Check Work app for orders", estimatedSeconds = 30, category = TaskCategory.MONEY),
            QuickWin(title = "Log today's earnings", estimatedSeconds = 30, category = TaskCategory.MONEY),
            QuickWin(title = "Check for due bills", estimatedSeconds = 45, category = TaskCategory.MONEY),
            QuickWin(title = "Round up Spark earnings in app", estimatedSeconds = 60, category = TaskCategory.MONEY),
            QuickWin(title = "Cancel one unused subscription", estimatedSeconds = 90, category = TaskCategory.MONEY),
            QuickWin(title = "Review last 3 transactions", estimatedSeconds = 60, category = TaskCategory.MONEY),
            QuickWin(title = "Move $5 to savings", estimatedSeconds = 45, category = TaskCategory.MONEY),
            QuickWin(title = "Screenshot proof of income", estimatedSeconds = 30, category = TaskCategory.MONEY),
            QuickWin(title = "Check credit card balance", estimatedSeconds = 30, category = TaskCategory.MONEY),
            QuickWin(title = "Pay minimum on one bill", estimatedSeconds = 90, category = TaskCategory.MONEY),
            QuickWin(title = "Add up today's expenses", estimatedSeconds = 60, category = TaskCategory.MONEY),
            QuickWin(title = "Search 'free' in email for deals", estimatedSeconds = 60, category = TaskCategory.MONEY),
            QuickWin(title = "Unsubscribe from one promo email", estimatedSeconds = 30, category = TaskCategory.MONEY),

            // === PERSONAL - Mental/Emotional ===
            QuickWin(title = "Respond to one text", estimatedSeconds = 60, category = TaskCategory.PERSONAL),
            QuickWin(title = "Delete 5 emails", estimatedSeconds = 60, category = TaskCategory.PERSONAL),
            QuickWin(title = "Write one thing you're grateful for", estimatedSeconds = 45, category = TaskCategory.PERSONAL),
            QuickWin(title = "Text someone you love", estimatedSeconds = 60, category = TaskCategory.PERSONAL),
            QuickWin(title = "Unfollow one negative account", estimatedSeconds = 30, category = TaskCategory.PERSONAL),
            QuickWin(title = "Set phone face down for 5 min", estimatedSeconds = 10, category = TaskCategory.PERSONAL),
            QuickWin(title = "Say one nice thing to yourself", estimatedSeconds = 15, category = TaskCategory.PERSONAL),
            QuickWin(title = "Look out window for 30 seconds", estimatedSeconds = 30, category = TaskCategory.PERSONAL),
            QuickWin(title = "Delete 3 apps you don't use", estimatedSeconds = 60, category = TaskCategory.PERSONAL),
            QuickWin(title = "Add one thing to calendar", estimatedSeconds = 45, category = TaskCategory.PERSONAL),
            QuickWin(title = "Write down ONE task for tomorrow", estimatedSeconds = 30, category = TaskCategory.PERSONAL),
            QuickWin(title = "Say 'I'm doing my best' out loud", estimatedSeconds = 10, category = TaskCategory.PERSONAL),
            QuickWin(title = "Name 3 things you can see", estimatedSeconds = 20, category = TaskCategory.PERSONAL),
            QuickWin(title = "Check weather for tomorrow", estimatedSeconds = 20, category = TaskCategory.PERSONAL),

            // === FITNESS - Movement ===
            QuickWin(title = "Do 10 pushups", estimatedSeconds = 45, category = TaskCategory.FITNESS),
            QuickWin(title = "Stretch for 60 seconds", estimatedSeconds = 60, category = TaskCategory.FITNESS),
            QuickWin(title = "Walk to mailbox and back", estimatedSeconds = 90, category = TaskCategory.FITNESS),
            QuickWin(title = "Do 10 squats", estimatedSeconds = 45, category = TaskCategory.FITNESS),
            QuickWin(title = "March in place for 1 min", estimatedSeconds = 60, category = TaskCategory.FITNESS),
            QuickWin(title = "Touch your toes 5 times", estimatedSeconds = 30, category = TaskCategory.FITNESS),
            QuickWin(title = "Do 10 jumping jacks", estimatedSeconds = 30, category = TaskCategory.FITNESS),
            QuickWin(title = "Plank for 20 seconds", estimatedSeconds = 30, category = TaskCategory.FITNESS),
            QuickWin(title = "Shoulder rolls - 10 each way", estimatedSeconds = 30, category = TaskCategory.FITNESS),
            QuickWin(title = "Walk around your home once", estimatedSeconds = 60, category = TaskCategory.FITNESS),
            QuickWin(title = "Step outside for 1 minute", estimatedSeconds = 60, category = TaskCategory.FITNESS),
            QuickWin(title = "Do 5 lunges each leg", estimatedSeconds = 45, category = TaskCategory.FITNESS),

            // === FOOD - Quick Nutrition ===
            QuickWin(title = "Eat something - anything", estimatedSeconds = 60, category = TaskCategory.FOOD),
            QuickWin(title = "Make a sandwich", estimatedSeconds = 120, category = TaskCategory.FOOD),
            QuickWin(title = "Grab a snack from pantry", estimatedSeconds = 30, category = TaskCategory.FOOD),
            QuickWin(title = "Pour a glass of milk/juice", estimatedSeconds = 20, category = TaskCategory.FOOD),
            QuickWin(title = "Check fridge for something quick", estimatedSeconds = 30, category = TaskCategory.FOOD),
            QuickWin(title = "Heat up leftovers", estimatedSeconds = 90, category = TaskCategory.FOOD),
            QuickWin(title = "Eat a handful of nuts", estimatedSeconds = 20, category = TaskCategory.FOOD),
            QuickWin(title = "Make instant oatmeal", estimatedSeconds = 120, category = TaskCategory.FOOD),

            // === BUSINESS - Side Hustle ===
            QuickWin(title = "Message one potential client", estimatedSeconds = 90, category = TaskCategory.BUSINESS),
            QuickWin(title = "Check LinkedIn notifications", estimatedSeconds = 60, category = TaskCategory.BUSINESS),
            QuickWin(title = "Update one line on resume", estimatedSeconds = 60, category = TaskCategory.BUSINESS),
            QuickWin(title = "Search one job board", estimatedSeconds = 90, category = TaskCategory.BUSINESS),
            QuickWin(title = "Read one business article", estimatedSeconds = 120, category = TaskCategory.BUSINESS),
            QuickWin(title = "Follow up with one contact", estimatedSeconds = 90, category = TaskCategory.BUSINESS),
            QuickWin(title = "Write one sentence of bio", estimatedSeconds = 60, category = TaskCategory.BUSINESS)
        )

        private fun getInitialCleaningTasks(): List<CleaningTask> {
            val tasks = mutableListOf<CleaningTask>()
            var sortOrder = 0

            // Monday - Kitchen
            val mondayTasks = listOf(
                "Clear counters - put everything away",
                "Load dishwasher OR wash dishes",
                "Wipe down all countertops",
                "Wipe stovetop and knobs",
                "Wipe microwave inside",
                "Wipe fridge handles and front",
                "Take out kitchen trash",
                "Replace trash bag",
                "Sweep kitchen floor",
                "Spot mop any sticky spots"
            )
            mondayTasks.forEach { task ->
                tasks.add(CleaningTask(dayOfWeek = 1, areaName = "Kitchen", taskDescription = task, estimatedMinutes = 3, sortOrder = sortOrder++))
            }

            // Tuesday - Living + Dining
            sortOrder = 0
            val tuesdayTasks = listOf(
                "Pick up items on floor - put away",
                "Gather dishes/cups - take to kitchen",
                "Fluff couch cushions",
                "Fold blankets on couch",
                "Wipe coffee table",
                "Wipe TV stand",
                "Wipe dining table",
                "Push in dining chairs",
                "Vacuum living room",
                "Vacuum dining room"
            )
            tuesdayTasks.forEach { task ->
                tasks.add(CleaningTask(dayOfWeek = 2, areaName = "Living + Dining", taskDescription = task, estimatedMinutes = 3, sortOrder = sortOrder++))
            }

            // Wednesday - Main Bathroom
            sortOrder = 0
            val wednesdayTasks = listOf(
                "Spray toilet bowl with cleaner, let sit",
                "Spray shower/tub with cleaner, let sit",
                "Wipe mirror with glass cleaner",
                "Wipe sink and faucet",
                "Wipe counter around sink",
                "Scrub toilet bowl with brush",
                "Wipe toilet seat top and bottom",
                "Wipe toilet base and behind",
                "Scrub shower/tub walls",
                "Scrub shower floor",
                "Rinse shower/tub",
                "Empty bathroom trash",
                "Sweep bathroom floor",
                "Mop bathroom floor",
                "Hang fresh towel if needed"
            )
            wednesdayTasks.forEach { task ->
                tasks.add(CleaningTask(dayOfWeek = 3, areaName = "Main Bathroom", taskDescription = task, estimatedMinutes = 2, sortOrder = sortOrder++))
            }

            // Thursday - Bedroom
            sortOrder = 0
            val thursdayTasks = listOf(
                "Strip bed - pillowcases off",
                "Strip bed - top sheet off",
                "Strip bed - fitted sheet off",
                "Put sheets in laundry basket",
                "Put on clean fitted sheet",
                "Put on clean top sheet",
                "Put on clean pillowcases",
                "Make bed - straighten blanket",
                "Pick up clothes from floor",
                "Put dirty clothes in hamper",
                "Put clean clothes away",
                "Wipe nightstand",
                "Wipe dresser top",
                "Vacuum bedroom floor"
            )
            thursdayTasks.forEach { task ->
                tasks.add(CleaningTask(dayOfWeek = 4, areaName = "Bedroom", taskDescription = task, estimatedMinutes = 2, sortOrder = sortOrder++))
            }

            // Friday - Bathroom 2 + Laundry
            sortOrder = 0
            val fridayTasks = listOf(
                "Spray toilet bowl, let sit",
                "Spray shower/tub, let sit",
                "Wipe mirror",
                "Wipe sink and faucet",
                "Wipe counter",
                "Scrub toilet bowl",
                "Wipe toilet seat, base, behind",
                "Scrub shower/tub",
                "Rinse shower/tub",
                "Empty trash",
                "Sweep and mop floor",
                "--- START LAUNDRY ---",
                "Gather all dirty clothes",
                "Sort into lights and darks",
                "Start first load (darks)",
                "Set timer for 45 min"
            )
            fridayTasks.forEach { task ->
                tasks.add(CleaningTask(dayOfWeek = 5, areaName = "Bathroom 2 + Laundry", taskDescription = task, estimatedMinutes = 2, sortOrder = sortOrder++))
            }

            // Saturday - Mudroom + Laundry + Fold
            sortOrder = 0
            val saturdayTasks = listOf(
                "Pick up shoes - line up neatly",
                "Hang up coats/jackets",
                "Wipe mudroom bench/surface",
                "Sweep mudroom floor",
                "Mop mudroom floor",
                "--- LAUNDRY ROOM ---",
                "Wipe top of washer",
                "Wipe top of dryer",
                "Clean out dryer lint trap",
                "Sweep laundry room floor",
                "--- FOLD CLOTHES ---",
                "Fold t-shirts",
                "Fold pants/shorts",
                "Fold underwear/socks",
                "Hang any button-ups",
                "Put all clothes away"
            )
            saturdayTasks.forEach { task ->
                tasks.add(CleaningTask(dayOfWeek = 6, areaName = "Mudroom + Fold", taskDescription = task, estimatedMinutes = 2, sortOrder = sortOrder++))
            }

            return tasks
        }
    }
}
