package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agronomy.AgronomyCatalog
import com.example.agronomy.AgronomyEngine
import com.example.data.FirestoreRepository
import com.example.data.GeocodingResult
import com.example.data.LocationWeatherRepository
import com.example.model.CropRecommendation
import com.example.model.CropSpec
import com.example.model.FarmerProfile
import com.example.model.FertilizerPlan
import com.example.model.SoilAnalysisRecord
import com.example.model.SoilInputState
import com.example.model.UiState
import com.example.model.WeatherData
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TerraCropViewModel(
    private val firestoreRepository: FirestoreRepository,
    private val weatherRepository: LocationWeatherRepository,
    private val currentUserId: String,
) : ViewModel() {

    val farmerProfileState: StateFlow<UiState<FarmerProfile?>> = firestoreRepository
        .observeFarmerProfile(currentUserId)
        .map<FarmerProfile?, UiState<FarmerProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing farmer profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load farmer profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val soilAnalysesState: StateFlow<UiState<List<SoilAnalysisRecord>>> = firestoreRepository
        .observeSoilAnalyses(currentUserId)
        .map<List<SoilAnalysisRecord>, UiState<List<SoilAnalysisRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing soil analyses", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load saved soil records"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    private val _weatherState = MutableStateFlow<UiState<WeatherData>>(UiState.Loading)
    val weatherState: StateFlow<UiState<WeatherData>> = _weatherState.asStateFlow()

    private val _soilInput = MutableStateFlow(SoilInputState())
    val soilInput: StateFlow<SoilInputState> = _soilInput.asStateFlow()

    private val _selectedCrop = MutableStateFlow(AgronomyCatalog.crops.first())
    val selectedCrop: StateFlow<CropSpec> = _selectedCrop.asStateFlow()

    private val _locationSearchResults = MutableStateFlow<List<GeocodingResult>>(emptyList())
    val locationSearchResults: StateFlow<List<GeocodingResult>> = _locationSearchResults.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _isSavingAnalysis = MutableStateFlow(false)
    val isSavingAnalysis: StateFlow<Boolean> = _isSavingAnalysis.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isDetectingGps = MutableStateFlow(false)
    val isDetectingGps: StateFlow<Boolean> = _isDetectingGps.asStateFlow()

    private val _detectedCoordinates = MutableStateFlow<Pair<Double, Double>?>(null)
    val detectedCoordinates: StateFlow<Pair<Double, Double>?> = _detectedCoordinates.asStateFlow()

    private val _detectedLocationLabel = MutableStateFlow<String?>(null)
    val detectedLocationLabel: StateFlow<String?> = _detectedLocationLabel.asStateFlow()

    val recommendations: StateFlow<List<CropRecommendation>> = combine(
        _soilInput,
        _weatherState,
    ) { input, weatherUi ->
        val weather = (weatherUi as? UiState.Success)?.data
        AgronomyEngine.recommendCrops(input, weather)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AgronomyEngine.recommendCrops(SoilInputState(), null),
    )

    val fertilizerPlan: StateFlow<FertilizerPlan> = combine(
        _soilInput,
        _selectedCrop,
        _weatherState,
    ) { input, crop, weatherUi ->
        val weather = (weatherUi as? UiState.Success)?.data
        AgronomyEngine.calculateFertilizerPlan(input, crop, weather)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AgronomyEngine.calculateFertilizerPlan(SoilInputState(), AgronomyCatalog.crops.first(), null),
    )

    private var hasSyncedInitialProfile = false

    init {
        viewModelScope.launch {
            farmerProfileState.collect { state ->
                if (state is UiState.Success) {
                    val profile = state.data
                    if (profile != null && !hasSyncedInitialProfile) {
                        hasSyncedInitialProfile = true
                        _soilInput.value = _soilInput.value.copy(
                            soilTypeId = profile.primarySoilType.ifBlank { "loamy" },
                            plotArea = if (profile.farmSize > 0.0) profile.farmSize else 2.5,
                            areaUnit = profile.farmSizeUnit.ifBlank { "acres" },
                        )
                        val lat = profile.latitude
                        val lon = profile.longitude
                        if (lat != null && lon != null) {
                            fetchWeatherForCoordinates(lat, lon, profile.locationName)
                        } else if (profile.locationName.isNotBlank()) {
                            fetchWeatherByLocationName(profile.locationName)
                        }
                    } else if (profile == null && _weatherState.value is UiState.Loading) {
                        _weatherState.value = UiState.Error("Enable GPS or enter your farm location to fetch live local weather.")
                    }
                }
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun updateSoilInput(transform: (SoilInputState) -> SoilInputState) {
        _soilInput.value = transform(_soilInput.value)
        val recs = AgronomyEngine.recommendCrops(
            _soilInput.value,
            (_weatherState.value as? UiState.Success)?.data,
        )
        recs.firstOrNull()?.let { top ->
            _selectedCrop.value = top.crop
        }
    }

    fun applySoilTypeFromGuide(soilTypeId: String) {
        val soil = AgronomyCatalog.findSoilById(soilTypeId)
        val midpointPh = ((soil.minPh + soil.maxPh) / 2.0 * 10.0).toInt() / 10.0
        updateSoilInput { current ->
            current.copy(soilTypeId = soil.id, ph = midpointPh)
        }
        _statusMessage.value = "Loaded ${soil.name} defaults into Soil Analyzer."
    }

    fun selectCropForFertilizer(crop: CropSpec) {
        _selectedCrop.value = crop
    }

    fun detectGpsAndFetchWeather(alsoSaveToProfile: Boolean = false) {
        viewModelScope.launch {
            _isDetectingGps.value = true
            _weatherState.value = UiState.Loading
            val coordsResult = weatherRepository.getCurrentDeviceCoordinates()
            coordsResult.onSuccess { resolved ->
                _detectedCoordinates.value = resolved.latitude to resolved.longitude
                _detectedLocationLabel.value = resolved.locationName
                fetchWeatherForCoordinates(resolved.latitude, resolved.longitude, resolved.locationName)
                if (alsoSaveToProfile) {
                    val existing = (farmerProfileState.value as? UiState.Success)?.data
                    if (existing != null) {
                        firestoreRepository.saveFarmerProfile(
                            existing.copy(
                                locationName = resolved.locationName,
                                latitude = resolved.latitude,
                                longitude = resolved.longitude,
                            )
                        )
                    }
                }
            }.onFailure { err ->
                _weatherState.value = UiState.Error(
                    err.localizedMessage ?: "Unable to read GPS location. Search your town/region manually."
                )
            }
            _isDetectingGps.value = false
        }
    }

    fun searchLocations(query: String) {
        viewModelScope.launch {
            weatherRepository.searchLocations(query).onSuccess { list ->
                _locationSearchResults.value = list
            }
        }
    }

    fun clearLocationSearchResults() {
        _locationSearchResults.value = emptyList()
    }

    fun selectGeocodedLocation(result: GeocodingResult, updateSavedProfile: Boolean = true) {
        val label = result.displayLabel()
        _detectedCoordinates.value = result.latitude to result.longitude
        _detectedLocationLabel.value = label
        _locationSearchResults.value = emptyList()
        fetchWeatherForCoordinates(result.latitude, result.longitude, label)

        if (updateSavedProfile) {
            val existing = (farmerProfileState.value as? UiState.Success)?.data
            if (existing != null) {
                viewModelScope.launch {
                    firestoreRepository.saveFarmerProfile(
                        existing.copy(
                            locationName = label,
                            latitude = result.latitude,
                            longitude = result.longitude,
                        )
                    )
                }
            }
        }
    }

    fun fetchWeatherByLocationName(locationName: String) {
        viewModelScope.launch {
            _weatherState.value = UiState.Loading
            val search = weatherRepository.searchLocations(locationName)
            val first = search.getOrNull()?.firstOrNull()
            if (first != null) {
                fetchWeatherForCoordinates(first.latitude, first.longitude, first.displayLabel())
            } else {
                _weatherState.value = UiState.Error("Could not resolve weather for \"$locationName\". Tap GPS or search another town.")
            }
        }
    }

    fun fetchWeatherForCoordinates(lat: Double, lon: Double, label: String) {
        viewModelScope.launch {
            _weatherState.value = UiState.Loading
            val result = weatherRepository.fetchWeather(lat, lon, label)
            result.onSuccess { weather ->
                _weatherState.value = UiState.Success(weather)
            }.onFailure { err ->
                _weatherState.value = UiState.Error(err.localizedMessage ?: "Failed to fetch local weather.")
            }
        }
    }

    fun saveFarmerProfile(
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
        onSaved: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSavingProfile.value = true
            val email = Firebase.auth.currentUser?.email.orEmpty()
            val profile = FarmerProfile(
                userId = currentUserId,
                farmerName = farmerName.trim(),
                email = email,
                phone = phone.trim(),
                locationName = locationName.trim(),
                latitude = latitude,
                longitude = longitude,
                farmSize = farmSize,
                farmSizeUnit = farmSizeUnit,
                primarySoilType = primarySoilType,
                irrigationType = irrigationType,
                farmingFocus = farmingFocus,
                experienceYears = experienceYears,
                profileCompleted = true,
            )
            val result = firestoreRepository.saveFarmerProfile(profile)
            result.onSuccess {
                _statusMessage.value = "Farmer profile saved."
                _soilInput.value = _soilInput.value.copy(
                    soilTypeId = primarySoilType,
                    plotArea = if (farmSize > 0.0) farmSize else _soilInput.value.plotArea,
                    areaUnit = farmSizeUnit,
                )
                if (latitude != null && longitude != null) {
                    fetchWeatherForCoordinates(latitude, longitude, locationName)
                } else if (locationName.isNotBlank()) {
                    fetchWeatherByLocationName(locationName)
                }
                onSaved()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not save profile."
            }
            _isSavingProfile.value = false
        }
    }

    fun saveCurrentSoilAnalysis() {
        viewModelScope.launch {
            _isSavingAnalysis.value = true
            val input = _soilInput.value
            val weather = (_weatherState.value as? UiState.Success)?.data
            val profile = (farmerProfileState.value as? UiState.Success)?.data
            val recs = recommendations.value
            val topRec = recs.firstOrNull()
            val topCropSpec = topRec?.crop ?: _selectedCrop.value
            val plan = AgronomyEngine.calculateFertilizerPlan(input, topCropSpec, weather)

            val record = SoilAnalysisRecord(
                userId = currentUserId,
                plotName = input.plotName.trim().ifBlank { "Main Field" },
                plotArea = input.plotArea,
                areaUnit = input.areaUnit,
                soilType = input.soilTypeId,
                ph = input.ph,
                nitrogen = input.nitrogen,
                phosphorus = input.phosphorus,
                potassium = input.potassium,
                moisture = input.moisture,
                organicCarbon = input.organicCarbon,
                season = input.season,
                locationName = weather?.locationName ?: profile?.locationName.orEmpty(),
                weatherTempC = weather?.temperatureC ?: 25.0,
                weatherHumidity = (weather?.humidityPercent ?: 60).toLong(),
                weatherRainMm = weather?.fiveDayRainTotalMm ?: 0.0,
                topCrop = topCropSpec.name,
                topCropScore = (topRec?.matchScore ?: 80).toLong(),
                recommendedCrops = recs.take(5).map { it.crop.name },
                fertilizerSummary = plan.summaryText,
            )

            firestoreRepository.saveSoilAnalysis(record)
                .onSuccess {
                    _statusMessage.value = "Saved soil report & ${topCropSpec.name} plan to Farm Log."
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to save soil analysis."
                }
            _isSavingAnalysis.value = false
        }
    }

    fun deleteSoilAnalysis(analysisId: String) {
        viewModelScope.launch {
            firestoreRepository.deleteSoilAnalysis(analysisId)
                .onSuccess { _statusMessage.value = "Removed soil record." }
                .onFailure { err -> _statusMessage.value = err.localizedMessage ?: "Delete failed." }
        }
    }

    companion object {
        private const val TAG = "TerraCropVM"
    }
}
