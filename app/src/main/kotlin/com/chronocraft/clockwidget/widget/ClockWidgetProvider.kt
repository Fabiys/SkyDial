package com.chronocraft.clockwidget.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.chronocraft.clockwidget.MainActivity
import com.chronocraft.clockwidget.R
import com.chronocraft.clockwidget.WidgetConfigActivity
import com.chronocraft.clockwidget.data.WidgetConfigStore
import com.chronocraft.clockwidget.model.ClockFontStyle
import com.chronocraft.clockwidget.model.ClockRenderMode
import com.chronocraft.clockwidget.model.ClockStyle
import com.chronocraft.clockwidget.model.ClockWidgetConfig
import com.chronocraft.clockwidget.model.DateClickAction
import com.chronocraft.clockwidget.model.WeatherClickAction
import com.chronocraft.clockwidget.model.WidgetClickAction
import com.chronocraft.clockwidget.render.ClockCanvasRenderer
import com.chronocraft.clockwidget.render.MonoIconResolver
import com.chronocraft.clockwidget.weather.WeatherData
import com.chronocraft.clockwidget.weather.WeatherStore
import com.chronocraft.clockwidget.weather.YandexWeatherRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.min
import kotlin.math.roundToInt

class ClockWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH_WEATHER -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val settings = WeatherStore.getSettings(context)
                        YandexWeatherRepository.refreshWeather(context, settings)
                        updateAllWidgets(context)
                    } finally {
                        pending.finish()
                    }
                }
            }

            WidgetUpdateScheduler.ACTION_CHECK_UPDATE -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        com.chronocraft.clockwidget.update.UpdateNotifier.checkAndNotifyIfDue(context)
                    } finally {
                        pending.finish()
                    }
                }
            }

            WidgetUpdateScheduler.ACTION_MINUTE_TICK,
            AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                updateAllWidgets(context)
                maybeRefreshStaleWeather(context)
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
        WidgetUpdateScheduler.syncSchedule(context)

        val settings = WeatherStore.getSettings(context)
        val cached = WeatherStore.getCachedWeather(context)
        val intervalMs = settings.refreshIntervalMinutes.coerceAtLeast(15) * 60_000L
        val stale = cached == null || (System.currentTimeMillis() - cached.updatedAtMillis) >= intervalMs
        if (stale) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    YandexWeatherRepository.refreshWeather(context, settings)
                    updateAllWidgets(context)
                } finally {
                    pending.finish()
                }
            }
        }
    }

    private fun maybeRefreshStaleWeather(context: Context) {
        val settings = WeatherStore.getSettings(context)
        val cached = WeatherStore.getCachedWeather(context)
        val intervalMs = settings.refreshIntervalMinutes.coerceAtLeast(15) * 60_000L
        val stale = cached == null || (System.currentTimeMillis() - cached.updatedAtMillis) >= intervalMs
        if (!stale) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                YandexWeatherRepository.refreshWeather(context, settings)
                updateAllWidgets(context)
                com.chronocraft.clockwidget.update.UpdateNotifier.checkAndNotifyIfDue(context)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateSingleWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (id in appWidgetIds) {
            WidgetConfigStore.deleteWidgetConfig(context, id)
        }
        WidgetUpdateScheduler.syncSchedule(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetUpdateScheduler.cancel(context)
        ClockTickService.stop(context)
    }

    companion object {
        const val ACTION_REFRESH_WEATHER = "com.chronocraft.clockwidget.ACTION_REFRESH_WEATHER"
        private val weatherRefreshInFlight = java.util.concurrent.atomic.AtomicBoolean(false)

        fun triggerStaleWeatherRefreshAsync(context: Context) {
            val appCtx = context.applicationContext
            val settings = WeatherStore.getSettings(appCtx)
            val cached = WeatherStore.getCachedWeather(appCtx)
            val intervalMs = settings.refreshIntervalMinutes.coerceAtLeast(15) * 60_000L
            val stale = cached == null || (System.currentTimeMillis() - cached.updatedAtMillis) >= intervalMs
            if (!stale) return
            if (!weatherRefreshInFlight.compareAndSet(false, true)) return
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    YandexWeatherRepository.refreshWeather(appCtx, settings)
                    updateAllWidgets(appCtx)
                    com.chronocraft.clockwidget.update.UpdateNotifier.checkAndNotifyIfDue(appCtx)
                } catch (_: Exception) {
                } finally {
                    weatherRefreshInFlight.set(false)
                }
            }
        }

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java))
            for (id in ids) {
                updateSingleWidget(context, manager, id)
            }
            WidgetUpdateScheduler.syncSchedule(context)
            ClockTickService.ensureRunning(context)
        }

        fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager = AppWidgetManager.getInstance(context),
            appWidgetId: Int
        ) {
            val config = WidgetConfigStore.getWidgetConfig(context, appWidgetId)
            val (widthDp, heightDp) = resolveWidgetSizeDp(context, manager, appWidgetId)
            val density = context.resources.displayMetrics.density
            val maxDimPx = 1280
            val rawW = (widthDp * density).roundToInt().coerceAtLeast(320)
            val rawH = (heightDp * density).roundToInt().coerceAtLeast(180)
            var scaleDown = min(1f, maxDimPx.toFloat() / maxOf(rawW, rawH))
            val estPixels = rawW * scaleDown * rawH * scaleDown
            if (estPixels > 900_000f) {
                scaleDown *= kotlin.math.sqrt(900_000f / estPixels)
            }
            val widthPx = (rawW * scaleDown).roundToInt().coerceAtLeast(200)
            val heightPx = (rawH * scaleDown).roundToInt().coerceAtLeast(120)

            val weather = if (config.showWeather || config.showWeeklyWeather) WeatherStore.getCachedWeather(context) else null
            val alarmLabel = if (config.showNextAlarm) AlarmHelper.getNextAlarmLabel(context, config.alarmIcon) else null

            val clockPendingIntent = buildClockClickPendingIntent(context, appWidgetId, config.clickAction)
            val datePendingIntent = buildDateClickPendingIntent(context, appWidgetId, config.dateClickAction)
            val weatherPendingIntent = buildWeatherClickPendingIntent(context, appWidgetId, config.weatherClickAction, weather)
            val alarmPendingIntent = buildAlarmPendingIntent(context, appWidgetId)

            // Android RemoteViews <TextClock> strips or ignores custom @font/*.ttf resources
            // in the Launcher process (especially on MIUI/HyperOS). Rendering all digital styles
            // and weekly-weather widgets via ClockCanvasRenderer guarantees 100% fidelity for all
            // 24 fonts, neon effects, monochrome alarm icons, custom info-bar pills, and 7-day strips.
            val isCanvasMode = config.showWeeklyWeather ||
                config.style.renderMode != ClockRenderMode.NATIVE_ANALOG ||
                Build.VERSION.SDK_INT < Build.VERSION_CODES.S

            val isWeeklyCanvas = config.showWeeklyWeather || config.style.defaultShowWeekly
            val canvasLayoutId = when {
                isWeeklyCanvas -> R.layout.widget_canvas_weekly
                config.style == ClockStyle.STACKED_POSTER -> R.layout.widget_canvas_stacked
                config.style == ClockStyle.CASIO_VINTAGE -> R.layout.widget_canvas_casio
                config.style == ClockStyle.ORBIT_ARC -> R.layout.widget_canvas_orbit
                else -> R.layout.widget_canvas
            }
            val views = when {
                isCanvasMode ->
                    buildCanvasWidget(context, widthPx, heightPx, config, weather, alarmLabel, canvasLayoutId).also { v ->
                        v.setOnClickPendingIntent(R.id.zone_clock, clockPendingIntent)
                        if (config.showDate && datePendingIntent != null) {
                            v.setOnClickPendingIntent(R.id.zone_date, datePendingIntent)
                        } else {
                            v.setOnClickPendingIntent(R.id.zone_date, clockPendingIntent)
                        }
                        v.setOnClickPendingIntent(R.id.zone_weather, weatherPendingIntent)
                        v.setOnClickPendingIntent(R.id.zone_alarm, if (alarmLabel != null) alarmPendingIntent else weatherPendingIntent)
                        if (isWeeklyCanvas) {
                            v.setOnClickPendingIntent(R.id.zone_weekly_weather, weatherPendingIntent)
                            v.setOnClickPendingIntent(
                                R.id.zone_weather_top,
                                if (config.style.defaultShowWeekly) weatherPendingIntent else clockPendingIntent
                            )
                        }
                    }

                config.style.renderMode == ClockRenderMode.NATIVE_ANALOG ->
                    buildNativeAnalogWidget(context, widthPx, heightPx, config, weather, alarmLabel).also { v ->
                        v.setOnClickPendingIntent(R.id.widget_root, clockPendingIntent)
                        v.setOnClickPendingIntent(R.id.widget_analog_clock, clockPendingIntent)
                        if (datePendingIntent != null) v.setOnClickPendingIntent(R.id.widget_date_clock, datePendingIntent)
                        v.setOnClickPendingIntent(R.id.widget_weather_group, weatherPendingIntent)
                        v.setOnClickPendingIntent(R.id.widget_alarm_group, alarmPendingIntent)
                    }

                config.style == ClockStyle.FLIP_CLOCK ->
                    buildNativeFlipWidget(context, widthDp, heightDp, widthPx, heightPx, config, weather, alarmLabel).also { v ->
                        v.setOnClickPendingIntent(R.id.widget_root, clockPendingIntent)
                        if (datePendingIntent != null) v.setOnClickPendingIntent(R.id.widget_date_clock, datePendingIntent)
                        v.setOnClickPendingIntent(R.id.widget_weather_group, weatherPendingIntent)
                        v.setOnClickPendingIntent(R.id.widget_alarm_group, alarmPendingIntent)
                    }

                config.style == ClockStyle.STACKED_POSTER ->
                    buildNativeStackedWidget(context, widthDp, heightDp, widthPx, heightPx, config, weather, alarmLabel).also { v ->
                        v.setOnClickPendingIntent(R.id.widget_root, clockPendingIntent)
                        if (datePendingIntent != null) v.setOnClickPendingIntent(R.id.widget_date_clock, datePendingIntent)
                        v.setOnClickPendingIntent(R.id.widget_weather_group, weatherPendingIntent)
                        v.setOnClickPendingIntent(R.id.widget_alarm_group, alarmPendingIntent)
                    }

                else ->
                    buildNativeStandardDigitalWidget(context, widthDp, heightDp, widthPx, heightPx, config, weather, alarmLabel).also { v ->
                        v.setOnClickPendingIntent(R.id.widget_root, clockPendingIntent)
                        if (datePendingIntent != null) v.setOnClickPendingIntent(R.id.widget_date_clock, datePendingIntent)
                        v.setOnClickPendingIntent(R.id.widget_weather_group, weatherPendingIntent)
                        v.setOnClickPendingIntent(R.id.widget_alarm_group, alarmPendingIntent)
                    }
            }

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun buildCanvasWidget(
            context: Context,
            widthPx: Int,
            heightPx: Int,
            config: ClockWidgetConfig,
            weather: WeatherData?,
            alarmLabel: String?,
            layoutId: Int = R.layout.widget_canvas
        ): RemoteViews {
            val views = RemoteViews(context.packageName, layoutId)
            val bitmap = ClockCanvasRenderer.renderFullBitmap(
                context = context,
                widthPx = widthPx,
                heightPx = heightPx,
                config = config,
                calendar = Calendar.getInstance(),
                weather = weather,
                nextAlarm = alarmLabel
            )
            views.setImageViewBitmap(R.id.widget_canvas_image, bitmap)
            return views
        }

        private fun buildNativeAnalogWidget(
            context: Context,
            widthPx: Int,
            heightPx: Int,
            config: ClockWidgetConfig,
            weather: WeatherData?,
            alarmLabel: String?
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_analog)
            val sizePx = min(widthPx, heightPx).coerceIn(260, 640)
            val parts = ClockCanvasRenderer.renderAnalogParts(context, sizePx, config)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setIcon(R.id.widget_analog_clock, "setDial", Icon.createWithBitmap(parts.dial))
                views.setIcon(R.id.widget_analog_clock, "setHourHand", Icon.createWithBitmap(parts.hourHand))
                views.setIcon(R.id.widget_analog_clock, "setMinuteHand", Icon.createWithBitmap(parts.minuteHand))
                if (parts.secondHand != null) {
                    views.setIcon(R.id.widget_analog_clock, "setSecondHand", Icon.createWithBitmap(parts.secondHand))
                }
            }

            val showPill = config.showDate || weather != null || alarmLabel != null
            views.setViewVisibility(R.id.widget_info_container, if (showPill) View.VISIBLE else View.GONE)
            bindInfoPillBg(views, config)

            val sp = (11f * config.scale).coerceIn(9f, 15f)
            if (config.showDate) {
                views.setViewVisibility(R.id.widget_date_clock, View.VISIBLE)
                views.setTextViewTextSize(R.id.widget_date_clock, TypedValue.COMPLEX_UNIT_SP, sp)
            } else {
                views.setViewVisibility(R.id.widget_date_clock, View.GONE)
            }
            bindWeatherViews(context, views, config, weather, 0xFFB5FF7D.toInt(), sp, includeCity = false, showSeparator = config.showDate)
            bindAlarmViews(context, views, config, alarmLabel, 0xFFFFD166.toInt(), sp - 0.5f)
            return views
        }

        private fun buildNativeStandardDigitalWidget(
            context: Context,
            widthDp: Int,
            heightDp: Int,
            widthPx: Int,
            heightPx: Int,
            config: ClockWidgetConfig,
            weather: WeatherData?,
            alarmLabel: String?
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_digital_standard)
            val palette = config.resolvePalette(context)
            val backdrop = ClockCanvasRenderer.renderBackdropBitmap(context, widthPx, heightPx, config)
            views.setImageViewBitmap(R.id.widget_backdrop_image, backdrop)

            views.removeAllViews(R.id.widget_time_container)
            val clockView = RemoteViews(context.packageName, fontLayoutFor(config.fontStyle))
            val timeFormat = if (config.use24Hour) "HH:mm" else "hh:mm a"
            clockView.setCharSequence(R.id.clock_text, "setFormat24Hour", timeFormat)
            clockView.setCharSequence(R.id.clock_text, "setFormat12Hour", timeFormat)
            clockView.setTextColor(R.id.clock_text, palette.textColor)

            val fontScale = when (config.fontStyle) {
                ClockFontStyle.PIXEL -> 0.65f
                ClockFontStyle.ORBITRON, ClockFontStyle.AUDIOWIDE -> 0.88f
                ClockFontStyle.BEBAS, ClockFontStyle.OSWALD -> 1.12f
                else -> 1.0f
            }
            val baseSp = min(heightDp * 0.48f, widthDp * 0.25f) * config.scale * fontScale
            val adjustedSp = (if (config.use24Hour) baseSp else baseSp * 0.80f).coerceIn(22f, 84f)
            clockView.setTextViewTextSize(R.id.clock_text, TypedValue.COMPLEX_UNIT_SP, adjustedSp)
            views.addView(R.id.widget_time_container, clockView)

            val infoSp = (min(heightDp * 0.105f, 13.5f) * config.scale).coerceIn(10f, 17f)
            val showInfo = config.showDate || weather != null || alarmLabel != null
            views.setViewVisibility(R.id.widget_info_container, if (showInfo) View.VISIBLE else View.GONE)
            bindInfoPillBg(views, config)
            if (config.showDate) {
                views.setViewVisibility(R.id.widget_date_clock, View.VISIBLE)
                val dateFmt = if (widthDp >= 260 && weather == null && alarmLabel == null) "EEEE, d MMMM" else "EEE, d MMM"
                views.setCharSequence(R.id.widget_date_clock, "setFormat24Hour", dateFmt)
                views.setCharSequence(R.id.widget_date_clock, "setFormat12Hour", dateFmt)
                views.setTextColor(R.id.widget_date_clock, palette.accentColor)
                views.setTextViewTextSize(R.id.widget_date_clock, TypedValue.COMPLEX_UNIT_SP, infoSp)
            } else {
                views.setViewVisibility(R.id.widget_date_clock, View.GONE)
            }
            bindWeatherViews(
                context,
                views,
                config,
                weather,
                paletteColor = palette.textColor,
                sp = infoSp,
                includeCity = !config.showDate && alarmLabel == null,
                showSeparator = config.showDate
            )
            bindAlarmViews(context, views, config, alarmLabel, palette.accentColor, (infoSp - 0.5f).coerceAtLeast(9.5f))
            return views
        }

        private fun buildNativeFlipWidget(
            context: Context,
            widthDp: Int,
            heightDp: Int,
            widthPx: Int,
            heightPx: Int,
            config: ClockWidgetConfig,
            weather: WeatherData?,
            alarmLabel: String?
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_digital_flip)
            val palette = config.resolvePalette(context)
            val backdrop = ClockCanvasRenderer.renderBackdropBitmap(context, widthPx, heightPx, config)
            views.setImageViewBitmap(R.id.widget_backdrop_image, backdrop)

            val digitSp = (min(heightDp * 0.46f, widthDp * 0.22f) * config.scale).coerceIn(24f, 72f)
            val hourFmt = if (config.use24Hour) "HH" else "hh"

            views.removeAllViews(R.id.flip_hour_container)
            val hourView = RemoteViews(context.packageName, fontLayoutFor(config.fontStyle)).apply {
                setCharSequence(R.id.clock_text, "setFormat24Hour", hourFmt)
                setCharSequence(R.id.clock_text, "setFormat12Hour", hourFmt)
                setTextColor(R.id.clock_text, palette.textColor)
                setTextViewTextSize(R.id.clock_text, TypedValue.COMPLEX_UNIT_SP, digitSp)
            }
            views.addView(R.id.flip_hour_container, hourView)

            views.removeAllViews(R.id.flip_minute_container)
            val minView = RemoteViews(context.packageName, fontLayoutFor(config.fontStyle)).apply {
                setCharSequence(R.id.clock_text, "setFormat24Hour", "mm")
                setCharSequence(R.id.clock_text, "setFormat12Hour", "mm")
                setTextColor(R.id.clock_text, palette.textColor)
                setTextViewTextSize(R.id.clock_text, TypedValue.COMPLEX_UNIT_SP, digitSp)
            }
            views.addView(R.id.flip_minute_container, minView)

            val sp = (11f * config.scale).coerceIn(9f, 15f)
            val showInfo = config.showDate || weather != null || alarmLabel != null
            views.setViewVisibility(R.id.widget_info_container, if (showInfo) View.VISIBLE else View.GONE)
            bindInfoPillBg(views, config)
            if (config.showDate) {
                views.setViewVisibility(R.id.widget_date_clock, View.VISIBLE)
                views.setTextColor(R.id.widget_date_clock, palette.accentColor)
                views.setTextViewTextSize(R.id.widget_date_clock, TypedValue.COMPLEX_UNIT_SP, sp)
            } else {
                views.setViewVisibility(R.id.widget_date_clock, View.GONE)
            }
            bindWeatherViews(context, views, config, weather, palette.textColor, sp, includeCity = !config.showDate && alarmLabel == null, showSeparator = config.showDate)
            bindAlarmViews(context, views, config, alarmLabel, palette.accentColor, sp)
            return views
        }

        private fun buildNativeStackedWidget(
            context: Context,
            widthDp: Int,
            heightDp: Int,
            widthPx: Int,
            heightPx: Int,
            config: ClockWidgetConfig,
            weather: WeatherData?,
            alarmLabel: String?
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_digital_stacked)
            val palette = config.resolvePalette(context)
            val backdrop = ClockCanvasRenderer.renderBackdropBitmap(context, widthPx, heightPx, config)
            views.setImageViewBitmap(R.id.widget_backdrop_image, backdrop)

            val digitSp = (min(heightDp * 0.36f, widthDp * 0.24f) * config.scale).coerceIn(22f, 64f)
            val hourFmt = if (config.use24Hour) "HH" else "hh"

            views.removeAllViews(R.id.stacked_hour_container)
            val hourView = RemoteViews(context.packageName, fontLayoutFor(config.fontStyle)).apply {
                setCharSequence(R.id.clock_text, "setFormat24Hour", hourFmt)
                setCharSequence(R.id.clock_text, "setFormat12Hour", hourFmt)
                setTextColor(R.id.clock_text, palette.textColor)
                setTextViewTextSize(R.id.clock_text, TypedValue.COMPLEX_UNIT_SP, digitSp)
            }
            views.addView(R.id.stacked_hour_container, hourView)

            views.removeAllViews(R.id.stacked_minute_container)
            val minView = RemoteViews(context.packageName, fontLayoutFor(config.fontStyle)).apply {
                setCharSequence(R.id.clock_text, "setFormat24Hour", "mm")
                setCharSequence(R.id.clock_text, "setFormat12Hour", "mm")
                setTextColor(R.id.clock_text, palette.accentColor)
                setTextViewTextSize(R.id.clock_text, TypedValue.COMPLEX_UNIT_SP, digitSp)
            }
            views.addView(R.id.stacked_minute_container, minView)

            val sp = (11.5f * config.scale).coerceIn(10f, 15f)
            val showInfo = config.showDate || weather != null || alarmLabel != null
            views.setViewVisibility(R.id.widget_info_container, if (showInfo) View.VISIBLE else View.GONE)
            bindInfoPillBg(views, config)
            if (config.showDate) {
                views.setViewVisibility(R.id.widget_date_clock, View.VISIBLE)
                views.setTextColor(R.id.widget_date_clock, palette.accentColor)
                views.setTextViewTextSize(R.id.widget_date_clock, TypedValue.COMPLEX_UNIT_SP, sp)
            } else {
                views.setViewVisibility(R.id.widget_date_clock, View.GONE)
            }
            bindWeatherViews(context, views, config, weather, palette.accentColor, sp, includeCity = false, showSeparator = false)
            bindAlarmViews(context, views, config, alarmLabel, palette.textColor, (sp - 0.5f).coerceAtLeast(9.5f))
            return views
        }

        private fun bindInfoPillBg(views: RemoteViews, config: ClockWidgetConfig) {
            if (config.infoBgAlpha > 0.01f) {
                views.setViewVisibility(R.id.widget_info_bg, View.VISIBLE)
                val pillBmp = ClockCanvasRenderer.renderInfoPillBitmap(420, 72, config)
                views.setImageViewBitmap(R.id.widget_info_bg, pillBmp)
            } else {
                views.setViewVisibility(R.id.widget_info_bg, View.GONE)
            }
        }

        private fun bindWeatherViews(
            context: Context,
            views: RemoteViews,
            config: ClockWidgetConfig,
            weather: WeatherData?,
            paletteColor: Int,
            sp: Float,
            includeCity: Boolean,
            showSeparator: Boolean
        ) {
            if (weather != null) {
                views.setViewVisibility(R.id.widget_weather_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_weather_icon, View.GONE)
                val base = if (includeCity) "${weather.shortWidgetBadge} ${weather.cityName}" else weather.shortWidgetBadge
                val label = if (showSeparator) "•  $base" else base
                views.setTextViewText(R.id.widget_weather_text, label)
                views.setTextColor(R.id.widget_weather_text, paletteColor)
                views.setTextViewTextSize(R.id.widget_weather_text, TypedValue.COMPLEX_UNIT_SP, sp)
            } else {
                views.setViewVisibility(R.id.widget_weather_group, View.GONE)
            }
        }

        private fun bindAlarmViews(
            context: Context,
            views: RemoteViews,
            config: ClockWidgetConfig,
            alarmLabel: String?,
            paletteColor: Int,
            sp: Float
        ) {
            if (!alarmLabel.isNullOrBlank()) {
                views.setViewVisibility(R.id.widget_alarm_group, View.VISIBLE)
                val monoRes = if (config.alarmIcon.isMono) MonoIconResolver.alarmDrawable(config.alarmIcon) else null
                if (monoRes != null) {
                    val bmp = MonoIconResolver.renderTintedBitmap(context, monoRes, 38, paletteColor)
                    if (bmp != null) {
                        views.setViewVisibility(R.id.widget_alarm_icon, View.VISIBLE)
                        views.setImageViewBitmap(R.id.widget_alarm_icon, bmp)
                    } else {
                        views.setViewVisibility(R.id.widget_alarm_icon, View.GONE)
                    }
                    val stripped = if (config.alarmIcon.glyph.isNotBlank()) {
                        alarmLabel.removePrefix(config.alarmIcon.glyph).trim()
                    } else alarmLabel
                    views.setTextViewText(R.id.widget_alarm_text, stripped)
                } else {
                    views.setViewVisibility(R.id.widget_alarm_icon, View.GONE)
                    views.setTextViewText(R.id.widget_alarm_text, alarmLabel)
                }
                views.setTextColor(R.id.widget_alarm_text, paletteColor)
                views.setTextViewTextSize(R.id.widget_alarm_text, TypedValue.COMPLEX_UNIT_SP, sp)
            } else {
                views.setViewVisibility(R.id.widget_alarm_group, View.GONE)
            }
        }

        private fun fontLayoutFor(font: ClockFontStyle): Int = when (font) {
            ClockFontStyle.MODERN_SANS -> R.layout.text_clock_sans
            ClockFontStyle.BOLD_DISPLAY -> R.layout.text_clock_bold
            ClockFontStyle.LIGHT_THIN -> R.layout.text_clock_thin
            ClockFontStyle.CLASSIC_SERIF -> R.layout.text_clock_serif
            ClockFontStyle.TECH_MONO -> R.layout.text_clock_mono
            ClockFontStyle.ORBITRON -> R.layout.text_clock_orbitron
            ClockFontStyle.BEBAS -> R.layout.text_clock_bebas
            ClockFontStyle.AUDIOWIDE -> R.layout.text_clock_audiowide
            ClockFontStyle.COMFORTAA -> R.layout.text_clock_comfortaa
            ClockFontStyle.CINZEL -> R.layout.text_clock_cinzel
            ClockFontStyle.OSWALD -> R.layout.text_clock_oswald
            ClockFontStyle.RIGHTEOUS -> R.layout.text_clock_righteous
            ClockFontStyle.RAJDHANI -> R.layout.text_clock_rajdhani
            ClockFontStyle.PIXEL -> R.layout.text_clock_pixel
            else -> R.layout.text_clock_sans
        }

        private fun resolveWidgetSizeDp(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int
        ): Pair<Int, Int> {
            val options = manager.getAppWidgetOptions(appWidgetId)
            val isLandscape = context.resources.configuration.orientation ==
                android.content.res.Configuration.ORIENTATION_LANDSCAPE
            val w = if (isLandscape) {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
                    .takeIf { it > 0 }
                    ?: options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 300)
            } else {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
                    .takeIf { it > 0 }
                    ?: options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 300)
            }
            val h = if (isLandscape) {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                    .takeIf { it > 0 }
                    ?: options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 150)
            } else {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
                    .takeIf { it > 0 }
                    ?: options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 150)
            }
            return w.coerceIn(120, 500) to h.coerceIn(90, 420)
        }

        private fun buildAlarmPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
            val showAlarms = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            val intent = when {
                context.packageManager.resolveActivity(showAlarms, 0) != null -> showAlarms
                else -> {
                    val setAlarm = Intent(AlarmClock.ACTION_SET_ALARM).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    if (context.packageManager.resolveActivity(setAlarm, 0) != null) setAlarm
                    else Intent(context, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                }
            }
            return PendingIntent.getActivity(
                context,
                appWidgetId * 100 + 1,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buildCalendarPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
            val pm = context.packageManager
            val calSelector = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CALENDAR)
            }
            // Resolve user's chosen default calendar app into a direct explicit Intent (100% reliable on HyperOS/Android 12+)
            val resolvedCal = pm.resolveActivity(calSelector, 0)
            val explicitCalIntent = resolvedCal?.activityInfo?.let { info ->
                if (info.packageName != "android" && info.name.isNotBlank()) {
                    Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_LAUNCHER)
                        component = ComponentName(info.packageName, info.name)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                    }
                } else null
            }
            val calTimeUri = CalendarContract.CONTENT_URI.buildUpon()
                .appendPath("time")
                .appendPath(System.currentTimeMillis().toString())
                .build()
            val calViewIntent = Intent(Intent.ACTION_VIEW, calTimeUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val calCategoryFallback = Intent.makeMainSelectorActivity(
                Intent.ACTION_MAIN,
                Intent.CATEGORY_APP_CALENDAR
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val intent = when {
                explicitCalIntent != null -> explicitCalIntent
                pm.resolveActivity(calViewIntent, 0) != null -> calViewIntent
                else -> calCategoryFallback
            }
            return PendingIntent.getActivity(
                context,
                appWidgetId * 100 + 2,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buildWeatherClickPendingIntent(
            context: Context,
            appWidgetId: Int,
            action: WeatherClickAction,
            weather: WeatherData?
        ): PendingIntent {
            return when (action) {
                WeatherClickAction.REFRESH_WEATHER -> {
                    val intent = Intent(context, ClockWidgetProvider::class.java).apply {
                        this.action = ACTION_REFRESH_WEATHER
                    }
                    PendingIntent.getBroadcast(
                        context,
                        appWidgetId * 100 + 3,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }

                WeatherClickAction.OPEN_YANDEX_BROWSER -> {
                    val url = weather?.yandexWebUrl?.takeIf { it.startsWith("http") }
                        ?: "https://yandex.ru/pogoda/"
                    val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    PendingIntent.getActivity(
                        context,
                        appWidgetId * 100 + 4,
                        browserIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }

                WeatherClickAction.OPEN_APP_WEATHER -> {
                    val appIntent = Intent(context, MainActivity::class.java).apply {
                        this.action = "com.chronocraft.clockwidget.ACTION_OPEN_WEATHER_TAB"
                        putExtra(MainActivity.EXTRA_INITIAL_TAB, 2)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    PendingIntent.getActivity(
                        context,
                        appWidgetId * 100 + 5,
                        appIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }
            }
        }

        private fun buildDateClickPendingIntent(
            context: Context,
            appWidgetId: Int,
            action: DateClickAction
        ): PendingIntent? {
            return when (action) {
                DateClickAction.OPEN_CALENDAR -> buildCalendarPendingIntent(context, appWidgetId)
                DateClickAction.OPEN_ALARM -> buildAlarmPendingIntent(context, appWidgetId)
                DateClickAction.OPEN_CONFIG -> buildClockClickPendingIntent(context, appWidgetId, WidgetClickAction.OPEN_CONFIG)
                DateClickAction.DO_NOTHING -> null
            }
        }

        private fun buildClockClickPendingIntent(
            context: Context,
            appWidgetId: Int,
            action: WidgetClickAction
        ): PendingIntent {
            return when (action) {
                WidgetClickAction.OPEN_ALARM -> buildAlarmPendingIntent(context, appWidgetId)
                WidgetClickAction.OPEN_CALENDAR -> buildCalendarPendingIntent(context, appWidgetId)
                WidgetClickAction.OPEN_CONFIG -> {
                    val intent = Intent(context, WidgetConfigActivity::class.java).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    PendingIntent.getActivity(
                        context,
                        appWidgetId * 100 + 6,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }
            }
        }
    }
}
