package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuFloatShadow
import com.example.ui.theme.neuGlow
import com.example.ui.theme.neuInset
import com.example.ui.theme.neuRaised
import com.example.util.QrCodeGenerator
import com.example.util.splitMoney
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Tactile extruded (convex) Neumorphic card with dual directional soft shadows.
 * Explicitly provides LocalContentColor so all text adapts cleanly in light and dark modes.
 */
@Composable
fun ClydeCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalClydeColors.current
    val baseColor = containerColor ?: ext.neuSurface
    val shape = RoundedCornerShape(cornerRadius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "card_scale"
    )
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .scale(scale)
                .neuRaised(
                    cornerRadius = cornerRadius,
                    offset = if (ext.isDark) 5.dp else 6.dp,
                    blur = if (ext.isDark) 13.dp else 14.dp,
                    surfaceColor = baseColor
                )
                .clip(shape)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interaction,
                            indication = ripple(bounded = true),
                            onClick = onClick
                        )
                    } else Modifier
                )
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Floating full-height inset sheet wrapper — opens completely without needing to scroll up
 * and leaves clean margins around the screen edges.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClydeFloatingSheet(
    onDismiss: () -> Unit,
    isDragLocked: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalClydeColors.current
    val lockedState by rememberUpdatedState(isDragLocked)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            !lockedState || target != SheetValue.Hidden
        }
    )
    val dragGuard = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                if (lockedState) available else Offset.Zero

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = if (lockedState) available else Offset.Zero

            override suspend fun onPreFling(available: Velocity): Velocity =
                if (lockedState) available else Velocity.Zero
        }
    }
    ModalBottomSheet(
        onDismissRequest = {
            if (!lockedState) onDismiss()
        },
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = if (ext.isDark) 0.56f else 0.34f),
        dragHandle = null
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .nestedScroll(dragGuard)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(32.dp))
                        .background(ext.neuCanvas)
                        .border(
                            width = 0.8.dp,
                            color = if (ext.isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(32.dp)
                        ),
                    content = content
                )
            }
        }
    }
}

/**
 * Spacious sculptural Neumorphic pill button with subtle press-scale animation.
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 520f),
        label = "pill_scale"
    )
    val accentBase = containerColor ?: ext.accent
    val accentEnd = if (containerColor != null) containerColor.copy(alpha = 0.86f) else ext.accentDeep

    val baseModifier = if (secondary || !enabled) {
        modifier
            .scale(scale)
            .neuRaised(
                cornerRadius = 28.dp,
                offset = if (enabled) 5.dp else 2.dp,
                blur = if (enabled) 12.dp else 6.dp,
                surfaceColor = ext.neuSurface,
                isCircle = true
            )
    } else {
        modifier
            .scale(scale)
            .neuGlow(
                glowColor = accentBase,
                cornerRadius = 28.dp,
                offsetY = 3.dp,
                blur = 12.dp,
                alpha = if (ext.isDark) 0.16f else 0.20f,
                isCircle = true
            )
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(accentBase, accentEnd),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
    }

    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        secondary -> MaterialTheme.colorScheme.onSurface
        else -> Color.White
    }

    Box(
        modifier = baseModifier
            .height(54.dp)
            .clip(CircleShape)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Raised circular Neumorphic icon button with subtle spring press feedback.
 */
@Composable
fun ClydeCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeDot: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color? = null,
    activeGlow: Boolean = false,
    visualSize: Dp = 46.dp,
    testTag: String? = null
) {
    val ext = LocalClydeColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 540f),
        label = "circle_scale"
    )
    val isAccentFill = activeGlow || (containerColor != null && containerColor != ext.neuSurface)
    val fill = containerColor ?: if (activeGlow) ext.accent else ext.neuSurface

    Box(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        val circleModifier = if (isAccentFill) {
            Modifier
                .size(visualSize)
                .neuGlow(
                    glowColor = fill,
                    offsetY = 3.dp,
                    blur = 10.dp,
                    alpha = if (ext.isDark) 0.18f else 0.22f,
                    isCircle = true
                )
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(fill, fill.copy(alpha = 0.88f))))
        } else {
            Modifier
                .size(visualSize)
                .neuRaised(
                    offset = if (ext.isDark) 4.dp else 5.dp,
                    blur = if (ext.isDark) 10.dp else 11.dp,
                    surfaceColor = ext.neuSurface,
                    isCircle = true
                )
        }

        Box(
            modifier = circleModifier.clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }

        if (badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 3.dp)
                    .size(9.dp)
                    .neuGlow(glowColor = ext.danger, offsetY = 0.dp, blur = 6.dp, alpha = 0.7f, isCircle = true)
                    .clip(CircleShape)
                    .background(ext.danger)
            )
        }
    }
}

/**
 * Tactile Neumorphic toggle switch — concave pill track with spring-sliding raised thumb
 * and subtle glowing accent indicator dot.
 */
@Composable
fun NeuSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color? = null
) {
    val ext = LocalClydeColors.current
    val accent = activeColor ?: ext.accent
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "neu_switch_thumb"
    )
    val trackTint by animateColorAsState(
        targetValue = if (checked) accent.copy(alpha = if (ext.isDark) 0.28f else 0.22f) else ext.neuInset,
        label = "neu_switch_track"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(58.dp)
            .height(34.dp)
            .neuInset(cornerRadius = 17.dp, offset = 2.dp, blur = 5.dp, wellColor = trackTint, isCircle = true)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(26.dp)
                .then(
                    if (checked) {
                        Modifier.neuGlow(accent, offsetY = 1.dp, blur = 8.dp, alpha = 0.45f, isCircle = true)
                    } else Modifier
                )
                .neuRaised(
                    offset = 2.dp,
                    blur = 5.dp,
                    surfaceColor = if (checked) accent else ext.neuSurfaceAlt,
                    rimBorder = false,
                    isCircle = true
                )
        )
    }
}

/**
 * Physical Neumorphic Sun/Moon toggle pill that follows the active theme accent palette.
 */
@Composable
fun NeuThemeTogglePill(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClydeColors.current
    val thumbOffset by animateDpAsState(
        targetValue = if (isDark) 32.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "theme_toggle_offset"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(74.dp)
            .height(40.dp)
            .neuInset(cornerRadius = 20.dp, offset = 2.5.dp, blur = 5.dp, isCircle = true)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
            .padding(4.dp)
            .testTag("theme_toggle_pill")
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(32.dp)
                .neuRaised(
                    offset = 2.dp,
                    blur = 5.dp,
                    surfaceColor = ext.neuSurfaceAlt,
                    isCircle = true
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isDark) SolarIcons.Moon else SolarIcons.Sun,
                contentDescription = if (isDark) "Switch to light mode" else "Switch to dark mode",
                tint = ext.accent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Soft concave capsule segmented toggle with raised sliding active pill.
 */
@Composable
fun NeuSegmentedToggle(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color? = null
) {
    val ext = LocalClydeColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .neuInset(cornerRadius = 26.dp, offset = 3.dp, blur = 6.dp, isCircle = true)
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { (key, label) ->
            val selected = selectedKey == key
            val textColor by animateColorAsState(
                targetValue = if (selected) (activeColor ?: ext.accent) else MaterialTheme.colorScheme.onSurfaceVariant,
                label = "seg_text_$key"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .then(
                        if (selected) {
                            Modifier.neuRaised(
                                cornerRadius = 22.dp,
                                offset = 2.5.dp,
                                blur = 6.dp,
                                surfaceColor = ext.neuSurfaceAlt,
                                isCircle = true
                            )
                        } else Modifier.clip(CircleShape)
                    )
                    .clickable { onSelect(key) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Sculpted Neumorphic Orbital Dial Gauge.
 */
@Composable
fun NeuOrbitalGauge(
    progress: Float,
    centerLabel: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    diameter: Dp = 228.dp,
    accentStart: Color? = null,
    accentEnd: Color? = null
) {
    val ext = LocalClydeColors.current
    val startCol = accentStart ?: ext.accent.copy(alpha = 0.72f)
    val endCol = accentEnd ?: ext.accentDeep
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 140f),
        label = "orbital_progress"
    )

    Box(
        modifier = modifier.size(diameter),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(diameter)
                .neuRaised(
                    offset = if (ext.isDark) 7.dp else 9.dp,
                    blur = if (ext.isDark) 18.dp else 20.dp,
                    surfaceColor = ext.neuSurface,
                    isCircle = true
                )
        )

        val troughSize = diameter * 0.84f
        Box(
            modifier = Modifier
                .size(troughSize)
                .neuInset(
                    offset = 4.dp,
                    blur = 8.dp,
                    wellColor = ext.neuInset,
                    isCircle = true
                )
        )

        Canvas(modifier = Modifier.size(troughSize)) {
            val strokePx = (diameter.toPx() * 0.088f)
            val inset = strokePx * 0.76f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val startAngle = 135f
            val maxSweep = 270f
            val activeSweep = maxSweep * animated

            val center = Offset(size.width / 2f, size.height / 2f)
            val tickRadius = size.width / 2f - strokePx * 0.15f
            val tickCount = 24
            for (i in 0..tickCount) {
                val frac = i.toFloat() / tickCount
                val deg = startAngle + maxSweep * frac
                val rad = deg * (PI / 180.0)
                val tx = center.x + (tickRadius * cos(rad)).toFloat()
                val ty = center.y + (tickRadius * sin(rad)).toFloat()
                val lit = frac <= animated
                drawCircle(
                    color = if (lit) endCol.copy(alpha = 0.65f) else ext.inkTertiary.copy(alpha = 0.25f),
                    radius = if (i % 6 == 0) 4.2f else 2.4f,
                    center = Offset(tx, ty)
                )
            }

            if (activeSweep > 2f) {
                drawArc(
                    color = endCol.copy(alpha = if (ext.isDark) 0.34f else 0.24f),
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.38f, cap = StrokeCap.Round)
                )

                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to endCol,
                        0.35f to startCol,
                        0.72f to ext.accent,
                        1.0f to endCol
                    ),
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            val tipRad = (startAngle + activeSweep) * (PI / 180.0)
            val r = arcSize.width / 2f
            val kx = center.x + (r * cos(tipRad)).toFloat()
            val ky = center.y + (r * sin(tipRad)).toFloat()
            drawCircle(color = Color.White, radius = strokePx * 0.62f, center = Offset(kx, ky))
            drawCircle(color = endCol, radius = strokePx * 0.34f, center = Offset(kx, ky))
        }

        val domeSize = diameter * 0.56f
        Box(
            modifier = Modifier
                .size(domeSize)
                .neuRaised(
                    offset = 5.dp,
                    blur = 12.dp,
                    surfaceColor = ext.neuSurfaceAlt,
                    isCircle = true
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = if (ext.monoNumbers) JetBrainsMonoFamily else ext.displayFont,
                        fontSize = (diameter.value * 0.165f).sp,
                        letterSpacing = (-1.0).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun RadialArcGauge(
    progress: Float,
    centerLabel: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
    strokeWidth: Dp = 12.dp
) {
    NeuOrbitalGauge(
        progress = progress,
        centerLabel = centerLabel,
        subtitle = subtitle,
        modifier = modifier,
        diameter = size
    )
}

/**
 * Splits a currency string into sequential glyph runs so '৳' is ALWAYS rendered
 * in a dedicated sibling Text composable (Hind Siliguri Light).
 * Prevents Compose MultiParagraph mixed-font wrapping / vertical stacking.
 */
internal fun splitTakaRuns(input: String): List<Pair<String, Boolean>> {
    if (!input.contains('৳')) return listOf(input to false)
    val out = ArrayList<Pair<String, Boolean>>(3)
    val buf = StringBuilder()
    for (ch in input) {
        if (ch == '৳') {
            if (buf.isNotEmpty()) { out.add(buf.toString() to false); buf.clear() }
            out.add("৳" to true)
        } else {
            buf.append(ch)
        }
    }
    if (buf.isNotEmpty()) out.add(buf.toString() to false)
    return out
}

/**
 * Single-line currency readout that isolates '৳' into its own sibling Text (Hind Siliguri Light)
 * inside a baseline-aligned Row so mixed-font wrapping is impossible.
 */
@Composable
fun MoneyText(
    text: String,
    fontSize: TextUnit = 15.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    color: Color = MaterialTheme.colorScheme.onSurface,
    letterSpacing: TextUnit = (-0.2).sp,
    modifier: Modifier = Modifier
) {
    val ext = LocalClydeColors.current
    val baseFamily: FontFamily = if (ext.monoNumbers) JetBrainsMonoFamily else ext.displayFont
    val runs = remember(text) { splitTakaRuns(text) }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        runs.forEach { (segment, isTaka) ->
            Text(
                text = segment,
                fontFamily = if (isTaka) HindSiliguriFamily else baseFamily,
                fontSize = fontSize,
                fontWeight = if (isTaka) FontWeight.Medium else fontWeight,
                color = color,
                letterSpacing = if (isTaka) 0.sp else letterSpacing,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}

/**
 * Bold tabular currency display with Hind Siliguri Light specifically for '৳',
 * rendered via sibling Text runs in a Row so digits never wrap under the symbol.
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
    val fontFamily = if (ext.monoNumbers) JetBrainsMonoFamily else ext.displayFont
    val totalLen = whole.length + decimals.length
    val adjustedSize = when {
        totalLen >= 13 -> fontSize * 0.72f
        totalLen >= 11 -> fontSize * 0.80f
        totalLen >= 9 -> fontSize * 0.88f
        else -> fontSize
    }
    val wholeRuns = remember(whole) { splitTakaRuns(whole) }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom
    ) {
        wholeRuns.forEach { (segment, isTaka) ->
            Text(
                text = segment,
                fontFamily = if (isTaka) HindSiliguriFamily else fontFamily,
                fontSize = adjustedSize,
                fontWeight = if (isTaka) FontWeight.Medium else FontWeight.Bold,
                color = color,
                letterSpacing = if (isTaka) 0.sp else (-0.9).sp,
                lineHeight = adjustedSize * 1.05f,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = Modifier.alignByBaseline()
            )
        }
        if (decimals.isNotEmpty()) {
            Text(
                text = decimals,
                fontFamily = fontFamily,
                fontSize = adjustedSize * 0.68f,
                fontWeight = FontWeight.Medium,
                color = color.copy(alpha = 0.54f),
                letterSpacing = (-0.3).sp,
                lineHeight = adjustedSize * 0.76f,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = Modifier.alignByBaseline()
            )
        }
    }
}

/**
 * Detached Floating Neumorphic Navigation Pill — hugs its 4 icons snugly and proportionally
 * without dead extra spacing after the buttons end.
 */
data class FloatingNavItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val activeIcon: ImageVector
)

@Composable
fun FloatingNeuNavBar(
    items: List<FloatingNavItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClydeColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth()
                .neuFloatShadow(
                    cornerRadius = 36.dp,
                    offsetY = 7.dp,
                    blur = 18.dp,
                    surfaceColor = ext.neuSurfaceAlt.copy(alpha = 0.96f),
                    isCircle = true
                )
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = item.key == selectedKey
                val iconTint by animateColorAsState(
                    targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "nav_tint_${item.key}"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.06f else 0.96f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
                    label = "nav_scale_${item.key}"
                )
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .scale(iconScale)
                        .then(
                            if (selected) {
                                Modifier
                                    .neuGlow(
                                        glowColor = ext.accent,
                                        offsetY = 2.dp,
                                        blur = 10.dp,
                                        alpha = if (ext.isDark) 0.20f else 0.24f,
                                        isCircle = true
                                    )
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(ext.accent, ext.accentDeep)))
                            } else {
                                Modifier.clip(CircleShape)
                            }
                        )
                        .testTag("nav_${item.key}")
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true),
                            onClick = { onSelect(item.key) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (selected) item.activeIcon else item.icon,
                        contentDescription = item.label,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * Tactile recessed Slide-to-Confirm capsule bar.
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
    val thumbSizeDp = 52.dp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .neuInset(cornerRadius = 32.dp, offset = 3.5.dp, blur = 7.dp, isCircle = true)
            .padding(6.dp)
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
                imageVector = SolarIcons.ArrowRight,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Clean minimalist calculator keypad — crisp typography with subtle circular tap feedback.
 */
@Composable
fun CustomCalcKeypad(
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClydeColors.current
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
                            .size(width = 88.dp, height = 58.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true),
                                onClick = {
                                    if (key == "DEL") onBackspace() else onKey(key)
                                }
                            )
                            .testTag("keypad_$key"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (key == "DEL") {
                            Icon(
                                imageVector = SolarIcons.Backspace,
                                contentDescription = "Backspace",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Text(
                                text = key,
                                fontFamily = ext.displayFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 26.sp,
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
 * Recessed horizontal capsule progress meter with glowing gradient fill.
 */
@Composable
fun NeuProgressBar(
    progress: Float,
    colorStart: Color,
    colorEnd: Color = colorStart,
    height: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f),
        label = "neu_bar"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .neuInset(cornerRadius = height, offset = 1.5.dp, blur = 3.dp, isCircle = true)
            .padding(1.5.dp)
    ) {
        if (animated > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated.coerceAtLeast(0.06f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(colorStart, colorEnd)))
            )
        }
    }
}

@Composable
fun QrMatrixCanvas(
    payload: String,
    modifier: Modifier = Modifier,
    fgColor: Color = Color(0xFF141824),
    bgColor: Color = Color.White
) {
    val matrix = remember(payload) { QrCodeGenerator.buildMatrix(payload, 25) }
    Box(
        modifier = modifier
            .neuRaised(cornerRadius = 28.dp, offset = 6.dp, blur = 14.dp, surfaceColor = bgColor)
            .padding(18.dp)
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
    val ext = LocalClydeColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val isPreview = LocalInspectionMode.current
        if (isPreview) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_ledger),
                contentDescription = title,
                modifier = Modifier.size(width = 188.dp, height = 126.dp),
                contentScale = ContentScale.Fit
            )
        } else {
            AsyncImage(
                model = R.drawable.img_empty_ledger,
                contentDescription = title,
                modifier = Modifier.size(width = 188.dp, height = 126.dp),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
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
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .neuRaised(cornerRadius = 18.dp, offset = 3.dp, blur = 7.dp, isCircle = true)
                    .clip(CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = ext.accent
                )
            }
        }
    }
}
