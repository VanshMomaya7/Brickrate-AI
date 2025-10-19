package com.runanywhere.startup_hackathon20.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.runanywhere.startup_hackathon20.model.MaterialOption
import com.runanywhere.startup_hackathon20.model.MaterialOptimizer

@Composable
fun MaterialSwapUI(
    city: String,
    originalCost: Double,
    onApplySwaps: (List<MaterialOption>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedAlternatives by remember { mutableStateOf<List<MaterialOption>>(emptyList()) }
    var showDetailsDialog by remember { mutableStateOf<MaterialOption?>(null) }

    val alternatives = remember(city) { MaterialOptimizer.suggestAlternatives(city) }
    val potentialSavings = remember(selectedAlternatives, originalCost) {
        if (selectedAlternatives.isNotEmpty()) {
            MaterialOptimizer.calculateTotalSavings(originalCost, selectedAlternatives)
        } else 0.0
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "💸 Smart Material Swap",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (potentialSavings > 0) {
                    Text(
                        text = "Save ₹${potentialSavings.toInt()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "AI-powered alternatives to reduce costs by 10-20%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Material alternatives list
            LazyColumn(
                modifier = Modifier.heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(alternatives.take(5)) { option ->
                    MaterialAlternativeCard(
                        option = option,
                        isSelected = selectedAlternatives.contains(option),
                        onToggleSelection = { isSelected ->
                            selectedAlternatives = if (isSelected) {
                                selectedAlternatives + option
                            } else {
                                selectedAlternatives - option
                            }
                        },
                        onShowDetails = { showDetailsDialog = option }
                    )
                }
            }

            // Action buttons
            if (selectedAlternatives.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { selectedAlternatives = emptyList() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Clear All")
                    }

                    Button(
                        onClick = { onApplySwaps(selectedAlternatives) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply Swaps")
                    }
                }
            }
        }
    }

    // Details dialog
    showDetailsDialog?.let { option ->
        MaterialDetailsDialog(
            option = option,
            onDismiss = { showDetailsDialog = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialAlternativeCard(
    option: MaterialOption,
    isSelected: Boolean,
    onToggleSelection: (Boolean) -> Unit,
    onShowDetails: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.surface
        ),
        onClick = { onToggleSelection(!isSelected) }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${option.currentMaterial} → ${option.alternative}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        text = option.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onShowDetails,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = "More info",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Save ${kotlin.math.abs(option.costDifferencePercent).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = "Durability: ${if (option.durabilityRatingDiff >= 0) "+" else ""}${option.durabilityRatingDiff}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (option.durabilityRatingDiff >= 0)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.error
                )

                Text(
                    text = "Available: ${(option.availabilityScore * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isSelected) {
                Text(
                    text = "✓ Selected for cost optimization",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun MaterialDetailsDialog(
    option: MaterialOption,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Material Details",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Divider()

                Text(
                    text = "Category: ${option.category}",
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Current: ${option.currentMaterial}",
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Alternative: ${option.alternative}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = "Cost Difference: ${option.costDifferencePercent}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (option.costDifferencePercent < 0)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.error
                )

                Text(
                    text = "Durability Change: ${if (option.durabilityRatingDiff >= 0) "+" else ""}${option.durabilityRatingDiff}",
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Availability: ${(option.availabilityScore * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = option.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close")
                }
            }
        }
    }
}