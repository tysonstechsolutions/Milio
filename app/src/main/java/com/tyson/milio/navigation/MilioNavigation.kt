package com.tyson.milio.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tyson.milio.features.business.ProspectScreen
import com.tyson.milio.features.chat.ChatScreen
import com.tyson.milio.features.cleaning.CleaningScreen
import com.tyson.milio.features.finance.FinanceScreen
import com.tyson.milio.features.focus.FocusScreen
import com.tyson.milio.features.quickwins.QuickWinsScreen
import com.tyson.milio.features.schedule.DailyScheduleScreen
import com.tyson.milio.features.settings.SettingsScreen
import com.tyson.milio.features.shopping.ChecklistScreen
import com.tyson.milio.features.work.WorkScreen
import com.tyson.milio.features.banking.BankingScreen
import com.tyson.milio.features.receipts.ReceiptsScreen
import com.tyson.milio.features.settings.PowerUserSettingsScreen
import com.tyson.milio.features.features.FeaturesScreen
import com.tyson.milio.features.ideas.IdeasScreen
import com.tyson.milio.features.reading.ReadingScreen
import com.tyson.milio.launcher.AppDrawerScreen
import com.tyson.milio.launcher.LauncherHomeScreen

sealed class NavGroup(val title: String) {
    data object Personal : NavGroup("Personal")
    data object Productivity : NavGroup("Productivity")
    data object App : NavGroup("App")
}

sealed class Screen(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val group: NavGroup? = null,
    val description: String? = null
) {
    // Launcher Home Screen (when used as device launcher)
    data object Launcher : Screen(
        route = "launcher",
        title = "Focus",
        selectedIcon = Icons.Filled.Bolt,
        unselectedIcon = Icons.Outlined.Bolt
    )

    // App Drawer (home button destination)
    data object AppDrawer : Screen(
        route = "app_drawer",
        title = "Apps",
        selectedIcon = Icons.Filled.Apps,
        unselectedIcon = Icons.Outlined.Apps
    )

    // Main bottom navigation items
    data object Chat : Screen(
        route = "chat",
        title = "Milio",
        selectedIcon = Icons.Filled.Chat,
        unselectedIcon = Icons.Outlined.Chat
    )

    data object Schedule : Screen(
        route = "schedule",
        title = "Today",
        selectedIcon = Icons.Filled.CalendarToday,
        unselectedIcon = Icons.Outlined.CalendarToday
    )

    data object Work : Screen(
        route = "work",
        title = "Work",
        selectedIcon = Icons.Filled.DirectionsCar,
        unselectedIcon = Icons.Outlined.DirectionsCar
    )

    data object More : Screen(
        route = "more",
        title = "More",
        selectedIcon = Icons.Filled.Menu,
        unselectedIcon = Icons.Outlined.Menu
    )

    // Secondary screens (accessible from More)
    data object Focus : Screen("focus", "Focus", Icons.Filled.Psychology, Icons.Outlined.Psychology, NavGroup.Personal, "Tools for when your brain won't cooperate")
    data object Finance : Screen("finance", "Money", Icons.Filled.AttachMoney, Icons.Outlined.AttachMoney, NavGroup.Productivity, "Auto-pay bills, savings buckets, bank connection")
    data object Shopping : Screen("shopping", "Inventory", Icons.Filled.Checklist, Icons.Outlined.Checklist, NavGroup.Personal, "Checklist of items you need - shopping list")
    data object Cleaning : Screen("cleaning", "Cleaning", Icons.Filled.CleaningServices, Icons.Outlined.CleaningServices, NavGroup.Personal, "Daily cleaning tasks and checklists")
    data object QuickWins : Screen("quickwins", "Quick Wins", Icons.Filled.Bolt, Icons.Outlined.Bolt, NavGroup.Personal, "Quick 2-minute tasks for momentum")
    data object Business : Screen("business", "Business", Icons.Filled.Business, Icons.Outlined.Business, NavGroup.Productivity, "Manage prospects for Tyson's Tech Solutions")
    data object Settings : Screen("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, NavGroup.App, "App settings and preferences")
    data object Receipts : Screen("receipts", "Receipts", Icons.Filled.Receipt, Icons.Outlined.Receipt, NavGroup.Productivity, "Scan receipts - Claude extracts the data")
    data object PowerUser : Screen("power_user", "Power User", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, NavGroup.App, "Notification control, accessibility, automations")
    data object Features : Screen("features", "Features", Icons.Filled.Tune, Icons.Outlined.Tune, NavGroup.App, "Toggle all Milio features on/off")
    data object Ideas : Screen("ideas", "Ideas", Icons.Filled.Lightbulb, Icons.Outlined.Lightbulb, NavGroup.App, "Capture feature ideas for Claude to implement")
    data object Reading : Screen("reading", "Reading", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, NavGroup.Personal, "Track books, pages, and reading streaks")
}

// Main bottom navigation tabs (when used as launcher)
val launcherNavItems = listOf(
    Screen.AppDrawer,
    Screen.Launcher,
    Screen.Schedule,
    Screen.Work,
    Screen.More
)

// Standard bottom navigation tabs (when not used as launcher)
val standardNavItems = listOf(
    Screen.Chat,
    Screen.Schedule,
    Screen.Work,
    Screen.More
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MilioNavigation(
    isLauncher: Boolean = false
) {
    val bottomNavItems = if (isLauncher) launcherNavItems else standardNavItems
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { screen ->
                    val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true

                    NavigationBarItem(
                        icon = {
                            Icon(
                                imageVector = if (selected) screen.selectedIcon else screen.unselectedIcon,
                                contentDescription = screen.title
                            )
                        },
                        label = {
                            Text(
                                text = screen.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = selected,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (isLauncher) Screen.Launcher.route else Screen.Chat.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // App Drawer Screen (home button destination)
            composable(Screen.AppDrawer.route) {
                AppDrawerScreen(
                    onNavigateToLauncher = { navController.navigate(Screen.Launcher.route) }
                )
            }

            // Launcher Home Screen (Focus view with task popup)
            composable(Screen.Launcher.route) {
                LauncherHomeScreen(
                    onNavigateToChat = { navController.navigate(Screen.Chat.route) },
                    onNavigateToSchedule = { navController.navigate(Screen.Schedule.route) },
                    onNavigateToMoney = { navController.navigate(Screen.Finance.route) },
                    onNavigateToWork = { navController.navigate(Screen.Work.route) },
                    onNavigateToQuickWins = { navController.navigate(Screen.QuickWins.route) },
                    onNavigateToCleaning = { navController.navigate(Screen.Cleaning.route) }
                )
            }

            // Main screens
            composable(Screen.Chat.route) {
                ChatScreen(
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
                )
            }
            composable(Screen.Schedule.route) {
                DailyScheduleScreen()
            }
            composable(Screen.Focus.route) {
                FocusScreen()
            }
            composable(Screen.Work.route) {
                WorkScreen()
            }
            composable(Screen.Finance.route) {
                BankingScreen()
            }
            composable(Screen.More.route) {
                MoreScreen(
                    onNavigate = { route ->
                        navController.navigate(route)
                    }
                )
            }

            // Secondary screens
            composable(Screen.Shopping.route) {
                ChecklistScreen()
            }
            composable(Screen.Cleaning.route) {
                CleaningScreen()
            }
            composable(Screen.QuickWins.route) {
                QuickWinsScreen()
            }
            composable(Screen.Business.route) {
                ProspectScreen()
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Receipts.route) {
                ReceiptsScreen()
            }
            composable(Screen.PowerUser.route) {
                PowerUserSettingsScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Features.route) {
                FeaturesScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Ideas.route) {
                IdeasScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Reading.route) {
                ReadingScreen(
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
fun MoreScreen(onNavigate: (String) -> Unit) {
    val screens = listOf(
        Screen.Ideas,
        Screen.Reading,
        Screen.Features,
        Screen.PowerUser,
        Screen.Finance,
        Screen.Receipts,
        Screen.Business,
        Screen.Shopping,
        Screen.Cleaning,
        Screen.QuickWins,
        Screen.Settings,
        Screen.Focus
    )

    val groupedScreens = screens.groupBy { it.group }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "More",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        groupedScreens.forEach { (group, screensInGroup) ->
            item {
                if (group != null) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
            items(screensInGroup) { screen ->
                Card(
                    onClick = { onNavigate(screen.route) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = screen.selectedIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = screen.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            screen.description?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null
                        )
                    }
                }
            }
        }
    }
}
