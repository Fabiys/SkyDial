package com.chronocraft.clockwidget.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.chronocraft.clockwidget.R
import com.chronocraft.clockwidget.model.AlarmIconStyle
import com.chronocraft.clockwidget.weather.WeatherData

object MonoIconResolver {

    @DrawableRes
    fun weatherDrawable(weather: WeatherData): Int = when (weather.conditionCode) {
        "clear" -> if (weather.isDay) R.drawable.ic_mono_weather_sun else R.drawable.ic_mono_weather_moon
        "partly-cloudy" -> if (weather.isDay) R.drawable.ic_mono_weather_partly else R.drawable.ic_mono_weather_cloud
        "cloudy", "overcast" -> R.drawable.ic_mono_weather_cloud
        "fog" -> R.drawable.ic_mono_weather_fog
        "drizzle", "light-rain", "rain", "moderate-rain", "heavy-rain", "continuous-heavy-rain", "showers" -> R.drawable.ic_mono_weather_rain
        "wet-snow", "light-snow", "snow", "snow-showers" -> R.drawable.ic_mono_weather_snow
        "hail", "thunderstorm", "thunderstorm-with-rain", "thunderstorm-with-hail" -> R.drawable.ic_mono_weather_storm
        else -> if (weather.isDay) R.drawable.ic_mono_weather_partly else R.drawable.ic_mono_weather_cloud
    }

    @DrawableRes
    fun alarmDrawable(style: AlarmIconStyle): Int? = when (style) {
        AlarmIconStyle.MONO_ALARM -> R.drawable.ic_mono_alarm_clock
        AlarmIconStyle.MONO_BELL -> R.drawable.ic_mono_alarm_bell
        AlarmIconStyle.MONO_BOLT -> R.drawable.ic_mono_alarm_bolt
        AlarmIconStyle.MONO_STAR -> R.drawable.ic_mono_alarm_star
        AlarmIconStyle.MONO_MOON -> R.drawable.ic_mono_weather_moon
        else -> null
    }

    fun drawTintedIcon(
        canvas: Canvas,
        context: Context,
        @DrawableRes resId: Int,
        left: Float,
        top: Float,
        sizePx: Float,
        tintColor: Int
    ) {
        val drawable = ContextCompat.getDrawable(context, resId)?.mutate() ?: return
        drawable.colorFilter = PorterDuffColorFilter(tintColor, PorterDuff.Mode.SRC_IN)
        drawable.setBounds(
            left.toInt(),
            top.toInt(),
            (left + sizePx).toInt(),
            (top + sizePx).toInt()
        )
        drawable.draw(canvas)
    }

    fun renderTintedBitmap(
        context: Context,
        @DrawableRes resId: Int,
        sizePx: Int,
        tintColor: Int
    ): Bitmap? {
        val drawable = ContextCompat.getDrawable(context, resId)?.mutate() ?: return null
        val s = sizePx.coerceAtLeast(16)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.colorFilter = PorterDuffColorFilter(tintColor, PorterDuff.Mode.SRC_IN)
        drawable.setBounds(0, 0, s, s)
        drawable.draw(canvas)
        return bmp
    }
}
