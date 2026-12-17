package com.chronocraft.clockwidget.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.chronocraft.clockwidget.R
import com.chronocraft.clockwidget.model.ClockFontStyle
import com.chronocraft.clockwidget.model.ClockStyle
import com.chronocraft.clockwidget.model.ClockWidgetConfig
import com.chronocraft.clockwidget.model.ResolvedPalette
import com.chronocraft.clockwidget.model.withAlphaFraction
import com.chronocraft.clockwidget.weather.WeatherData
import com.chronocraft.clockwidget.weather.WeatherStore
import com.chronocraft.clockwidget.widget.AlarmHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class AnalogClockBitmaps(
    val dial: Bitmap,
    val hourHand: Bitmap,
    val minuteHand: Bitmap,
    val secondHand: Bitmap?
)

object ClockCanvasRenderer {

    private val ruLocale = Locale.forLanguageTag("ru-RU")
    private val fontCache = HashMap<ClockFontStyle, Typeface>()

    fun resolveTypeface(context: Context, fontStyle: ClockFontStyle): Typeface {
        fontCache[fontStyle]?.let { return it }
        val loaded = when (fontStyle) {
            ClockFontStyle.MODERN_SANS -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
            ClockFontStyle.BOLD_DISPLAY -> Typeface.create("sans-serif-black", Typeface.BOLD)
            ClockFontStyle.LIGHT_THIN -> Typeface.create("sans-serif-thin", Typeface.NORMAL)
            ClockFontStyle.CLASSIC_SERIF -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            ClockFontStyle.TECH_MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            ClockFontStyle.ORBITRON -> ResourcesCompat.getFont(context, R.font.font_orbitron)
            ClockFontStyle.BEBAS -> ResourcesCompat.getFont(context, R.font.font_bebas)
            ClockFontStyle.AUDIOWIDE -> ResourcesCompat.getFont(context, R.font.font_audiowide)
            ClockFontStyle.COMFORTAA -> ResourcesCompat.getFont(context, R.font.font_comfortaa)
            ClockFontStyle.CINZEL -> ResourcesCompat.getFont(context, R.font.font_cinzel)
            ClockFontStyle.OSWALD -> ResourcesCompat.getFont(context, R.font.font_oswald)
            ClockFontStyle.RIGHTEOUS -> ResourcesCompat.getFont(context, R.font.font_righteous)
            ClockFontStyle.RAJDHANI -> ResourcesCompat.getFont(context, R.font.font_rajdhani)
            ClockFontStyle.PIXEL -> ResourcesCompat.getFont(context, R.font.font_pixel)
            ClockFontStyle.RUSSO_ONE -> ResourcesCompat.getFont(context, R.font.font_russo_one)
            ClockFontStyle.JURA -> ResourcesCompat.getFont(context, R.font.font_jura)
            ClockFontStyle.POIRET_ONE -> ResourcesCompat.getFont(context, R.font.font_poiret_one)
            ClockFontStyle.LOBSTER -> ResourcesCompat.getFont(context, R.font.font_lobster)
            ClockFontStyle.CAVEAT -> ResourcesCompat.getFont(context, R.font.font_caveat)
            ClockFontStyle.KELLY_SLAB -> ResourcesCompat.getFont(context, R.font.font_kelly_slab)
            ClockFontStyle.RUBIK_MONO -> ResourcesCompat.getFont(context, R.font.font_rubik_mono)
            ClockFontStyle.UNBOUNDED -> ResourcesCompat.getFont(context, R.font.font_unbounded)
            ClockFontStyle.TEKTUR -> ResourcesCompat.getFont(context, R.font.font_tektur)
            ClockFontStyle.PACIFICO -> ResourcesCompat.getFont(context, R.font.font_pacifico)
        } ?: Typeface.DEFAULT_BOLD
        fontCache[fontStyle] = loaded
        return loaded
    }

    fun formatDateRussian(calendar: Calendar, uppercase: Boolean = true, full: Boolean = false): String {
        val pattern = if (full) "EEEE, d MMMM" else "EEE, d MMM"
        val raw = SimpleDateFormat(pattern, ruLocale).format(calendar.time).replace(".", "")
        return if (uppercase) raw.uppercase(ruLocale)
        else raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(ruLocale) else it.toString() }
    }

    fun renderFullBitmap(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        config: ClockWidgetConfig,
        calendar: Calendar = Calendar.getInstance(),
        weather: WeatherData? = WeatherStore.getCachedWeather(context),
        nextAlarm: String? = AlarmHelper.getNextAlarmLabel(context, config.alarmIcon)
    ): Bitmap {
        val w = widthPx.coerceAtLeast(160)
        val h = heightPx.coerceAtLeast(120)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawFullClock(canvas, w.toFloat(), h.toFloat(), config, calendar, context, weather, nextAlarm)
        return bmp
    }

    fun renderInfoPillBitmap(
        widthPx: Int,
        heightPx: Int,
        config: ClockWidgetConfig
    ): Bitmap {
        val w = widthPx.coerceAtLeast(80)
        val h = heightPx.coerceAtLeast(24)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        if (config.infoBgAlpha <= 0.01f) return bmp
        val canvas = Canvas(bmp)
        val radius = (config.infoCornerRadiusDp / 36f) * (h * 0.5f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.infoBgColor.withAlphaFraction(config.infoBgAlpha)
        }
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, paint)
        return bmp
    }

    private fun drawInfoBar(
        canvas: Canvas,
        context: Context,
        cx: Float,
        cy: Float,
        maxWidth: Float,
        paint: Paint,
        config: ClockWidgetConfig,
        cal: Calendar,
        weather: WeatherData?,
        alarm: String?,
        uppercase: Boolean = true,
        fullDate: Boolean = false,
        prefix: String = "",
        alignLeft: Boolean = false,
        leftX: Float = 0f,
        safeBottom: Float = Float.NaN
    ) {
        // Always apply the user's chosen info-bar font (date, weather, alarm)
        paint.typeface = resolveTypeface(context, config.infoFontStyle)

        val dateText = if (config.showDate) {
            val d = formatDateRussian(cal, uppercase = uppercase, full = fullDate && weather == null && alarm == null)
            if (prefix.isNotEmpty()) "$prefix$d" else d
        } else null

        val weatherText = weather?.let {
            val core = it.shortWidgetBadge
            if (config.showDate || alarm != null) core else "$core ${it.cityName}"
        }?.let { if (uppercase) it.uppercase(ruLocale) else it }

        val alarmRes = if (alarm != null && config.alarmIcon.isMono) MonoIconResolver.alarmDrawable(config.alarmIcon) else null
        val alarmText = alarm?.let {
            if (alarmRes != null) {
                val stripped = if (config.alarmIcon.glyph.isNotBlank()) it.removePrefix(config.alarmIcon.glyph).trim() else it
                stripped
            } else it
        }?.let { if (uppercase) it.uppercase(ruLocale) else it }

        val cityLabel = if (config.showLocation) {
            (weather?.cityName?.takeIf { it.isNotBlank() }
                ?: com.chronocraft.clockwidget.weather.WeatherStore.getSettings(context).cityName)
                .takeIf { it.isNotBlank() }
        } else null

        if (dateText == null && weatherText == null && alarmText == null) {
            // Even if date/weather/alarm are all hidden, still draw location if enabled
            if (cityLabel != null) {
                val locPaint = Paint(paint).apply {
                    if (config.locationTextColor != 0) color = config.locationTextColor
                    textSize = (paint.textSize * 0.82f * config.locationScale).coerceIn(8f, paint.textSize * 1.45f)
                    textAlign = if (alignLeft) Paint.Align.LEFT else Paint.Align.CENTER
                    alpha = if (config.locationTextColor != 0) 255 else 215
                }
                fitTextSize(locPaint, cityLabel, maxWidth * 0.88f, 7.5f)
                val locX = if (alignLeft) leftX else cx
                val locPillH = if (config.locationBgAlpha > 0.01f) locPaint.textSize * 1.48f else locPaint.textSize * 1.05f
                var locCenterY = cy
                if (!safeBottom.isNaN() && locCenterY + locPillH * 0.5f > safeBottom) {
                    locCenterY = safeBottom - locPillH * 0.5f
                }
                val locBase = locCenterY - (locPaint.descent() + locPaint.ascent()) / 2f
                if (config.locationBgAlpha > 0.01f) {
                    val tw = locPaint.measureText(cityLabel)
                    val padX = locPaint.textSize * 0.60f
                    val lLeft = if (alignLeft) locX - padX * 0.5f else locX - tw / 2f - padX
                    val bgRect = RectF(lLeft, locCenterY - locPillH / 2f, lLeft + tw + padX * 2f, locCenterY + locPillH / 2f)
                    canvas.drawRoundRect(bgRect, locPillH / 2f, locPillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = config.infoBgColor.withAlphaFraction(config.locationBgAlpha)
                    })
                }
                canvas.drawText(cityLabel, locX, locBase, locPaint)
            }
            return
        }

        val sep = " • "
        // Build segments: Pair(optionalIconResId, text)
        val segments = mutableListOf<Pair<Int?, String>>()
        if (dateText != null) segments.add(null to dateText)
        if (weatherText != null) segments.add(null to weatherText)
        if (alarmText != null) segments.add(alarmRes to alarmText)

        fun measureTotalWidth(p: Paint): Float {
            val iconSz = p.textSize * 1.08f
            val iconGap = p.textSize * 0.25f
            val sepW = p.measureText(sep)
            var total = 0f
            segments.forEachIndexed { idx, (iconRes, txt) ->
                if (idx > 0) total += sepW
                if (iconRes != null) total += iconSz + iconGap
                total += p.measureText(txt)
            }
            return total
        }

        // Slightly compact info bar when city label is also displayed so both sit comfortably inside the card
        if (cityLabel != null) {
            paint.textSize = (paint.textSize * 0.92f).coerceAtLeast(8f)
        }

        // Auto-fit to maxWidth
        val availTextW = maxWidth * 0.90f
        val curW = measureTotalWidth(paint)
        if (curW > availTextW && curW > 0f) {
            paint.textSize = (paint.textSize * (availTextW / curW)).coerceAtLeast(8f)
        }
        val finalW = measureTotalWidth(paint)
        val padH = paint.textSize * 0.78f
        val pillH = paint.textSize * (if (cityLabel != null) 1.50f else 1.72f)
        val pillW = (finalW + padH * 2f).coerceAtMost(maxWidth)

        // Pre-calculate optional city label dimensions so we can center and clamp the combined stack inside the card
        var locPaint: Paint? = null
        var locBlockH = 0f
        var locGap = 0f
        if (cityLabel != null) {
            val lp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                typeface = paint.typeface
                color = if (config.locationTextColor != 0) config.locationTextColor else paint.color
                alpha = if (config.locationTextColor != 0) 255 else 205
                textSize = (paint.textSize * 0.78f * config.locationScale).coerceIn(7.5f, paint.textSize * 1.35f)
                textAlign = if (alignLeft) Paint.Align.LEFT else Paint.Align.CENTER
            }
            fitTextSize(lp, cityLabel, maxWidth * 0.88f, 7.5f)
            locPaint = lp
            locBlockH = if (config.locationBgAlpha > 0.01f) lp.textSize * 1.45f else lp.textSize * 1.05f
            locGap = if (config.infoBgAlpha > 0.01f || config.locationBgAlpha > 0.01f) lp.textSize * 0.40f else lp.textSize * 0.30f
        }

        // Effective visual bottom of info row (tighter when no pill background is drawn)
        val infoHalfH = if (config.infoBgAlpha > 0.01f) pillH * 0.5f else paint.textSize * 0.56f
        var infoCy = if (cityLabel != null) {
            cy - (locGap + locBlockH) * 0.38f
        } else {
            cy
        }
        val stackBottom = if (cityLabel != null) {
            infoCy + infoHalfH + locGap + locBlockH
        } else {
            infoCy + infoHalfH
        }
        if (!safeBottom.isNaN() && stackBottom > safeBottom) {
            infoCy -= (stackBottom - safeBottom)
        }

        val pillLeft = if (alignLeft) leftX - padH * 0.5f else cx - pillW / 2f
        val pillRect = RectF(pillLeft, infoCy - pillH / 2f, pillLeft + pillW, infoCy + pillH / 2f)

        if (config.infoBgAlpha > 0.01f) {
            val pillRadius = (config.infoCornerRadiusDp / 36f) * (pillH * 0.5f)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.infoBgColor.withAlphaFraction(config.infoBgAlpha)
            }
            canvas.drawRoundRect(pillRect, pillRadius, pillRadius, bgPaint)
        }

        val prevAlign = paint.textAlign
        paint.textAlign = Paint.Align.LEFT
        val iconSz = paint.textSize * 1.08f
        val iconGap = paint.textSize * 0.25f
        val sepW = paint.measureText(sep)
        val baseline = infoCy - (paint.descent() + paint.ascent()) / 2f

        var curX = if (alignLeft) leftX else cx - finalW / 2f
        segments.forEachIndexed { idx, (iconRes, txt) ->
            if (idx > 0) {
                canvas.drawText(sep, curX, baseline, paint)
                curX += sepW
            }
            if (iconRes != null) {
                MonoIconResolver.drawTintedIcon(
                    canvas = canvas,
                    context = context,
                    resId = iconRes,
                    left = curX,
                    top = infoCy - iconSz * 0.52f,
                    sizePx = iconSz,
                    tintColor = paint.color
                )
                curX += iconSz + iconGap
            }
            canvas.drawText(txt, curX, baseline, paint)
            curX += paint.measureText(txt)
        }
        paint.textAlign = prevAlign

        // Optional customizable Location (city) line cleanly seated inside the card beneath the info bar
        if (cityLabel != null && locPaint != null) {
            val locX = if (alignLeft) leftX else cx
            val locCenterY = infoCy + infoHalfH + locGap + locBlockH * 0.5f
            val locY = locCenterY - (locPaint.descent() + locPaint.ascent()) / 2f
            if (config.locationBgAlpha > 0.01f) {
                val tw = locPaint.measureText(cityLabel)
                val padX = locPaint.textSize * 0.60f
                val lLeft = if (alignLeft) locX - padX * 0.5f else locX - tw / 2f - padX
                val bgRect = RectF(lLeft, locCenterY - locBlockH / 2f, lLeft + tw + padX * 2f, locCenterY + locBlockH / 2f)
                canvas.drawRoundRect(bgRect, locBlockH / 2f, locBlockH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = config.infoBgColor.withAlphaFraction(config.locationBgAlpha)
                })
            }
            canvas.drawText(cityLabel, locX, locY, locPaint)
        }
    }

    fun renderBackdropBitmap(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        config: ClockWidgetConfig
    ): Bitmap {
        val w = widthPx.coerceAtLeast(160)
        val h = heightPx.coerceAtLeast(120)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val palette = config.resolvePalette(context)
        drawStyleBackdrop(
            canvas = canvas,
            w = w.toFloat(),
            h = h.toFloat(),
            config = config,
            palette = palette,
            includeFlipTiles = config.style == ClockStyle.FLIP_CLOCK
        )
        return bmp
    }

    fun drawFullClock(
        canvas: Canvas,
        width: Float,
        height: Float,
        config: ClockWidgetConfig,
        calendar: Calendar,
        context: Context,
        weather: WeatherData? = WeatherStore.getCachedWeather(context),
        nextAlarm: String? = AlarmHelper.getNextAlarmLabel(context, config.alarmIcon)
    ) {
        val palette = config.resolvePalette(context)
        val effectiveWeather = if (config.showWeather) weather else null
        val effectiveAlarm = if (config.showNextAlarm) nextAlarm else null

        val isDedicatedWeekly = config.style == ClockStyle.WEATHER_WEEK_GLASS ||
            config.style == ClockStyle.WEATHER_WEEK_AURORA ||
            config.style == ClockStyle.WEATHER_WEEK_MINIMAL ||
            config.style == ClockStyle.WEATHER_WEEK_DASHBOARD

        if (isDedicatedWeekly) {
            drawWeeklyWeatherStyleFull(
                canvas, width, height, config, palette, calendar, context,
                weather ?: effectiveWeather, effectiveAlarm
            )
            drawActiveAlertBadge(canvas, width, height, weather, context, config)
            return
        }

        val appendWeeklyStrip = config.showWeeklyWeather
        val clockHeight = if (appendWeeklyStrip) height * 0.65f else height

        canvas.save()
        if (appendWeeklyStrip) {
            canvas.clipRect(0f, 0f, width, clockHeight)
        }
        drawStyleInternal(canvas, width, clockHeight, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
        // Draw compact city label cleanly inside the card bottom for specialty styles that do not use drawInfoBar()
        val usesCustomLocationFooter = config.style == ClockStyle.CASIO_VINTAGE ||
            config.style == ClockStyle.ORBIT_ARC ||
            config.style == ClockStyle.STACKED_POSTER
        if (config.showLocation && usesCustomLocationFooter) {
            val city = (weather ?: effectiveWeather)?.cityName?.takeIf { it.isNotBlank() }
                ?: WeatherStore.getSettings(context).cityName
            if (city.isNotBlank()) {
                val locPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                    typeface = resolveTypeface(context, config.infoFontStyle)
                    color = if (config.locationTextColor != 0) config.locationTextColor else palette.textColor
                    alpha = if (config.locationTextColor != 0) 255 else 210
                    textSize = (min(width, clockHeight) * 0.074f * config.locationScale).coerceIn(8.5f, clockHeight * 0.13f)
                    textAlign = Paint.Align.CENTER
                }
                fitTextSize(locPaint, city, width * 0.84f, 7.5f)
                val locCenterY = clockHeight * 0.895f
                val locY = locCenterY - (locPaint.descent() + locPaint.ascent()) / 2f
                if (config.locationBgAlpha > 0.01f) {
                    val tw = locPaint.measureText(city)
                    val padX = locPaint.textSize * 0.60f
                    val pillH2 = locPaint.textSize * 1.45f
                    val bgRect = RectF(width * 0.5f - tw / 2f - padX, locCenterY - pillH2 / 2f, width * 0.5f + tw / 2f + padX, locCenterY + pillH2 / 2f)
                    canvas.drawRoundRect(bgRect, pillH2 / 2f, pillH2 / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = config.infoBgColor.withAlphaFraction(config.locationBgAlpha)
                    })
                }
                canvas.drawText(city, width * 0.5f, locY, locPaint)
            }
        }
        canvas.restore()

        if (appendWeeklyStrip) {
            val cardPad = min(width, clockHeight) * 0.03f
            val stripRect = RectF(
                cardPad,
                clockHeight + height * 0.012f,
                width - cardPad,
                height - cardPad
            )
            drawWeeklyForecastStrip(
                canvas = canvas,
                rect = stripRect,
                config = config,
                palette = palette,
                calendar = calendar,
                context = context,
                weather = weather,
                drawCardBg = true
            )
        }
        drawActiveAlertBadge(canvas, width, height, weather, context, config)
    }

    private fun drawActiveAlertBadge(
        canvas: Canvas,
        w: Float,
        h: Float,
        weather: WeatherData?,
        context: Context,
        config: ClockWidgetConfig
    ) {
        val alert = weather?.threatAlert ?: weather?.weatherAlert
        val isWhitelist = alert == null && weather?.whitelistModeActive == true
        if (alert == null && !isWhitelist) return

        val badgeText = alert?.shortBadge ?: "🛡️ БЕЛЫЕ СПИСКИ"
        val bgColor = when {
            alert != null && alert.severity >= 3 -> 0xE6D91E36.toInt()
            alert != null -> 0xE6D97706.toInt()
            else -> 0xE60284C7.toInt()
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = resolveTypeface(context, config.infoFontStyle)
            color = Color.WHITE
            textSize = (min(w, h) * 0.085f).coerceIn(10f, 18f)
            textAlign = Paint.Align.CENTER
        }
        val tw = textPaint.measureText(badgeText)
        val padH = textPaint.textSize * 0.65f
        val pillH = textPaint.textSize * 1.65f
        val pillW = (tw + padH * 2f).coerceAtMost(w * 0.52f)
        val right = w * 0.95f
        val top = h * 0.055f
        val pillRect = RectF(right - pillW, top, right, top + pillH)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, bgPaint)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
            color = 0x99FFFFFF.toInt()
        }
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, strokePaint)

        val fm = textPaint.fontMetrics
        val textY = pillRect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(badgeText, pillRect.centerX(), textY, textPaint)
    }

    private fun drawStyleInternal(
        canvas: Canvas,
        width: Float,
        height: Float,
        config: ClockWidgetConfig,
        palette: ResolvedPalette,
        calendar: Calendar,
        context: Context,
        effectiveWeather: WeatherData?,
        effectiveAlarm: String?
    ) {
        when (config.style) {
            ClockStyle.MATERIAL_YOU,
            ClockStyle.AURORA_HOLO,
            ClockStyle.LIQUID_GRADIENT,
            ClockStyle.IOS_DEPTH_CLEAN,
            ClockStyle.PIXEL_BOLD_PILL,
            ClockStyle.MINIMAL_LINE,
            ClockStyle.AMOLED_PURE,
            ClockStyle.NEUMORPH_DARK,
            ClockStyle.NEUMORPH_LIGHT,
            ClockStyle.BRUTALIST_CARD -> drawMaterialYouFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.FLIP_CLOCK -> drawFlipClockFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.NEON_CYBERPUNK -> drawNeonCyberpunkFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.GLASSMORPHISM -> drawGlassmorphismFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.NIXIE_TUBE -> drawNixieTubeFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.SEVEN_SEGMENT,
            ClockStyle.LED_RED_ALARM -> drawSevenSegmentFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.CASIO_VINTAGE -> drawCasioVintageFull(canvas, width, height, config, palette, calendar, effectiveWeather, effectiveAlarm)
            ClockStyle.DOT_MATRIX -> drawDotMatrixFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.NOTHING_GLASS -> drawNothingGlassFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.CYBER_GLITCH -> drawCyberGlitchFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.MATRIX_RAIN -> drawMatrixRainFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.VAPOR_CHROME -> drawVaporChromeFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.SPORT_DASHBOARD -> drawSportDashboardFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.OUTLINE_HOLLOW -> drawOutlineHollowFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.TERMINAL_HACKER -> drawTerminalHackerFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.SYNTHWAVE -> drawSynthwaveFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.ORBIT_ARC -> drawOrbitArcFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.ANALOG_SWISS,
            ClockStyle.ANALOG_CHRONOGRAPH,
            ClockStyle.ANALOG_BAUHAUS,
            ClockStyle.ANALOG_MINIMAL_LUX,
            ClockStyle.ANALOG_SCALLOP,
            ClockStyle.ANALOG_NEON_SKELETON -> drawAnalogFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.SPLIT_DUOTONE -> drawSplitDuotoneFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.STACKED_POSTER -> drawStackedPosterFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.EDITORIAL_SERIF -> drawEditorialSerifFull(canvas, width, height, config, palette, calendar, context, effectiveWeather, effectiveAlarm)
            ClockStyle.WEATHER_WEEK_GLASS,
            ClockStyle.WEATHER_WEEK_AURORA,
            ClockStyle.WEATHER_WEEK_MINIMAL,
            ClockStyle.WEATHER_WEEK_DASHBOARD -> Unit
        }
    }

    private fun resolveWeeklyForecast(
        weather: WeatherData?,
        cal: Calendar
    ): List<com.chronocraft.clockwidget.weather.DailyForecast> {
        val real = weather?.dailyForecast
        if (!real.isNullOrEmpty()) return real.take(7)
        val baseTemp = weather?.tempC ?: 0
        val baseCond = weather?.conditionCode ?: "partly-cloudy"
        val dayFmt = SimpleDateFormat("EEE", ruLocale)
        val sampleConds = listOf(baseCond, "partly-cloudy", "clear", "cloudy", "light-rain", "partly-cloudy", "clear")
        val deltas = listOf(0, 1, 2, 0, -1, 1, 2)
        return List(7) { idx ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, idx) }
            val lbl = dayFmt.format(c.time).replace(".", "").uppercase(ruLocale)
            val hi = baseTemp + deltas[idx]
            val lo = hi - 5
            com.chronocraft.clockwidget.weather.DailyForecast(lbl, sampleConds[idx], hi, lo)
        }
    }

    private fun drawWeeklyForecastStrip(
        canvas: Canvas,
        rect: RectF,
        config: ClockWidgetConfig,
        palette: ResolvedPalette,
        calendar: Calendar,
        context: Context,
        weather: WeatherData?,
        drawCardBg: Boolean
    ) {
        val days = resolveWeeklyForecast(weather, calendar)
        if (days.isEmpty()) return

        if (drawCardBg && config.weeklyBgAlpha > 0.01f) {
            val bgAlpha = config.weeklyBgAlpha.coerceIn(0.05f, 1f)
            val r = (config.weeklyCornerRadiusDp / 36f) * (rect.height() * 0.45f)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.weeklyBgColor.withAlphaFraction(bgAlpha)
            }
            canvas.drawRoundRect(rect, r, r, bgPaint)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
                color = palette.accentColor.withAlphaFraction(0.22f)
            }
            canvas.drawRoundRect(rect, r, r, strokePaint)
        }

        val infoTf = resolveTypeface(context, config.infoFontStyle)
        val colW = rect.width() / days.size
        val h = rect.height()
        val textCol = if (config.weeklyTextColor != 0) {
            config.weeklyTextColor
        } else if (drawCardBg && config.weeklyBgAlpha > 0.25f) {
            val bgLum = (Color.red(config.weeklyBgColor) * 0.299f + Color.green(config.weeklyBgColor) * 0.587f + Color.blue(config.weeklyBgColor) * 0.114f) / 255f
            val txtLum = (Color.red(palette.textColor) * 0.299f + Color.green(palette.textColor) * 0.587f + Color.blue(palette.textColor) * 0.114f) / 255f
            when {
                bgLum < 0.45f && txtLum < 0.45f -> Color.WHITE
                bgLum > 0.60f && txtLum > 0.60f -> 0xFF14161D.toInt()
                else -> palette.textColor
            }
        } else {
            palette.textColor
        }
        val accentCol = palette.accentColor
        val showMinTemp = h >= 58f

        // Crisp proportional text sizes with subpixel rendering
        val daySize = min(h * (if (showMinTemp) 0.165f else 0.22f), colW * 0.28f).coerceAtLeast(8.5f)
        val iconSize = min(h * (if (showMinTemp) 0.24f else 0.32f), colW * 0.38f).coerceAtLeast(10.5f)
        val maxSize = min(h * (if (showMinTemp) 0.185f else 0.24f), colW * 0.29f).coerceAtLeast(9f)
        val minSize = min(h * 0.145f, colW * 0.23f).coerceAtLeast(8f)

        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = infoTf
            textAlign = Paint.Align.CENTER
            textSize = daySize
        }
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = iconSize
        }
        val maxPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = infoTf
            textAlign = Paint.Align.CENTER
            textSize = maxSize
            color = textCol
        }
        val minPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = infoTf
            textAlign = Paint.Align.CENTER
            textSize = minSize
            color = textCol.withAlphaFraction(0.68f)
        }

        val cellPadX = colW * 0.08f
        val cellPadY = h * 0.06f
        val cellCorner = (config.weeklyCornerRadiusDp / 36f) * min(colW * 0.46f, h * 0.40f)

        days.forEachIndexed { idx, day ->
            val cx = rect.left + colW * (idx + 0.5f)
            val cellRect = RectF(
                rect.left + colW * idx + cellPadX,
                rect.top + cellPadY,
                rect.left + colW * (idx + 1) - cellPadX,
                rect.bottom - cellPadY
            )
            // Avoid double-layering background alpha when outer card is already drawn; highlight today cleanly
            if (config.weeklyBgAlpha > 0.01f) {
                if (!drawCardBg) {
                    val cellBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (idx == 0) {
                            blendColors(config.weeklyBgColor, accentCol, 0.28f)
                                .withAlphaFraction((config.weeklyBgAlpha + 0.14f).coerceIn(0f, 1f))
                        } else {
                            config.weeklyBgColor.withAlphaFraction(config.weeklyBgAlpha)
                        }
                    }
                    canvas.drawRoundRect(cellRect, cellCorner, cellCorner, cellBgPaint)
                } else if (idx == 0) {
                    val todayBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentCol.withAlphaFraction(0.18f)
                    }
                    canvas.drawRoundRect(cellRect, cellCorner, cellCorner, todayBgPaint)
                }
                if (idx == 0) {
                    val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.4f
                        color = accentCol.withAlphaFraction(0.48f)
                    }
                    canvas.drawRoundRect(cellRect, cellCorner, cellCorner, borderP)
                }
            }

            val innerH = cellRect.height()
            dayPaint.color = if (idx == 0) accentCol else textCol.withAlphaFraction(0.80f)
            val dayCy = cellRect.top + innerH * (if (showMinTemp) 0.17f else 0.22f)
            canvas.drawText(day.dayLabel, cx, dayCy - (dayPaint.ascent() + dayPaint.descent()) / 2f, dayPaint)

            val iconCy = cellRect.top + innerH * (if (showMinTemp) 0.44f else 0.52f)
            canvas.drawText(day.symbol, cx, iconCy - (iconPaint.ascent() + iconPaint.descent()) / 2f, iconPaint)

            val maxCy = cellRect.top + innerH * (if (showMinTemp) 0.69f else 0.82f)
            canvas.drawText(day.maxFormatted, cx, maxCy - (maxPaint.ascent() + maxPaint.descent()) / 2f, maxPaint)

            if (showMinTemp) {
                val minCy = cellRect.top + innerH * 0.87f
                canvas.drawText(day.minFormatted, cx, minCy - (minPaint.ascent() + minPaint.descent()) / 2f, minPaint)
            }
        }
    }

    private fun drawWeeklyWeatherStyleFull(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: ClockWidgetConfig,
        palette: ResolvedPalette,
        cal: Calendar,
        context: Context,
        weather: WeatherData?,
        alarm: String?
    ) {
        val rect = RectF(w * 0.02f, h * 0.03f, w * 0.98f, h * 0.97f)
        // Sleek balanced corner radius even on tall 4x3 / 4x4 widgets
        val radius = (config.cornerRadiusDp / 40f) * min(w, h) * 0.16f

        when (config.style) {
            ClockStyle.WEATHER_WEEK_AURORA -> {
                if (config.backgroundAlpha > 0.02f) {
                    val grad = LinearGradient(
                        rect.left, rect.top, rect.right, rect.bottom,
                        intArrayOf(
                            0xFFF4FBE8.toInt().withAlphaFraction(config.backgroundAlpha),
                            palette.backgroundColor.withAlphaFraction(config.backgroundAlpha),
                            0xFFA8F5D4.toInt().withAlphaFraction(config.backgroundAlpha)
                        ),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad })
                }
            }
            ClockStyle.WEATHER_WEEK_GLASS -> {
                if (config.backgroundAlpha > 0.02f) {
                    val grad = LinearGradient(
                        rect.left, rect.top, rect.right, rect.bottom,
                        palette.backgroundColor.withAlphaFraction(config.backgroundAlpha),
                        0xFF1F2B47.toInt().withAlphaFraction(config.backgroundAlpha),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad })
                    canvas.drawRoundRect(
                        rect, radius, radius,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 2f
                            color = 0x44FFFFFF
                        }
                    )
                }
            }
            ClockStyle.WEATHER_WEEK_DASHBOARD -> {
                if (config.backgroundAlpha > 0.02f) {
                    canvas.drawRoundRect(
                        rect, radius, radius,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                        }
                    )
                    canvas.drawRoundRect(
                        rect, radius, radius,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 2f
                            color = palette.accentColor.withAlphaFraction(0.55f)
                        }
                    )
                }
            }
            else -> {
                if (config.backgroundAlpha > 0.02f) {
                    canvas.drawRoundRect(
                        rect, radius, radius,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                        }
                    )
                }
            }
        }

        val padX = w * 0.065f
        val topH = h * 0.56f
        val timeText = SimpleDateFormat(if (config.use24Hour) "HH:mm" else "hh:mm a", ruLocale).format(cal.time)
        val clockTf = resolveTypeface(context, config.fontStyle)
        val infoTf = resolveTypeface(context, config.infoFontStyle)

        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = clockTf
            color = palette.textColor
            textSize = (min(topH * 0.62f, w * 0.21f) * config.scale * fontScaleFactor(config.fontStyle)).coerceAtLeast(18f)
            textAlign = Paint.Align.LEFT
            if (config.style == ClockStyle.WEATHER_WEEK_MINIMAL) {
                setShadowLayer(8f, 0f, 3f, 0x88000000.toInt())
            }
        }
        fitTextSize(timePaint, timeText, w * 0.52f, 16f)
        canvas.drawText(timeText, padX, rect.top + topH * 0.58f, timePaint)

        if (weather != null) {
            val curTempPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = infoTf
                color = palette.textColor
                textAlign = Paint.Align.RIGHT
                textSize = (topH * 0.34f).coerceIn(14f, 36f)
            }
            val rightX = w - padX
            canvas.drawText("${weather.symbol} ${weather.tempFormatted}", rightX, rect.top + topH * 0.44f, curTempPaint)

            val cityPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = infoTf
                color = palette.accentColor
                textAlign = Paint.Align.RIGHT
                textSize = (topH * 0.16f).coerceIn(9.5f, 17f)
            }
            val subLine = if (config.style == ClockStyle.WEATHER_WEEK_DASHBOARD) {
                "${weather.cityName} • ${weather.humidityPercent}% • ${String.format(Locale.US, "%.0f", weather.windSpeedMs)} м/с"
            } else {
                "${weather.cityName} • ${weather.conditionTextRu}"
            }
            fitTextSize(cityPaint, subLine, w * 0.42f, 8.5f)
            canvas.drawText(subLine, rightX, rect.top + topH * 0.68f, cityPaint)
        }

        val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = infoTf
            color = palette.accentColor
            textSize = (topH * 0.17f * config.scale).coerceIn(9.5f, 18f)
        }
        drawInfoBar(
            canvas = canvas,
            context = context,
            cx = w * 0.5f,
            cy = rect.top + topH * 0.84f,
            maxWidth = w * 0.88f,
            paint = infoPaint,
            config = config.copy(showWeather = false, showLocation = false),
            cal = cal,
            weather = null,
            alarm = alarm,
            uppercase = false,
            alignLeft = true,
            leftX = padX
        )

        val divY = rect.top + topH + h * 0.015f
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentColor.withAlphaFraction(0.24f)
            strokeWidth = 1.4f
        }
        canvas.drawLine(padX, divY, w - padX, divY, divPaint)

        val stripRect = RectF(
            rect.left + w * 0.035f,
            divY + h * 0.025f,
            rect.right - w * 0.035f,
            rect.bottom - h * 0.045f
        )
        drawWeeklyForecastStrip(
            canvas = canvas,
            rect = stripRect,
            config = config,
            palette = palette,
            calendar = cal,
            context = context,
            weather = weather,
            drawCardBg = config.style == ClockStyle.WEATHER_WEEK_MINIMAL
        )
    }

    private fun fitTextSize(paint: Paint, text: String, maxWidth: Float, minSize: Float = 8f) {
        if (maxWidth <= 0f || text.isEmpty()) return
        val measured = paint.measureText(text)
        if (measured > maxWidth) {
            paint.textSize = (paint.textSize * (maxWidth / measured)).coerceAtLeast(minSize)
        }
    }

    private fun composeSubtitleLine(
        cal: Calendar,
        showDate: Boolean,
        weather: WeatherData?,
        alarm: String? = null,
        uppercase: Boolean = true,
        fullDate: Boolean = false,
        prefix: String = ""
    ): String? {
        val datePart = if (showDate) formatDateRussian(cal, uppercase = uppercase, full = fullDate && weather == null && alarm == null) else null
        val weatherPart = weather?.let {
            if (showDate || alarm != null) it.shortWidgetBadge else "${it.shortWidgetBadge} ${it.cityName}"
        }
        val combined = listOfNotNull(datePart, weatherPart, alarm).joinToString(" • ")
        if (combined.isBlank()) return null
        val cased = if (uppercase) combined.uppercase(ruLocale) else combined
        return if (prefix.isNotEmpty()) "$prefix$cased" else cased
    }

    // -------------------------------------------------------------------------
    // Shared Backdrop Drawing (used by both Live Preview and Native RemoteViews)
    // -------------------------------------------------------------------------

    fun drawStyleBackdrop(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: ClockWidgetConfig,
        palette: ResolvedPalette,
        includeFlipTiles: Boolean = true
    ) {
        val pad = min(w, h) * 0.03f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val radius = (config.cornerRadiusDp / 40f) * (min(w, h) * 0.38f)

        when (config.style) {
            ClockStyle.AURORA_HOLO -> {
                if (config.backgroundAlpha > 0.01f) {
                    val holoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            rect.left, rect.top, rect.right, rect.bottom,
                            intArrayOf(
                                0xFFF6F8FF.toInt().withAlphaFraction(config.backgroundAlpha),
                                0xFFDCE8FF.toInt().withAlphaFraction(config.backgroundAlpha),
                                palette.backgroundColor.withAlphaFraction(config.backgroundAlpha),
                                0xFFB3F2FF.toInt().withAlphaFraction(config.backgroundAlpha)
                            ),
                            floatArrayOf(0f, 0.35f, 0.72f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRoundRect(rect, radius, radius, holoPaint)
                    val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 2f
                        color = Color.WHITE.withAlphaFraction(0.75f * config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, radius, radius, rim)
                }
            }

            ClockStyle.IOS_DEPTH_CLEAN -> {
                if (config.backgroundAlpha > 0.02f) {
                    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, radius, radius, bg)
                }
            }

            ClockStyle.PIXEL_BOLD_PILL -> {
                if (config.backgroundAlpha > 0.01f) {
                    val pillR = min(rect.width(), rect.height()) * 0.48f
                    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, pillR, pillR, bg)
                    val barW = rect.width() * 0.24f
                    val barH = (min(w, h) * 0.026f).coerceAtLeast(3.5f)
                    val barRect = RectF(w * 0.5f - barW / 2f, rect.top + barH * 2.2f, w * 0.5f + barW / 2f, rect.top + barH * 3.2f)
                    canvas.drawRoundRect(barRect, barH, barH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor })
                    val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.8f
                        color = palette.accentColor.withAlphaFraction(0.32f * config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, pillR, pillR, rim)
                }
            }

            ClockStyle.MINIMAL_LINE -> {
                if (config.backgroundAlpha > 0.01f) {
                    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, radius, radius, bg)
                }
                val lineY = rect.top + rect.height() * (if (config.showLocation) 0.61f else 0.66f)
                val glowLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.accentColor.withAlphaFraction(0.55f)
                    strokeWidth = 5f
                    maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.NORMAL)
                }
                val crispLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.accentColor
                    strokeWidth = 2.2f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(rect.left + rect.width() * 0.14f, lineY, rect.right - rect.width() * 0.14f, lineY, glowLine)
                canvas.drawLine(rect.left + rect.width() * 0.14f, lineY, rect.right - rect.width() * 0.14f, lineY, crispLine)
            }

            ClockStyle.AMOLED_PURE -> {
                if (config.backgroundAlpha > 0.01f) {
                    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.BLACK.withAlphaFraction(config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, radius, radius, bg)
                }
                val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                    color = palette.accentColor.withAlphaFraction(0.75f)
                }
                canvas.drawRoundRect(rect, radius, radius, rim)
            }

            ClockStyle.NEUMORPH_DARK,
            ClockStyle.NEUMORPH_LIGHT -> {
                if (config.backgroundAlpha > 0.01f) {
                    val isLight = config.style == ClockStyle.NEUMORPH_LIGHT
                    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            rect.left, rect.top, rect.right, rect.bottom,
                            lighten(palette.backgroundColor, if (isLight) 0.18f else 0.08f).withAlphaFraction(config.backgroundAlpha),
                            darken(palette.backgroundColor, if (isLight) 0.08f else 0.24f).withAlphaFraction(config.backgroundAlpha),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRoundRect(rect, radius, radius, bg)
                    val bevel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 3f
                        shader = LinearGradient(
                            rect.left, rect.top, rect.right, rect.bottom,
                            Color.WHITE.withAlphaFraction(if (isLight) 0.85f else 0.18f),
                            Color.BLACK.withAlphaFraction(if (isLight) 0.14f else 0.55f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRoundRect(rect, radius, radius, bevel)
                }
            }

            ClockStyle.BRUTALIST_CARD -> {
                val off = (min(w, h) * 0.032f).coerceAtLeast(5f)
                val mainRect = RectF(pad, pad, w - pad - off, h - pad - off)
                val shadowRect = RectF(pad + off, pad + off, w - pad, h - pad)
                canvas.drawRoundRect(shadowRect, radius * 0.55f, radius * 0.55f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF0A0A0A.toInt().withAlphaFraction(config.backgroundAlpha)
                })
                canvas.drawRoundRect(mainRect, radius * 0.55f, radius * 0.55f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                })
                canvas.drawRoundRect(mainRect, radius * 0.55f, radius * 0.55f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (min(w, h) * 0.022f).coerceAtLeast(3.5f)
                    color = 0xFF0A0A0A.toInt()
                })
            }

            ClockStyle.LIQUID_GRADIENT -> {
                if (config.backgroundAlpha > 0.01f) {
                    val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
                    canvas.save()
                    canvas.clipPath(clip)
                    val base = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            rect.left, rect.top, rect.right, rect.bottom,
                            intArrayOf(
                                darken(palette.backgroundColor, 0.35f).withAlphaFraction(config.backgroundAlpha),
                                palette.backgroundColor.withAlphaFraction(config.backgroundAlpha),
                                blendColors(palette.backgroundColor, palette.accentColor, 0.45f).withAlphaFraction(config.backgroundAlpha)
                            ),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(rect, base)
                    val blob1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            rect.right - rect.width() * 0.14f, rect.top + rect.height() * 0.18f,
                            min(w, h) * 0.72f,
                            palette.accentColor.withAlphaFraction(0.68f * config.backgroundAlpha),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(rect.right - rect.width() * 0.14f, rect.top + rect.height() * 0.18f, min(w, h) * 0.72f, blob1)
                    val blob2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            rect.left + rect.width() * 0.22f, rect.bottom - rect.height() * 0.15f,
                            min(w, h) * 0.65f,
                            0xFF7BE3FF.toInt().withAlphaFraction(0.45f * config.backgroundAlpha),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(rect.left + rect.width() * 0.22f, rect.bottom - rect.height() * 0.15f, min(w, h) * 0.65f, blob2)
                    canvas.restore()

                    val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 2f
                        color = Color.WHITE.withAlphaFraction(0.32f * config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, radius, radius, rim)
                }
            }

            ClockStyle.MATERIAL_YOU -> {
                if (config.backgroundAlpha > 0.01f) {
                    val topColor = blendColors(palette.backgroundColor, palette.accentColor, 0.14f)
                        .withAlphaFraction(config.backgroundAlpha)
                    val bottomColor = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(0f, rect.top, w, rect.bottom, topColor, bottomColor, Shader.TileMode.CLAMP)
                    }
                    canvas.drawRoundRect(rect, radius, radius, bgPaint)

                    // Subtle accent corner glow
                    val blobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            rect.right - rect.width() * 0.16f,
                            rect.top + rect.height() * 0.22f,
                            min(w, h) * 0.52f,
                            palette.accentColor.withAlphaFraction(0.22f * config.backgroundAlpha),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.save()
                    val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
                    canvas.clipPath(clipPath)
                    canvas.drawCircle(
                        rect.right - rect.width() * 0.16f,
                        rect.top + rect.height() * 0.22f,
                        min(w, h) * 0.52f,
                        blobPaint
                    )
                    canvas.restore()

                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = (min(w, h) * 0.01f).coerceAtLeast(1.5f)
                        color = palette.accentColor.withAlphaFraction(0.28f * config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, radius, radius, borderPaint)
                }
            }

            ClockStyle.FLIP_CLOCK -> {
                if (config.backgroundAlpha > 0.01f) {
                    val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = darken(palette.backgroundColor, 0.22f).withAlphaFraction(config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, radius, radius, outerPaint)
                    val outerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 2f
                        color = Color.WHITE.withAlphaFraction(0.10f * config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, radius, radius, outerStroke)
                }
                if (includeFlipTiles) {
                    drawFlipTileFrames(canvas, rect, config, palette)
                }
            }

            ClockStyle.NEON_CYBERPUNK -> {
                val inset = min(w, h) * 0.055f
                val card = RectF(inset, inset, w - inset, h - inset)
                if (config.backgroundAlpha > 0.01f) {
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            card.left, card.top, card.right, card.bottom,
                            palette.backgroundColor.withAlphaFraction(config.backgroundAlpha),
                            blendColors(palette.backgroundColor, palette.accentColor, 0.18f)
                                .withAlphaFraction(config.backgroundAlpha),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRoundRect(card, radius, radius, bgPaint)

                    // Subtle horizontal scanlines
                    canvas.save()
                    val clip = Path().apply { addRoundRect(card, radius, radius, Path.Direction.CW) }
                    canvas.clipPath(clip)
                    val scanPaint = Paint().apply {
                        color = palette.textColor.withAlphaFraction(0.05f)
                        strokeWidth = 1.5f
                    }
                    var y = card.top + 6f
                    val step = (h / 36f).coerceAtLeast(5f)
                    while (y < card.bottom) {
                        canvas.drawLine(card.left, y, card.right, y, scanPaint)
                        y += step
                    }
                    // Center radial cyber glow
                    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            w * 0.5f, h * 0.48f, min(w, h) * 0.65f,
                            palette.textColor.withAlphaFraction(0.18f),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(card, glowPaint)
                    canvas.restore()
                }

                // Neon outer aura border
                val glowStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (min(w, h) * 0.022f).coerceAtLeast(3f)
                    color = palette.textColor.withAlphaFraction(0.45f)
                    maskFilter = BlurMaskFilter((min(w, h) * 0.045f).coerceAtLeast(6f), BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawRoundRect(card, radius, radius, glowStroke)

                val crispStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (min(w, h) * 0.009f).coerceAtLeast(1.8f)
                    shader = LinearGradient(
                        card.left, card.top, card.right, card.bottom,
                        palette.textColor, palette.accentColor, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(card, radius, radius, crispStroke)

                // Cyber HUD L-brackets (inset safely inside Android 12+ launcher corner clipping)
                val bLen = min(w, h) * 0.11f
                val bOff = inset * 1.45f
                val bracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (min(w, h) * 0.015f).coerceAtLeast(2.5f)
                    strokeCap = Paint.Cap.ROUND
                    color = palette.accentColor
                }
                // Top-left
                canvas.drawLine(bOff, bOff + bLen, bOff, bOff, bracketPaint)
                canvas.drawLine(bOff, bOff, bOff + bLen, bOff, bracketPaint)
                // Bottom-right
                canvas.drawLine(w - bOff - bLen, h - bOff, w - bOff, h - bOff, bracketPaint)
                canvas.drawLine(w - bOff, h - bOff, w - bOff, h - bOff - bLen, bracketPaint)
            }

            ClockStyle.GLASSMORPHISM -> {
                if (config.backgroundAlpha > 0.01f) {
                    val glassTop = blendColors(palette.backgroundColor, Color.WHITE, 0.25f)
                        .withAlphaFraction((config.backgroundAlpha * 0.85f).coerceIn(0.08f, 0.88f))
                    val glassBottom = palette.backgroundColor
                        .withAlphaFraction((config.backgroundAlpha * 0.65f).coerceIn(0.05f, 0.82f))
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, glassTop, glassBottom, Shader.TileMode.CLAMP)
                    }
                    canvas.drawRoundRect(rect, radius, radius, bgPaint)

                    // Diagonal specular glass sheen
                    canvas.save()
                    val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
                    canvas.clipPath(clip)
                    val sheenPath = Path().apply {
                        moveTo(rect.left, rect.top)
                        lineTo(rect.left + rect.width() * 0.62f, rect.top)
                        lineTo(rect.left + rect.width() * 0.28f, rect.bottom)
                        lineTo(rect.left, rect.bottom)
                        close()
                    }
                    val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            rect.left, rect.top, rect.left + rect.width() * 0.55f, rect.bottom,
                            Color.WHITE.withAlphaFraction(0.18f),
                            Color.WHITE.withAlphaFraction(0.0f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawPath(sheenPath, sheenPaint)
                    canvas.restore()

                    // Frosted specular rim
                    val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = (min(w, h) * 0.012f).coerceAtLeast(2f)
                        shader = LinearGradient(
                            rect.left, rect.top, rect.right, rect.bottom,
                            Color.WHITE.withAlphaFraction(0.60f),
                            palette.accentColor.withAlphaFraction(0.25f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRoundRect(rect, radius, radius, rimPaint)
                }
            }

            ClockStyle.SYNTHWAVE -> {
                if (config.backgroundAlpha > 0.01f) {
                    val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
                    canvas.save()
                    canvas.clipPath(clip)

                    val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f, rect.top, 0f, rect.bottom,
                            intArrayOf(
                                darken(palette.backgroundColor, 0.25f).withAlphaFraction(config.backgroundAlpha),
                                palette.backgroundColor.withAlphaFraction(config.backgroundAlpha),
                                blendColors(palette.backgroundColor, palette.accentColor, 0.35f).withAlphaFraction(config.backgroundAlpha)
                            ),
                            floatArrayOf(0f, 0.58f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(rect, skyPaint)

                    // Retro glowing sun
                    val sunR = min(w, h) * 0.33f
                    val sunCx = w * 0.5f
                    val sunCy = rect.top + rect.height() * 0.56f
                    val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            sunCx, sunCy - sunR, sunCx, sunCy + sunR,
                            0xFFFFD166.toInt().withAlphaFraction(0.65f * config.backgroundAlpha),
                            palette.accentColor.withAlphaFraction(0.75f * config.backgroundAlpha),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(sunCx, sunCy, sunR, sunPaint)

                    // Sun horizontal retro slices
                    val slicePaint = Paint().apply {
                        color = palette.backgroundColor.withAlphaFraction(0.85f * config.backgroundAlpha)
                    }
                    for (i in 1..4) {
                        val sy = sunCy + sunR * (0.12f + i * 0.18f)
                        val sh = sunR * (0.045f + i * 0.015f)
                        canvas.drawRect(sunCx - sunR, sy, sunCx + sunR, sy + sh, slicePaint)
                    }

                    // Horizon & perspective grid
                    val horizonY = rect.top + rect.height() * 0.68f
                    val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFF00F5FF.toInt().withAlphaFraction(0.32f * config.backgroundAlpha)
                        strokeWidth = 1.5f
                    }
                    canvas.drawLine(rect.left, horizonY, rect.right, horizonY, gridPaint)
                    for (i in 1..4) {
                        val t = (i / 4f) * (i / 4f)
                        val gy = horizonY + (rect.bottom - horizonY) * t
                        canvas.drawLine(rect.left, gy, rect.right, gy, gridPaint)
                    }
                    for (i in -4..4) {
                        val topX = w * 0.5f + i * (rect.width() * 0.07f)
                        val botX = w * 0.5f + i * (rect.width() * 0.24f)
                        canvas.drawLine(topX, horizonY, botX, rect.bottom, gridPaint)
                    }
                    canvas.restore()

                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 2f
                        shader = LinearGradient(
                            rect.left, rect.top, rect.right, rect.bottom,
                            palette.accentColor.withAlphaFraction(0.7f),
                            0xFF00F5FF.toInt().withAlphaFraction(0.6f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRoundRect(rect, radius, radius, borderPaint)
                }
            }

            ClockStyle.STACKED_POSTER -> {
                if (config.backgroundAlpha > 0.01f) {
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, radius, radius, bgPaint)

                    // Left vertical editorial accent bar
                    val barW = (min(w, h) * 0.022f).coerceAtLeast(4f)
                    val barRect = RectF(
                        rect.left + rect.width() * 0.07f,
                        rect.top + rect.height() * 0.16f,
                        rect.left + rect.width() * 0.07f + barW,
                        rect.bottom - rect.height() * 0.16f
                    )
                    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.accentColor
                    }
                    canvas.drawRoundRect(barRect, barW, barW, barPaint)
                }
            }

            ClockStyle.EDITORIAL_SERIF -> {
                if (config.backgroundAlpha > 0.01f) {
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, radius, radius, bgPaint)
                    val outerFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.6f
                        color = palette.accentColor.withAlphaFraction(0.45f)
                    }
                    canvas.drawRoundRect(rect, radius, radius, outerFrame)
                    val innerInset = min(w, h) * 0.055f
                    val innerRect = RectF(
                        rect.left + innerInset,
                        rect.top + innerInset,
                        rect.right - innerInset,
                        rect.bottom - innerInset
                    )
                    val innerFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.0f
                        color = palette.accentColor.withAlphaFraction(0.24f)
                    }
                    canvas.drawRoundRect(innerRect, (radius - innerInset).coerceAtLeast(4f), (radius - innerInset).coerceAtLeast(4f), innerFrame)
                }
            }

            else -> {
                if (config.backgroundAlpha > 0.01f) {
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, radius, radius, bgPaint)
                    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.5f
                        color = palette.accentColor.withAlphaFraction(0.22f * config.backgroundAlpha)
                    }
                    canvas.drawRoundRect(rect, radius, radius, strokePaint)
                }
            }
        }
    }

    private fun drawFlipTileFrames(
        canvas: Canvas,
        outer: RectF,
        config: ClockWidgetConfig,
        palette: ResolvedPalette
    ): Pair<RectF, RectF> {
        val hMargin = outer.width() * 0.07f
        val topMargin = outer.height() * 0.11f
        val bottomMargin = if (config.showDate) outer.height() * 0.24f else outer.height() * 0.11f
        val gap = outer.width() * 0.055f
        val tileW = (outer.width() - hMargin * 2f - gap) / 2f
        val tileTop = outer.top + topMargin
        val tileBottom = outer.bottom - bottomMargin

        val leftTile = RectF(outer.left + hMargin, tileTop, outer.left + hMargin + tileW, tileBottom)
        val rightTile = RectF(leftTile.right + gap, tileTop, leftTile.right + gap + tileW, tileBottom)
        val tileRadius = min(tileW, leftTile.height()) * 0.14f

        listOf(leftTile, rightTile).forEach { tile ->
            // Drop shadow
            val shadowRect = RectF(tile.left, tile.top + 4f, tile.right, tile.bottom + 5f)
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK.withAlphaFraction(0.45f)
            }
            canvas.drawRoundRect(shadowRect, tileRadius, tileRadius, shadowPaint)

            // Top & bottom shaded flap body
            val topCol = lighten(palette.backgroundColor, 0.10f)
            val botCol = darken(palette.backgroundColor, 0.08f)
            val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    tile.left, tile.top, tile.left, tile.bottom,
                    intArrayOf(topCol, palette.backgroundColor, botCol),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(tile, tileRadius, tileRadius, tilePaint)

            // Crisp bezel rim
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
                color = Color.WHITE.withAlphaFraction(0.14f)
            }
            canvas.drawRoundRect(tile, tileRadius, tileRadius, rim)

            // Metallic side hinge pins
            val hingeW = tile.width() * 0.045f
            val hingeH = tile.height() * 0.14f
            val cy = tile.centerY()
            val hingePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.LTGRAY.withAlphaFraction(0.35f)
            }
            canvas.drawRoundRect(
                RectF(tile.left - hingeW * 0.25f, cy - hingeH / 2f, tile.left + hingeW, cy + hingeH / 2f),
                3f, 3f, hingePaint
            )
            canvas.drawRoundRect(
                RectF(tile.right - hingeW, cy - hingeH / 2f, tile.right + hingeW * 0.25f, cy + hingeH / 2f),
                3f, 3f, hingePaint
            )
        }

        return leftTile to rightTile
    }

    // -------------------------------------------------------------------------
    // Digital Full Drawers (used in Compose Live Preview)
    // -------------------------------------------------------------------------

    private fun drawMaterialYouFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        drawStyleBackdrop(canvas, w, h, config, palette)
        val timeText = formatTimeString(cal, config.use24Hour)
        val amPm = if (config.use24Hour) "" else formatAmPm(cal)
        val tf = resolveTypeface(context, config.fontStyle)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = false, fullDate = w > h * 1.65f)

        val baseSize = min(h * 0.48f, w * 0.25f) * config.scale * fontScaleFactor(config.fontStyle)
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
            textSize = baseSize
            typeface = tf
            textAlign = Paint.Align.CENTER
            if (config.style == ClockStyle.IOS_DEPTH_CLEAN) {
                setShadowLayer(14f, 0f, 4f, Color.BLACK.withAlphaFraction(0.55f))
            }
        }
        fitTextSize(timePaint, timeText, w * 0.84f, 18f)
        val cy = when {
            subtitle != null && config.showLocation -> h * 0.395f
            subtitle != null -> h * 0.43f
            config.showLocation -> h * 0.45f
            else -> h * 0.52f
        }
        val baseline = cy - (timePaint.descent() + timePaint.ascent()) / 2f
        canvas.drawText(timeText, w * 0.5f, baseline, timePaint)

        if (amPm.isNotEmpty()) {
            val amPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor
                textSize = baseSize * 0.28f
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            }
            val tw = timePaint.measureText(timeText)
            canvas.drawText(amPm, w * 0.5f + tw * 0.52f, baseline - baseSize * 0.36f, amPaint)
        }

        if (subtitle != null || config.showLocation) {
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor
                textSize = (min(w, h) * 0.105f * config.scale).coerceIn(11f, h * 0.14f)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            }
            drawInfoBar(canvas, context, w * 0.5f, h * 0.77f, w * 0.88f, datePaint, config, cal, weather, alarm, uppercase = false, fullDate = w > h * 1.65f, safeBottom = h * 0.915f)
        }
    }

    private fun drawFlipClockFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        val pad = min(w, h) * 0.03f
        val outer = RectF(pad, pad, w - pad, h - pad)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true)
        val effectiveCfg = config.copy(showDate = subtitle != null)
        drawStyleBackdrop(canvas, w, h, effectiveCfg, palette, includeFlipTiles = false)
        val (leftTile, rightTile) = drawFlipTileFrames(canvas, outer, effectiveCfg, palette)

        val (hh, mm) = extractHourMinute(cal, config.use24Hour)
        val digitSize = min(leftTile.height() * 0.68f, leftTile.width() * 0.62f) * config.scale * fontScaleFactor(config.fontStyle)
        val digitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
            textSize = digitSize
            typeface = resolveTypeface(context, config.fontStyle)
            textAlign = Paint.Align.CENTER
        }

        val leftBase = leftTile.centerY() - (digitPaint.descent() + digitPaint.ascent()) / 2f
        val rightBase = rightTile.centerY() - (digitPaint.descent() + digitPaint.ascent()) / 2f
        canvas.drawText(hh, leftTile.centerX(), leftBase, digitPaint)
        canvas.drawText(mm, rightTile.centerX(), rightBase, digitPaint)

        // Draw crisp split crease OVER the digits
        val creaseDark = Paint().apply {
            color = Color.BLACK.withAlphaFraction(0.75f)
            strokeWidth = (leftTile.height() * 0.022f).coerceAtLeast(2.2f)
        }
        val creaseLight = Paint().apply {
            color = Color.WHITE.withAlphaFraction(0.12f)
            strokeWidth = 1.2f
        }
        listOf(leftTile, rightTile).forEach { tile ->
            canvas.drawLine(tile.left + 2f, tile.centerY(), tile.right - 2f, tile.centerY(), creaseDark)
            canvas.drawLine(tile.left + 2f, tile.centerY() + creaseDark.strokeWidth * 0.7f, tile.right - 2f, tile.centerY() + creaseDark.strokeWidth * 0.7f, creaseLight)
        }

        // AM/PM indicator in top-left corner of hour tile
        if (!config.use24Hour) {
            val amPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor
                textSize = leftTile.height() * 0.14f
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            }
            canvas.drawText(formatAmPm(cal), leftTile.left + leftTile.width() * 0.09f, leftTile.top + leftTile.height() * 0.21f, amPaint)
        }

        // Center colon dots
        val dotR = (min(w, h) * 0.017f).coerceAtLeast(2.5f)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor }
        canvas.drawCircle(w * 0.5f, leftTile.centerY() - leftTile.height() * 0.14f, dotR, dotPaint)
        canvas.drawCircle(w * 0.5f, leftTile.centerY() + leftTile.height() * 0.14f, dotR, dotPaint)

        if (subtitle != null) {
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textColor.withAlphaFraction(0.86f)
                textSize = (outer.height() * 0.10f * config.scale).coerceIn(10f, outer.height() * 0.125f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                letterSpacing = 0.06f
            }
            drawInfoBar(canvas, context, w * 0.5f, (leftTile.bottom + outer.bottom) * 0.5f, outer.width() * 0.88f, datePaint, config, cal, weather, alarm, uppercase = true, safeBottom = outer.bottom - outer.height() * 0.055f)
        }
    }

    private fun drawNeonCyberpunkFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        drawStyleBackdrop(canvas, w, h, config, palette)
        val timeText = formatTimeString(cal, config.use24Hour)
        val baseSize = min(h * 0.44f, w * 0.23f) * config.scale * fontScaleFactor(config.fontStyle)
        val tf = resolveTypeface(context, config.fontStyle)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true, prefix = "// ")

        val cy = if (subtitle != null) h * 0.45f else h * 0.52f

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor.withAlphaFraction(0.75f)
            textSize = baseSize
            typeface = tf
            textAlign = Paint.Align.CENTER
            maskFilter = BlurMaskFilter((baseSize * 0.18f).coerceAtLeast(8f), BlurMaskFilter.Blur.NORMAL)
        }
        val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = blendColors(palette.textColor, Color.WHITE, 0.25f)
            textSize = baseSize
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        val baseline = cy - (mainPaint.descent() + mainPaint.ascent()) / 2f
        canvas.drawText(timeText, w * 0.5f, baseline, glowPaint)
        canvas.drawText(timeText, w * 0.5f, baseline, mainPaint)

        if (subtitle != null) {
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor
                textSize = (min(w, h) * 0.098f * config.scale).coerceIn(10f, h * 0.13f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                letterSpacing = 0.05f
            }
            drawInfoBar(canvas, context, w * 0.5f, h * 0.77f, w * 0.82f, datePaint, config, cal, weather, alarm, uppercase = true, prefix = "// ", safeBottom = h * 0.915f)
        }
    }

    private fun drawGlassmorphismFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        drawStyleBackdrop(canvas, w, h, config, palette)
        val timeText = formatTimeString(cal, config.use24Hour)
        val baseSize = min(h * 0.48f, w * 0.25f) * config.scale * fontScaleFactor(config.fontStyle)
        val tf = resolveTypeface(context, config.fontStyle)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = false, fullDate = w > h * 1.65f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
            textSize = baseSize
            typeface = tf
            textAlign = Paint.Align.CENTER
            setShadowLayer(12f, 0f, 4f, Color.BLACK.withAlphaFraction(0.32f))
        }
        val cy = if (subtitle != null) h * 0.44f else h * 0.52f
        val baseline = cy - (paint.descent() + paint.ascent()) / 2f
        canvas.drawText(timeText, w * 0.5f, baseline, paint)

        if (subtitle != null) {
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor.withAlphaFraction(0.92f)
                textSize = (min(w, h) * 0.102f * config.scale).coerceIn(10f, h * 0.135f)
                typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
                letterSpacing = 0.04f
            }
            drawInfoBar(canvas, context, w * 0.5f, h * 0.76f, w * 0.86f, datePaint, config, cal, weather, alarm, uppercase = false, fullDate = w > h * 1.65f, safeBottom = h * 0.915f)
        }
    }

    private fun drawSynthwaveFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        drawStyleBackdrop(canvas, w, h, config, palette)
        val timeText = formatTimeString(cal, config.use24Hour)
        val baseSize = min(h * 0.46f, w * 0.24f) * config.scale * fontScaleFactor(config.fontStyle)
        val tf = resolveTypeface(context, config.fontStyle)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true)
        val cy = if (subtitle != null) h * 0.44f else h * 0.52f

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentColor.withAlphaFraction(0.85f)
            textSize = baseSize
            typeface = tf
            textAlign = Paint.Align.CENTER
            textSkewX = -0.14f
            maskFilter = BlurMaskFilter((baseSize * 0.16f).coerceAtLeast(7f), BlurMaskFilter.Blur.NORMAL)
        }
        val chromePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = baseSize
            typeface = tf
            textAlign = Paint.Align.CENTER
            textSkewX = -0.14f
            shader = LinearGradient(
                0f, cy - baseSize * 0.45f, 0f, cy + baseSize * 0.45f,
                intArrayOf(Color.WHITE, palette.textColor, 0xFF00F5FF.toInt()),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val baseline = cy - (chromePaint.descent() + chromePaint.ascent()) / 2f
        canvas.drawText(timeText, w * 0.5f, baseline, shadowPaint)
        canvas.drawText(timeText, w * 0.5f, baseline, chromePaint)

        if (subtitle != null) {
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF00F5FF.toInt()
                textSize = (min(w, h) * 0.098f * config.scale).coerceIn(10f, h * 0.13f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                letterSpacing = 0.06f
                setShadowLayer(8f, 0f, 0f, palette.accentColor)
            }
            drawInfoBar(canvas, context, w * 0.5f, h * 0.80f, w * 0.86f, datePaint, config, cal, weather, alarm, uppercase = true, safeBottom = h * 0.915f)
        }
    }

    private fun drawStackedPosterFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        drawStyleBackdrop(canvas, w, h, config, palette)
        val (hh, mm) = extractHourMinute(cal, config.use24Hour)
        val tf = resolveTypeface(context, config.fontStyle)
        val digitSize = min(h * 0.44f, w * 0.34f) * config.scale * fontScaleFactor(config.fontStyle)

        val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
            textSize = digitSize
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        val minPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentColor
            textSize = digitSize
            typeface = tf
            textAlign = Paint.Align.CENTER
        }

        val hasSideBlock = (config.showDate || weather != null || alarm != null)
        val locShift = if (config.showLocation) 0.045f else 0f
        val cx = if (hasSideBlock && w > h * 1.15f) w * 0.38f else w * 0.52f
        val hBase = h * (0.34f - locShift) - (hourPaint.descent() + hourPaint.ascent()) / 2f
        val mBase = h * (0.69f - locShift * 1.3f) - (minPaint.descent() + minPaint.ascent()) / 2f
        canvas.drawText(hh, cx, hBase, hourPaint)
        canvas.drawText(mm, cx, mBase, minPaint)

        if (hasSideBlock) {
            val dayName = SimpleDateFormat("EEE", ruLocale).format(cal.time).replace(".", "").uppercase(ruLocale)
            val dayNum = SimpleDateFormat("dd", ruLocale).format(cal.time)
            val monthName = SimpleDateFormat("MMM", ruLocale).format(cal.time).replace(".", "").uppercase(ruLocale)

            if (w > h * 1.15f) {
                val rx = w * 0.76f
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor.withAlphaFraction(0.78f)
                    textSize = (h * 0.100f * config.scale).coerceIn(9.5f, h * 0.13f)
                    typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                    letterSpacing = 0.08f
                    textAlign = Paint.Align.CENTER
                }
                val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.accentColor
                    textSize = (h * 0.20f * config.scale).coerceIn(15f, h * 0.24f)
                    typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                if (config.showDate) {
                    canvas.drawText(dayName, rx, h * (0.24f - locShift * 0.7f), subPaint)
                    canvas.drawText(dayNum, rx, h * (0.44f - locShift * 0.9f), numPaint)
                    canvas.drawText(monthName, rx, h * (0.58f - locShift), subPaint)
                }
                val infoLines = listOfNotNull(weather?.shortWidgetBadge, alarm)
                infoLines.forEachIndexed { idx, txt ->
                    val wy = if (config.showDate) {
                        h * ((0.73f - locShift) + idx * (if (config.showLocation) 0.125f else 0.14f))
                    } else {
                        h * (0.44f + idx * 0.17f)
                    }
                    canvas.drawText(txt, rx, wy, subPaint.apply { color = palette.accentColor })
                }
            } else {
                val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true) ?: return
                val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor.withAlphaFraction(0.82f)
                    textSize = (min(w, h) * 0.085f * config.scale).coerceIn(9.5f, h * 0.115f)
                    typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                    letterSpacing = 0.08f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(subtitle, w * 0.52f, h * (if (config.showLocation) 0.80f else 0.91f), datePaint)
            }
        }
    }

    private fun drawEditorialSerifFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        drawStyleBackdrop(canvas, w, h, config, palette)
        val timeText = formatTimeString(cal, config.use24Hour)
        val baseSize = min(h * 0.44f, w * 0.23f) * config.scale * fontScaleFactor(config.fontStyle)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true, fullDate = w > h * 1.7f)

        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
            textSize = baseSize
            typeface = resolveTypeface(context, config.fontStyle)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.04f
        }
        val cy = if (subtitle != null) h * 0.42f else h * 0.52f
        val baseline = cy - (timePaint.descent() + timePaint.ascent()) / 2f
        canvas.drawText(timeText, w * 0.5f, baseline, timePaint)

        if (subtitle != null) {
            val lineY = h * 0.65f
            val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor.withAlphaFraction(0.65f)
                strokeWidth = 1.5f
            }
            canvas.drawLine(w * 0.26f, lineY, w * 0.74f, lineY, rulePaint)
            canvas.drawCircle(w * 0.5f, lineY, 3.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor })

            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor
                textSize = (min(w, h) * 0.09f * config.scale).coerceIn(10f, h * 0.115f)
                typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
                letterSpacing = 0.12f
            }
            drawInfoBar(canvas, context, w * 0.5f, h * 0.79f, w * 0.86f, datePaint, config, cal, weather, alarm, uppercase = true, fullDate = w > h * 1.7f, safeBottom = h * 0.915f)
        }
    }

    // -------------------------------------------------------------------------
    // Procedural Specialty Renderers (used in BOTH Preview AND AppWidget Bitmap)
    // -------------------------------------------------------------------------

    private fun drawNixieTubeFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        val pad = min(w, h) * 0.03f
        val outer = RectF(pad, pad, w - pad, h - pad)
        val radius = (config.cornerRadiusDp / 40f) * (min(w, h) * 0.34f)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true)

        // Dark chassis housing
        if (config.backgroundAlpha > 0.01f) {
            val chassisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    outer.left, outer.top, outer.left, outer.bottom,
                    lighten(palette.backgroundColor, 0.06f).withAlphaFraction(config.backgroundAlpha),
                    darken(palette.backgroundColor, 0.35f).withAlphaFraction(config.backgroundAlpha),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(outer, radius, radius, chassisPaint)
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = palette.textColor.withAlphaFraction(0.22f * config.backgroundAlpha)
            }
            canvas.drawRoundRect(outer, radius, radius, rim)
        }

        val (hh, mm) = extractHourMinute(cal, config.use24Hour)
        val digits = listOf(hh[0].toString(), hh[1].toString(), mm[0].toString(), mm[1].toString())

        val hMargin = outer.width() * 0.06f
        val topMargin = outer.height() * 0.11f
        val bottomMargin = if (subtitle != null) outer.height() * 0.24f else outer.height() * 0.12f
        val colonSpace = outer.width() * 0.07f
        val innerGap = outer.width() * 0.025f
        val tubeW = (outer.width() - hMargin * 2f - colonSpace - innerGap * 2f) / 4f
        val tubeTop = outer.top + topMargin
        val tubeBot = outer.bottom - bottomMargin
        val tubeH = tubeBot - tubeTop

        val tubePositions = listOf(
            outer.left + hMargin,
            outer.left + hMargin + tubeW + innerGap,
            outer.left + hMargin + tubeW * 2f + innerGap + colonSpace,
            outer.left + hMargin + tubeW * 3f + innerGap * 2f + colonSpace
        )

        digits.forEachIndexed { idx, ch ->
            val tx = tubePositions[idx]
            val tubeRect = RectF(tx, tubeTop, tx + tubeW, tubeBot)
            val domeR = tubeW * 0.46f

            // Glass tube dark interior
            val glassBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    tubeRect.left, tubeRect.top, tubeRect.right, tubeRect.bottom,
                    0xFF1F1612.toInt().withAlphaFraction(0.92f),
                    0xFF0A0706.toInt().withAlphaFraction(0.96f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(tubeRect, domeR, domeR, glassBg)

            // Warm cathode plasma aura inside tube
            val plasma = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    tubeRect.centerX(), tubeRect.centerY(), tubeH * 0.52f,
                    intArrayOf(
                        palette.textColor.withAlphaFraction(0.42f),
                        palette.textColor.withAlphaFraction(0.14f),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.save()
            val clip = Path().apply { addRoundRect(tubeRect, domeR, domeR, Path.Direction.CW) }
            canvas.clipPath(clip)
            canvas.drawRect(tubeRect, plasma)

            // Subtle wire anode mesh grid
            val meshPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE.withAlphaFraction(0.06f)
                strokeWidth = 1f
            }
            val meshStep = (tubeW * 0.22f).coerceAtLeast(6f)
            var mx = tubeRect.left + meshStep
            while (mx < tubeRect.right) {
                canvas.drawLine(mx, tubeRect.top, mx, tubeRect.bottom, meshPaint)
                mx += meshStep
            }
            var my = tubeRect.top + meshStep
            while (my < tubeRect.bottom) {
                canvas.drawLine(tubeRect.left, my, tubeRect.right, my, meshPaint)
                my += meshStep
            }

            // Glowing Nixie filament digit (3-layer bloom)
            val dSize = min(tubeH * 0.66f, tubeW * 0.92f) * config.scale
            val tf = Typeface.create("sans-serif-thin", Typeface.NORMAL)
            val outerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textColor
                textSize = dSize
                typeface = tf
                textAlign = Paint.Align.CENTER
                maskFilter = BlurMaskFilter((dSize * 0.22f).coerceAtLeast(8f), BlurMaskFilter.Blur.NORMAL)
            }
            val midGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor
                textSize = dSize
                typeface = tf
                textAlign = Paint.Align.CENTER
                style = Paint.Style.FILL_AND_STROKE
                strokeWidth = (dSize * 0.045f).coerceAtLeast(2f)
                maskFilter = BlurMaskFilter((dSize * 0.06f).coerceAtLeast(3f), BlurMaskFilter.Blur.NORMAL)
            }
            val hotCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFF4D6.toInt()
                textSize = dSize
                typeface = tf
                textAlign = Paint.Align.CENTER
                style = Paint.Style.STROKE
                strokeWidth = (dSize * 0.022f).coerceAtLeast(1.2f)
            }
            val baseline = tubeRect.centerY() - (midGlow.descent() + midGlow.ascent()) / 2f
            canvas.drawText(ch, tubeRect.centerX(), baseline, outerGlow)
            canvas.drawText(ch, tubeRect.centerX(), baseline, midGlow)
            canvas.drawText(ch, tubeRect.centerX(), baseline, hotCore)

            // Glass specular highlight streak on left edge
            val spec = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE.withAlphaFraction(0.18f)
                strokeWidth = (tubeW * 0.06f).coerceAtLeast(2f)
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(
                tubeRect.left + tubeW * 0.16f,
                tubeRect.top + tubeH * 0.18f,
                tubeRect.left + tubeW * 0.16f,
                tubeRect.bottom - tubeH * 0.22f,
                spec
            )

            // Metallic bottom socket base
            val socketTop = tubeRect.bottom - tubeH * 0.12f
            val socketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    tubeRect.left, socketTop, tubeRect.right, socketTop,
                    0xFF2B2623.toInt(), 0xFF4A423D.toInt(), Shader.TileMode.MIRROR
                )
            }
            canvas.drawRect(tubeRect.left, socketTop, tubeRect.right, tubeRect.bottom, socketPaint)
            canvas.restore()

            // Outer glass tube rim
            val glassRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                color = Color.WHITE.withAlphaFraction(0.20f)
            }
            canvas.drawRoundRect(tubeRect, domeR, domeR, glassRim)
        }

        // Neon separator bulbs
        val colX = outer.left + hMargin + tubeW * 2f + innerGap + colonSpace * 0.5f
        val dotR = (min(w, h) * 0.022f).coerceAtLeast(3f)
        val dotGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
            maskFilter = BlurMaskFilter(dotR * 2.5f, BlurMaskFilter.Blur.NORMAL)
        }
        val dotCore = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFF0C2.toInt() }
        listOf(tubeTop + tubeH * 0.36f, tubeTop + tubeH * 0.64f).forEach { dy ->
            canvas.drawCircle(colX, dy, dotR * 1.4f, dotGlow)
            canvas.drawCircle(colX, dy, dotR, dotCore)
        }

        if (subtitle != null) {
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor.withAlphaFraction(0.90f)
                textSize = (outer.height() * 0.095f * config.scale).coerceIn(10f, outer.height() * 0.125f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                letterSpacing = 0.05f
            }
            drawInfoBar(canvas, context, w * 0.5f, (tubeBot + outer.bottom) * 0.52f, outer.width() * 0.88f, datePaint, config, cal, weather, alarm, uppercase = true, safeBottom = outer.bottom - outer.height() * 0.055f)
        }
    }

    private fun drawSevenSegmentFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        val pad = min(w, h) * 0.03f
        val outer = RectF(pad, pad, w - pad, h - pad)
        val radius = (config.cornerRadiusDp / 40f) * (min(w, h) * 0.30f)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true)

        if (config.backgroundAlpha > 0.01f) {
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
            }
            canvas.drawRoundRect(outer, radius, radius, bg)
            val bezel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (min(w, h) * 0.016f).coerceAtLeast(2.5f)
                color = palette.textColor.withAlphaFraction(0.25f * config.backgroundAlpha)
            }
            canvas.drawRoundRect(outer, radius, radius, bezel)
        }

        val (hh, mm) = extractHourMinute(cal, config.use24Hour)
        val digits = listOf(hh[0] - '0', hh[1] - '0', mm[0] - '0', mm[1] - '0')

        val areaH = (if (subtitle != null) outer.height() * 0.54f else outer.height() * 0.64f) * config.scale
        val areaW = outer.width() * 0.84f * config.scale.coerceAtMost(1.08f)
        val dH = min(areaH, areaW * 0.34f)
        val dW = dH * 0.54f
        val gap = dW * 0.24f
        val colonW = dW * 0.42f
        val totalW = dW * 4f + gap * 2f + colonW
        val startX = w * 0.5f - totalW / 2f
        val startY = (if (subtitle != null) outer.top + outer.height() * 0.42f else outer.centerY()) - dH / 2f

        val ghostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor.withAlphaFraction(0.09f)
        }
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor.withAlphaFraction(0.55f)
            maskFilter = BlurMaskFilter((dH * 0.08f).coerceAtLeast(5f), BlurMaskFilter.Blur.NORMAL)
        }
        val litPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
        }

        val xs = listOf(
            startX,
            startX + dW + gap,
            startX + dW * 2f + gap + colonW,
            startX + dW * 3f + gap * 2f + colonW
        )

        digits.forEachIndexed { idx, num ->
            drawSevenSegDigit(canvas, xs[idx], startY, dW, dH, num, ghostPaint, glowPaint, litPaint)
        }

        // Colon LEDs
        val colX = startX + dW * 2f + gap + colonW * 0.5f
        val dotSize = dW * 0.15f
        val colonGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentColor.withAlphaFraction(0.65f)
            maskFilter = BlurMaskFilter((dotSize * 1.4f).coerceAtLeast(4f), BlurMaskFilter.Blur.NORMAL)
        }
        val colonCore = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor }
        listOf(startY + dH * 0.33f, startY + dH * 0.67f).forEach { cy ->
            val r = RectF(colX - dotSize / 2f, cy - dotSize / 2f, colX + dotSize / 2f, cy + dotSize / 2f)
            canvas.drawRect(r, colonGlow)
            canvas.drawRect(r, colonCore)
        }

        if (subtitle != null) {
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor.withAlphaFraction(0.90f)
                textSize = (outer.height() * 0.098f * config.scale).coerceIn(10f, outer.height() * 0.13f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                letterSpacing = 0.05f
            }
            drawInfoBar(canvas, context, w * 0.5f, outer.bottom - outer.height() * 0.13f, outer.width() * 0.88f, datePaint, config, cal, weather, alarm, uppercase = true, safeBottom = outer.bottom - outer.height() * 0.055f)
        }
    }

    private val sevenSegMap = intArrayOf(
        0b1111110, // 0
        0b0110000, // 1
        0b1101101, // 2
        0b1111001, // 3
        0b0110011, // 4
        0b1011011, // 5
        0b1011111, // 6
        0b1110000, // 7
        0b1111111, // 8
        0b1111011  // 9
    )

    private fun drawSevenSegDigit(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        digit: Int,
        ghostPaint: Paint,
        glowPaint: Paint,
        litPaint: Paint
    ) {
        val mask = sevenSegMap[digit.coerceIn(0, 9)]
        val t = (min(w, h) * 0.16f).coerceAtLeast(3f)
        val halfH = h / 2f
        val gap = t * 0.22f

        fun horizSeg(sx: Float, sy: Float, len: Float): Path {
            val halfT = t / 2f
            return Path().apply {
                moveTo(sx + halfT, sy - halfT)
                lineTo(sx + len - halfT, sy - halfT)
                lineTo(sx + len, sy)
                lineTo(sx + len - halfT, sy + halfT)
                lineTo(sx + halfT, sy + halfT)
                lineTo(sx, sy)
                close()
            }
        }

        fun vertSeg(sx: Float, sy: Float, len: Float): Path {
            val halfT = t / 2f
            return Path().apply {
                moveTo(sx, sy)
                lineTo(sx + halfT, sy + halfT)
                lineTo(sx + halfT, sy + len - halfT)
                lineTo(sx, sy + len)
                lineTo(sx - halfT, sy + len - halfT)
                lineTo(sx - halfT, sy + halfT)
                close()
            }
        }

        val hLen = w - t - gap * 2f
        val vLen = halfH - t - gap * 2f
        val leftX = x + t / 2f
        val rightX = x + w - t / 2f

        // Segments A(6), B(5), C(4), D(3), E(2), F(1), G(0)
        val paths = listOf(
            horizSeg(x + t / 2f + gap, y + t / 2f, hLen),             // A (bit 6)
            vertSeg(rightX, y + t / 2f + gap, vLen),                  // B (bit 5)
            vertSeg(rightX, y + halfH + gap, vLen),                   // C (bit 4)
            horizSeg(x + t / 2f + gap, y + h - t / 2f, hLen),         // D (bit 3)
            vertSeg(leftX, y + halfH + gap, vLen),                    // E (bit 2)
            vertSeg(leftX, y + t / 2f + gap, vLen),                   // F (bit 1)
            horizSeg(x + t / 2f + gap, y + halfH, hLen)               // G (bit 0)
        )

        paths.forEachIndexed { idx, path ->
            val bit = 1 shl (6 - idx)
            if ((mask and bit) != 0) {
                canvas.drawPath(path, glowPaint)
                canvas.drawPath(path, litPaint)
            } else {
                canvas.drawPath(path, ghostPaint)
            }
        }
    }

    private val dotFont5x7: Map<Char, Array<String>> = mapOf(
        '0' to arrayOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
        '1' to arrayOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
        '2' to arrayOf("01110", "10001", "00001", "00110", "01000", "10000", "11111"),
        '3' to arrayOf("01110", "10001", "00001", "00110", "00001", "10001", "01110"),
        '4' to arrayOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
        '5' to arrayOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
        '6' to arrayOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
        '7' to arrayOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
        '8' to arrayOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
        '9' to arrayOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
        ':' to arrayOf("000", "000", "010", "000", "010", "000", "000")
    )

    private fun drawDotMatrixFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        drawStyleBackdrop(canvas, w, h, config, palette)
        val (hh, mm) = extractHourMinute(cal, config.use24Hour)
        val text = "$hh:$mm"
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true)

        // Total columns: 5 + 1 + 5 + 1 + 3 + 1 + 5 + 1 + 5 = 27 cols, 7 rows
        val cols = 27
        val rows = 7
        val availW = w * 0.84f * config.scale.coerceAtMost(1.08f)
        val availH = (if (subtitle != null) h * 0.48f else h * 0.62f) * config.scale
        val pitch = min(availW / cols, availH / rows)
        val dotR = pitch * 0.37f

        val gridW = cols * pitch
        val gridH = rows * pitch
        val startX = (w - gridW) / 2f + pitch * 0.5f
        val startY = (if (subtitle != null) h * 0.43f else h * 0.50f) - gridH / 2f + pitch * 0.5f

        val offPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor.withAlphaFraction(0.11f)
        }
        val onPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.textColor }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor }
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentColor.withAlphaFraction(0.55f)
            maskFilter = BlurMaskFilter((dotR * 1.8f).coerceAtLeast(3f), BlurMaskFilter.Blur.NORMAL)
        }

        var colOffset = 0
        text.forEach { ch ->
            val glyph = dotFont5x7[ch] ?: dotFont5x7['0']!!
            val glyphW = glyph[0].length
            val isColon = ch == ':'
            for (r in 0 until rows) {
                for (c in 0 until glyphW) {
                    val cx = startX + (colOffset + c) * pitch
                    val cy = startY + r * pitch
                    if (glyph[r][c] == '1') {
                        if (isColon) {
                            canvas.drawCircle(cx, cy, dotR * 1.3f, glowPaint)
                            canvas.drawCircle(cx, cy, dotR * 1.05f, accentPaint)
                        } else {
                            canvas.drawCircle(cx, cy, dotR, onPaint)
                        }
                    } else {
                        canvas.drawCircle(cx, cy, dotR * 0.72f, offPaint)
                    }
                }
            }
            colOffset += glyphW + 1
        }

        if (subtitle != null) {
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textColor.withAlphaFraction(0.84f)
                textSize = (min(w, h) * 0.09f * config.scale).coerceIn(10f, h * 0.125f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                letterSpacing = 0.05f
            }
            drawInfoBar(canvas, context, w * 0.5f, h * 0.80f, w * 0.86f, datePaint, config, cal, weather, alarm, uppercase = true, safeBottom = h * 0.915f)
        }
    }

    private fun drawOrbitArcFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        drawStyleBackdrop(canvas, w, h, config, palette)
        val cx = w * 0.5f
        val cy = h * 0.5f
        val maxR = min(w, h) * 0.41f * config.scale.coerceAtMost(1.08f)

        val hourVal = cal.get(Calendar.HOUR_OF_DAY)
        val minVal = cal.get(Calendar.MINUTE)
        val hourProgress = ((hourVal % 12) + minVal / 60f) / 12f
        val minProgress = minVal / 60f

        val outerStroke = (maxR * 0.11f).coerceAtLeast(6f)
        val innerR = maxR - outerStroke * 1.65f
        val innerStroke = (maxR * 0.08f).coerceAtLeast(4.5f)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = outerStroke
            color = palette.textColor.withAlphaFraction(0.11f)
        }
        canvas.drawCircle(cx, cy, maxR, trackPaint)

        val innerTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = innerStroke
            color = palette.accentColor.withAlphaFraction(0.12f)
        }
        canvas.drawCircle(cx, cy, innerR, innerTrack)

        // Hour arc
        val outerRect = RectF(cx - maxR, cy - maxR, cx + maxR, cy + maxR)
        val hourArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = outerStroke
            strokeCap = Paint.Cap.ROUND
            color = palette.textColor
        }
        canvas.drawArc(outerRect, -90f, (hourProgress * 360f).coerceAtLeast(8f), false, hourArcPaint)

        // Minute arc with subtle glow
        val innerRect = RectF(cx - innerR, cy - innerR, cx + innerR, cy + innerR)
        val minGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = innerStroke * 1.4f
            strokeCap = Paint.Cap.ROUND
            color = palette.accentColor.withAlphaFraction(0.45f)
            maskFilter = BlurMaskFilter(innerStroke, BlurMaskFilter.Blur.NORMAL)
        }
        val minArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = innerStroke
            strokeCap = Paint.Cap.ROUND
            color = palette.accentColor
        }
        val minSweep = (minProgress * 360f).coerceAtLeast(6f)
        canvas.drawArc(innerRect, -90f, minSweep, false, minGlow)
        canvas.drawArc(innerRect, -90f, minSweep, false, minArcPaint)

        // Center digital readout
        val timeText = formatTimeString(cal, config.use24Hour)
        val hasBottomInfo = config.showDate || weather != null
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
            textSize = (innerR * 0.52f * fontScaleFactor(config.fontStyle)).coerceAtLeast(14f)
            typeface = resolveTypeface(context, config.fontStyle)
            textAlign = Paint.Align.CENTER
        }
        val ty = if (hasBottomInfo) cy - innerR * 0.10f else cy
        canvas.drawText(timeText, cx, ty - (timePaint.descent() + timePaint.ascent()) / 2f, timePaint)

        if (config.showDate) {
            val dateText = formatDateRussian(cal, uppercase = true)
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor
                textSize = (innerR * 0.17f).coerceAtLeast(8.5f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                letterSpacing = 0.06f
                textAlign = Paint.Align.CENTER
            }
            val dy = cy + innerR * (if (weather != null) 0.26f else 0.36f) - (datePaint.descent() + datePaint.ascent()) / 2f
            canvas.drawText(dateText, cx, dy, datePaint)
        }
        if (weather != null || alarm != null) {
            val wPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textColor.withAlphaFraction(0.85f)
                textSize = (innerR * 0.175f).coerceAtLeast(8.5f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val line = listOfNotNull(weather?.shortWidgetBadge, alarm).joinToString(" ")
            val wy = cy + innerR * (if (config.showDate) 0.52f else 0.36f) - (wPaint.descent() + wPaint.ascent()) / 2f
            canvas.drawText(line, cx, wy, wPaint)
        }
    }

    // -------------------------------------------------------------------------
    // 6 New Specialty Renderers (Casio, Nothing OS, Binary, Terminal, Word, Duotone)
    // -------------------------------------------------------------------------

    private fun drawCasioVintageFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, weather: WeatherData?, alarm: String?
    ) {
        val pad = min(w, h) * 0.03f
        val outer = RectF(pad, pad, w - pad, h - pad)
        val radius = (config.cornerRadiusDp / 40f) * (min(w, h) * 0.25f)

        val casePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF141618.toInt().withAlphaFraction(config.backgroundAlpha)
        }
        canvas.drawRoundRect(outer, radius, radius, casePaint)

        val blueRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (min(w, h) * 0.018f).coerceAtLeast(2.2f)
            color = 0xFF2B6CB0.toInt()
        }
        val innerInset = min(w, h) * 0.065f
        val innerFrame = RectF(outer.left + innerInset, outer.top + innerInset, outer.right - innerInset, outer.bottom - innerInset)
        canvas.drawRoundRect(innerFrame, radius * 0.75f, radius * 0.75f, blueRim)

        val lcdInset = innerInset * 1.45f
        val lcd = RectF(outer.left + lcdInset, outer.top + lcdInset * 1.25f, outer.right - lcdInset, outer.bottom - lcdInset * 1.15f)
        val lcdPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                lcd.left, lcd.top, lcd.right, lcd.bottom,
                lighten(palette.backgroundColor, 0.08f).withAlphaFraction(config.backgroundAlpha),
                darken(palette.backgroundColor, 0.07f).withAlphaFraction(config.backgroundAlpha),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(lcd, 8f, 8f, lcdPaint)

        val topLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2E8F0.toInt()
            textSize = (innerInset * 0.75f).coerceIn(8f, 14f)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText("SKYDIAL", lcd.left + 4f, lcd.top - innerInset * 0.18f, topLabel)
        topLabel.color = palette.accentColor
        topLabel.textAlign = Paint.Align.RIGHT
        canvas.drawText(if (config.use24Hour) "24H" else "12H", lcd.right - 4f, lcd.top - innerInset * 0.18f, topLabel)

        val microPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor.withAlphaFraction(0.85f)
            textSize = (lcd.height() * 0.13f).coerceIn(9f, 16f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        if (alarm != null) {
            canvas.drawText(alarm, lcd.left + lcd.width() * 0.05f, lcd.top + lcd.height() * 0.19f, microPaint)
        } else {
            canvas.drawText("SIG", lcd.left + lcd.width() * 0.05f, lcd.top + lcd.height() * 0.19f, microPaint.apply { alpha = 75 })
            microPaint.alpha = 220
        }
        val topRight = listOfNotNull(
            if (config.showDate) formatDateRussian(cal, uppercase = true) else null,
            weather?.shortWidgetBadge
        ).joinToString(" ")
        if (topRight.isNotBlank()) {
            microPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(topRight, lcd.right - lcd.width() * 0.05f, lcd.top + lcd.height() * 0.19f, microPaint)
        }

        val (hh, mm) = extractHourMinute(cal, config.use24Hour)
        val digits = listOf(hh[0] - '0', hh[1] - '0', mm[0] - '0', mm[1] - '0')
        val dH = min(lcd.height() * 0.56f, lcd.width() * 0.30f) * config.scale.coerceAtMost(1.06f)
        val dW = dH * 0.52f
        val gap = dW * 0.22f
        val colonW = dW * 0.38f
        val totalW = dW * 4f + gap * 2f + colonW
        val startX = lcd.centerX() - totalW / 2f
        val startY = lcd.top + lcd.height() * 0.60f - dH / 2f

        val ghost = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.textColor.withAlphaFraction(0.10f) }
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.textColor.withAlphaFraction(0.18f) }
        val lit = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.textColor }
        val xs = listOf(startX, startX + dW + gap, startX + dW * 2f + gap + colonW, startX + dW * 3f + gap * 2f + colonW)
        digits.forEachIndexed { idx, num ->
            drawSevenSegDigit(canvas, xs[idx], startY, dW, dH, num, ghost, shadow, lit)
        }
        val colX = startX + dW * 2f + gap + colonW * 0.5f
        val dotS = dW * 0.16f
        canvas.drawRect(colX - dotS / 2f, startY + dH * 0.30f, colX + dotS / 2f, startY + dH * 0.30f + dotS, lit)
        canvas.drawRect(colX - dotS / 2f, startY + dH * 0.62f, colX + dotS / 2f, startY + dH * 0.62f + dotS, lit)
    }

    private fun drawNothingGlassFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        val pad = min(w, h) * 0.03f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val radius = (config.cornerRadiusDp / 40f) * (min(w, h) * 0.45f)

        if (config.backgroundAlpha > 0.01f) {
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
            }
            canvas.drawRoundRect(rect, radius, radius, bg)
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                color = Color.WHITE.withAlphaFraction(0.18f)
            }
            canvas.drawRoundRect(rect, radius, radius, rim)
        }

        val dotR = (min(w, h) * 0.035f).coerceAtLeast(4.5f)
        val dotX = rect.right - rect.width() * 0.10f
        val dotY = rect.top + rect.height() * 0.18f
        canvas.drawCircle(dotX, dotY, dotR * 1.9f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentColor.withAlphaFraction(0.35f)
            maskFilter = BlurMaskFilter(dotR * 1.5f, BlurMaskFilter.Blur.NORMAL)
        })
        canvas.drawCircle(dotX, dotY, dotR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor })

        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor.withAlphaFraction(0.20f)
            strokeWidth = 2f
            pathEffect = DashPathEffect(floatArrayOf(4f, 8f), 0f)
        }
        canvas.drawLine(rect.left + rect.width() * 0.08f, rect.top + rect.height() * 0.66f, rect.right - rect.width() * 0.08f, rect.top + rect.height() * 0.66f, dashPaint)

        val timeText = formatTimeString(cal, config.use24Hour)
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
            textSize = min(h * 0.42f, w * 0.22f) * config.scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            letterSpacing = 0.08f
            textAlign = Paint.Align.LEFT
        }
        val tx = rect.left + rect.width() * 0.08f
        val ty = rect.top + rect.height() * 0.40f - (timePaint.descent() + timePaint.ascent()) / 2f
        canvas.drawText(timeText, tx, ty, timePaint)

        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true)
        if (subtitle != null) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textColor.withAlphaFraction(0.82f)
                textSize = (min(w, h) * 0.092f * config.scale).coerceIn(9.5f, h * 0.12f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                letterSpacing = 0.04f
            }
            drawInfoBar(canvas, context, w * 0.5f, rect.top + rect.height() * 0.81f, rect.width() * 0.86f, subPaint, config, cal, weather, alarm, uppercase = true, alignLeft = true, leftX = tx, safeBottom = rect.bottom - rect.height() * 0.055f)
        }
    }

    private fun drawCyberGlitchFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        drawStyleBackdrop(canvas, w, h, config, palette)
        val timeText = formatTimeString(cal, config.use24Hour)
        val tf = resolveTypeface(context, config.fontStyle)
        val baseSize = min(h * 0.44f, w * 0.22f) * config.scale * fontScaleFactor(config.fontStyle)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true)
        val cy = if (subtitle != null) h * 0.44f else h * 0.52f
        val off = (baseSize * 0.055f).coerceAtLeast(3f)

        val cyanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC00F5FF.toInt(); textSize = baseSize; typeface = tf; textAlign = Paint.Align.CENTER
        }
        val magPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCFF2A85.toInt(); textSize = baseSize; typeface = tf; textAlign = Paint.Align.CENTER
        }
        val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor; textSize = baseSize; typeface = tf; textAlign = Paint.Align.CENTER
        }
        fitTextSize(mainPaint, timeText, w * 0.80f, 16f)
        cyanPaint.textSize = mainPaint.textSize
        magPaint.textSize = mainPaint.textSize

        val base = cy - (mainPaint.descent() + mainPaint.ascent()) / 2f
        canvas.drawText(timeText, w * 0.5f - off, base - off * 0.25f, cyanPaint)
        canvas.drawText(timeText, w * 0.5f + off, base + off * 0.25f, magPaint)
        canvas.drawText(timeText, w * 0.5f, base, mainPaint)

        // Subtle cyber glitch horizontal bars
        val barPaint = Paint().apply { color = palette.accentColor.withAlphaFraction(0.55f) }
        canvas.drawRect(w * 0.14f, cy - baseSize * 0.18f, w * 0.28f, cy - baseSize * 0.14f, barPaint)
        canvas.drawRect(w * 0.72f, cy + baseSize * 0.12f, w * 0.88f, cy + baseSize * 0.16f, Paint().apply { color = 0x9900F5FF.toInt() })

        if (subtitle != null) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor
                textSize = (min(w, h) * 0.095f * config.scale).coerceIn(9.5f, h * 0.125f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            drawInfoBar(canvas, context, w * 0.5f, h * 0.80f, w * 0.86f, sp, config, cal, weather, alarm, uppercase = true, safeBottom = h * 0.915f)
        }
    }

    private fun drawMatrixRainFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        val pad = min(w, h) * 0.03f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val radius = (config.cornerRadiusDp / 40f) * (min(w, h) * 0.30f)
        val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(clip)
        if (config.backgroundAlpha > 0.01f) {
            canvas.drawRect(rect, Paint().apply { color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha) })
        }
        // Matrix digital rain background glyphs
        val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor.withAlphaFraction(0.16f)
            textSize = (min(w, h) * 0.075f).coerceIn(9f, 15f)
            typeface = Typeface.MONOSPACE
        }
        val glyphs = "01アイウエオカキ79$#"
        val cols = 14
        val colStep = rect.width() / cols
        for (c in 0 until cols) {
            val x = rect.left + c * colStep + 4f
            for (r in 0..7) {
                val ch = glyphs[(c * 7 + r * 3) % glyphs.length].toString()
                rainPaint.alpha = if ((c + r) % 4 == 0) 72 else 34
                canvas.drawText(ch, x, rect.top + (r + 1) * (rect.height() / 8f), rainPaint)
            }
        }
        canvas.restore()

        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 1.6f; color = palette.textColor.withAlphaFraction(0.45f)
        })

        val timeText = formatTimeString(cal, config.use24Hour)
        val tf = resolveTypeface(context, config.fontStyle)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true)
        val cy = if (subtitle != null) h * 0.44f else h * 0.52f

        val baseSize = min(h * 0.45f, w * 0.23f) * config.scale * fontScaleFactor(config.fontStyle)
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor.withAlphaFraction(0.8f); textSize = baseSize; typeface = tf; textAlign = Paint.Align.CENTER
            maskFilter = BlurMaskFilter(12f, BlurMaskFilter.Blur.NORMAL)
        }
        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE8FFE8.toInt(); textSize = baseSize; typeface = tf; textAlign = Paint.Align.CENTER
        }
        fitTextSize(core, timeText, w * 0.82f, 16f)
        glow.textSize = core.textSize
        val base = cy - (core.descent() + core.ascent()) / 2f
        canvas.drawText(timeText, w * 0.5f, base, glow)
        canvas.drawText(timeText, w * 0.5f, base, core)

        if (subtitle != null) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor
                textSize = (min(w, h) * 0.092f * config.scale).coerceIn(9.5f, h * 0.12f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            drawInfoBar(canvas, context, w * 0.5f, h * 0.80f, w * 0.86f, sp, config, cal, weather, alarm, uppercase = true, safeBottom = h * 0.915f)
        }
    }

    private fun drawVaporChromeFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        drawStyleBackdrop(canvas, w, h, config, palette)
        val timeText = formatTimeString(cal, config.use24Hour)
        val tf = resolveTypeface(context, config.fontStyle)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true)
        val cy = if (subtitle != null) h * 0.44f else h * 0.52f
        val baseSize = min(h * 0.46f, w * 0.24f) * config.scale * fontScaleFactor(config.fontStyle)

        val chrome = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = baseSize; typeface = tf; textAlign = Paint.Align.CENTER
            shader = LinearGradient(
                0f, cy - baseSize * 0.45f, 0f, cy + baseSize * 0.45f,
                intArrayOf(Color.WHITE, 0xFFCBD5E1.toInt(), 0xFF334155.toInt(), palette.accentColor, Color.WHITE),
                floatArrayOf(0f, 0.35f, 0.52f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        fitTextSize(chrome, timeText, w * 0.82f, 16f)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 2f; color = Color.WHITE.withAlphaFraction(0.55f)
            textSize = chrome.textSize; typeface = tf; textAlign = Paint.Align.CENTER
        }
        val base = cy - (chrome.descent() + chrome.ascent()) / 2f
        canvas.drawText(timeText, w * 0.5f, base, chrome)
        canvas.drawText(timeText, w * 0.5f, base, stroke)

        if (subtitle != null) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor
                textSize = (min(w, h) * 0.095f * config.scale).coerceIn(9.5f, h * 0.125f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            }
            drawInfoBar(canvas, context, w * 0.5f, h * 0.80f, w * 0.86f, sp, config, cal, weather, alarm, uppercase = true, safeBottom = h * 0.915f)
        }
    }

    private fun drawSportDashboardFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        drawStyleBackdrop(canvas, w, h, config, palette)
        val minVal = cal.get(Calendar.MINUTE)
        val activeSegs = ((minVal / 60f) * 18f).toInt().coerceIn(1, 18)

        // Racing LED RPM tachometer bar across top
        val barMargin = w * 0.10f
        val segCount = 18
        val gap = (w - barMargin * 2f) * 0.015f
        val segW = (w - barMargin * 2f - gap * (segCount - 1)) / segCount
        val segH = (h * 0.085f).coerceIn(6f, 16f)
        val segY = h * 0.14f
        for (i in 0 until segCount) {
            val x = barMargin + i * (segW + gap)
            val col = when {
                i >= activeSegs -> palette.textColor.withAlphaFraction(0.14f)
                i >= 14 -> palette.accentColor
                i >= 10 -> 0xFFFFD166.toInt()
                else -> 0xFFA8FF70.toInt()
            }
            canvas.drawRoundRect(RectF(x, segY, x + segW, segY + segH), 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
        }

        val timeText = formatTimeString(cal, config.use24Hour)
        val tf = resolveTypeface(context, config.fontStyle)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true)
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
            textSize = min(h * 0.42f, w * 0.22f) * config.scale * fontScaleFactor(config.fontStyle)
            typeface = tf
            textSkewX = -0.15f
            textAlign = Paint.Align.CENTER
        }
        fitTextSize(timePaint, timeText, w * 0.80f, 16f)
        val cy = if (subtitle != null) h * 0.52f else h * 0.58f
        canvas.drawText(timeText, w * 0.5f, cy - (timePaint.descent() + timePaint.ascent()) / 2f, timePaint)

        if (subtitle != null) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor
                textSize = (min(w, h) * 0.092f * config.scale).coerceIn(9.5f, h * 0.12f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            drawInfoBar(canvas, context, w * 0.5f, h * 0.83f, w * 0.86f, sp, config, cal, weather, alarm, uppercase = true, safeBottom = h * 0.915f)
        }
    }

    private fun drawOutlineHollowFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        drawStyleBackdrop(canvas, w, h, config, palette)
        val timeText = formatTimeString(cal, config.use24Hour)
        val tf = resolveTypeface(context, config.fontStyle)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true)
        val cy = if (subtitle != null) h * 0.44f else h * 0.52f
        val baseSize = min(h * 0.50f, w * 0.27f) * config.scale * fontScaleFactor(config.fontStyle)

        val glowStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (baseSize * 0.065f).coerceAtLeast(4f)
            color = palette.textColor.withAlphaFraction(0.55f)
            textSize = baseSize
            typeface = tf
            textAlign = Paint.Align.CENTER
            maskFilter = BlurMaskFilter(10f, BlurMaskFilter.Blur.NORMAL)
        }
        val crispStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (baseSize * 0.032f).coerceAtLeast(2.2f)
            color = palette.textColor
            textSize = baseSize
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        fitTextSize(crispStroke, timeText, w * 0.82f, 18f)
        glowStroke.textSize = crispStroke.textSize

        val base = cy - (crispStroke.descent() + crispStroke.ascent()) / 2f
        canvas.drawText(timeText, w * 0.5f, base, glowStroke)
        canvas.drawText(timeText, w * 0.5f, base, crispStroke)

        if (subtitle != null) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accentColor
                textSize = (min(w, h) * 0.095f * config.scale).coerceIn(9.5f, h * 0.125f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            }
            drawInfoBar(canvas, context, w * 0.5f, h * 0.80f, w * 0.86f, sp, config, cal, weather, alarm, uppercase = true, safeBottom = h * 0.915f)
        }
    }

    private fun fontScaleFactor(font: ClockFontStyle): Float = when (font) {
        ClockFontStyle.PIXEL -> 0.64f
        ClockFontStyle.RUBIK_MONO -> 0.72f
        ClockFontStyle.UNBOUNDED -> 0.78f
        ClockFontStyle.ORBITRON, ClockFontStyle.AUDIOWIDE -> 0.88f
        ClockFontStyle.TEKTUR, ClockFontStyle.RUSSO_ONE -> 0.92f
        ClockFontStyle.BEBAS, ClockFontStyle.OSWALD, ClockFontStyle.CAVEAT -> 1.12f
        ClockFontStyle.POIRET_ONE -> 1.06f
        else -> 1.0f
    }

    private fun drawTerminalHackerFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        val pad = min(w, h) * 0.03f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val radius = (config.cornerRadiusDp / 40f) * (min(w, h) * 0.25f)

        if (config.backgroundAlpha > 0.01f) {
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha) }
            canvas.drawRoundRect(rect, radius, radius, bg)
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.8f
                color = palette.textColor.withAlphaFraction(0.38f)
            }
            canvas.drawRoundRect(rect, radius, radius, stroke)
        }

        val dotR = (min(w, h) * 0.022f).coerceAtLeast(3f)
        val headerY = rect.top + rect.height() * 0.14f
        val leftX = rect.left + rect.width() * 0.07f
        listOf(0xFFFF5F56.toInt(), 0xFFFFBD2E.toInt(), 0xFF27C93F.toInt()).forEachIndexed { i, col ->
            canvas.drawCircle(leftX + i * dotR * 3.2f, headerY, dotR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
        }

        val promptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentColor
            textSize = (min(w, h) * 0.085f).coerceIn(9f, 16f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("axe@android:~$ date", leftX + dotR * 11f, headerY + dotR * 0.9f, promptPaint)

        val timeText = formatTimeString(cal, config.use24Hour) + " █"
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
            textSize = min(h * 0.36f, w * 0.19f) * config.scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(10f, 0f, 0f, palette.textColor.withAlphaFraction(0.55f))
        }
        val ty = rect.top + rect.height() * 0.50f - (timePaint.descent() + timePaint.ascent()) / 2f
        canvas.drawText(timeText, leftX, ty, timePaint)

        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = false)
        if (subtitle != null) {
            val outPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textColor.withAlphaFraction(0.82f)
                textSize = (min(w, h) * 0.088f * config.scale).coerceIn(9.5f, h * 0.12f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }
            drawInfoBar(canvas, context, w * 0.5f, rect.top + rect.height() * 0.82f, rect.width() * 0.86f, outPaint, config, cal, weather, alarm, uppercase = false, prefix = "> ", alignLeft = true, leftX = leftX, safeBottom = rect.bottom - rect.height() * 0.055f)
        }
    }

    private fun drawSplitDuotoneFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        val pad = min(w, h) * 0.03f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val radius = (config.cornerRadiusDp / 40f) * (min(w, h) * 0.34f)
        val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(clip)
        val leftHalf = RectF(rect.left, rect.top, rect.centerX(), rect.bottom)
        val rightHalf = RectF(rect.centerX(), rect.top, rect.right, rect.bottom)
        canvas.drawRect(leftHalf, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha) })
        canvas.drawRect(rightHalf, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor.withAlphaFraction(config.backgroundAlpha) })

        val (hh, mm) = extractHourMinute(cal, config.use24Hour)
        val tf = resolveTypeface(context, config.fontStyle)
        val dSize = min(rect.height() * 0.56f, rect.width() * 0.30f) * config.scale * fontScaleFactor(config.fontStyle)
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true)
        val cy = if (subtitle != null) rect.top + rect.height() * 0.43f else rect.centerY()

        val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentColor
            textSize = dSize
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
            textSize = dSize
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        val base = cy - (leftPaint.descent() + leftPaint.ascent()) / 2f
        canvas.drawText(hh, leftHalf.centerX(), base, leftPaint)
        canvas.drawText(mm, rightHalf.centerX(), base, rightPaint)

        if (subtitle != null) {
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = (min(w, h) * 0.09f * config.scale).coerceIn(9.5f, h * 0.12f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                letterSpacing = 0.04f
            }
            drawInfoBar(canvas, context, rect.centerX(), rect.bottom - pillPaint.textSize * 1.45f, rect.width() * 0.90f, pillPaint, config, cal, weather, alarm, uppercase = true, safeBottom = rect.bottom - rect.height() * 0.055f)
        }
        canvas.restore()
    }

    // -------------------------------------------------------------------------
    // Analog Clocks: Native API 31+ Parts AND Full Canvas Draw (Preview + API <31)
    // -------------------------------------------------------------------------

    fun renderAnalogParts(
        context: Context,
        sizePx: Int,
        config: ClockWidgetConfig
    ): AnalogClockBitmaps {
        val s = sizePx.coerceIn(240, 720)
        val palette = config.resolvePalette(context)

        val dialBmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        drawAnalogDial(Canvas(dialBmp), s / 2f, s / 2f, s * 0.45f, config, palette)

        val hourBmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        drawAnalogHourHand(Canvas(hourBmp), s / 2f, s / 2f, s * 0.45f, config.style, palette)

        val minBmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        drawAnalogMinuteHand(Canvas(minBmp), s / 2f, s / 2f, s * 0.45f, config.style, palette)

        val secBmp = if (config.style == ClockStyle.ANALOG_SWISS ||
            config.style == ClockStyle.ANALOG_CHRONOGRAPH ||
            config.style == ClockStyle.ANALOG_NEON_SKELETON
        ) {
            Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888).also {
                drawAnalogSecondHand(Canvas(it), s / 2f, s / 2f, s * 0.45f, config.style, palette)
            }
        } else null

        return AnalogClockBitmaps(dialBmp, hourBmp, minBmp, secBmp)
    }

    private fun drawAnalogFull(
        canvas: Canvas, w: Float, h: Float, config: ClockWidgetConfig, palette: ResolvedPalette, cal: Calendar, context: Context, weather: WeatherData?, alarm: String?
    ) {
        val subtitle = composeSubtitleLine(cal, config.showDate, weather, alarm, uppercase = true)
        val dateReserve = when {
            subtitle != null && config.showLocation -> min(w, h) * 0.22f
            subtitle != null -> min(w, h) * 0.14f
            config.showLocation -> min(w, h) * 0.12f
            else -> 0f
        }
        val availH = h - dateReserve
        val cx = w * 0.5f
        val cy = availH * 0.5f + min(w, h) * 0.02f
        val r = (min(w, availH) * 0.44f) * config.scale.coerceAtMost(1.06f)

        drawAnalogDial(canvas, cx, cy, r, config, palette)

        val hour = cal.get(Calendar.HOUR)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)

        val hourAngle = (hour + minute / 60f) * 30f
        val minuteAngle = (minute + second / 60f) * 6f
        val secondAngle = second * 6f

        canvas.save()
        canvas.rotate(hourAngle, cx, cy)
        drawAnalogHourHand(canvas, cx, cy, r, config.style, palette)
        canvas.restore()

        canvas.save()
        canvas.rotate(minuteAngle, cx, cy)
        drawAnalogMinuteHand(canvas, cx, cy, r, config.style, palette)
        canvas.restore()

        if (config.style == ClockStyle.ANALOG_SWISS ||
            config.style == ClockStyle.ANALOG_CHRONOGRAPH ||
            config.style == ClockStyle.ANALOG_NEON_SKELETON
        ) {
            canvas.save()
            canvas.rotate(secondAngle, cx, cy)
            drawAnalogSecondHand(canvas, cx, cy, r, config.style, palette)
            canvas.restore()
        }

        if (subtitle != null || config.showLocation) {
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (config.style == ClockStyle.ANALOG_BAUHAUS || config.style == ClockStyle.ANALOG_SCALLOP) {
                    palette.backgroundColor
                } else {
                    palette.textColor
                }
                textSize = (min(w, h) * 0.078f).coerceIn(9.5f, 20f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                letterSpacing = 0.05f
            }
            val pillH = datePaint.textSize * 1.65f
            val infoTargetY = if (subtitle != null && config.showLocation) h - dateReserve * 0.48f else h - pillH * 0.65f
            drawInfoBar(canvas, context, cx, infoTargetY, w * 0.94f, datePaint, config, cal, weather, alarm, uppercase = true, safeBottom = h * 0.96f)
        }
    }

    private fun drawAnalogDial(
        canvas: Canvas, cx: Float, cy: Float, r: Float, config: ClockWidgetConfig, palette: ResolvedPalette
    ) {
        when (config.style) {
            ClockStyle.ANALOG_CHRONOGRAPH -> {
                val dialBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx, cy, r,
                        lighten(palette.backgroundColor, 0.08f).withAlphaFraction(config.backgroundAlpha),
                        darken(palette.backgroundColor, 0.25f).withAlphaFraction(config.backgroundAlpha),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(cx, cy, r, dialBg)
                val bezel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (r * 0.095f).coerceAtLeast(6f)
                    color = darken(palette.backgroundColor, 0.40f).withAlphaFraction(config.backgroundAlpha)
                }
                canvas.drawCircle(cx, cy, r - bezel.strokeWidth / 2f, bezel)
                canvas.drawCircle(cx, cy, r - 1.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = 2f; color = palette.accentColor.withAlphaFraction(0.75f)
                })
                val subR = r * 0.19f
                val subBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK.withAlphaFraction(0.32f) }
                val subRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = 1.4f; color = palette.textColor.withAlphaFraction(0.30f)
                }
                val subHand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.accentColor; strokeWidth = 2f; strokeCap = Paint.Cap.ROUND
                }
                listOf(Pair(cx - r * 0.36f, cy), Pair(cx + r * 0.36f, cy), Pair(cx, cy + r * 0.36f)).forEachIndexed { idx, (sx, sy) ->
                    canvas.drawCircle(sx, sy, subR, subBg)
                    canvas.drawCircle(sx, sy, subR, subRim)
                    val ang = (-90.0 + idx * 48.0) * PI / 180.0
                    canvas.drawLine(sx, sy, sx + (cos(ang) * subR * 0.72f).toFloat(), sy + (sin(ang) * subR * 0.72f).toFloat(), subHand)
                }
                val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.textColor; strokeCap = Paint.Cap.ROUND }
                for (i in 0 until 12) {
                    val a = (i * 30.0 - 90.0) * PI / 180.0
                    tick.strokeWidth = if (i % 3 == 0) (r * 0.048f).coerceAtLeast(3.5f) else (r * 0.028f).coerceAtLeast(2f)
                    tick.color = if (i == 0) palette.accentColor else palette.textColor
                    canvas.drawLine(
                        cx + (cos(a) * r * 0.70f).toFloat(), cy + (sin(a) * r * 0.70f).toFloat(),
                        cx + (cos(a) * r * 0.84f).toFloat(), cy + (sin(a) * r * 0.84f).toFloat(), tick
                    )
                }
            }

            ClockStyle.ANALOG_MINIMAL_LUX -> {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                }
                canvas.drawCircle(cx, cy, r, fill)
                val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (r * 0.022f).coerceAtLeast(2f)
                    color = palette.accentColor.withAlphaFraction(0.55f)
                }
                canvas.drawCircle(cx, cy, r - rim.strokeWidth, rim)
                val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx - r * 0.02f, cy - r * 0.72f, r * 0.14f,
                        Color.WHITE, palette.accentColor, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(cx, cy - r * 0.70f, r * 0.095f, sunPaint)
            }

            ClockStyle.ANALOG_SCALLOP -> {
                val path = createScallopPath(cx, cy, r)
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                }
                canvas.drawPath(path, fill)
                val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (r * 0.024f).coerceAtLeast(2f)
                    color = palette.accentColor.withAlphaFraction(0.30f)
                }
                canvas.drawPath(path, rim)

                // Subtle 12 dot markers
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor.withAlphaFraction(0.32f)
                }
                for (i in 0 until 12) {
                    val a = (i * 30.0 - 90.0) * PI / 180.0
                    val mr = r * 0.74f
                    val dotR = if (i % 3 == 0) r * 0.032f else r * 0.018f
                    canvas.drawCircle(
                        cx + (cos(a) * mr).toFloat(),
                        cy + (sin(a) * mr).toFloat(),
                        dotR,
                        if (i == 0) Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor } else dotPaint
                    )
                }
            }

            ClockStyle.ANALOG_BAUHAUS -> {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                }
                canvas.drawCircle(cx, cy, r, fill)
                val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (r * 0.035f).coerceAtLeast(3f)
                    color = palette.textColor
                }
                canvas.drawCircle(cx, cy, r - rim.strokeWidth * 0.5f, rim)

                val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor
                    strokeCap = Paint.Cap.BUTT
                }
                for (i in 0 until 12) {
                    if (i % 3 == 0) continue
                    val a = (i * 30.0 - 90.0) * PI / 180.0
                    tickPaint.strokeWidth = (r * 0.022f).coerceAtLeast(2f)
                    canvas.drawLine(
                        cx + (cos(a) * r * 0.76f).toFloat(),
                        cy + (sin(a) * r * 0.76f).toFloat(),
                        cx + (cos(a) * r * 0.88f).toFloat(),
                        cy + (sin(a) * r * 0.88f).toFloat(),
                        tickPaint
                    )
                }
                val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor
                    textSize = r * 0.23f
                    typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                listOf("12" to -90.0, "3" to 0.0, "6" to 90.0, "9" to 180.0).forEach { (label, deg) ->
                    val a = deg * PI / 180.0
                    val nx = cx + (cos(a) * r * 0.73f).toFloat()
                    val ny = cy + (sin(a) * r * 0.73f).toFloat() - (numPaint.descent() + numPaint.ascent()) / 2f
                    canvas.drawText(label, nx, ny, numPaint)
                }
                // Geometric accent dot below 12
                canvas.drawCircle(cx, cy - r * 0.42f, r * 0.045f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor })
            }

            ClockStyle.ANALOG_NEON_SKELETON -> {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.backgroundColor.withAlphaFraction(config.backgroundAlpha)
                }
                canvas.drawCircle(cx, cy, r, fill)

                // Outer neon ring + blur
                val glowRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (r * 0.05f).coerceAtLeast(4f)
                    color = palette.textColor.withAlphaFraction(0.50f)
                    maskFilter = BlurMaskFilter((r * 0.09f).coerceAtLeast(6f), BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawCircle(cx, cy, r * 0.94f, glowRim)

                val mainRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (r * 0.02f).coerceAtLeast(2f)
                    color = palette.textColor
                }
                canvas.drawCircle(cx, cy, r * 0.94f, mainRim)

                // Inner skeleton tech rings
                val dashedRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (r * 0.015f).coerceAtLeast(1.5f)
                    color = palette.accentColor.withAlphaFraction(0.55f)
                    pathEffect = DashPathEffect(floatArrayOf(r * 0.14f, r * 0.08f), 0f)
                }
                canvas.drawCircle(cx, cy, r * 0.62f, dashedRing)
                canvas.drawCircle(cx, cy, r * 0.34f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f
                    color = palette.textColor.withAlphaFraction(0.35f)
                })

                // Luminous indices
                val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
                for (i in 0 until 12) {
                    val a = (i * 30.0 - 90.0) * PI / 180.0
                    val isCardinal = i % 3 == 0
                    tick.color = if (isCardinal) palette.accentColor else palette.textColor.withAlphaFraction(0.75f)
                    tick.strokeWidth = if (isCardinal) (r * 0.042f).coerceAtLeast(3f) else (r * 0.022f).coerceAtLeast(2f)
                    val inner = if (isCardinal) r * 0.72f else r * 0.79f
                    canvas.drawLine(
                        cx + (cos(a) * inner).toFloat(),
                        cy + (sin(a) * inner).toFloat(),
                        cx + (cos(a) * r * 0.88f).toFloat(),
                        cy + (sin(a) * r * 0.88f).toFloat(),
                        tick
                    )
                }
            }

            else -> { // ANALOG_SWISS
                val dialBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx, cy - r * 0.2f, r * 1.2f,
                        lighten(palette.backgroundColor, 0.09f).withAlphaFraction(config.backgroundAlpha),
                        darken(palette.backgroundColor, 0.18f).withAlphaFraction(config.backgroundAlpha),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(cx, cy, r, dialBg)

                val bezel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (r * 0.038f).coerceAtLeast(3f)
                    shader = LinearGradient(
                        cx - r, cy - r, cx + r, cy + r,
                        Color.WHITE.withAlphaFraction(0.42f),
                        palette.textColor.withAlphaFraction(0.16f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(cx, cy, r - bezel.strokeWidth * 0.5f, bezel)

                // 60 minute ticks + 12 luminous hour batons
                val minTick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor.withAlphaFraction(0.35f)
                    strokeWidth = (r * 0.011f).coerceAtLeast(1.2f)
                }
                val hourBaton = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor
                    strokeCap = Paint.Cap.ROUND
                }
                for (i in 0 until 60) {
                    val a = (i * 6.0 - 90.0) * PI / 180.0
                    if (i % 5 == 0) {
                        hourBaton.strokeWidth = if (i % 15 == 0) (r * 0.044f).coerceAtLeast(3.5f) else (r * 0.028f).coerceAtLeast(2.2f)
                        val inner = if (i % 15 == 0) r * 0.72f else r * 0.77f
                        canvas.drawLine(
                            cx + (cos(a) * inner).toFloat(),
                            cy + (sin(a) * inner).toFloat(),
                            cx + (cos(a) * r * 0.89f).toFloat(),
                            cy + (sin(a) * r * 0.89f).toFloat(),
                            hourBaton
                        )
                    } else {
                        canvas.drawLine(
                            cx + (cos(a) * r * 0.84f).toFloat(),
                            cy + (sin(a) * r * 0.84f).toFloat(),
                            cx + (cos(a) * r * 0.89f).toFloat(),
                            cy + (sin(a) * r * 0.89f).toFloat(),
                            minTick
                        )
                    }
                }
            }
        }
    }

    private fun drawAnalogHourHand(
        canvas: Canvas, cx: Float, cy: Float, r: Float, style: ClockStyle, palette: ResolvedPalette
    ) {
        when (style) {
            ClockStyle.ANALOG_MINIMAL_LUX -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor
                    strokeWidth = (r * 0.032f).coerceAtLeast(2.4f)
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(cx, cy, cx, cy - r * 0.48f, p)
            }
            ClockStyle.ANALOG_SCALLOP -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.accentColor
                    strokeWidth = (r * 0.145f).coerceAtLeast(9f)
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(cx, cy, cx, cy - r * 0.46f, p)
            }
            ClockStyle.ANALOG_BAUHAUS -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor
                    strokeWidth = (r * 0.075f).coerceAtLeast(5f)
                    strokeCap = Paint.Cap.BUTT
                }
                canvas.drawLine(cx, cy + r * 0.10f, cx, cy - r * 0.50f, p)
            }
            ClockStyle.ANALOG_NEON_SKELETON -> {
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor.withAlphaFraction(0.65f)
                    strokeWidth = (r * 0.08f).coerceAtLeast(5f)
                    strokeCap = Paint.Cap.ROUND
                    maskFilter = BlurMaskFilter((r * 0.06f).coerceAtLeast(4f), BlurMaskFilter.Blur.NORMAL)
                }
                val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    strokeWidth = (r * 0.038f).coerceAtLeast(2.5f)
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(cx, cy + r * 0.08f, cx, cy - r * 0.50f, glow)
                canvas.drawLine(cx, cy + r * 0.08f, cx, cy - r * 0.50f, core)
            }
            else -> { // Swiss tapered sword hand
                val path = Path().apply {
                    moveTo(cx - r * 0.042f, cy + r * 0.10f)
                    lineTo(cx - r * 0.032f, cy - r * 0.46f)
                    lineTo(cx, cy - r * 0.55f)
                    lineTo(cx + r * 0.032f, cy - r * 0.46f)
                    lineTo(cx + r * 0.042f, cy + r * 0.10f)
                    close()
                }
                canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.textColor })
            }
        }
    }

    private fun drawAnalogMinuteHand(
        canvas: Canvas, cx: Float, cy: Float, r: Float, style: ClockStyle, palette: ResolvedPalette
    ) {
        when (style) {
            ClockStyle.ANALOG_MINIMAL_LUX -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor
                    strokeWidth = (r * 0.024f).coerceAtLeast(1.8f)
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(cx, cy, cx, cy - r * 0.76f, p)
                canvas.drawCircle(cx, cy, r * 0.045f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor })
            }
            ClockStyle.ANALOG_SCALLOP -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor
                    strokeWidth = (r * 0.10f).coerceAtLeast(6.5f)
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(cx, cy, cx, cy - r * 0.70f, p)
                canvas.drawCircle(cx, cy, r * 0.095f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor })
                canvas.drawCircle(cx, cy, r * 0.045f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.backgroundColor })
            }
            ClockStyle.ANALOG_BAUHAUS -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor
                    strokeWidth = (r * 0.048f).coerceAtLeast(3.5f)
                    strokeCap = Paint.Cap.BUTT
                }
                canvas.drawLine(cx, cy + r * 0.12f, cx, cy - r * 0.74f, p)
                canvas.drawCircle(cx, cy, r * 0.065f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor })
            }
            ClockStyle.ANALOG_NEON_SKELETON -> {
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.accentColor.withAlphaFraction(0.70f)
                    strokeWidth = (r * 0.055f).coerceAtLeast(4f)
                    strokeCap = Paint.Cap.ROUND
                    maskFilter = BlurMaskFilter((r * 0.06f).coerceAtLeast(4f), BlurMaskFilter.Blur.NORMAL)
                }
                val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.textColor
                    strokeWidth = (r * 0.026f).coerceAtLeast(2f)
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(cx, cy + r * 0.10f, cx, cy - r * 0.74f, glow)
                canvas.drawLine(cx, cy + r * 0.10f, cx, cy - r * 0.74f, core)
                canvas.drawCircle(cx, cy, r * 0.065f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.textColor })
            }
            else -> { // Swiss tapered minute hand
                val path = Path().apply {
                    moveTo(cx - r * 0.032f, cy + r * 0.12f)
                    lineTo(cx - r * 0.022f, cy - r * 0.68f)
                    lineTo(cx, cy - r * 0.78f)
                    lineTo(cx + r * 0.022f, cy - r * 0.68f)
                    lineTo(cx + r * 0.032f, cy + r * 0.12f)
                    close()
                }
                canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.textColor })
                canvas.drawCircle(cx, cy, r * 0.06f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.textColor })
            }
        }
    }

    private fun drawAnalogSecondHand(
        canvas: Canvas, cx: Float, cy: Float, r: Float, style: ClockStyle, palette: ResolvedPalette
    ) {
        val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentColor
            strokeWidth = (r * 0.018f).coerceAtLeast(1.8f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx, cy + r * 0.20f, cx, cy - r * 0.80f, secPaint)
        canvas.drawCircle(cx, cy, r * 0.042f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor })
        if (style == ClockStyle.ANALOG_SWISS) {
            canvas.drawCircle(cx, cy - r * 0.62f, r * 0.032f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor })
        }
    }

    private fun createScallopPath(cx: Float, cy: Float, radius: Float): Path {
        val path = Path()
        val steps = 180
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * 2.0 * PI
            val r = radius * (0.91 + 0.09 * cos(12.0 * theta)).toFloat()
            val x = cx + (r * cos(theta)).toFloat()
            val y = cy + (r * sin(theta)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun extractHourMinute(cal: Calendar, use24Hour: Boolean): Pair<String, String> {
        val rawHour = if (use24Hour) {
            cal.get(Calendar.HOUR_OF_DAY)
        } else {
            val h = cal.get(Calendar.HOUR)
            if (h == 0) 12 else h
        }
        val min = cal.get(Calendar.MINUTE)
        return String.format(Locale.US, "%02d", rawHour) to String.format(Locale.US, "%02d", min)
    }

    private fun formatTimeString(cal: Calendar, use24Hour: Boolean): String {
        val (hh, mm) = extractHourMinute(cal, use24Hour)
        return "$hh:$mm"
    }

    private fun formatAmPm(cal: Calendar): String =
        if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"

    private fun blendColors(c1: Int, c2: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val inv = 1f - r
        return Color.rgb(
            (Color.red(c1) * inv + Color.red(c2) * r).toInt(),
            (Color.green(c1) * inv + Color.green(c2) * r).toInt(),
            (Color.blue(c1) * inv + Color.blue(c2) * r).toInt()
        )
    }

    private fun darken(color: Int, factor: Float): Int = blendColors(color, Color.BLACK, factor)
    private fun lighten(color: Int, factor: Float): Int = blendColors(color, Color.WHITE, factor)
}
