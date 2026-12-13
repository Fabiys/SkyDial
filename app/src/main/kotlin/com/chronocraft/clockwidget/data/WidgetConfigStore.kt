package com.chronocraft.clockwidget.data

import android.content.Context
import com.chronocraft.clockwidget.model.ClockStyle
import com.chronocraft.clockwidget.model.ClockWidgetConfig

object WidgetConfigStore {
    private const val PREFS_NAME = "chronocraft_widget_configs"
    private const val KEY_WIDGET_PREFIX = "widget_"
    private const val KEY_PENDING_PIN_CONFIG = "pending_pin_config"
    private const val KEY_LAST_EDITED_CONFIG = "last_edited_config"
    private const val KEY_LAST_ACTIVE_WIDGET_ID = "last_active_widget_id"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveWidgetConfig(context: Context, appWidgetId: Int, config: ClockWidgetConfig) {
        prefs(context).edit()
            .putString(KEY_WIDGET_PREFIX + appWidgetId, config.toJson())
            .putString(KEY_LAST_EDITED_CONFIG, config.toJson())
            .putInt(KEY_LAST_ACTIVE_WIDGET_ID, appWidgetId)
            .apply()
    }

    fun getWidgetConfig(context: Context, appWidgetId: Int): ClockWidgetConfig {
        val raw = prefs(context).getString(KEY_WIDGET_PREFIX + appWidgetId, null)
        return ClockWidgetConfig.fromJson(raw)
            ?: consumePendingPinConfig(context, appWidgetId)
            ?: getLastEditedConfig(context)
    }

    fun hasExplicitConfig(context: Context, appWidgetId: Int): Boolean {
        return prefs(context).contains(KEY_WIDGET_PREFIX + appWidgetId)
    }

    fun deleteWidgetConfig(context: Context, appWidgetId: Int) {
        prefs(context).edit().remove(KEY_WIDGET_PREFIX + appWidgetId).apply()
    }

    fun savePendingPinConfig(context: Context, config: ClockWidgetConfig) {
        prefs(context).edit()
            .putString(KEY_PENDING_PIN_CONFIG, config.toJson())
            .putString(KEY_LAST_EDITED_CONFIG, config.toJson())
            .apply()
    }

    fun consumePendingPinConfig(context: Context, appWidgetId: Int): ClockWidgetConfig? {
        val p = prefs(context)
        val raw = p.getString(KEY_PENDING_PIN_CONFIG, null) ?: return null
        val config = ClockWidgetConfig.fromJson(raw) ?: return null
        p.edit()
            .putString(KEY_WIDGET_PREFIX + appWidgetId, config.toJson())
            .putInt(KEY_LAST_ACTIVE_WIDGET_ID, appWidgetId)
            .remove(KEY_PENDING_PIN_CONFIG)
            .apply()
        return config
    }

    fun getActiveHomeWidgetConfig(context: Context): ClockWidgetConfig {
        val mgr = android.appwidget.AppWidgetManager.getInstance(context.applicationContext)
        val ids = mgr.getAppWidgetIds(
            android.content.ComponentName(
                context.applicationContext,
                com.chronocraft.clockwidget.widget.ClockWidgetProvider::class.java
            )
        )
        if (ids.isNotEmpty()) {
            val p = prefs(context)
            val lastActiveId = p.getInt(KEY_LAST_ACTIVE_WIDGET_ID, -1)
            if (lastActiveId in ids) {
                ClockWidgetConfig.fromJson(p.getString(KEY_WIDGET_PREFIX + lastActiveId, null))?.let {
                    return it
                }
            }
            for (id in ids.reversed()) {
                ClockWidgetConfig.fromJson(p.getString(KEY_WIDGET_PREFIX + id, null))?.let {
                    return it
                }
            }
        }
        return getLastEditedConfig(context)
    }

    fun saveLastEditedConfig(context: Context, config: ClockWidgetConfig) {
        prefs(context).edit().putString(KEY_LAST_EDITED_CONFIG, config.toJson()).apply()
    }

    fun getLastEditedConfig(context: Context): ClockWidgetConfig {
        val raw = prefs(context).getString(KEY_LAST_EDITED_CONFIG, null)
        return ClockWidgetConfig.fromJson(raw) ?: ClockStyle.MATERIAL_YOU.defaultConfig()
    }
}
