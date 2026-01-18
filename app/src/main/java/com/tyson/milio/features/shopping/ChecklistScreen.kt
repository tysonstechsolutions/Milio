package com.tyson.milio.features.shopping

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tyson.milio.data.entities.ChecklistItem
import com.tyson.milio.data.entities.InventoryCategory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChecklistScreen(
    viewModel: ChecklistViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    ChecklistContent(
        uiState = uiState,
        onToggleItem = viewModel::toggleItem,
        onDeleteItem = viewModel::deleteItem,
        onAddItem = { name, category, price -> viewModel.addItem(name, category, price) },
        onMarkAllInStock = viewModel::markAllInStock,
        getCategoryName = viewModel::getCategoryDisplayName,
        onClearError = viewModel::clearError
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChecklistContent(
    uiState: ChecklistUiState,
    onToggleItem: (ChecklistItem) -> Unit,
    onDeleteItem: (ChecklistItem) -> Unit,
    onAddItem: (String, InventoryCategory, Double?) -> Unit,
    onMarkAllInStock: () -> Unit,
    getCategoryName: (InventoryCategory) -> String,
    onClearError: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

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
        // Header
        ChecklistHeader(
            needToBuyCount = uiState.needToBuyCount,
            totalCount = uiState.items.size,
            shoppingListTotal = uiState.shoppingListTotal
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Item")
            }

            if (uiState.needToBuyCount > 0) {
                OutlinedButton(
                    onClick = onMarkAllInStock
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Got All")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Checklist
        if (uiState.items.isEmpty()) {
            EmptyChecklistMessage()
        } else {
            val needToBuy = uiState.items.filter { !it.isInStock }
            val inStock = uiState.items.filter { it.isInStock }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Need to buy section
                if (needToBuy.isNotEmpty()) {
                    val needToBuyTotal = needToBuy.sumOf { it.totalCost }
                    item {
                        SectionHeader(
                            title = "Need to Buy",
                            count = needToBuy.size,
                            color = MaterialTheme.colorScheme.error,
                            subtotal = needToBuyTotal
                        )
                    }
                    items(needToBuy, key = { it.id }) { item ->
                        ChecklistItemCard(
                            item = item,
                            onToggle = { onToggleItem(item) },
                            onDelete = { onDeleteItem(item) },
                            getCategoryName = getCategoryName
                        )
                    }
                }

                // In stock section
                if (inStock.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(
                            title = "In Stock",
                            count = inStock.size,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(inStock, key = { it.id }) { item ->
                        ChecklistItemCard(
                            item = item,
                            onToggle = { onToggleItem(item) },
                            onDelete = { onDeleteItem(item) },
                            getCategoryName = getCategoryName
                        )
                    }
                }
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

    // Add item dialog
    if (showAddDialog) {
        AddChecklistItemDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, category, price ->
                onAddItem(name, category, price)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun ChecklistHeader(
    needToBuyCount: Int,
    totalCount: Int,
    shoppingListTotal: Double = 0.0
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatCard(
                title = "Need to Buy",
                value = needToBuyCount.toString(),
                color = if (needToBuyCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
            )
            StatCard(
                title = "In Stock",
                value = (totalCount - needToBuyCount).toString(),
                color = MaterialTheme.colorScheme.primary
            )
            StatCard(
                title = "Est. Total",
                value = "$${String.format("%.2f", shoppingListTotal)}",
                color = if (shoppingListTotal > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline
            )
        }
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
private fun SectionHeader(
    title: String,
    count: Int,
    color: Color,
    subtotal: Double? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = color.copy(alpha = 0.1f)
            ) {
                Text(
                    text = count.toString(),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = color
                )
            }
        }

        if (subtotal != null && subtotal > 0) {
            Text(
                text = "$${String.format("%.2f", subtotal)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = color.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun ChecklistItemCard(
    item: ChecklistItem,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    getCategoryName: (InventoryCategory) -> String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isInStock)
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle() }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.isInStock,
                onCheckedChange = { onToggle() }
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (item.quantity > 1) "${item.name} (x${item.quantity})" else item.name,
                        style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (item.isInStock) TextDecoration.LineThrough else null,
                        color = if (item.isInStock)
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        else
                            MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )

                    // Price display
                    if (item.price != null && item.price > 0) {
                        Text(
                            text = "$${String.format("%.2f", item.totalCost)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (item.isInStock)
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                            else
                                MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = getCategoryName(item.category),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary.copy(
                            alpha = if (item.isInStock) 0.5f else 1f
                        )
                    )

                    // Store badge
                    if (item.store != null) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(
                                alpha = if (item.isInStock) 0.5f else 1f
                            )
                        ) {
                            Text(
                                text = item.store,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(
                                    alpha = if (item.isInStock) 0.5f else 1f
                                )
                            )
                        }
                    }
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun EmptyChecklistMessage() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.Checklist,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Your checklist is empty",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Add items you need to keep in stock",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddChecklistItemDialog(
    onDismiss: () -> Unit,
    onAdd: (String, InventoryCategory, Double?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(InventoryCategory.OTHER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Item to Checklist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name") },
                    placeholder = { Text("e.g., Milk, Bread, Cat Food...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Price (optional)") },
                    placeholder = { Text("e.g., 4.99") },
                    leadingIcon = { Text("$") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Category dropdown
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedCategory.name.lowercase().replaceFirstChar { it.uppercase() }.replace("_", " "),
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
                        InventoryCategory.entries.forEach { category ->
                            DropdownMenuItem(
                                text = {
                                    Text(category.name.lowercase().replaceFirstChar { it.uppercase() }.replace("_", " "))
                                },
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
                        val price = priceText.toDoubleOrNull()
                        onAdd(name.trim(), selectedCategory, price)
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
