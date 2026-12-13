package com.chronocraft.clockwidget.ui.studio

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chronocraft.clockwidget.BuildConfig
import com.chronocraft.clockwidget.R
import com.chronocraft.clockwidget.ui.components.AuroraGlassCard
import com.chronocraft.clockwidget.ui.components.HolographicCard
import com.chronocraft.clockwidget.ui.theme.AuraCyan
import com.chronocraft.clockwidget.ui.theme.AuraLime
import com.chronocraft.clockwidget.ui.theme.AuraMint
import com.chronocraft.clockwidget.ui.theme.DarkInk
import com.chronocraft.clockwidget.update.AppUpdateManager
import com.chronocraft.clockwidget.update.ReleaseInfo
import com.chronocraft.clockwidget.update.UpdateCheckResult
import com.chronocraft.clockwidget.update.UpdateSettings
import com.chronocraft.clockwidget.update.UpdateStore
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun UpdateTabContent(
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var settings by remember { mutableStateOf(UpdateStore.getSettings(context)) }
    var githubRepoDraft by remember { mutableStateOf(settings.githubRepo) }

    var isChecking by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var foundRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var isUpToDate by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Нажмите «Обновить приложение», чтобы проверить свежую версию на GitHub") }

    fun saveAndGetSettings(): UpdateSettings {
        val next = UpdateSettings(
            githubRepo = githubRepoDraft.trim().ifBlank { UpdateSettings.DEFAULT_GITHUB_REPO }
        )
        settings = next
        githubRepoDraft = next.githubRepo
        UpdateStore.saveSettings(context, next)
        return next
    }

    fun triggerCheck(autoInstallIfNewer: Boolean = false) {
        val currentSettings = saveAndGetSettings()
        scope.launch {
            isChecking = true
            isUpToDate = false
            statusMessage = "Проверяю релизы на GitHub..."
            when (val res = AppUpdateManager.checkForUpdate(currentSettings)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    foundRelease = res.release
                    isUpToDate = false
                    statusMessage = "Доступна новая версия SkyDial v${res.release.versionName}"
                    if (autoInstallIfNewer) {
                        isChecking = false
                        if (!AppUpdateManager.canInstallPackages(context)) {
                            onShowMessage("Разрешите установку APK из SkyDial и повторите")
                            AppUpdateManager.openInstallPermissionSettings(context)
                            return@launch
                        }
                        isDownloading = true
                        downloadProgress = 0.05f
                        statusMessage = "Скачивание SkyDial v${res.release.versionName} с GitHub..."
                        val dl = AppUpdateManager.downloadApk(context, res.release.apkUrl) { p ->
                            downloadProgress = p
                        }
                        isDownloading = false
                        dl.onSuccess { file ->
                            statusMessage = "APK загружен — открываю установщик Android"
                            AppUpdateManager.installApk(context, file)
                        }.onFailure { err ->
                            statusMessage = "Ошибка загрузки APK: ${err.localizedMessage}"
                        }
                        return@launch
                    }
                }

                is UpdateCheckResult.UpToDate -> {
                    foundRelease = res.release
                    isUpToDate = true
                    statusMessage = "Установлена актуальная версия SkyDial v${BuildConfig.VERSION_NAME}"
                }

                is UpdateCheckResult.Error -> {
                    foundRelease = null
                    isUpToDate = false
                    statusMessage = res.message
                }
            }
            isChecking = false
        }
    }

    fun downloadAndInstall(release: ReleaseInfo) {
        if (!AppUpdateManager.canInstallPackages(context)) {
            onShowMessage("Выдайте разрешение на установку приложений для SkyDial")
            AppUpdateManager.openInstallPermissionSettings(context)
            return
        }
        scope.launch {
            isDownloading = true
            downloadProgress = 0.05f
            statusMessage = "Скачиваю SkyDial v${release.versionName}..."
            val res = AppUpdateManager.downloadApk(context, release.apkUrl) { p ->
                downloadProgress = p
            }
            isDownloading = false
            res.onSuccess { file ->
                statusMessage = "Готово! Запускаю установку обновления..."
                AppUpdateManager.installApk(context, file)
            }.onFailure { err ->
                statusMessage = "Ошибка загрузки: ${err.localizedMessage}"
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Header
        item {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = "Обновление",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Прямое обновление SkyDial из GitHub Releases",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
        }

        // Branded SkyDial Hero Update Card
        item {
            HolographicCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Official SkyDial App Icon Badge
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFF0A1026), Color(0xFF152248)))
                                )
                                .border(1.5.dp, DarkInk.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_skydial_foreground),
                                contentDescription = "SkyDial",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "SkyDial",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkInk
                                )
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = DarkInk.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkInk,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkInk.copy(alpha = 0.82f)
                            )
                        }
                    }

                    if (isDownloading) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { downloadProgress.coerceIn(0f, 1f) },
                            color = DarkInk,
                            trackColor = DarkInk.copy(alpha = 0.18f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                    }

                    foundRelease?.let { rel ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DarkInk.copy(alpha = 0.10f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Что нового в v${rel.versionName}:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkInk
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = rel.changelog,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkInk.copy(alpha = 0.84f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            val rel = foundRelease
                            if (rel != null && rel.isNewerThanInstalled) {
                                downloadAndInstall(rel)
                            } else {
                                triggerCheck(autoInstallIfNewer = true)
                            }
                        },
                        enabled = !isChecking && !isDownloading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkInk,
                            contentColor = AuraLime
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isChecking || isDownloading) {
                            CircularProgressIndicator(
                                color = AuraLime,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isUpToDate) Icons.Rounded.CheckCircle else Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                isDownloading -> "Загрузка ${(downloadProgress * 100).roundToInt()}%..."
                                isChecking -> "Проверка обновлений..."
                                foundRelease?.isNewerThanInstalled == true -> "Установить SkyDial v${foundRelease?.versionName}"
                                isUpToDate -> "Проверить ещё раз"
                                else -> "Обновить приложение"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Compact 2-column Status Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UpdateInfoTile(
                    label = "Установлена",
                    value = "v${BuildConfig.VERSION_NAME}",
                    caption = "Сборка #${BuildConfig.VERSION_CODE}",
                    accent = AuraLime,
                    modifier = Modifier.weight(1f)
                )
                UpdateInfoTile(
                    label = "GitHub Releases",
                    value = when {
                        isDownloading -> "${(downloadProgress * 100).roundToInt()}%"
                        isUpToDate -> "Актуально"
                        foundRelease?.isNewerThanInstalled == true -> "v${foundRelease?.versionName}"
                        else -> "Готов"
                    },
                    caption = settings.githubRepo,
                    accent = if (foundRelease?.isNewerThanInstalled == true) AuraCyan else AuraMint,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // GitHub Releases Card
        item {
            AuroraGlassCard(cornerRadius = 24.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = AuraLime,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "Репозиторий GitHub",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "При выходе нового релиза SkyDial автоматически покажет баннер на главной и push-уведомление.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = githubRepoDraft,
                        onValueChange = { githubRepoDraft = it },
                        placeholder = { Text(UpdateSettings.DEFAULT_GITHUB_REPO) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AuraLime,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                saveAndGetSettings()
                                triggerCheck(autoInstallIfNewer = false)
                            },
                            enabled = !isChecking && !isDownloading,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AuraLime.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = AuraLime,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Проверить", color = AuraLime)
                        }

                        OutlinedButton(
                            onClick = {
                                val repo = saveAndGetSettings().githubRepo
                                val url = "https://github.com/$repo/releases"
                                try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                } catch (_: Exception) {
                                    onShowMessage("Не удалось открыть браузер")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("GitHub", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateInfoTile(
    label: String,
    value: String,
    caption: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    AuroraGlassCard(cornerRadius = 20.dp, modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = accent.copy(alpha = 0.85f)
            )
        }
    }
}
