package com.tyson.milio.features.banking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tyson.milio.data.entities.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankingScreen(
    viewModel: BankingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    var showAddBillDialog by remember { mutableStateOf(false) }
    var showAddBucketDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf<MoneyBucket?>(null) }
    var showPlaidSetup by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with main stats
        item {
            Text(
                text = "Money Autopilot",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Main balance cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BalanceCard(
                    title = "Available",
                    amount = uiState.totalBalance,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                BalanceCard(
                    title = "Safe to Spend",
                    amount = uiState.safeToSpend,
                    color = if (uiState.safeToSpend < 100) MaterialTheme.colorScheme.error
                           else MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Connected accounts section
        item {
            SectionHeader(title = "Bank Accounts", icon = Icons.Default.AccountBalance)

            if (uiState.accounts.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.LinkOff,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Connect your bank to automate everything",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (uiState.isPlaidConfigured) {
                                    viewModel.showConnectBank()
                                } else {
                                    showPlaidSetup = true
                                }
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Connect OnePay")
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.accounts.forEach { account ->
                        AccountCard(account = account)
                    }
                    TextButton(
                        onClick = { viewModel.refreshBalances() }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Refresh Balances")
                    }
                }
            }
        }

        // Bills section
        item {
            SectionHeader(
                title = "Monthly Bills",
                icon = Icons.Default.Receipt,
                action = {
                    IconButton(onClick = { showAddBillDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Bill")
                    }
                }
            )

            if (uiState.bills.isEmpty()) {
                Text(
                    "No bills set up yet",
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.bills.forEach { bill ->
                        BillCard(
                            bill = bill,
                            onPay = { viewModel.payBill(bill) },
                            onDelete = { viewModel.deleteBill(bill) }
                        )
                    }
                    Text(
                        "Total: $${String.format("%.2f", uiState.totalBills)}/month",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Savings buckets section
        item {
            SectionHeader(
                title = "Savings Buckets",
                icon = Icons.Default.Savings,
                action = {
                    IconButton(onClick = { showAddBucketDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Bucket")
                    }
                }
            )

            if (uiState.buckets.isEmpty()) {
                Text(
                    "No savings buckets yet",
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.buckets.forEach { bucket ->
                        BucketCard(
                            bucket = bucket,
                            onTransfer = { showTransferDialog = bucket }
                        )
                    }
                    Text(
                        "Total Saved: $${String.format("%.2f", uiState.totalSaved)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Recent activity
        if (uiState.recentTransfers.isNotEmpty()) {
            item {
                SectionHeader(title = "Recent Activity", icon = Icons.Default.History)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    uiState.recentTransfers.take(5).forEach { transfer ->
                        TransferItem(transfer = transfer)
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
                TextButton(onClick = { viewModel.clearError() }) {
                    Text("Dismiss")
                }
            }
        ) {
            Text(uiState.error!!)
        }
    }

    // Success snackbar
    if (uiState.successMessage != null) {
        LaunchedEffect(uiState.successMessage) {
            kotlinx.coroutines.delay(2000)
            viewModel.clearSuccessMessage()
        }
        Snackbar(
            modifier = Modifier.padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(uiState.successMessage!!)
        }
    }

    // Dialogs
    if (showAddBillDialog) {
        AddBillDialog(
            onDismiss = { showAddBillDialog = false },
            onAdd = { name, amount, dueDay, category ->
                viewModel.addBill(name, amount, dueDay, category)
                showAddBillDialog = false
            }
        )
    }

    if (showAddBucketDialog) {
        AddBucketDialog(
            onDismiss = { showAddBucketDialog = false },
            onAdd = { name, target, monthly ->
                viewModel.addBucket(name, target, monthly)
                showAddBucketDialog = false
            }
        )
    }

    showTransferDialog?.let { bucket ->
        TransferDialog(
            bucket = bucket,
            onDismiss = { showTransferDialog = null },
            onTransfer = { amount ->
                viewModel.addToBucket(bucket.id, amount)
                showTransferDialog = null
            }
        )
    }

    if (showPlaidSetup) {
        PlaidSetupDialog(
            onDismiss = { showPlaidSetup = false },
            onConfigure = { clientId, secret ->
                viewModel.configurePlaid(clientId, secret)
                showPlaidSetup = false
                viewModel.showConnectBank()
            }
        )
    }
}

@Composable
private fun BalanceCard(
    title: String,
    amount: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = color
            )
            Text(
                text = "$${String.format("%.2f", amount)}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    action: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        action?.invoke()
    }
}

@Composable
private fun AccountCard(account: BankAccount) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = account.institutionName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = account.accountName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            Text(
                text = "$${String.format("%.2f", account.availableBalance)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun BillCard(
    bill: Bill,
    onPay: () -> Unit,
    onDelete: () -> Unit
) {
    val today = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH)
    val isDueSoon = bill.dueDay >= today && bill.dueDay <= today + 3
    val isOverdue = bill.dueDay < today

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isOverdue -> MaterialTheme.colorScheme.errorContainer
                isDueSoon -> MaterialTheme.colorScheme.tertiaryContainer
                else -> MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bill.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Due: Day ${bill.dueDay}" + if (bill.isAutoPay) " (Auto)" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            Text(
                text = "$${String.format("%.2f", bill.amount)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onPay) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Pay Now",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun BucketCard(
    bucket: MoneyBucket,
    onTransfer: () -> Unit
) {
    val progress = if (bucket.targetAmount > 0) {
        (bucket.currentAmount / bucket.targetAmount).coerceIn(0.0, 1.0).toFloat()
    } else 0f

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bucket.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                TextButton(onClick = onTransfer) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Add")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$${String.format("%.0f", bucket.currentAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
                if (bucket.targetAmount > 0) {
                    Text(
                        text = "$${String.format("%.0f", bucket.targetAmount)} (${(progress * 100).toInt()}%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}

@Composable
private fun TransferItem(transfer: MoneyTransfer) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "${transfer.fromAccount} → ${transfer.toAccount}",
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = "$${String.format("%.2f", transfer.amount)}",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddBillDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Double, Int, BillCategory) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var dueDay by remember { mutableStateOf("1") }
    var category by remember { mutableStateOf(BillCategory.OTHER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Bill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Bill Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount") },
                    prefix = { Text("$") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDay,
                    onValueChange = { dueDay = it },
                    label = { Text("Due Day (1-31)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amountValue = amount.toDoubleOrNull() ?: 0.0
                    val dayValue = dueDay.toIntOrNull()?.coerceIn(1, 31) ?: 1
                    if (name.isNotBlank() && amountValue > 0) {
                        onAdd(name, amountValue, dayValue, category)
                    }
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddBucketDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Double, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var monthly by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Savings Bucket") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Bucket Name") },
                    placeholder = { Text("e.g., RV Fund, Vacation") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("Target Amount") },
                    prefix = { Text("$") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = monthly,
                    onValueChange = { monthly = it },
                    label = { Text("Monthly Contribution") },
                    prefix = { Text("$") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val targetValue = target.toDoubleOrNull() ?: 0.0
                    val monthlyValue = monthly.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank()) {
                        onAdd(name, targetValue, monthlyValue)
                    }
                }
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransferDialog(
    bucket: MoneyBucket,
    onDismiss: () -> Unit,
    onTransfer: (Double) -> Unit
) {
    var amount by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to ${bucket.name}") },
        text = {
            Column {
                Text("Current balance: $${String.format("%.2f", bucket.currentAmount)}")
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount to add") },
                    prefix = { Text("$") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amountValue = amount.toDoubleOrNull() ?: 0.0
                    if (amountValue > 0) {
                        onTransfer(amountValue)
                    }
                }
            ) {
                Text("Transfer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaidSetupDialog(
    onDismiss: () -> Unit,
    onConfigure: (String, String) -> Unit
) {
    var clientId by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Setup Bank Connection") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "To connect your bank, we use Plaid - a secure service used by thousands of apps.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Get your free API keys at: dashboard.plaid.com",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = clientId,
                    onValueChange = { clientId = it },
                    label = { Text("Client ID") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    label = { Text("Secret") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (clientId.isNotBlank() && secret.isNotBlank()) {
                        onConfigure(clientId, secret)
                    }
                },
                enabled = clientId.isNotBlank() && secret.isNotBlank()
            ) {
                Text("Connect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
