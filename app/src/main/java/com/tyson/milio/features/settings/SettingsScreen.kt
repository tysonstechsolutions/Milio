package com.tyson.milio.features.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tyson.milio.overlay.MilioOverlayService
import com.tyson.milio.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val settings = uiState.settings
    val context = LocalContext.current

    var hourlyRateInput by remember(settings.workHourlyRate) {
        mutableStateOf(settings.workHourlyRate.toString())
    }

    // Check if overlay permission is granted
    var hasOverlayPermission by remember {
        mutableStateOf(Settings.canDrawOverlays(context))
    }

    // Screen capture permission launcher
    val projectionManager = remember {
        context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    }
    val screenCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            MilioOverlayService.mediaProjectionIntent = result.data
            MilioOverlayService.resultCode = result.resultCode
            MilioOverlayService.startService(context)
        }
    }

    // Overlay permission launcher
    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        hasOverlayPermission = Settings.canDrawOverlays(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = {
            if (uiState.message != null) {
                Snackbar(
                    modifier = Modifier.padding(16.dp),
                    action = {
                        TextButton(onClick = { viewModel.clearMessage() }) {
                            Text("OK")
                        }
                    }
                ) {
                    Text(uiState.message ?: "")
                }
            }
        }
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Work Driving Section
                item {
                    SettingsSection(title = "Work Driving")
                }

                item {
                    SettingsCard {
                        SettingsClickableItem(
                            icon = Icons.Default.AttachMoney,
                            title = "Hourly Rate",
                            subtitle = "$${String.format("%.2f", settings.workHourlyRate)}/hour",
                            onClick = { viewModel.showRateDialog() }
                        )
                    }
                }

                // Overlay Assistant Section
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSection(title = "Work Assistant")
                }

                item {
                    SettingsCard {
                        Column {
                            // Enable overlay
                            SettingsClickableItem(
                                icon = Icons.Default.Visibility,
                                title = "Enable Floating Assistant",
                                subtitle = if (hasOverlayPermission) "Tap to start assistant" else "Grant overlay permission first",
                                onClick = {
                                    if (!hasOverlayPermission) {
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                        overlayPermissionLauncher.launch(intent)
                                    } else {
                                        // Request screen capture permission
                                        screenCaptureLauncher.launch(projectionManager.createScreenCaptureIntent())
                                    }
                                }
                            )

                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                            // Info text
                            Text(
                                text = "When enabled, a floating Milio bubble appears on screen. " +
                                       "Tap it while in the Work app and say 'look at my screen' to get offer recommendations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                // Notifications Section
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSection(title = "Notifications")
                }

                item {
                    SettingsCard {
                        SettingsSwitchItem(
                            icon = Icons.Default.Notifications,
                            title = "Enable Notifications",
                            subtitle = "Receive reminders and alerts",
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { viewModel.toggleNotifications(it) }
                        )

                        if (settings.notificationsEnabled) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                            SettingsSwitchItem(
                                icon = Icons.Default.Medication,
                                title = "Medication Reminders",
                                subtitle = "Daily at ${settings.medicationReminderTime}",
                                checked = settings.medicationRemindersEnabled,
                                onCheckedChange = { viewModel.toggleMedicationReminders(it) }
                            )

                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                            SettingsSwitchItem(
                                icon = Icons.Default.Schedule,
                                title = "Schedule Reminders",
                                subtitle = "Get notified of upcoming blocks",
                                checked = settings.scheduleRemindersEnabled,
                                onCheckedChange = { viewModel.toggleScheduleReminders(it) }
                            )

                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                            SettingsSwitchItem(
                                icon = Icons.Default.LocalFireDepartment,
                                title = "Streak Alerts",
                                subtitle = "Don't break your streak!",
                                checked = settings.streakAlertsEnabled,
                                onCheckedChange = { viewModel.toggleStreakAlerts(it) }
                            )
                        }
                    }
                }

                // Gym Days Section
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSection(title = "Gym Days")
                }

                item {
                    SettingsCard {
                        GymDaysSelector(
                            selectedDays = settings.gymDays,
                            onDayToggle = { viewModel.toggleGymDay(it) }
                        )
                    }
                }

                // Appearance Section
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSection(title = "Appearance")
                }

                item {
                    SettingsCard {
                        DarkModeSelector(
                            darkModeEnabled = settings.darkModeEnabled,
                            onSelect = { viewModel.updateDarkMode(it) }
                        )
                    }
                }

                // App Info
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSection(title = "About")
                }

                item {
                    SettingsCard {
                        SettingsClickableItem(
                            icon = Icons.Default.Info,
                            title = "Milio",
                            subtitle = "Version 1.0.0",
                            onClick = { }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        // Rate dialog
        if (uiState.showRateDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.hideRateDialog() },
                title = { Text("Set Hourly Rate") },
                text = {
                    OutlinedTextField(
                        value = hourlyRateInput,
                        onValueChange = { hourlyRateInput = it },
                        label = { Text("Rate ($/hour)") },
                        prefix = { Text("$") },
                        singleLine = true
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            hourlyRateInput.toDoubleOrNull()?.let {
                                viewModel.updateWorkHourlyRate(it)
                            }
                        }
                    ) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.hideRateDialog() }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun SettingsSection(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MilioPrimary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
    )
}

@Composable
private fun SettingsCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsSwitchItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsClickableItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = false,
                onClick = onClick,
                role = Role.Button
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GymDaysSelector(
    selectedDays: Set<Int>,
    onDayToggle: (Int) -> Unit
) {
    val days = listOf(
        0 to "Sun",
        1 to "Mon",
        2 to "Tue",
        3 to "Wed",
        4 to "Thu",
        5 to "Fri",
        6 to "Sat"
    )

    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = "Select your gym days",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { (dayIndex, label) ->
                val isSelected = selectedDays.contains(dayIndex)
                FilterChip(
                    selected = isSelected,
                    onClick = { onDayToggle(dayIndex) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CategoryFitness.copy(alpha = 0.2f),
                        selectedLabelColor = CategoryFitness
                    )
                )
            }
        }
    }
}

@Composable
private fun DarkModeSelector(
    darkModeEnabled: Boolean?,
    onSelect: (Boolean?) -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = "Theme",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = darkModeEnabled == null,
                onClick = { onSelect(null) },
                label = { Text("System") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = darkModeEnabled == false,
                onClick = { onSelect(false) },
                label = { Text("Light") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = darkModeEnabled == true,
                onClick = { onSelect(true) },
                label = { Text("Dark") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
