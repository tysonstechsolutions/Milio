package com.tyson.milio.features.settings

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tyson.milio.services.*
import com.tyson.milio.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PowerUserSettingsScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current

    // Service states
    val isNotificationServiceEnabled = remember { mutableStateOf(isNotificationListenerEnabled(context)) }
    val isAccessibilityEnabled by remember { mutableStateOf(false) }
    var isDrivingMode by remember { mutableStateOf(false) }

    // Collect automations
    val automations = emptyList<Automation>()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Power User Settings") },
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
            // Service Status Section
            item {
                SectionHeader(title = "System Services")
            }

            item {
                ServiceCard(
                    icon = Icons.Default.Notifications,
                    title = "Notification Access",
                    description = "Read and manage all notifications",
                    isEnabled = isNotificationServiceEnabled.value,
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }
                )
            }

            item {
                ServiceCard(
                    icon = Icons.Default.Accessibility,
                    title = "Accessibility Service",
                    description = "Screen reading and UI automation",
                    isEnabled = isAccessibilityEnabled,
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                )
            }

            item {
                ServiceCard(
                    icon = Icons.Default.AdminPanelSettings,
                    title = "Device Admin",
                    description = "Lock device and enforce focus mode",
                    isEnabled = false,
                    onClick = {
                        // context.startActivity(DeviceControlManager.getInstance(context).getDeviceAdminIntent())
                    }
                )
            }

            // Driving Mode Section
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(title = "Driving Mode")
            }

            item {
                SettingsToggleCard(
                    icon = Icons.Default.DirectionsCar,
                    title = "Driving Mode",
                    description = "Auto-respond to calls/texts while driving",
                    isChecked = isDrivingMode,
                    onCheckedChange = { }
                )
            }

            item {
                SettingsToggleCard(
                    icon = Icons.Default.Reply,
                    title = "Auto-Respond",
                    description = "Send automatic reply when driving",
                    isChecked = false,
                    onCheckedChange = { }
                )
            }

            // Focus Mode Section
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(title = "Focus & App Control")
            }

            item {
                SettingsToggleCard(
                    icon = Icons.Default.Block,
                    title = "Block Spam Calls/Texts",
                    description = "Filter out toll-free and spam numbers",
                    isChecked = false,
                    onCheckedChange = { }
                )
            }

            item {
                SettingsInfoCard(
                    icon = Icons.Default.Timer,
                    title = "App Time Limits",
                    description = "Social media: 30 min/day each\nYouTube: 60 min/day",
                    onClick = { /* TODO: Open detailed settings */ }
                )
            }

            // Work Integration Section
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(title = "Work Integration")
            }

            item {
                SettingsToggleCard(
                    icon = Icons.Default.Search,
                    title = "Auto-Analyze Offers",
                    description = "Automatically analyze Work offers on screen",
                    isChecked = false,
                    onCheckedChange = { }
                )
            }

            item {
                SettingsToggleCard(
                    icon = Icons.Default.AutoAwesome,
                    title = "Auto-Accept Good Offers",
                    description = "Automatically accept offers above \$20/hr",
                    isChecked = false,
                    onCheckedChange = { }
                )
            }

            // Automations Section
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(title = "Automations")
            }

            items(automations) { automation ->
                AutomationCard(
                    automation = automation,
                    onToggle = {
                        //AutomationEngine.getInstance(context).toggleAutomation(automation.id)
                    }
                )
            }

            // Permissions Info Section
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(title = "Required Permissions")
            }

            item {
                PermissionsInfoCard(context)
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MilioPrimary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp, top = 8.dp)
    )
}

@Composable
private fun ServiceCard(
    icon: ImageVector,
    title: String,
    description: String,
    isEnabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isEnabled) CategoryMoney.copy(alpha = 0.1f)
            else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
        )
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
                tint = if (isEnabled) CategoryMoney else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = if (isEnabled) CategoryMoney else MaterialTheme.colorScheme.error,
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = if (isEnabled) "Enabled" else "Disabled",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleCard(
    icon: ImageVector,
    title: String,
    description: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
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
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = isChecked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
private fun SettingsInfoCard(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
                    text = description,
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
}

@Composable
private fun AutomationCard(
    automation: Automation,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AutoFixHigh,
                contentDescription = null,
                tint = if (automation.isEnabled) MilioPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = automation.name,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = automation.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = automation.isEnabled,
                onCheckedChange = { onToggle() }
            )
        }
    }
}

@Composable
private fun PermissionsInfoCard(context: Context) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Sideloaded Power Features",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = """
                    Since Milio is sideloaded, it can access:

                    • Read ALL notifications
                    • Control other apps via accessibility
                    • Lock your device
                    • Intercept SMS/calls
                    • Background location tracking
                    • Screen capture for Work analysis
                    • Usage stats for app time limits

                    These features require manual permission grants in Settings.
                """.trimIndent(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Check if notification listener service is enabled.
 */
private fun isNotificationListenerEnabled(context: Context): Boolean {
    val packageName = context.packageName
    val flat = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    )
    if (!TextUtils.isEmpty(flat)) {
        val names = flat.split(":")
        for (name in names) {
            val cn = ComponentName.unflattenFromString(name)
            if (cn != null && cn.packageName == packageName) {
                return true
            }
        }
    }
    return false
}
