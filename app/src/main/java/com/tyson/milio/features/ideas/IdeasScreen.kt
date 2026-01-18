package com.tyson.milio.features.ideas

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tyson.milio.data.entities.IdeaCategory
import com.tyson.milio.data.entities.IdeaPriority
import com.tyson.milio.data.entities.MilioIdea
import com.tyson.milio.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeasScreen(
    viewModel: IdeasViewModel = hiltViewModel(),
    onBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Milio Ideas") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Export ideas button
                    IconButton(onClick = {
                        val exportText = viewModel.exportIdeasAsText()
                        val shareIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, exportText)
                            putExtra(Intent.EXTRA_SUBJECT, "Milio Ideas for Claude")
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Ideas"))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Export Ideas")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MilioPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Idea")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // Stats card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MilioPrimary.copy(alpha = 0.1f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${uiState.pendingCount}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MilioPrimary
                            )
                            Text(
                                text = "Pending",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${uiState.ideas.count { it.isImplemented }}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = StatusCompleted
                            )
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Capture ideas while using Milio, then share with Claude for implementation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Ideas list
            items(uiState.ideas.filter { !it.isImplemented }) { idea ->
                IdeaCard(
                    idea = idea,
                    onMarkDone = { viewModel.markAsImplemented(idea.id) },
                    onDelete = { viewModel.deleteIdea(idea) }
                )
            }

            // Implemented ideas (collapsed)
            val implementedIdeas = uiState.ideas.filter { it.isImplemented }
            if (implementedIdeas.isNotEmpty()) {
                item {
                    var showImplemented by remember { mutableStateOf(false) }
                    Column {
                        TextButton(onClick = { showImplemented = !showImplemented }) {
                            Icon(
                                if (showImplemented) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                            Text("${implementedIdeas.size} Implemented Ideas")
                        }
                        if (showImplemented) {
                            implementedIdeas.forEach { idea ->
                                IdeaCard(
                                    idea = idea,
                                    onMarkDone = {},
                                    onDelete = { viewModel.deleteIdea(idea) },
                                    isImplemented = true
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }

        // Add idea dialog
        if (showAddDialog) {
            AddIdeaDialog(
                onDismiss = { showAddDialog = false },
                onAdd = { title, description, category, priority ->
                    viewModel.addIdea(title, description, category, priority)
                    showAddDialog = false
                }
            )
        }
    }
}

@Composable
private fun IdeaCard(
    idea: MilioIdea,
    onMarkDone: () -> Unit,
    onDelete: () -> Unit,
    isImplemented: Boolean = false
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isImplemented)
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else
                MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Category icon
                    Icon(
                        imageVector = when (idea.category) {
                            IdeaCategory.FEATURE -> Icons.Default.Lightbulb
                            IdeaCategory.BUG -> Icons.Default.BugReport
                            IdeaCategory.UI -> Icons.Default.Palette
                            IdeaCategory.SCHEDULE -> Icons.Default.Schedule
                            IdeaCategory.AUTOMATION -> Icons.Default.AutoMode
                            IdeaCategory.INTEGRATION -> Icons.Default.Extension
                            IdeaCategory.OTHER -> Icons.Default.MoreHoriz
                        },
                        contentDescription = null,
                        tint = when (idea.priority) {
                            IdeaPriority.CRITICAL -> MaterialTheme.colorScheme.error
                            IdeaPriority.HIGH -> CategoryMoney
                            IdeaPriority.MEDIUM -> MilioPrimary
                            IdeaPriority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = idea.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                // Priority badge
                Surface(
                    color = when (idea.priority) {
                        IdeaPriority.CRITICAL -> MaterialTheme.colorScheme.error
                        IdeaPriority.HIGH -> CategoryMoney
                        IdeaPriority.MEDIUM -> MilioPrimary
                        IdeaPriority.LOW -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = idea.priority.name,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (idea.priority == IdeaPriority.LOW)
                            MaterialTheme.colorScheme.onSurfaceVariant
                        else
                            MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = idea.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateFormat.format(Date(idea.createdAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row {
                    if (!isImplemented) {
                        IconButton(onClick = onMarkDone) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "Mark as implemented",
                                tint = StatusCompleted
                            )
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddIdeaDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, IdeaCategory, IdeaPriority) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(IdeaCategory.FEATURE) }
    var priority by remember { mutableStateOf(IdeaPriority.MEDIUM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Milio Idea") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                // Category dropdown
                var categoryExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it }
                ) {
                    OutlinedTextField(
                        value = category.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        IdeaCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    category = cat
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                // Priority dropdown
                var priorityExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = priorityExpanded,
                    onExpandedChange = { priorityExpanded = it }
                ) {
                    OutlinedTextField(
                        value = priority.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Priority") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = priorityExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = priorityExpanded,
                        onDismissRequest = { priorityExpanded = false }
                    ) {
                        IdeaPriority.entries.forEach { pri ->
                            DropdownMenuItem(
                                text = { Text(pri.name) },
                                onClick = {
                                    priority = pri
                                    priorityExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(title, description, category, priority) },
                enabled = title.isNotBlank() && description.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
