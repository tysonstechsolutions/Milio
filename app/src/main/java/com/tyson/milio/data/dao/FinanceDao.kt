package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: SavingsGoal): Long

    @Update
    suspend fun updateGoal(goal: SavingsGoal)

    @Delete
    suspend fun deleteGoal(goal: SavingsGoal)

    @Query("SELECT * FROM savings_goals WHERE isActive = 1 ORDER BY priority")
    fun getActiveGoals(): Flow<List<SavingsGoal>>

    @Query("SELECT * FROM savings_goals ORDER BY priority")
    fun getAllGoals(): Flow<List<SavingsGoal>>

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun getGoalById(id: Long): SavingsGoal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: SavingsTransaction): Long

    @Query("SELECT * FROM savings_transactions WHERE goalId = :goalId ORDER BY date DESC")
    fun getTransactionsForGoal(goalId: Long): Flow<List<SavingsTransaction>>

    @Query("UPDATE savings_goals SET currentAmount = currentAmount + :amount WHERE id = :goalId")
    suspend fun addToGoal(goalId: Long, amount: Double)

    @Query("SELECT SUM(currentAmount) FROM savings_goals WHERE isActive = 1")
    suspend fun getTotalSavings(): Double?
}

@Dao
interface DebtDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(debt: Debt): Long

    @Update
    suspend fun updateDebt(debt: Debt)

    @Delete
    suspend fun deleteDebt(debt: Debt)

    @Query("SELECT * FROM debts WHERE isActive = 1 ORDER BY currentBalance ASC")
    fun getActiveDebts(): Flow<List<Debt>>

    @Query("SELECT * FROM debts ORDER BY currentBalance ASC")
    fun getAllDebts(): Flow<List<Debt>>

    @Query("SELECT * FROM debts WHERE id = :id")
    suspend fun getDebtById(id: Long): Debt?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: DebtPayment): Long

    @Query("SELECT * FROM debt_payments WHERE debtId = :debtId ORDER BY date DESC")
    fun getPaymentsForDebt(debtId: Long): Flow<List<DebtPayment>>

    @Query("UPDATE debts SET currentBalance = currentBalance - :amount WHERE id = :debtId")
    suspend fun makePayment(debtId: Long, amount: Double)

    @Query("SELECT SUM(currentBalance) FROM debts WHERE isActive = 1")
    suspend fun getTotalDebt(): Double?

    @Query("SELECT SUM(originalAmount) - SUM(currentBalance) FROM debts")
    suspend fun getTotalPaidOff(): Double?
}

@Dao
interface GolfDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRound(round: GolfRound): Long

    @Update
    suspend fun updateRound(round: GolfRound)

    @Delete
    suspend fun deleteRound(round: GolfRound)

    @Query("SELECT * FROM golf_rounds ORDER BY date DESC")
    fun getAllRounds(): Flow<List<GolfRound>>

    @Query("SELECT * FROM golf_rounds WHERE date >= :startDate ORDER BY date DESC")
    fun getRoundsAfterDate(startDate: Long): Flow<List<GolfRound>>

    @Query("SELECT COUNT(*) FROM golf_rounds")
    suspend fun getTotalRoundsPlayed(): Int

    @Query("SELECT SUM(cost) FROM golf_rounds")
    suspend fun getTotalSpentOnGolf(): Double?

    @Query("SELECT AVG(score) FROM golf_rounds WHERE score IS NOT NULL")
    suspend fun getAverageScore(): Double?

    // Golf Membership
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembership(membership: GolfMembership)

    @Query("SELECT * FROM golf_membership WHERE id = 1")
    suspend fun getMembership(): GolfMembership?

    @Query("UPDATE golf_membership SET savedAmount = savedAmount + :amount WHERE id = 1")
    suspend fun addToMembershipSavings(amount: Double)
}

@Dao
interface ExpenseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntry): Long

    @Update
    suspend fun update(expense: ExpenseEntry)

    @Delete
    suspend fun delete(expense: ExpenseEntry)

    @Query("SELECT * FROM expense_entries WHERE date >= :startDate AND date <= :endDate ORDER BY date DESC")
    fun getExpensesBetweenDates(startDate: Long, endDate: Long): Flow<List<ExpenseEntry>>

    @Query("SELECT * FROM expense_entries WHERE isRecurring = 1 ORDER BY category")
    fun getRecurringExpenses(): Flow<List<ExpenseEntry>>

    @Query("SELECT category, SUM(amount) as total FROM expense_entries WHERE date >= :startDate AND date <= :endDate GROUP BY category")
    suspend fun getExpensesByCategory(startDate: Long, endDate: Long): List<CategoryTotal>

    @Query("SELECT SUM(amount) FROM expense_entries WHERE date >= :startDate AND date <= :endDate")
    suspend fun getTotalExpenses(startDate: Long, endDate: Long): Double?
}

data class CategoryTotal(
    val category: ExpenseCategory,
    val total: Double
)
