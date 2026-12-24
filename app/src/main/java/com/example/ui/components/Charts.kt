package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalClydeColors
import com.example.util.formatCompactMoney
import com.example.util.shortMonthLabel
import kotlin.math.max

data class MonthlyChartPoint(
    val monthKey: String,
    val dues: Double,
    val payments: Double,
    val count: Int
)

/**
 * Aave iOS-style vertical gradient capsule bars with floating callout pill (inspired by Aave_iOS_56).
 */
@Composable
fun CapsuleBarChart(
    points: List<MonthlyChartPoint>,
    currencyCode: String,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClydeColors.current
    val maxVal = remember(points) {
        points.maxOfOrNull { max(it.dues, it.payments) }?.coerceAtLeast(1.0) ?: 1.0
    }
    Column(modifier = modifier.fillMaxWidth()) {
        // Floating Summary Callout Pill
        val active = points.getOrNull(selectedIndex) ?: points.lastOrNull()
        if (active != null) {
            Surface(
                shape = CircleShape,
                color = ext.mutedPill,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = shortMonthLabel(active.monthKey),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "In ${formatCompactMoney(active.payments, currencyCode)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.positive,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Due ${formatCompactMoney(active.dues, currencyCode)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEachIndexed { idx, pt ->
                val isSelected = idx == selectedIndex
                val dueFrac by animateFloatAsState(
                    targetValue = (pt.dues / maxVal).toFloat().coerceIn(0.06f, 1f),
                    animationSpec = spring(dampingRatio = 0.8f),
                    label = "due_bar_$idx"
                )
                val payFrac by animateFloatAsState(
                    targetValue = (pt.payments / maxVal).toFloat().coerceIn(0.06f, 1f),
                    animationSpec = spring(dampingRatio = 0.8f),
                    label = "pay_bar_$idx"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectIndex(idx) }
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .height(132.dp)
                            .width(34.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Due capsule track + gradient bar
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(ext.mutedPill.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(dueFrac)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(
                                            if (isSelected) listOf(ext.accent, ext.accentDeep)
                                            else listOf(ext.accent.copy(alpha = 0.45f), ext.accent.copy(alpha = 0.2f))
                                        )
                                    )
                            )
                        }
                        // Payment capsule track + emerald bar
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(ext.mutedPill.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(payFrac)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(
                                            if (isSelected) listOf(ext.positive, ext.positive.copy(alpha = 0.72f))
                                            else listOf(ext.positive.copy(alpha = 0.45f), ext.positive.copy(alpha = 0.18f))
                                        )
                                    )
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = shortMonthLabel(pt.monthKey),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Dual smooth spline trend area chart with tap-to-inspect crosshair.
 */
@Composable
fun DualSplineTrendChart(
    points: List<MonthlyChartPoint>,
    currencyCode: String,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClydeColors.current
    val maxVal = remember(points) {
        points.maxOfOrNull { max(it.dues, it.payments) }?.coerceAtLeast(1.0) ?: 1.0
    }
    Column(modifier = modifier.fillMaxWidth()) {
        val active = points.getOrNull(selectedIndex) ?: points.lastOrNull()
        if (active != null) {
            Surface(shape = CircleShape, color = ext.mutedPill, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(shortMonthLabel(active.monthKey), style = MaterialTheme.typography.labelLarge)
                    Text("In ${formatCompactMoney(active.payments, currencyCode)}", style = MaterialTheme.typography.labelMedium, color = ext.positive)
                    Text("Due ${formatCompactMoney(active.dues, currencyCode)}", style = MaterialTheme.typography.labelMedium, color = ext.accent)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .pointerInput(points.size) {
                    detectTapGestures { offset ->
                        if (points.size > 1) {
                            val idx = ((offset.x / size.width) * (points.size - 1)).toInt()
                                .coerceIn(0, points.lastIndex)
                            onSelectIndex(idx)
                        }
                    }
                }
        ) {
            if (points.size < 2) return@Canvas
            val stepX = size.width / (points.size - 1).toFloat()
            val topPad = 16f
            val chartH = size.height - 32f

            fun coords(selector: (MonthlyChartPoint) -> Double) = points.mapIndexed { i, p ->
                Offset(
                    x = i * stepX,
                    y = topPad + chartH - ((selector(p) / maxVal).toFloat().coerceIn(0f, 1f) * chartH)
                )
            }

            fun drawSpline(pts: List<Offset>, strokeColor: Color) {
                val path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 0 until pts.lastIndex) {
                        val midX = (pts[i].x + pts[i + 1].x) / 2f
                        cubicTo(midX, pts[i].y, midX, pts[i + 1].y, pts[i + 1].x, pts[i + 1].y)
                    }
                }
                val area = Path().apply {
                    addPath(path)
                    lineTo(pts.last().x, size.height)
                    lineTo(pts.first().x, size.height)
                    close()
                }
                drawPath(
                    area,
                    brush = Brush.verticalGradient(listOf(strokeColor.copy(alpha = 0.24f), Color.Transparent))
                )
                drawPath(path, color = strokeColor, style = Stroke(width = 6f, cap = StrokeCap.Round))
            }

            val duePts = coords { it.dues }
            val payPts = coords { it.payments }
            drawSpline(duePts, ext.accent)
            drawSpline(payPts, ext.positive)

            val selIdx = selectedIndex.coerceIn(0, points.lastIndex)
            val cx = duePts[selIdx].x
            drawLine(
                color = ext.border,
                start = Offset(cx, 0f),
                end = Offset(cx, size.height),
                strokeWidth = 3f
            )
            drawCircle(Color.White, radius = 12f, center = duePts[selIdx])
            drawCircle(ext.accent, radius = 8f, center = duePts[selIdx])
            drawCircle(Color.White, radius = 12f, center = payPts[selIdx])
            drawCircle(ext.positive, radius = 8f, center = payPts[selIdx])
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            points.forEachIndexed { idx, pt ->
                Text(
                    text = shortMonthLabel(pt.monthKey),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (idx == selectedIndex) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.clickable { onSelectIndex(idx) }
                )
            }
        }
    }
}

data class DonutSlice(val label: String, val value: Double, val color: Color)

@Composable
fun TagDonutChart(
    slices: List<DonutSlice>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalClydeColors.current
    val total = remember(slices) { slices.sumOf { it.value }.coerceAtLeast(0.01) }
    var selected by remember(slices) { mutableIntStateOf(0) }
    val activeSlice = slices.getOrNull(selected)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(modifier = Modifier.size(128.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = 24f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val tl = Offset(stroke / 2f, stroke / 2f)
                if (slices.isEmpty()) {
                    drawArc(
                        color = ext.mutedPill,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = tl,
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                } else {
                    var start = -90f
                    slices.forEachIndexed { i, s ->
                        val sweep = ((s.value / total) * 360.0).toFloat()
                        drawArc(
                            color = s.color,
                            startAngle = start,
                            sweepAngle = (sweep - 3f).coerceAtLeast(2f),
                            useCenter = false,
                            topLeft = tl,
                            size = arcSize,
                            style = Stroke(width = if (i == selected) stroke + 7f else stroke, cap = StrokeCap.Round)
                        )
                        start += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (activeSlice != null) {
                    val pct = ((activeSlice.value / total) * 100).toInt()
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = activeSlice.label.take(9),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                } else {
                    Text("0%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            slices.take(4).forEachIndexed { idx, s ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (idx == selected) ext.mutedPill.copy(alpha = 0.7f) else Color.Transparent)
                        .clickable { selected = idx }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(s.color))
                        Text(
                            text = s.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = formatCompactMoney(s.value, currencyCode),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
