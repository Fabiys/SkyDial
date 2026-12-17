package com.chronocraft.clockwidget.weather

import org.json.JSONObject

enum class WeatherLocationMode(val titleRu: String) {
    GEOLOCATION("По геолокации"),
    MANUAL_CITY("Выбранный город")
}

data class CityOption(
    val name: String,
    val region: String,
    val lat: Double,
    val lon: Double,
    val geoId: Int = 213
) {
    val displayLabel: String
        get() = if (region.isNotBlank() && region != name) "$name, $region" else name
}

object PopularCities {
    val list: List<CityOption> = listOf(
        CityOption("Москва", "Россия", 55.7558, 37.6173, 213),
        CityOption("Санкт-Петербург", "Россия", 59.9343, 30.3351, 2),
        CityOption("Казань", "Татарстан", 55.7961, 49.1064, 43),
        CityOption("Екатеринбург", "Свердловская обл.", 56.8389, 60.6057, 54),
        CityOption("Новосибирск", "Новосибирская обл.", 55.0084, 82.9357, 65),
        CityOption("Сочи", "Краснодарский край", 43.5855, 39.7231, 239),
        CityOption("Краснодар", "Краснодарский край", 45.0355, 38.9753, 35),
        CityOption("Нижний Новгород", "Нижегородская обл.", 56.2965, 43.9361, 47),
        CityOption("Калининград", "Калининградская обл.", 54.7104, 20.4522, 22),
        CityOption("Самара", "Самарская обл.", 53.1959, 50.1002, 51),
        CityOption("Ростов-на-Дону", "Ростовская обл.", 47.2357, 39.7015, 39),
        CityOption("Владивосток", "Приморский край", 43.1155, 131.8855, 75)
    )
}

data class WeatherSettings(
    val locationMode: WeatherLocationMode = WeatherLocationMode.GEOLOCATION,
    val cityName: String = "Москва",
    val lat: Double = 55.7558,
    val lon: Double = 37.6173,
    val geoId: Int = 213,
    val refreshIntervalMinutes: Int = 30,
    val enableWeatherAlerts: Boolean = true,
    val enableThreatAlerts: Boolean = true,
    val enableWhitelistDetect: Boolean = true
) {
    fun toJson(): String = JSONObject().apply {
        put("locationMode", locationMode.name)
        put("cityName", cityName)
        put("lat", lat)
        put("lon", lon)
        put("geoId", geoId)
        put("refreshIntervalMinutes", refreshIntervalMinutes)
        put("enableWeatherAlerts", enableWeatherAlerts)
        put("enableThreatAlerts", enableThreatAlerts)
        put("enableWhitelistDetect", enableWhitelistDetect)
    }.toString()

    companion object {
        fun fromJson(raw: String?): WeatherSettings {
            if (raw.isNullOrBlank()) return WeatherSettings()
            return try {
                val j = JSONObject(raw)
                val mode = WeatherLocationMode.entries.firstOrNull { it.name == j.optString("locationMode") }
                    ?: WeatherLocationMode.GEOLOCATION
                WeatherSettings(
                    locationMode = mode,
                    cityName = j.optString("cityName", "Москва").ifBlank { "Москва" },
                    lat = j.optDouble("lat", 55.7558),
                    lon = j.optDouble("lon", 37.6173),
                    geoId = j.optInt("geoId", 213),
                    refreshIntervalMinutes = j.optInt("refreshIntervalMinutes", 30).coerceIn(15, 360),
                    enableWeatherAlerts = j.optBoolean("enableWeatherAlerts", true),
                    enableThreatAlerts = j.optBoolean("enableThreatAlerts", true),
                    enableWhitelistDetect = j.optBoolean("enableWhitelistDetect", true)
                )
            } catch (_: Exception) {
                WeatherSettings()
            }
        }
    }
}

data class DailyForecast(
    val dayLabel: String,
    val conditionCode: String,
    val tempMaxC: Int,
    val tempMinC: Int,
    val dateShort: String = "",
    val feelsLikeMaxC: Int = tempMaxC,
    val feelsLikeMinC: Int = tempMinC,
    val windSpeedMaxMs: Double = 0.0,
    val precipitationProb: Int = -1,
    val precipitationMm: Double = 0.0,
    val sunrise: String = "",
    val sunset: String = "",
    val uvIndexMax: Double = -1.0
) {
    val symbol: String
        get() = WeatherData.conditionToSymbol(conditionCode, isDay = true)

    val conditionRu: String
        get() = WeatherData.yandexConditionToRussian(conditionCode)

    val maxFormatted: String
        get() = if (tempMaxC > 0) "+$tempMaxC°" else "$tempMaxC°"

    val minFormatted: String
        get() = if (tempMinC > 0) "+$tempMinC°" else "$tempMinC°"

    val feelsMaxFormatted: String
        get() = if (feelsLikeMaxC > 0) "+$feelsLikeMaxC°" else "$feelsLikeMaxC°"

    val feelsMinFormatted: String
        get() = if (feelsLikeMinC > 0) "+$feelsLikeMinC°" else "$feelsLikeMinC°"

    fun toJsonObj(): JSONObject = JSONObject().apply {
        put("dayLabel", dayLabel)
        put("conditionCode", conditionCode)
        put("tempMaxC", tempMaxC)
        put("tempMinC", tempMinC)
        put("dateShort", dateShort)
        put("feelsLikeMaxC", feelsLikeMaxC)
        put("feelsLikeMinC", feelsLikeMinC)
        put("windSpeedMaxMs", windSpeedMaxMs)
        put("precipitationProb", precipitationProb)
        put("precipitationMm", precipitationMm)
        put("sunrise", sunrise)
        put("sunset", sunset)
        put("uvIndexMax", uvIndexMax)
    }

    companion object {
        fun fromJsonObj(j: JSONObject): DailyForecast {
            val tMax = j.optInt("tempMaxC", 0)
            val tMin = j.optInt("tempMinC", -2)
            return DailyForecast(
                dayLabel = j.optString("dayLabel", "Пн"),
                conditionCode = j.optString("conditionCode", "partly-cloudy"),
                tempMaxC = tMax,
                tempMinC = tMin,
                dateShort = j.optString("dateShort", ""),
                feelsLikeMaxC = j.optInt("feelsLikeMaxC", tMax),
                feelsLikeMinC = j.optInt("feelsLikeMinC", tMin),
                windSpeedMaxMs = j.optDouble("windSpeedMaxMs", 0.0),
                precipitationProb = j.optInt("precipitationProb", -1),
                precipitationMm = j.optDouble("precipitationMm", 0.0),
                sunrise = j.optString("sunrise", ""),
                sunset = j.optString("sunset", ""),
                uvIndexMax = j.optDouble("uvIndexMax", -1.0)
            )
        }
    }
}

data class AlertBanner(
    val title: String,
    val subtitle: String,
    val description: String,
    val category: String, // "uav", "missile", "pvo", "storm", "wind", "snow", "fog", "frost", "heat"
    val severity: Int = 2 // 2 = warning (amber), 3 = critical threat (red)
) {
    val shortBadge: String
        get() = when (category) {
            "missile" -> "🚀 РАКЕТА"
            "pvo" -> "🚨 ПВО"
            "uav" -> "🚨 БПЛА"
            "storm" -> "⛈️ ГРОЗА"
            "wind" -> "💨 ВЕТЕР"
            "snow" -> "❄️ МЕТЕЛЬ"
            "fog" -> "🌫️ ТУМАН"
            "frost" -> "🥶 МОРОЗ"
            "heat" -> "🔥 ЖАРА"
            else -> "⚠️ ВНИМАНИЕ"
        }

    fun toJsonObj(): JSONObject = JSONObject().apply {
        put("title", title)
        put("subtitle", subtitle)
        put("description", description)
        put("category", category)
        put("severity", severity)
    }

    companion object {
        fun fromJsonObj(j: JSONObject?): AlertBanner? {
            if (j == null) return null
            val title = j.optString("title", "")
            if (title.isBlank()) return null
            return AlertBanner(
                title = title,
                subtitle = j.optString("subtitle", ""),
                description = j.optString("description", ""),
                category = j.optString("category", "storm"),
                severity = j.optInt("severity", 2)
            )
        }
    }
}

data class HistoricalDayRecord(
    val dateLabel: String,
    val maxTempC: Int,
    val maxYear: Int,
    val minTempC: Int,
    val minYear: Int,
    val avgTempC: Int
) {
    val maxFormatted: String
        get() = if (maxTempC > 0) "+$maxTempC°" else "$maxTempC°"

    val minFormatted: String
        get() = if (minTempC > 0) "+$minTempC°" else "$minTempC°"

    val avgFormatted: String
        get() = if (avgTempC > 0) "+$avgTempC°" else "$avgTempC°"

    fun toJsonObj(): JSONObject = JSONObject().apply {
        put("dateLabel", dateLabel)
        put("maxTempC", maxTempC)
        put("maxYear", maxYear)
        put("minTempC", minTempC)
        put("minYear", minYear)
        put("avgTempC", avgTempC)
    }

    companion object {
        fun fromJsonObj(j: JSONObject?): HistoricalDayRecord? {
            if (j == null) return null
            val lbl = j.optString("dateLabel", "")
            if (lbl.isBlank()) return null
            return HistoricalDayRecord(
                dateLabel = lbl,
                maxTempC = j.optInt("maxTempC", 0),
                maxYear = j.optInt("maxYear", 2000),
                minTempC = j.optInt("minTempC", 0),
                minYear = j.optInt("minYear", 1980),
                avgTempC = j.optInt("avgTempC", 0)
            )
        }
    }
}

data class WeatherData(
    val tempC: Int,
    val feelsLikeC: Int,
    val conditionCode: String,
    val conditionTextRu: String,
    val windSpeedMs: Double,
    val humidityPercent: Int,
    val pressureMm: Int,
    val isDay: Boolean,
    val cityName: String,
    val yandexWebUrl: String = "https://yandex.ru/pogoda/",
    val sunrise: String = "",
    val sunset: String = "",
    val sourceLabel: String = "Яндекс.Погода",
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val dailyForecast: List<DailyForecast> = emptyList(),
    val weatherAlert: AlertBanner? = null,
    val threatAlert: AlertBanner? = null,
    val historicalRecord: HistoricalDayRecord? = null,
    val whitelistModeActive: Boolean = false,
    val vpnActive: Boolean = false
) {
    val tempFormatted: String
        get() = if (tempC > 0) "+$tempC°" else "$tempC°"

    val feelsLikeFormatted: String
        get() = if (feelsLikeC > 0) "+$feelsLikeC°" else "$feelsLikeC°"

    val symbol: String
        get() = conditionToSymbol(conditionCode, isDay)

    val shortWidgetBadge: String
        get() = "$symbol $tempFormatted"

    fun toJson(): String = JSONObject().apply {
        put("tempC", tempC)
        put("feelsLikeC", feelsLikeC)
        put("conditionCode", conditionCode)
        put("conditionTextRu", conditionTextRu)
        put("windSpeedMs", windSpeedMs)
        put("humidityPercent", humidityPercent)
        put("pressureMm", pressureMm)
        put("isDay", isDay)
        put("cityName", cityName)
        put("yandexWebUrl", yandexWebUrl)
        put("sunrise", sunrise)
        put("sunset", sunset)
        put("sourceLabel", sourceLabel)
        put("updatedAtMillis", updatedAtMillis)
        val arr = org.json.JSONArray()
        dailyForecast.forEach { arr.put(it.toJsonObj()) }
        put("dailyForecast", arr)
        weatherAlert?.let { put("weatherAlert", it.toJsonObj()) }
        threatAlert?.let { put("threatAlert", it.toJsonObj()) }
        historicalRecord?.let { put("historicalRecord", it.toJsonObj()) }
        put("whitelistModeActive", whitelistModeActive)
        put("vpnActive", vpnActive)
    }.toString()

    companion object {
        fun fromJson(raw: String?): WeatherData? {
            if (raw.isNullOrBlank()) return null
            return try {
                val j = JSONObject(raw)
                val forecastList = mutableListOf<DailyForecast>()
                val arr = j.optJSONArray("dailyForecast")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { forecastList.add(DailyForecast.fromJsonObj(it)) }
                    }
                }
                WeatherData(
                    tempC = j.getInt("tempC"),
                    feelsLikeC = j.optInt("feelsLikeC", j.getInt("tempC")),
                    conditionCode = j.optString("conditionCode", "partly-cloudy"),
                    conditionTextRu = j.optString("conditionTextRu", "Малооблачно"),
                    windSpeedMs = j.optDouble("windSpeedMs", 2.0),
                    humidityPercent = j.optInt("humidityPercent", 50),
                    pressureMm = j.optInt("pressureMm", 755),
                    isDay = j.optBoolean("isDay", true),
                    cityName = j.optString("cityName", "Москва"),
                    yandexWebUrl = j.optString("yandexWebUrl", "https://yandex.ru/pogoda/"),
                    sunrise = j.optString("sunrise", ""),
                    sunset = j.optString("sunset", ""),
                    sourceLabel = j.optString("sourceLabel", "Яндекс.Погода"),
                    updatedAtMillis = j.optLong("updatedAtMillis", System.currentTimeMillis()),
                    dailyForecast = forecastList,
                    weatherAlert = AlertBanner.fromJsonObj(j.optJSONObject("weatherAlert")),
                    threatAlert = AlertBanner.fromJsonObj(j.optJSONObject("threatAlert")),
                    historicalRecord = HistoricalDayRecord.fromJsonObj(j.optJSONObject("historicalRecord")),
                    whitelistModeActive = j.optBoolean("whitelistModeActive", false),
                    vpnActive = j.optBoolean("vpnActive", false)
                )
            } catch (_: Exception) {
                null
            }
        }

        fun yandexIconToCondition(icon: String): String {
            val lower = icon.lowercase().replace("_", "-")
            return when {
                lower.contains("ts") && lower.contains("ha") -> "thunderstorm-with-hail"
                lower.contains("ts") && lower.contains("ra") -> "thunderstorm-with-rain"
                lower.contains("ts") -> "thunderstorm"
                lower.contains("ra-sn") || lower.contains("sn-ra") -> "wet-snow"
                lower.contains("minus-sn") || lower.contains("-sn") && !lower.contains("plus") && lower.contains("--") -> "light-snow"
                lower.contains("plus-sn") || lower.contains("+sn") || lower.contains("bl") -> "snow-showers"
                lower.contains("sn") -> "snow"
                lower.contains("minus-ra") || lower.contains("-ra") && lower.contains("--") -> "light-rain"
                lower.contains("plus-ra") || lower.contains("+ra") -> "heavy-rain"
                lower.contains("ra") -> "rain"
                lower.startsWith("fg") -> "fog"
                lower.startsWith("skc") -> "clear"
                lower.startsWith("bkn") -> "partly-cloudy"
                lower.startsWith("ovc") -> "overcast"
                else -> "cloudy"
            }
        }

        fun yandexConditionToRussian(code: String): String = when (code) {
            "clear" -> "Ясно"
            "partly-cloudy" -> "Малооблачно"
            "cloudy" -> "Облачно"
            "overcast" -> "Пасмурно"
            "fog" -> "Туман"
            "drizzle", "light-rain" -> "Небольшой дождь"
            "rain", "moderate-rain" -> "Дождь"
            "heavy-rain", "continuous-heavy-rain", "showers" -> "Ливень"
            "wet-snow" -> "Дождь со снегом"
            "light-snow" -> "Небольшой снег"
            "snow" -> "Снег"
            "snow-showers" -> "Снегопад"
            "hail" -> "Град"
            "thunderstorm" -> "Гроза"
            "thunderstorm-with-rain" -> "Дождь с грозой"
            "thunderstorm-with-hail" -> "Гроза с градом"
            else -> "Облачно"
        }

        fun conditionToSymbol(code: String, isDay: Boolean): String = when (code) {
            "clear" -> if (isDay) "☀️" else "🌙"
            "partly-cloudy" -> if (isDay) "⛅" else "☁️"
            "cloudy" -> if (isDay) "🌥️" else "☁️"
            "overcast" -> "☁️"
            "fog" -> "🌫️"
            "drizzle", "light-rain" -> if (isDay) "🌦️" else "🌧️"
            "rain", "moderate-rain", "heavy-rain", "continuous-heavy-rain", "showers" -> "🌧️"
            "wet-snow", "light-snow", "snow" -> "🌨️"
            "snow-showers" -> "❄️"
            "hail", "thunderstorm-with-hail", "thunderstorm-with-rain" -> "⛈️"
            "thunderstorm" -> "🌩️"
            else -> if (isDay) "⛅" else "☁️"
        }
    }
}
