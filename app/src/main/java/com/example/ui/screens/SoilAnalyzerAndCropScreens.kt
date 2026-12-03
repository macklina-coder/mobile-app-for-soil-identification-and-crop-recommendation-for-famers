package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.agronomy.AgronomyCatalog
import com.example.agronomy.AgronomyEngine
import com.example.model.CropRecommendation
import com.example.model.CropSpec
import com.example.model.SoilInputState
import com.example.model.UiState
import com.example.model.WeatherData
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoilAnalyzerScreen(
    soilInput: SoilInputState,
    weatherState: UiState<WeatherData>,
    recommendations: List<CropRecommendation>,
    isSavingAnalysis: Boolean,
    onUpdateSoilInput: ((SoilInputState) -> SoilInputState) -> Unit,
    onSelectCropForFertilizer: (CropSpec) -> Unit,
    onSaveAnalysis: () -> Unit,
) {
    var expandedCropId by remember { mutableStateOf<String?>(null) }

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
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(24.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            Icons.Filled.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                        Column {
                            Text(
                                text = "Soil Information Input",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Enter field test measurements to compute crop recommendations",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = soilInput.plotName,
                            onValueChange = { valStr -> onUpdateSoilInput { it.copy(plotName = valStr) } },
                            label = { Text("Plot Name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("plot_name_input"),
                            shape = RoundedCornerShape(14.dp),
                        )
                        OutlinedTextField(
                            value = soilInput.plotArea.toString(),
                            onValueChange = { txt ->
                                val parsed = txt.toDoubleOrNull()
                                if (parsed != null && parsed > 0.0) {
                                    onUpdateSoilInput { it.copy(plotArea = parsed.coerceAtMost(10000.0)) }
                                }
                            },
                            label = { Text("Area (${soilInput.areaUnit})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        )
                    }

                    Text("Soil Type", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AgronomyCatalog.soilTypes.forEach { soil ->
                            FilterChip(
                                selected = soilInput.soilTypeId == soil.id,
                                onClick = { onUpdateSoilInput { it.copy(soilTypeId = soil.id) } },
                                label = { Text(soil.name.substringBefore(" (")) },
                                leadingIcon = if (soilInput.soilTypeId == soil.id) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                            )
                        }
                    }

                    Text("Target Season", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AgronomyCatalog.seasonOptions.forEach { season ->
                            FilterChip(
                                selected = soilInput.season == season,
                                onClick = { onUpdateSoilInput { it.copy(season = season) } },
                                label = { Text(season) },
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Soil pH Slider
                    val phBand = when {
                        soilInput.ph < 5.5 -> "Acidic"
                        soilInput.ph <= 7.5 -> "Optimal"
                        else -> "Alkaline"
                    }
                    SoilSliderControl(
                        label = "Soil pH",
                        valueText = "${AgronomyEngine.format1(soilInput.ph)} ($phBand)",
                        value = soilInput.ph.toFloat(),
                        valueRange = 3.5f..9.5f,
                        onValueChange = { v ->
                            val rounded = (v * 10f).roundToInt() / 10.0
                            onUpdateSoilInput { it.copy(ph = rounded) }
                        },
                        accentColor = if (phBand == "Optimal") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    )

                    SoilSliderControl(
                        label = "Nitrogen (N)",
                        valueText = "${soilInput.nitrogen.toInt()} kg/ha",
                        value = soilInput.nitrogen.toFloat(),
                        valueRange = 0f..220f,
                        onValueChange = { v -> onUpdateSoilInput { it.copy(nitrogen = v.roundToInt().toDouble()) } },
                        accentColor = MaterialTheme.colorScheme.primary,
                    )

                    SoilSliderControl(
                        label = "Phosphorus (P)",
                        valueText = "${soilInput.phosphorus.toInt()} kg/ha",
                        value = soilInput.phosphorus.toFloat(),
                        valueRange = 0f..150f,
                        onValueChange = { v -> onUpdateSoilInput { it.copy(phosphorus = v.roundToInt().toDouble()) } },
                        accentColor = MaterialTheme.colorScheme.secondary,
                    )

                    SoilSliderControl(
                        label = "Potassium (K)",
                        valueText = "${soilInput.potassium.toInt()} kg/ha",
                        value = soilInput.potassium.toFloat(),
                        valueRange = 0f..250f,
                        onValueChange = { v -> onUpdateSoilInput { it.copy(potassium = v.roundToInt().toDouble()) } },
                        accentColor = MaterialTheme.colorScheme.tertiary,
                    )

                    SoilSliderControl(
                        label = "Soil Moisture",
                        valueText = "${soilInput.moisture.toInt()}%",
                        value = soilInput.moisture.toFloat(),
                        valueRange = 10f..95f,
                        onValueChange = { v -> onUpdateSoilInput { it.copy(moisture = v.roundToInt().toDouble()) } },
                        accentColor = MaterialTheme.colorScheme.tertiary,
                    )

                    SoilSliderControl(
                        label = "Organic Carbon",
                        valueText = "${AgronomyEngine.format1(soilInput.organicCarbon)}%",
                        value = soilInput.organicCarbon.toFloat(),
                        valueRange = 0.1f..3.0f,
                        onValueChange = { v ->
                            val rounded = (v * 10f).roundToInt() / 10.0
                            onUpdateSoilInput { it.copy(organicCarbon = rounded) }
                        },
                        accentColor = MaterialTheme.colorScheme.primary,
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Factor Geolocation Weather", style = MaterialTheme.typography.titleSmall)
                                val weatherCaption = when (weatherState) {
                                    is UiState.Success -> "${AgronomyEngine.format1(weatherState.data.temperatureC)}°C • ${weatherState.data.humidityPercent}% RH • ${AgronomyEngine.format1(weatherState.data.fiveDayRainTotalMm)}mm 5d rain"
                                    else -> "Uses season temperature baseline until GPS weather loads"
                                }
                                Text(weatherCaption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = soilInput.syncWeather,
                                onCheckedChange = { checked -> onUpdateSoilInput { it.copy(syncWeather = checked) } },
                            )
                        }
                    }

                    Button(
                        onClick = onSaveAnalysis,
                        enabled = !isSavingAnalysis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_soil_analysis_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        if (isSavingAnalysis) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Soil Analysis & Top Crop to Farm Log")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Crop Recommendations",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "${recommendations.size} crops scored",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        itemsIndexed(recommendations.take(8), key = { _, item -> item.crop.id }) { index, rec ->
            val isExpanded = expandedCropId == rec.crop.id || (expandedCropId == null && index == 0)
            CropRecommendationCard(
                rank = index + 1,
                rec = rec,
                isExpanded = isExpanded,
                onToggle = {
                    expandedCropId = if (isExpanded) "" else rec.crop.id
                },
                onOpenFertilizer = { onSelectCropForFertilizer(rec.crop) },
            )
        }
    }
}

@Composable
private fun SoilSliderControl(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Surface(
                color = accentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50),
            ) {
                Text(
                    text = valueText,
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
            ),
        )
    }
}

@Composable
private fun CropRecommendationCard(
    rank: Int,
    rec: CropRecommendation,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onOpenFertilizer: () -> Unit,
) {
    val isTopPick = rank == 1
    Card(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        colors = CardDefaults.cardColors(
            containerColor = if (isTopPick) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                        color = if (isTopPick) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "#$rank",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isTopPick) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    Column {
                        Text(rec.crop.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${rec.crop.category} • ${rec.matchTier}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = if (rec.matchScore >= 82) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "${rec.matchScore}%",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    rec.reasons.forEach { reason ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(reason, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (rec.caution != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(rec.caution, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CropDetailChip("Duration", rec.crop.durationDays, Modifier.weight(1f))
                        CropDetailChip("Est. Yield", rec.crop.expectedYield, Modifier.weight(1f))
                    }
                    CropDetailChip("Water & Sowing", "${rec.crop.waterNeed} — ${rec.crop.sowingTip}", Modifier.fillMaxWidth())

                    OutlinedButton(
                        onClick = onOpenFertilizer,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Opacity, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Calculate Fertilizer Plan for ${rec.crop.name}")
                    }
                }
            }
        }
    }
}

@Composable
private fun CropDetailChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
        }
    }
}
