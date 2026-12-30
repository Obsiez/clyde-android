package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import kotlin.math.min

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

    var scale by remember(sourceUri) { mutableFloatStateOf(1f) }
    var offsetX by remember(sourceUri) { mutableFloatStateOf(0f) }
    var offsetY by remember(sourceUri) { mutableFloatStateOf(0f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(sourceUri) {
        val loaded = withContext(Dispatchers.IO) { decodeSampledBitmap(context, sourceUri, 1440) }
        if (loaded == null) loadError = true else bitmap = loaded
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
                Text("Crop Photo", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Pinch, drag, or slide to zoom and frame.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val bmp = bitmap
                when {
                    loadError -> {
                        Box(
                            modifier = Modifier.size(260.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Could not load selected image.", color = ext.danger)
                        }
                    }
                    bmp == null -> {
                        Box(
                            modifier = Modifier.size(260.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ext.accent)
                        }
                    }
                    else -> {
                        // Use ContentScale.Fit so the FULL photo starts uncropped & visible at scale = 1f.
                        // Compute exact pan bounds matching the scaled image dimensions.
                        fun clampOffset(rawX: Float, rawY: Float, currentScale: Float): Pair<Float, Float> {
                            val viewW = boxSize.width.toFloat().coerceAtLeast(1f)
                            val viewH = boxSize.height.toFloat().coerceAtLeast(1f)
                            val fitScale = min(viewW / bmp.width.toFloat(), viewH / bmp.height.toFloat())
                            val dispW = bmp.width * fitScale * currentScale
                            val dispH = bmp.height * fitScale * currentScale
                            val maxPanX = ((dispW - viewW * 0.25f) * 0.5f).coerceAtLeast(viewW * 0.25f)
                            val maxPanY = ((dispH - viewH * 0.25f) * 0.5f).coerceAtLeast(viewH * 0.25f)
                            return rawX.coerceIn(-maxPanX, maxPanX) to rawY.coerceIn(-maxPanY, maxPanY)
                        }

                        Box(
                            modifier = Modifier
                                .size(268.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF10131A))
                                .onSizeChanged { boxSize = it }
                                .pointerInput(bmp, boxSize) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                        scale = nextScale
                                        val (cx, cy) = clampOffset(offsetX + pan.x, offsetY + pan.y, nextScale)
                                        offsetX = cx
                                        offsetY = cy
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Crop preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offsetX
                                        translationY = offsetY
                                    }
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = min(size.width, size.height) * 0.43f
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val mask = Path().apply {
                                    fillType = PathFillType.EvenOdd
                                    addRect(Rect(0f, 0f, size.width, size.height))
                                    addOval(Rect(cx - r, cy - r, cx + r, cy + r))
                                }
                                drawPath(mask, color = Color.Black.copy(alpha = 0.56f))
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.85f),
                                    radius = r,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "${String.format("%.1f", scale)}×",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = scale,
                                onValueChange = { next ->
                                    scale = next
                                    val (cx, cy) = clampOffset(offsetX, offsetY, next)
                                    offsetX = cx
                                    offsetY = cy
                                },
                                valueRange = 1f..4f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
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
                        enabled = bmp != null && !isSaving,
                        onClick = {
                            val current = bmp ?: return@ClydePillButton
                            isSaving = true
                            val savedPath = cropAndSaveBitmap(
                                context = context,
                                source = current,
                                viewSize = boxSize.width.coerceAtLeast(1),
                                scale = scale,
                                offsetX = offsetX,
                                offsetY = offsetY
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

private fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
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
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    } catch (_: Exception) {
        null
    }
}

/**
 * Matches ContentScale.Fit + graphicsLayer(scale, offsetX, offsetY) exactly so the saved
 * 512x512 avatar mirrors what the user framed inside the circular crop mask.
 */
private fun cropAndSaveBitmap(
    context: Context,
    source: Bitmap,
    viewSize: Int,
    scale: Float,
    offsetX: Float,
    offsetY: Float
): String? {
    return try {
        val viewF = viewSize.toFloat()
        val fitScale = min(viewF / source.width.toFloat(), viewF / source.height.toFloat())
        val totalScale = fitScale * scale
        val cropDiaView = viewF * 0.86f
        val targetSize = 512
        val outScale = targetSize.toFloat() / cropDiaView

        val output = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(AndroidColor.rgb(20, 23, 32))

        val matrix = Matrix().apply {
            // Center source image at origin, scale to view pixels, apply user pan, shift relative to crop center, then scale to output
            postTranslate(-source.width / 2f, -source.height / 2f)
            postScale(totalScale, totalScale)
            postTranslate(offsetX, offsetY)
            postScale(outScale, outScale)
            postTranslate(targetSize / 2f, targetSize / 2f)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)

        val dir = File(context.filesDir, "contact_photos").apply { mkdirs() }
        val file = File(dir, "avatar_${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { out ->
            output.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        Uri.fromFile(file).toString()
    } catch (_: Exception) {
        null
    }
}
