package com.chronocraft.clockwidget.ui.studio

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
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

    val settings = remember { UpdateStore.getSettings(context) }

    var isChecking by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var foundRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var isUpToDate by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Нажмите «Обновить приложение», чтобы проверить свежую версию на GitHub") }

    var notificationsAllowed by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsAllowed = granted
        if (granted) {
            onShowMessage("Push-уведомления об обновлениях включены")
        }
    }

    fun triggerCheck(autoInstallIfNewer: Boolean = false) {
        scope.launch {
            isChecking = true
            isUpToDate = false
            statusMessage = "Проверяю релизы на GitHub..."
            when (val res = AppUpdateManager.checkForUpdate(settings)) {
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
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF070B14))
                                .border(2.dp, DarkInk.copy(alpha = 0.30f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_skydial_foreground),
                                contentDescription = "SkyDial",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .graphicsLayer(scaleX = 1.22f, scaleY = 1.22f)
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
                        Spacer(modifier = Modifier.height(14.dp))
                        val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = downloadProgress.coerceIn(0.02f, 1f),
                            animationSpec = androidx.compose.animation.core.tween(durationMillis = 220),
                            label = "ota_progress"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(DarkInk.copy(alpha = 0.14f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedProgress)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    DarkInk,
                                                    Color(0xFF1E3A8A),
                                                    Color(0xFF0891B2)
                                                )
                                            )
                                        )
                                )
                            }
                            Text(
                                text = "${(animatedProgress * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkInk
                            )
                        }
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
                    label = "Статус",
                    value = when {
                        isDownloading -> "${(downloadProgress * 100).roundToInt()}%"
                        isUpToDate -> "Актуально"
                        foundRelease?.isNewerThanInstalled == true -> "v${foundRelease?.versionName}"
                        else -> "Готов"
                    },
                    caption = "GitHub Releases",
                    accent = if (foundRelease?.isNewerThanInstalled == true) AuraCyan else AuraMint,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Clean GitHub & Push Notifications Card (no raw repo text field!)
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
                            text = "Автообновления GitHub",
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

                    val pm = remember(context) {
                        context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
                    }
                    var ignoringBattery by remember {
                        mutableStateOf(pm?.isIgnoringBatteryOptimizations(context.packageName) == true)
                    }
                    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
                            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                                ignoringBattery = pm?.isIgnoringBatteryOptimizations(context.packageName) == true
                                notificationsAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(obs)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
                    }

                    // Permission status: Push notifications
                    if (!notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Button(
                            onClick = {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AuraLime.copy(alpha = 0.16f),
                                contentColor = AuraLime
                            ),
                            border = BorderStroke(1.dp, AuraLime.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Разрешить push-уведомления", fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Permission status: Unrestricted background battery (for reliable background update pushes & clock tick)
                    if (!ignoringBattery) {
                        OutlinedButton(
                            onClick = {
                                try {
                                    val intent = Intent(
                                        android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                        Uri.parse("package:${context.packageName}")
                                    ).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    try {
                                        context.startActivity(
                                            Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    } catch (_: Exception) {
                                        onShowMessage("Откройте настройки батареи для SkyDial")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AuraCyan.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Разрешить работу в фоне (без ограничений)",
                                color = AuraCyan,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    OutlinedButton(
                        onClick = {
                            val url = "https://github.com/${UpdateSettings.DEFAULT_GITHUB_REPO}/releases"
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
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("GitHub", color = Color.White, fontWeight = FontWeight.SemiBold)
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
