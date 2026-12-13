package com.chronocraft.clockwidget.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.chronocraft.clockwidget.MainActivity
import com.chronocraft.clockwidget.R

/**
 * Checks for new SkyDial releases on GitHub Releases in the background
 * and posts a single local Android push notification per new version.
 */
object UpdateNotifier {

    private const val CHANNEL_ID = "skydial_updates"
    private const val NOTIFICATION_ID = 4207
    private const val CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L // 6 hours

    suspend fun checkAndNotifyIfDue(context: Context, forceCheck: Boolean = false): ReleaseInfo? {
        val now = System.currentTimeMillis()
        if (!forceCheck && (now - UpdateStore.getLastBgCheckMillis(context)) < CHECK_INTERVAL_MS) {
            return null
        }
        UpdateStore.setLastBgCheckMillis(context, now)

        val settings = UpdateStore.getSettings(context)
        val result = AppUpdateManager.checkForUpdate(settings)
        if (result is UpdateCheckResult.UpdateAvailable) {
            val rel = result.release
            val lastNotified = UpdateStore.getLastNotifiedVersionCode(context)
            if (rel.versionCode > lastNotified || (rel.versionCode == 0 && rel.versionName != UpdateStore.getLastNotifiedVersionName(context))) {
                showUpdateNotification(context, rel)
                UpdateStore.setLastNotifiedVersion(context, rel.versionCode, rel.versionName)
            }
            return rel
        }
        return null
    }

    fun showUpdateNotification(context: Context, release: ReleaseInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val openUpdateIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_INITIAL_TAB, 3)
        }
        val pi = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openUpdateIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val summary = release.changelog.lineSequence().firstOrNull()?.take(120)
            ?: "Нажмите, чтобы скачать и установить новую версию"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Доступно обновление SkyDial v${release.versionName}")
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(release.changelog.take(320)))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Notification permission revoked by user
        }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Обновления SkyDial",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Уведомления о выходе новых версий SkyDial на GitHub"
                }
                nm.createNotificationChannel(ch)
            }
        }
    }
}
