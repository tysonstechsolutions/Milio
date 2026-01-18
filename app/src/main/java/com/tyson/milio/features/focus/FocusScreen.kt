package com.tyson.milio.features.focus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusScreen(
    viewModel: FocusViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showBodyDoubleDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header
        Text(
            text = "Focus Mode",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Tools for when your brain won't cooperate",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Show panic mode or body doubling if active
        when {
            uiState.isInPanicMode -> {
                PanicModeContent(
                    encouragementMessage = uiState.encouragementMessage,
                    microStep = uiState.currentMicroStep,
                    onComplete = { viewModel.completeMicroStep() },
                    onNextStep = { viewModel.getNextMicroStep() },
                    onExit = { viewModel.exitPanicMode() }
                )
            }
            uiState.isBodyDoubling -> {
                BodyDoublingContent(
                    session = uiState.activeBodySession,
                    minutesElapsed = uiState.bodyDoubleMinutesElapsed,
                    lastCheckIn = uiState.lastCheckIn,
                    onStillWorking = { viewModel.respondToCheckIn(true) },
                    onDone = { viewModel.endBodyDoubling() }
                )
            }
            else -> {
                // Main focus tools
                MainFocusContent(
                    completedPanicSessions = uiState.completedPanicSessions,
                    quickWins = uiState.quickWins,
                    onPanicButton = { viewModel.triggerPanicButton() },
                    onBodyDouble = { showBodyDoubleDialog = true },
                    onQuickWin = { viewModel.getRandomQuickWin() }
                )
            }
        }

        // Show encouragement if there is one (after panic mode)
        if (!uiState.isInPanicMode && !uiState.isBodyDoubling && uiState.lastCheckIn.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Text(
                    text = uiState.lastCheckIn,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    // Body Double Dialog
    if (showBodyDoubleDialog) {
        BodyDoubleStartDialog(
            onDismiss = { showBodyDoubleDialog = false },
            onStart = { task ->
                viewModel.startBodyDoubling(task)
                showBodyDoubleDialog = false
            }
        )
    }
}

@Composable
fun MainFocusContent(
    completedPanicSessions: Int,
    quickWins: List<com.tyson.milio.data.entities.QuickWin>,
    onPanicButton: () -> Unit,
    onBodyDouble: () -> Unit,
    onQuickWin: () -> Unit
) {
    Column {
        // Panic Button - Big and prominent
        Button(
            onClick = onPanicButton,
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error
            )
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    "I CAN'T START",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Tap when you're frozen",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Body Doubling Button
        OutlinedButton(
            onClick = onBodyDouble,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Icon(Icons.Default.Person, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text("Body Double Mode", fontWeight = FontWeight.Bold)
                Text("I'll check in every 5 minutes", style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Win Button
        OutlinedButton(
            onClick = onQuickWin,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Icon(Icons.Default.Bolt, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Give Me A Quick Win")
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Stats
        if (completedPanicSessions > 0) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "You've broken through freeze mode $completedPanicSessions times",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick wins list
        if (quickWins.isNotEmpty()) {
            Text(
                text = "Quick Wins Available",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            quickWins.forEach { win ->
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
                        Text(win.title)
                        Text(
                            "${win.estimatedSeconds}s",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PanicModeContent(
    encouragementMessage: String,
    microStep: String,
    onComplete: () -> Unit,
    onNextStep: () -> Unit,
    onExit: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Encouragement
        if (encouragementMessage.isNotEmpty()) {
            Text(
                text = encouragementMessage,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 24.dp)
            )
        }

        // The micro step card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = microStep,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Action buttons
        Button(
            onClick = onComplete,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Done")
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = onNextStep,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Give Me Another Step")
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = onExit) {
            Text("I'm Good Now")
        }
    }
}

@Composable
fun BodyDoublingContent(
    session: com.tyson.milio.data.entities.BodyDoublingSession?,
    minutesElapsed: Int,
    lastCheckIn: String,
    onStillWorking: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.Person,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Body Doubling Active",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        session?.let {
            Text(
                text = "Working on: ${it.taskDescription}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Timer
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${minutesElapsed / 60}:${String.format("%02d", minutesElapsed % 60)}",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "minutes focused",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Check-in message
        if (lastCheckIn.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Text(
                    text = lastCheckIn,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onStillWorking,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Still Working")
                }
                Button(
                    onClick = onDone,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("I'm Done")
                }
            }
        } else {
            Button(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("End Session")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyDoubleStartDialog(
    onDismiss: () -> Unit,
    onStart: (String) -> Unit
) {
    var taskDescription by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("What are you working on?") },
        text = {
            Column {
                Text(
                    "I'll sit with you and check in every 5 minutes.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = taskDescription,
                    onValueChange = { taskDescription = it },
                    label = { Text("Task") },
                    placeholder = { Text("e.g., Cleaning kitchen, Working out") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (taskDescription.isNotBlank()) {
                        onStart(taskDescription)
                    }
                }
            ) {
                Text("Start")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
