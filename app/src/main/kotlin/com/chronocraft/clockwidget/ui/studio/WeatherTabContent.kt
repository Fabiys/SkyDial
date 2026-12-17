package com.chronocraft.clockwidget.ui.studio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.MotionEvent
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.chronocraft.clockwidget.ui.components.AuroraGlassCard
import com.chronocraft.clockwidget.ui.components.HolographicCard
import com.chronocraft.clockwidget.ui.theme.AuraLime
import com.chronocraft.clockwidget.ui.theme.DarkInk
import com.chronocraft.clockwidget.weather.DailyForecast
import com.chronocraft.clockwidget.weather.LocationHelper
import com.chronocraft.clockwidget.weather.PopularCities
import com.chronocraft.clockwidget.weather.WeatherData
import com.chronocraft.clockwidget.weather.WeatherLocationMode
import com.chronocraft.clockwidget.weather.WeatherSettings
import com.chronocraft.clockwidget.weather.YandexWeatherRepository
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val RefreshIntervalOptions = listOf(
    15 to "15 мин",
    30 to "30 мин",
    60 to "1 час",
    180 to "3 часа",
    360 to "6 часов"
)

@Composable
fun WeatherTabContent(
    weatherSettings: WeatherSettings,
    weatherData: WeatherData?,
    isLoading: Boolean,
    statusNote: String?,
    onSettingsUpdated: (WeatherSettings) -> Unit,
    onRefreshWeather: (WeatherSettings) -> Unit
) {
    val context = LocalContext.current

    var forecastSubTab by remember { mutableIntStateOf(0) } // 0=Завтра, 1=Неделя, 2=Месяц
    var tomorrowExpanded by remember { mutableStateOf(false) }
    var expandedWeekDayIndex by remember { mutableStateOf<Int?>(null) }
    var expandedMonthDayIndex by remember { mutableStateOf<Int?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf(PopularCities.list) }
    var isSearchingCities by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.any { it }
        if (granted) {
            val updated = weatherSettings.copy(locationMode = WeatherLocationMode.GEOLOCATION)
            onSettingsUpdated(updated)
            onRefreshWeather(updated)
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.trim().length < 2) {
            isSearchingCities = false
            searchResults = PopularCities.list
        } else {
            isSearchingCities = true
            delay(280L)
            searchResults = YandexWeatherRepository.searchCities(searchQuery)
            isSearchingCities = false
        }
    }

    val latStr = remember(weatherSettings.lat) { String.format(Locale.US, "%.4f", weatherSettings.lat) }
    val lonStr = remember(weatherSettings.lon) { String.format(Locale.US, "%.4f", weatherSettings.lon) }
    val yandexBaseUrl = remember(weatherData?.yandexWebUrl, latStr, lonStr) {
        weatherData?.yandexWebUrl?.takeIf { it.startsWith("http") }
            ?: "https://yandex.ru/pogoda/?lat=$latStr&lon=$lonStr"
    }
    val yandexMonthUrl = remember(latStr, lonStr) {
        "https://yandex.ru/pogoda/month?lat=$latStr&lon=$lonStr"
    }
    val yandexRadarUrl = remember(latStr, lonStr) {
        "https://yandex.ru/pogoda/ru/maps/nowcast?lat=$latStr&lon=$lonStr&ll=${lonStr}_${latStr}&z=9"
    }

    fun openExternalUrl(url: String) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Shimmering SkyDial Weather Header + Yandex attribution
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
            ) {
                ShimmeringFontHeadline(
                    text = "Погода SkyDial",
                    baseFontSizeSp = 24f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Информация предоставлена Yandex.ru",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    weatherData?.let { w ->
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Обн. " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(w.updatedAtMillis)),
                            style = MaterialTheme.typography.labelSmall,
                            color = AuraLime.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Compact Holographic Hero Card + 4 inline metrics
        item {
            HolographicCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = weatherData?.cityName ?: weatherSettings.cityName,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DarkInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = weatherData?.tempFormatted ?: "—°",
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.Light,
                                    color = DarkInk,
                                    letterSpacing = (-1.5).sp
                                )
                                Column {
                                    Text(
                                        text = "${weatherData?.symbol ?: "⛅"} ${weatherData?.conditionTextRu ?: "Загрузка..."}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DarkInk
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(DarkInk)
                                .border(2.dp, AuraLime.copy(alpha = 0.7f), CircleShape)
                                .clickable(enabled = !isLoading) { onRefreshWeather(weatherSettings) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = AuraLime,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Обновить погоду",
                                    tint = AuraLime,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DarkInk.copy(alpha = 0.08f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CompactHeroStat("Ощущается", weatherData?.feelsLikeFormatted ?: "—")
                        CompactHeroStat("Ветер", "${String.format(Locale.US, "%.1f", weatherData?.windSpeedMs ?: 0.0)} м/с")
                        CompactHeroStat("Влажность", "${weatherData?.humidityPercent ?: 0}%")
                        CompactHeroStat("Давление", "${weatherData?.pressureMm ?: 755} мм")
                    }

                    val todaySunrise = weatherData?.sunrise?.takeIf { it.isNotBlank() }
                        ?: weatherData?.dailyForecast?.firstOrNull()?.sunrise.orEmpty()
                    val todaySunset = weatherData?.sunset?.takeIf { it.isNotBlank() }
                        ?: weatherData?.dailyForecast?.firstOrNull()?.sunset.orEmpty()
                    if (todaySunrise.isNotBlank() || todaySunset.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(DarkInk.copy(alpha = 0.08f))
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Восход  ${todaySunrise.ifBlank { "—" }}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = DarkInk
                            )
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.labelMedium,
                                color = DarkInk.copy(alpha = 0.45f)
                            )
                            Text(
                                text = "Закат  ${todaySunset.ifBlank { "—" }}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = DarkInk
                            )
                        }
                    }
                }
            }
        }

        // Active Threat Alert Banner (UAV / PVO / Missile from radar-russia.ru)
        if (weatherSettings.enableThreatAlerts && weatherData?.threatAlert != null) {
            val alert = weatherData.threatAlert
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF3A0D14),
                    border = BorderStroke(1.2.dp, Color(0xFFFF4D67)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = if (alert.category == "missile") "🚀" else "🚨", fontSize = 18.sp)
                            Text(
                                text = alert.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFB4BE)
                            )
                        }
                        if (alert.subtitle.isNotBlank()) {
                            Text(
                                text = alert.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFF7A8C)
                            )
                        }
                        if (alert.description.isNotBlank()) {
                            Text(
                                text = alert.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.90f)
                            )
                        }
                    }
                }
            }
        }

        // Active Severe Weather Warning Banner
        if (weatherSettings.enableWeatherAlerts && weatherData?.weatherAlert != null) {
            val alert = weatherData.weatherAlert
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF332308),
                    border = BorderStroke(1.2.dp, Color(0xFFFFB703)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "⚠️ ${alert.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFE08A)
                        )
                        if (alert.description.isNotBlank()) {
                            Text(
                                text = alert.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }
        }

        // Active Whitelist Mode ("Белые списки") Banner
        if (weatherSettings.enableWhitelistDetect && weatherData?.whitelistModeActive == true) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF10223D),
                    border = BorderStroke(1.2.dp, Color(0xFF38BDF8)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "🛡️ Белые списки",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF93E2FF)
                        )
                        Text(
                            text = "Российские сервисы (Яндекс) доступны, а зарубежные не отвечают — вероятно, активны ограничения мобильного интернета.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        if (!statusNote.isNullOrBlank()) {
            item {
                AuroraGlassCard(cornerRadius = 16.dp, borderColor = AuraLime.copy(alpha = 0.35f)) {
                    Text(
                        text = statusNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // 3 Forecast Tabs: Завтра | Неделя | Месяц
        item {
            val tabs = listOf("Завтра", "Неделя", "Месяц")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val selected = forecastSubTab == idx
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (selected) AuraLime else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, if (selected) AuraLime else Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clickable { forecastSubTab = idx }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                color = if (selected) DarkInk else Color.White
                            )
                        }
                    }
                }
            }
        }

        // Forecast Content Card
        item {
            val daily = weatherData?.dailyForecast.orEmpty()
            when (forecastSubTab) {
                0 -> {
                    val tomorrow = daily.getOrNull(1)
                    AuroraGlassCard(cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = tomorrow != null) { tomorrowExpanded = !tomorrowExpanded }
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Прогноз на завтра",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                if (tomorrow != null) {
                                    Icon(
                                        imageVector = if (tomorrowExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = if (tomorrowExpanded) "Свернуть" else "Подробнее",
                                        tint = Color.White.copy(alpha = 0.65f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (tomorrow != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(text = tomorrow.symbol, fontSize = 36.sp)
                                        Column {
                                            Text(
                                                text = listOf(tomorrow.dayLabel, tomorrow.dateShort).filter { it.isNotBlank() }.joinToString(", "),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White
                                            )
                                            Text(
                                                text = tomorrow.conditionRu,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AuraLime
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Днём ${tomorrow.maxFormatted}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Ночью ${tomorrow.minFormatted}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.65f)
                                        )
                                    }
                                }
                                AnimatedVisibility(
                                    visible = tomorrowExpanded,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    DailyForecastDetailsPanel(day = tomorrow)
                                }
                            } else {
                                Text(
                                    text = "Нажмите кнопку обновления сверху, чтобы загрузить прогноз на завтра.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }
                }

                1 -> {
                    AuroraGlassCard(cornerRadius = 22.dp) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Прогноз на неделю",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            val week = daily.take(7)
                            if (week.isEmpty()) {
                                Text(
                                    text = "Нажмите кнопку обновления сверху, чтобы загрузить прогноз на неделю.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            } else {
                                week.forEachIndexed { idx, day ->
                                    val expanded = expandedWeekDayIndex == idx
                                    ForecastDayRow(
                                        day = day,
                                        index = idx,
                                        expanded = expanded,
                                        onClick = { expandedWeekDayIndex = if (expanded) null else idx }
                                    )
                                    AnimatedVisibility(
                                        visible = expanded,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        DailyForecastDetailsPanel(day = day)
                                    }
                                    if (idx < week.lastIndex) {
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    AuroraGlassCard(cornerRadius = 22.dp) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Прогноз на месяц",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (daily.isEmpty()) {
                                Text(
                                    text = "Нажмите кнопку обновления сверху, чтобы загрузить расширенный прогноз.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            } else {
                                daily.forEachIndexed { idx, day ->
                                    val expanded = expandedMonthDayIndex == idx
                                    ForecastDayRow(
                                        day = day,
                                        index = idx,
                                        expanded = expanded,
                                        onClick = { expandedMonthDayIndex = if (expanded) null else idx }
                                    )
                                    AnimatedVisibility(
                                        visible = expanded,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        DailyForecastDetailsPanel(day = day)
                                    }
                                    if (idx < daily.lastIndex) {
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // PC RuWeatherWidget-style Yandex Precipitation Radar Map right on the main Weather screen!
        item {
            AuroraGlassCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Карта осадков Яндекса",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${weatherData?.cityName ?: weatherSettings.cityName} (${String.format(Locale.US, "%.2f", weatherSettings.lat)}°, ${String.format(Locale.US, "%.2f", weatherSettings.lon)}°)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                            .background(Color(0xFF141824))
                    ) {
                        YandexNowcastRadarWebView(
                            url = yandexRadarUrl,
                            lat = weatherSettings.lat,
                            lon = weatherSettings.lon,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    listOf(
                                        AuraLime,
                                        com.chronocraft.clockwidget.ui.theme.AuraMint,
                                        com.chronocraft.clockwidget.ui.theme.AuraCyan
                                    )
                                )
                            )
                            .clickable { openExternalUrl(yandexRadarUrl) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Открыть полную карту в Яндекс.Погоде",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = DarkInk
                        )
                    }
                }
            }
        }

        // Interesting Fact Card right below the Yandex Precipitation Radar Map!
        item {
            val rec = weatherData?.historicalRecord
            AuroraGlassCard(
                cornerRadius = 22.dp,
                borderColor = AuraLime.copy(alpha = 0.30f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = AuraLime,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Интересный факт",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    if (rec != null) {
                        Text(
                            text = "Температурные рекорды ${rec.dateLabel} за последние 50 лет наблюдений в городе ${weatherData.cityName}:",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0x28FF7A18),
                                border = BorderStroke(1.dp, Color(0x55FF7A18)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Рекорд тепла", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFB77A))
                                    Text(
                                        text = rec.maxFormatted,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text("${rec.maxYear} г.", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0x2838BDF8),
                                border = BorderStroke(1.dp, Color(0x5538BDF8)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Рекорд холода", style = MaterialTheme.typography.labelSmall, color = Color(0xFF93E2FF))
                                    Text(
                                        text = rec.minFormatted,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text("${rec.minYear} г.", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                                }
                            }
                        }
                        Text(
                            text = "Средняя температура в этот день: ${rec.avgFormatted}. Сейчас ${weatherData.tempFormatted}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AuraLime.copy(alpha = 0.85f)
                        )
                    } else {
                        Text(
                            text = "Нажмите кнопку обновления вверху — загрузим исторический рекорд тепла и холода для этого дня за 50 лет наблюдений.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }
                }
            }
        }

        // Auto-Refresh Interval Card (Alert toggles moved cleanly to Editor -> Плашка!)
        item {
            AuroraGlassCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Интервал автообновления погоды",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RefreshIntervalOptions) { (minutes, label) ->
                            val selected = weatherSettings.refreshIntervalMinutes == minutes
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (selected) AuraLime else Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, if (selected) AuraLime else Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.clickable {
                                    onSettingsUpdated(weatherSettings.copy(refreshIntervalMinutes = minutes))
                                }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) DarkInk else Color.White,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Location Mode & City Search Card
        item {
            AuroraGlassCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Местоположение",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isGeo = weatherSettings.locationMode == WeatherLocationMode.GEOLOCATION
                        LocationModePill(
                            title = "Геолокация",
                            icon = Icons.Rounded.MyLocation,
                            selected = isGeo,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (LocationHelper.hasLocationPermission(context)) {
                                    val updated = weatherSettings.copy(locationMode = WeatherLocationMode.GEOLOCATION)
                                    onSettingsUpdated(updated)
                                    onRefreshWeather(updated)
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        )
                                    )
                                }
                            }
                        )
                        LocationModePill(
                            title = "Выбрать город",
                            icon = Icons.Rounded.LocationCity,
                            selected = !isGeo,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val updated = weatherSettings.copy(locationMode = WeatherLocationMode.MANUAL_CITY)
                                onSettingsUpdated(updated)
                                onRefreshWeather(updated)
                            }
                        )
                    }

                    if (weatherSettings.locationMode == WeatherLocationMode.MANUAL_CITY) {
                        val selectCity: (com.chronocraft.clockwidget.weather.CityOption) -> Unit = { city ->
                            val updated = weatherSettings.copy(
                                locationMode = WeatherLocationMode.MANUAL_CITY,
                                cityName = city.name,
                                lat = city.lat,
                                lon = city.lon,
                                geoId = city.geoId
                            )
                            searchQuery = ""
                            onSettingsUpdated(updated)
                            onRefreshWeather(updated)
                        }

                        Text(
                            text = "Текущий город: ${weatherSettings.cityName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AuraLime
                        )

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Введите город и выберите из списка...", color = Color.White.copy(alpha = 0.45f)) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AuraLime) },
                            trailingIcon = {
                                when {
                                    isSearchingCities -> CircularProgressIndicator(
                                        color = AuraLime,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    searchQuery.isNotEmpty() -> Text(
                                        text = "✕",
                                        color = Color.White.copy(alpha = 0.7f),
                                        fontSize = 16.sp,
                                        modifier = Modifier
                                            .clickable { searchQuery = "" }
                                            .padding(horizontal = 8.dp)
                                    )
                                }
                            },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                imeAction = androidx.compose.ui.text.input.ImeAction.Search
                            ),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onSearch = {
                                    searchResults.firstOrNull()?.let { selectCity(it) }
                                }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = AuraLime,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                cursorColor = AuraLime
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (searchQuery.trim().length >= 2) {
                            if (searchResults.isEmpty() && !isSearchingCities) {
                                Text(
                                    text = "Город не найден. Попробуйте другое написание.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            } else {
                                Text(
                                    text = "Нажмите на нужный город:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    searchResults.take(6).forEach { city ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color.White.copy(alpha = 0.08f),
                                            border = BorderStroke(1.dp, AuraLime.copy(alpha = 0.28f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectCity(city) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = city.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color.White
                                                    )
                                                    if (city.region.isNotBlank() && city.region != city.name) {
                                                        Text(
                                                            text = city.region,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White.copy(alpha = 0.58f),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(99.dp),
                                                    color = AuraLime.copy(alpha = 0.18f)
                                                ) {
                                                    Text(
                                                        text = "Выбрать",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = AuraLime,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Популярные города:",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(PopularCities.list) { city ->
                                    val isCurrent = city.name.equals(weatherSettings.cityName, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = if (isCurrent) AuraLime else Color.White.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, if (isCurrent) AuraLime else Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier.clickable { selectCity(city) }
                                    ) {
                                        Text(
                                            text = city.displayLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCurrent) DarkInk else Color.White,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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
}

@Composable
private fun CompactHeroStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = DarkInk
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DarkInk.copy(alpha = 0.65f)
        )
    }
}

@Composable
private fun ForecastDayRow(
    day: DailyForecast,
    index: Int,
    expanded: Boolean = false,
    onClick: () -> Unit = {}
) {
    val labelText = when (index) {
        0 -> "Сегодня"
        1 -> "Завтра"
        else -> day.dayLabel
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.width(80.dp)) {
            Text(
                text = labelText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Medium,
                color = if (index == 0) AuraLime else Color.White
            )
            if (day.dateShort.isNotBlank()) {
                Text(
                    text = day.dateShort,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }
        }
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = day.symbol, fontSize = 20.sp)
            Text(
                text = day.conditionRu,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = day.maxFormatted,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = day.minFormatted,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.52f)
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.50f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DailyForecastDetailsPanel(day: DailyForecast) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DetailMetricCell(
                    label = "Ощущается",
                    value = "${day.feelsMaxFormatted} / ${day.feelsMinFormatted}",
                    modifier = Modifier.weight(1f)
                )
                DetailMetricCell(
                    label = "Ветер",
                    value = "до ${String.format(Locale.US, "%.1f", day.windSpeedMaxMs)} м/с",
                    modifier = Modifier.weight(1f)
                )
                val precipVal = when {
                    day.precipitationProb >= 0 && day.precipitationMm > 0.05 ->
                        "${day.precipitationProb}% (${String.format(Locale.US, "%.1f", day.precipitationMm)} мм)"
                    day.precipitationProb >= 0 -> "${day.precipitationProb}%"
                    day.precipitationMm > 0.05 -> "${String.format(Locale.US, "%.1f", day.precipitationMm)} мм"
                    else -> "Без осадков"
                }
                DetailMetricCell(
                    label = "Осадки",
                    value = precipVal,
                    modifier = Modifier.weight(1f)
                )
            }
            if (day.sunrise.isNotBlank() || day.sunset.isNotBlank() || day.uvIndexMax >= 0.0) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (day.sunrise.isNotBlank()) {
                        DetailMetricCell(
                            label = "Восход",
                            value = day.sunrise,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (day.sunset.isNotBlank()) {
                        DetailMetricCell(
                            label = "Закат",
                            value = day.sunset,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (day.uvIndexMax >= 0.0) {
                        DetailMetricCell(
                            label = "УФ-индекс",
                            value = String.format(Locale.US, "%.1f", day.uvIndexMax),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.55f),
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun YandexNowcastRadarWebView(
    url: String,
    lat: Double,
    lon: Double,
    modifier: Modifier = Modifier
) {
    var progress by remember(url) { mutableIntStateOf(0) }
    val injectJs = remember(lat, lon) {
        """
        (function() {
            var css = '[class*="AppLogo"],[class*="serviceLogo"],[class*="rootLogo"],[class*="service-logo"],[class*="EntryButton_"],[class*="AppMapsAdvert"],[class*="AdvertTop"],[class*="advert"],[class*="Advert"],[class*="Banner"],[class*="banner"],[class*="yandex_rtb"],[id*="yandex_rtb"],[class*="yap-R-"],iframe[src*="an.yandex.ru"],iframe[src*="yabs.yandex.ru"],[class*="Poll"],[class*="Feedback"],[class*="Rating"],[class*="toast"],[class*="Toast"],[class*="AppDownload"],[class*="Promo"] { display: none !important; height: 0 !important; opacity: 0 !important; pointer-events: none !important; visibility: hidden !important; }';
            function applyCss() {
                var t = document.head || document.documentElement;
                if (!t || document.getElementById('cc-radar-css')) return;
                var s = document.createElement('style');
                s.id = 'cc-radar-css';
                s.type = 'text/css';
                s.appendChild(document.createTextNode(css));
                t.appendChild(s);
            }
            applyCss();
            try {
                new MutationObserver(applyCss).observe(document.documentElement || document.body, { childList: true, subtree: true });
            } catch(e) {}
            if (navigator.geolocation) {
                var fakePos = function(cb) {
                    if (cb) cb({ coords: { latitude: ${String.format(Locale.US, "%.4f", lat)}, longitude: ${String.format(Locale.US, "%.4f", lon)}, accuracy: 300 }, timestamp: Date.now() });
                };
                navigator.geolocation.getCurrentPosition = function(s) { fakePos(s); };
                navigator.geolocation.watchPosition = function(s) { fakePos(s); return 1; };
            }
        })();
        """.trimIndent()
    }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.parseColor("#141824"))
                    setOnTouchListener { v, event ->
                        when (event.action) {
                            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                                v.parent?.requestDisallowInterceptTouchEvent(true)
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                                v.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                        false
                    }
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                        useWideViewPort = false
                        loadWithOverviewMode = false
                        builtInZoomControls = false
                        displayZoomControls = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        // Desktop Chrome UA matching RuWeatherWidget so Yandex renders the clean dark nowcast map
                        userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                    }
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                            if (newProgress >= 50) {
                                view?.evaluateJavascript(injectJs, null)
                            }
                        }

                        override fun onGeolocationPermissionsShowPrompt(
                            origin: String?,
                            callback: GeolocationPermissions.Callback?
                        ) {
                            callback?.invoke(origin, true, false)
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageCommitVisible(view: WebView?, loadedUrl: String?) {
                            super.onPageCommitVisible(view, loadedUrl)
                            view?.evaluateJavascript(injectJs, null)
                        }

                        override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                            super.onPageFinished(view, loadedUrl)
                            progress = 100
                            view?.evaluateJavascript(injectJs, null)
                        }
                    }
                    tag = url
                    loadUrl(url)
                }
            },
            update = { webView ->
                if (webView.tag != url) {
                    webView.tag = url
                    progress = 0
                    webView.loadUrl(url)
                }
            }
        )
        // Small non-blocking corner spinner while loading (never covers the map!)
        if (progress in 1..85) {
            Surface(
                shape = CircleShape,
                color = DarkInk.copy(alpha = 0.80f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AuraLime, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun LocationModePill(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) AuraLime else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, if (selected) AuraLime else Color.White.copy(alpha = 0.14f)),
        modifier = modifier
            .height(42.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) DarkInk else AuraLime,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                color = if (selected) DarkInk else Color.White
            )
        }
    }
}
