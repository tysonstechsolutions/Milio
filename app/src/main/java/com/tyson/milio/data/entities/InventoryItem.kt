package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Categories for inventory and shopping items.
 */
@Serializable
enum class InventoryCategory {
    // Food categories
    PRODUCE,
    DAIRY,
    MEAT,
    FROZEN,
    PANTRY,
    BEVERAGES,
    SNACKS,
    CONDIMENTS,

    // Household categories
    CLEANING,
    PAPER_GOODS,
    LAUNDRY,
    PET_SUPPLIES,
    PERSONAL_CARE,
    MEDICINE,

    // Other
    OTHER
}

/**
 * Represents an item in your inventory (fridge, pantry, household).
 * Tracks what you currently have and when it expires or runs low.
 */
@Serializable
@Entity(tableName = "inventory_items")
data class InventoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: InventoryCategory,
    val quantity: Double = 1.0,
    val unit: String = "count",          // count, lbs, oz, gallons, etc.
    val location: String = "Pantry",     // Fridge, Freezer, Pantry, Cabinet, etc.
    val minQuantity: Double = 1.0,       // Alert when below this
    val expirationDate: Long? = null,    // Optional expiration
    val lastRestocked: Long? = null,
    val notes: String? = null,
    val isStaple: Boolean = false        // Always keep stocked
)

/**
 * Represents an item on the shopping list.
 * Can be auto-generated from low inventory or manually added.
 */
@Serializable
@Entity(tableName = "shopping_items")
data class ShoppingItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: InventoryCategory,
    val quantity: Double = 1.0,
    val unit: String = "count",
    val estimatedPrice: Double? = null,
    val store: String? = null,           // Preferred store
    val isPurchased: Boolean = false,
    val addedDate: Long = System.currentTimeMillis(),
    val purchasedDate: Long? = null,
    val linkedInventoryId: Long? = null, // Link to inventory item if restocking
    val isRecurring: Boolean = false,    // Weekly staple
    val notes: String? = null,
    val priority: Int = 0                // 0 = normal, 1 = high, 2 = urgent
)

/**
 * Pre-defined staple items that should always be in inventory.
 * Used to auto-generate shopping list items.
 */
@Serializable
@Entity(tableName = "staple_items")
data class StapleItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: InventoryCategory,
    val defaultQuantity: Double = 1.0,
    val unit: String = "count",
    val preferredStore: String? = null,
    val estimatedPrice: Double? = null,
    val restockFrequency: Int = 7,       // Days between restocks
    val isActive: Boolean = true
)
