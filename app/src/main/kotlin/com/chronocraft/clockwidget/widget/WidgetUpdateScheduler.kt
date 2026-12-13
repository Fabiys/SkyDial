package com.chronocraft.clockwidget.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.chronocraft.clockwidget.data.WidgetConfigStore
import com.chronocraft.clockwidget.model.ClockRenderMode

object WidgetUpdateScheduler {
    const val ACTION_MINUTE_TICK = "com.chronocraft.clockwidget.ACTION_MINUTE_TICK"
    const val ACTION_CHECK_UPDATE = "com.chronocraft.clockwidget.ACTION_CHECK_UPDATE"
    private const val REQUEST_CODE_TICK = 4201
    private const val REQUEST_CODE_UPDATE_CHECK = 4202

    fun syncSchedule(context: Context) {
        val appContext = context.applicationContext
        schedulePeriodicUpdateCheck(appContext)
        val manager = AppWidgetManager.getInstance(appContext)
        val ids = manager.getAppWidgetIds(ComponentName(appContext, ClockWidgetProvider::class.java))

        val needsMinuteTick = ids.any { id ->
            val config = WidgetConfigStore.getWidgetConfig(appContext, id)
            when {
                config.showWeeklyWeather -> true
                config.style.renderMode == ClockRenderMode.PROCEDURAL_CANVAS -> true
                config.style.renderMode == ClockRenderMode.NATIVE_DIGITAL -> true
                else -> Build.VERSION.SDK_INT < Build.VERSION_CODES.S
            }
        }

        if (needsMinuteTick) {
            scheduleNextMinute(appContext)
            ClockTickService.ensureRunning(appContext)
        } else {
            cancel(appContext)
            ClockTickService.stop(appContext)
        }
    }

    private fun scheduleNextMinute(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context)
        val now = System.currentTimeMillis()
        val nextMinute = ((now / 60_000L) + 1L) * 60_000L + 150L

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pendingIntent)
                } else {
                    alarmManager.setWindow(AlarmManager.RTC, nextMinute, 5_000L, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setWindow(AlarmManager.RTC, nextMinute, 10_000L, pendingIntent)
        }
    }

    fun schedulePeriodicUpdateCheck(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appContext, ClockWidgetProvider::class.java).apply {
            action = ACTION_CHECK_UPDATE
        }
        val pi = PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE_UPDATE_CHECK,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val intervalMs = 3L * 60L * 60L * 1000L // every 3 hours
        val triggerAt = System.currentTimeMillis() + intervalMs
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            intervalMs,
            pi
        )
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context))
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ClockWidgetProvider::class.java).apply {
            action = ACTION_MINUTE_TICK
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_TICK,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
