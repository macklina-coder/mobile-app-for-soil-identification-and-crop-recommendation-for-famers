package com.example.agronomy

import com.example.model.CropRecommendation
import com.example.model.CropSpec
import com.example.model.FertilizerPlan
import com.example.model.FertilizerStage
import com.example.model.SoilInputState
import com.example.model.WeatherData
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object AgronomyEngine {

    fun recommendCrops(
        input: SoilInputState,
        weather: WeatherData?,
    ): List<CropRecommendation> {
        val tempC = if (input.syncWeather && weather != null) weather.temperatureC else estimateSeasonTemp(input.season)
        val effectiveMoisture = if (input.syncWeather && weather != null) {
            // Blend entered soil moisture with upcoming 5-day rain influence
            (input.moisture * 0.75 + (weather.fiveDayRainTotalMm.coerceAtMost(80.0) / 80.0 * 100.0) * 0.25)
                .coerceIn(5.0, 100.0)
        } else {
            input.moisture
        }

        return AgronomyCatalog.crops.map { crop ->
            scoreCrop(crop, input, tempC, effectiveMoisture)
        }.sortedByDescending { it.matchScore }
    }

    private fun scoreCrop(
        crop: CropSpec,
        input: SoilInputState,
        tempC: Double,
        moisture: Double,
    ): CropRecommendation {
        var score = 0.0
        val reasons = mutableListOf<String>()
        var caution: String? = null

        // 1. Soil Type suitability (30 pts)
        val soilIndex = crop.idealSoils.indexOf(input.soilTypeId)
        val soilLabel = AgronomyCatalog.findSoilById(input.soilTypeId).name
        when {
            soilIndex == 0 -> {
                score += 30.0
                reasons.add("Thrives in $soilLabel")
            }
            soilIndex in 1..2 -> {
                score += 25.0
                reasons.add("Well suited to $soilLabel")
            }
            soilIndex > 2 -> {
                score += 20.0
                reasons.add("Compatible with $soilLabel")
            }
            else -> {
                score += 8.0
                caution = "$soilLabel requires organic amendment for optimal ${crop.name} rooting."
            }
        }

        // 2. Soil pH compatibility (22 pts)
        val ph = input.ph
        when {
            ph in crop.idealPhMin..crop.idealPhMax -> {
                score += 22.0
                reasons.add("Ideal pH (${format1(ph)}) in ${format1(crop.idealPhMin)}-${format1(crop.idealPhMax)} band")
            }
            ph in crop.minPh..crop.maxPh -> {
                score += 15.0
            }
            else -> {
                val dist = if (ph < crop.minPh) crop.minPh - ph else ph - crop.maxPh
                score += (10.0 - dist * 6.0).coerceAtLeast(0.0)
                caution = caution ?: if (ph < crop.minPh) {
                    "Soil pH ${format1(ph)} is too acidic; lime recommended before sowing."
                } else {
                    "Soil pH ${format1(ph)} is alkaline; add gypsum/compost for nutrient uptake."
                }
            }
        }

        // 3. Temperature & Weather fit (20 pts)
        when {
            tempC in crop.minTempC..crop.maxTempC -> {
                score += 20.0
                reasons.add("Local temp (${format1(tempC)}°C) fits growth window")
            }
            else -> {
                val diff = if (tempC < crop.minTempC) crop.minTempC - tempC else tempC - crop.maxTempC
                score += (16.0 - diff * 1.8).coerceAtLeast(2.0)
                if (diff > 5.0 && caution == null) {
                    caution = "Current ${format1(tempC)}°C is outside ideal ${crop.minTempC.toInt()}-${crop.maxTempC.toInt()}°C range."
                }
            }
        }

        // 4. Moisture & Water fit (14 pts)
        when {
            moisture in crop.minMoisture..crop.maxMoisture -> {
                score += 14.0
            }
            else -> {
                val diff = if (moisture < crop.minMoisture) crop.minMoisture - moisture else moisture - crop.maxMoisture
                score += (11.0 - diff * 0.35).coerceAtLeast(1.0)
            }
        }

        // 5. NPK Alignment (8 pts)
        val nRatio = (input.nitrogen / max(crop.targetN, 1.0)).coerceIn(0.2, 1.5)
        val pRatio = (input.phosphorus / max(crop.targetP, 1.0)).coerceIn(0.2, 1.5)
        val kRatio = (input.potassium / max(crop.targetK, 1.0)).coerceIn(0.2, 1.5)
        val npkBalance = 1.0 - ((abs(1.0 - nRatio) + abs(1.0 - pRatio) + abs(1.0 - kRatio)) / 3.0).coerceIn(0.0, 1.0)
        score += npkBalance * 8.0
        if (npkBalance >= 0.65) {
            reasons.add("Strong baseline NPK match")
        }

        // 6. Season Alignment (6 pts)
        if (input.season in crop.seasons || "Year-Round" in crop.seasons) {
            score += 6.0
        } else {
            score += 1.5
            if (caution == null) {
                caution = "Typically grown in ${crop.seasons.joinToString("/")} rather than ${input.season}."
            }
        }

        val finalScore = score.roundToInt().coerceIn(18, 99)
        val tier = when {
            finalScore >= 82 -> "Highly Recommended"
            finalScore >= 66 -> "Good Fit"
            else -> "Moderate Fit"
        }

        return CropRecommendation(
            crop = crop,
            matchScore = finalScore,
            matchTier = tier,
            reasons = reasons.ifEmpty { listOf("Adaptable with targeted soil conditioning") },
            caution = caution,
        )
    }

    fun calculateFertilizerPlan(
        input: SoilInputState,
        crop: CropSpec,
        weather: WeatherData?,
    ): FertilizerPlan {
        val areaInHectares = if (input.areaUnit == "acres") {
            input.plotArea * 0.404686
        } else {
            input.plotArea
        }.coerceAtLeast(0.05)

        // Available soil nutrients contribute ~55% availability factor toward crop demand
        val deficitNPerHa = (crop.targetN - input.nitrogen * 0.55).coerceAtLeast(15.0)
        val deficitPPerHa = (crop.targetP - input.phosphorus * 0.55).coerceAtLeast(10.0)
        val deficitKPerHa = (crop.targetK - input.potassium * 0.55).coerceAtLeast(10.0)

        // Commercial conversion:
        // DAP (18-46-0) supplies P2O5 (0.46) and 18% N
        val dapKgPerHa = deficitPPerHa / 0.46
        val nSuppliedByDap = dapKgPerHa * 0.18
        val remainingNPerHa = (deficitNPerHa - nSuppliedByDap).coerceAtLeast(0.0)
        // Urea (46-0-0) supplies remaining N
        val ureaKgPerHa = remainingNPerHa / 0.46
        // MOP (0-0-60) supplies K2O
        val mopKgPerHa = deficitKPerHa / 0.60

        // Organic compost base scaled by organic carbon deficit
        val ocMultiplier = if (input.organicCarbon < 0.6) 4500.0 else if (input.organicCarbon < 1.0) 3000.0 else 1800.0

        val ureaTotal = (ureaKgPerHa * areaInHectares).roundTo1()
        val dapTotal = (dapKgPerHa * areaInHectares).roundTo1()
        val mopTotal = (mopKgPerHa * areaInHectares).roundTo1()
        val compostTotal = (ocMultiplier * areaInHectares).roundToInt().toDouble()

        val soilAmendment = when {
            input.ph < 5.5 -> "Apply ${(900 * areaInHectares).roundToInt()} kg Agricultural Lime / Dolomite 2 weeks before sowing to raise pH from ${format1(input.ph)} toward 6.2."
            input.ph > 8.0 -> "Apply ${(650 * areaInHectares).roundToInt()} kg Gypsum + organic compost to reduce alkalinity (pH ${format1(input.ph)}) and unlock Phosphorus & Zinc."
            input.organicCarbon < 0.6 -> "Organic Carbon (${format1(input.organicCarbon)}%) is low — enrich soil with green manure or vermicompost prior to tillage."
            else -> "Soil pH (${format1(input.ph)}) and organic status are balanced; standard micro-nutrient zinc sulfate (10 kg/ha) recommended if deficient."
        }

        val weatherAdvisory = when {
            weather == null -> "Apply Urea during cool morning/evening hours followed by light irrigation to minimize volatilization."
            weather.fiveDayRainTotalMm >= 25.0 -> "Heavy rain forecasted (${format1(weather.fiveDayRainTotalMm)} mm over 5 days): Delay top-dress Urea to avoid nitrogen leaching and runoff."
            weather.precipitationMm >= 4.0 -> "Active rain (${format1(weather.precipitationMm)} mm): Postpone surface broadcasting until fields drain to moist workability."
            weather.temperatureC >= 34.0 -> "High heat (${format1(weather.temperatureC)}°C): Incorporate Urea into moist soil or irrigate immediately after application to prevent ammonia loss."
            else -> "Favorable weather window (${format1(weather.temperatureC)}°C, ${weather.humidityPercent}% RH): Ideal conditions for basal DAP/MOP incorporation and split N application."
        }

        val stages = listOf(
            FertilizerStage(
                stageName = "1. Basal Dose (At Sowing / Transplanting)",
                timing = "Day 0",
                instructions = "Apply all ${dapTotal.toInt()} kg DAP + ${mopTotal.toInt()} kg MOP + ${(ureaTotal * 0.35).roundToInt()} kg Urea (35%) + ${compostTotal.toInt()} kg organic compost into root zone.",
            ),
            FertilizerStage(
                stageName = "2. Vegetative Top-Dressing",
                timing = "25 - 35 Days After Sowing",
                instructions = "Broadcast ${(ureaTotal * 0.40).roundToInt()} kg Urea (40%) on moist soil after weeding or light irrigation.",
            ),
            FertilizerStage(
                stageName = "3. Reproductive / Flowering Boost",
                timing = "50 - 60 Days After Sowing",
                instructions = "Apply remaining ${(ureaTotal * 0.25).roundToInt()} kg Urea (25%) during flowering/panicle initiation for grain & fruit fill.",
            ),
        )

        val summary = "Urea ${ureaTotal.toInt()} kg, DAP ${dapTotal.toInt()} kg, MOP ${mopTotal.toInt()} kg for ${format1(input.plotArea)} ${input.areaUnit}"

        return FertilizerPlan(
            cropName = crop.name,
            plotArea = input.plotArea,
            areaUnit = input.areaUnit,
            deficitNPerHa = deficitNPerHa.roundTo1(),
            deficitPPerHa = deficitPPerHa.roundTo1(),
            deficitKPerHa = deficitKPerHa.roundTo1(),
            ureaKgForPlot = ureaTotal,
            dapKgForPlot = dapTotal,
            mopKgForPlot = mopTotal,
            organicCompostKgForPlot = compostTotal,
            soilAmendment = soilAmendment,
            weatherTimingAdvisory = weatherAdvisory,
            stages = stages,
            summaryText = summary,
        )
    }

    private fun estimateSeasonTemp(season: String): Double = when (season) {
        "Rabi" -> 18.0
        "Zaid" -> 31.0
        "Kharif" -> 27.0
        else -> 24.0
    }

    private fun Double.roundTo1(): Double = (this * 10.0).roundToInt() / 10.0

    fun format1(value: Double): String = ((value * 10.0).roundToInt() / 10.0).toString()
}
