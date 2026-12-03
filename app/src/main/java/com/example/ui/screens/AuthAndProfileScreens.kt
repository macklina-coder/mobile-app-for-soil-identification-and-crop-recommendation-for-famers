package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.R
import com.example.agronomy.AgronomyCatalog
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.data.GeocodingResult
import com.example.model.FarmerProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { },
            scope = scope,
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(28.dp)),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_farmer_welcome),
                        contentDescription = "Sunlit farmland valley",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xCC0D281D),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = "SMART AGRONOMY COMPANION",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "TerraCrop",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                        )
                        Text(
                            text = "Soil intelligence, crop matching & live weather fertilizer plans.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE5F2EA),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FeatureHighlightRow(
                        icon = Icons.Filled.Eco,
                        title = "Soil Profiles & Crop Match",
                        subtitle = "Enter pH, NPK, and moisture to rank the highest-yield crops for your plot.",
                    )
                    FeatureHighlightRow(
                        icon = Icons.Filled.CloudQueue,
                        title = "Geolocation Weather Insights",
                        subtitle = "Auto-detect your farm coordinates for real-time temperature, rain, and soil moisture.",
                    )
                    FeatureHighlightRow(
                        icon = Icons.Filled.WaterDrop,
                        title = "Precision Fertilizer Calculator",
                        subtitle = "Get Urea, DAP, MOP, and compost schedules tuned to your acreage and forecast.",
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    ),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Farmer Sign-In",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Sign in with Google to set up your farmer profile (name, farm location, acreage, and soil type) and sync field reports.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (errorMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = errorMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        Button(
                            onClick = {
                                errorMessage = null
                                isLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isLoading = false },
                                )
                            },
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                            ),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Agriculture,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Sign in with Google",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FarmerProfileForm(
    existingProfile: FarmerProfile?,
    isSaving: Boolean,
    isDetectingGps: Boolean,
    detectedCoordinates: Pair<Double, Double>?,
    detectedLocationLabel: String?,
    locationSearchResults: List<GeocodingResult>,
    onDetectGps: () -> Unit,
    onSearchLocation: (String) -> Unit,
    onSelectSearchResult: (GeocodingResult) -> Unit,
    onClearSearchResults: () -> Unit,
    onSaveProfile: (
        farmerName: String,
        locationName: String,
        phone: String,
        farmSize: Double,
        farmSizeUnit: String,
        primarySoilType: String,
        irrigationType: String,
        farmingFocus: String,
        experienceYears: Long,
        latitude: Double?,
        longitude: Double?,
    ) -> Unit,
    isOnboarding: Boolean,
    onCancelEdit: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val defaultGoogleName = remember { Firebase.auth.currentUser?.displayName.orEmpty() }

    var farmerName by remember(existingProfile) {
        mutableStateOf(existingProfile?.farmerName?.takeIf { it.isNotBlank() } ?: defaultGoogleName)
    }
    var locationName by remember(existingProfile) {
        mutableStateOf(existingProfile?.locationName.orEmpty())
    }
    var phone by remember(existingProfile) {
        mutableStateOf(existingProfile?.phone.orEmpty())
    }
    var farmSizeText by remember(existingProfile) {
        mutableStateOf((existingProfile?.farmSize ?: 2.5).toString())
    }
    var farmSizeUnit by remember(existingProfile) {
        mutableStateOf(existingProfile?.farmSizeUnit ?: "acres")
    }
    var primarySoilType by remember(existingProfile) {
        mutableStateOf(existingProfile?.primarySoilType?.takeIf { it.isNotBlank() } ?: "loamy")
    }
    var irrigationType by remember(existingProfile) {
        mutableStateOf(existingProfile?.irrigationType?.takeIf { it.isNotBlank() } ?: "Rainfed")
    }
    var farmingFocus by remember(existingProfile) {
        mutableStateOf(existingProfile?.farmingFocus?.takeIf { it.isNotBlank() } ?: "Mixed Farming")
    }
    var experienceText by remember(existingProfile) {
        mutableStateOf((existingProfile?.experienceYears ?: 5L).toString())
    }
    var selectedLat by remember(existingProfile) { mutableStateOf(existingProfile?.latitude) }
    var selectedLon by remember(existingProfile) { mutableStateOf(existingProfile?.longitude) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(detectedLocationLabel, detectedCoordinates) {
        if (!detectedLocationLabel.isNullOrBlank()) {
            locationName = detectedLocationLabel
        }
        if (detectedCoordinates != null) {
            selectedLat = detectedCoordinates.first
            selectedLon = detectedCoordinates.second
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onDetectGps()
        } else {
            validationError = "Location permission denied. You can type and search your village or town below."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .then(
                if (isOnboarding) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (isOnboarding) {
                Text(
                    text = "Welcome, Farmer",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Complete your farm profile so TerraCrop can tailor crop suitability, local weather alerts, and fertilizer doses.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = "Edit Farmer Profile",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            OutlinedTextField(
                value = farmerName,
                onValueChange = { farmerName = it; validationError = null },
                label = { Text("Farmer Full Name *") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("farmer_name_input"),
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = locationName,
                onValueChange = {
                    locationName = it
                    validationError = null
                },
                label = { Text("Farm Village / City & Region *") },
                leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                trailingIcon = {
                    IconButton(
                        onClick = { onSearchLocation(locationName) },
                        modifier = Modifier.testTag("search_location_button"),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Search location")
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("farmer_location_input"),
                shape = RoundedCornerShape(14.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = {
                        val hasFine = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasFine || hasCoarse) {
                            onDetectGps()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                )
                            )
                        }
                    },
                    enabled = !isDetectingGps,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detect_gps_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (isDetectingGps) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isDetectingGps) "Detecting..." else "Auto-Detect GPS")
                }

                if (selectedLat != null && selectedLon != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "GPS Linked",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            if (locationSearchResults.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "Select matching region:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                        locationSearchResults.forEach { result ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        locationName = result.displayLabel()
                                        selectedLat = result.latitude
                                        selectedLon = result.longitude
                                        onSelectSearchResult(result)
                                        onClearSearchResults()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = result.displayLabel(),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = farmSizeText,
                    onValueChange = { farmSizeText = it },
                    label = { Text("Farm Area") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
                OutlinedTextField(
                    value = experienceText,
                    onValueChange = { experienceText = it },
                    label = { Text("Years Exp.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("acres", "hectares").forEach { unit ->
                    FilterChip(
                        selected = farmSizeUnit == unit,
                        onClick = { farmSizeUnit = unit },
                        label = { Text(unit.replaceFirstChar { it.uppercase() }) },
                        leadingIcon = if (farmSizeUnit == unit) {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                    )
                }
            }

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone / Cooperative ID (Optional)") },
                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            Text(
                text = "Primary Soil Type on Farm",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AgronomyCatalog.soilTypes.forEach { soil ->
                    FilterChip(
                        selected = primarySoilType == soil.id,
                        onClick = { primarySoilType = soil.id },
                        label = { Text(soil.name.substringBefore(" (")) },
                    )
                }
            }

            Text(
                text = "Irrigation Method",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AgronomyCatalog.irrigationOptions.forEach { method ->
                    FilterChip(
                        selected = irrigationType == method,
                        onClick = { irrigationType = method },
                        label = { Text(method) },
                    )
                }
            }

            Text(
                text = "Primary Cultivation Focus",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AgronomyCatalog.farmingFocusOptions.forEach { focus ->
                    FilterChip(
                        selected = farmingFocus == focus,
                        onClick = { farmingFocus = focus },
                        label = { Text(focus) },
                    )
                }
            }

            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = validationError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (onCancelEdit != null) {
                    OutlinedButton(
                        onClick = onCancelEdit,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Cancel")
                    }
                }
                Button(
                    onClick = {
                        val trimmedName = farmerName.trim()
                        val trimmedLoc = locationName.trim()
                        val parsedSize = farmSizeText.toDoubleOrNull() ?: 2.0
                        val parsedExp = experienceText.toLongOrNull() ?: 1L
                        when {
                            trimmedName.length < 2 -> validationError = "Please enter your name (at least 2 characters)."
                            trimmedLoc.length < 2 -> validationError = "Please enter or detect your farm location."
                            parsedSize <= 0.0 -> validationError = "Please enter a valid farm size greater than 0."
                            else -> {
                                validationError = null
                                onSaveProfile(
                                    trimmedName,
                                    trimmedLoc,
                                    phone.trim(),
                                    parsedSize.coerceIn(0.1, 100000.0),
                                    farmSizeUnit,
                                    primarySoilType,
                                    irrigationType,
                                    farmingFocus,
                                    parsedExp.coerceIn(0L, 100L),
                                    selectedLat,
                                    selectedLon,
                                )
                            }
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("save_profile_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(if (isOnboarding) "Save & Open Farm Hub" else "Update Profile")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
