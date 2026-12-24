package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.OutfitFamily
import com.example.util.QrCodeGenerator
import com.example.util.splitMoney
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Airy Aave iOS-inspired elevated rounded card with subtle hairline border.
 */
@Composable
fun ClydeCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalClydeColors.current
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .shadow(
                elevation = if (ext.isDark) 0.dp else 10.dp,
                shape = shape,
                ambientColor = ext.accent.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.05f)
            )
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, ext.border.copy(alpha = if (ext.isDark) 0.8f else 0.7f))
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Signature Aave full-pill primary gradient button.
 */
@Composable
fun ClydePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null,
    leadingIcon: ImageVector? = null,
    secondary: Boolean = false,
    containerColor: Color? = null
) {
    val ext = LocalClydeColors.current
    val brush = when {
        containerColor != null -> Brush.horizontalGradient(listOf(containerColor, containerColor))
        secondary -> Brush.horizontalGradient(listOf(ext.mutedPill, ext.mutedPill))
        else -> Brush.horizontalGradient(listOf(ext.accent.copy(alpha = 0.92f), ext.accentDeep))
    }
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        secondary -> MaterialTheme.colorScheme.onSurface
        else -> Color.White
    }
    Box(
        modifier = modifier
            .height(54.dp)
            .clip(CircleShape)
            .background(
                if (enabled) brush
                else Brush.horizontalGradient(listOf(ext.mutedPill, ext.mutedPill))
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Circular muted top-bar utility button (48.dp minimum touch target).
 */
@Composable
fun ClydeCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeDot: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    testTag: String? = null
) {
    val ext = LocalClydeColors.current
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .size(48.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .shadow(if (ext.isDark) 0.dp else 6.dp, CircleShape, ambientColor = Color.Black.copy(0.06f))
                    .clip(CircleShape)
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(ext.danger)
            )
        }
    }
}

/**
 * Bold tabular currency display inspired by Aave iOS ($10.00 with crisp integer & softer decimals).
 */
@Composable
fun HeroAmountText(
    amount: Double,
    currencyCode: String,
    localeKey: String = "en-US",
    fontSize: TextUnit = 42.sp,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val ext = LocalClydeColors.current
    val (whole, decimals) = remember(amount, currencyCode, localeKey) {
        splitMoney(amount, currencyCode, localeKey)
    }
    val fontFamily = if (ext.monoNumbers) JetBrainsMonoFamily else OutfitFamily
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    color = color,
                    letterSpacing = (-1.2).sp
                )
            ) { append(whole) }
            if (decimals.isNotEmpty()) {
                withStyle(
                    SpanStyle(
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = fontSize * 0.72f,
                        color = color.copy(alpha = 0.58f),
                        letterSpacing = (-0.5).sp
                    )
                ) { append(decimals) }
            }
        },
        modifier = modifier,
        maxLines = 1
    )
}

/**
 * Signature Aave radial arc gauge (inspired by Aave_iOS_20) with gradient sweep & dot thumb.
 */
@Composable
fun RadialArcGauge(
    progress: Float,
    centerLabel: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
    strokeWidth: Dp = 12.dp
) {
    val ext = LocalClydeColors.current
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
        label = "arc_progress"
    )
    Box(modifier = modifier.size(width = size, height = size * 0.72f), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            val arcSize = Size(this.size.width - strokePx * 2, (this.size.width - strokePx * 2))
            val topLeft = Offset(strokePx, strokePx)
            val startAngle = 180f
            val totalSweep = 180f

            // Background track
            drawArc(
                color = ext.mutedPill,
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active gradient arc
            val activeSweep = totalSweep * animated
            if (activeSweep > 1f) {
                drawArc(
                    brush = Brush.horizontalGradient(listOf(ext.accent.copy(alpha = 0.45f), ext.accent, ext.accentDeep)),
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Glowing dot indicator at tip
            val angleRad = (startAngle + activeSweep) * (PI / 180.0)
            val radius = arcSize.width / 2f
            val cx = topLeft.x + radius
            val cy = topLeft.y + radius
            val dx = cx + (radius * cos(angleRad)).toFloat()
            val dy = cy + (radius * sin(angleRad)).toFloat()
            drawCircle(color = Color.White, radius = strokePx * 1.15f, center = Offset(dx, dy))
            drawCircle(color = ext.accent, radius = strokePx * 0.78f, center = Offset(dx, dy))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 42.dp)
        ) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = if (ext.monoNumbers) JetBrainsMonoFamily else OutfitFamily
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Slide-to-Confirm capsule bar inspired by Aave_iOS_53.
 */
@Composable
fun SlideToConfirmBar(
    label: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color? = null,
    testTag: String = "slide_to_confirm"
) {
    val ext = LocalClydeColors.current
    val thumbColor = accentColor ?: ext.accent
    val thumbSizeDp = 50.dp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(CircleShape)
            .background(ext.mutedPill)
            .padding(5.dp)
            .testTag(testTag)
    ) {
        val maxOffsetPx = with(density) { (maxWidth - thumbSizeDp).toPx().coerceAtLeast(1f) }
        var dragPx by remember { mutableFloatStateOf(0f) }
        val animatedPx by animateFloatAsState(
            targetValue = dragPx,
            animationSpec = spring(stiffness = 600f),
            label = "slide_thumb"
        )
        val fraction = (animatedPx / maxOffsetPx).coerceIn(0f, 1f)

        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = (1f - fraction * 1.4f).coerceIn(0f, 1f)),
            modifier = Modifier.align(Alignment.Center)
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(animatedPx.roundToInt(), 0) }
                .size(thumbSizeDp)
                .clip(CircleShape)
                .background(if (enabled) thumbColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                .pointerInput(enabled, maxOffsetPx) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragPx >= maxOffsetPx * 0.72f) {
                                dragPx = 0f
                                onConfirmed()
                            } else {
                                dragPx = 0f
                            }
                        },
                        onDragCancel = { dragPx = 0f },
                        onHorizontalDrag = { _, delta ->
                            dragPx = (dragPx + delta).coerceIn(0f, maxOffsetPx)
                        }
                    )
                }
                .clickable(enabled = enabled) { onConfirmed() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Clean spacious custom calculator keypad inspired by Aave_iOS_51.
 */
@Composable
fun CustomCalcKeypad(
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(".", "0", "DEL")
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                if (key == "DEL") onBackspace() else onKey(key)
                            }
                            .testTag("keypad_$key"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (key == "DEL") {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Backspace",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Text(
                                text = key,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = OutfitFamily,
                                    fontSize = 24.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact squircle QR Canvas renderer for Payment Stash sharing.
 */
@Composable
fun QrMatrixCanvas(
    payload: String,
    modifier: Modifier = Modifier,
    fgColor: Color = Color(0xFF11131A),
    bgColor: Color = Color.White
) {
    val matrix = remember(payload) { QrCodeGenerator.buildMatrix(payload, 25) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(bgColor)
            .padding(16.dp)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val n = matrix.size
            val cell = size.width / n.toFloat()
            for (r in 0 until n) {
                for (c in 0 until n) {
                    if (matrix[r][c]) {
                        drawRoundRect(
                            color = fgColor,
                            topLeft = Offset(c * cell + cell * 0.08f, r * cell + cell * 0.08f),
                            size = Size(cell * 0.84f, cell * 0.84f),
                            cornerRadius = CornerRadius(cell * 0.24f, cell * 0.24f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ClydeEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_ledger),
            contentDescription = title,
            modifier = Modifier
                .size(width = 180.dp, height = 128.dp)
                .clip(RoundedCornerShape(24.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            ClydePillButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalClydeColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = ext.accent,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}
