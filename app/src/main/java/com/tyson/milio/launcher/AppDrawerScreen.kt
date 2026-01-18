package com.tyson.milio.launcher

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import com.tyson.milio.ui.theme.DarkSurface
import com.tyson.milio.ui.theme.OrangePrimary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    viewModel: LauncherViewModel = hiltViewModel(),
    onNavigateToLauncher: () -> Unit = {}
) {
    val context = LocalContext.current
    val packageManager = context.packageManager
    val haptics = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    var showDockEditor by remember { mutableStateOf(false) }
    var selectedApp by remember { mutableStateOf<ResolveInfo?>(null) }

    val uiState by viewModel.uiState.collectAsState()

    val apps by remember {
        mutableStateOf(
            packageManager.queryIntentActivities(
                Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                    PackageManager.MATCH_ALL
                else
                    0
            ).sortedWith(compareBy { it.loadLabel(packageManager).toString().lowercase() })
        )
    }

    val filteredApps = if (searchQuery.isBlank()) {
        apps
    } else {
        apps.filter {
            it.loadLabel(packageManager).toString().contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Apps") },
                actions = {
                    TextButton(onClick = { showDockEditor = !showDockEditor }) {
                        Text(
                            if (showDockEditor) "Done" else "Edit Dock",
                            color = OrangePrimary
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Dock at top (favorite apps)
            if (uiState.dockApps.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Favorites",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(uiState.dockApps) { app ->
                                DockAppItem(
                                    app = app,
                                    showRemove = showDockEditor,
                                    onLaunch = { viewModel.launchApp(app.packageName) },
                                    onRemove = { viewModel.removeFromDock(app.packageName) }
                                )
                            }
                            // Add placeholder if less than 5 apps and editing
                            if (showDockEditor && uiState.dockApps.size < 5) {
                                item {
                                    AddDockPlaceholder()
                                }
                            }
                        }
                    }
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search apps...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = DarkSurface,
                    unfocusedContainerColor = DarkSurface
                )
            )

            // App count and hint
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${filteredApps.size} apps",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (showDockEditor) {
                    Text(
                        text = "Tap app to add to dock",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrangePrimary
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(filteredApps) { app ->
                    val packageName = app.activityInfo.packageName
                    val isInDock = viewModel.isInDock(packageName)

                    AppDrawerItem(
                        app = app,
                        isInDock = isInDock,
                        showDockIndicator = showDockEditor,
                        onClick = {
                            if (showDockEditor) {
                                if (isInDock) {
                                    viewModel.removeFromDock(packageName)
                                } else {
                                    viewModel.addToDock(packageName)
                                }
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else {
                                val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
                                context.startActivity(launchIntent)
                            }
                        },
                        onLongClick = {
                            if (!showDockEditor) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (isInDock) {
                                    viewModel.removeFromDock(packageName)
                                } else {
                                    viewModel.addToDock(packageName)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun DockAppItem(
    app: AppInfo,
    showRemove: Boolean,
    onLaunch: () -> Unit,
    onRemove: () -> Unit
) {
    Box {
        Column(
            modifier = Modifier
                .clickable { onLaunch() }
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = BitmapPainter(app.icon.toBitmap(72, 72).asImageBitmap()),
                contentDescription = app.appName,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = app.appName,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(60.dp)
            )
        }

        if (showRemove) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(20.dp)
            ) {
                Icon(
                    Icons.Default.Remove,
                    contentDescription = "Remove",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun AddDockPlaceholder() {
    Column(
        modifier = Modifier.padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Add app",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Add",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerItem(
    app: ResolveInfo,
    isInDock: Boolean,
    showDockIndicator: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    val packageManager = context.packageManager
    val appName = app.loadLabel(packageManager).toString()
    val appIcon = app.loadIcon(packageManager)

    Box {
        Column(
            modifier = Modifier
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = BitmapPainter(appIcon.toBitmap(72, 72).asImageBitmap()),
                contentDescription = appName,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = appName,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Show dock indicator when editing
        if (showDockIndicator && isInDock) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp),
                shape = MaterialTheme.shapes.small,
                color = OrangePrimary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "In dock",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}
