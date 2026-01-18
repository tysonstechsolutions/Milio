package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.ChecklistItem
import com.tyson.milio.data.entities.InventoryCategory
import com.tyson.milio.data.entities.InventoryItem
import com.tyson.milio.data.entities.ShoppingItem
import com.tyson.milio.data.entities.StapleItem
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryDao {
    // ==================== INVENTORY ITEMS ====================

    @Query("SELECT * FROM inventory_items ORDER BY category, name")
    fun getAllInventory(): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE location = :location ORDER BY category, name")
    fun getInventoryByLocation(location: String): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE category = :category ORDER BY name")
    fun getInventoryByCategory(category: InventoryCategory): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE quantity < minQuantity ORDER BY category, name")
    fun getLowStockItems(): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE expirationDate IS NOT NULL AND expirationDate < :date ORDER BY expirationDate")
    fun getExpiringSoon(date: Long): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE isStaple = 1 ORDER BY category, name")
    fun getStapleItems(): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE id = :id")
    suspend fun getInventoryById(id: Long): InventoryItem?

    @Query("SELECT * FROM inventory_items WHERE name LIKE '%' || :query || '%' ORDER BY name")
    fun searchInventory(query: String): Flow<List<InventoryItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventory(item: InventoryItem): Long

    @Update
    suspend fun updateInventory(item: InventoryItem)

    @Delete
    suspend fun deleteInventory(item: InventoryItem)

    @Query("UPDATE inventory_items SET quantity = quantity - :amount WHERE id = :id")
    suspend fun decrementQuantity(id: Long, amount: Double)

    @Query("UPDATE inventory_items SET quantity = :quantity, lastRestocked = :date WHERE id = :id")
    suspend fun restockItem(id: Long, quantity: Double, date: Long)

    // ==================== SHOPPING ITEMS ====================

    @Query("SELECT * FROM shopping_items WHERE isPurchased = 0 ORDER BY priority DESC, category, name")
    fun getActiveShoppingList(): Flow<List<ShoppingItem>>

    @Query("SELECT * FROM shopping_items ORDER BY isPurchased, priority DESC, category, name")
    fun getAllShoppingItems(): Flow<List<ShoppingItem>>

    @Query("SELECT * FROM shopping_items WHERE category = :category AND isPurchased = 0 ORDER BY priority DESC, name")
    fun getShoppingByCategory(category: InventoryCategory): Flow<List<ShoppingItem>>

    @Query("SELECT * FROM shopping_items WHERE store = :store AND isPurchased = 0 ORDER BY category, name")
    fun getShoppingByStore(store: String): Flow<List<ShoppingItem>>

    @Query("SELECT * FROM shopping_items WHERE isPurchased = 1 ORDER BY purchasedDate DESC LIMIT :limit")
    fun getRecentPurchases(limit: Int = 50): Flow<List<ShoppingItem>>

    @Query("SELECT * FROM shopping_items WHERE id = :id")
    suspend fun getShoppingItemById(id: Long): ShoppingItem?

    @Query("SELECT SUM(estimatedPrice * quantity) FROM shopping_items WHERE isPurchased = 0")
    fun getEstimatedTotal(): Flow<Double?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShoppingItem(item: ShoppingItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShoppingItems(items: List<ShoppingItem>)

    @Update
    suspend fun updateShoppingItem(item: ShoppingItem)

    @Delete
    suspend fun deleteShoppingItem(item: ShoppingItem)

    @Query("UPDATE shopping_items SET isPurchased = 1, purchasedDate = :date WHERE id = :id")
    suspend fun markAsPurchased(id: Long, date: Long = System.currentTimeMillis())

    @Query("DELETE FROM shopping_items WHERE isPurchased = 1")
    suspend fun clearPurchasedItems()

    @Query("DELETE FROM shopping_items WHERE isPurchased = 0")
    suspend fun clearShoppingList()

    // ==================== STAPLE ITEMS ====================

    @Query("SELECT * FROM staple_items WHERE isActive = 1 ORDER BY category, name")
    fun getActiveStaples(): Flow<List<StapleItem>>

    @Query("SELECT * FROM staple_items ORDER BY category, name")
    fun getAllStaples(): Flow<List<StapleItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaple(item: StapleItem): Long

    @Update
    suspend fun updateStaple(item: StapleItem)

    @Delete
    suspend fun deleteStaple(item: StapleItem)

    // ==================== ANALYTICS ====================

    @Query("SELECT COUNT(*) FROM inventory_items")
    fun getInventoryCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM shopping_items WHERE isPurchased = 0")
    fun getShoppingListCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM inventory_items WHERE quantity < minQuantity")
    fun getLowStockCount(): Flow<Int>

    @Query("SELECT DISTINCT location FROM inventory_items ORDER BY location")
    fun getLocations(): Flow<List<String>>

    @Query("SELECT DISTINCT store FROM shopping_items WHERE store IS NOT NULL ORDER BY store")
    fun getStores(): Flow<List<String>>

    // ==================== CHECKLIST ITEMS ====================

    @Query("SELECT * FROM checklist_items ORDER BY isInStock ASC, category, name")
    fun getAllChecklistItems(): Flow<List<ChecklistItem>>

    @Query("SELECT * FROM checklist_items WHERE isInStock = 0 ORDER BY category, name")
    fun getShoppingList(): Flow<List<ChecklistItem>>

    @Query("SELECT * FROM checklist_items WHERE isInStock = 1 ORDER BY category, name")
    fun getInStockItems(): Flow<List<ChecklistItem>>

    @Query("SELECT * FROM checklist_items WHERE category = :category ORDER BY isInStock ASC, name")
    fun getChecklistByCategory(category: InventoryCategory): Flow<List<ChecklistItem>>

    @Query("SELECT * FROM checklist_items WHERE name LIKE '%' || :query || '%' ORDER BY name")
    fun searchChecklist(query: String): Flow<List<ChecklistItem>>

    @Query("SELECT COUNT(*) FROM checklist_items WHERE isInStock = 0")
    fun getNeedToBuyCount(): Flow<Int>

    /** Total estimated cost of items NOT in stock (shopping list total) */
    @Query("SELECT SUM(COALESCE(price, 0) * quantity) FROM checklist_items WHERE isInStock = 0")
    fun getShoppingListTotal(): Flow<Double?>

    /** Total value of all items (both in stock and not) */
    @Query("SELECT SUM(COALESCE(price, 0) * quantity) FROM checklist_items")
    fun getAllItemsTotal(): Flow<Double?>

    /** Get items by store for shopping trips */
    @Query("SELECT * FROM checklist_items WHERE isInStock = 0 AND store = :store ORDER BY category, name")
    fun getShoppingListByStore(store: String): Flow<List<ChecklistItem>>

    /** Get all stores with items to buy */
    @Query("SELECT DISTINCT store FROM checklist_items WHERE isInStock = 0 AND store IS NOT NULL")
    fun getStoresWithItemsToBuy(): Flow<List<String>>

    /** Update item price */
    @Query("UPDATE checklist_items SET price = :price WHERE id = :id")
    suspend fun updateItemPrice(id: Long, price: Double)

    /** Update item quantity */
    @Query("UPDATE checklist_items SET quantity = :quantity WHERE id = :id")
    suspend fun updateItemQuantity(id: Long, quantity: Int)

    /** Update item store */
    @Query("UPDATE checklist_items SET store = :store WHERE id = :id")
    suspend fun updateItemStore(id: Long, store: String?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItem(item: ChecklistItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItems(items: List<ChecklistItem>)

    @Update
    suspend fun updateChecklistItem(item: ChecklistItem)

    @Delete
    suspend fun deleteChecklistItem(item: ChecklistItem)

    @Query("UPDATE checklist_items SET isInStock = :isInStock WHERE id = :id")
    suspend fun setItemInStock(id: Long, isInStock: Boolean)

    @Query("UPDATE checklist_items SET isInStock = 1")
    suspend fun markAllInStock()

    @Query("DELETE FROM checklist_items")
    suspend fun clearChecklist()
}
