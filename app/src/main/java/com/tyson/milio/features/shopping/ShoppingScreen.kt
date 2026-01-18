package com.tyson.milio.features.shopping

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tyson.milio.data.entities.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingScreen(
    viewModel: ShoppingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    ShoppingContent(
        uiState = uiState,
        onTabChange = viewModel::setTab,
        onMarkPurchased = viewModel::markItemPurchased,
        onDeleteShoppingItem = viewModel::deleteShoppingItem,
        onDeleteInventoryItem = viewModel::deleteInventoryItem,
        onAddToShoppingList = viewModel::addToShoppingList,
        onAddInventoryItem = viewModel::addInventoryItem,
        onGenerateFromLowStock = viewModel::generateShoppingListFromLowStock,
        onGenerateFromStaples = viewModel::generateShoppingListFromStaples,
        onMovePurchasedToInventory = viewModel::movePurchasedToInventory,
        onClearPurchased = viewModel::clearPurchasedItems,
        onUpdateQuantity = viewModel::updateInventoryQuantity,
        getCategoryName = viewModel::getCategoryDisplayName,
        onClearError = viewModel::clearError
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingContent(
    uiState: ShoppingUiState,
    onTabChange: (ShoppingTab) -> Unit,
    onMarkPurchased: (Long) -> Unit,
    onDeleteShoppingItem: (ShoppingItem) -> Unit,
    onDeleteInventoryItem: (InventoryItem) -> Unit,
    onAddToShoppingList: (String, InventoryCategory, Double, String) -> Unit,
    onAddInventoryItem: (String, InventoryCategory, Double, String, String, Double, Boolean) -> Unit,
    onGenerateFromLowStock: () -> Unit,
    onGenerateFromStaples: () -> Unit,
    onMovePurchasedToInventory: () -> Unit,
    onClearPurchased: () -> Unit,
    onUpdateQuantity: (Long, Double) -> Unit,
    getCategoryName: (InventoryCategory) -> String,
    onClearError: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var showAddInventoryDialog by remember { mutableStateOf(false) }

    if (uiState.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(modifier = Modifier.testTag("loading_indicator"))
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header with stats
        ShoppingHeader(
            shoppingCount = uiState.shoppingListCount,
            lowStockCount = uiState.lowStockCount,
            estimatedTotal = uiState.estimatedTotal
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Tab Row
        TabRow(
            selectedTabIndex = uiState.currentTab.ordinal,
            modifier = Modifier.clip(RoundedCornerShape(8.dp))
        ) {
            Tab(
                selected = uiState.currentTab == ShoppingTab.SHOPPING_LIST,
                onClick = { onTabChange(ShoppingTab.SHOPPING_LIST) },
                text = { Text("Shopping List") },
                icon = { Icon(Icons.Default.ShoppingCart, contentDescription = null) }
            )
            Tab(
                selected = uiState.currentTab == ShoppingTab.INVENTORY,
                onClick = { onTabChange(ShoppingTab.INVENTORY) },
                text = { Text("Inventory") },
                icon = { Icon(Icons.Default.Inventory, contentDescription = null) }
            )
            Tab(
                selected = uiState.currentTab == ShoppingTab.STAPLES,
                onClick = { onTabChange(ShoppingTab.STAPLES) },
                text = { Text("Staples") },
                icon = { Icon(Icons.Default.Bookmark, contentDescription = null) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Content based on tab
        when (uiState.currentTab) {
            ShoppingTab.SHOPPING_LIST -> {
                ShoppingListTab(
                    items = uiState.shoppingItems,
                    onMarkPurchased = onMarkPurchased,
                    onDelete = onDeleteShoppingItem,
                    onAddClick = { showAddDialog = true },
                    onGenerateFromLowStock = onGenerateFromLowStock,
                    onGenerateFromStaples = onGenerateFromStaples,
                    onMovePurchasedToInventory = onMovePurchasedToInventory,
                    onClearPurchased = onClearPurchased,
                    getCategoryName = getCategoryName
                )
            }
            ShoppingTab.INVENTORY -> {
                InventoryTab(
                    items = uiState.inventoryItems,
                    lowStockItems = uiState.lowStockItems,
                    onAddClick = { showAddInventoryDialog = true },
                    onDelete = onDeleteInventoryItem,
                    onUpdateQuantity = onUpdateQuantity,
                    getCategoryName = getCategoryName
                )
            }
            ShoppingTab.STAPLES -> {
                StaplesTab(
                    staples = uiState.stapleItems,
                    getCategoryName = getCategoryName
                )
            }
        }
    }

    // Error snackbar
    if (uiState.error != null) {
        Snackbar(
            modifier = Modifier.padding(16.dp),
            action = {
                TextButton(onClick = onClearError) {
                    Text("Dismiss")
                }
            }
        ) {
            Text(uiState.error)
        }
    }

    // Add shopping item dialog
    if (showAddDialog) {
        AddShoppingItemDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, category, quantity, unit ->
                onAddToShoppingList(name, category, quantity, unit)
                showAddDialog = false
            }
        )
    }

    // Add inventory item dialog
    if (showAddInventoryDialog) {
        AddInventoryItemDialog(
            onDismiss = { showAddInventoryDialog = false },
            onAdd = { name, category, quantity, unit, location, minQty, isStaple ->
                onAddInventoryItem(name, category, quantity, unit, location, minQty, isStaple)
                showAddInventoryDialog = false
            }
        )
    }
}

@Composable
private fun ShoppingHeader(
    shoppingCount: Int,
    lowStockCount: Int,
    estimatedTotal: Double
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        StatCard(
            title = "To Buy",
            value = shoppingCount.toString(),
            color = MaterialTheme.colorScheme.primary
        )
        StatCard(
            title = "Low Stock",
            value = lowStockCount.toString(),
            color = if (lowStockCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
        )
        StatCard(
            title = "Est. Total",
            value = "$${String.format("%.2f", estimatedTotal)}",
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    color: Color
) {
    Card(
        modifier = Modifier.width(100.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = color.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun ShoppingListTab(
    items: List<ShoppingItem>,
    onMarkPurchased: (Long) -> Unit,
    onDelete: (ShoppingItem) -> Unit,
    onAddClick: () -> Unit,
    onGenerateFromLowStock: () -> Unit,
    onGenerateFromStaples: () -> Unit,
    onMovePurchasedToInventory: () -> Unit,
    onClearPurchased: () -> Unit,
    getCategoryName: (InventoryCategory) -> String
) {
    Column {
        // Quick actions
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                AssistChip(
                    onClick = onAddClick,
                    label = { Text("Add Item") },
                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) }
                )
            }
            item {
                AssistChip(
                    onClick = onGenerateFromLowStock,
                    label = { Text("Add Low Stock") },
                    leadingIcon = { Icon(Icons.Default.Warning, contentDescription = null) }
                )
            }
            item {
                AssistChip(
                    onClick = onGenerateFromStaples,
                    label = { Text("Add Missing Staples") },
                    leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.ShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Shopping list is empty",
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        } else {
            val pendingItems = items.filter { !it.isPurchased }
            val purchasedItems = items.filter { it.isPurchased }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (pendingItems.isNotEmpty()) {
                    item {
                        Text(
                            "To Buy (${pendingItems.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(pendingItems, key = { it.id }) { item ->
                        ShoppingItemCard(
                            item = item,
                            onMarkPurchased = { onMarkPurchased(item.id) },
                            onDelete = { onDelete(item) },
                            getCategoryName = getCategoryName
                        )
                    }
                }

                if (purchasedItems.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Purchased (${purchasedItems.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row {
                                TextButton(onClick = onMovePurchasedToInventory) {
                                    Text("Add to Inventory")
                                }
                                TextButton(onClick = onClearPurchased) {
                                    Text("Clear")
                                }
                            }
                        }
                    }
                    items(purchasedItems, key = { it.id }) { item ->
                        ShoppingItemCard(
                            item = item,
                            onMarkPurchased = { onMarkPurchased(item.id) },
                            onDelete = { onDelete(item) },
                            getCategoryName = getCategoryName,
                            isPurchased = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShoppingItemCard(
    item: ShoppingItem,
    onMarkPurchased: () -> Unit,
    onDelete: () -> Unit,
    getCategoryName: (InventoryCategory) -> String,
    isPurchased: Boolean = false
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isPurchased)
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onMarkPurchased() }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isPurchased,
                onCheckedChange = { onMarkPurchased() }
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (isPurchased) TextDecoration.LineThrough else null
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${item.quantity} ${item.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = getCategoryName(item.category),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    item.estimatedPrice?.let { price ->
                        Text(
                            text = "$${String.format("%.2f", price * item.quantity)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            if (item.priority > 0) {
                Icon(
                    Icons.Default.PriorityHigh,
                    contentDescription = "High Priority",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun InventoryTab(
    items: List<InventoryItem>,
    lowStockItems: List<InventoryItem>,
    onAddClick: () -> Unit,
    onDelete: (InventoryItem) -> Unit,
    onUpdateQuantity: (Long, Double) -> Unit,
    getCategoryName: (InventoryCategory) -> String
) {
    Column {
        Button(
            onClick = onAddClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Add Inventory Item")
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Inventory,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "No inventory items yet",
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        } else {
            // Group by location
            val groupedItems = items.groupBy { it.location }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                groupedItems.forEach { (location, locationItems) ->
                    item {
                        Text(
                            text = location,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    items(locationItems, key = { it.id }) { item ->
                        InventoryItemCard(
                            item = item,
                            isLowStock = lowStockItems.any { it.id == item.id },
                            onDelete = { onDelete(item) },
                            onUpdateQuantity = { newQty -> onUpdateQuantity(item.id, newQty) },
                            getCategoryName = getCategoryName
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryItemCard(
    item: InventoryItem,
    isLowStock: Boolean,
    onDelete: () -> Unit,
    onUpdateQuantity: (Double) -> Unit,
    getCategoryName: (InventoryCategory) -> String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isLowStock)
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
            else
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    if (isLowStock) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = "Low Stock",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = getCategoryName(item.category),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Quantity controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { if (item.quantity > 0) onUpdateQuantity(item.quantity - 1) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease")
                }

                Text(
                    text = "${item.quantity.toInt()} ${item.unit}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )

                IconButton(
                    onClick = { onUpdateQuantity(item.quantity + 1) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase")
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun StaplesTab(
    staples: List<StapleItem>,
    getCategoryName: (InventoryCategory) -> String
) {
    if (staples.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "No staples configured",
                color = MaterialTheme.colorScheme.outline
            )
        }
    } else {
        val groupedStaples = staples.groupBy { it.category }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            groupedStaples.forEach { (category, categoryStaples) ->
                item {
                    Text(
                        text = getCategoryName(category),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                items(categoryStaples, key = { it.id }) { staple ->
                    StapleItemCard(staple = staple)
                }
            }
        }
    }
}

@Composable
private fun StapleItemCard(staple: StapleItem) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = staple.name,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "${staple.defaultQuantity.toInt()} ${staple.unit} • Every ${staple.restockFrequency} days",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            staple.estimatedPrice?.let { price ->
                Text(
                    text = "$${String.format("%.2f", price)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddShoppingItemDialog(
    onDismiss: () -> Unit,
    onAdd: (String, InventoryCategory, Double, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("count") }
    var selectedCategory by remember { mutableStateOf(InventoryCategory.OTHER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Shopping List") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it },
                        label = { Text("Qty") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Category dropdown
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedCategory.name.replace("_", " "),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        InventoryCategory.values().forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category.name.replace("_", " ")) },
                                onClick = {
                                    selectedCategory = category
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onAdd(name, selectedCategory, quantity.toDoubleOrNull() ?: 1.0, unit)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddInventoryItemDialog(
    onDismiss: () -> Unit,
    onAdd: (String, InventoryCategory, Double, String, String, Double, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("count") }
    var location by remember { mutableStateOf("Pantry") }
    var minQuantity by remember { mutableStateOf("1") }
    var isStaple by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(InventoryCategory.OTHER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Inventory Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it },
                        label = { Text("Qty") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location (Fridge, Pantry, etc.)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = minQuantity,
                    onValueChange = { minQuantity = it },
                    label = { Text("Min Quantity (alert when below)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                // Category dropdown
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedCategory.name.replace("_", " "),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        InventoryCategory.values().forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category.name.replace("_", " ")) },
                                onClick = {
                                    selectedCategory = category
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isStaple,
                        onCheckedChange = { isStaple = it }
                    )
                    Text("Mark as staple (always keep stocked)")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onAdd(
                            name,
                            selectedCategory,
                            quantity.toDoubleOrNull() ?: 1.0,
                            unit,
                            location,
                            minQuantity.toDoubleOrNull() ?: 1.0,
                            isStaple
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
