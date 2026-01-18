package com.tyson.milio.features.shopping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.data.dao.InventoryDao
import com.tyson.milio.data.entities.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShoppingUiState(
    val isLoading: Boolean = true,
    val currentTab: ShoppingTab = ShoppingTab.SHOPPING_LIST,
    val shoppingItems: List<ShoppingItem> = emptyList(),
    val inventoryItems: List<InventoryItem> = emptyList(),
    val stapleItems: List<StapleItem> = emptyList(),
    val lowStockItems: List<InventoryItem> = emptyList(),
    val estimatedTotal: Double = 0.0,
    val shoppingListCount: Int = 0,
    val lowStockCount: Int = 0,
    val selectedCategory: InventoryCategory? = null,
    val selectedLocation: String? = null,
    val locations: List<String> = emptyList(),
    val error: String? = null
)

enum class ShoppingTab {
    SHOPPING_LIST,
    INVENTORY,
    STAPLES
}

@HiltViewModel
class ShoppingViewModel @Inject constructor(
    private val inventoryDao: InventoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShoppingUiState())
    val uiState: StateFlow<ShoppingUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        // Shopping list
        viewModelScope.launch {
            inventoryDao.getActiveShoppingList()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { items ->
                    _uiState.update { it.copy(shoppingItems = items, isLoading = false) }
                }
        }

        // Inventory items
        viewModelScope.launch {
            inventoryDao.getAllInventory()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { items ->
                    _uiState.update { it.copy(inventoryItems = items) }
                }
        }

        // Staples
        viewModelScope.launch {
            inventoryDao.getActiveStaples()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { items ->
                    _uiState.update { it.copy(stapleItems = items) }
                }
        }

        // Low stock
        viewModelScope.launch {
            inventoryDao.getLowStockItems()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { items ->
                    _uiState.update { it.copy(lowStockItems = items) }
                }
        }

        // Estimated total
        viewModelScope.launch {
            inventoryDao.getEstimatedTotal()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { total ->
                    _uiState.update { it.copy(estimatedTotal = total ?: 0.0) }
                }
        }

        // Counts
        viewModelScope.launch {
            inventoryDao.getShoppingListCount()
                .collect { count ->
                    _uiState.update { it.copy(shoppingListCount = count) }
                }
        }

        viewModelScope.launch {
            inventoryDao.getLowStockCount()
                .collect { count ->
                    _uiState.update { it.copy(lowStockCount = count) }
                }
        }

        // Locations
        viewModelScope.launch {
            inventoryDao.getLocations()
                .collect { locations ->
                    _uiState.update { it.copy(locations = locations) }
                }
        }
    }

    fun setTab(tab: ShoppingTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun setCategory(category: InventoryCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setLocation(location: String?) {
        _uiState.update { it.copy(selectedLocation = location) }
    }

    // Shopping list operations
    fun addToShoppingList(name: String, category: InventoryCategory, quantity: Double = 1.0, unit: String = "count") {
        viewModelScope.launch {
            val item = ShoppingItem(
                name = name,
                category = category,
                quantity = quantity,
                unit = unit
            )
            inventoryDao.insertShoppingItem(item)
        }
    }

    fun markItemPurchased(itemId: Long) {
        viewModelScope.launch {
            inventoryDao.markAsPurchased(itemId)
        }
    }

    fun deleteShoppingItem(item: ShoppingItem) {
        viewModelScope.launch {
            inventoryDao.deleteShoppingItem(item)
        }
    }

    fun clearPurchasedItems() {
        viewModelScope.launch {
            inventoryDao.clearPurchasedItems()
        }
    }

    fun clearShoppingList() {
        viewModelScope.launch {
            inventoryDao.clearShoppingList()
        }
    }

    // Inventory operations
    fun addInventoryItem(
        name: String,
        category: InventoryCategory,
        quantity: Double,
        unit: String,
        location: String,
        minQuantity: Double = 1.0,
        isStaple: Boolean = false
    ) {
        viewModelScope.launch {
            val item = InventoryItem(
                name = name,
                category = category,
                quantity = quantity,
                unit = unit,
                location = location,
                minQuantity = minQuantity,
                isStaple = isStaple,
                lastRestocked = System.currentTimeMillis()
            )
            inventoryDao.insertInventory(item)
        }
    }

    fun updateInventoryQuantity(itemId: Long, newQuantity: Double) {
        viewModelScope.launch {
            inventoryDao.getInventoryById(itemId)?.let { item ->
                inventoryDao.updateInventory(item.copy(quantity = newQuantity))
            }
        }
    }

    fun restockInventoryItem(itemId: Long, quantity: Double) {
        viewModelScope.launch {
            inventoryDao.restockItem(itemId, quantity, System.currentTimeMillis())
        }
    }

    fun deleteInventoryItem(item: InventoryItem) {
        viewModelScope.launch {
            inventoryDao.deleteInventory(item)
        }
    }

    // Generate shopping list from low stock
    fun generateShoppingListFromLowStock() {
        viewModelScope.launch {
            val lowStock = _uiState.value.lowStockItems
            val shoppingItems = lowStock.map { item ->
                ShoppingItem(
                    name = item.name,
                    category = item.category,
                    quantity = item.minQuantity - item.quantity,
                    unit = item.unit,
                    linkedInventoryId = item.id,
                    priority = 1
                )
            }
            inventoryDao.insertShoppingItems(shoppingItems)
        }
    }

    // Generate shopping list from staples
    fun generateShoppingListFromStaples() {
        viewModelScope.launch {
            val staples = _uiState.value.stapleItems
            val existingInventory = _uiState.value.inventoryItems.map { it.name.lowercase() }.toSet()

            val shoppingItems = staples
                .filter { staple -> staple.name.lowercase() !in existingInventory }
                .map { staple ->
                    ShoppingItem(
                        name = staple.name,
                        category = staple.category,
                        quantity = staple.defaultQuantity,
                        unit = staple.unit,
                        estimatedPrice = staple.estimatedPrice,
                        store = staple.preferredStore,
                        isRecurring = true
                    )
                }

            inventoryDao.insertShoppingItems(shoppingItems)
        }
    }

    // Add staple from shopping item
    fun addStapleFromItem(item: ShoppingItem) {
        viewModelScope.launch {
            val staple = StapleItem(
                name = item.name,
                category = item.category,
                defaultQuantity = item.quantity,
                unit = item.unit,
                estimatedPrice = item.estimatedPrice,
                preferredStore = item.store
            )
            inventoryDao.insertStaple(staple)
        }
    }

    // Move purchased items to inventory
    fun movePurchasedToInventory() {
        viewModelScope.launch {
            val purchasedItems = _uiState.value.shoppingItems.filter { it.isPurchased }

            purchasedItems.forEach { item ->
                // Check if linked to existing inventory item
                if (item.linkedInventoryId != null) {
                    inventoryDao.restockItem(
                        item.linkedInventoryId,
                        item.quantity,
                        System.currentTimeMillis()
                    )
                } else {
                    // Create new inventory item
                    val inventoryItem = InventoryItem(
                        name = item.name,
                        category = item.category,
                        quantity = item.quantity,
                        unit = item.unit,
                        lastRestocked = System.currentTimeMillis()
                    )
                    inventoryDao.insertInventory(inventoryItem)
                }
            }

            // Clear purchased items
            inventoryDao.clearPurchasedItems()
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun getCategoryDisplayName(category: InventoryCategory): String {
        return when (category) {
            InventoryCategory.PRODUCE -> "Produce"
            InventoryCategory.DAIRY -> "Dairy"
            InventoryCategory.MEAT -> "Meat"
            InventoryCategory.FROZEN -> "Frozen"
            InventoryCategory.PANTRY -> "Pantry"
            InventoryCategory.BEVERAGES -> "Beverages"
            InventoryCategory.SNACKS -> "Snacks"
            InventoryCategory.CONDIMENTS -> "Condiments"
            InventoryCategory.CLEANING -> "Cleaning"
            InventoryCategory.PAPER_GOODS -> "Paper Goods"
            InventoryCategory.LAUNDRY -> "Laundry"
            InventoryCategory.PET_SUPPLIES -> "Pet Supplies"
            InventoryCategory.PERSONAL_CARE -> "Personal Care"
            InventoryCategory.MEDICINE -> "Medicine"
            InventoryCategory.OTHER -> "Other"
        }
    }
}
