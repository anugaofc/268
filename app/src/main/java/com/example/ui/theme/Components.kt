package com.example.ui.theme

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TradingSignal

@Composable
fun FuturisticBackdrop(
    reduceAnimations: Boolean = false,
    content: @Composable () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "bg_glow")
    val glowAlpha by if (reduceAnimations) {
        remember { mutableFloatStateOf(0.16f) }
    } else {
        transition.animateFloat(
            initialValue = 0.11f,
            targetValue = 0.22f,
            animationSpec = infiniteRepeatable(
                animation = tween(4200),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_alpha"
        )
    }

    val bgBrush = remember {
        Brush.verticalGradient(
            colors = listOf(DeepNavy, Color(0xFF080E1C), DeepNavy)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .drawWithCache {
                val step = 56.dp.toPx()
                val gridColor = SurfaceBorder.copy(alpha = 0.14f)
                val gridPath = Path().apply {
                    var x = 0f
                    while (x <= size.width) {
                        moveTo(x, 0f)
                        lineTo(x, size.height)
                        x += step
                    }
                    var y = 0f
                    while (y <= size.height) {
                        moveTo(0f, y)
                        lineTo(size.width, y)
                        y += step
                    }
                }
                onDrawBehind {
                    drawPath(
                        path = gridPath,
                        color = gridColor,
                        style = Stroke(width = 0.8f)
                    )
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricGreen.copy(alpha = glowAlpha), Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.10f),
                    radius = size.minDimension * 0.7f
                ),
                radius = size.minDimension * 0.7f,
                center = Offset(size.width * 0.14f, size.height * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CyberPurple.copy(alpha = glowAlpha * 0.85f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.36f),
                    radius = size.minDimension * 0.62f
                ),
                radius = size.minDimension * 0.62f,
                center = Offset(size.width * 0.88f, size.height * 0.36f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonBlue.copy(alpha = glowAlpha * 0.6f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.90f),
                    radius = size.minDimension * 0.58f
                ),
                radius = size.minDimension * 0.58f,
                center = Offset(size.width * 0.5f, size.height * 0.90f)
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = SurfaceBorder,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val borderBrush = remember(accentColor) {
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.78f),
                SurfaceBorder.copy(alpha = 0.45f),
                accentColor.copy(alpha = 0.25f)
            )
        )
    }
    val surfaceOverlay = remember(accentColor) {
        Brush.verticalGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.06f),
                Color.Transparent
            )
        )
    }
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.border(1.dp, borderBrush, shape),
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = SurfaceGlass),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .background(surfaceOverlay)
                    .padding(16.dp),
                content = content
            )
        }
    } else {
        Card(
            modifier = modifier.border(1.dp, borderBrush, shape),
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = SurfaceGlass),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .background(surfaceOverlay)
                    .padding(16.dp),
                content = content
            )
        }
    }
}

@Composable
fun ScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    badgeText: String? = null,
    badgeColor: Color = NeonBlue,
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = ElevatedCharcoal,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!badgeText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    NeonBadge(text = badgeText, color = badgeColor)
                }
            }
        }
        if (trailingContent != null) {
            Row(verticalAlignment = Alignment.CenterVertically, content = trailingContent)
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color = NeonBlue,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    GlassCard(accentColor = accentColor, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TakeProfitProgressStrip(
    signal: TradingSignal,
    modifier: Modifier = Modifier
) {
    val definedTps = signal.takeProfitLevels().filter { it.second != null }
    if (definedTps.isEmpty()) return

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        definedTps.forEach { (idx, _, hit) ->
            val segColor = if (hit) ElectricGreen else SurfaceBorder
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (hit) segColor else segColor.copy(alpha = 0.55f))
            )
            if (definedTps.size <= 4) {
                Text(
                    text = "TP$idx",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (hit) ElectricGreen else TextMuted
                )
            }
        }
    }
}

@Composable
fun MarketRangeBar(
    low: Double,
    high: Double,
    current: Double,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val safeLow = if (low.isFinite()) low else 0.0
    val safeHigh = if (high.isFinite()) high else safeLow + 1.0
    val safeCurrent = if (current.isFinite()) current else safeLow
    val span = (safeHigh - safeLow).takeIf { it.isFinite() && it > 0.0 } ?: 1.0
    val fraction = ((safeCurrent - safeLow) / span).toFloat().let {
        if (it.isFinite()) it.coerceIn(0.03f, 0.97f) else 0.5f
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
    ) {
        drawRoundRect(
            color = SurfaceBorder.copy(alpha = 0.7f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.45f), accentColor)),
            size = size.copy(width = size.width * fraction),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
    }
}

@Composable
fun NeonBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun LivePulseDot(
    color: Color = ElectricGreen,
    reduceAnimations: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by if (reduceAnimations) {
        remember { mutableFloatStateOf(1f) }
    } else {
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "dot_alpha"
        )
    }
    Box(
        modifier = Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}

@Composable
fun LiveSparklineChart(
    points: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val cleanPoints = remember(points) { points.filter { it.isFinite() } }
    Canvas(modifier = modifier) {
        if (cleanPoints.size < 2 || size.width <= 0f || size.height <= 0f) return@Canvas
        val min = cleanPoints.minOrNull() ?: 0.0
        val max = cleanPoints.maxOrNull() ?: 1.0
        val range = (max - min).takeIf { it.isFinite() && it > 0.0 } ?: 1.0

        val path = Path()
        val fillPath = Path()
        val stepX = size.width / (cleanPoints.size - 1).coerceAtLeast(1)

        cleanPoints.forEachIndexed { index, value ->
            val x = index * stepX
            val normalizedY = ((value - min) / range).toFloat().coerceIn(0f, 1f)
            val y = size.height - (normalizedY * size.height * 0.85f) - size.height * 0.075f
            if (index == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (index == cleanPoints.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent)
            )
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun DeveloperFooter(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(1.dp)
                    .background(SurfaceBorder)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "© Developed & Designed by Anuga Senithu.",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = TextMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(1.dp)
                    .background(SurfaceBorder)
            )
        }
    }
}
