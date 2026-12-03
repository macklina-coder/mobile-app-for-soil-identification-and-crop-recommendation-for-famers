package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.FirestoreRepository
import com.example.data.LocationWeatherRepository
import com.example.model.UiState
import com.example.ui.TerraCropViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FarmLogAndProfileScreen
import com.example.ui.screens.FarmerProfileForm
import com.example.ui.screens.FertilizerAdvisorScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.SoilAnalyzerScreen
import com.example.ui.screens.SoilGuideScreen
import com.example.ui.theme.TerraCropTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class TerraTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    Home("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    Soils("Soils", Icons.Filled.Eco, Icons.Outlined.Eco, "nav_soils"),
    Crops("Crops", Icons.Filled.Science, Icons.Outlined.Science, "nav_crops"),
    Fertilizer("Fertilizer", Icons.Filled.Opacity, Icons.Outlined.Opacity, "nav_fertilizer"),
    Farm("Farm", Icons.Filled.Person, Icons.Outlined.Person, "nav_farm"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TerraCropTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedTerraCropShell(currentUserId = user.uid)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedTerraCropShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: TerraCropViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TerraCropViewModel(
                    firestoreRepository = FirestoreRepository(db),
                    weatherRepository = LocationWeatherRepository(app),
                    currentUserId = currentUserId,
                )
            }
        }
    )

    val profileState by viewModel.farmerProfileState.collectAsStateWithLifecycle()
    val analysesState by viewModel.soilAnalysesState.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val soilInput by viewModel.soilInput.collectAsStateWithLifecycle()
    val selectedCrop by viewModel.selectedCrop.collectAsStateWithLifecycle()
    val recommendations by viewModel.recommendations.collectAsStateWithLifecycle()
    val fertilizerPlan by viewModel.fertilizerPlan.collectAsStateWithLifecycle()
    val locationResults by viewModel.locationSearchResults.collectAsStateWithLifecycle()
    val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()
    val isSavingAnalysis by viewModel.isSavingAnalysis.collectAsStateWithLifecycle()
    val isDetectingGps by viewModel.isDetectingGps.collectAsStateWithLifecycle()
    val detectedCoords by viewModel.detectedCoordinates.collectAsStateWithLifecycle()
    val detectedLocLabel by viewModel.detectedLocationLabel.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(TerraTab.Home) }
    var isEditingProfile by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
        is UiState.Error -> {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = pState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null || !profile.profileCompleted || isEditingProfile) {
                if (isEditingProfile && profile != null) {
                    BackHandler { isEditingProfile = false }
                }
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        FarmerProfileForm(
                            existingProfile = profile,
                            isSaving = isSavingProfile,
                            isDetectingGps = isDetectingGps,
                            detectedCoordinates = detectedCoords,
                            detectedLocationLabel = detectedLocLabel,
                            locationSearchResults = locationResults,
                            onDetectGps = { viewModel.detectGpsAndFetchWeather(alsoSaveToProfile = false) },
                            onSearchLocation = { q -> viewModel.searchLocations(q) },
                            onSelectSearchResult = { res -> viewModel.selectGeocodedLocation(res, updateSavedProfile = false) },
                            onClearSearchResults = { viewModel.clearLocationSearchResults() },
                            onSaveProfile = { name, loc, phone, size, unit, soil, irr, focus, exp, lat, lon ->
                                viewModel.saveFarmerProfile(
                                    farmerName = name,
                                    locationName = loc,
                                    phone = phone,
                                    farmSize = size,
                                    farmSizeUnit = unit,
                                    primarySoilType = soil,
                                    irrigationType = irr,
                                    farmingFocus = focus,
                                    experienceYears = exp,
                                    latitude = lat,
                                    longitude = lon,
                                    onSaved = { isEditingProfile = false },
                                )
                            },
                            isOnboarding = profile == null || !profile.profileCompleted,
                            onCancelEdit = if (profile != null && profile.profileCompleted) {
                                { isEditingProfile = false }
                            } else null,
                        )
                    }
                }
            } else {
                if (currentTab != TerraTab.Home) {
                    BackHandler { currentTab = TerraTab.Home }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                TerraTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag),
                                    )
                                }
                            }
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            containerColor = MaterialTheme.colorScheme.background,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                TopAppBar(
                                    title = {
                                        Text(
                                            text = when (currentTab) {
                                                TerraTab.Home -> "TerraCrop"
                                                TerraTab.Soils -> "Soil Guide"
                                                TerraTab.Crops -> "Soil & Crop Match"
                                                TerraTab.Fertilizer -> "Fertilizer Advisor"
                                                TerraTab.Farm -> "Farmer Profile & Log"
                                            },
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.background,
                                    ),
                                )
                            },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                    ) {
                                        TerraTab.entries.forEach { tab ->
                                            val selected = currentTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label, maxLines = 1) },
                                                modifier = Modifier.testTag(tab.testTag),
                                            )
                                        }
                                    }
                                }
                            },
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                when (currentTab) {
                                    TerraTab.Home -> HomeDashboardScreen(
                                        profile = profile,
                                        weatherState = weatherState,
                                        isDetectingGps = isDetectingGps,
                                        locationSearchResults = locationResults,
                                        topRecommendations = recommendations,
                                        recentLogs = (analysesState as? UiState.Success)?.data.orEmpty(),
                                        onDetectGpsWeather = { viewModel.detectGpsAndFetchWeather(alsoSaveToProfile = true) },
                                        onSearchLocations = { q -> viewModel.searchLocations(q) },
                                        onSelectLocation = { res -> viewModel.selectGeocodedLocation(res, updateSavedProfile = true) },
                                        onClearSearch = { viewModel.clearLocationSearchResults() },
                                        onNavigateToAnalyzer = { currentTab = TerraTab.Crops },
                                        onNavigateToSoilGuide = { currentTab = TerraTab.Soils },
                                        onNavigateToFertilizer = { currentTab = TerraTab.Fertilizer },
                                    )

                                    TerraTab.Soils -> SoilGuideScreen(
                                        selectedSoilId = soilInput.soilTypeId,
                                        onUseSoilInAnalyzer = { soilId ->
                                            viewModel.applySoilTypeFromGuide(soilId)
                                            currentTab = TerraTab.Crops
                                        },
                                    )

                                    TerraTab.Crops -> SoilAnalyzerScreen(
                                        soilInput = soilInput,
                                        weatherState = weatherState,
                                        recommendations = recommendations,
                                        isSavingAnalysis = isSavingAnalysis,
                                        onUpdateSoilInput = { transform -> viewModel.updateSoilInput(transform) },
                                        onSelectCropForFertilizer = { crop ->
                                            viewModel.selectCropForFertilizer(crop)
                                            currentTab = TerraTab.Fertilizer
                                        },
                                        onSaveAnalysis = { viewModel.saveCurrentSoilAnalysis() },
                                    )

                                    TerraTab.Fertilizer -> FertilizerAdvisorScreen(
                                        soilInput = soilInput,
                                        selectedCrop = selectedCrop,
                                        recommendations = recommendations,
                                        fertilizerPlan = fertilizerPlan,
                                        isSavingAnalysis = isSavingAnalysis,
                                        onSelectCrop = { crop -> viewModel.selectCropForFertilizer(crop) },
                                        onSavePlan = { viewModel.saveCurrentSoilAnalysis() },
                                    )

                                    TerraTab.Farm -> FarmLogAndProfileScreen(
                                        profile = profile,
                                        analysesState = analysesState,
                                        onEditProfile = { isEditingProfile = true },
                                        onDeleteRecord = { id -> viewModel.deleteSoilAnalysis(id) },
                                        onSignOut = { signOut(credentialManager, scope) },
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
