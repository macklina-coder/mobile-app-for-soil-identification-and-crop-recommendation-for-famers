package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FarmerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val farmerName: String = "",
    val email: String = "",
    val phone: String = "",
    val locationName: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val farmSize: Double = 2.0,
    val farmSizeUnit: String = "acres",
    val primarySoilType: String = "loamy",
    val irrigationType: String = "Rainfed",
    val farmingFocus: String = "Mixed Farming",
    val experienceYears: Long = 1L,
    val profileCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "farmerName" to farmerName.trim().take(60),
            "email" to email.trim().take(120),
            "phone" to phone.trim().take(30),
            "locationName" to locationName.trim().take(120),
            "latitude" to latitude,
            "longitude" to longitude,
            "farmSize" to farmSize.coerceIn(0.0, 100000.0),
            "farmSizeUnit" to if (farmSizeUnit == "hectares") "hectares" else "acres",
            "primarySoilType" to primarySoilType.ifBlank { "loamy" }.take(40),
            "irrigationType" to irrigationType.ifBlank { "Rainfed" }.take(40),
            "farmingFocus" to farmingFocus.ifBlank { "Mixed Farming" }.take(60),
            "experienceYears" to experienceYears.coerceIn(0L, 100L),
            "profileCompleted" to profileCompleted,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toUpdateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "farmerName" to farmerName.trim().take(60),
            "email" to email.trim().take(120),
            "phone" to phone.trim().take(30),
            "locationName" to locationName.trim().take(120),
            "latitude" to latitude,
            "longitude" to longitude,
            "farmSize" to farmSize.coerceIn(0.0, 100000.0),
            "farmSizeUnit" to if (farmSizeUnit == "hectares") "hectares" else "acres",
            "primarySoilType" to primarySoilType.ifBlank { "loamy" }.take(40),
            "irrigationType" to irrigationType.ifBlank { "Rainfed" }.take(40),
            "farmingFocus" to farmingFocus.ifBlank { "Mixed Farming" }.take(60),
            "experienceYears" to experienceYears.coerceIn(0L, 100L),
            "profileCompleted" to profileCompleted,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class SoilAnalysisRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val plotName: String = "",
    val plotArea: Double = 1.0,
    val areaUnit: String = "acres",
    val soilType: String = "loamy",
    val ph: Double = 6.5,
    val nitrogen: Double = 65.0,
    val phosphorus: Double = 40.0,
    val potassium: Double = 55.0,
    val moisture: Double = 45.0,
    val organicCarbon: Double = 0.8,
    val season: String = "Kharif",
    val locationName: String = "",
    val weatherTempC: Double = 26.0,
    val weatherHumidity: Long = 60L,
    val weatherRainMm: Double = 12.0,
    val topCrop: String = "",
    val topCropScore: Long = 0L,
    val recommendedCrops: List<String> = emptyList(),
    val fertilizerSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        return mapOf(
            "userId" to uid,
            "plotName" to plotName.trim().ifBlank { "Main Plot" }.take(80),
            "plotArea" to plotArea.coerceIn(0.1, 10000.0),
            "areaUnit" to if (areaUnit == "hectares") "hectares" else "acres",
            "soilType" to soilType.ifBlank { "loamy" }.take(40),
            "ph" to ph.coerceIn(3.0, 10.0),
            "nitrogen" to nitrogen.coerceIn(0.0, 500.0),
            "phosphorus" to phosphorus.coerceIn(0.0, 500.0),
            "potassium" to potassium.coerceIn(0.0, 500.0),
            "moisture" to moisture.coerceIn(0.0, 100.0),
            "organicCarbon" to organicCarbon.coerceIn(0.0, 15.0),
            "season" to season.ifBlank { "Kharif" }.take(30),
            "locationName" to locationName.trim().take(120),
            "weatherTempC" to weatherTempC.coerceIn(-50.0, 65.0),
            "weatherHumidity" to weatherHumidity.coerceIn(0L, 100L),
            "weatherRainMm" to weatherRainMm.coerceIn(0.0, 1000.0),
            "topCrop" to topCrop.trim().ifBlank { "Maize" }.take(60),
            "topCropScore" to topCropScore.coerceIn(0L, 100L),
            "recommendedCrops" to recommendedCrops.take(5),
            "fertilizerSummary" to fertilizerSummary.trim().take(500),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }
}

data class SoilTypeInfo(
    val id: String,
    val name: String,
    val subtitle: String,
    val sandPercent: Int,
    val siltPercent: Int,
    val clayPercent: Int,
    val phRange: String,
    val minPh: Double,
    val maxPh: Double,
    val waterRetention: String,
    val drainage: String,
    val naturalFertility: String,
    val colorHex: Long,
    val description: String,
    val strengths: List<String>,
    val challenges: List<String>,
    val bestCrops: List<String>,
    val amendmentAdvice: String,
)

data class SoilInputState(
    val plotName: String = "North Field",
    val plotArea: Double = 2.5,
    val areaUnit: String = "acres",
    val soilTypeId: String = "loamy",
    val ph: Double = 6.5,
    val nitrogen: Double = 70.0,
    val phosphorus: Double = 42.0,
    val potassium: Double = 55.0,
    val moisture: Double = 48.0,
    val organicCarbon: Double = 0.85,
    val season: String = "Kharif",
    val syncWeather: Boolean = true,
)

data class CropSpec(
    val id: String,
    val name: String,
    val category: String,
    val idealSoils: List<String>,
    val minPh: Double,
    val maxPh: Double,
    val idealPhMin: Double,
    val idealPhMax: Double,
    val targetN: Double,
    val targetP: Double,
    val targetK: Double,
    val minTempC: Double,
    val maxTempC: Double,
    val minMoisture: Double,
    val maxMoisture: Double,
    val seasons: List<String>,
    val durationDays: String,
    val expectedYield: String,
    val waterNeed: String,
    val sowingTip: String,
)

data class CropRecommendation(
    val crop: CropSpec,
    val matchScore: Int,
    val matchTier: String,
    val reasons: List<String>,
    val caution: String?,
)

data class FertilizerStage(
    val stageName: String,
    val timing: String,
    val instructions: String,
)

data class FertilizerPlan(
    val cropName: String,
    val plotArea: Double,
    val areaUnit: String,
    val deficitNPerHa: Double,
    val deficitPPerHa: Double,
    val deficitKPerHa: Double,
    val ureaKgForPlot: Double,
    val dapKgForPlot: Double,
    val mopKgForPlot: Double,
    val organicCompostKgForPlot: Double,
    val soilAmendment: String,
    val weatherTimingAdvisory: String,
    val stages: List<FertilizerStage>,
    val summaryText: String,
)

data class DailyForecast(
    val date: String,
    val tempMaxC: Double,
    val tempMinC: Double,
    val precipitationMm: Double,
    val precipitationProb: Int,
    val weatherCode: Int,
)

data class WeatherData(
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val temperatureC: Double,
    val apparentTempC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val precipitationMm: Double,
    val soilTempC: Double?,
    val soilMoistureFraction: Double?,
    val weatherCode: Int,
    val conditionLabel: String,
    val fiveDayRainTotalMm: Double,
    val dailyForecasts: List<DailyForecast>,
    val farmingAdvisory: String,
    val fetchedAtLabel: String,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
