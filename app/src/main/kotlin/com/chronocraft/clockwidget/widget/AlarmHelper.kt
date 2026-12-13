package com.chronocraft.clockwidget.widget

import android.app.AlarmManager
import android.content.Context
import android.provider.Settings
import com.chronocraft.clockwidget.model.AlarmIconStyle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object AlarmHelper {
    private val ruLocale = Locale.forLanguageTag("ru-RU")

    private val clockKeywords = listOf(
        "deskclock", "clock", "alarm", "sleep", "timely", "amdroid", "wake", "alarmy", "chronocraft"
    )

    private fun isKnownClockPackage(pkg: String?): Boolean {
        if (pkg.isNullOrBlank()) return false
        val low = pkg.lowercase(Locale.US)
        return clockKeywords.any { low.contains(it) }
    }

    @Suppress("DEPRECATION")
    private fun readSystemFormattedAlarm(context: Context): String? {
        return try {
            val raw = Settings.System.getString(
                context.contentResolver,
                Settings.System.NEXT_ALARM_FORMATTED
            )?.trim()
            if (raw.isNullOrBlank()) null else raw
        } catch (_: Exception) {
            null
        }
    }

    fun getNextAlarmLabel(context: Context, iconStyle: AlarmIconStyle = AlarmIconStyle.ALARM_CLOCK): String? {
        val rawTime = resolveRawNextAlarmTime(context) ?: return null
        return formatWithIcon(rawTime, iconStyle)
    }

    fun getAlarmDiagnostic(context: Context): String {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val info = am?.nextAlarmClock
        val pkg = info?.showIntent?.creatorPackage
        val resolved = resolveRawNextAlarmTime(context)
        return when {
            resolved != null && !pkg.isNullOrBlank() && isKnownClockPackage(pkg) ->
                "Активный будильник: $resolved"
            resolved != null ->
                "Активный будильник: $resolved"
            info != null -> {
                val cal = Calendar.getInstance().apply { timeInMillis = info.triggerTime }
                val t = SimpleDateFormat("HH:mm", ruLocale).format(cal.time)
                "Пропущен системный $t (${pkg ?: "другое приложение"}) — нет будильника в Часах"
            }
            else -> "Будильник не установлен"
        }
    }

    private fun resolveRawNextAlarmTime(context: Context): String? {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
        val info = am.nextAlarmClock
        val sysFormatted = readSystemFormattedAlarm(context)

        if (info != null && info.triggerTime > 0L) {
            val now = Calendar.getInstance()
            val alarm = Calendar.getInstance().apply { timeInMillis = info.triggerTime }
            val hour = alarm.get(Calendar.HOUR_OF_DAY)
            val minute = alarm.get(Calendar.MINUTE)
            val pkg = info.showIntent?.creatorPackage
            val isMidnight = (hour == 0 && minute == 0)

            // Xiaomi / HyperOS / Samsung / Tasker / Calendar apps often schedule a fake
            // 00:00 AlarmClockInfo for midnight resets, hiding the real DeskClock alarm.
            val looksFakeMidnight = isMidnight && (pkg == null || !isKnownClockPackage(pkg))
            if (looksFakeMidnight) {
                if (!sysFormatted.isNullOrBlank() && !sysFormatted.contains("00:00")) {
                    return sysFormatted
                }
                return null
            }

            // If another non-clock app scheduled an alarm, prefer Settings.System.NEXT_ALARM_FORMATTED
            // when available (MIUI DeskClock populates it directly).
            if (pkg != null && !isKnownClockPackage(pkg) && !sysFormatted.isNullOrBlank() && !sysFormatted.contains("00:00")) {
                return sysFormatted
            }

            val diffHours = (info.triggerTime - now.timeInMillis) / (1000L * 60L * 60L)
            val timePart = SimpleDateFormat("HH:mm", ruLocale).format(alarm.time)
            return if (diffHours < 24L) {
                timePart
            } else {
                val dayPart = SimpleDateFormat("EEE", ruLocale).format(alarm.time)
                    .replace(".", "")
                    .uppercase(ruLocale)
                "$dayPart $timePart"
            }
        }

        if (!sysFormatted.isNullOrBlank() && !sysFormatted.contains("00:00")) {
            return sysFormatted
        }
        return null
    }

    fun formatWithIcon(timeText: String, iconStyle: AlarmIconStyle): String {
        return if (iconStyle.glyph.isBlank()) timeText else "${iconStyle.glyph} $timeText"
    }
}
