package com.chronocraft.clockwidget.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chronocraft.clockwidget.ui.theme.AuraCyan
import com.chronocraft.clockwidget.ui.theme.AuraIndigo
import com.chronocraft.clockwidget.ui.theme.AuraLime
import com.chronocraft.clockwidget.ui.theme.AuraMint
import com.chronocraft.clockwidget.ui.theme.AuraViolet
import com.chronocraft.clockwidget.ui.theme.DarkInk
import com.chronocraft.clockwidget.ui.theme.HoloCyan
import com.chronocraft.clockwidget.ui.theme.HoloLime
import com.chronocraft.clockwidget.ui.theme.HoloMid
import com.chronocraft.clockwidget.ui.theme.HoloStart
import com.chronocraft.clockwidget.ui.theme.ObsidianBg
import com.chronocraft.clockwidget.ui.theme.ObsidianBorder
import com.chronocraft.clockwidget.ui.theme.ObsidianGlass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen atmospheric obsidian backdrop with diffused acid-lime & royal-indigo mesh glows,
 * inspired directly by the reference UI screenshot.
 */
@Composable
fun AuroraMeshBackground(
    accentShift: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "aurora_shimmer")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )
    val shimmer by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_pulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val baseLime = when (accentShift % 4) {
                0 -> Offset(w * 0.78f, h * 0.16f)
                1 -> Offset(w * 0.22f, h * 0.14f)
                2 -> Offset(w * 0.75f, h * 0.24f)
                else -> Offset(w * 0.26f, h * 0.18f)
            }
            val baseIndigo = when (accentShift % 4) {
                0 -> Offset(w * 0.72f, h * 0.42f)
                1 -> Offset(w * 0.78f, h * 0.30f)
                2 -> Offset(w * 0.28f, h * 0.42f)
                else -> Offset(w * 0.74f, h * 0.38f)
            }

            // Wide, vivid orbital drift so the aurora shimmer is clearly noticeable
            val limeCenter = Offset(
                x = baseLime.x + cos(phase) * w * 0.36f,
                y = baseLime.y + sin(phase * 1.25f) * h * 0.14f
            )
            val indigoCenter = Offset(
                x = baseIndigo.x + sin(phase + 1.5f) * w * 0.38f,
                y = baseIndigo.y + cos(phase * 0.9f) * h * 0.16f
            )
            val cyanCenter = Offset(
                x = w * 0.50f + cos(phase + 3.1f) * w * 0.44f,
                y = h * 0.62f + sin(phase + 0.8f) * h * 0.18f
            )
            val violetCenter = Offset(
                x = w * 0.45f + sin(phase * 1.1f + 4.4f) * w * 0.40f,
                y = h * 0.84f + cos(phase + 2.0f) * h * 0.12f
            )

            val primaryOrbColor = lerp(AuraIndigo, AuraViolet, shimmer)
            val secondaryOrbColor = lerp(AuraLime, AuraCyan, shimmer)
            val tertiaryOrbColor = lerp(AuraCyan, AuraMint, 1f - shimmer)
            val fourthOrbColor = lerp(Color(0xFFFF2A85), AuraViolet, shimmer)

            // 1. Flowing deep indigo / violet atmospheric bloom
            val indigoRadius = w * (0.94f + 0.14f * shimmer)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryOrbColor.copy(alpha = 0.72f),
                        AuraViolet.copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    center = indigoCenter,
                    radius = indigoRadius
                ),
                radius = indigoRadius,
                center = indigoCenter
            )

            // 2. Shimmering acid-lime / cyan atmospheric bloom
            val limeRadius = w * (0.72f + 0.14f * (1f - shimmer))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryOrbColor.copy(alpha = 0.60f),
                        AuraMint.copy(alpha = 0.26f),
                        Color.Transparent
                    ),
                    center = limeCenter,
                    radius = limeRadius
                ),
                radius = limeRadius,
                center = limeCenter
            )

            // 3. Drifting iridescent cyan / mint ribbon across mid screen
            val cyanRadius = w * (0.70f + 0.12f * shimmer)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tertiaryOrbColor.copy(alpha = 0.40f),
                        AuraIndigo.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = cyanCenter,
                    radius = cyanRadius
                ),
                radius = cyanRadius,
                center = cyanCenter
            )

            // 4. Subtle magenta / violet aurora pulse drifting near bottom
            val violetRadius = w * (0.62f + 0.10f * (1f - shimmer))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        fourthOrbColor.copy(alpha = 0.28f),
                        AuraIndigo.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = violetCenter,
                    radius = violetRadius
                ),
                radius = violetRadius,
                center = violetCenter
            )

            // Subtle lower ambient glow behind floating dock
            val dockGlowCenter = Offset(w * 0.25f, h * 0.94f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuraMint.copy(alpha = 0.14f),
                        AuraIndigo.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = dockGlowCenter,
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = dockGlowCenter
            )
        }
        content()
    }
}

/**
 * Signature intersecting double-circle + 8-ray starburst emblem from the reference UI.
 */
@Composable
fun SparkEmblem(
    modifier: Modifier = Modifier,
    height: Dp = 28.dp,
    tint: Color = Color.White.copy(alpha = 0.65f)
) {
    Canvas(modifier = modifier.size(width = height * 1.65f, height = height)) {
        val r = size.height * 0.42f
        val cy = size.height * 0.5f
        val leftCx = size.width * 0.34f
        val rightCx = size.width * 0.66f
        val stroke = Stroke(width = (size.height * 0.042f).coerceAtLeast(1.4f))

        drawCircle(color = tint.copy(alpha = 0.55f), radius = r, center = Offset(leftCx, cy), style = stroke)
        drawCircle(color = tint, radius = r, center = Offset(rightCx, cy), style = stroke)

        // 8-ray starburst inside right circle
        val rayLen = r * 0.62f
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val dx = (cos(angle) * rayLen).toFloat()
            val dy = (sin(angle) * rayLen).toFloat()
            drawLine(
                color = tint,
                start = Offset(rightCx - dx, cy - dy),
                end = Offset(rightCx + dx, cy + dy),
                strokeWidth = (size.height * 0.042f).coerceAtLeast(1.4f),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Iridescent pearl-mint-lavender holographic card (matches the hero card in the center screenshot).
 */
@Composable
fun HolographicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(HoloStart, HoloMid, HoloLime, HoloCyan),
                    start = Offset(0f, 0f),
                    end = Offset(850f, 620f)
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.65f),
                shape = RoundedCornerShape(cornerRadius)
            ),
        content = content
    )
}

/**
 * Frosted dark obsidian glass card.
 */
@Composable
fun AuroraGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    borderColor: Color = ObsidianBorder,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(ObsidianGlass)
            .border(width = borderWidth, color = borderColor, shape = RoundedCornerShape(cornerRadius)),
        content = content
    )
}

/**
 * Circular metric ring inspired by the dual bottom stat circles in the right screenshot.
 */
@Composable
fun CircularMetricRing(
    primaryValue: String,
    subtitle: String,
    progress: Float?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xB3161825))
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (progress != null) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val strokeW = 4.dp.toPx()
                val inset = strokeW / 2f
                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                drawArc(
                    color = Color.White.copy(alpha = 0.12f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(AuraLime, AuraMint, AuraCyan, AuraIndigo, AuraLime)
                    ),
                    startAngle = -90f,
                    sweepAngle = (progress.coerceIn(0.03f, 1f) * 360f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = primaryValue,
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.62f)
            )
        }
    }
}

data class DockItem(
    val title: String,
    val icon: ImageVector
)

/**
 * Floating translucent bottom navigation dock matching the screenshot:
 * active item expands into a lime-to-indigo gradient pill; inactive items are circular glass buttons.
 */
@Composable
fun FloatingAuroraDock(
    items: List<DockItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = Color(0xE011131E),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            shadowElevation = 18.dp
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 7.dp)
                    .animateContentSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .height(46.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(AuraLime, AuraMint, AuraIndigo)
                                    )
                                )
                                .clickable { onSelect(index) }
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = DarkInk,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkInk
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                                .clickable { onSelect(index) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = Color.White.copy(alpha = 0.80f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
