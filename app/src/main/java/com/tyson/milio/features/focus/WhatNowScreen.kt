package com.tyson.milio.features.focus

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tyson.milio.data.entities.TaskCategory
import com.tyson.milio.services.SmartTaskSuggestion
import com.tyson.milio.services.TaskPriority
import com.tyson.milio.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatNowScreen(
    viewModel: WhatNowViewModel = hiltViewModel(),
    onNavigateToSchedule: () -> Unit = {},
    onNavigateToQuickWins: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (uiState.isPanicMode) "Breathe. One Thing." else "What Now?",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiState.tasksCompletedToday} done today",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    // Panic Button
                    IconButton(
                        onClick = {
                            if (uiState.isPanicMode) viewModel.deactivatePanicMode()
                            else viewModel.activatePanicMode()
                        }
                    ) {
                        Icon(
                            imageVector = if (uiState.isPanicMode) Icons.Default.Close else Icons.Default.Warning,
                            contentDescription = if (uiState.isPanicMode) "Exit Panic Mode" else "I Can't Start",
                            tint = if (uiState.isPanicMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (uiState.isPanicMode)
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                    else
                        MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Energy Level Slider
            EnergyLevelSlider(
                energyLevel = uiState.energyLevel,
                onEnergyChange = { viewModel.updateEnergyLevel(it) }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Main Content
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator()
                }
                uiState.currentSuggestion != null -> {
                    TaskSuggestionCard(
                        suggestion = uiState.currentSuggestion!!,
                        showMicroSteps = uiState.showMicroSteps,
                        currentMicroStep = uiState.currentMicroStep,
                        isPanicMode = uiState.isPanicMode,
                        onToggleMicroSteps = { viewModel.toggleMicroSteps() },
                        onNextMicroStep = { viewModel.nextMicroStep() },
                        onComplete = { viewModel.completeSuggestion() },
                        onSkip = { viewModel.skipSuggestion() }
                    )
                }
                else -> {
                    AllDoneState(onNavigateToQuickWins = onNavigateToQuickWins)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Bottom Navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                OutlinedButton(
                    onClick = onNavigateToSchedule
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View Schedule")
                }

                OutlinedButton(
                    onClick = onNavigateToQuickWins
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Quick Wins")
                }
            }
        }
    }
}

@Composable
private fun EnergyLevelSlider(
    energyLevel: Int,
    onEnergyChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Energy Level",
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = when (energyLevel) {
                    in 1..3 -> "Low"
                    in 4..6 -> "Medium"
                    else -> "High"
                },
                style = MaterialTheme.typography.labelMedium,
                color = when (energyLevel) {
                    in 1..3 -> MaterialTheme.colorScheme.error
                    in 4..6 -> OrangePrimary
                    else -> CategoryHealth
                }
            )
        }

        Slider(
            value = energyLevel.toFloat(),
            onValueChange = { onEnergyChange(it.toInt()) },
            valueRange = 1f..10f,
            steps = 8,
            colors = SliderDefaults.colors(
                thumbColor = when (energyLevel) {
                    in 1..3 -> MaterialTheme.colorScheme.error
                    in 4..6 -> OrangePrimary
                    else -> CategoryHealth
                },
                activeTrackColor = when (energyLevel) {
                    in 1..3 -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                    in 4..6 -> OrangePrimary.copy(alpha = 0.5f)
                    else -> CategoryHealth.copy(alpha = 0.5f)
                }
            )
        )
    }
}

@Composable
private fun TaskSuggestionCard(
    suggestion: SmartTaskSuggestion,
    showMicroSteps: Boolean,
    currentMicroStep: Int,
    isPanicMode: Boolean,
    onToggleMicroSteps: () -> Unit,
    onNextMicroStep: () -> Unit,
    onComplete: () -> Unit,
    onSkip: () -> Unit
) {
    val categoryColor = getCategoryColor(suggestion.category)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isPanicMode)
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
            else
                categoryColor.copy(alpha = 0.15f)
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Priority Badge
            PriorityBadge(priority = suggestion.priority)

            Spacer(modifier = Modifier.height(16.dp))

            // Category Icon
            Surface(
                modifier = Modifier.size(64.dp),
                shape = CircleShape,
                color = categoryColor.copy(alpha = 0.2f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = getCategoryIcon(suggestion.category),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = categoryColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Task Title
            Text(
                text = suggestion.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Reason / Description
            Text(
                text = suggestion.reason,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Time Estimate
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${suggestion.estimatedMinutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Micro-steps section
            if (suggestion.microSteps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))

                TextButton(onClick = onToggleMicroSteps) {
                    Text(if (showMicroSteps) "Hide Steps" else "Show Steps")
                    Icon(
                        imageVector = if (showMicroSteps) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }

                AnimatedVisibility(visible = showMicroSteps) {
                    MicroStepsList(
                        steps = suggestion.microSteps,
                        currentStep = currentMicroStep,
                        onNextStep = onNextMicroStep
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onSkip,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Different")
                }

                Button(
                    onClick = {
                        if (showMicroSteps && currentMicroStep < suggestion.microSteps.size - 1) {
                            onNextMicroStep()
                        } else {
                            onComplete()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = categoryColor
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (showMicroSteps && currentMicroStep < suggestion.microSteps.size - 1)
                            "Next Step"
                        else
                            "Done!"
                    )
                }
            }
        }
    }
}

@Composable
private fun PriorityBadge(priority: TaskPriority) {
    val (color, text) = when (priority) {
        TaskPriority.URGENT_IMPORTANT -> Pair(MaterialTheme.colorScheme.error, "DO NOW")
        TaskPriority.NOT_URGENT_IMPORTANT -> Pair(CategoryHealth, "IMPORTANT")
        TaskPriority.URGENT_NOT_IMPORTANT -> Pair(OrangePrimary, "QUICK")
        TaskPriority.NOT_URGENT_NOT_IMPORTANT -> Pair(MaterialTheme.colorScheme.outline, "OPTIONAL")
    }

    Surface(
        color = color.copy(alpha = 0.2f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MicroStepsList(
    steps: List<String>,
    currentStep: Int,
    onNextStep: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        steps.forEachIndexed { index, step ->
            val isComplete = index < currentStep
            val isCurrent = index == currentStep

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Step indicator
                Surface(
                    modifier = Modifier.size(24.dp),
                    shape = CircleShape,
                    color = when {
                        isComplete -> CategoryHealth
                        isCurrent -> OrangePrimary
                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isComplete) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color.White
                            )
                        } else {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = step,
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        isComplete -> MaterialTheme.colorScheme.onSurfaceVariant
                        isCurrent -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    },
                    fontWeight = if (isCurrent) FontWeight.Medium else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun AllDoneState(onNavigateToQuickWins: () -> Unit) {
    Column(
        modifier = Modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(80.dp),
            shape = CircleShape,
            color = CategoryHealth.copy(alpha = 0.2f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = CategoryHealth
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "You're all caught up!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "No urgent tasks right now. Want to build momentum with a Quick Win?",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onNavigateToQuickWins,
            colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
        ) {
            Icon(Icons.Default.Bolt, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Get Quick Win")
        }
    }
}

private fun getCategoryColor(category: TaskCategory): Color {
    return when (category) {
        TaskCategory.HEALTH -> CategoryHealth
        TaskCategory.FOOD -> CategoryFood
        TaskCategory.MONEY -> CategoryMoney
        TaskCategory.FITNESS -> CategoryFitness
        TaskCategory.HOME -> CategoryHome
        TaskCategory.PERSONAL -> CategoryPersonal
        TaskCategory.BUSINESS -> CategoryBusiness
        TaskCategory.GOLF -> CategoryGolf
    }
}

private fun getCategoryIcon(category: TaskCategory) = when (category) {
    TaskCategory.HEALTH -> Icons.Default.Favorite
    TaskCategory.FOOD -> Icons.Default.Restaurant
    TaskCategory.MONEY -> Icons.Default.AttachMoney
    TaskCategory.FITNESS -> Icons.Default.FitnessCenter
    TaskCategory.HOME -> Icons.Default.Home
    TaskCategory.PERSONAL -> Icons.Default.Person
    TaskCategory.BUSINESS -> Icons.Default.Business
    TaskCategory.GOLF -> Icons.Default.GolfCourse
}
