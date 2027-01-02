package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalClydeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Clean square avatar crop dialog:
 * - Default app typography header ("Crop Photo").
 * - Borderless square crop viewport filled seamlessly with full-proportion image (zero black bars).
 * - Crisp circular avatar preview cutout inside the square.
 * - Smooth pinch-to-zoom, drag-to-pan, and zoom slider strictly clamped to image edges.
 */
@Composable
fun PhotoCropDialog(
    sourceUri: Uri,
    onDismiss: () -> Unit,
    onCropped: (String) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalClydeColors.current
    var bitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
    var loadError by remember(sourceUri) { mutableStateOf(false) }

    var zoom by remember(sourceUri) { mutableFloatStateOf(1f) }
    var offsetX by remember(sourceUri) { mutableFloatStateOf(0f) }
    var offsetY by remember(sourceUri) { mutableFloatStateOf(0f) }
    var viewportPx by remember(sourceUri) { mutableFloatStateOf(0f) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(sourceUri) {
        val loaded = withContext(Dispatchers.IO) { decodeOrientedBitmap(context, sourceUri, 1800) }
        if (loaded == null) loadError = true else bitmap = loaded
    }

    fun clampOffset(bmp: Bitmap, boxPx: Float, targetZoom: Float, rawX: Float, rawY: Float): Pair<Float, Float> {
        if (boxPx <= 0f) return 0f to 0f
        val baseScale = max(boxPx / bmp.width.toFloat(), boxPx / bmp.height.toFloat())
        val drawnW = bmp.width * baseScale * targetZoom
        val drawnH = bmp.height * baseScale * targetZoom
        val maxX = max(0f, (drawnW - boxPx) / 2f)
        val maxY = max(0f, (drawnH - boxPx) / 2f)
        return rawX.coerceIn(-maxX, maxX) to rawY.coerceIn(-maxY, maxY)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(ext.neuCanvas)
                .padding(22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Crop Photo",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                val bmp = bitmap
                when {
                    loadError -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Could not load selected image.", color = ext.danger)
                        }
                    }
                    bmp == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ext.accent)
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .onSizeChanged { size ->
                                    val measured = min(size.width, size.height).toFloat()
                                    if (measured > 0f && measured != viewportPx) {
                                        viewportPx = measured
                                        val (cx, cy) = clampOffset(bmp, measured, zoom, offsetX, offsetY)
                                        offsetX = cx
                                        offsetY = cy
                                    }
                                }
                                .pointerInput(bmp) {
                                    detectTransformGestures { _, pan, gestureZoom, _ ->
                                        val nextZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                                        val (cx, cy) = clampOffset(
                                            bmp = bmp,
                                            boxPx = viewportPx,
                                            targetZoom = nextZoom,
                                            rawX = offsetX + pan.x,
                                            rawY = offsetY + pan.y
                                        )
                                        zoom = nextZoom
                                        offsetX = cx
                                        offsetY = cy
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val boxW = size.width
                                val boxH = size.height
                                val bmpW = imageBitmap.width.toFloat()
                                val bmpH = imageBitmap.height.toFloat()
                                val baseScale = max(boxW / bmpW, boxH / bmpH)
                                val totalScale = baseScale * zoom
                                val drawnW = bmpW * totalScale
                                val drawnH = bmpH * totalScale
                                val dstLeft = (boxW - drawnW) / 2f + offsetX
                                val dstTop = (boxH - drawnH) / 2f + offsetY
                                drawImage(
                                    image = imageBitmap,
                                    dstOffset = IntOffset(floor(dstLeft).toInt(), floor(dstTop).toInt()),
                                    dstSize = IntSize(
                                        ceil(drawnW).toInt().coerceAtLeast(1),
                                        ceil(drawnH).toInt().coerceAtLeast(1)
                                    ),
                                    filterQuality = FilterQuality.Medium
                                )
                            }

                            // Circular preview mask inside the borderless square crop viewport
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val mask = Path().apply {
                                    fillType = PathFillType.EvenOdd
                                    addRect(Rect(0f, 0f, size.width, size.height))
                                    addOval(Rect(0f, 0f, size.width, size.height))
                                }
                                drawPath(
                                    path = mask,
                                    color = Color.Black.copy(alpha = 0.44f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "${(zoom * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = zoom,
                                onValueChange = { next ->
                                    val clampedZoom = next.coerceIn(1f, 4f)
                                    val (cx, cy) = clampOffset(
                                        bmp = bmp,
                                        boxPx = viewportPx,
                                        targetZoom = clampedZoom,
                                        rawX = offsetX,
                                        rawY = offsetY
                                    )
                                    zoom = clampedZoom
                                    offsetX = cx
                                    offsetY = cy
                                },
                                valueRange = 1f..4f,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ClydePillButton(
                                text = "Cancel",
                                secondary = true,
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f)
                            )
                            ClydePillButton(
                                text = if (isSaving) "Saving..." else "Apply",
                                enabled = !isSaving && viewportPx > 0f,
                                onClick = {
                                    isSaving = true
                                    val savedPath = cropSquareFromOriginal(
                                        context = context,
                                        source = bmp,
                                        zoom = zoom,
                                        panX = offsetX,
                                        panY = offsetY,
                                        viewportSizePx = viewportPx
                                    )
                                    isSaving = false
                                    if (savedPath != null) onCropped(savedPath) else onDismiss()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun decodeOrientedBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return null

        val orientation = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val rotation = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (rotation == 0f) {
            decoded
        } else {
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        }
    } catch (_: Exception) {
        null
    }
}

/**
 * Slices the exact square currently visible inside the cover-fit crop viewport
 * directly out of the unmodified oriented bitmap.
 */
private fun cropSquareFromOriginal(
    context: Context,
    source: Bitmap,
    zoom: Float,
    panX: Float,
    panY: Float,
    viewportSizePx: Float
): String? {
    return try {
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        val baseScale = max(viewportSizePx / w, viewportSizePx / h)
        val totalScale = baseScale * zoom.coerceIn(1f, 4f)

        val visibleSide = (viewportSizePx / totalScale).coerceIn(1f, min(w, h))
        val centerX = w / 2f - (panX / totalScale)
        val centerY = h / 2f - (panY / totalScale)

        val left = (centerX - visibleSide / 2f).roundToInt().coerceIn(0, (source.width - visibleSide.roundToInt()).coerceAtLeast(0))
        val top = (centerY - visibleSide / 2f).roundToInt().coerceIn(0, (source.height - visibleSide.roundToInt()).coerceAtLeast(0))
        val side = visibleSide.roundToInt().coerceIn(1, min(source.width - left, source.height - top))

        val cropped = Bitmap.createBitmap(source, left, top, side, side)
        val out = if (side > 720) {
            Bitmap.createScaledBitmap(cropped, 720, 720, true)
        } else {
            cropped
        }

        val dir = File(context.filesDir, "contact_photos").apply { mkdirs() }
        val file = File(dir, "avatar_${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { stream ->
            out.compress(Bitmap.CompressFormat.JPEG, 92, stream)
        }
        if (cropped !== source && cropped !== out) cropped.recycle()
        Uri.fromFile(file).toString()
    } catch (_: Exception) {
        null
    }
}
