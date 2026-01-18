package com.tyson.milio.features.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tyson.milio.core.Constants
import com.tyson.milio.data.entities.WeatherCondition
import com.tyson.milio.services.WeatherService
import com.tyson.milio.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyScheduleScreen(
    viewModel: ScheduleViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.dayOfWeek,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = uiState.dateFormatted,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    // Refresh button
                    if (uiState.error != null) {
                        IconButton(onClick = { viewModel.refresh() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Retry loading schedule"
                            )
                        }
                    }
                    // Current time display
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = uiState.currentTime,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .semantics { contentDescription = "Current time: ${uiState.currentTime}" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = {
            // Show error as snackbar
            if (uiState.error != null) {
                Snackbar(
                    modifier = Modifier.padding(16.dp),
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text("Dismiss")
                        }
                    }
                ) {
                    Text(uiState.error ?: "An error occurred")
                }
            }
        }
    ) { paddingValues ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Loading schedule...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            uiState.error != null && uiState.scheduleBlocks.isEmpty() -> {
                // Full-screen error state when no data loaded
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = "Error",
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Failed to load schedule",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = uiState.error ?: "Unknown error",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = { viewModel.refresh() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Retry")
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    // Day selector row
                    DaySelectorRow(
                        days = uiState.availableDays,
                        selectedDayOffset = uiState.selectedDayOffset,
                        onDaySelected = { viewModel.selectDay(it) }
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 16.dp)
                    ) {
                        // Weather card (if available)
                        uiState.weather?.let { weather ->
                            item {
                                WeatherCard(
                                    weather = weather,
                                    hasOutdoorActivities = uiState.scheduleBlocks.any {
                                        viewModel.isOutdoorActivity(it.block.title)
                                    }
                                )
                            }
                        }

                        // Day type indicator
                        item {
                            DayTypeCard(
                                isGymDay = uiState.isGymDay,
                                workoutType = uiState.workoutType
                            )
                        }

                        // Quick stats row (only for today)
                        if (uiState.selectedDayOffset == 0) {
                            item {
                                QuickStatsRow(
                                    workHours = uiState.workHoursToday,
                                    workEarnings = uiState.workEarningsToday,
                                    streaks = uiState.streaks
                                )
                            }
                        }

                        // Free time slots (for future days)
                        if (uiState.freeTimeSlots.isNotEmpty() && uiState.selectedDayOffset > 0) {
                            item {
                                FreeTimeSlotsCard(
                                    slots = uiState.freeTimeSlots,
                                    formatTimeRange = viewModel::formatTimeRange
                                )
                            }
                        }

                        // Schedule blocks
                        item {
                            Text(
                                text = if (uiState.selectedDayOffset == 0) "Today's Schedule" else "Schedule",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                            )
                        }

                        itemsIndexed(uiState.scheduleBlocks) { index, blockWithStatus ->
                            ScheduleBlockCard(
                                blockWithStatus = blockWithStatus,
                                timeRange = viewModel.formatTimeRange(
                                    blockWithStatus.block.startTime,
                                    blockWithStatus.block.endTime
                                ),
                                categoryColor = viewModel.getCategoryColor(blockWithStatus.block.category),
                                isOutdoor = viewModel.isOutdoorActivity(blockWithStatus.block.title),
                                weatherWarning = if (viewModel.isOutdoorActivity(blockWithStatus.block.title))
                                    viewModel.getWeatherWarning() else null
                            )
                        }

                        // Bottom spacer
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DaySelectorRow(
    days: List<DayInfo>,
    selectedDayOffset: Int,
    onDaySelected: (Int) -> Unit
) {
    // Don't show if no days available
    if (days.isEmpty()) return

    val currentDay = days.getOrNull(selectedDayOffset) ?: days.first()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MilioPrimary.copy(alpha = 0.1f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Previous day button
            FilledIconButton(
                onClick = { onDaySelected(selectedDayOffset - 1) },
                enabled = selectedDayOffset > 0,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MilioPrimary,
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                )
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Previous day"
                )
            }

            // Current day display
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = currentDay?.dayName ?: "Today",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MilioPrimary
                )
                Text(
                    text = currentDay?.dateFormatted ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Weather icon if available
                currentDay?.weather?.let { weather ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = WeatherService.getWeatherEmoji(weather.condition),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${weather.temperatureHigh.toInt()}°",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (currentDay.hasWeatherWarning) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Weather warning",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Next day button
            FilledIconButton(
                onClick = { onDaySelected(selectedDayOffset + 1) },
                enabled = selectedDayOffset < days.size - 1,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MilioPrimary,
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                )
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Next day"
                )
            }
        }
    }
}

@Composable
private fun WeatherCard(
    weather: com.tyson.milio.data.entities.WeatherCache,
    hasOutdoorActivities: Boolean
) {
    val cancelReason = WeatherService.shouldCancelOutdoorActivity(weather)
    val hasWarning = hasOutdoorActivities && cancelReason != null

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (hasWarning)
                MaterialTheme.colorScheme.errorContainer
            else
                MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Weather icon
            Text(
                text = WeatherService.getWeatherEmoji(weather.condition),
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = WeatherService.getWeatherDescription(weather.condition),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "High: ${weather.temperatureHigh.toInt()}° / Low: ${weather.temperatureLow.toInt()}°",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (weather.precipitationChance > 0) {
                    Text(
                        text = "${weather.precipitationChance}% chance of rain",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Warning for outdoor activities
            if (hasWarning) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Weather warning",
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = cancelReason?.getMessage() ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun FreeTimeSlotsCard(
    slots: List<TimeSlot>,
    formatTimeRange: (String, String) -> String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = CategoryPersonal.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = CategoryPersonal,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Free Time Slots",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = CategoryPersonal
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            slots.forEach { slot ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatTimeRange(slot.startTime, slot.endTime),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "${slot.durationMinutes} min",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DayTypeCard(
    isGymDay: Boolean,
    workoutType: String?
) {
    val dayType = if (isGymDay) "Gym Day" else "Rest Day"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "$dayType: ${workoutType ?: if (isGymDay) "Workout" else "Extra Work hours available"}" },
        colors = CardDefaults.cardColors(
            containerColor = if (isGymDay) CategoryFitness.copy(alpha = 0.15f) else CategoryMoney.copy(alpha = 0.15f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isGymDay) Icons.Default.FitnessCenter else Icons.Default.DirectionsCar,
                contentDescription = if (isGymDay) "Gym day icon" else "Driving day icon",
                tint = if (isGymDay) CategoryFitness else CategoryMoney,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = if (isGymDay) "GYM DAY" else "REST DAY",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isGymDay) CategoryFitness else CategoryMoney
                )
                Text(
                    text = if (isGymDay) workoutType ?: "Workout" else "Extra Work hours available",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuickStatsRow(
    workHours: Double,
    workEarnings: Double,
    streaks: Map<String, Int>
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Work earnings today
        StatCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.AttachMoney,
            iconColor = CategoryMoney,
            title = "Today",
            value = "$${String.format("%.0f", workEarnings)}",
            subtitle = "${String.format("%.1f", workHours)} hrs",
            contentDescriptionText = "Today's earnings: $${String.format("%.0f", workEarnings)}, ${String.format("%.1f", workHours)} hours"
        )

        // Medication streak
        val medStreak = streaks[Constants.Habits.MEDICATION] ?: 0
        StatCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.LocalFireDepartment,
            iconColor = StreakFire,
            title = "Meds",
            value = "$medStreak",
            subtitle = "day streak",
            contentDescriptionText = "Medication streak: $medStreak days"
        )

        // Workout streak
        val workoutStreak = streaks[Constants.Habits.WORKOUT] ?: 0
        StatCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.FitnessCenter,
            iconColor = CategoryFitness,
            title = "Gym",
            value = "$workoutStreak",
            subtitle = "day streak",
            contentDescriptionText = "Gym streak: $workoutStreak days"
        )
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    title: String,
    value: String,
    subtitle: String,
    contentDescriptionText: String
) {
    Card(
        modifier = modifier.semantics { contentDescription = contentDescriptionText },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ScheduleBlockCard(
    blockWithStatus: ScheduleBlockWithStatus,
    timeRange: String,
    categoryColor: Color,
    isOutdoor: Boolean = false,
    weatherWarning: String? = null
) {
    val block = blockWithStatus.block
    val isCurrentBlock = blockWithStatus.isCurrentBlock
    val status = blockWithStatus.status

    val backgroundColor = when {
        weatherWarning != null && isOutdoor -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
        isCurrentBlock -> categoryColor.copy(alpha = 0.2f)
        status == BlockStatus.COMPLETED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.surface
    }

    val borderColor = if (isCurrentBlock) categoryColor else Color.Transparent

    val statusText = when (status) {
        BlockStatus.COMPLETED -> "Completed"
        BlockStatus.CURRENT -> "In progress"
        BlockStatus.UPCOMING -> "Upcoming"
        BlockStatus.SKIPPED -> "Skipped"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "${block.title}, $timeRange, $statusText" },
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        border = if (isCurrentBlock) {
            androidx.compose.foundation.BorderStroke(2.dp, borderColor)
        } else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Category indicator
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(categoryColor)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Content
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = block.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isCurrentBlock) FontWeight.Bold else FontWeight.Medium,
                        color = if (status == BlockStatus.COMPLETED) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (isCurrentBlock) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = categoryColor,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "NOW",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    // Weather warning badge
                    if (isOutdoor && weatherWarning != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.error,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Weather",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = timeRange,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!block.notes.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = block.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = categoryColor
                    )
                }
                // Weather warning message
                if (isOutdoor && weatherWarning != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = weatherWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Status icon
            Icon(
                imageVector = when (status) {
                    BlockStatus.COMPLETED -> Icons.Default.CheckCircle
                    BlockStatus.CURRENT -> Icons.Default.PlayCircle
                    BlockStatus.UPCOMING -> Icons.Default.Schedule
                    BlockStatus.SKIPPED -> Icons.Default.Cancel
                },
                contentDescription = statusText,
                tint = when (status) {
                    BlockStatus.COMPLETED -> StatusCompleted
                    BlockStatus.CURRENT -> categoryColor
                    BlockStatus.UPCOMING -> StatusPending
                    BlockStatus.SKIPPED -> StatusSkipped
                },
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
