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
        "deskclock", "clock", "alarm", "sleep", "timely", "amdroid", "wake", "alarmy",
        "chronocraft", "miui", "xiaomi", "samsung", "oneplus", "oppo", "huawei",
        "realme", "fossify", "simplemobiletools"
    )

    private fun isKnownClockPackage(pkg: String?): Boolean {
        if (pkg.isNullOrBlank()) return false
        val low = pkg.lowercase(Locale.US)
        return clockKeywords.any { low.contains(it) }
    }

    @Suppress("DEPRECATION")
    private fun readSystemFormattedAlarm(context: Context): String? {
        val cr = context.contentResolver
        val candidates = listOfNotNull(
            runCatching { Settings.System.getString(cr, Settings.System.NEXT_ALARM_FORMATTED) }.getOrNull(),
            runCatching { Settings.System.getString(cr, "next_alarm_clock_formatted") }.getOrNull(),
            runCatching { Settings.Global.getString(cr, "next_alarm_formatted") }.getOrNull(),
            runCatching { Settings.Secure.getString(cr, "next_alarm_formatted") }.getOrNull()
        )
        return candidates
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() && !it.contains("00:00") }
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
            resolved != null ->
                "Активный будильник: $resolved"
            info != null -> {
                val cal = Calendar.getInstance().apply { timeInMillis = info.triggerTime }
                val t = SimpleDateFormat("HH:mm", ruLocale).format(cal.time)
                "Перекрыт системным $t (${pkg ?: "другое приложение"})"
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

            // Some non-clock apps (Tasker/Calendar/Health) schedule a fake 00:00 AlarmClockInfo
            // at midnight, which happens BEFORE tomorrow's real alarm (e.g. 06:20).
            val looksFakeMidnight = isMidnight && (pkg == null || !isKnownClockPackage(pkg))
            if (looksFakeMidnight) {
                if (!sysFormatted.isNullOrBlank()) {
                    return sysFormatted
                }
                return null
            }

            // If a non-clock app scheduled an alarm but system formatted alarm has the real clock alarm, prefer it
            if (pkg != null && !isKnownClockPackage(pkg) && !sysFormatted.isNullOrBlank()) {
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

        if (!sysFormatted.isNullOrBlank()) {
            return sysFormatted
        }
        return null
    }

    fun formatWithIcon(timeText: String, iconStyle: AlarmIconStyle): String {
        return if (iconStyle.glyph.isBlank()) timeText else "${iconStyle.glyph} $timeText"
    }
}
