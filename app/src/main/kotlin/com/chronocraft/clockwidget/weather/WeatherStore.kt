package com.chronocraft.clockwidget.weather

import android.content.Context

object WeatherStore {
    private const val PREFS = "chronocraft_weather"
    private const val KEY_SETTINGS = "weather_settings"
    private const val KEY_CACHED_DATA = "weather_cached_data"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun saveSettings(context: Context, settings: WeatherSettings) {
        prefs(context).edit().putString(KEY_SETTINGS, settings.toJson()).apply()
    }

    fun getSettings(context: Context): WeatherSettings {
        return WeatherSettings.fromJson(prefs(context).getString(KEY_SETTINGS, null))
    }

    fun saveCachedWeather(context: Context, data: WeatherData) {
        prefs(context).edit().putString(KEY_CACHED_DATA, data.toJson()).apply()
    }

    fun getCachedWeather(context: Context): WeatherData? {
        return WeatherData.fromJson(prefs(context).getString(KEY_CACHED_DATA, null))
    }
}
