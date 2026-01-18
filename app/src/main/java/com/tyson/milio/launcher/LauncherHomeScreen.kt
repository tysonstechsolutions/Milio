package com.tyson.milio.launcher

import android.graphics.drawable.Drawable
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import com.tyson.milio.ai.CoordinatorAgent
import com.tyson.milio.data.entities.ScheduleBlock
import com.tyson.milio.services.MilioNotificationService
import com.tyson.milio.services.NotificationInfo
import com.tyson.milio.ui.theme.*

@Composable
fun LauncherHomeScreen(
    viewModel: LauncherViewModel = hiltViewModel(),
    onNavigateToChat: () -> Unit = {},
    onNavigateToSchedule: () -> Unit = {},
    onNavigateToMoney: () -> Unit = {},
    onNavigateToWork: () -> Unit = {},
    onNavigateToQuickWins: () -> Unit = {},
    onNavigateToCleaning: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var showMedicationDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Notification state
    val notifications by MilioNotificationService.notifications.collectAsState()
    val isNotificationServiceConnected by MilioNotificationService.isConnected.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground) // Deep Black
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp), // More spacing for clean look
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Goal Progress Arc (The "Why")
            GoalProgressArc(
                currentAmount = uiState.savingsBucket, // Just using savings as proxy for now
                targetAmount = 100000.0, // RV Goal
                modifier = Modifier.padding(top = 32.dp)
            )

            // 2. "The One Thing" Hero Card (The "What Now")
            val oneThing = uiState.oneThing
            if (oneThing != null) {
                // Determine alternative action based on current recommendation
                val (altLabel, altAction) = when (oneThing.actionType) {
                    CoordinatorAgent.ActionType.START_WORK -> Pair("Quick Win / Clean Instead") {
                        onNavigateToQuickWins()
                    }
                    CoordinatorAgent.ActionType.CALL_LEAD,
                    CoordinatorAgent.ActionType.GENERATE_LEADS -> Pair("Not Now - Do Cleaning") {
                        onNavigateToCleaning()
                    }
                    else -> Pair<String?, () -> Unit>(null, {})
                }

                OneThingCard(
                    recommendation = oneThing,
                    onClick = {
                        // Handle action based on type
                        when (oneThing.actionType) {
                            CoordinatorAgent.ActionType.PAY_BILL -> onNavigateToMoney()
                            CoordinatorAgent.ActionType.START_WORK -> onNavigateToWork()
                            CoordinatorAgent.ActionType.CALL_LEAD -> onNavigateToChat() // Open chat to discuss lead
                            CoordinatorAgent.ActionType.TAKE_MEDS -> showMedicationDialog = true
                            CoordinatorAgent.ActionType.GENERATE_LEADS -> onNavigateToChat() // Ask Milio for leads
                            CoordinatorAgent.ActionType.GOAL_CHECK -> onNavigateToMoney()
                            CoordinatorAgent.ActionType.NONE -> onNavigateToSchedule()
                        }
                    },
                    onAlternativeClick = if (altLabel != null) altAction else null,
                    alternativeLabel = altLabel
                )
            } else {
                // Fallback if no recommendation
                Text(
                    text = "All systems nominal.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 3. Quick Actions Grid (2x2)
            QuickActionsGrid(
                onChatClick = onNavigateToChat,
                onScheduleClick = onNavigateToSchedule,
                onMoneyClick = onNavigateToMoney,
                onWorkClick = onNavigateToWork
            )

            // 4. Notification Summary (Subtle)
            if (isNotificationServiceConnected && notifications.isNotEmpty()) {
                val priorityCount = notifications.count { it.isPriority }
                if (priorityCount > 0) {
                    Text(
                        text = "$priorityCount priority alerts",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrangePrimary
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // 5. Dock (Favorite Apps) at bottom
            if (uiState.dockApps.isNotEmpty()) {
                DockBar(
                    apps = uiState.dockApps,
                    onAppClick = { viewModel.launchApp(it.packageName) }
                )
            }
        }
    }

    // Medication Log Dialog
    if (showMedicationDialog) {
        AlertDialog(
            onDismissRequest = { showMedicationDialog = false },
            title = {
                Text(
                    "Log Medication",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("Have you taken your medication today?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.logMedicationTaken()
                        showMedicationDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrangePrimary
                    )
                ) {
                    Text("Yes, Taken!")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMedicationDialog = false }) {
                    Text("Not Yet")
                }
            }
        )
    }
}

@Composable
fun GoalProgressArc(
    currentAmount: Double,
    targetAmount: Double,
    modifier: Modifier = Modifier
) {
    val progress = (currentAmount / targetAmount).toFloat().coerceIn(0f, 1f)
    
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(200.dp)
    ) {
        Canvas(modifier = Modifier.size(180.dp)) {
            // Background Arc
            drawArc(
                color = Color.DarkGray.copy(alpha = 0.3f),
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                style = Stroke(width = 15.dp.toPx(), cap = StrokeCap.Round)
            )
            // Progress Arc
            drawArc(
                brush = Brush.horizontalGradient(
                    colors = listOf(OrangeSecondary, OrangePrimary, OrangeTertiary)
                ),
                startAngle = 140f,
                sweepAngle = 260f * progress,
                useCenter = false,
                style = Stroke(width = 15.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "RV FUND",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$${String.format("%.0f", currentAmount)} / $${String.format("%.0f", targetAmount/1000)}k",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun OneThingCard(
    recommendation: CoordinatorAgent.Recommendation,
    onClick: () -> Unit,
    onAlternativeClick: (() -> Unit)? = null,
    alternativeLabel: String? = null
) {
    val borderColor = when(recommendation.priority) {
        CoordinatorAgent.Priority.CRITICAL -> Color.Red
        CoordinatorAgent.Priority.HIGH -> OrangePrimary
        else -> MaterialTheme.colorScheme.outline
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = DarkSurface
        ),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "NEXT ACTION",
                style = MaterialTheme.typography.labelSmall,
                color = borderColor,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = recommendation.title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = recommendation.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = borderColor
                ),
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text(recommendation.actionLabel.uppercase())
            }

            // Alternative action for when user can't do the main task
            if (onAlternativeClick != null && alternativeLabel != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onAlternativeClick,
                    modifier = Modifier.fillMaxWidth(0.8f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(alternativeLabel)
                }
            }
        }
    }
}

@Composable
fun QuickActionsGrid(
    onChatClick: () -> Unit,
    onScheduleClick: () -> Unit,
    onMoneyClick: () -> Unit,
    onWorkClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickActionButton(
                icon = Icons.Default.Chat,
                label = "Milio",
                onClick = onChatClick,
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                icon = Icons.Default.CalendarToday,
                label = "Schedule",
                onClick = onScheduleClick,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickActionButton(
                icon = Icons.Default.AttachMoney,
                label = "Finance",
                onClick = onMoneyClick,
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                icon = Icons.Default.DirectionsCar,
                label = "Work",
                onClick = onWorkClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun QuickActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(80.dp),
        colors = CardDefaults.cardColors(
            containerColor = DarkSurface
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DockBar(
    apps: List<AppInfo>,
    onAppClick: (AppInfo) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = DarkSurface.copy(alpha = 0.8f)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            apps.take(5).forEach { app ->
                DockAppIcon(
                    app = app,
                    onClick = { onAppClick(app) }
                )
            }
        }
    }
}

@Composable
private fun DockAppIcon(
    app: AppInfo,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = BitmapPainter(app.icon.toBitmap(64, 64).asImageBitmap()),
            contentDescription = app.appName,
            modifier = Modifier.size(44.dp)
        )
    }
}
