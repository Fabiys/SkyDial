package com.chronocraft.clockwidget.weather

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.roundToInt

sealed class WeatherFetchResult {
    data class Success(val data: WeatherData, val note: String? = null) : WeatherFetchResult()
    data class Error(val message: String) : WeatherFetchResult()
}

private data class ExtraMetrics(
    val feelsLikeC: Int,
    val windSpeedMs: Double,
    val humidityPercent: Int,
    val pressureMm: Int,
    val fallbackTempC: Int,
    val fallbackCondition: String,
    val fallbackIsDay: Boolean,
    val dailyForecast: List<DailyForecast> = emptyList()
)

object YandexWeatherRepository {

    suspend fun refreshWeather(context: Context, settings: WeatherSettings): WeatherFetchResult =
        withContext(Dispatchers.IO) {
            var lat = settings.lat
            var lon = settings.lon
            var city = settings.cityName
            var geoId = settings.geoId

            var statusNote: String? = null
            if (settings.locationMode == WeatherLocationMode.GEOLOCATION) {
                val resolved = LocationHelper.getCurrentLocation(context)
                if (resolved != null) {
                    lat = resolved.lat
                    lon = resolved.lon
                    city = resolved.cityName
                    // Resolve Yandex geoid for the detected city name
                    val matchedCity = searchYandexGeoSuggest(city).firstOrNull()
                    if (matchedCity != null && matchedCity.geoId > 0) {
                        geoId = matchedCity.geoId
                        city = matchedCity.name
                    } else {
                        geoId = resolveYandexGeoIdByIp() ?: geoId
                    }
                    WeatherStore.saveSettings(
                        context,
                        settings.copy(lat = lat, lon = lon, cityName = city, geoId = geoId)
                    )
                } else {
                    if (!LocationHelper.hasLocationPermission(context)) {
                        statusNote = "Разрешите доступ к геолокации для точного определения местоположения"
                    }
                    // Fallback to IP-based region from Yandex when permission is pending or GPS has no fix yet
                    val ipGeo = resolveYandexGeoIdByIp()
                    if (ipGeo != null) {
                        geoId = ipGeo
                    }
                }
            }

            if (geoId <= 0) {
                geoId = searchYandexGeoSuggest(city).firstOrNull()?.geoId ?: 213
            }

            // 1. Primary: Official open Yandex weather endpoint (no API key needed!)
            val yandexMain = fetchFromYandexPublicSync(geoId, lat, lon, city)
            // 2. Enrich secondary atmospheric stats (feels_like, humidity, wind, pressure)
            val extra = fetchSecondaryMetrics(lat, lon)

            if (yandexMain != null) {
                val mergedBase = if (extra != null) {
                    val syncedDaily = extra.dailyForecast.mapIndexed { idx, d ->
                        if (idx == 0) d.copy(conditionCode = yandexMain.conditionCode) else d
                    }
                    val todayExtra = syncedDaily.firstOrNull()
                    yandexMain.copy(
                        feelsLikeC = extra.feelsLikeC,
                        windSpeedMs = extra.windSpeedMs,
                        humidityPercent = extra.humidityPercent,
                        pressureMm = extra.pressureMm,
                        sunrise = yandexMain.sunrise.ifBlank { todayExtra?.sunrise.orEmpty() },
                        sunset = yandexMain.sunset.ifBlank { todayExtra?.sunset.orEmpty() },
                        dailyForecast = syncedDaily
                    )
                } else {
                    yandexMain
                }
                val wAlert = if (settings.enableWeatherAlerts) {
                    AlertRepository.detectWeatherAlert(mergedBase.tempC, mergedBase.windSpeedMs, mergedBase.conditionCode)
                } else null
                val tAlert = if (settings.enableThreatAlerts) {
                    AlertRepository.fetchRegionalThreatAlert(mergedBase.cityName, lat, lon)
                } else null
                val cached = WeatherStore.getCachedWeather(context)
                val todayLabel = formatTodayRussianLabel()
                val hist = if (cached?.historicalRecord != null &&
                    cached.historicalRecord.dateLabel == todayLabel &&
                    cached.cityName.equals(mergedBase.cityName, ignoreCase = true)
                ) {
                    cached.historicalRecord
                } else {
                    fetchHistoricalDayRecord(lat, lon, todayLabel) ?: cached?.historicalRecord
                }
                val (isWhitelist, isVpn) = if (settings.enableWhitelistDetect) {
                    AlertRepository.detectWhitelistMode(context)
                } else false to false
                val merged = mergedBase.copy(
                    weatherAlert = wAlert,
                    threatAlert = tAlert,
                    historicalRecord = hist,
                    whitelistModeActive = isWhitelist,
                    vpnActive = isVpn
                )
                WeatherStore.saveCachedWeather(context, merged)
                return@withContext WeatherFetchResult.Success(merged, note = statusNote)
            }

            // Fallback if Yandex time/sync is temporarily unreachable
            if (extra != null) {
                val latStr = String.format(Locale.US, "%.4f", lat)
                val lonStr = String.format(Locale.US, "%.4f", lon)
                val wAlert = if (settings.enableWeatherAlerts) {
                    AlertRepository.detectWeatherAlert(extra.fallbackTempC, extra.windSpeedMs, extra.fallbackCondition)
                } else null
                val tAlert = if (settings.enableThreatAlerts) {
                    AlertRepository.fetchRegionalThreatAlert(city, lat, lon)
                } else null
                val cached = WeatherStore.getCachedWeather(context)
                val todayLabel = formatTodayRussianLabel()
                val hist = if (cached?.historicalRecord != null &&
                    cached.historicalRecord.dateLabel == todayLabel &&
                    cached.cityName.equals(city, ignoreCase = true)
                ) {
                    cached.historicalRecord
                } else {
                    fetchHistoricalDayRecord(lat, lon, todayLabel) ?: cached?.historicalRecord
                }
                val (isWhitelist, isVpn) = if (settings.enableWhitelistDetect) {
                    AlertRepository.detectWhitelistMode(context)
                } else false to false
                val todayExtra = extra.dailyForecast.firstOrNull()
                val fallback = WeatherData(
                    tempC = extra.fallbackTempC,
                    feelsLikeC = extra.feelsLikeC,
                    conditionCode = extra.fallbackCondition,
                    conditionTextRu = WeatherData.yandexConditionToRussian(extra.fallbackCondition),
                    windSpeedMs = extra.windSpeedMs,
                    humidityPercent = extra.humidityPercent,
                    pressureMm = extra.pressureMm,
                    isDay = extra.fallbackIsDay,
                    cityName = city,
                    yandexWebUrl = "https://yandex.ru/pogoda/?lat=$latStr&lon=$lonStr",
                    sunrise = todayExtra?.sunrise.orEmpty(),
                    sunset = todayExtra?.sunset.orEmpty(),
                    sourceLabel = "Погода (онлайн)",
                    dailyForecast = extra.dailyForecast,
                    weatherAlert = wAlert,
                    threatAlert = tAlert,
                    historicalRecord = hist,
                    whitelistModeActive = isWhitelist,
                    vpnActive = isVpn
                )
                WeatherStore.saveCachedWeather(context, fallback)
                return@withContext WeatherFetchResult.Success(fallback, note = statusNote)
            }

            WeatherFetchResult.Error("Не удалось загрузить погоду. Проверьте подключение к интернету.")
        }

    private fun fetchFromYandexPublicSync(
        geoId: Int,
        lat: Double,
        lon: Double,
        fallbackCity: String
    ): WeatherData? {
        return try {
            val urlStr = "https://yandex.ru/time/sync.json?geo=$geoId&lang=ru"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14)")
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()

            val clocks = JSONObject(body).optJSONObject("clocks") ?: return null
            val clockObj = clocks.optJSONObject(geoId.toString())
                ?: clocks.keys().asSequence().firstOrNull()?.let { clocks.optJSONObject(it) }
                ?: return null
            val weatherObj = clockObj.optJSONObject("weather") ?: return null

            val temp = weatherObj.optDouble("temp", Double.NaN)
            if (temp.isNaN()) return null
            val icon = weatherObj.optString("icon", "bkn-d")
            val cond = WeatherData.yandexIconToCondition(icon)
            val isNight = clockObj.optBoolean("isNight", icon.endsWith("-n"))
            val name = clockObj.optString("name", fallbackCity).ifBlank { fallbackCity }
            val latStr = String.format(Locale.US, "%.4f", lat)
            val lonStr = String.format(Locale.US, "%.4f", lon)
            val webLink = weatherObj.optString("link", "https://yandex.ru/pogoda/$geoId?lat=$latStr&lon=$lonStr")
                .ifBlank { "https://yandex.ru/pogoda/$geoId?lat=$latStr&lon=$lonStr" }

            WeatherData(
                tempC = temp.roundToInt(),
                feelsLikeC = temp.roundToInt(),
                conditionCode = cond,
                conditionTextRu = WeatherData.yandexConditionToRussian(cond),
                windSpeedMs = 0.0,
                humidityPercent = 65,
                pressureMm = 755,
                isDay = !isNight,
                cityName = name,
                yandexWebUrl = webLink,
                sunrise = clockObj.optString("sunrise", ""),
                sunset = clockObj.optString("sunset", ""),
                sourceLabel = "Яндекс.Погода"
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveYandexGeoIdByIp(): Int? {
        return try {
            val conn = (URL("https://export.yandex.ru/bar/reginfo.xml").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val xml = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()
            val match = Regex("""<region\s+id="(\d+)"""").find(xml)
            match?.groupValues?.getOrNull(1)?.toIntOrNull()
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchSecondaryMetrics(lat: Double, lon: Double): ExtraMetrics? {
        return try {
            val latStr = String.format(Locale.US, "%.4f", lat)
            val lonStr = String.format(Locale.US, "%.4f", lon)
            val urlStr =
                "https://api.open-meteo.com/v1/forecast?latitude=$latStr&longitude=$lonStr" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,surface_pressure,wind_speed_10m" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min,apparent_temperature_max,apparent_temperature_min,sunrise,sunset,precipitation_sum,precipitation_probability_max,wind_speed_10m_max,uv_index_max" +
                    "&timezone=auto&forecast_days=16&wind_speed_unit=ms"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val root = JSONObject(body)
            val current = root.optJSONObject("current") ?: return null
            val temp = current.optDouble("temperature_2m", 0.0).roundToInt()
            val feels = current.optDouble("apparent_temperature", temp.toDouble()).roundToInt()
            val humidity = current.optInt("relative_humidity_2m", 55)
            val wind = current.optDouble("wind_speed_10m", 0.0)
            val pressureMm = (current.optDouble("surface_pressure", 1013.0) * 0.750062).roundToInt()
            val isDay = current.optInt("is_day", 1) == 1
            val cond = wmoToYandexCondition(current.optInt("weather_code", 2))

            val dailyList = parseDailyForecast(root.optJSONObject("daily"))

            ExtraMetrics(
                feelsLikeC = feels,
                windSpeedMs = wind,
                humidityPercent = humidity,
                pressureMm = pressureMm,
                fallbackTempC = temp,
                fallbackCondition = cond,
                fallbackIsDay = isDay,
                dailyForecast = dailyList
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun searchCities(query: String): List<CityOption> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext PopularCities.list

        val localMatches = PopularCities.list.filter {
            it.name.contains(trimmed, ignoreCase = true)
        }
        val yandexMatches = searchYandexGeoSuggest(trimmed)
        (localMatches + yandexMatches).distinctBy { "${it.name}_${it.geoId}" }.take(8)
    }

    private fun searchYandexGeoSuggest(query: String): List<CityOption> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val urlStr = "https://suggest-maps.yandex.ru/suggest-geo?v=7&search_type=tp&lang=ru_RU&part=$encoded"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return emptyList()
            }
            val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
            conn.disconnect()

            // Response is JSONP: suggest.apply({...})
            val start = raw.indexOf('{')
            val end = raw.lastIndexOf('}')
            if (start < 0 || end <= start) return emptyList()
            val json = JSONObject(raw.substring(start, end + 1))
            val results = json.optJSONArray("results") ?: return emptyList()

            buildList {
                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val kind = item.optString("kind", "")
                    val geoId = item.optInt("geoid", 0)
                    val name = item.optString("name", "")
                    val desc = item.optString("desc", "")
                    val lat = item.optDouble("lat", Double.NaN)
                    val lon = item.optDouble("lon", Double.NaN)
                    if (geoId > 0 && name.isNotBlank() && !lat.isNaN() && !lon.isNaN() &&
                        (kind == "locality" || kind == "province" || kind == "area" || kind.isEmpty())
                    ) {
                        add(CityOption(name, desc, lat, lon, geoId))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseDailyForecast(daily: JSONObject?): List<DailyForecast> {
        if (daily == null) return emptyList()
        val times = daily.optJSONArray("time") ?: return emptyList()
        val codes = daily.optJSONArray("weather_code") ?: return emptyList()
        val maxes = daily.optJSONArray("temperature_2m_max") ?: return emptyList()
        val mins = daily.optJSONArray("temperature_2m_min") ?: return emptyList()
        val feelsMaxes = daily.optJSONArray("apparent_temperature_max")
        val feelsMins = daily.optJSONArray("apparent_temperature_min")
        val sunrises = daily.optJSONArray("sunrise")
        val sunsets = daily.optJSONArray("sunset")
        val precipSums = daily.optJSONArray("precipitation_sum")
        val precipProbs = daily.optJSONArray("precipitation_probability_max")
        val windMaxes = daily.optJSONArray("wind_speed_10m_max")
        val uvMaxes = daily.optJSONArray("uv_index_max")

        val ruLocale = Locale.forLanguageTag("ru-RU")
        val isoFmt = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = java.text.SimpleDateFormat("EEE", ruLocale)
        val dateFmt = java.text.SimpleDateFormat("d MMM", ruLocale)
        val count = minOf(times.length(), codes.length(), maxes.length(), mins.length(), 16)
        return buildList {
            for (i in 0 until count) {
                val dateStr = times.optString(i, "")
                val parsedDate = try { isoFmt.parse(dateStr) } catch (_: Exception) { null }
                val label = if (parsedDate != null) dayFmt.format(parsedDate).replace(".", "").uppercase(ruLocale) else "Д${i + 1}"
                val shortDate = if (parsedDate != null) dateFmt.format(parsedDate).replace(".", "") else ""
                val cond = wmoToYandexCondition(codes.optInt(i, 2))
                val tMax = maxes.optDouble(i, 0.0).roundToInt()
                val tMin = mins.optDouble(i, tMax - 4.0).roundToInt()
                val fMax = feelsMaxes?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.roundToInt() ?: tMax
                val fMin = feelsMins?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.roundToInt() ?: tMin
                val sunriseHm = sunrises?.optString(i, "")?.substringAfter('T', "")?.take(5).orEmpty()
                val sunsetHm = sunsets?.optString(i, "")?.substringAfter('T', "")?.take(5).orEmpty()
                val precipMm = precipSums?.optDouble(i, 0.0)?.takeIf { !it.isNaN() } ?: 0.0
                val precipProb = if (precipProbs != null && !precipProbs.isNull(i)) precipProbs.optInt(i, -1) else -1
                val windMax = windMaxes?.optDouble(i, 0.0)?.takeIf { !it.isNaN() } ?: 0.0
                val uvMax = uvMaxes?.optDouble(i, -1.0)?.takeIf { !it.isNaN() } ?: -1.0
                add(
                    DailyForecast(
                        dayLabel = label,
                        conditionCode = cond,
                        tempMaxC = tMax,
                        tempMinC = tMin,
                        dateShort = shortDate,
                        feelsLikeMaxC = fMax,
                        feelsLikeMinC = fMin,
                        windSpeedMaxMs = windMax,
                        precipitationProb = precipProb,
                        precipitationMm = precipMm,
                        sunrise = sunriseHm,
                        sunset = sunsetHm,
                        uvIndexMax = uvMax
                    )
                )
            }
        }
    }

    private fun formatTodayRussianLabel(): String {
        val ru = Locale.forLanguageTag("ru-RU")
        return java.text.SimpleDateFormat("d MMMM", ru).format(java.util.Date())
    }

    private fun fetchHistoricalDayRecord(lat: Double, lon: Double, dateLabel: String): HistoricalDayRecord? {
        return try {
            val latStr = String.format(Locale.US, "%.2f", lat)
            val lonStr = String.format(Locale.US, "%.2f", lon)
            val urlStr = "https://archive-api.open-meteo.com/v1/archive?latitude=$latStr&longitude=$lonStr" +
                "&start_date=1975-01-01&end_date=2025-12-31&daily=temperature_2m_max,temperature_2m_min&timezone=auto"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 8000
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val daily = JSONObject(body).optJSONObject("daily") ?: return null
            val times = daily.optJSONArray("time") ?: return null
            val maxes = daily.optJSONArray("temperature_2m_max") ?: return null
            val mins = daily.optJSONArray("temperature_2m_min") ?: return null

            val targetSuffix = java.text.SimpleDateFormat("-MM-dd", Locale.US).format(java.util.Date())
            var bestMax = Double.NEGATIVE_INFINITY
            var bestMaxYear = 2000
            var bestMin = Double.POSITIVE_INFINITY
            var bestMinYear = 1980
            var sumMid = 0.0
            var countMid = 0

            val n = minOf(times.length(), maxes.length(), mins.length())
            for (i in 0 until n) {
                val t = times.optString(i, "")
                if (!t.endsWith(targetSuffix)) continue
                val yr = t.take(4).toIntOrNull() ?: continue
                val hi = maxes.optDouble(i, Double.NaN)
                val lo = mins.optDouble(i, Double.NaN)
                if (!hi.isNaN() && hi > bestMax) {
                    bestMax = hi
                    bestMaxYear = yr
                }
                if (!lo.isNaN() && lo < bestMin) {
                    bestMin = lo
                    bestMinYear = yr
                }
                if (!hi.isNaN() && !lo.isNaN()) {
                    sumMid += (hi + lo) / 2.0
                    countMid++
                }
            }
            if (bestMax.isInfinite() || bestMin.isInfinite()) return null
            val avg = if (countMid > 0) (sumMid / countMid).roundToInt() else ((bestMax + bestMin) / 2.0).roundToInt()
            HistoricalDayRecord(
                dateLabel = dateLabel,
                maxTempC = bestMax.roundToInt(),
                maxYear = bestMaxYear,
                minTempC = bestMin.roundToInt(),
                minYear = bestMinYear,
                avgTempC = avg
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun wmoToYandexCondition(wmo: Int): String = when (wmo) {
        0 -> "clear"
        1, 2 -> "partly-cloudy"
        3, 45, 48 -> "overcast"
        51, 53, 55, 61, 80 -> "light-rain"
        63, 81 -> "rain"
        65, 82 -> "heavy-rain"
        56, 57, 66, 67 -> "wet-snow"
        71, 77 -> "light-snow"
        73, 75 -> "snow"
        85, 86 -> "snow-showers"
        95 -> "thunderstorm"
        96, 99 -> "thunderstorm-with-hail"
        else -> "cloudy"
    }
}
