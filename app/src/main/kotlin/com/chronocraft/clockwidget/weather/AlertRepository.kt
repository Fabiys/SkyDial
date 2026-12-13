package com.chronocraft.clockwidget.weather

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object AlertRepository {

    fun detectWeatherAlert(tempC: Int, windSpeedMs: Double, conditionCode: String): AlertBanner? {
        return when {
            conditionCode.contains("thunderstorm") || conditionCode == "hail" -> AlertBanner(
                title = "Гроза и шквал",
                subtitle = "Погодное предупреждение",
                description = "Ожидается гроза или град — будьте осторожны на улице.",
                category = "storm",
                severity = 2
            )
            windSpeedMs >= 14.0 -> AlertBanner(
                title = "Штормовой ветер",
                subtitle = "${String.format(Locale.US, "%.1f", windSpeedMs)} м/с",
                description = "Сильные порывы ветра. Избегайте шатких конструкций и деревьев.",
                category = "wind",
                severity = 2
            )
            conditionCode == "heavy-rain" || conditionCode == "snow-showers" -> AlertBanner(
                title = if (conditionCode == "snow-showers") "Сильный снегопад / метель" else "Сильный ливень",
                subtitle = "Погодное предупреждение",
                description = "Сложные погодные условия, возможна плохая видимость на дорогах.",
                category = "snow",
                severity = 2
            )
            conditionCode == "fog" -> AlertBanner(
                title = "Густой туман",
                subtitle = "Ограниченная видимость",
                description = "Снижена видимость на дорогах — соблюдайте дистанцию.",
                category = "fog",
                severity = 2
            )
            tempC <= -25 -> AlertBanner(
                title = "Сильный мороз ($tempC°)",
                subtitle = "Погодное предупреждение",
                description = "Аномально низкая температура, одевайтесь теплее.",
                category = "frost",
                severity = 2
            )
            tempC >= 33 -> AlertBanner(
                title = "Аномальная жара (+$tempC°)",
                subtitle = "Погодное предупреждение",
                description = "Высокая температура воздуха — пейте больше воды и избегайте солнца.",
                category = "heat",
                severity = 2
            )
            else -> null
        }
    }

    /**
     * Fetches active regional UAV / PVO / missile alerts from https://radar-russia.ru/api/state
     * (the same open public endpoint used by RuWeatherWidget).
     */
    fun fetchRegionalThreatAlert(cityName: String, lat: Double, lon: Double): AlertBanner? {
        return try {
            val conn = (URL("https://radar-russia.ru/api/state").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4500
                readTimeout = 4500
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) Chrome/120.0.0.0 Mobile Safari/537.36")
                setRequestProperty("Accept", "application/json, text/plain, */*")
                setRequestProperty("Referer", "https://radar-russia.ru/")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()

            val root = JSONObject(body)
            val active = root.optJSONArray("active") ?: return null

            var bestAlert: AlertBanner? = null
            var bestPriority = 0

            for (i in 0 until active.length()) {
                val item = active.optJSONObject(i) ?: continue
                val region = item.optString("region", "").trim()
                if (region.isEmpty()) continue
                val status = item.optString("status", "").lowercase(Locale.US)
                if (status == "clear" || status == "ok" || status == "safe") continue

                val coords = item.optJSONArray("coordinates")
                val regLat = coords?.optDouble(0, 0.0) ?: 0.0
                val regLon = coords?.optDouble(1, 0.0) ?: 0.0

                if (!matchesCityOrRadius(cityName, lat, lon, region, regLat, regLon)) continue

                val kind = item.optString("kind", "uav").lowercase(Locale.US)
                val desc = item.optString("regionText", "").ifBlank {
                    item.optString("displayText", "").ifBlank { "$region — объявлена опасность" }
                }.replace(Regex("\\s+"), " ").trim()

                val lowerAll = "$kind $desc".lowercase(Locale.getDefault())
                val isMissile = kind.contains("missile") || kind.contains("ballistic") ||
                    kind.contains("rocket") || lowerAll.contains("ракет") || lowerAll.contains("баллист")
                val isPvo = kind == "pvo" || lowerAll.contains("пво")

                val pri = when {
                    isMissile -> 3
                    isPvo -> 2
                    else -> 1
                }
                if (pri > bestPriority) {
                    bestPriority = pri
                    bestAlert = AlertBanner(
                        title = when {
                            isMissile -> "Ракетная опасность"
                            isPvo -> "Воздушная тревога / ПВО"
                            else -> "Угроза атаки БПЛА"
                        },
                        subtitle = "Действует • $region",
                        description = desc,
                        category = when {
                            isMissile -> "missile"
                            isPvo -> "pvo"
                            else -> "uav"
                        },
                        severity = 3
                    )
                }
            }
            bestAlert
        } catch (_: Exception) {
            null
        }
    }

    private fun matchesCityOrRadius(
        city: String,
        cityLat: Double,
        cityLon: Double,
        region: String,
        regLat: Double,
        regLon: Double
    ): Boolean {
        val cLow = city.lowercase(Locale.getDefault())
        val rLow = region.lowercase(Locale.getDefault())
        if (cLow.length >= 3 && (rLow.contains(cLow) || cLow.contains(rLow))) return true
        // Common Leningrad Oblast / SPb & Moscow Oblast matching
        if ((cLow.contains("мурино") || cLow.contains("всеволож") || cLow.contains("петербург")) &&
            (rLow.contains("ленинград") || rLow.contains("петербург"))
        ) return true
        if (cLow.contains("москв") && rLow.contains("москов")) return true

        if (cityLat != 0.0 && cityLon != 0.0 && regLat != 0.0 && regLon != 0.0) {
            if (haversineKm(cityLat, cityLon, regLat, regLon) <= 115.0) return true
        }
        return false
    }

    /**
     * Detects Russian mobile "whitelist" restriction mode ("Белые списки"):
     * returns Pair(isWhitelistActive, isVpnActive).
     * If VPN is active, returns (false, true) because VPN tunnels foreign endpoints.
     */
    fun detectWhitelistMode(context: android.content.Context): Pair<Boolean, Boolean> {
        return try {
            val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
                as? android.net.ConnectivityManager ?: return false to false
            val network = cm.activeNetwork ?: return false to false
            val caps = cm.getNetworkCapabilities(network) ?: return false to false
            if (caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN)) {
                return false to true
            }
            val ruReachable = probeUrl("https://yandex.ru/time/sync.json?geo=213") ||
                probeUrl("https://ya.ru") ||
                probeUrl("https://vk.com") ||
                probeUrl("https://gosuslugi.ru") ||
                probeUrl("https://mail.ru")
            if (!ruReachable) return false to false

            val foreignReachable = probeUrl("https://connectivitycheck.gstatic.com/generate_204") ||
                probeUrl("https://api.github.com") ||
                probeUrl("https://1.1.1.1/cdn-cgi/trace") ||
                probeUrl("https://www.wikipedia.org") ||
                probeUrl("https://captive.apple.com/hotspot-detect.html")

            (!foreignReachable) to false
        } catch (_: Exception) {
            false to false
        }
    }

    private fun probeUrl(urlStr: String): Boolean {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 1800
                readTimeout = 1800
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val code = conn.responseCode
            conn.disconnect()
            code in 200..499
        } catch (_: Exception) {
            false
        }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2.0 * r * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }
}
