package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Represents a scanned/uploaded receipt.
 * Claude extracts the data from the receipt image.
 */
@Serializable
@Entity(tableName = "receipts")
data class Receipt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val imagePath: String,                    // Local path to saved image
    val storeName: String? = null,            // Extracted store name
    val storeAddress: String? = null,         // Extracted address
    val purchaseDate: Long? = null,           // Date of purchase (millis)
    val subtotal: Double? = null,             // Subtotal before tax
    val taxAmount: Double? = null,            // Tax amount
    val totalAmount: Double? = null,          // Total amount paid
    val paymentMethod: String? = null,        // Cash, Card, etc.
    val category: ReceiptCategory = ReceiptCategory.OTHER,
    val itemsJson: String? = null,            // JSON array of line items
    val notes: String? = null,                // User notes
    val isProcessed: Boolean = false,         // Has Claude extracted data?
    val rawExtractedText: String? = null,     // Raw text from Claude
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Categories for receipts to help with budgeting.
 */
@Serializable
enum class ReceiptCategory(val displayName: String) {
    GROCERIES("Groceries"),
    GAS("Gas & Fuel"),
    DINING("Dining Out"),
    HOUSEHOLD("Household"),
    PERSONAL_CARE("Personal Care"),
    ENTERTAINMENT("Entertainment"),
    CLOTHING("Clothing"),
    ELECTRONICS("Electronics"),
    AUTO("Auto & Transport"),
    MEDICAL("Medical & Health"),
    BUSINESS("Business Expense"),
    OTHER("Other");

    companion object {
        fun fromStoreName(storeName: String?): ReceiptCategory {
            if (storeName == null) return OTHER
            val lower = storeName.lowercase()
            return when {
                lower.contains("walmart") || lower.contains("aldi") ||
                lower.contains("kroger") || lower.contains("target") ||
                lower.contains("grocery") || lower.contains("food") -> GROCERIES
                lower.contains("shell") || lower.contains("exxon") ||
                lower.contains("bp") || lower.contains("casey") ||
                lower.contains("gas") || lower.contains("fuel") -> GAS
                lower.contains("mcdonald") || lower.contains("burger") ||
                lower.contains("pizza") || lower.contains("restaurant") ||
                lower.contains("cafe") || lower.contains("diner") -> DINING
                lower.contains("walgreens") || lower.contains("cvs") ||
                lower.contains("pharmacy") -> MEDICAL
                lower.contains("amazon") || lower.contains("best buy") ||
                lower.contains("electronic") -> ELECTRONICS
                lower.contains("autozone") || lower.contains("o'reilly") ||
                lower.contains("advance auto") -> AUTO
                else -> OTHER
            }
        }
    }
}

/**
 * Represents a single line item on a receipt.
 */
@Serializable
data class ReceiptItem(
    val name: String,
    val quantity: Int = 1,
    val unitPrice: Double? = null,
    val totalPrice: Double? = null
)
