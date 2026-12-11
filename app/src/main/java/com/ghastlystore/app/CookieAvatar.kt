package com.ghastlystore.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Волнистый «печенька»-контур Material You: 12 мягких лепестков. */
private fun cookiePath(
    size: Size,
    lobes: Int = 12,
    amplitude: Float = 0.09f,
    inset: Float = 0f
): Path {
    val path = Path()
    val cx = size.width / 2f
    val cy = size.height / 2f
    val radius = (min(size.width, size.height) / 2f) - inset
    if (radius <= 0f) return path

    val steps = 360
    for (i in 0..steps) {
        val angle = (i.toDouble() / steps) * Math.PI * 2.0
        val r = radius * (1f - amplitude + amplitude * cos(lobes * angle).toFloat())
        val x = cx + r * cos(angle).toFloat()
        val y = cy + r * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/** Shape для clip(): аватарка обрезается «печенькой». */
class CookieShape(
    private val lobes: Int = 12,
    private val amplitude: Float = 0.09f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline = Outline.Generic(cookiePath(size, lobes, amplitude))
}

/**
 * Аватарка-печенька: волнистый контур, вращающаяся градиентная рамка
 * и неподвижное фото внутри.
 */
@Composable
fun CookieAvatar(
    imageUrl: String,
    name: String,
    size: Dp = 96.dp,
    cookie: Boolean = true,
    spin: Boolean = true,
    modifier: Modifier = Modifier
) {
    val shape: Shape = remember(cookie) { if (cookie) CookieShape() else CircleShape }

    val rotation = if (spin && cookie) {
        val transition = rememberInfiniteTransition(label = "cookieSpin")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cookieAngle"
        )
        value
    } else {
        0f
    }

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val secondary = MaterialTheme.colorScheme.secondary
    val frameBrush = remember(primary, tertiary, secondary) {
        Brush.sweepGradient(listOf(primary, tertiary, secondary, primary))
    }
    val bodyBrush = remember(primary, tertiary) {
        Brush.linearGradient(listOf(primary.copy(alpha = 0.28f), tertiary.copy(alpha = 0.30f)))
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (cookie) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = rotation }
            ) {
                val path = cookiePath(this.size, 12, 0.09f, inset = 2.dp.toPx())
                drawPath(
                    path = path,
                    brush = frameBrush,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (cookie) size * 0.10f else 0.dp)
                .clip(shape)
                .background(bodyBrush),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.trim().take(1).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (imageUrl.isNotBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
