package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

// Savings Goal Entity
@Serializable
@Entity(tableName = "savings_goals")
data class SavingsGoal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double = 0.0,
    val targetDate: Long? = null,
    val monthlyContribution: Double = 0.0,
    val priority: Int = 0,
    val isActive: Boolean = true,
    val iconName: String = "savings"  // For UI display
)

@Serializable
@Entity(tableName = "savings_transactions")
data class SavingsTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val amount: Double,
    val date: Long,
    val note: String? = null
)

// Debt Entity
@Serializable
@Entity(tableName = "debts")
data class Debt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val originalAmount: Double,
    val currentBalance: Double,
    val interestRate: Double = 0.0,
    val minimumPayment: Double,
    val dueDay: Int,  // Day of month
    val isActive: Boolean = true
)

@Serializable
@Entity(tableName = "debt_payments")
data class DebtPayment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val debtId: Long,
    val amount: Double,
    val date: Long,
    val note: String? = null
)

// Golf Entities
@Serializable
@Entity(tableName = "golf_rounds")
data class GolfRound(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val courseName: String,
    val cost: Double,
    val score: Int? = null,
    val notes: String? = null
)

@Serializable
@Entity(tableName = "golf_membership")
data class GolfMembership(
    @PrimaryKey val id: Long = 1,  // Single row
    val targetCost: Double = 1200.0,
    val savedAmount: Double = 0.0,
    val targetDate: Long,  // April 1, 2025
    val monthlySavingsTarget: Double = 400.0
)

// Budget Expense Entry
@Serializable
@Entity(tableName = "expense_entries")
data class ExpenseEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: ExpenseCategory,
    val description: String,
    val amount: Double,
    val date: Long,
    val isRecurring: Boolean = false,
    val recurringDay: Int? = null  // Day of month for recurring
)

@Serializable
enum class ExpenseCategory {
    CAR_INSURANCE, PHONE, HEALTH_INSURANCE, RENT, FOOD, GAS, GYM,
    ENTERTAINMENT, DEBT_PAYMENT, SAVINGS, OTHER
}
