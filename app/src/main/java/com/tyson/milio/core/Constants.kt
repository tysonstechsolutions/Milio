package com.tyson.milio.core

/**
 * Application-wide constants for Milio.
 * Centralizes configuration values that were previously hardcoded.
 */
object Constants {

    // Work Configuration
    object Work {
        const val HOURLY_RATE = 25.0  // Dollars per hour
        const val TARGET_DAILY_HOURS = 8.0
    }

    // Medication Configuration
    object Medication {
        const val DEFAULT_REMINDER_TIME = "08:30"
        const val DEFAULT_PILL_CYCLE_DAYS = 25
        const val DEFAULT_REFILL_DAY = 0  // Sunday
    }

    // Schedule Configuration
    object Schedule {
        const val TIME_UPDATE_INTERVAL_MS = 60_000L  // 1 minute
        const val DAILY_BLOCK_INDICATOR = -1  // dayOfWeek value for "all days"
    }

    // Gym Days (0 = Sunday, 1 = Monday, etc.)
    object GymDays {
        val GYM_DAYS = setOf(1, 2, 4, 5)  // Mon, Tue, Thu, Fri
        val REST_DAYS = setOf(0, 3, 6)     // Sun, Wed, Sat
    }

    // Golf Days (0 = Sunday, 1 = Monday, etc.)
    object GolfDays {
        val GOLF_DAYS = setOf(3, 6)  // Wed, Sat (4 hours per day, 7am-11am)
    }

    // Energy/Mood Tracking
    object EnergyTracking {
        const val MIN_LEVEL = 1
        const val MAX_LEVEL = 10
        const val RECENT_LOGS_LIMIT = 30
    }

    // Database
    object Database {
        const val NAME = "milio_database"
        const val VERSION = 13  // Schema update
    }

    // Reading Goals
    object Reading {
        const val DEFAULT_DAILY_PAGES = 20
        const val DEFAULT_DAILY_MINUTES = 30
        const val DEFAULT_YEARLY_BOOKS = 12
    }

    // Weather Configuration
    object Weather {
        const val CACHE_DURATION_HOURS = 6
        val OUTDOOR_ACTIVITIES = listOf("Golf", "Walk", "Run", "Bike", "Hike", "Park", "Outdoor")
        const val RAIN_THRESHOLD_PERCENT = 40  // Cancel if precipitation chance > 40%
        const val WIND_THRESHOLD_MPH = 20.0    // Warn if wind > 20mph
    }

    // Task Verification
    object Verification {
        const val LOCATION_ACCURACY_METERS = 100.0
        const val PHOTO_EXPIRY_DAYS = 30
    }

    // ADHD Support Configuration
    object ADHD {
        const val BODY_DOUBLE_CHECK_IN_INTERVAL = 5  // minutes
        const val TIME_WARNING_15_MIN = 15
        const val TIME_WARNING_5_MIN = 5
        const val TIME_WARNING_1_MIN = 1
        const val HYPERFOCUS_ALERT_THRESHOLD = 120  // minutes
    }

    // Finance Configuration
    object Finance {
        const val GOLF_MEMBERSHIP_COST = 1200.0
        const val MONTHLY_INCOME_TARGET = 2500.0
        const val DEBT_MONTHLY_PAYMENT = 285.0
        const val GOLF_SAVINGS_MONTHLY = 400.0
    }

    // User Profile (Tyson)
    object UserProfile {
        const val NAME = "Tyson"
        const val CITY = "Mount Vernon"
        const val STATE = "Illinois"
        const val GOAL_SAVINGS = 100000.0
        const val CURRENT_DEBT = 28900.0  // Credit Cards $900 + Collections $3k + Parents $5k + Truck $20k
        const val MONTHLY_INCOME = 3200.0  // After tax reserve
        const val MONTHLY_EXPENSES = 2546.0  // Fixed expenses
        const val MONTHLY_SURPLUS = 654.0  // Available for debt/savings
    }

    // Habit Names for Streaks
    object Habits {
        const val MEDICATION = "medication"
        const val WORKOUT = "workout"
        const val WORK_DRIVING = "work_driving"
        const val MORNING_ROUTINE = "morning_routine"
        const val BEDTIME = "bedtime"
    }

    // Default Inventory Locations
    object InventoryLocations {
        const val FRIDGE = "Fridge"
        const val FREEZER = "Freezer"
        const val PANTRY = "Pantry"
        const val CABINET = "Cabinet"
        const val BATHROOM = "Bathroom"
        const val LAUNDRY = "Laundry Room"
        const val GARAGE = "Garage"
    }

    // Common Stores
    object Stores {
        const val WALMART = "Walmart"
        const val TARGET = "Target"
        const val ALDI = "Aldi"
        const val KROGER = "Kroger"
        const val AMAZON = "Amazon"
        const val DOLLAR_GENERAL = "Dollar General"
    }
}
