package com.chronocraft.clockwidget.ui.components

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import com.chronocraft.clockwidget.model.ClockWidgetConfig
import com.chronocraft.clockwidget.render.ClockCanvasRenderer
import com.chronocraft.clockwidget.weather.WeatherData
import kotlinx.coroutines.delay
import java.util.Calendar

enum class PreviewWallpaper(val titleRu: String, val colors: List<Color>, val isLight: Boolean = false) {
    AURORA("Аврора", listOf(Color(0xFF0A0D18), Color(0xFF281D68), Color(0xFF143C38))),
    COSMOS("Космос", listOf(Color(0xFF0D1326), Color(0xFF261447), Color(0xFF0E294B))),
    SUNSET("Закат", listOf(Color(0xFF2A1437), Color(0xFF8C2F52), Color(0xFFE07A5F))),
    MARBLE("Светлые", listOf(Color(0xFFE2E8F0), Color(0xFFCBD5E1), Color(0xFFF1F5F9)), isLight = true),
    AMOLED("AMOLED", listOf(Color(0xFF000000), Color(0xFF08090C), Color(0xFF000000)))
}

private object PhoneWallpaperCache {
    @Volatile var loaded: Boolean = false
    @Volatile var bitmap: ImageBitmap? = null
    @Volatile var extractedColors: List<Color>? = null

    fun ensureLoaded(context: android.content.Context) {
        if (loaded) return
        loaded = true
        val wm = try { WallpaperManager.getInstance(context.applicationContext) } catch (_: Exception) { null } ?: return
        try {
            val d = wm.drawable
            if (d != null) {
                val bmp = d.toBitmap(width = 720, height = 420, config = Bitmap.Config.ARGB_8888)
                bitmap = bmp.asImageBitmap()
            }
        } catch (_: Throwable) {
            // Android 13+ may restrict raw wallpaper drawable without storage permission
        }
        if (bitmap == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            try {
                val wc = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                if (wc != null) {
                    val c1 = Color(wc.primaryColor.toArgb())
                    val c2 = Color((wc.secondaryColor ?: wc.primaryColor).toArgb())
                    val c3 = Color((wc.tertiaryColor ?: wc.secondaryColor ?: wc.primaryColor).toArgb())
                    extractedColors = listOf(c1, c2, c3)
                }
            } catch (_: Throwable) {
            }
        }
    }
}

@Composable
fun WallpaperBackdrop(
    wallpaper: PreviewWallpaper,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    remember(context) { PhoneWallpaperCache.ensureLoaded(context) }
    val phoneBmp = PhoneWallpaperCache.bitmap
    val phoneColors = PhoneWallpaperCache.extractedColors ?: wallpaper.colors

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = phoneColors,
                start = Offset.Zero,
                end = Offset(900f, 700f)
            )
        )
    ) {
        if (phoneBmp != null) {
            Image(
                bitmap = phoneBmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle dim scrim so preview controls remain crisp over bright wallpapers
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.14f))
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val orb1 = phoneColors.getOrElse(1) { Color(0x559EFF6B) }.copy(alpha = 0.42f)
                val orb2 = phoneColors.getOrElse(2) { Color(0x554C3BE8) }.copy(alpha = 0.36f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orb1, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.16f),
                        radius = size.minDimension * 0.85f
                    ),
                    radius = size.minDimension * 0.85f,
                    center = Offset(size.width * 0.85f, size.height * 0.16f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orb2, Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.82f),
                        radius = size.minDimension * 0.78f
                    ),
                    radius = size.minDimension * 0.78f,
                    center = Offset(size.width * 0.22f, size.height * 0.82f)
                )
            }
        }
        content()
    }
}

@Composable
fun rememberCurrentTimeMillis(tickIntervalMs: Long = 1000L): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(tickIntervalMs) {
        while (true) {
            now = System.currentTimeMillis()
            delay(tickIntervalMs)
        }
    }
    return now
}

@Composable
fun LiveClockPreview(
    config: ClockWidgetConfig,
    timeMillis: Long,
    weather: WeatherData? = null,
    nextAlarm: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val calendar = Calendar.getInstance().apply { timeInMillis = timeMillis }
        drawIntoCanvas { canvas ->
            ClockCanvasRenderer.drawFullClock(
                canvas = canvas.nativeCanvas,
                width = size.width,
                height = size.height,
                config = config,
                calendar = calendar,
                context = context,
                weather = weather,
                nextAlarm = nextAlarm
            )
        }
    }
}
