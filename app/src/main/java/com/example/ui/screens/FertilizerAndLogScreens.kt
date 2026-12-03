package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.agronomy.AgronomyCatalog
import com.example.agronomy.AgronomyEngine
import com.example.model.CropRecommendation
import com.example.model.CropSpec
import com.example.model.FarmerProfile
import com.example.model.FertilizerPlan
import com.example.model.SoilAnalysisRecord
import com.example.model.SoilInputState
import com.example.model.UiState
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun FertilizerAdvisorScreen(
    soilInput: SoilInputState,
    selectedCrop: CropSpec,
    recommendations: List<CropRecommendation>,
    fertilizerPlan: FertilizerPlan,
    isSavingAnalysis: Boolean,
    onSelectCrop: (CropSpec) -> Unit,
    onSavePlan: () -> Unit,
) {
    val orderedCrops = (recommendations.take(5).map { it.crop } + AgronomyCatalog.crops).distinctBy { it.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(24.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Fertilizer Suggestion & Dosage",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Plot: ${soilInput.plotName} (${AgronomyEngine.format1(soilInput.plotArea)} ${soilInput.areaUnit}) • pH ${AgronomyEngine.format1(soilInput.ph)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Text("Select Target Crop:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(orderedCrops, key = { it.id }) { crop ->
                            FilterChip(
                                selected = selectedCrop.id == crop.id,
                                onClick = { onSelectCrop(crop) },
                                label = { Text(crop.name) },
                            )
                        }
                    }
                }
            }
        }

        // Weather Timing Advisory
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(20.dp),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        Icons.Filled.CloudQueue,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Geolocation Weather Timing",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(
                            text = fertilizerPlan.weatherTimingAdvisory,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
        }

        // Nutrient Deficit & Commercial Bag Quantities
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(22.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "Recommended Dosage for ${fertilizerPlan.cropName}",
                        style = MaterialTheme.typography.titleLarge,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FertilizerBagTile(
                            name = "Urea (46% N)",
                            kgAmount = fertilizerPlan.ureaKgForPlot,
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        FertilizerBagTile(
                            name = "DAP (18-46-0)",
                            kgAmount = fertilizerPlan.dapKgForPlot,
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                        )
                        FertilizerBagTile(
                            name = "MOP (60% K)",
                            kgAmount = fertilizerPlan.mopKgForPlot,
                            accent = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.Spa, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("Organic Compost / FYM", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = "${fertilizerPlan.organicCompostKgForPlot.toInt()} kg",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text("Nutrient Gap (kg/ha needed)", style = MaterialTheme.typography.titleSmall)
                    NutrientDeficitRow("Nitrogen (N)", fertilizerPlan.deficitNPerHa, 180.0, MaterialTheme.colorScheme.primary)
                    NutrientDeficitRow("Phosphorus (P)", fertilizerPlan.deficitPPerHa, 100.0, MaterialTheme.colorScheme.secondary)
                    NutrientDeficitRow("Potassium (K)", fertilizerPlan.deficitKPerHa, 150.0, MaterialTheme.colorScheme.tertiary)

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Soil pH & Amendment Advice", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(fertilizerPlan.soilAmendment, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Split Application Schedule
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(22.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Split Application Schedule", style = MaterialTheme.typography.titleLarge)
                    }

                    fertilizerPlan.stages.forEach { stage ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(stage.stageName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        stage.timing,
                                        fontFamily = MonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                Text(stage.instructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Button(
                        onClick = onSavePlan,
                        enabled = !isSavingAnalysis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_fertilizer_plan_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        if (isSavingAnalysis) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Plan to Farm Log")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FertilizerBagTile(
    name: String,
    kgAmount: Double,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(name, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
            Text(
                text = "${kgAmount.toInt()} kg",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun NutrientDeficitRow(
    label: String,
    valueKgPerHa: Double,
    maxScale: Double,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("${valueKgPerHa.toInt()} kg/ha", fontFamily = MonoFontFamily, style = MaterialTheme.typography.labelMedium)
        }
        LinearProgressIndicator(
            progress = { (valueKgPerHa / maxScale).toFloat().coerceIn(0.05f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = color,
            trackColor = color.copy(alpha = 0.18f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FarmLogAndProfileScreen(
    profile: FarmerProfile,
    analysesState: UiState<List<SoilAnalysisRecord>>,
    onEditProfile: () -> Unit,
    onDeleteRecord: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val dateFormatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(24.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(
                                    Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                            Column {
                                Text(profile.farmerName, style = MaterialTheme.typography.headlineSmall)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text(profile.locationName, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        IconButton(
                            onClick = onEditProfile,
                            modifier = Modifier.testTag("edit_profile_button"),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Farmer Profile")
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProfileTagChip("${AgronomyEngine.format1(profile.farmSize)} ${profile.farmSizeUnit}")
                        ProfileTagChip(AgronomyCatalog.findSoilById(profile.primarySoilType).name.substringBefore(" ("))
                        ProfileTagChip(profile.irrigationType)
                        ProfileTagChip(profile.farmingFocus)
                        ProfileTagChip("${profile.experienceYears} yrs exp")
                        if (profile.phone.isNotBlank()) {
                            ProfileTagChip(profile.phone)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onEditProfile,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Profile")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sign_out_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Saved Soil & Crop Logs",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
            )
        }

        when (analysesState) {
            is UiState.Loading -> {
                item {
                    CircularProgressIndicator(modifier = Modifier.padding(24.dp))
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth(),
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            text = analysesState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
            is UiState.Success -> {
                val records = analysesState.data
                if (records.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Filled.Opacity,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text("No Saved Soil Reports Yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Go to Crops or Fertilizer to enter your soil values and tap Save to store field history in the cloud.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(records, key = { it.id }) { record ->
                        Card(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(record.plotName, style = MaterialTheme.typography.titleMedium)
                                        val dateStr = record.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Just now"
                                        Text(
                                            text = "$dateStr • ${AgronomyEngine.format1(record.plotArea)} ${record.areaUnit} • ${record.season}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onDeleteRecord(record.id) }) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "Delete record",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }

                                Text(
                                    text = "Top Recommendation: ${record.topCrop} (${record.topCropScore}% fit)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )

                                Text(
                                    text = "pH ${AgronomyEngine.format1(record.ph)} | N:${record.nitrogen.toInt()} P:${record.phosphorus.toInt()} K:${record.potassium.toInt()} | ${AgronomyEngine.format1(record.weatherTempC)}°C",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                if (record.fertilizerSummary.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text(
                                            text = record.fertilizerSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileTagChip(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}
