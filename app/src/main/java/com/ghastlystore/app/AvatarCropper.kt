package com.ghastlystore.app

import android.graphics.Bitmap
import android.graphics.Paint
import android.net.Uri
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Квадратный кроппер аватарки в духе Telegram: фото заполняет экран,
 * по центру — квадратная рамка, края затемнены. Фото можно двигать пальцем
 * и масштабировать щипком. «Готово» вырезает ровно то, что видно в рамке,
 * и отдаёт Bitmap 512×512.
 */
@Composable
fun AvatarCropperDialog(
    uri: Uri,
    onCancel: () -> Unit,
    onConfirm: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    var source by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var error by remember(uri) { mutableStateOf<String?>(null) }

    LaunchedEffect(uri) {
        error = null
        source = null
        val result = withContext(Dispatchers.IO) {
            runCatching { ImageUtils.decodeOriented(context, uri, maxSize = 2048) }
        }
        result.onSuccess { source = it }
            .onFailure { error = it.message?.takeIf { m -> m.isNotBlank() } ?: "Не удалось открыть фото" }
    }

    // Масштаб относительно «cover»-подгонки и сдвиг центра фото от центра экрана.
    var zoom by remember(uri) { mutableStateOf(1f) }
    var offset by remember(uri) { mutableStateOf(Offset.Zero) }
    var canvasSize by remember(uri) { mutableStateOf(Size.Zero) }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF08080C))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancel) {
                    Text("Отмена", color = Color.White, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Аватарка",
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    enabled = source != null,
                    onClick = {
                        val bitmap = source ?: return@TextButton
                        val size = canvasSize
                        if (size.width <= 0f || size.height <= 0f) return@TextButton
                        val cropped = cropAvatar(bitmap, size, zoom, offset)
                        if (cropped != null) {
                            onConfirm(cropped)
                        } else {
                            android.widget.Toast.makeText(
                                context,
                                "Не удалось подготовить фото. Выберите другое",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text(
                        text = "Готово",
                        color = if (source != null) Color(0xFF8CE3CF) else Color.White.copy(alpha = 0.4f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()) {
                val bitmap = source
                val failure = error
                when {
                    bitmap != null -> {
                        val image = remember(bitmap) { bitmap.asImageBitmap() }
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { canvasSize = Size(it.width.toFloat(), it.height.toFloat()) }
                                .pointerInput(bitmap, canvasSize) {
                                    if (canvasSize.width <= 0f || canvasSize.height <= 0f) return@pointerInput
                                    val baseScale = baseCoverScale(
                                        canvasSize,
                                        bitmap.width.toFloat(),
                                        bitmap.height.toFloat()
                                    )
                                    val frame = frameSide(canvasSize)
                                    detectTransformGestures { centroid, pan, gestureZoom, _ ->
                                        val nextZoom = (zoom * gestureZoom).coerceIn(1f, 6f)
                                        val factor = nextZoom / zoom
                                        val canvasCenter = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                                        val nextOffset = (offset + canvasCenter - centroid) * factor +
                                            (centroid - canvasCenter) + pan
                                        zoom = nextZoom
                                        offset = clampOffset(
                                            offset = nextOffset,
                                            canvasSize = canvasSize,
                                            frame = frame,
                                            imageW = bitmap.width.toFloat() * baseScale * nextZoom,
                                            imageH = bitmap.height.toFloat() * baseScale * nextZoom
                                        )
                                    }
                                }
                        ) {
                            val baseScale = baseCoverScale(
                                size,
                                bitmap.width.toFloat(),
                                bitmap.height.toFloat()
                            )
                            val drawScale = baseScale * zoom
                            val dstW = bitmap.width * drawScale
                            val dstH = bitmap.height * drawScale
                            val cx = size.width / 2f + offset.x
                            val cy = size.height / 2f + offset.y
                            drawImage(
                                image = image,
                                dstOffset = IntOffset(
                                    (cx - dstW / 2f).roundToInt(),
                                    (cy - dstH / 2f).roundToInt()
                                ),
                                dstSize = IntSize(dstW.roundToInt(), dstH.roundToInt())
                            )

                            // Затемнение вокруг квадратной рамки.
                            val frame = frameSide(size)
                            val left = (size.width - frame) / 2f
                            val top = (size.height - frame) / 2f
                            val scrim = Color.Black.copy(alpha = 0.62f)
                            drawRect(
                                color = scrim,
                                topLeft = Offset(0f, 0f),
                                size = Size(size.width, top)
                            )
                            drawRect(
                                color = scrim,
                                topLeft = Offset(0f, top + frame),
                                size = Size(size.width, (size.height - top - frame).coerceAtLeast(0f))
                            )
                            drawRect(
                                color = scrim,
                                topLeft = Offset(0f, top),
                                size = Size(left, frame)
                            )
                            drawRect(
                                color = scrim,
                                topLeft = Offset(left + frame, top),
                                size = Size((size.width - left - frame).coerceAtLeast(0f), frame)
                            )

                            // Аккуратная белая рамка и уголки.
                            drawRect(
                                color = Color.White.copy(alpha = 0.9f),
                                topLeft = Offset(left, top),
                                size = Size(frame, frame),
                                style = Stroke(width = 2.dp.toPx())
                            )
                            val corner = frame * 0.12f
                            val stroke = 4.dp.toPx()
                            val accent = Color(0xFF8CE3CF)
                            drawLine(accent, Offset(left, top), Offset(left + corner, top), stroke)
                            drawLine(accent, Offset(left, top), Offset(left, top + corner), stroke)
                            drawLine(
                                accent,
                                Offset(left + frame, top),
                                Offset(left + frame - corner, top),
                                stroke
                            )
                            drawLine(
                                accent,
                                Offset(left + frame, top),
                                Offset(left + frame, top + corner),
                                stroke
                            )
                            drawLine(
                                accent,
                                Offset(left, top + frame),
                                Offset(left + corner, top + frame),
                                stroke
                            )
                            drawLine(
                                accent,
                                Offset(left, top + frame),
                                Offset(left, top + frame - corner),
                                stroke
                            )
                            drawLine(
                                accent,
                                Offset(left + frame, top + frame),
                                Offset(left + frame - corner, top + frame),
                                stroke
                            )
                            drawLine(
                                accent,
                                Offset(left + frame, top + frame),
                                Offset(left + frame, top + frame - corner),
                                stroke
                            )
                        }
                    }

                    failure != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = failure,
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(12.dp))
                            TextButton(onClick = onCancel) {
                                Text("Закрыть", color = Color(0xFF8CE3CF))
                            }
                        }
                    }

                    else -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(30.dp),
                                color = Color(0xFF8CE3CF),
                                strokeWidth = 3.dp
                            )
                        }
                    }
                }
            }

            Text(
                text = "Двигайте фото и масштабируйте щипком",
                color = Color.White.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

/** Сторона квадратной рамки: почти вся короткая сторона экрана. */
private fun frameSide(size: Size): Float = min(size.width, size.height) * 0.92f

private fun baseCoverScale(size: Size, imageW: Float, imageH: Float): Float {
    if (imageW <= 0f || imageH <= 0f) return 1f
    return max(size.width / imageW, size.height / imageH)
}

/** Не даём фото «отъехать» так, чтобы в рамке появились пустые края. */
private fun clampOffset(
    offset: Offset,
    canvasSize: Size,
    frame: Float,
    imageW: Float,
    imageH: Float
): Offset {
    val maxX = max(0f, imageW / 2f - frame / 2f)
    val maxY = max(0f, imageH / 2f - frame / 2f)
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY)
    )
}

/**
 * Вырезает квадрат из центра экрана ровно так, как он виден в рамке,
 * и возвращает Bitmap 512×512.
 */
private fun cropAvatar(
    source: Bitmap,
    canvasSize: Size,
    zoom: Float,
    offset: Offset
): Bitmap? {
    if (canvasSize.width <= 0f || canvasSize.height <= 0f) return null
    return try {
        val frame = frameSide(canvasSize)
        val out = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        val k = 512f / frame
        canvas.scale(k, k)
        canvas.translate(
            -(canvasSize.width - frame) / 2f,
            -(canvasSize.height - frame) / 2f
        )
        val baseScale = baseCoverScale(
            canvasSize,
            source.width.toFloat(),
            source.height.toFloat()
        )
        canvas.translate(
            canvasSize.width / 2f + offset.x,
            canvasSize.height / 2f + offset.y
        )
        val drawScale = baseScale * zoom
        canvas.scale(drawScale, drawScale)
        canvas.translate(-source.width / 2f, -source.height / 2f)
        canvas.drawBitmap(source, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        out
    } catch (t: Throwable) {
        null
    }
}
