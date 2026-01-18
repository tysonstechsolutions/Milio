package com.tyson.milio.features.receipts

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.tyson.milio.data.entities.Receipt
import com.tyson.milio.data.entities.ReceiptCategory
import com.tyson.milio.ui.theme.*
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptsScreen(
    viewModel: ReceiptsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val currencyFormat = NumberFormat.getCurrencyInstance()

    // Camera capture URI
    var captureUri by remember { mutableStateOf<Uri?>(null) }

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && captureUri != null) {
            viewModel.processImage(captureUri!!)
        }
    }

    // Gallery launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.processImage(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Receipts", style = MaterialTheme.typography.titleLarge)
                        if (uiState.totalSpentThisMonth > 0) {
                            Text(
                                text = "This month: ${currencyFormat.format(uiState.totalSpentThisMonth)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (uiState.unprocessedCount > 0) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.error
                        ) {
                            Text("${uiState.unprocessedCount}")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.showImagePicker() },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add receipt")
            }
        },
        snackbarHost = {
            if (uiState.error != null) {
                Snackbar(
                    modifier = Modifier.padding(16.dp),
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text("OK")
                        }
                    }
                ) {
                    Text(uiState.error ?: "")
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (uiState.receipts.isEmpty()) {
                EmptyReceiptsState(
                    onAddClick = { viewModel.showImagePicker() }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Group by month
                    val grouped = uiState.receipts.groupBy { receipt ->
                        val date = receipt.purchaseDate ?: receipt.createdAt
                        SimpleDateFormat("MMMM yyyy", Locale.US).format(Date(date))
                    }

                    grouped.forEach { (month, receipts) ->
                        item {
                            Text(
                                text = month,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }

                        items(receipts) { receipt ->
                            ReceiptCard(
                                receipt = receipt,
                                onClick = { viewModel.selectReceipt(receipt) }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }

            // Processing overlay
            if (uiState.isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Processing receipt...",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Claude is extracting the data",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // Image picker dialog
    if (uiState.showImagePicker) {
        AlertDialog(
            onDismissRequest = { viewModel.hideImagePicker() },
            title = { Text("Add Receipt") },
            text = { Text("How would you like to add the receipt?") },
            confirmButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.hideImagePicker()
                            galleryLauncher.launch("image/*")
                        }
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Gallery")
                    }
                    Button(
                        onClick = {
                            viewModel.hideImagePicker()
                            // Create temp file for camera capture
                            val photoFile = File(
                                context.cacheDir,
                                "receipt_${System.currentTimeMillis()}.jpg"
                            )
                            captureUri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                photoFile
                            )
                            cameraLauncher.launch(captureUri!!)
                        }
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Camera")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.hideImagePicker() }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Receipt detail dialog
    uiState.selectedReceipt?.let { receipt ->
        ReceiptDetailDialog(
            receipt = receipt,
            items = viewModel.getReceiptItems(receipt),
            onDismiss = { viewModel.clearSelectedReceipt() },
            onDelete = { viewModel.deleteReceipt(receipt) },
            onUpdateCategory = { category -> viewModel.updateCategory(receipt.id, category) }
        )
    }
}

@Composable
private fun EmptyReceiptsState(onAddClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Receipt,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No Receipts Yet",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Take a photo or upload a receipt image.\nClaude will extract all the details!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onAddClick) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Add Receipt")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReceiptCard(
    receipt: Receipt,
    onClick: () -> Unit
) {
    val currencyFormat = NumberFormat.getCurrencyInstance()
    val dateFormat = SimpleDateFormat("MMM d", Locale.US)

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail
            AsyncImage(
                model = receipt.imagePath,
                contentDescription = "Receipt image",
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = receipt.storeName ?: "Unknown Store",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Category chip
                    Surface(
                        color = getCategoryColor(receipt.category).copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = receipt.category.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = getCategoryColor(receipt.category),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    // Date
                    val displayDate = receipt.purchaseDate ?: receipt.createdAt
                    Text(
                        text = dateFormat.format(Date(displayDate)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!receipt.isProcessed) {
                    Text(
                        text = "Processing...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Amount
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = receipt.totalAmount?.let { currencyFormat.format(it) } ?: "--",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReceiptDetailDialog(
    receipt: Receipt,
    items: List<com.tyson.milio.data.entities.ReceiptItem>,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onUpdateCategory: (ReceiptCategory) -> Unit
) {
    val currencyFormat = NumberFormat.getCurrencyInstance()
    val dateFormat = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US)
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(receipt.storeName ?: "Receipt Details")
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Image
                item {
                    AsyncImage(
                        model = receipt.imagePath,
                        contentDescription = "Receipt",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Fit
                    )
                }

                // Details
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Date
                        receipt.purchaseDate?.let { date ->
                            DetailRow("Date", dateFormat.format(Date(date)))
                        }

                        // Category (clickable)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCategoryPicker = true }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Category", style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    receipt.category.displayName,
                                    color = getCategoryColor(receipt.category),
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Edit category",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Amounts
                        receipt.subtotal?.let { DetailRow("Subtotal", currencyFormat.format(it)) }
                        receipt.taxAmount?.let { DetailRow("Tax", currencyFormat.format(it)) }
                        receipt.totalAmount?.let {
                            DetailRow("Total", currencyFormat.format(it), bold = true)
                        }

                        // Payment method
                        receipt.paymentMethod?.let { DetailRow("Payment", it) }

                        // Address
                        receipt.storeAddress?.let { DetailRow("Address", it) }
                    }
                }

                // Items
                if (items.isNotEmpty()) {
                    item {
                        Text(
                            "Items",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    items.forEach { item ->
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${item.quantity}x ${item.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                item.totalPrice?.let {
                                    Text(
                                        currencyFormat.format(it),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )

    // Delete confirmation
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Receipt?") },
            text = { Text("This will permanently delete this receipt and its image.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Category picker
    if (showCategoryPicker) {
        AlertDialog(
            onDismissRequest = { showCategoryPicker = false },
            title = { Text("Select Category") },
            text = {
                LazyColumn {
                    items(ReceiptCategory.values().toList()) { category ->
                        ListItem(
                            headlineContent = { Text(category.displayName) },
                            leadingContent = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(getCategoryColor(category))
                                )
                            },
                            trailingContent = {
                                if (category == receipt.category) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected")
                                }
                            },
                            modifier = Modifier.clickable {
                                onUpdateCategory(category)
                                showCategoryPicker = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryPicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun getCategoryColor(category: ReceiptCategory): Color {
    return when (category) {
        ReceiptCategory.GROCERIES -> CategoryFood
        ReceiptCategory.GAS -> CategoryMoney
        ReceiptCategory.DINING -> CategoryFood
        ReceiptCategory.HOUSEHOLD -> CategoryHome
        ReceiptCategory.PERSONAL_CARE -> CategoryHealth
        ReceiptCategory.ENTERTAINMENT -> CategoryPersonal
        ReceiptCategory.CLOTHING -> CategoryPersonal
        ReceiptCategory.ELECTRONICS -> CategoryBusiness
        ReceiptCategory.AUTO -> CategoryMoney
        ReceiptCategory.MEDICAL -> CategoryHealth
        ReceiptCategory.BUSINESS -> CategoryBusiness
        ReceiptCategory.OTHER -> MilioPrimary
    }
}
