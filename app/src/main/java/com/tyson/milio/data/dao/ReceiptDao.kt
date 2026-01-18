package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.Receipt
import com.tyson.milio.data.entities.ReceiptCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface ReceiptDao {

    // ==================== INSERT ====================

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(receipt: Receipt): Long

    // ==================== UPDATE ====================

    @Update
    suspend fun updateReceipt(receipt: Receipt)

    @Query("UPDATE receipts SET isProcessed = :isProcessed, storeName = :storeName, storeAddress = :address, purchaseDate = :purchaseDate, subtotal = :subtotal, taxAmount = :tax, totalAmount = :total, paymentMethod = :paymentMethod, category = :category, itemsJson = :itemsJson, rawExtractedText = :rawText, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateExtractedData(
        id: Long,
        isProcessed: Boolean,
        storeName: String?,
        address: String?,
        purchaseDate: Long?,
        subtotal: Double?,
        tax: Double?,
        total: Double?,
        paymentMethod: String?,
        category: ReceiptCategory,
        itemsJson: String?,
        rawText: String?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE receipts SET notes = :notes, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateNotes(id: Long, notes: String?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE receipts SET category = :category, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateCategory(id: Long, category: ReceiptCategory, updatedAt: Long = System.currentTimeMillis())

    // ==================== DELETE ====================

    @Delete
    suspend fun deleteReceipt(receipt: Receipt)

    @Query("DELETE FROM receipts WHERE id = :id")
    suspend fun deleteById(id: Long)

    // ==================== QUERIES ====================

    @Query("SELECT * FROM receipts ORDER BY createdAt DESC")
    fun getAllReceipts(): Flow<List<Receipt>>

    @Query("SELECT * FROM receipts WHERE id = :id")
    suspend fun getReceiptById(id: Long): Receipt?

    @Query("SELECT * FROM receipts WHERE id = :id")
    fun getReceiptByIdFlow(id: Long): Flow<Receipt?>

    @Query("SELECT * FROM receipts WHERE isProcessed = 0 ORDER BY createdAt ASC")
    fun getUnprocessedReceipts(): Flow<List<Receipt>>

    @Query("SELECT * FROM receipts WHERE category = :category ORDER BY createdAt DESC")
    fun getReceiptsByCategory(category: ReceiptCategory): Flow<List<Receipt>>

    @Query("SELECT * FROM receipts WHERE purchaseDate BETWEEN :startDate AND :endDate ORDER BY purchaseDate DESC")
    fun getReceiptsByDateRange(startDate: Long, endDate: Long): Flow<List<Receipt>>

    @Query("SELECT * FROM receipts WHERE storeName LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    fun searchReceipts(query: String): Flow<List<Receipt>>

    // ==================== AGGREGATIONS ====================

    @Query("SELECT SUM(totalAmount) FROM receipts WHERE purchaseDate BETWEEN :startDate AND :endDate")
    fun getTotalSpendingInRange(startDate: Long, endDate: Long): Flow<Double?>

    @Query("SELECT SUM(totalAmount) FROM receipts WHERE category = :category AND purchaseDate BETWEEN :startDate AND :endDate")
    fun getSpendingByCategoryInRange(category: ReceiptCategory, startDate: Long, endDate: Long): Flow<Double?>

    @Query("SELECT COUNT(*) FROM receipts")
    fun getReceiptCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM receipts WHERE isProcessed = 0")
    fun getUnprocessedCount(): Flow<Int>

    // Monthly spending by category
    @Query("""
        SELECT category, SUM(totalAmount) as total
        FROM receipts
        WHERE purchaseDate BETWEEN :startDate AND :endDate
        GROUP BY category
    """)
    fun getSpendingByCategory(startDate: Long, endDate: Long): Flow<List<CategorySpending>>
}

data class CategorySpending(
    val category: ReceiptCategory,
    val total: Double
)
