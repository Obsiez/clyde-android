package com.example.ui.theme

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws a high-quality dual-layer soft extruded (convex / raised) neumorphic shadow behind a surface:
 * a wide diffused ambient shadow paired with a subtle directional key shadow and soft top-left highlight.
 * Uses BlurMaskFilter via native Canvas so it renders smoothly down to API 24.
 */
@Composable
fun Modifier.neuRaised(
    cornerRadius: Dp = 28.dp,
    offset: Dp = 5.dp,
    blur: Dp = 14.dp,
    surfaceColor: Color? = null,
    highlightColor: Color? = null,
    shadowColor: Color? = null,
    rimBorder: Boolean = true,
    isCircle: Boolean = false
): Modifier {
    val ext = LocalClydeColors.current
    val base = surfaceColor ?: ext.neuSurface
    val hi = highlightColor ?: ext.neuHighlight
    val sh = shadowColor ?: ext.neuShadow
    val shape: Shape = if (isCircle) RoundedCornerShape(percent = 50) else RoundedCornerShape(cornerRadius)

    return this
        .drawBehind {
            val offsetPx = offset.toPx()
            val blurPx = blur.toPx().coerceAtLeast(1f)
            val radiusPx = if (isCircle) size.minDimension / 2f else cornerRadius.toPx()

            drawIntoCanvas { canvas ->
                // Wide ultra-soft ambient shadow for natural depth
                val ambientPaint = Paint().asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = sh.copy(alpha = sh.alpha * 0.52f).toArgb()
                    maskFilter = BlurMaskFilter(blurPx * 1.35f, BlurMaskFilter.Blur.NORMAL)
                }
                // Tighter key contact shadow
                val keyPaint = Paint().asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = sh.copy(alpha = sh.alpha * 0.62f).toArgb()
                    maskFilter = BlurMaskFilter(blurPx * 0.62f, BlurMaskFilter.Blur.NORMAL)
                }
                // Soft top-left luminous highlight (significantly softer in dark mode)
                val lightPaint = Paint().asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = hi.copy(alpha = hi.alpha * (if (ext.isDark) 0.36f else 0.78f)).toArgb()
                    maskFilter = BlurMaskFilter(blurPx * 0.9f, BlurMaskFilter.Blur.NORMAL)
                }

                canvas.nativeCanvas.drawRoundRect(
                    offsetPx * 0.9f,
                    offsetPx * 1.1f,
                    size.width + offsetPx * 0.9f,
                    size.height + offsetPx * 1.1f,
                    radiusPx,
                    radiusPx,
                    ambientPaint
                )
                canvas.nativeCanvas.drawRoundRect(
                    offsetPx * 0.45f,
                    offsetPx * 0.52f,
                    size.width + offsetPx * 0.45f,
                    size.height + offsetPx * 0.52f,
                    radiusPx,
                    radiusPx,
                    keyPaint
                )
                canvas.nativeCanvas.drawRoundRect(
                    -offsetPx * 0.68f,
                    -offsetPx * 0.68f,
                    size.width - offsetPx * 0.68f,
                    size.height - offsetPx * 0.68f,
                    radiusPx,
                    radiusPx,
                    lightPaint
                )
            }
        }
        .clip(shape)
        .background(
            brush = Brush.linearGradient(
                colors = if (ext.isDark) {
                    listOf(lerp(base, Color.White, 0.018f), base)
                } else {
                    listOf(lerp(base, Color.White, 0.24f), base)
                },
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            ),
            shape = shape
        )
        .then(
            if (rimBorder) {
                Modifier.border(
                    width = 0.8.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            ext.neuRim,
                            Color.Transparent,
                            ext.neuShadow.copy(alpha = if (ext.isDark) 0.18f else 0.10f)
                        ),
                        start = Offset.Zero,
                        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                    ),
                    shape = shape
                )
            } else Modifier
        )
}

/**
 * Refined atmospheric floating shadow (ideal for detached floating nav pills — no harsh double border).
 */
@Composable
fun Modifier.neuFloatShadow(
    cornerRadius: Dp = 36.dp,
    offsetY: Dp = 7.dp,
    blur: Dp = 18.dp,
    surfaceColor: Color? = null,
    isCircle: Boolean = true
): Modifier {
    val ext = LocalClydeColors.current
    val base = surfaceColor ?: ext.neuSurfaceAlt
    val shape: Shape = if (isCircle) RoundedCornerShape(percent = 50) else RoundedCornerShape(cornerRadius)
    val shadowAlpha = if (ext.isDark) 0.30f else 0.16f
    val ambientAlpha = if (ext.isDark) 0.18f else 0.09f

    return this
        .drawBehind {
            val dy = offsetY.toPx()
            val blurPx = blur.toPx().coerceAtLeast(1f)
            val radiusPx = if (isCircle) size.minDimension / 2f else cornerRadius.toPx()

            drawIntoCanvas { canvas ->
                val ambientPaint = Paint().asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = Color.Black.copy(alpha = ambientAlpha).toArgb()
                    maskFilter = BlurMaskFilter(blurPx * 1.4f, BlurMaskFilter.Blur.NORMAL)
                }
                val keyPaint = Paint().asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = (if (ext.isDark) Color.Black else ext.neuShadow).copy(alpha = shadowAlpha).toArgb()
                    maskFilter = BlurMaskFilter(blurPx * 0.72f, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.nativeCanvas.drawRoundRect(
                    0f, dy * 1.15f, size.width, size.height + dy * 1.15f, radiusPx, radiusPx, ambientPaint
                )
                canvas.nativeCanvas.drawRoundRect(
                    0f, dy * 0.5f, size.width, size.height + dy * 0.5f, radiusPx, radiusPx, keyPaint
                )
            }
        }
        .clip(shape)
        .background(base, shape)
        .border(
            width = 0.8.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    if (ext.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.85f),
                    if (ext.isDark) Color.White.copy(alpha = 0.02f) else ext.neuShadow.copy(alpha = 0.12f)
                )
            ),
            shape = shape
        )
}

/**
 * Draws a subtle, soft colored elevation shadow beneath an active accent button/pill.
 */
@Composable
fun Modifier.neuGlow(
    glowColor: Color,
    cornerRadius: Dp = 28.dp,
    offsetY: Dp = 4.dp,
    blur: Dp = 12.dp,
    alpha: Float = 0.22f,
    isCircle: Boolean = false
): Modifier = this.drawBehind {
    if (alpha <= 0.001f || glowColor == Color.Transparent) return@drawBehind
    val blurPx = blur.toPx().coerceAtLeast(1f)
    val dy = offsetY.toPx()
    val radiusPx = if (isCircle) size.minDimension / 2f else cornerRadius.toPx()
    drawIntoCanvas { canvas ->
        val paint = Paint().asFrameworkPaint().apply {
            isAntiAlias = true
            color = glowColor.copy(alpha = alpha.coerceIn(0f, 0.36f)).toArgb()
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.nativeCanvas.drawRoundRect(
            2f,
            dy,
            size.width - 2f,
            size.height + dy,
            radiusPx,
            radiusPx,
            paint
        )
    }
}

/**
 * Draws a true recessed (concave / inset) neumorphic well with blurred inner top-left dark shadow
 * and bottom-right inner white highlight.
 */
@Composable
fun Modifier.neuInset(
    cornerRadius: Dp = 24.dp,
    offset: Dp = 3.5.dp,
    blur: Dp = 7.dp,
    wellColor: Color? = null,
    isCircle: Boolean = false
): Modifier {
    val ext = LocalClydeColors.current
    val base = wellColor ?: ext.neuInset
    val darkShadow = ext.neuShadow.copy(alpha = if (ext.isDark) 0.72f else 0.56f)
    val lightEdge = ext.neuHighlight.copy(alpha = if (ext.isDark) 0.20f else 0.85f)
    val shape: Shape = if (isCircle) RoundedCornerShape(percent = 50) else RoundedCornerShape(cornerRadius)

    return this
        .clip(shape)
        .background(base, shape)
        .drawWithContent {
            val radiusPx = if (isCircle) size.minDimension / 2f else cornerRadius.toPx()
            val offsetPx = offset.toPx()
            val blurPx = blur.toPx().coerceAtLeast(1f)

            val innerClip = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = 0f,
                        right = size.width,
                        bottom = size.height,
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                )
            }

            clipPath(innerClip) {
                drawIntoCanvas { canvas ->
                    val outerPad = blurPx * 3f + offsetPx * 2f

                    val darkPath = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(-outerPad, -outerPad, size.width + outerPad, size.height + outerPad))
                        addRoundRect(
                            RoundRect(
                                left = offsetPx,
                                top = offsetPx,
                                right = size.width + offsetPx,
                                bottom = size.height + offsetPx,
                                cornerRadius = CornerRadius(radiusPx, radiusPx)
                            )
                        )
                    }
                    val darkPaint = Paint().asFrameworkPaint().apply {
                        isAntiAlias = true
                        color = darkShadow.toArgb()
                        maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.nativeCanvas.drawPath(darkPath.asAndroidPath(), darkPaint)

                    val lightPath = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(-outerPad, -outerPad, size.width + outerPad, size.height + outerPad))
                        addRoundRect(
                            RoundRect(
                                left = -offsetPx,
                                top = -offsetPx,
                                right = size.width - offsetPx,
                                bottom = size.height - offsetPx,
                                cornerRadius = CornerRadius(radiusPx, radiusPx)
                            )
                        )
                    }
                    val lightPaint = Paint().asFrameworkPaint().apply {
                        isAntiAlias = true
                        color = lightEdge.toArgb()
                        maskFilter = BlurMaskFilter(blurPx * 0.9f, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.nativeCanvas.drawPath(lightPath.asAndroidPath(), lightPaint)
                }
            }

            drawRoundRect(
                color = if (ext.isDark) Color.Black.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.35f),
                topLeft = Offset(0.5f, 0.5f),
                size = Size(size.width - 1f, size.height - 1f),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = 1f)
            )

            drawContent()
        }
}
