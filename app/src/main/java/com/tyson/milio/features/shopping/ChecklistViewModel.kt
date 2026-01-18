package com.tyson.milio.features.shopping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.data.dao.InventoryDao
import com.tyson.milio.data.entities.ChecklistItem
import com.tyson.milio.data.entities.InventoryCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChecklistUiState(
    val isLoading: Boolean = true,
    val items: List<ChecklistItem> = emptyList(),
    val needToBuyCount: Int = 0,
    val shoppingListTotal: Double = 0.0,
    val error: String? = null
)

@HiltViewModel
class ChecklistViewModel @Inject constructor(
    private val inventoryDao: InventoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChecklistUiState())
    val uiState: StateFlow<ChecklistUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            inventoryDao.getAllChecklistItems()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { items ->
                    _uiState.update { it.copy(items = items, isLoading = false) }
                }
        }

        viewModelScope.launch {
            inventoryDao.getNeedToBuyCount()
                .collect { count ->
                    _uiState.update { it.copy(needToBuyCount = count) }
                }
        }

        viewModelScope.launch {
            inventoryDao.getShoppingListTotal()
                .collect { total ->
                    _uiState.update { it.copy(shoppingListTotal = total ?: 0.0) }
                }
        }
    }

    fun addItem(name: String, category: InventoryCategory = InventoryCategory.OTHER, price: Double? = null) {
        viewModelScope.launch {
            val item = ChecklistItem(
                name = name,
                category = category,
                isInStock = false,  // New items start as "need to buy"
                price = price
            )
            inventoryDao.insertChecklistItem(item)
        }
    }

    fun updateItemPrice(item: ChecklistItem, price: Double) {
        viewModelScope.launch {
            inventoryDao.updateItemPrice(item.id, price)
        }
    }

    fun updateItemQuantity(item: ChecklistItem, quantity: Int) {
        viewModelScope.launch {
            inventoryDao.updateItemQuantity(item.id, quantity)
        }
    }

    fun toggleItem(item: ChecklistItem) {
        viewModelScope.launch {
            inventoryDao.setItemInStock(item.id, !item.isInStock)
        }
    }

    fun deleteItem(item: ChecklistItem) {
        viewModelScope.launch {
            inventoryDao.deleteChecklistItem(item)
        }
    }

    fun markAllInStock() {
        viewModelScope.launch {
            inventoryDao.markAllInStock()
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
