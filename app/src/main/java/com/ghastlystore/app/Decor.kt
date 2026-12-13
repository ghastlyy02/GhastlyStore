package com.ghastlystore.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Фирменные «узорчики» Material You / Google Pixel: скруглённые клеверы,
 * звёзды, волнистые круги и мягкие таблетки. Рисуются на фоне шапки,
 * пустых состояний и крупных акцентных карточек и очень медленно «дышат».
 * Контент, переданный внутрь, остаётся неподвижным и лежит поверх узоров.
 */
@Composable
fun MaterialYouMotif(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {}
) {
    val transition = rememberInfiniteTransition(label = "materialYouMotif")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing)
        ),
        label = "materialYouMotifPhase"
    )
    val primary = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    val tertiary = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f)
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawMotifs(phase, primary, tertiary)
        }
        content()
    }
}

private fun DrawScope.drawMotifs(phase: Float, primary: Color, tertiary: Color) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val t = phase * (2f * PI.toFloat())

    drawClover(Offset(w * 0.16f, h * 0.22f), w * 0.10f, primary, t)
    drawStar(Offset(w * 0.84f, h * 0.18f), w * 0.075f, tertiary, t + 1.1f)
    drawTablet(Offset(w * 0.70f, h * 0.76f), w * 0.15f, primary, t + 2.4f)
    drawWaveCircle(Offset(w * 0.20f, h * 0.82f), w * 0.075f, tertiary, t + 3.2f)
    drawStar(Offset(w * 0.52f, h * 0.46f), w * 0.045f, primary, t + 4.6f)
}

/** Скруглённый клевер из трёх мягких лепестков. */
private fun DrawScope.drawClover(center: Offset, radius: Float, color: Color, phase: Float) {
    val r = radius * (0.9f + 0.12f * sin(phase))
    val petal = r * 0.56f
    for (i in 0 until 3) {
        val angle = phase * 0.25f + i * (2f * PI.toFloat() / 3f)
        drawCircle(
            color = color,
            radius = petal,
            center = Offset(
                center.x + cos(angle) * r * 0.48f,
                center.y + sin(angle) * r * 0.48f
            )
        )
    }
    drawCircle(color = color, radius = r * 0.34f, center = center)
}

/** Звезда с мягким покачиванием. */
private fun DrawScope.drawStar(center: Offset, radius: Float, color: Color, phase: Float) {
    val r = radius * (0.9f + 0.1f * sin(phase))
    rotate(degrees = sin(phase) * 16f, pivot = center) {
        drawPath(starPath(center, r, phase * 0.18f), color)
    }
}

private fun starPath(center: Offset, radius: Float, rotation: Float, points: Int = 5): Path {
    val path = Path()
    val inner = radius * 0.44f
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) radius else inner
        val angle = rotation - PI.toFloat() / 2f + i * PI.toFloat() / points
        val x = center.x + cos(angle) * r
        val y = center.y + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/** Мягкая «таблетка», слегка покачивается. */
private fun DrawScope.drawTablet(center: Offset, radius: Float, color: Color, phase: Float) {
    val width = radius * (1f + 0.1f * sin(phase))
    val height = radius * 0.52f
    rotate(degrees = 14f + sin(phase * 0.7f) * 9f, pivot = center) {
        drawRoundRect(
            color = color,
            topLeft = Offset(center.x - width / 2f, center.y - height / 2f),
            size = Size(width, height),
            cornerRadius = CornerRadius(height / 2f, height / 2f)
        )
    }
}

/** Волнистый круг-контур, медленно пульсирует. */
private fun DrawScope.drawWaveCircle(center: Offset, radius: Float, color: Color, phase: Float) {
    val path = Path()
    val steps = 96
    for (i in 0..steps) {
        val angle = i.toFloat() / steps * 2f * PI.toFloat()
        val r = radius * (1f + 0.12f * sin(angle * 6f + phase))
        val x = center.x + cos(angle) * r
        val y = center.y + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color, style = Stroke(width = radius * 0.16f))
}
