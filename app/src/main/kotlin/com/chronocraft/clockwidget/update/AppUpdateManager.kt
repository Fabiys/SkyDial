package com.chronocraft.clockwidget.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.chronocraft.clockwidget.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class UpdateSettings(
    val githubRepo: String = DEFAULT_GITHUB_REPO
) {
    companion object {
        const val DEFAULT_GITHUB_REPO = "Fabiys/SkyDial"
    }
}

data class ReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String,
    val sourceName: String
) {
    val isNewerThanInstalled: Boolean
        get() = compareSemVer(versionName, BuildConfig.VERSION_NAME) > 0

    companion object {
        fun compareSemVer(remote: String, local: String): Int {
            val r = remote.removePrefix("v").removePrefix("V").split(".")
                .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
            val l = local.removePrefix("v").removePrefix("V").split(".")
                .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
            val maxLen = maxOf(r.size, l.size)
            for (i in 0 until maxLen) {
                val rv = r.getOrElse(i) { 0 }
                val lv = l.getOrElse(i) { 0 }
                if (rv != lv) return rv.compareTo(lv)
            }
            return 0
        }
    }
}

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val release: ReleaseInfo) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object UpdateStore {
    private const val PREFS = "chronocraft_updates"
    private const val KEY_GITHUB_REPO = "github_repo"
    private const val KEY_LAST_BG_CHECK = "last_bg_check_ms"
    private const val KEY_LAST_NOTIFIED_CODE = "last_notified_code"
    private const val KEY_LAST_NOTIFIED_NAME = "last_notified_name"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun saveSettings(context: Context, settings: UpdateSettings) {
        prefs(context).edit()
            .putString(KEY_GITHUB_REPO, settings.githubRepo.trim().ifBlank { UpdateSettings.DEFAULT_GITHUB_REPO })
            .apply()
    }

    fun getSettings(context: Context): UpdateSettings {
        val p = prefs(context)
        return UpdateSettings(
            githubRepo = p.getString(KEY_GITHUB_REPO, UpdateSettings.DEFAULT_GITHUB_REPO)
                ?.ifBlank { UpdateSettings.DEFAULT_GITHUB_REPO }
                ?: UpdateSettings.DEFAULT_GITHUB_REPO
        )
    }

    fun getLastBgCheckMillis(context: Context): Long =
        prefs(context).getLong(KEY_LAST_BG_CHECK, 0L)

    fun setLastBgCheckMillis(context: Context, timeMs: Long) {
        prefs(context).edit().putLong(KEY_LAST_BG_CHECK, timeMs).apply()
    }

    fun getLastNotifiedVersionCode(context: Context): Int =
        prefs(context).getInt(KEY_LAST_NOTIFIED_CODE, 0)

    fun getLastNotifiedVersionName(context: Context): String =
        prefs(context).getString(KEY_LAST_NOTIFIED_NAME, "") ?: ""

    fun setLastNotifiedVersion(context: Context, code: Int, name: String) {
        prefs(context).edit()
            .putInt(KEY_LAST_NOTIFIED_CODE, code)
            .putString(KEY_LAST_NOTIFIED_NAME, name)
            .apply()
    }
}

object AppUpdateManager {

    suspend fun checkForUpdate(settings: UpdateSettings): UpdateCheckResult = withContext(Dispatchers.IO) {
        checkGithubUpdate(settings.githubRepo)
    }

    private fun checkGithubUpdate(repoInput: String): UpdateCheckResult {
        val repo = repoInput.trim()
            .removePrefix("https://github.com/")
            .trim('/')
            .ifBlank { UpdateSettings.DEFAULT_GITHUB_REPO }
        if (!repo.contains("/")) {
            return UpdateCheckResult.Error("Укажите репозиторий в формате owner/repo (например, Fabiys/SkyDial)")
        }
        return try {
            val urlStr = "https://api.github.com/repos/$repo/releases/latest"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "SkyDial-Android")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return UpdateCheckResult.Error("GitHub ответил HTTP $code — проверьте подключение к интернету и наличие релизов")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").removePrefix("v").removePrefix("V")
            val notes = json.optString("body", "Новый релиз SkyDial на GitHub").ifBlank { "Новый релиз SkyDial на GitHub" }
            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "")
                        break
                    }
                }
            }
            if (apkUrl.isBlank()) {
                return UpdateCheckResult.Error("В последнем релизе GitHub ($tag) не найден .apk файл")
            }
            val parsedCode = parseVersionCodeFromTag(tag)
            val release = ReleaseInfo(
                versionCode = parsedCode,
                versionName = tag.ifBlank { "latest" },
                apkUrl = apkUrl,
                changelog = notes,
                sourceName = "GitHub ($repo)"
            )
            if (release.isNewerThanInstalled) {
                UpdateCheckResult.UpdateAvailable(release)
            } else {
                UpdateCheckResult.UpToDate(release)
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error("Ошибка подключения к GitHub: ${e.localizedMessage ?: "нет сети"}")
        }
    }

    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "SkyDial-update.apk")
            if (outFile.exists()) outFile.delete()

            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return@withContext Result.failure(IllegalStateException("HTTP ${conn.responseCode} при скачивании APK"))
            }
            val totalBytes = conn.contentLengthLong.coerceAtLeast(-1L)
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }
            conn.disconnect()
            onProgress(1f)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun installApk(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun parseVersionCodeFromTag(tag: String): Int {
        val parts = tag.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        if (parts.isEmpty()) return 0
        val major = parts.getOrElse(0) { 0 }
        val minor = parts.getOrElse(1) { 0 }
        val patch = parts.getOrElse(2) { 0 }
        return major * 10000 + minor * 100 + patch
    }
}
