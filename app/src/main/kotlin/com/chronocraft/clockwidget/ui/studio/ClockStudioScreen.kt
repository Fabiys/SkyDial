package com.chronocraft.clockwidget.ui.studio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chronocraft.clockwidget.R
import com.chronocraft.clockwidget.data.WidgetConfigStore
import com.chronocraft.clockwidget.model.AlarmIconStyle
import com.chronocraft.clockwidget.model.ClockCategory
import com.chronocraft.clockwidget.model.ClockColorPresets
import com.chronocraft.clockwidget.model.ClockFontStyle
import com.chronocraft.clockwidget.model.ClockRenderMode
import com.chronocraft.clockwidget.model.ClockStyle
import com.chronocraft.clockwidget.model.ClockWidgetConfig
import com.chronocraft.clockwidget.model.ColorPreset
import com.chronocraft.clockwidget.model.DateClickAction
import com.chronocraft.clockwidget.model.WeatherClickAction
import com.chronocraft.clockwidget.model.WidgetClickAction
import com.chronocraft.clockwidget.ui.components.AuroraGlassCard
import com.chronocraft.clockwidget.ui.components.AuroraMeshBackground
import com.chronocraft.clockwidget.ui.components.DockItem
import com.chronocraft.clockwidget.ui.components.FloatingAuroraDock
import com.chronocraft.clockwidget.ui.components.LiveClockPreview
import com.chronocraft.clockwidget.ui.components.PreviewWallpaper
import com.chronocraft.clockwidget.ui.components.WallpaperBackdrop
import com.chronocraft.clockwidget.ui.components.rememberCurrentTimeMillis
import com.chronocraft.clockwidget.ui.theme.AuraCyan
import com.chronocraft.clockwidget.ui.theme.AuraIndigo
import com.chronocraft.clockwidget.ui.theme.AuraLime
import com.chronocraft.clockwidget.ui.theme.AuraMint
import com.chronocraft.clockwidget.ui.theme.DarkInk
import com.chronocraft.clockwidget.weather.WeatherData
import com.chronocraft.clockwidget.weather.WeatherFetchResult
import com.chronocraft.clockwidget.weather.WeatherSettings
import com.chronocraft.clockwidget.weather.WeatherStore
import com.chronocraft.clockwidget.weather.YandexWeatherRepository
import com.chronocraft.clockwidget.widget.AlarmHelper
import com.chronocraft.clockwidget.widget.ClockWidgetProvider
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val BackgroundSwatches = listOf(
    0xFF14161D.toInt(),
    0xFF000000.toInt(),
    0xFF0A0D18.toInt(),
    0xFF18181B.toInt(),
    0xFF211B2E.toInt(),
    0xFF120B24.toInt(),
    0xFF1E293B.toInt(),
    0xFF091A2E.toInt(),
    0xFF081B26.toInt(),
    0xFF0B1A16.toInt(),
    0xFF14261C.toInt(),
    0xFF1B140A.toInt(),
    0xFF1C0D0A.toInt(),
    0xFF2B123A.toInt(),
    0xFF2E1019.toInt(),
    0xFF334155.toInt(),
    0xFFF5F1E8.toInt(),
    0xFFF1F5F9.toInt(),
    0xFFE9DDFF.toInt(),
    0xFFECFCCB.toInt(),
    0xFFFCE7F3.toInt(),
    0xFFFFFFFF.toInt()
)

private val CustomSwatches = listOf(
    0xFFFFFFFF.toInt(),
    0xFFE2E8F0.toInt(),
    0xFFA8FF70.toInt(),
    0xFF84CC16.toInt(),
    0xFF39FF14.toInt(),
    0xFF6EE7B7.toInt(),
    0xFF2DD4BF.toInt(),
    0xFF10B981.toInt(),
    0xFF00F5FF.toInt(),
    0xFF38BDF8.toInt(),
    0xFF60A5FA.toInt(),
    0xFF3B82F6.toInt(),
    0xFF818CF8.toInt(),
    0xFFA855F7.toInt(),
    0xFFEADDFF.toInt(),
    0xFFF472B6.toInt(),
    0xFFFF2A85.toInt(),
    0xFFFF4FD8.toInt(),
    0xFFFF3B30.toInt(),
    0xFFFF6B6B.toInt(),
    0xFFFF7A18.toInt(),
    0xFFF59E0B.toInt(),
    0xFFFFD166.toInt(),
    0xFFFDE047.toInt(),
    0xFFD4AF37.toInt(),
    0xFF94A3B8.toInt(),
    0xFF475569.toInt(),
    0xFF1E293B.toInt(),
    0xFF14161D.toInt(),
    0xFF000000.toInt()
)

@Composable
fun ClockStudioScreen(
    initialConfig: ClockWidgetConfig,
    initialTab: Int = 0,
    tabRequestNonce: Int = 0,
    isWidgetConfigMode: Boolean,
    onApplyWidgetConfig: (ClockWidgetConfig) -> Unit,
    onPinWidgetRequest: (ClockWidgetConfig) -> Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var config by remember { mutableStateOf(initialConfig) }
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    LaunchedEffect(initialTab, tabRequestNonce) {
        selectedTab = initialTab.coerceIn(0, 3)
    }
    var selectedCategory by remember { mutableStateOf(ClockCategory.ALL) }
    var wallpaper by remember { mutableStateOf(PreviewWallpaper.AURORA) }
    var hasUnappliedEditorChanges by remember { mutableStateOf(false) }
    var pendingTabSwitch by remember { mutableStateOf<Int?>(null) }
    var availableUpdate by remember { mutableStateOf<com.chronocraft.clockwidget.update.ReleaseInfo?>(null) }
    var updateBannerDismissed by remember { mutableStateOf(false) }

    var weatherSettings by remember { mutableStateOf(WeatherStore.getSettings(context)) }
    var weatherData by remember { mutableStateOf(WeatherStore.getCachedWeather(context)) }
    var isWeatherLoading by remember { mutableStateOf(false) }
    var weatherNote by remember { mutableStateOf<String?>(null) }

    val timeMillis = rememberCurrentTimeMillis(tickIntervalMs = 1000L)
    val previewAlarmLabel = remember(timeMillis / 15_000L, config.alarmIcon) {
        AlarmHelper.getNextAlarmLabel(context, config.alarmIcon)
            ?: AlarmHelper.formatWithIcon("07:30", config.alarmIcon)
    }

    var activeWidgetCount by remember {
        mutableIntStateOf(
            AppWidgetManager.getInstance(context)
                .getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java)).size
        )
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                activeWidgetCount = AppWidgetManager.getInstance(context)
                    .getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java)).size
                val latestCached = WeatherStore.getCachedWeather(context)
                if (latestCached != null) {
                    weatherData = latestCached
                }
                val latestSettings = WeatherStore.getSettings(context)
                weatherSettings = latestSettings
                val intervalMs = latestSettings.refreshIntervalMinutes.coerceAtLeast(15) * 60_000L
                val stale = latestCached == null || (System.currentTimeMillis() - latestCached.updatedAtMillis) >= intervalMs
                if (stale && !isWeatherLoading) {
                    scope.launch {
                        isWeatherLoading = true
                        when (val res = YandexWeatherRepository.refreshWeather(context, latestSettings)) {
                            is WeatherFetchResult.Success -> {
                                weatherData = res.data
                                weatherSettings = WeatherStore.getSettings(context)
                                weatherNote = res.note
                                ClockWidgetProvider.updateAllWidgets(context)
                            }
                            is WeatherFetchResult.Error -> {
                                weatherNote = res.message
                            }
                        }
                        isWeatherLoading = false
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun updateConfig(newConfig: ClockWidgetConfig, fromEditor: Boolean = false) {
        config = newConfig
        if (fromEditor && !isWidgetConfigMode && activeWidgetCount > 0) {
            hasUnappliedEditorChanges = true
        }
        if (!isWidgetConfigMode) {
            WidgetConfigStore.saveLastEditedConfig(context, newConfig)
        }
    }

    fun refreshWeather(targetSettings: WeatherSettings) {
        scope.launch {
            isWeatherLoading = true
            when (val res = YandexWeatherRepository.refreshWeather(context, targetSettings)) {
                is WeatherFetchResult.Success -> {
                    weatherData = res.data
                    weatherSettings = WeatherStore.getSettings(context)
                    weatherNote = res.note
                    ClockWidgetProvider.updateAllWidgets(context)
                }

                is WeatherFetchResult.Error -> {
                    weatherNote = res.message
                }
            }
            isWeatherLoading = false
        }
    }

    // Auto-load weather once on start if missing or older than 20 minutes
    LaunchedEffect(Unit) {
        val cached = weatherData
        val stale = cached == null || (System.currentTimeMillis() - cached.updatedAtMillis) > 20 * 60_000L
        if (stale) {
            refreshWeather(weatherSettings)
        }
    }

    // Request startup permissions (geolocation when GEOLOCATION mode is active + notifications on Android 13+)
    val startupPermissionsLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val locationGranted = grants[android.Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (locationGranted && weatherSettings.locationMode == com.chronocraft.clockwidget.weather.WeatherLocationMode.GEOLOCATION) {
            refreshWeather(weatherSettings)
        }
    }
    LaunchedEffect(Unit) {
        if (!isWidgetConfigMode) {
            val toRequest = mutableListOf<String>()
            if (weatherSettings.locationMode == com.chronocraft.clockwidget.weather.WeatherLocationMode.GEOLOCATION &&
                !com.chronocraft.clockwidget.weather.LocationHelper.hasLocationPermission(context)
            ) {
                toRequest += android.Manifest.permission.ACCESS_COARSE_LOCATION
                toRequest += android.Manifest.permission.ACCESS_FINE_LOCATION
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val notifGranted = androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                if (!notifGranted) {
                    toRequest += android.Manifest.permission.POST_NOTIFICATIONS
                }
            }
            if (toRequest.isNotEmpty()) {
                startupPermissionsLauncher.launch(toRequest.toTypedArray())
            }
        }
    }

    // Silent background check for app updates (GitHub Releases) on start
    LaunchedEffect(Unit) {
        if (!isWidgetConfigMode) {
            val found = com.chronocraft.clockwidget.update.UpdateNotifier.checkAndNotifyIfDue(
                context = context,
                forceCheck = true
            )
            if (found != null && found.isNewerThanInstalled) {
                availableUpdate = found
            }
        }
    }

    fun handlePrimaryAction() {
        hasUnappliedEditorChanges = false
        if (isWidgetConfigMode) {
            onApplyWidgetConfig(config)
        } else {
            val pinned = onPinWidgetRequest(config)
            scope.launch {
                if (pinned) {
                    snackbarHostState.showSnackbar("Подтвердите добавление виджета на рабочий экран")
                } else {
                    snackbarHostState.showSnackbar("Удерживайте пустое место на экране → Виджеты → SkyDial")
                }
            }
        }
    }

    fun handleApplyToAllWidgets() {
        hasUnappliedEditorChanges = false
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java))
        activeWidgetCount = ids.size
        ids.forEach { id ->
            WidgetConfigStore.saveWidgetConfig(context, id, config)
            ClockWidgetProvider.updateSingleWidget(context, mgr, id)
        }
        com.chronocraft.clockwidget.widget.WidgetUpdateScheduler.syncSchedule(context)
        scope.launch {
            snackbarHostState.showSnackbar("Обновлено виджетов на экране: ${ids.size}")
        }
    }

    val weatherDockIcon = remember(weatherData?.conditionCode, weatherData?.isDay) {
        val w = weatherData
        when (w?.conditionCode) {
            "clear" -> if (w.isDay) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode
            "drizzle", "light-rain", "rain", "moderate-rain", "heavy-rain", "continuous-heavy-rain", "showers" -> Icons.Rounded.WaterDrop
            "wet-snow", "light-snow", "snow", "snow-showers" -> Icons.Rounded.AcUnit
            "hail", "thunderstorm", "thunderstorm-with-rain", "thunderstorm-with-hail" -> Icons.Rounded.Thunderstorm
            "partly-cloudy", "cloudy", "overcast", "fog" -> Icons.Rounded.WbCloudy
            else -> Icons.Rounded.Cloud
        }
    }

    val dockItems = remember(weatherDockIcon) {
        listOf(
            DockItem("Стили", Icons.Rounded.GridView),
            DockItem("Редактор", Icons.Rounded.Tune),
            DockItem("Погода", weatherDockIcon),
            DockItem("Настройки", Icons.Rounded.Settings)
        )
    }

    AuroraMeshBackground(accentShift = selectedTab) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            when (selectedTab) {
                0 -> GalleryHomeTab(
                    config = config,
                    weather = weatherData,
                    nextAlarm = previewAlarmLabel,
                    selectedCategory = selectedCategory,
                    wallpaper = wallpaper,
                    timeMillis = timeMillis,
                    isWidgetConfigMode = isWidgetConfigMode,
                    activeWidgetCount = activeWidgetCount,
                    availableUpdate = if (updateBannerDismissed) null else availableUpdate,
                    onSelectWallpaper = { wallpaper = it },
                    onSelectCategory = { selectedCategory = it },
                    onSelectStyle = { style ->
                        val base = style.defaultConfig()
                        updateConfig(
                            base.copy(
                                use24Hour = config.use24Hour,
                                showDate = config.showDate,
                                showWeather = config.showWeather,
                                showLocation = config.showLocation,
                                showNextAlarm = config.showNextAlarm,
                                alarmIcon = config.alarmIcon,
                                infoFontStyle = config.infoFontStyle,
                                infoBgColor = config.infoBgColor,
                                infoBgAlpha = config.infoBgAlpha,
                                infoCornerRadiusDp = config.infoCornerRadiusDp,
                                weeklyBgColor = config.weeklyBgColor,
                                weeklyBgAlpha = config.weeklyBgAlpha,
                                weeklyCornerRadiusDp = config.weeklyCornerRadiusDp,
                                weeklyTextColor = config.weeklyTextColor,
                                locationTextColor = config.locationTextColor,
                                locationScale = config.locationScale,
                                locationBgAlpha = config.locationBgAlpha,
                                clickAction = config.clickAction,
                                weatherClickAction = config.weatherClickAction,
                                dateClickAction = config.dateClickAction
                            )
                        )
                    },
                    onPrimaryAction = ::handlePrimaryAction,
                    onApplyAllExisting = ::handleApplyToAllWidgets,
                    onOpenWeatherTab = { selectedTab = 2 },
                    onOpenEditorTab = { selectedTab = 1 },
                    onOpenUpdateTab = { selectedTab = 3 },
                    onDismissUpdateBanner = { updateBannerDismissed = true }
                )

                1 -> EditorStudioTab(
                    config = config,
                    weather = weatherData,
                    weatherSettings = weatherSettings,
                    nextAlarm = previewAlarmLabel,
                    wallpaper = wallpaper,
                    timeMillis = timeMillis,
                    isWidgetConfigMode = isWidgetConfigMode,
                    activeWidgetCount = activeWidgetCount,
                    onSelectWallpaper = { wallpaper = it },
                    onConfigChange = { updated -> updateConfig(updated, fromEditor = true) },
                    onWeatherSettingsUpdated = { updated ->
                        weatherSettings = updated
                        WeatherStore.saveSettings(context, updated)
                        refreshWeather(updated)
                    },
                    onPrimaryAction = ::handlePrimaryAction,
                    onApplyAllExisting = ::handleApplyToAllWidgets
                )

                2 -> WeatherTabContent(
                    weatherSettings = weatherSettings,
                    weatherData = weatherData,
                    isLoading = isWeatherLoading,
                    statusNote = weatherNote,
                    onSettingsUpdated = { updated ->
                        weatherSettings = updated
                        WeatherStore.saveSettings(context, updated)
                    },
                    onRefreshWeather = ::refreshWeather
                )

                else -> UpdateTabContent(
                    weatherSettings = weatherSettings,
                    weatherData = weatherData,
                    initialAvailableUpdate = availableUpdate,
                    onWeatherSettingsUpdated = { updated ->
                        weatherSettings = updated
                        WeatherStore.saveSettings(context, updated)
                        refreshWeather(updated)
                    },
                    onShowMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }

            // Liquid Aurora styled Snackbar positioned right above floating dock
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 88.dp, start = 20.dp, end = 20.dp)
            ) { data ->
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color(0xF2121626),
                    border = BorderStroke(
                        1.2.dp,
                        Brush.horizontalGradient(listOf(AuraLime.copy(alpha = 0.85f), AuraCyan.copy(alpha = 0.85f)))
                    ),
                    shadowElevation = 12.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(AuraLime.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = AuraLime,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = data.visuals.message,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }
            }

            // Floating translucent pill bottom navigation dock (exact screenshot signature)
            FloatingAuroraDock(
                items = dockItems,
                selectedIndex = selectedTab,
                onSelect = { target ->
                    if (selectedTab == 1 && target != 1 && hasUnappliedEditorChanges && activeWidgetCount > 0) {
                        pendingTabSwitch = target
                    } else {
                        selectedTab = target
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            // Unsaved Editor Changes confirmation dialog (only when a widget is already placed on Home screen)
            pendingTabSwitch?.let { targetTab ->
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { pendingTabSwitch = null },
                    containerColor = Color(0xFF141828),
                    titleContentColor = Color.White,
                    textContentColor = Color.White.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(24.dp),
                    title = {
                        Text(
                            text = "Применить изменения?",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Text(
                            text = "Вы изменили настройки виджета в редакторе, но ещё не применили их к виджетам на рабочем столе. Хотите применить?"
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.Button(
                            onClick = {
                                handleApplyToAllWidgets()
                                pendingTabSwitch = null
                                selectedTab = targetTab
                            },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = AuraLime,
                                contentColor = DarkInk
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Да, применить", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                hasUnappliedEditorChanges = false
                                pendingTabSwitch = null
                                selectedTab = targetTab
                            }
                        ) {
                            Text("Нет", color = Color.White.copy(alpha = 0.78f))
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun GalleryHomeTab(
    config: ClockWidgetConfig,
    weather: WeatherData?,
    nextAlarm: String?,
    selectedCategory: ClockCategory,
    wallpaper: PreviewWallpaper,
    timeMillis: Long,
    isWidgetConfigMode: Boolean,
    activeWidgetCount: Int,
    availableUpdate: com.chronocraft.clockwidget.update.ReleaseInfo?,
    onSelectWallpaper: (PreviewWallpaper) -> Unit,
    onSelectCategory: (ClockCategory) -> Unit,
    onSelectStyle: (ClockStyle) -> Unit,
    onPrimaryAction: () -> Unit,
    onApplyAllExisting: () -> Unit,
    onOpenWeatherTab: () -> Unit,
    onOpenEditorTab: () -> Unit,
    onOpenUpdateTab: () -> Unit,
    onDismissUpdateBanner: () -> Unit
) {
    val filteredStyles = remember(selectedCategory) {
        if (selectedCategory == ClockCategory.ALL) ClockStyle.entries
        else ClockStyle.entries.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
    ) {
        // 1. Sticky Shimmering Single-Line Headline
        ShimmeringFontHeadline(
            text = if (isWidgetConfigMode) "Настрой стиль часов... SkyDial" else "Найди свой стиль часов... SkyDial",
            modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
        )

        // 2. Sticky Auto-discovered Update Banner (GitHub Releases)
        if (availableUpdate != null) {
            AuroraGlassCard(
                cornerRadius = 20.dp,
                borderColor = AuraLime.copy(alpha = 0.65f),
                borderWidth = 1.2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(AuraLime.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = AuraLime,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Доступна SkyDial v${availableUpdate.versionName}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = availableUpdate.changelog.lineSequence().firstOrNull() ?: "Новое обновление готово к установке",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = AuraLime,
                        modifier = Modifier.clickable { onOpenUpdateTab() }
                    ) {
                        Text(
                            text = "Обновить",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = DarkInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Скрыть",
                        tint = Color.White.copy(alpha = 0.55f),
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onDismissUpdateBanner() }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // 3. Sticky Interactive Live Widget Preview Card — ALWAYS visible while browsing styles!
        AuroraWidgetPreviewCard(
            config = config,
            weather = weather,
            nextAlarm = nextAlarm,
            wallpaper = wallpaper,
            timeMillis = timeMillis,
            isWidgetConfigMode = isWidgetConfigMode,
            activeWidgetCount = activeWidgetCount,
            onSelectWallpaper = onSelectWallpaper,
            onPrimaryAction = onPrimaryAction,
            onApplyAllExisting = onApplyAllExisting,
            onQuickCustomize = onOpenEditorTab
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 4. Sticky Frosted Translucent Category Pills with smooth pixel-stepped ‹ / › buttons
        val catListState = androidx.compose.foundation.lazy.rememberLazyListState()
        val catScope = rememberCoroutineScope()
        val catDensity = androidx.compose.ui.platform.LocalDensity.current
        val catScrollStepPx = remember(catDensity) { with(catDensity) { 200.dp.toPx() } }
        val canScrollFwd by remember {
            androidx.compose.runtime.derivedStateOf { catListState.canScrollForward }
        }
        val canScrollBack by remember {
            androidx.compose.runtime.derivedStateOf { catListState.canScrollBackward }
        }
        val leftCatAlpha by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (canScrollBack) 1f else 0.20f,
            animationSpec = androidx.compose.animation.core.tween(180),
            label = "cat_left_alpha"
        )
        val rightCatAlpha by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (canScrollFwd) 1f else 0.20f,
            animationSpec = androidx.compose.animation.core.tween(180),
            label = "cat_right_alpha"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer(alpha = leftCatAlpha)
                    .clip(CircleShape)
                    .background(Color(0xDD121524))
                    .border(1.dp, AuraLime.copy(alpha = 0.55f), CircleShape)
                    .clickable(enabled = canScrollBack) {
                        catScope.launch {
                            catListState.animateScrollBy(-catScrollStepPx)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("‹", color = AuraLime, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }

            LazyRow(
                state = catListState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        val fadePx = 18.dp.toPx()
                        if (canScrollBack) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, Color.Black),
                                    startX = 0f,
                                    endX = fadePx
                                ),
                                size = androidx.compose.ui.geometry.Size(fadePx, size.height),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                            )
                        }
                        if (canScrollFwd) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Black, Color.Transparent),
                                    startX = size.width - fadePx,
                                    endX = size.width
                                ),
                                topLeft = androidx.compose.ui.geometry.Offset(size.width - fadePx, 0f),
                                size = androidx.compose.ui.geometry.Size(fadePx, size.height),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                            )
                        }
                    }
            ) {
                items(ClockCategory.entries) { category ->
                    val selected = category == selectedCategory
                    CategoryAuroraPill(
                        category = category,
                        selected = selected,
                        onClick = { onSelectCategory(category) }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer(alpha = rightCatAlpha)
                    .clip(CircleShape)
                    .background(Color(0xDD121524))
                    .border(1.dp, AuraLime.copy(alpha = 0.7f), CircleShape)
                    .clickable(enabled = canScrollFwd) {
                        catScope.launch {
                            catListState.animateScrollBy(catScrollStepPx)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("›", color = AuraLime, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 5 & 6. Scrollable Collection Grid with smooth top-edge alpha fade (no harsh cut-off!)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(top = 10.dp, bottom = 108.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    val fadeHeight = 20.dp.toPx()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black),
                            startY = 0f,
                            endY = fadeHeight
                        ),
                        size = androidx.compose.ui.geometry.Size(size.width, fadeHeight),
                        blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                    )
                }
        ) {
            item(span = { GridItemSpan(2) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "Коллекция",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Normal,
                            color = Color.White
                        )
                        Text(
                            text = "${filteredStyles.size} стилей виджета",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.55f)
                        )
                    }
                    Text(
                        text = config.style.titleRu,
                        style = MaterialTheme.typography.labelMedium,
                        color = AuraLime,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            items(filteredStyles, key = { it.name }) { style ->
                val isSelected = config.style == style
                val previewConfig = remember(
                    style,
                    config.use24Hour,
                    config.showDate,
                    config.showWeather,
                    config.showLocation,
                    config.showNextAlarm,
                    config.alarmIcon,
                    config.infoFontStyle,
                    config.infoBgColor,
                    config.infoBgAlpha,
                    config.infoCornerRadiusDp
                ) {
                    style.defaultConfig().copy(
                        use24Hour = config.use24Hour,
                        showDate = config.showDate,
                        showWeather = config.showWeather,
                        showLocation = config.showLocation,
                        showNextAlarm = config.showNextAlarm,
                        alarmIcon = config.alarmIcon,
                        infoFontStyle = config.infoFontStyle,
                        infoBgColor = config.infoBgColor,
                        infoBgAlpha = config.infoBgAlpha,
                        infoCornerRadiusDp = config.infoCornerRadiusDp
                    )
                }
                StyleAuroraGalleryCard(
                    style = style,
                    previewConfig = previewConfig,
                    weather = weather,
                    nextAlarm = nextAlarm,
                    wallpaper = wallpaper,
                    timeMillis = timeMillis,
                    isSelected = isSelected,
                    onClick = { onSelectStyle(style) }
                )
            }
        }
    }
}

@Composable
private fun AuroraWidgetPreviewCard(
    config: ClockWidgetConfig,
    weather: WeatherData?,
    nextAlarm: String?,
    wallpaper: PreviewWallpaper,
    timeMillis: Long,
    isWidgetConfigMode: Boolean,
    activeWidgetCount: Int,
    onSelectWallpaper: (PreviewWallpaper) -> Unit,
    onPrimaryAction: () -> Unit,
    onApplyAllExisting: () -> Unit,
    onQuickCustomize: (() -> Unit)? = null
) {
    val isSquareStyle = config.style.renderMode == ClockRenderMode.NATIVE_ANALOG ||
        config.style == ClockStyle.ORBIT_ARC

    AuroraGlassCard(
        cornerRadius = 28.dp,
        borderColor = AuraLime.copy(alpha = 0.30f),
        borderWidth = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(198.dp)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                WallpaperBackdrop(
                    wallpaper = wallpaper,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 10.dp, bottom = 34.dp, start = 14.dp, end = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LiveClockPreview(
                            config = config,
                            timeMillis = timeMillis,
                            weather = weather,
                            nextAlarm = nextAlarm,
                            modifier = if (isSquareStyle) {
                                Modifier
                                    .height(150.dp)
                                    .aspectRatio(1f)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .height(142.dp)
                            }
                        )
                    }

                }
            }

            // "Редактировать виджет" centered cleanly BELOW the wallpaper preview with breathing room
            if (onQuickCustomize != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, AuraLime.copy(alpha = 0.65f)),
                        modifier = Modifier.clickable { onQuickCustomize() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = AuraLime,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Редактировать виджет",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Bottom Action Row inside Hero Preview Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp, top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isWidgetConfigMode && activeWidgetCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier
                            .height(44.dp)
                            .clickable { onApplyAllExisting() }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Применить",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                color = Color.White
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            Brush.horizontalGradient(listOf(AuraLime, AuraMint, AuraCyan))
                        )
                        .clickable { onPrimaryAction() }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isWidgetConfigMode) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = DarkInk,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Text(
                            text = if (isWidgetConfigMode) "Сохранить" else "Добавить виджет",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            color = DarkInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryAuroraPill(
    category: ClockCategory,
    selected: Boolean,
    onClick: () -> Unit
) {
    val icon: ImageVector = when (category) {
        ClockCategory.ALL -> Icons.Rounded.AutoAwesome
        ClockCategory.DIGITAL -> Icons.Rounded.Widgets
        ClockCategory.WEATHER -> Icons.Rounded.WbSunny
        ClockCategory.ANALOG -> Icons.Rounded.Schedule
        ClockCategory.RETRO -> Icons.Rounded.History
        ClockCategory.NEON -> Icons.Rounded.Bolt
        ClockCategory.TYPOGRAPHY -> Icons.Rounded.TextFields
    }

    Surface(
        shape = RoundedCornerShape(99.dp),
        color = if (selected) Color.White.copy(alpha = 0.22f) else Color(0x99161926),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) AuraLime.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f)
        ),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (selected) AuraLime else Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) DarkInk else AuraLime,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = category.titleRu,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun StyleAuroraGalleryCard(
    style: ClockStyle,
    previewConfig: ClockWidgetConfig,
    weather: WeatherData?,
    nextAlarm: String?,
    wallpaper: PreviewWallpaper,
    timeMillis: Long,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val isSquare = style.renderMode == ClockRenderMode.NATIVE_ANALOG || style == ClockStyle.ORBIT_ARC

    AuroraGlassCard(
        cornerRadius = 22.dp,
        borderColor = if (isSelected) AuraLime else Color.White.copy(alpha = 0.12f),
        borderWidth = if (isSelected) 1.8.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                WallpaperBackdrop(wallpaper = wallpaper, modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LiveClockPreview(
                            config = previewConfig,
                            timeMillis = timeMillis,
                            weather = weather,
                            nextAlarm = nextAlarm,
                            modifier = if (isSquare) Modifier.size(86.dp) else Modifier.fillMaxSize()
                        )
                    }
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Выбрано",
                        tint = AuraLime,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(20.dp)
                            .background(DarkInk, CircleShape)
                    )
                }
            }

            Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp)) {
                Text(
                    text = style.titleRu,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = style.subtitleRu,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.White.copy(alpha = 0.58f),
                    lineHeight = 14.sp
                )
            }
        }
    }
}

@Composable
private fun EditorStudioTab(
    config: ClockWidgetConfig,
    weather: WeatherData?,
    weatherSettings: WeatherSettings,
    nextAlarm: String?,
    wallpaper: PreviewWallpaper,
    timeMillis: Long,
    isWidgetConfigMode: Boolean,
    activeWidgetCount: Int,
    onSelectWallpaper: (PreviewWallpaper) -> Unit,
    onConfigChange: (ClockWidgetConfig) -> Unit,
    onWeatherSettingsUpdated: (WeatherSettings) -> Unit,
    onPrimaryAction: () -> Unit,
    onApplyAllExisting: () -> Unit
) {
    var editorSubTab by remember { mutableIntStateOf(0) }
    val subTabs = remember { listOf("Цвета", "Шрифты", "Плашка", "Формат и погода", "Клики") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
    ) {
        Text(
            text = "Редактор",
            fontSize = 26.sp,
            fontWeight = FontWeight.Light,
            color = Color.White,
            modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
        )

        // Sticky Live Preview — ALWAYS visible while adjusting any setting!
        AuroraWidgetPreviewCard(
            config = config,
            weather = weather,
            nextAlarm = nextAlarm,
            wallpaper = wallpaper,
            timeMillis = timeMillis,
            isWidgetConfigMode = isWidgetConfigMode,
            activeWidgetCount = activeWidgetCount,
            onSelectWallpaper = onSelectWallpaper,
            onPrimaryAction = onPrimaryAction,
            onApplyAllExisting = onApplyAllExisting
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 5 Scrollable Editor Sub-Tabs with smooth pixel-stepped ‹ › buttons
        val subTabListState = androidx.compose.foundation.lazy.rememberLazyListState()
        val subTabScope = rememberCoroutineScope()
        val subTabDensity = androidx.compose.ui.platform.LocalDensity.current
        val subTabScrollStepPx = remember(subTabDensity) { with(subTabDensity) { 180.dp.toPx() } }
        val canScrollLeft by remember { androidx.compose.runtime.derivedStateOf { subTabListState.canScrollBackward } }
        val canScrollRight by remember { androidx.compose.runtime.derivedStateOf { subTabListState.canScrollForward } }

        val leftSubAlpha by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (canScrollLeft) 1f else 0.20f,
            animationSpec = androidx.compose.animation.core.tween(180),
            label = "sub_left_alpha"
        )
        val rightSubAlpha by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (canScrollRight) 1f else 0.20f,
            animationSpec = androidx.compose.animation.core.tween(180),
            label = "sub_right_alpha"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer(alpha = leftSubAlpha)
                    .clip(CircleShape)
                    .background(Color(0xE6141828))
                    .border(1.dp, AuraLime.copy(alpha = 0.65f), CircleShape)
                    .clickable(enabled = canScrollLeft) {
                        subTabScope.launch {
                            subTabListState.animateScrollBy(-subTabScrollStepPx)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("‹", color = AuraLime, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }

            LazyRow(
                state = subTabListState,
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        val fadePx = 14.dp.toPx()
                        if (canScrollLeft) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, Color.Black),
                                    startX = 0f,
                                    endX = fadePx
                                ),
                                size = androidx.compose.ui.geometry.Size(fadePx, size.height),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                            )
                        }
                        if (canScrollRight) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Black, Color.Transparent),
                                    startX = size.width - fadePx,
                                    endX = size.width
                                ),
                                topLeft = androidx.compose.ui.geometry.Offset(size.width - fadePx, 0f),
                                size = androidx.compose.ui.geometry.Size(fadePx, size.height),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                            )
                        }
                    },
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(subTabs.size) { idx ->
                    val title = subTabs[idx]
                    val selected = editorSubTab == idx
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (selected) AuraLime else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) AuraLime else Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier
                            .height(36.dp)
                            .clickable { editorSubTab = idx }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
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

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer(alpha = rightSubAlpha)
                    .clip(CircleShape)
                    .background(Color(0xE6141828))
                    .border(1.dp, AuraLime.copy(alpha = 0.65f), CircleShape)
                    .clickable(enabled = canScrollRight) {
                        subTabScope.launch {
                            subTabListState.animateScrollBy(subTabScrollStepPx)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("›", color = AuraLime, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            contentPadding = PaddingValues(top = 8.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    val fadeHeight = 18.dp.toPx()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black),
                            startY = 0f,
                            endY = fadeHeight
                        ),
                        size = androidx.compose.ui.geometry.Size(size.width, fadeHeight),
                        blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                    )
                }
        ) {
        // TAB 0: Colors + Size/Opacity Sliders
        if (editorSubTab == 0) {
        item {
            AuroraGlassCard(cornerRadius = 24.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Цветовая палитра",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ClockColorPresets.all) { preset ->
                            val isDynamicAvailable = !preset.useDynamic || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                            if (isDynamicAvailable) {
                                ColorPresetChip(
                                    preset = preset,
                                    selected = if (preset.useDynamic) config.useDynamicColors
                                    else !config.useDynamicColors &&
                                        config.textColor == preset.textColor &&
                                        config.accentColor == preset.accentColor &&
                                        config.backgroundColor == preset.backgroundColor,
                                    onClick = {
                                        onConfigChange(
                                            config.copy(
                                                useDynamicColors = preset.useDynamic,
                                                textColor = preset.textColor,
                                                accentColor = preset.accentColor,
                                                backgroundColor = preset.backgroundColor
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }

                    if (!config.useDynamicColors) {
                        Spacer(modifier = Modifier.height(14.dp))
                        ColorSwatchRow(
                            label = "Цифры и стрелки",
                            selectedColor = config.textColor,
                            onColorSelected = { onConfigChange(config.copy(textColor = it)) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ColorSwatchRow(
                            label = "Акцент, дата и свечение",
                            selectedColor = config.accentColor,
                            onColorSelected = { onConfigChange(config.copy(accentColor = it)) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ColorSwatchRow(
                            label = "Фон виджета",
                            selectedColor = config.backgroundColor,
                            swatches = BackgroundSwatches,
                            onColorSelected = { onConfigChange(config.copy(backgroundColor = it)) }
                        )
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Material You автоматически подбирает цвета под ваши обои",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }
                }
            }
        }
        item {
            AuroraGlassCard(cornerRadius = 24.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Внешний вид и размер",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LabeledSlider(
                        label = "Непрозрачность фона",
                        valueLabel = "${(config.backgroundAlpha * 100).roundToInt()}%",
                        value = config.backgroundAlpha,
                        valueRange = 0f..1f,
                        onValueChange = { onConfigChange(config.copy(backgroundAlpha = it)) }
                    )
                    if (config.style.renderMode != ClockRenderMode.NATIVE_ANALOG) {
                        LabeledSlider(
                            label = "Скругление углов",
                            valueLabel = "${config.cornerRadiusDp.roundToInt()} dp",
                            value = config.cornerRadiusDp,
                            valueRange = 0f..40f,
                            onValueChange = { onConfigChange(config.copy(cornerRadiusDp = it)) }
                        )
                    }
                    LabeledSlider(
                        label = "Масштаб часов",
                        valueLabel = "${(config.scale * 100).roundToInt()}%",
                        value = config.scale,
                        valueRange = 0.75f..1.25f,
                        onValueChange = { onConfigChange(config.copy(scale = it)) }
                    )
                }
            }
        }
        }

        // TAB 1: Clock Font + Info-Bar Font
        val supportsFonts = config.style.renderMode == ClockRenderMode.NATIVE_DIGITAL ||
            config.style == ClockStyle.ORBIT_ARC ||
            config.style == ClockStyle.CYBER_GLITCH ||
            config.style == ClockStyle.MATRIX_RAIN ||
            config.style == ClockStyle.VAPOR_CHROME ||
            config.style == ClockStyle.SPORT_DASHBOARD ||
            config.style == ClockStyle.OUTLINE_HOLLOW ||
            config.style == ClockStyle.SPLIT_DUOTONE ||
            config.style == ClockStyle.WEATHER_WEEK_GLASS ||
            config.style == ClockStyle.WEATHER_WEEK_AURORA ||
            config.style == ClockStyle.WEATHER_WEEK_MINIMAL ||
            config.style == ClockStyle.WEATHER_WEEK_DASHBOARD
        if (editorSubTab == 1) {
        if (supportsFonts) {
            item {
                AuroraGlassCard(cornerRadius = 24.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Шрифт часов",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ClockFontStyle.entries) { font ->
                                val selected = config.fontStyle == font
                                val composeFontFamily = remember(font) { composeFontFamilyFor(font) }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) AuraLime else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, if (selected) AuraLime else Color.White.copy(alpha = 0.14f)),
                                    modifier = Modifier
                                        .height(64.dp)
                                        .clickable { onConfigChange(config.copy(fontStyle = font)) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = font.sample,
                                            fontSize = when (font) {
                                                ClockFontStyle.PIXEL -> 13.sp
                                                ClockFontStyle.RUBIK_MONO, ClockFontStyle.UNBOUNDED -> 15.sp
                                                ClockFontStyle.PACIFICO -> 16.sp
                                                else -> 18.sp
                                            },
                                            lineHeight = 22.sp,
                                            fontWeight = when (font) {
                                                ClockFontStyle.BOLD_DISPLAY -> FontWeight.Black
                                                ClockFontStyle.LIGHT_THIN -> FontWeight.Thin
                                                ClockFontStyle.TECH_MONO -> FontWeight.Bold
                                                else -> FontWeight.Medium
                                            },
                                            fontFamily = composeFontFamily,
                                            maxLines = 1,
                                            color = if (selected) DarkInk else Color.White
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = font.titleRu,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            color = if (selected) DarkInk else Color.White.copy(alpha = 0.65f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            AuroraGlassCard(cornerRadius = 24.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Шрифт даты, погоды и будильника",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ClockFontStyle.entries) { font ->
                            val selected = config.infoFontStyle == font
                            val composeFontFamily = remember(font) { composeFontFamilyFor(font) }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) AuraLime else Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, if (selected) AuraLime else Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier
                                    .height(56.dp)
                                    .clickable { onConfigChange(config.copy(infoFontStyle = font)) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "13 дек",
                                        fontSize = when (font) {
                                            ClockFontStyle.PIXEL -> 11.sp
                                            ClockFontStyle.RUBIK_MONO, ClockFontStyle.UNBOUNDED -> 12.sp
                                            ClockFontStyle.PACIFICO -> 13.sp
                                            else -> 14.sp
                                        },
                                        lineHeight = 18.sp,
                                        fontWeight = when (font) {
                                            ClockFontStyle.BOLD_DISPLAY -> FontWeight.Black
                                            ClockFontStyle.LIGHT_THIN -> FontWeight.Thin
                                            ClockFontStyle.TECH_MONO -> FontWeight.Bold
                                            else -> FontWeight.Medium
                                        },
                                        fontFamily = composeFontFamily,
                                        maxLines = 1,
                                        color = if (selected) DarkInk else Color.White
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = font.titleRu,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        color = if (selected) DarkInk else Color.White.copy(alpha = 0.65f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // TAB 2: Info Bar Background + Optional 7-Day Weather Strip Styling
        if (editorSubTab == 2) {
        item {
            AuroraGlassCard(cornerRadius = 24.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Фон плашки даты, погоды и будильника",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ColorSwatchRow(
                        label = "Цвет фона плашки",
                        selectedColor = config.infoBgColor,
                        swatches = BackgroundSwatches + listOf(
                            0xFFA8FF70.toInt(),
                            0xFF00F5FF.toInt(),
                            0xFF4C3BE8.toInt(),
                            0xFFFF2A85.toInt(),
                            0xFFFFD166.toInt()
                        ),
                        onColorSelected = { onConfigChange(config.copy(infoBgColor = it)) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LabeledSlider(
                        label = "Непрозрачность плашки (0% — без фона)",
                        valueLabel = "${(config.infoBgAlpha * 100).roundToInt()}%",
                        value = config.infoBgAlpha,
                        valueRange = 0f..1f,
                        onValueChange = { onConfigChange(config.copy(infoBgAlpha = it)) }
                    )
                    LabeledSlider(
                        label = "Скругление плашки",
                        valueLabel = "${config.infoCornerRadiusDp.roundToInt()} dp",
                        value = config.infoCornerRadiusDp,
                        valueRange = 0f..36f,
                        onValueChange = { onConfigChange(config.copy(infoCornerRadiusDp = it)) }
                    )
                }
            }
        }

        if (config.showLocation) {
            item {
                AuroraGlassCard(cornerRadius = 24.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Надпись местоположения",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Цвет текста города",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                            if (config.locationTextColor != 0) {
                                Text(
                                    text = "Как у часов",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AuraLime,
                                    modifier = Modifier.clickable {
                                        onConfigChange(config.copy(locationTextColor = 0))
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CustomSwatches) { argb ->
                                val isSelected = config.locationTextColor == argb
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) AuraLime else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        )
                                        .clickable { onConfigChange(config.copy(locationTextColor = argb)) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LabeledSlider(
                            label = "Размер надписи города",
                            valueLabel = "${(config.locationScale * 100).roundToInt()}%",
                            value = config.locationScale,
                            valueRange = 0.6f..1.6f,
                            onValueChange = { onConfigChange(config.copy(locationScale = it)) }
                        )
                        LabeledSlider(
                            label = "Фон надписи города (0% — без фона)",
                            valueLabel = "${(config.locationBgAlpha * 100).roundToInt()}%",
                            value = config.locationBgAlpha,
                            valueRange = 0f..1f,
                            onValueChange = { onConfigChange(config.copy(locationBgAlpha = it)) }
                        )
                    }
                }
            }
        }

        if (config.showWeeklyWeather || config.style.defaultShowWeekly) {
            item {
                AuroraGlassCard(cornerRadius = 24.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Оформление погоды на 7 дней",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ColorSwatchRow(
                            label = "Цвет карточек 7 дней",
                            selectedColor = config.weeklyBgColor,
                            swatches = BackgroundSwatches + listOf(
                                0xFFA8FF70.toInt(),
                                0xFF00F5FF.toInt(),
                                0xFF4C3BE8.toInt(),
                                0xFFFF2A85.toInt(),
                                0xFFFFD166.toInt()
                            ),
                            onColorSelected = { onConfigChange(config.copy(weeklyBgColor = it)) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LabeledSlider(
                            label = "Непрозрачность карточек (0% — без фона)",
                            valueLabel = "${(config.weeklyBgAlpha * 100).roundToInt()}%",
                            value = config.weeklyBgAlpha,
                            valueRange = 0f..1f,
                            onValueChange = { onConfigChange(config.copy(weeklyBgAlpha = it)) }
                        )
                        LabeledSlider(
                            label = "Скругление карточек",
                            valueLabel = "${config.weeklyCornerRadiusDp.roundToInt()} dp",
                            value = config.weeklyCornerRadiusDp,
                            valueRange = 0f..36f,
                            onValueChange = { onConfigChange(config.copy(weeklyCornerRadiusDp = it)) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Цвет текста прогноза",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                            if (config.weeklyTextColor != 0) {
                                Text(
                                    text = "Как у часов",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AuraLime,
                                    modifier = Modifier.clickable {
                                        onConfigChange(config.copy(weeklyTextColor = 0))
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CustomSwatches) { argb ->
                                val isSelected = config.weeklyTextColor == argb
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) AuraLime else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        )
                                        .clickable { onConfigChange(config.copy(weeklyTextColor = argb)) }
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        // TAB 3: Формат и погода + Оповещения и индикаторы на виджете
        if (editorSubTab == 3) {
        item {
            AuroraGlassCard(cornerRadius = 24.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Формат и погода",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    EditorToggleRow(
                        title = "24-часовой формат",
                        subtitle = if (config.use24Hour) "15:05" else "03:05 PM",
                        checked = config.use24Hour,
                        onCheckedChange = { onConfigChange(config.copy(use24Hour = it)) }
                    )
                    EditorToggleRow(
                        title = "Дата и день недели",
                        subtitle = "Нажатие на дату открывает Календарь",
                        checked = config.showDate,
                        onCheckedChange = { onConfigChange(config.copy(showDate = it)) }
                    )
                    EditorToggleRow(
                        title = "Погода на виджете",
                        subtitle = "Температура и иконка из Яндекс.Погоды",
                        checked = config.showWeather,
                        onCheckedChange = { onConfigChange(config.copy(showWeather = it)) }
                    )
                    EditorToggleRow(
                        title = "Местоположение",
                        subtitle = "Показывать название города под циферблатом",
                        checked = config.showLocation,
                        onCheckedChange = { onConfigChange(config.copy(showLocation = it)) }
                    )
                    EditorToggleRow(
                        title = "Погода на неделю",
                        subtitle = "Добавляет ленту прогноза под датой и погодой на любом виджете",
                        checked = config.showWeeklyWeather,
                        onCheckedChange = { onConfigChange(config.copy(showWeeklyWeather = it)) }
                    )
                    val alarmCtx = LocalContext.current
                    val alarmDiag = remember(timeMillis / 15_000L, config.showNextAlarm) {
                        AlarmHelper.getAlarmDiagnostic(alarmCtx)
                    }
                    EditorToggleRow(
                        title = "Ближайший будильник",
                        subtitle = alarmDiag,
                        checked = config.showNextAlarm,
                        onCheckedChange = { onConfigChange(config.copy(showNextAlarm = it)) }
                    )

                    if (config.showNextAlarm) {
                        Text(
                            text = "Значок будильника (цветные и монохромные)",
                            style = MaterialTheme.typography.labelLarge,
                            color = AuraLime
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AlarmIconStyle.entries) { iconStyle ->
                                val selected = config.alarmIcon == iconStyle
                                val monoRes = if (iconStyle.isMono) {
                                    com.chronocraft.clockwidget.render.MonoIconResolver.alarmDrawable(iconStyle)
                                } else null
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = if (selected) AuraLime else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, if (selected) AuraLime else Color.White.copy(alpha = 0.14f)),
                                    modifier = Modifier.clickable { onConfigChange(config.copy(alarmIcon = iconStyle)) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (monoRes != null) {
                                            Icon(
                                                painter = androidx.compose.ui.res.painterResource(monoRes),
                                                contentDescription = null,
                                                tint = if (selected) DarkInk else AuraLime,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else if (iconStyle.glyph.isNotBlank()) {
                                            Text(
                                                text = iconStyle.glyph,
                                                fontSize = 15.sp,
                                                color = if (selected) DarkInk else Color.White
                                            )
                                        }
                                        Text(
                                            text = iconStyle.titleRu,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) DarkInk else Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
        }

        // TAB 4: Click Actions (Date, Weather, Clock) & Reset
        if (editorSubTab == 4) {
        item {
            AuroraGlassCard(cornerRadius = 24.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "По нажатию на дату",
                        style = MaterialTheme.typography.labelLarge,
                        color = AuraLime
                    )
                    DateClickAction.entries.forEach { dAction ->
                        val selected = config.dateClickAction == dAction
                        val icon = when (dAction) {
                            DateClickAction.OPEN_CALENDAR -> Icons.Rounded.CalendarToday
                            DateClickAction.OPEN_ALARM -> Icons.Rounded.Alarm
                            DateClickAction.OPEN_CONFIG -> Icons.Rounded.Tune
                            DateClickAction.DO_NOTHING -> Icons.Rounded.Close
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) AuraLime.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, if (selected) AuraLime else Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onConfigChange(config.copy(dateClickAction = dAction)) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = if (selected) AuraLime else Color.White.copy(alpha = 0.7f))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dAction.titleRu, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                                    Text(dAction.subtitleRu, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = AuraLime)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "По нажатию на погоду",
                        style = MaterialTheme.typography.labelLarge,
                        color = AuraLime
                    )
                    WeatherClickAction.entries.forEach { wAction ->
                        val selected = config.weatherClickAction == wAction
                        val icon = when (wAction) {
                            WeatherClickAction.OPEN_APP_WEATHER -> Icons.Rounded.Cloud
                            WeatherClickAction.OPEN_YANDEX_BROWSER -> Icons.Rounded.Public
                            WeatherClickAction.REFRESH_WEATHER -> Icons.Rounded.Refresh
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) AuraLime.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, if (selected) AuraLime else Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onConfigChange(config.copy(weatherClickAction = wAction)) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = if (selected) AuraLime else Color.White.copy(alpha = 0.7f))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(wAction.titleRu, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                                    Text(wAction.subtitleRu, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = AuraLime)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "По нажатию на часы",
                        style = MaterialTheme.typography.labelLarge,
                        color = AuraLime
                    )
                    WidgetClickAction.entries.forEach { action ->
                        val selected = config.clickAction == action
                        val icon = when (action) {
                            WidgetClickAction.OPEN_ALARM -> Icons.Rounded.Alarm
                            WidgetClickAction.OPEN_CONFIG -> Icons.Rounded.Tune
                            WidgetClickAction.OPEN_CALENDAR -> Icons.Rounded.CalendarToday
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) AuraLime.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, if (selected) AuraLime else Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onConfigChange(config.copy(clickAction = action)) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = if (selected) AuraLime else Color.White.copy(alpha = 0.7f))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(action.titleRu, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                                    Text(action.subtitleRu, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = AuraLime)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { onConfigChange(config.style.defaultConfig()) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = AuraLime, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Сбросить стиль по умолчанию", color = AuraLime)
            }
        }
        }
        }
    }
}

@Composable
private fun EditorToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DarkInk,
                checkedTrackColor = AuraLime
            )
        )
    }
}

@Composable
private fun ColorPresetChip(
    preset: ColorPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = if (selected) AuraLime else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, if (selected) AuraLime else Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(preset.backgroundColor))
                    .border(2.dp, Color(preset.accentColor), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(preset.textColor))
                )
            }
            Text(
                text = preset.nameRu,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) DarkInk else Color.White
            )
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    selectedColor: Int,
    swatches: List<Int> = CustomSwatches,
    onColorSelected: (Int) -> Unit
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.65f)
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(swatches) { argb ->
                val isSelected = selectedColor == argb
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) AuraLime else Color.White.copy(alpha = 0.28f),
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(argb) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        val luminance = (0.299f * android.graphics.Color.red(argb) +
                            0.587f * android.graphics.Color.green(argb) +
                            0.114f * android.graphics.Color.blue(argb)) / 255f
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (luminance > 0.6f) Color.Black else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = AuraLime)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = AuraLime,
                activeTrackColor = AuraLime,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
            )
        )
    }
}

@Composable
internal fun ShimmeringFontHeadline(
    text: String,
    modifier: Modifier = Modifier,
    baseFontSizeSp: Float = 19f
) {
    val cyrillicFonts = remember {
        listOf(
            ClockFontStyle.MODERN_SANS,
            ClockFontStyle.JURA,
            ClockFontStyle.COMFORTAA,
            ClockFontStyle.POIRET_ONE,
            ClockFontStyle.RUSSO_ONE,
            ClockFontStyle.KELLY_SLAB,
            ClockFontStyle.CAVEAT,
            ClockFontStyle.LOBSTER
        )
    }
    var fontIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(3400L)
            fontIndex = (fontIndex + 1) % cyrillicFonts.size
        }
    }

    val infinite = androidx.compose.animation.core.rememberInfiniteTransition(label = "headline_shimmer")
    val shimmerShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 4800, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "headline_gradient_x"
    )

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(Color.White, AuraLime, AuraCyan, AuraMint, Color.White),
        start = androidx.compose.ui.geometry.Offset(shimmerShift - 350f, 0f),
        end = androidx.compose.ui.geometry.Offset(shimmerShift + 450f, 120f)
    )

    // Fixed-height Box prevents ANY vertical layout jumping when morphing between fonts!
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        androidx.compose.animation.AnimatedContent(
            targetState = cyrillicFonts[fontIndex],
            transitionSpec = {
                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(900)) togetherWith
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(900))
            },
            label = "headline_font_morph"
        ) { activeFont ->
            val family = remember(activeFont) { composeFontFamilyFor(activeFont) }
            Text(
                text = text,
                style = androidx.compose.ui.text.TextStyle(
                    brush = shimmerBrush,
                    fontSize = when (activeFont) {
                        ClockFontStyle.CAVEAT -> (baseFontSizeSp + 3f).sp
                        ClockFontStyle.LOBSTER, ClockFontStyle.RUSSO_ONE -> (baseFontSizeSp - 1.5f).sp
                        else -> baseFontSizeSp.sp
                    },
                    lineHeight = 30.sp,
                    fontWeight = if (activeFont == ClockFontStyle.MODERN_SANS) FontWeight.Light else FontWeight.Normal,
                    fontFamily = family,
                    letterSpacing = (-0.4).sp
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun composeFontFamilyFor(font: ClockFontStyle): FontFamily = when (font) {
    ClockFontStyle.MODERN_SANS, ClockFontStyle.BOLD_DISPLAY, ClockFontStyle.LIGHT_THIN -> FontFamily.SansSerif
    ClockFontStyle.CLASSIC_SERIF -> FontFamily.Serif
    ClockFontStyle.TECH_MONO -> FontFamily.Monospace
    ClockFontStyle.ORBITRON -> FontFamily(Font(R.font.font_orbitron))
    ClockFontStyle.BEBAS -> FontFamily(Font(R.font.font_bebas))
    ClockFontStyle.AUDIOWIDE -> FontFamily(Font(R.font.font_audiowide))
    ClockFontStyle.COMFORTAA -> FontFamily(Font(R.font.font_comfortaa))
    ClockFontStyle.CINZEL -> FontFamily(Font(R.font.font_cinzel))
    ClockFontStyle.OSWALD -> FontFamily(Font(R.font.font_oswald))
    ClockFontStyle.RIGHTEOUS -> FontFamily(Font(R.font.font_righteous))
    ClockFontStyle.RAJDHANI -> FontFamily(Font(R.font.font_rajdhani))
    ClockFontStyle.PIXEL -> FontFamily(Font(R.font.font_pixel))
    ClockFontStyle.RUSSO_ONE -> FontFamily(Font(R.font.font_russo_one))
    ClockFontStyle.JURA -> FontFamily(Font(R.font.font_jura))
    ClockFontStyle.POIRET_ONE -> FontFamily(Font(R.font.font_poiret_one))
    ClockFontStyle.LOBSTER -> FontFamily(Font(R.font.font_lobster))
    ClockFontStyle.CAVEAT -> FontFamily(Font(R.font.font_caveat))
    ClockFontStyle.KELLY_SLAB -> FontFamily(Font(R.font.font_kelly_slab))
    ClockFontStyle.RUBIK_MONO -> FontFamily(Font(R.font.font_rubik_mono))
    ClockFontStyle.UNBOUNDED -> FontFamily(Font(R.font.font_unbounded))
    ClockFontStyle.TEKTUR -> FontFamily(Font(R.font.font_tektur))
    ClockFontStyle.PACIFICO -> FontFamily(Font(R.font.font_pacifico))
}
