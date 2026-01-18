package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class WorkoutType { PUSH, PULL, LEGS, FULL, REST }

@Serializable
enum class MealType { BREAKFAST, LUNCH, SNACK, DINNER }

// Workout Log Entity
@Serializable
@Entity(tableName = "workout_logs")
data class WorkoutLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val workoutType: WorkoutType,
    val duration: Int,  // Minutes
    val exercises: String,  // JSON array of completed exercises
    val notes: String? = null,
    val energyLevel: Int? = null,  // 1-10
    val completed: Boolean = false
)

// Meal Log Entity
@Serializable
@Entity(tableName = "meal_logs")
data class MealLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val mealType: MealType,
    val description: String,
    val calories: Int? = null,
    val protein: Int? = null,
    val photoUri: String? = null,
    val wasMealPrepped: Boolean = false
)

// Weekly Review Entity
@Serializable
@Entity(tableName = "weekly_reviews")
data class WeeklyReview(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val weekStartDate: Long,
    val sparkHoursTotal: Double = 0.0,
    val sparkEarningsTotal: Double = 0.0,
    val tasksCompleted: Int = 0,
    val tasksTotal: Int = 0,
    val workoutsCompleted: Int = 0,
    val businessOutreachCount: Int = 0,
    val whatWorked: String? = null,
    val whatDidntWork: String? = null,
    val nextWeekFocus: String? = null,
    val overallRating: Int? = null  // 1-10
)

// Workout Exercise Template (for reference)
@Serializable
data class ExerciseSet(
    val exerciseName: String,
    val sets: Int,
    val reps: String,  // Can be "8-12" or "10"
    val weight: String? = null,  // Can be "bodyweight" or actual weight
    val notes: String? = null,
    val completed: Boolean = false
)

// Predefined Workouts
object WorkoutTemplates {
    val PUSH_DAY = listOf(
        ExerciseSet("Bench Press", 4, "8-10", notes = "Warm up with bar first"),
        ExerciseSet("Incline Dumbbell Press", 3, "10-12"),
        ExerciseSet("Overhead Press", 3, "8-10"),
        ExerciseSet("Lateral Raises", 3, "12-15"),
        ExerciseSet("Tricep Pushdowns", 3, "12-15"),
        ExerciseSet("Overhead Tricep Extension", 3, "10-12")
    )

    val PULL_DAY = listOf(
        ExerciseSet("Lat Pulldowns", 4, "10-12"),
        ExerciseSet("Seated Cable Rows", 4, "10-12"),
        ExerciseSet("Face Pulls", 3, "15-20"),
        ExerciseSet("Dumbbell Curls", 3, "10-12"),
        ExerciseSet("Hammer Curls", 3, "10-12"),
        ExerciseSet("Rear Delt Flyes", 3, "12-15")
    )

    val LEG_DAY = listOf(
        ExerciseSet("Squats", 4, "8-10", notes = "Go to parallel or below"),
        ExerciseSet("Romanian Deadlifts", 3, "10-12"),
        ExerciseSet("Leg Press", 3, "12-15"),
        ExerciseSet("Leg Curls", 3, "12-15"),
        ExerciseSet("Leg Extensions", 3, "12-15"),
        ExerciseSet("Calf Raises", 4, "15-20")
    )

    val FULL_BODY = listOf(
        ExerciseSet("Deadlifts", 3, "5-8", notes = "Focus on form"),
        ExerciseSet("Bench Press", 3, "8-10"),
        ExerciseSet("Rows", 3, "10-12"),
        ExerciseSet("Overhead Press", 3, "8-10"),
        ExerciseSet("Lunges", 3, "10 each leg"),
        ExerciseSet("Plank", 3, "60 seconds", weight = "bodyweight")
    )

    fun getWorkoutForType(type: WorkoutType): List<ExerciseSet> {
        return when (type) {
            WorkoutType.PUSH -> PUSH_DAY
            WorkoutType.PULL -> PULL_DAY
            WorkoutType.LEGS -> LEG_DAY
            WorkoutType.FULL -> FULL_BODY
            WorkoutType.REST -> emptyList()
        }
    }
}
