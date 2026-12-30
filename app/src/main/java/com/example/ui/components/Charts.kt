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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuGlow
import com.example.ui.theme.neuInset
import com.example.ui.theme.neuRaised
import com.example.ui.theme.styledCurrencyAnnotated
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
 * Recessed glowing Neumorphic vertical capsule tube chart inspired by the Fitness Statistics sample.
 * Each month renders inside a sculpted concave well with glowing gradient pill fills.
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
        // Recessed Summary Callout Pill
        val active = points.getOrNull(selectedIndex) ?: points.lastOrNull()
        if (active != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .neuInset(cornerRadius = 22.dp, offset = 2.5.dp, blur = 6.dp, isCircle = true)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = shortMonthLabel(active.monthKey),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = styledCurrencyAnnotated(
                        text = "In ${formatCompactMoney(active.payments, currencyCode)}",
                        baseFamily = MaterialTheme.typography.labelMedium.fontFamily!!,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.positive
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = styledCurrencyAnnotated(
                        text = "Due ${formatCompactMoney(active.dues, currencyCode)}",
                        baseFamily = MaterialTheme.typography.labelMedium.fontFamily!!,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.accent
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(Modifier.height(22.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEachIndexed { idx, pt ->
                val isSelected = idx == selectedIndex
                val dueFrac by animateFloatAsState(
                    targetValue = (pt.dues / maxVal).toFloat().coerceIn(0.08f, 1f),
                    animationSpec = spring(dampingRatio = 0.78f),
                    label = "due_bar_$idx"
                )
                val payFrac by animateFloatAsState(
                    targetValue = (pt.payments / maxVal).toFloat().coerceIn(0.08f, 1f),
                    animationSpec = spring(dampingRatio = 0.78f),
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
                        modifier = Modifier.height(142.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Due recessed tube
                        NeuVerticalTube(
                            fraction = dueFrac,
                            colorTop = ext.accent,
                            colorBottom = ext.accentDeep,
                            active = isSelected,
                            width = 14.dp
                        )
                        // Payment recessed tube
                        NeuVerticalTube(
                            fraction = payFrac,
                            colorTop = ext.positive,
                            colorBottom = ext.positive.copy(alpha = 0.72f),
                            active = isSelected,
                            width = 14.dp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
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
 * Single sculpted vertical capsule tube with recessed inner shadow and glowing gradient fill.
 */
@Composable
fun NeuVerticalTube(
    fraction: Float,
    colorTop: Color,
    colorBottom: Color,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    width: Dp = 20.dp
) {
    val ext = LocalClydeColors.current
    val fillAlpha = if (active) 1f else if (ext.isDark) 0.36f else 0.44f
    Box(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
            .neuInset(cornerRadius = width, offset = 2.dp, blur = 4.dp, isCircle = true)
            .padding(2.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(fraction.coerceIn(0.08f, 1f))
                .then(
                    if (active) {
                        Modifier.neuGlow(
                            glowColor = colorTop,
                            offsetY = 0.dp,
                            blur = 10.dp,
                            alpha = if (ext.isDark) 0.45f else 0.32f,
                            isCircle = true
                        )
                    } else Modifier
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(colorTop.copy(alpha = fillAlpha), colorBottom.copy(alpha = fillAlpha))
                    )
                )
        )
    }
}

/**
 * Mini 4-tube decorative glowing chart preview for the Dashboard Analytics spotlight card.
 */
@Composable
fun MiniTubePreview(
    fractions: List<Float>,
    modifier: Modifier = Modifier
) {
    val ext = LocalClydeColors.current
    val palettes = listOf(
        Color(0xFF28B5F4) to Color(0xFF0EA5E9),
        ext.positive to Color(0xFF059669),
        ext.accent to ext.accentDeep,
        Color(0xFFF462B8) to Color(0xFFEC4899)
    )
    Row(
        modifier = modifier.height(78.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        fractions.take(4).forEachIndexed { idx, frac ->
            val (top, bottom) = palettes[idx % palettes.size]
            NeuVerticalTube(
                fraction = frac.coerceIn(0.12f, 1f),
                colorTop = top,
                colorBottom = bottom,
                active = true,
                width = 16.dp
            )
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
            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .neuInset(cornerRadius = 22.dp, offset = 2.5.dp, blur = 6.dp, isCircle = true)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(shortMonthLabel(active.monthKey), style = MaterialTheme.typography.labelLarge)
                Text(
                    text = styledCurrencyAnnotated(
                        text = "In ${formatCompactMoney(active.payments, currencyCode)}",
                        baseFamily = MaterialTheme.typography.labelMedium.fontFamily!!,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.positive
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = styledCurrencyAnnotated(
                        text = "Due ${formatCompactMoney(active.dues, currencyCode)}",
                        baseFamily = MaterialTheme.typography.labelMedium.fontFamily!!,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.accent
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(Modifier.height(18.dp))
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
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
                    brush = Brush.verticalGradient(listOf(strokeColor.copy(alpha = 0.25f), Color.Transparent))
                )
                drawPath(path, color = strokeColor, style = Stroke(width = 7f, cap = StrokeCap.Round))
            }

            val duePts = coords { it.dues }
            val payPts = coords { it.payments }
            drawSpline(duePts, ext.accent)
            drawSpline(payPts, ext.positive)

            val selIdx = selectedIndex.coerceIn(0, points.lastIndex)
            val cx = duePts[selIdx].x
            drawLine(
                color = ext.inkTertiary.copy(alpha = 0.35f),
                start = Offset(cx, 0f),
                end = Offset(cx, size.height),
                strokeWidth = 3f
            )
            drawCircle(Color.White, radius = 13f, center = duePts[selIdx])
            drawCircle(ext.accent, radius = 8f, center = duePts[selIdx])
            drawCircle(Color.White, radius = 13f, center = payPts[selIdx])
            drawCircle(ext.positive, radius = 8f, center = payPts[selIdx])
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            points.forEachIndexed { idx, pt ->
                Text(
                    text = shortMonthLabel(pt.monthKey),
                    style = MaterialTheme.typography.labelMedium,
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
        horizontalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Sculpted donut ring sitting in a raised ring + concave core
        Box(modifier = Modifier.size(138.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(136.dp)
                    .neuRaised(offset = 5.dp, blur = 12.dp, isCircle = true)
            )
            Box(
                modifier = Modifier
                    .size(118.dp)
                    .neuInset(offset = 3.dp, blur = 6.dp, isCircle = true)
            )
            Canvas(modifier = Modifier.size(118.dp)) {
                val stroke = 20f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val tl = Offset(stroke / 2f, stroke / 2f)
                if (slices.isNotEmpty()) {
                    var start = -90f
                    slices.forEachIndexed { i, s ->
                        val sweep = ((s.value / total) * 360.0).toFloat()
                        drawArc(
                            color = s.color,
                            startAngle = start,
                            sweepAngle = (sweep - 5f).coerceAtLeast(3f),
                            useCenter = false,
                            topLeft = tl,
                            size = arcSize,
                            style = Stroke(width = if (i == selected) stroke + 6f else stroke, cap = StrokeCap.Round)
                        )
                        start += sweep
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .neuRaised(offset = 3.dp, blur = 8.dp, surfaceColor = ext.neuSurfaceAlt, isCircle = true),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (activeSlice != null) {
                        val pct = ((activeSlice.value / total) * 100).toInt()
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = activeSlice.label.take(8),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    } else {
                        Text("0%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            slices.take(4).forEachIndexed { idx, s ->
                val isSel = idx == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isSel) Modifier.neuInset(cornerRadius = 14.dp, offset = 2.dp, blur = 4.dp)
                            else Modifier.clip(RoundedCornerShape(14.dp))
                        )
                        .clickable { selected = idx }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .neuGlow(glowColor = s.color, offsetY = 0.dp, blur = 6.dp, alpha = 0.5f, isCircle = true)
                                .clip(CircleShape)
                                .background(s.color)
                        )
                        Text(
                            text = s.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = styledCurrencyAnnotated(
                            text = formatCompactMoney(s.value, currencyCode),
                            baseFamily = MaterialTheme.typography.labelMedium.fontFamily!!,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSel) s.color else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
