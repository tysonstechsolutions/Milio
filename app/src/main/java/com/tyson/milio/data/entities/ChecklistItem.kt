package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * A simple checklist item for tracking what you need vs what you have.
 * - Checked (isInStock = true) = You have this item
 * - Unchecked (isInStock = false) = You need to buy this item
 *
 * Now with prices for budgeting and totals!
 */
@Serializable
@Entity(tableName = "checklist_items")
data class ChecklistItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: InventoryCategory = InventoryCategory.OTHER,
    val isInStock: Boolean = false,  // true = have it, false = need to buy
    val price: Double? = null,       // estimated price per item
    val quantity: Int = 1,           // how many to buy
    val store: String? = null,       // preferred store (Walmart, Aldi, etc)
    val notes: String? = null
) {
    /** Total cost for this item (price * quantity) */
    val totalCost: Double
        get() = (price ?: 0.0) * quantity
}
