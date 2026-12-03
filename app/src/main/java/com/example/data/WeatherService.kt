package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import android.util.Log
import com.example.agronomy.AgronomyEngine
import com.example.model.DailyForecast
import com.example.model.WeatherData
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val current: CurrentWeatherDto? = null,
    val daily: DailyWeatherDto? = null,
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherDto(
    @Json(name = "temperature_2m") val temperature2m: Double = 0.0,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int = 0,
    @Json(name = "apparent_temperature") val apparentTemperature: Double = 0.0,
    val precipitation: Double = 0.0,
    @Json(name = "weather_code") val weatherCode: Int = 0,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double = 0.0,
    @Json(name = "soil_temperature_0cm") val soilTemperature0cm: Double? = null,
    @Json(name = "soil_moisture_0_to_1cm") val soilMoisture0To1cm: Double? = null,
)

@JsonClass(generateAdapter = true)
data class DailyWeatherDto(
    val time: List<String> = emptyList(),
    @Json(name = "weather_code") val weatherCode: List<Int> = emptyList(),
    @Json(name = "temperature_2m_max") val tempMax: List<Double> = emptyList(),
    @Json(name = "temperature_2m_min") val tempMin: List<Double> = emptyList(),
    @Json(name = "precipitation_sum") val precipitationSum: List<Double> = emptyList(),
    @Json(name = "precipitation_probability_max") val precipitationProbMax: List<Int?> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    val results: List<GeocodingResult>? = null,
)

@JsonClass(generateAdapter = true)
data class GeocodingResult(
    val name: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val country: String? = null,
    val admin1: String? = null,
) {
    fun displayLabel(): String = listOfNotNull(
        name.takeIf { it.isNotBlank() },
        admin1?.takeIf { it.isNotBlank() },
        country?.takeIf { it.isNotBlank() },
    ).joinToString(", ")
}

interface OpenMeteoForecastApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m,soil_temperature_0cm,soil_moisture_0_to_1cm",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max",
        @Query("forecast_days") forecastDays: Int = 5,
        @Query("timezone") timezone: String = "auto",
    ): OpenMeteoResponse
}

interface OpenMeteoGeocodingApi {
    @GET("v1/search")
    suspend fun searchLocation(
        @Query("name") name: String,
        @Query("count") count: Int = 5,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json",
    ): GeocodingResponse
}

data class ResolvedCoordinates(
    val latitude: Double,
    val longitude: Double,
    val locationName: String,
)

class LocationWeatherRepository(private val context: Context) {

    private val appContext = context.applicationContext

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val forecastApi: OpenMeteoForecastApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoForecastApi::class.java)

    private val geocodingApi: OpenMeteoGeocodingApi = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoGeocodingApi::class.java)

    @SuppressLint("MissingPermission")
    suspend fun getCurrentDeviceCoordinates(): Result<ResolvedCoordinates> {
        return try {
            val client = LocationServices.getFusedLocationProviderClient(appContext)
            val cts = CancellationTokenSource()
            val location = suspendCancellableCoroutine<android.location.Location?> { cont ->
                cont.invokeOnCancellation { cts.cancel() }
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            cont.resume(loc)
                        } else {
                            client.lastLocation
                                .addOnSuccessListener { last -> cont.resume(last) }
                                .addOnFailureListener { cont.resume(null) }
                        }
                    }
                    .addOnFailureListener {
                        client.lastLocation
                            .addOnSuccessListener { last -> cont.resume(last) }
                            .addOnFailureListener { cont.resume(null) }
                    }
            }

            if (location == null) {
                Result.failure(IllegalStateException("GPS coordinates unavailable. Try searching your village or district name."))
            } else {
                val placeName = reverseGeocode(location.latitude, location.longitude)
                Result.success(
                    ResolvedCoordinates(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        locationName = placeName,
                    )
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to obtain device GPS location", e)
            Result.failure(e)
        }
    }

    suspend fun searchLocations(query: String): Result<List<GeocodingResult>> = withContext(Dispatchers.IO) {
        try {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext Result.success(emptyList())
            val response = geocodingApi.searchLocation(name = trimmed)
            Result.success(response.results.orEmpty())
        } catch (e: Exception) {
            Log.w(TAG, "Geocoding search failed", e)
            Result.failure(e)
        }
    }

    suspend fun fetchWeather(
        latitude: Double,
        longitude: Double,
        locationName: String,
    ): Result<WeatherData> = withContext(Dispatchers.IO) {
        try {
            val response = forecastApi.getForecast(latitude = latitude, longitude = longitude)
            val current = response.current
                ?: return@withContext Result.failure(IllegalStateException("Weather payload missing current conditions"))
            val daily = response.daily

            val forecasts = if (daily != null) {
                daily.time.indices.map { i ->
                    DailyForecast(
                        date = daily.time.getOrElse(i) { "" },
                        tempMaxC = daily.tempMax.getOrElse(i) { current.temperature2m },
                        tempMinC = daily.tempMin.getOrElse(i) { current.temperature2m - 6.0 },
                        precipitationMm = daily.precipitationSum.getOrElse(i) { 0.0 },
                        precipitationProb = daily.precipitationProbMax.getOrNull(i) ?: 0,
                        weatherCode = daily.weatherCode.getOrElse(i) { 0 },
                    )
                }
            } else {
                emptyList()
            }

            val fiveDayRain = forecasts.sumOf { it.precipitationMm }
            val condition = weatherCodeToLabel(current.weatherCode)
            val advisory = buildFarmingAdvisory(
                tempC = current.temperature2m,
                humidity = current.relativeHumidity2m,
                currentRain = current.precipitation,
                fiveDayRain = fiveDayRain,
                windSpeed = current.windSpeed10m,
            )
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

            Result.success(
                WeatherData(
                    locationName = locationName.ifBlank { "${AgronomyEngine.format1(latitude)}, ${AgronomyEngine.format1(longitude)}" },
                    latitude = latitude,
                    longitude = longitude,
                    temperatureC = current.temperature2m,
                    apparentTempC = current.apparentTemperature,
                    humidityPercent = current.relativeHumidity2m,
                    windSpeedKmh = current.windSpeed10m,
                    precipitationMm = current.precipitation,
                    soilTempC = current.soilTemperature0cm,
                    soilMoistureFraction = current.soilMoisture0To1cm,
                    weatherCode = current.weatherCode,
                    conditionLabel = condition,
                    fiveDayRainTotalMm = fiveDayRain,
                    dailyForecasts = forecasts,
                    farmingAdvisory = advisory,
                    fetchedAtLabel = "Updated ${timeFormat.format(Date())}",
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch Open-Meteo weather", e)
            Result.failure(e)
        }
    }

    private suspend fun reverseGeocode(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(appContext, Locale.getDefault())
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lon, 1) { list -> cont.resume(list) }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1).orEmpty()
            }
            val addr = addresses.firstOrNull()
            val label = listOfNotNull(
                addr?.locality ?: addr?.subAdminArea,
                addr?.adminArea,
                addr?.countryName,
            ).distinct().joinToString(", ")
            label.ifBlank { "Lat ${AgronomyEngine.format1(lat)}, Lon ${AgronomyEngine.format1(lon)}" }
        } catch (_: Exception) {
            "Lat ${AgronomyEngine.format1(lat)}, Lon ${AgronomyEngine.format1(lon)}"
        }
    }

    private fun buildFarmingAdvisory(
        tempC: Double,
        humidity: Int,
        currentRain: Double,
        fiveDayRain: Double,
        windSpeed: Double,
    ): String = when {
        currentRain >= 5.0 -> "Active rainfall (${AgronomyEngine.format1(currentRain)} mm): Avoid spraying or broadcasting Urea; check field drainage channels."
        fiveDayRain >= 30.0 -> "Significant rain (${AgronomyEngine.format1(fiveDayRain)} mm) forecast over 5 days: Ideal for paddy/sowing, but postpone nitrogen top-dressing."
        windSpeed >= 25.0 -> "Gusty winds (${AgronomyEngine.format1(windSpeed)} km/h): Delay foliar micronutrient sprays to avoid drift."
        tempC >= 35.0 && humidity < 40 -> "Hot & dry (${AgronomyEngine.format1(tempC)}°C): Schedule irrigation in early morning or dusk and mulch topsoil."
        humidity >= 85 && tempC in 20.0..30.0 -> "Warm & humid ($humidity% RH): Monitor crops closely for fungal leaf blight or powdery mildew."
        else -> "Favorable field window (${AgronomyEngine.format1(tempC)}°C, $humidity% RH): Good conditions for soil preparation, sowing, and balanced NPK application."
    }

    companion object {
        private const val TAG = "WeatherRepo"

        fun weatherCodeToLabel(code: Int): String = when (code) {
            0 -> "Clear Sky"
            1, 2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Morning Fog"
            51, 53, 55 -> "Light Drizzle"
            61, 63, 65 -> "Rainy"
            71, 73, 75 -> "Snow"
            80, 81, 82 -> "Rain Showers"
            95, 96, 99 -> "Thunderstorm"
            else -> "Fair Weather"
        }
    }
}
