package com.tyson.milio.features.finance

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tyson.milio.core.Constants
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
    viewModel: FinanceViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val currencyFormat = NumberFormat.getCurrencyInstance()
    var showPaymentDialog by remember { mutableStateOf<Long?>(null) }
    var showSavingsDialog by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Text(
                text = "Finances",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Debt Snowball Section
        item {
            DebtSection(
                debts = uiState.debts,
                totalDebt = uiState.totalDebt,
                totalPaidOff = uiState.totalPaidOff,
                onMakePayment = { debtId -> showPaymentDialog = debtId },
                currencyFormat = currencyFormat
            )
        }

        // Golf Membership Progress
        item {
            uiState.golfMembership?.let { membership ->
                GolfMembershipCard(
                    membership = membership,
                    onAddSavings = { showSavingsDialog = -1L },  // Special ID for golf
                    currencyFormat = currencyFormat
                )
            }
        }

        // Savings Goals
        item {
            Text(
                text = "Savings Goals",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        items(uiState.savingsGoals) { goal ->
            SavingsGoalCard(
                goal = goal,
                onAddSavings = { showSavingsDialog = goal.id },
                currencyFormat = currencyFormat
            )
        }

        // Summary
        item {
            SummaryCard(
                totalSavings = uiState.totalSavings,
                totalDebt = uiState.totalDebt,
                currencyFormat = currencyFormat
            )
        }
    }

    // Payment Dialog
    showPaymentDialog?.let { debtId ->
        PaymentDialog(
            title = "Make Debt Payment",
            onDismiss = { showPaymentDialog = null },
            onConfirm = { amount ->
                viewModel.makeDebtPayment(debtId, amount)
                showPaymentDialog = null
            }
        )
    }

    // Savings Dialog
    showSavingsDialog?.let { goalId ->
        PaymentDialog(
            title = if (goalId == -1L) "Add to Golf Fund" else "Add to Savings",
            onDismiss = { showSavingsDialog = null },
            onConfirm = { amount ->
                if (goalId == -1L) {
                    viewModel.addToGolfMembership(amount)
                } else {
                    viewModel.addToSavingsGoal(goalId, amount)
                }
                showSavingsDialog = null
            }
        )
    }
}

@Composable
fun DebtSection(
    debts: List<com.tyson.milio.data.entities.Debt>,
    totalDebt: Double,
    totalPaidOff: Double,
    onMakePayment: (Long) -> Unit,
    currencyFormat: NumberFormat
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Debt Snowball",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    Icons.Default.TrendingDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Total debt remaining
            Text(
                text = "Remaining",
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = currencyFormat.format(totalDebt),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )

            if (totalPaidOff > 0) {
                Text(
                    text = "Paid off: ${currencyFormat.format(totalPaidOff)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Progress bar
            val originalTotal = totalDebt + totalPaidOff
            val progress = if (originalTotal > 0) (totalPaidOff / originalTotal).toFloat() else 0f
            val animatedProgress by animateFloatAsState(targetValue = progress, label = "progress")

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${(progress * 100).toInt()}% paid off",
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Individual debts
            debts.forEach { debt ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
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
                                text = debt.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Min: ${currencyFormat.format(debt.minimumPayment)}/mo | Due: ${debt.dueDay}th",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = currencyFormat.format(debt.currentBalance),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { onMakePayment(debt.id) }) {
                                Text("Pay")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GolfMembershipCard(
    membership: com.tyson.milio.data.entities.GolfMembership,
    onAddSavings: () -> Unit,
    currencyFormat: NumberFormat
) {
    val progress = (membership.savedAmount / membership.targetCost).coerceIn(0.0, 1.0).toFloat()
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "golf_progress")
    val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.SportsGolf,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Golf Membership",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Target: ${dateFormat.format(Date(membership.targetDate))}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                FilledTonalButton(onClick = onAddSavings) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Progress display
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Saved",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = currencyFormat.format(membership.savedAmount),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Goal",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = currencyFormat.format(membership.targetCost),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
                color = MaterialTheme.colorScheme.tertiary
            )

            Text(
                text = "${(progress * 100).toInt()}% - ${currencyFormat.format(membership.targetCost - membership.savedAmount)} to go",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
fun SavingsGoalCard(
    goal: com.tyson.milio.data.entities.SavingsGoal,
    onAddSavings: () -> Unit,
    currencyFormat: NumberFormat
) {
    val progress = (goal.currentAmount / goal.targetAmount).coerceIn(0.0, 1.0).toFloat()

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = goal.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${currencyFormat.format(goal.currentAmount)} / ${currencyFormat.format(goal.targetAmount)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, end = 16.dp)
                )
            }
            FilledTonalButton(onClick = onAddSavings) {
                Icon(Icons.Default.Add, contentDescription = null)
            }
        }
    }
}

@Composable
fun SummaryCard(
    totalSavings: Double,
    totalDebt: Double,
    currencyFormat: NumberFormat
) {
    val netWorth = totalSavings - totalDebt

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (netWorth >= 0)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Net Position",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = currencyFormat.format(netWorth),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (netWorth >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Text(
                text = "Goal: ${currencyFormat.format(Constants.UserProfile.GOAL_SAVINGS)} liquid savings",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var amountText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount ($)") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    if (amount > 0) {
                        onConfirm(amount)
                    }
                }
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
