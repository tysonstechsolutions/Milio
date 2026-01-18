package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BankingDao {
    // ==================== BILLS ====================

    @Query("SELECT * FROM bills WHERE isActive = 1 ORDER BY dueDay")
    fun getActiveBills(): Flow<List<Bill>>

    @Query("SELECT * FROM bills ORDER BY dueDay")
    fun getAllBills(): Flow<List<Bill>>

    @Query("SELECT * FROM bills WHERE id = :id")
    suspend fun getBillById(id: Long): Bill?

    @Query("SELECT * FROM bills WHERE dueDay = :day AND isActive = 1")
    suspend fun getBillsDueOn(day: Int): List<Bill>

    @Query("SELECT * FROM bills WHERE dueDay BETWEEN :startDay AND :endDay AND isActive = 1")
    suspend fun getBillsDueBetween(startDay: Int, endDay: Int): List<Bill>

    @Query("SELECT SUM(amount) FROM bills WHERE isActive = 1")
    fun getTotalMonthlyBills(): Flow<Double?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: Bill): Long

    @Update
    suspend fun updateBill(bill: Bill)

    @Delete
    suspend fun deleteBill(bill: Bill)

    @Query("UPDATE bills SET lastPaidDate = :date, lastPaidAmount = :amount WHERE id = :billId")
    suspend fun markBillPaid(billId: Long, date: Long, amount: Double)

    // ==================== BILL PAYMENTS ====================

    @Query("SELECT * FROM bill_payments WHERE billId = :billId ORDER BY paidDate DESC")
    fun getPaymentsForBill(billId: Long): Flow<List<BillPayment>>

    @Query("SELECT * FROM bill_payments ORDER BY paidDate DESC LIMIT :limit")
    fun getRecentPayments(limit: Int = 50): Flow<List<BillPayment>>

    @Query("SELECT * FROM bill_payments WHERE paidDate >= :startDate AND paidDate <= :endDate")
    fun getPaymentsBetween(startDate: Long, endDate: Long): Flow<List<BillPayment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: BillPayment): Long

    @Update
    suspend fun updatePayment(payment: BillPayment)

    // ==================== MONEY BUCKETS ====================

    @Query("SELECT * FROM money_buckets WHERE isActive = 1 ORDER BY priority DESC")
    fun getActiveBuckets(): Flow<List<MoneyBucket>>

    @Query("SELECT * FROM money_buckets ORDER BY priority DESC")
    fun getAllBuckets(): Flow<List<MoneyBucket>>

    @Query("SELECT * FROM money_buckets WHERE id = :id")
    suspend fun getBucketById(id: Long): MoneyBucket?

    @Query("SELECT SUM(currentAmount) FROM money_buckets WHERE isActive = 1")
    fun getTotalBucketBalance(): Flow<Double?>

    @Query("SELECT SUM(monthlyAllocation) FROM money_buckets WHERE isActive = 1")
    fun getTotalMonthlyAllocations(): Flow<Double?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBucket(bucket: MoneyBucket): Long

    @Update
    suspend fun updateBucket(bucket: MoneyBucket)

    @Delete
    suspend fun deleteBucket(bucket: MoneyBucket)

    @Query("UPDATE money_buckets SET currentAmount = currentAmount + :amount WHERE id = :bucketId")
    suspend fun addToBucket(bucketId: Long, amount: Double)

    @Query("UPDATE money_buckets SET currentAmount = currentAmount - :amount WHERE id = :bucketId")
    suspend fun withdrawFromBucket(bucketId: Long, amount: Double)

    @Query("UPDATE money_buckets SET targetAmount = :target WHERE id = :bucketId")
    suspend fun updateBucketTarget(bucketId: Long, target: Double)

    // ==================== MONEY TRANSFERS ====================

    @Query("SELECT * FROM money_transfers ORDER BY date DESC LIMIT :limit")
    fun getRecentTransfers(limit: Int = 50): Flow<List<MoneyTransfer>>

    @Query("SELECT * FROM money_transfers WHERE date >= :startDate AND date <= :endDate")
    fun getTransfersBetween(startDate: Long, endDate: Long): Flow<List<MoneyTransfer>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransfer(transfer: MoneyTransfer): Long

    // ==================== BANK ACCOUNTS ====================

    @Query("SELECT * FROM bank_accounts ORDER BY isPrimary DESC")
    fun getAllAccounts(): Flow<List<BankAccount>>

    @Query("SELECT * FROM bank_accounts WHERE isPrimary = 1 LIMIT 1")
    suspend fun getPrimaryAccount(): BankAccount?

    @Query("SELECT * FROM bank_accounts WHERE accountId = :accountId")
    suspend fun getAccountById(accountId: String): BankAccount?

    @Query("SELECT SUM(availableBalance) FROM bank_accounts")
    fun getTotalBalance(): Flow<Double?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: BankAccount)

    @Update
    suspend fun updateAccount(account: BankAccount)

    @Delete
    suspend fun deleteAccount(account: BankAccount)

    @Query("UPDATE bank_accounts SET currentBalance = :balance, availableBalance = :available, lastUpdated = :updated WHERE accountId = :accountId")
    suspend fun updateAccountBalance(accountId: String, balance: Double, available: Double, updated: Long)

    // ==================== PLAID CONNECTIONS ====================

    @Query("SELECT * FROM plaid_connections WHERE isActive = 1")
    fun getActiveConnections(): Flow<List<PlaidConnection>>

    @Query("SELECT * FROM plaid_connections WHERE itemId = :itemId")
    suspend fun getConnectionById(itemId: String): PlaidConnection?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConnection(connection: PlaidConnection)

    @Update
    suspend fun updateConnection(connection: PlaidConnection)

    @Query("UPDATE plaid_connections SET isActive = 0 WHERE itemId = :itemId")
    suspend fun deactivateConnection(itemId: String)

    @Query("UPDATE plaid_connections SET errorCode = :code, errorMessage = :message WHERE itemId = :itemId")
    suspend fun setConnectionError(itemId: String, code: String, message: String)
}
