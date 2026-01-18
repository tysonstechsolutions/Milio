package com.tyson.milio.features.features

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tyson.milio.services.*
import com.tyson.milio.ui.theme.*

/**
 * Comprehensive features page showing all Milio capabilities with toggles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeaturesScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current

    // Feature states
    var focusModeEnabled by remember { mutableStateOf(true) }
    var drivingModeEnabled by remember { mutableStateOf(false) }
    var autoRespondEnabled by remember { mutableStateOf(true) }
    var blockSpamEnabled by remember { mutableStateOf(true) }
    var autoAnalyzeWorkEnabled by remember { mutableStateOf(false) }
    var autoAcceptOffersEnabled by remember { mutableStateOf(false) }
    var weatherAlertsEnabled by remember { mutableStateOf(true) }
    var taskVerificationEnabled by remember { mutableStateOf(true) }

    // Service states
    val isNotificationConnected by remember { mutableStateOf(false) }
    val isAccessibilityConnected by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Features") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Launcher Features
            item {
                FeatureSection(title = "Launcher", icon = Icons.Default.Home)
            }

            item {
                FeatureCard {
                    FeatureToggle(
                        icon = Icons.Default.Dashboard,
                        title = "Home Screen Dashboard",
                        description = "Three Buckets money view, schedule, streaks",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.Apps,
                        title = "App Drawer",
                        description = "Swipe down for all apps with usage predictions",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.Shield,
                        title = "Focus Mode",
                        description = "Friction overlays for distracting apps",
                        isEnabled = focusModeEnabled,
                        onToggle = { focusModeEnabled = it }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.Timer,
                        title = "Screen Time Tracking",
                        description = "Track daily app usage via UsageStatsManager",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                }
            }

            // Schedule Features
            item {
                Spacer(modifier = Modifier.height(8.dp))
                FeatureSection(title = "Schedule & Tasks", icon = Icons.Default.CalendarToday)
            }

            item {
                FeatureCard {
                    FeatureToggle(
                        icon = Icons.Default.ViewWeek,
                        title = "Multi-Day View",
                        description = "See upcoming days to plan ahead",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.CheckCircle,
                        title = "Task Verification",
                        description = "Photo/location proof for task completion",
                        isEnabled = taskVerificationEnabled,
                        onToggle = { taskVerificationEnabled = it }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.Cloud,
                        title = "Weather Integration",
                        description = "Auto-cancel outdoor activities when raining",
                        isEnabled = weatherAlertsEnabled,
                        onToggle = { weatherAlertsEnabled = it }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.LocalFireDepartment,
                        title = "Streak Tracking",
                        description = "Track habits with fire streak counters",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                }
            }

            // Work Features
            item {
                Spacer(modifier = Modifier.height(8.dp))
                FeatureSection(title = "Work Driving", icon = Icons.Default.DirectionsCar)
            }

            item {
                FeatureCard {
                    FeatureToggle(
                        icon = Icons.Default.Visibility,
                        title = "Floating Assistant",
                        description = "Bubble overlay for hands-free help",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.Search,
                        title = "Auto-Analyze Offers",
                        description = "Read Work screen and calculate $/hr",
                        isEnabled = autoAnalyzeWorkEnabled,
                        onToggle = {
                            autoAnalyzeWorkEnabled = it
                            //MilioAccessibilityService.autoAnalyzeWorkOffers = it
                        },
                        requiresService = !isAccessibilityConnected,
                        serviceLabel = "Accessibility"
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.AutoAwesome,
                        title = "Auto-Accept Good Offers",
                        description = "Accept offers above \$20/hr automatically",
                        isEnabled = autoAcceptOffersEnabled,
                        onToggle = {
                            autoAcceptOffersEnabled = it
                            //MilioAccessibilityService.autoAcceptGoodOffers = it
                        },
                        requiresService = !isAccessibilityConnected,
                        serviceLabel = "Accessibility"
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.DirectionsCar,
                        title = "Driving Mode",
                        description = "Auto-respond to calls/texts while delivering",
                        isEnabled = drivingModeEnabled,
                        onToggle = {
                            drivingModeEnabled = it
                            //SmsCallManager.setDrivingMode(it)
                        }
                    )
                }
            }

            // Communication Features
            item {
                Spacer(modifier = Modifier.height(8.dp))
                FeatureSection(title = "Communication", icon = Icons.Default.Message)
            }

            item {
                FeatureCard {
                    FeatureToggle(
                        icon = Icons.Default.Reply,
                        title = "Auto-Respond",
                        description = "\"I'm driving\" reply to texts during Work",
                        isEnabled = autoRespondEnabled,
                        onToggle = {
                            autoRespondEnabled = it
                            //SmsCallManager.autoRespondEnabled = it
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.Block,
                        title = "Spam Blocking",
                        description = "Block toll-free and spam numbers",
                        isEnabled = blockSpamEnabled,
                        onToggle = {
                            blockSpamEnabled = it
                            //SmsCallManager.blockSpamEnabled = it
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.Notifications,
                        title = "Notification Management",
                        description = "Smart sorting and auto-dismiss junk",
                        isEnabled = isNotificationConnected,
                        requiresService = !isNotificationConnected,
                        serviceLabel = "Notification Access",
                        onServiceClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    )
                }
            }

            // Money Features
            item {
                Spacer(modifier = Modifier.height(8.dp))
                FeatureSection(title = "Money Management", icon = Icons.Default.AttachMoney)
            }

            item {
                FeatureCard {
                    FeatureToggle(
                        icon = Icons.Default.AccountBalance,
                        title = "Three Buckets System",
                        description = "Bills, Savings, Spending visualization",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.Receipt,
                        title = "Receipt Scanning",
                        description = "Claude extracts data from photos",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.Payments,
                        title = "Auto-Pay Bills",
                        description = "Track bill due dates and auto-allocate",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                }
            }

            // Automation Features
            item {
                Spacer(modifier = Modifier.height(8.dp))
                FeatureSection(title = "Automations", icon = Icons.Default.AutoFixHigh)
            }

            item {
                FeatureCard {
                    FeatureToggle(
                        icon = Icons.Default.LocationOn,
                        title = "Location Triggers",
                        description = "Actions when arriving/leaving places",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.Schedule,
                        title = "Time-Based Triggers",
                        description = "Bedtime lock, morning routine, etc.",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.BatteryChargingFull,
                        title = "Battery Triggers",
                        description = "Actions on low battery",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.Celebration,
                        title = "Goal Triggers",
                        description = "Celebrate when hitting Work goals",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                }
            }

            // Device Control Features
            item {
                Spacer(modifier = Modifier.height(8.dp))
                FeatureSection(title = "Device Control", icon = Icons.Default.PhoneAndroid)
            }

            item {
                FeatureCard {
                    FeatureToggle(
                        icon = Icons.Default.Lock,
                        title = "Bedtime Lock",
                        description = "Lock device at scheduled time",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.Timer,
                        title = "App Time Limits",
                        description = "30 min/day for social media",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.BrightnessAuto,
                        title = "Brightness Control",
                        description = "Auto-adjust based on battery",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                }
            }

            // AI Features
            item {
                Spacer(modifier = Modifier.height(8.dp))
                FeatureSection(title = "AI Assistant", icon = Icons.Default.Psychology)
            }

            item {
                FeatureCard {
                    FeatureToggle(
                        icon = Icons.Default.Chat,
                        title = "Milio Chat",
                        description = "Talk to Claude for help and planning",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.Mic,
                        title = "Voice Commands",
                        description = "\"Hey Milio, look at my screen\"",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FeatureToggle(
                        icon = Icons.Default.CameraAlt,
                        title = "Screen Analysis",
                        description = "Capture and analyze any screen",
                        isEnabled = true,
                        isAlwaysOn = true
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun FeatureSection(
    title: String,
    icon: ImageVector
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp, top = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MilioPrimary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MilioPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FeatureCard(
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
private fun FeatureToggle(
    icon: ImageVector,
    title: String,
    description: String,
    isEnabled: Boolean,
    isAlwaysOn: Boolean = false,
    onToggle: ((Boolean) -> Unit)? = null,
    requiresService: Boolean = false,
    serviceLabel: String = "",
    onServiceClick: (() -> Unit)? = null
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
            tint = if (isEnabled) MilioPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (requiresService) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = { onServiceClick?.invoke() },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = "Enable $serviceLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        if (isAlwaysOn) {
            Surface(
                color = CategoryMoney.copy(alpha = 0.2f),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = "Always On",
                    style = MaterialTheme.typography.labelSmall,
                    color = CategoryMoney,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        } else if (!requiresService && onToggle != null) {
            Switch(
                checked = isEnabled,
                onCheckedChange = onToggle
            )
        } else if (requiresService) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = "Disabled",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
