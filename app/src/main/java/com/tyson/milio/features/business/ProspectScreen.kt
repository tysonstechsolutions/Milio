package com.tyson.milio.features.business

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tyson.milio.data.entities.Prospect
import com.tyson.milio.data.entities.ProspectStatus
import com.tyson.milio.ui.theme.OrangePrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProspectScreen(
    viewModel: ProspectViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showGenerateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "BUSINESS AGENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = OrangePrimary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "Tyson's Tech Solutions",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = { showGenerateDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Leads", tint = OrangePrimary)
            }
        }

        // Stats
        Row(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                text = "${uiState.activeProspectCount} Active",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "${uiState.wonCount} Clients",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Green
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Action: Who to Call
        Button(
            onClick = { viewModel.getRandomProspect() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = OrangePrimary
            )
        ) {
            Icon(Icons.Default.Phone, contentDescription = null, tint = Color.Black)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "START CALLING",
                style = MaterialTheme.typography.titleMedium,
                color = Color.Black,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Selected Prospect Card
        uiState.selectedProspect?.let { prospect ->
            CallCard(
                prospect = prospect,
                showScript = uiState.showCallScript,
                onToggleScript = { viewModel.toggleCallScript() },
                onCall = {
                    val intent = Intent(Intent.ACTION_DIAL).apply {
                        data = Uri.parse("tel:${prospect.phone}")
                    }
                    context.startActivity(intent)
                },
                onStatusChange = { status ->
                    viewModel.logCallAttempt(prospect.id, status)
                    viewModel.clearSelection()
                },
                onDismiss = { viewModel.clearSelection() }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // List Header
        Text(
            text = "PIPELINE",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(8.dp))

        // Prospect List
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = OrangePrimary)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.prospects) { prospect ->
                    ProspectCard(
                        prospect = prospect,
                        onClick = { viewModel.selectProspect(prospect) }
                    )
                }
            }
        }
    }

    if (showGenerateDialog) {
        GenerateLeadsDialog(
            onDismiss = { showGenerateDialog = false },
            onGenerate = { industry ->
                viewModel.generateLeads(industry)
                showGenerateDialog = false
            }
        )
    }
}

@Composable
fun CallCard(
    prospect: Prospect,
    showScript: Boolean,
    onToggleScript: () -> Unit,
    onCall: () -> Unit,
    onStatusChange: (ProspectStatus) -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = prospect.businessName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${prospect.businessType} • ${prospect.city}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = null)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Script Section
            if (showScript && prospect.callScript != null) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = prospect.callScript,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Actions
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onCall,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Green)
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, tint = Color.Black)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Call", color = Color.Black)
                }
                
                OutlinedButton(
                    onClick = onToggleScript,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (showScript) "Hide Script" else "Script")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Outcome
            Text("Result:", style = MaterialTheme.typography.labelSmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SuggestionChip(onClick = { onStatusChange(ProspectStatus.INTERESTED) }, label = { Text("Interested") })
                SuggestionChip(onClick = { onStatusChange(ProspectStatus.CONTACTED) }, label = { Text("No Answer") })
                SuggestionChip(onClick = { onStatusChange(ProspectStatus.NOT_INTERESTED) }, label = { Text("No Interest") })
            }
        }
    }
}

@Composable
fun ProspectCard(
    prospect: Prospect,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = prospect.businessName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = prospect.businessType,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            val statusColor = when(prospect.status) {
                ProspectStatus.NEW -> OrangePrimary
                ProspectStatus.INTERESTED -> Color.Green
                else -> Color.Gray
            }
            
            Text(
                text = prospect.status.name,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GenerateLeadsDialog(
    onDismiss: () -> Unit,
    onGenerate: (String) -> Unit
) {
    var selectedIndustry by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lead Generator Agent") },
        text = {
            Column {
                Text("Select industry to find in Mount Vernon:")
                Spacer(modifier = Modifier.height(16.dp))
                listOf("HVAC", "Plumber", "Dentist").forEach { industry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedIndustry == industry,
                            onClick = { selectedIndustry = industry }
                        )
                        Text(text = industry)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onGenerate(selectedIndustry) },
                enabled = selectedIndustry.isNotEmpty()
            ) {
                Text("Find Leads")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
