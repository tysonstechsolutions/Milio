package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Represents a recurring bill that needs to be paid.
 * Milio will automatically pay these on the due date.
 */
@Serializable
@Entity(tableName = "bills")
data class Bill(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                          // "Phone Bill", "Rent", "Power"
    val amount: Double,                        // Monthly amount
    val dueDay: Int,                           // Day of month (1-31)
    val category: BillCategory,
    val payeeId: String? = null,               // For auto-pay integration
    val accountNumber: String? = null,         // Account/reference number
    val isAutoPay: Boolean = true,             // Auto-pay enabled
    val isActive: Boolean = true,
    val lastPaidDate: Long? = null,
    val lastPaidAmount: Double? = null,
    val notes: String? = null
)

@Serializable
enum class BillCategory {
    RENT,
    UTILITIES,      // Power, water, gas
    PHONE,
    INSURANCE,      // Car, business, health
    SUBSCRIPTIONS,  // Streaming, apps
    DEBT,           // Credit cards, loans
    OTHER
}

/**
 * Record of a bill payment (auto or manual).
 */
@Serializable
@Entity(tableName = "bill_payments")
data class BillPayment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billId: Long,
    val amount: Double,
    val paidDate: Long,
    val wasAutoPay: Boolean = true,
    val confirmationNumber: String? = null,
    val status: PaymentStatus = PaymentStatus.COMPLETED,
    val notes: String? = null
)

@Serializable
enum class PaymentStatus {
    PENDING,
    COMPLETED,
    FAILED,
    CANCELLED
}

/**
 * Money bucket for automatic savings/allocation.
 * When income hits, money gets distributed to these buckets.
 */
@Serializable
@Entity(tableName = "money_buckets")
data class MoneyBucket(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                          // "RV Fund", "Golf Membership", "Emergency"
    val targetAmount: Double,                  // Goal amount
    val currentAmount: Double = 0.0,           // Current balance
    val monthlyAllocation: Double = 0.0,       // Auto-transfer this much monthly
    val allocationPercentage: Double? = null,  // OR this % of income
    val priority: Int = 0,                     // Higher = gets funded first
    val iconName: String = "savings",
    val color: String = "#4CAF50",             // Hex color for UI
    val isActive: Boolean = true,
    val targetDate: Long? = null,              // Optional deadline
    val notes: String? = null
)

/**
 * Record of money moving between accounts/buckets.
 */
@Serializable
@Entity(tableName = "money_transfers")
data class MoneyTransfer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromAccount: String,                   // "Checking", "Savings", bucket name
    val toAccount: String,
    val amount: Double,
    val date: Long,
    val wasAutomatic: Boolean = true,
    val reason: String? = null,                // "Monthly bucket allocation", "Bill payment"
    val status: PaymentStatus = PaymentStatus.COMPLETED
)

/**
 * Connected bank account via Plaid.
 */
@Serializable
@Entity(tableName = "bank_accounts")
data class BankAccount(
    @PrimaryKey val accountId: String,         // Plaid account ID
    val institutionName: String,               // "Walmart ONE", "Chase"
    val accountName: String,                   // "Checking", "Savings"
    val accountType: String,                   // checking, savings, credit
    val currentBalance: Double = 0.0,
    val availableBalance: Double = 0.0,
    val lastUpdated: Long = System.currentTimeMillis(),
    val isPrimary: Boolean = false,            // Main account for spending
    val accessToken: String? = null            // Encrypted Plaid access token
)

/**
 * Plaid link session info.
 */
@Serializable
@Entity(tableName = "plaid_connections")
data class PlaidConnection(
    @PrimaryKey val itemId: String,            // Plaid item ID
    val institutionId: String,
    val institutionName: String,
    val accessToken: String,                   // Encrypted
    val lastUpdated: Long = System.currentTimeMillis(),
    val isActive: Boolean = true,
    val errorCode: String? = null,
    val errorMessage: String? = null
)
