package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(workout: WorkoutLog): Long

    @Update
    suspend fun update(workout: WorkoutLog)

    @Delete
    suspend fun delete(workout: WorkoutLog)

    @Query("SELECT * FROM workout_logs ORDER BY date DESC")
    fun getAllWorkouts(): Flow<List<WorkoutLog>>

    @Query("SELECT * FROM workout_logs WHERE date >= :startDate ORDER BY date DESC")
    fun getWorkoutsAfterDate(startDate: Long): Flow<List<WorkoutLog>>

    @Query("SELECT * FROM workout_logs WHERE date = :date LIMIT 1")
    suspend fun getWorkoutForDate(date: Long): WorkoutLog?

    @Query("SELECT COUNT(*) FROM workout_logs WHERE completed = 1")
    suspend fun getTotalCompletedWorkouts(): Int

    @Query("SELECT COUNT(*) FROM workout_logs WHERE completed = 1 AND date >= :startDate")
    suspend fun getCompletedWorkoutsAfterDate(startDate: Long): Int

    @Query("SELECT * FROM workout_logs WHERE completed = 1 ORDER BY date DESC LIMIT 1")
    suspend fun getLastCompletedWorkout(): WorkoutLog?

    @Query("SELECT workoutType, COUNT(*) as count FROM workout_logs WHERE completed = 1 GROUP BY workoutType")
    suspend fun getWorkoutTypeBreakdown(): List<WorkoutTypeCount>
}

data class WorkoutTypeCount(
    val workoutType: WorkoutType,
    val count: Int
)

@Dao
interface MealDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(meal: MealLog): Long

    @Update
    suspend fun update(meal: MealLog)

    @Delete
    suspend fun delete(meal: MealLog)

    @Query("SELECT * FROM meal_logs ORDER BY date DESC")
    fun getAllMeals(): Flow<List<MealLog>>

    @Query("SELECT * FROM meal_logs WHERE date >= :startDate AND date <= :endDate ORDER BY date, mealType")
    fun getMealsBetweenDates(startDate: Long, endDate: Long): Flow<List<MealLog>>

    @Query("SELECT * FROM meal_logs WHERE date = :date ORDER BY mealType")
    fun getMealsForDate(date: Long): Flow<List<MealLog>>

    @Query("SELECT SUM(calories) FROM meal_logs WHERE date = :date")
    suspend fun getTotalCaloriesForDate(date: Long): Int?

    @Query("SELECT SUM(protein) FROM meal_logs WHERE date = :date")
    suspend fun getTotalProteinForDate(date: Long): Int?

    @Query("SELECT COUNT(*) FROM meal_logs WHERE wasMealPrepped = 1 AND date >= :startDate")
    suspend fun getMealPrepCountAfterDate(startDate: Long): Int
}

@Dao
interface WeeklyReviewDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(review: WeeklyReview): Long

    @Update
    suspend fun update(review: WeeklyReview)

    @Query("SELECT * FROM weekly_reviews ORDER BY weekStartDate DESC")
    fun getAllReviews(): Flow<List<WeeklyReview>>

    @Query("SELECT * FROM weekly_reviews WHERE weekStartDate = :weekStart")
    suspend fun getReviewForWeek(weekStart: Long): WeeklyReview?

    @Query("SELECT * FROM weekly_reviews ORDER BY weekStartDate DESC LIMIT 1")
    suspend fun getLatestReview(): WeeklyReview?

    @Query("SELECT AVG(overallRating) FROM weekly_reviews WHERE overallRating IS NOT NULL")
    suspend fun getAverageWeeklyRating(): Double?

    @Query("SELECT AVG(sparkEarningsTotal) FROM weekly_reviews")
    suspend fun getAverageWeeklyEarnings(): Double?
}
