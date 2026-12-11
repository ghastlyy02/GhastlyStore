package com.ghastlystore.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Контур фигуры аватарки. Точка строится в полярных координатах,
 * поэтому лепестки получаются мягкими и симметричными.
 */
fun avatarShapePath(
    size: Size,
    kind: AvatarShapeKind,
    rotation: Float = 0f,
    inset: Float = 0f
): Path {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val base = (min(size.width, size.height) / 2f) - inset
    val path = Path()
    if (base <= 0f) return path

    when (kind) {
        AvatarShapeKind.CIRCLE -> {
            path.addOval(
                androidx.compose.ui.geometry.Rect(
                    left = cx - base,
                    top = cy - base,
                    right = cx + base,
                    bottom = cy + base
                )
            )
        }

        AvatarShapeKind.SQUIRKLE -> {
            val corner = base * 0.62f
            path.moveTo(cx - base + corner, cy - base)
            path.lineTo(cx + base - corner, cy - base)
            path.quadraticTo(cx + base, cy - base, cx + base, cy - base + corner)
            path.lineTo(cx + base, cy + base - corner)
            path.quadraticTo(cx + base, cy + base, cx + base - corner, cy + base)
            path.lineTo(cx - base + corner, cy + base)
            path.quadraticTo(cx - base, cy + base, cx - base, cy + base - corner)
            path.lineTo(cx - base, cy - base + corner)
            path.quadraticTo(cx - base, cy - base, cx - base + corner, cy - base)
            path.close()
        }

        else -> {
            val lobes: Int
            val amplitude: Float
            when (kind) {
                AvatarShapeKind.COOKIE -> {
                    lobes = 12
                    amplitude = 0.085f
                }
                AvatarShapeKind.CLOVER -> {
                    lobes = 4
                    amplitude = 0.14f
                }
                AvatarShapeKind.FLOWER -> {
                    lobes = 6
                    amplitude = 0.16f
                }
                else -> {
                    lobes = 8
                    amplitude = 0.10f
                }
            }
            val steps = 240
            val start = -PI / 2.0 + rotation
            for (index in 0..steps) {
                val angle = start + (index.toDouble() / steps) * PI * 2.0
                val wave = cos(lobes * angle).toFloat()
                val radius = base * (1f - amplitude + amplitude * wave)
                val x = cx + radius * cos(angle).toFloat()
                val y = cy + radius * sin(angle).toFloat()
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
        }
    }
    return path
}

/** Shape для clip(): используется там, где нужен обычный Modifier.clip. */
class AvatarShape(
    private val kind: AvatarShapeKind,
    private val lobesHint: Float = 0f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline = Outline.Generic(avatarShapePath(size, kind, lobesHint))
}

private fun DrawScope.drawCover(painter: Painter) {
    val intrinsic = painter.intrinsicSize
    if (intrinsic.width <= 0f || intrinsic.height <= 0f) {
        with(painter) { draw(this@drawCover.size) }
        return
    }
    val factor = ContentScale.Crop.computeScaleFactor(intrinsic, size)
    val dx = (size.width - intrinsic.width * factor.scaleX) / 2f
    val dy = (size.height - intrinsic.height * factor.scaleY) / 2f
    translate(left = dx, top = dy) {
        scale(scaleX = factor.scaleX, scaleY = factor.scaleY, pivot = Offset.Zero) {
            with(painter) { draw(intrinsic) }
        }
    }
}

/**
 * Аватарка-фигура: фото внутри обрезается по выбранной форме,
 * вращается только сама маска, сама картинка остаётся ровной.
 */
@Composable
fun CookieAvatar(
    imageUrl: String,
    name: String,
    size: Dp = 96.dp,
    shape: AvatarShapeKind = AvatarShapeKind.COOKIE,
    spin: Boolean = true,
    modifier: Modifier = Modifier
) {
    val rotation = if (spin) {
        val transition = rememberInfiniteTransition(label = "avatarMaskSpin")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing)
            ),
            label = "avatarMaskAngle"
        )
        value
    } else {
        0f
    }

    val painter = if (imageUrl.isNotBlank()) rememberAsyncImagePainter(imageUrl) else null

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val fillBrush = Brush.linearGradient(
        listOf(primary.copy(alpha = 0.30f), tertiary.copy(alpha = 0.34f))
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val path = avatarShapePath(this.size, shape, rotation)
            // Ровно обрезаем фото по фигуре — никакой внешней обводки вокруг.
            clipPath(path) {
                if (painter != null && painter.intrinsicSize.width > 0f) {
                    drawCover(painter)
                } else {
                    drawPath(path, fillBrush)
                }
            }
        }
        if (imageUrl.isBlank()) {
            Text(
                text = name.trim().take(1).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** Мини-превью фигуры для выбора в настройках профиля. */
@Composable
fun ShapePreview(
    kind: AvatarShapeKind,
    selected: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp
) {
    val active = MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.outline
    val fill: Color = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    Canvas(modifier = modifier.size(size)) {
        val path = avatarShapePath(this.size, kind)
        drawPath(path, fill)
        drawPath(
            path = path,
            color = if (selected) active else idle,
            style = Stroke(width = (if (selected) 2f else 1.2f).dp.toPx())
        )
        if (selected) {
            drawCircle(
                color = active,
                radius = abs(this.size.minDimension * 0.09f),
                center = Offset(this.size.width / 2f, this.size.height / 2f)
            )
        }
    }
}
