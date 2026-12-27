package com.ghastlystore.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Динамическая тональная палитра карточки MD3: все оттенки выводятся из
 * одного доминирующего цвета (HSL), меняются только светлота и насыщенность.
 */
data class GhastlyTonalPalette(
    val background: Color,
    val secondaryButton: Color,
    val progressTrack: Color,
    val primaryButton: Color,
    val onPrimaryButton: Color,
    val title: Color,
    val body: Color,
    val accent: Color
)

fun ghastlyTonalPalette(seed: Color, dark: Boolean): GhastlyTonalPalette {
    val hsl = seedToHsl(seed)
    val hue = hsl[0]
    val sat = hsl[1].coerceIn(0.30f, 0.92f)
    fun tone(s: Float, l: Float): Color = Color.hsl(
        hue = hue,
        saturation = s.coerceIn(0f, 1f),
        lightness = l.coerceIn(0f, 1f)
    )
    return if (dark) {
        GhastlyTonalPalette(
            background = tone(sat * 0.42f, 0.16f),
            secondaryButton = tone(sat * 0.36f, 0.27f),
            progressTrack = tone(sat * 0.32f, 0.31f),
            primaryButton = tone(sat * 0.76f, 0.72f),
            onPrimaryButton = Color.hsl(hue, 0.55f, 0.11f),
            title = Color.hsl(hue, 0.24f, 0.94f),
            body = Color.hsl(hue, 0.24f, 0.73f),
            accent = tone(sat * 0.70f, 0.70f)
        )
    } else {
        GhastlyTonalPalette(
            background = tone(sat * 0.58f, 0.945f),
            secondaryButton = tone(sat * 0.46f, 0.885f),
            progressTrack = tone(sat * 0.36f, 0.865f),
            primaryButton = tone(sat * 0.72f, 0.40f),
            onPrimaryButton = Color.White,
            title = Color.hsl(hue, 0.24f, 0.13f),
            body = Color.hsl(hue, 0.20f, 0.35f),
            accent = tone(sat * 0.72f, 0.42f)
        )
    }
}

private fun seedToHsl(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val l = (max + min) / 2f
    if (max == min) return floatArrayOf(210f, 0.45f, l)
    val d = max - min
    val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
    val h = when (max) {
        r -> ((g - b) / d + if (g < b) 6f else 0f)
        g -> ((b - r) / d + 2f)
        else -> ((r - g) / d + 4f)
    } * 60f
    return floatArrayOf(h, s, l)
}

/** Доминирующий seed карточки приложения: цвет карточки или стабильный тон имени. */
fun ghastlySeedForApp(app: StoreApp): Color {
    if (app.cardColor != CardColor.STANDARD) return Color(app.cardColor.base)
    val hue = ((app.name.hashCode() and 0x7FFFFF00) % 360).toFloat()
    return Color.hsl(hue, 0.52f, 0.48f)
}

/** Одно действие интерактивной группы кнопок MD3. */
data class GhastlyGroupAction(
    val label: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
    val active: Boolean = false,
    val weight: Float = 1f
)

/**
 * GhastlyExpressiveButtonGroup — ряд капсул MD3 Expressive.
 * Нажатая кнопка расширяется на +15% базовой ширины, соседние равномерно
 * отдают место (внешние края ряда остаются неподвижными), скругление
 * морфится 26dp -> 10dp (нажатие), 16dp — активная главная кнопка.
 */
@Composable
fun GhastlyExpressiveButtonGroup(
    actions: List<GhastlyGroupAction>,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
    spacing: Dp = 8.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    activeContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    disabledAlpha: Float = 0.45f
) {
    if (actions.isEmpty()) return
    val progresses = remember(actions.size) { List(actions.size) { Animatable(0f) } }
    Layout(
        modifier = modifier.height(height),
        content = {
            actions.forEachIndexed { index, action ->
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                LaunchedEffect(pressed, action.enabled) {
                    progresses[index].animateTo(
                        targetValue = if (pressed && action.enabled) 1f else 0f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f)
                    )
                }
                val corner by animateDpAsState(
                    targetValue = when {
                        pressed -> 10.dp
                        action.active -> 16.dp
                        else -> 26.dp
                    },
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 620f),
                    label = "ghastlyGroupCorner$index"
                )
                val bg = when {
                    action.active -> activeColor
                    else -> containerColor
                }
                val fg = when {
                    action.active -> activeContentColor
                    else -> contentColor
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(corner))
                        .background(if (action.enabled) bg else bg.copy(alpha = disabledAlpha))
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            enabled = action.enabled,
                            onClick = action.onClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (action.icon != null) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = null,
                                tint = if (action.enabled) fg else fg.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                        }
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (action.enabled) fg else fg.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) { measurables, constraints ->
        val count = measurables.size
        val spacingPx = spacing.roundToPx()
        val width = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            measurables.sumOf { it.maxIntrinsicWidth(0) } + spacingPx * (count - 1)
        }
        val heightPx = if (constraints.hasBoundedHeight) constraints.maxHeight else height.roundToPx()
        val available = (width - spacingPx * (count - 1)).coerceAtLeast(count)
        val weightSum = actions.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(0.001f)
        val base = FloatArray(count) { available * actions[it].weight / weightSum }
        val widths = base.copyOf()
        if (count > 1) {
            for (i in 0 until count) {
                val progress = progresses[i].value
                if (progress > 0.001f) {
                    val more = base[i] * 0.15f * progress
                    val share = more / (count - 1).toFloat()
                    for (j in 0 until count) {
                        if (j != i) widths[j] -= share
                    }
                    widths[i] += more
                }
            }
        }
        val placeables = measurables.mapIndexed { index, measurable ->
            measurable.measure(
                Constraints.fixed(
                    width = widths[index].roundToInt().coerceAtLeast(1),
                    height = heightPx.coerceAtLeast(1)
                )
            )
        }
        layout(width, heightPx) {
            var x = 0
            placeables.forEach { placeable ->
                placeable.placeRelative(x, 0)
                x += placeable.width + spacingPx
            }
        }
    }
}

/**
 * Волнистый индикатор прогресса MD3: пока операция активна, по заполненной
 * части бежит синусоидальная волна с бегунком 4dp x 28dp; на паузе волна
 * плавно выпрямляется в ровную линию.
 */
@Composable
fun GhastlyWavyProgressIndicator(
    progress: Float,
    active: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 28.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    fillColor: Color = MaterialTheme.colorScheme.primary,
    dividerColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val phaseTransition = rememberInfiniteTransition(label = "ghastlyWavyProgress")
    val phase by phaseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing)
        ),
        label = "ghastlyWavePhase"
    )
    val amplitudeProgress by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 210f),
        label = "ghastlyWaveAmplitude"
    )
    val safeProgress = progress.coerceIn(0f, 1f)
    androidx.compose.foundation.Canvas(modifier = modifier.height(height)) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val trackH = 8.dp.toPx()
        val cy = h / 2f
        val radius = CornerRadius(trackH / 2f, trackH / 2f)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, cy - trackH / 2f),
            size = Size(w, trackH),
            cornerRadius = radius
        )
        val fillW = w * safeProgress
        if (fillW > 1f) {
            val corner = CornerRadius(minOf(trackH / 2f, fillW / 2f), trackH / 2f)
            val clip = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = cy - trackH / 2f,
                        right = fillW,
                        bottom = cy + trackH / 2f,
                        cornerRadius = corner
                    )
                )
            }
            clipPath(clip) {
                val amp = 3.2.dp.toPx() * amplitudeProgress
                val waveLen = 46.dp.toPx().coerceAtLeast(1f)
                val path = Path()
                path.moveTo(0f, cy + trackH / 2f)
                val bottomY = cy + trackH / 2f
                path.lineTo(0f, cy - trackH / 2f + sin(phase).toFloat() * amp)
                var x = 0f
                val step = 3.dp.toPx()
                while (x <= fillW + step) {
                    val px = minOf(x, fillW)
                    val y = cy - trackH / 2f + sin(px / waveLen * 2f * PI.toFloat() + phase).toFloat() * amp
                    path.lineTo(px, y)
                    x += step
                }
                path.lineTo(fillW, bottomY)
                path.close()
                drawPath(path = path, color = fillColor)
            }
        }
        // Вертикальный бегунок 4dp x 28dp на границе заполнения.
        if (safeProgress > 0.005f) {
            val runnerW = 4.dp.toPx()
            val runnerH = minOf(28.dp.toPx(), h)
            val cx = (fillW).coerceIn(runnerW / 2f, w - runnerW / 2f)
            drawRoundRect(
                color = dividerColor,
                topLeft = Offset(cx - runnerW / 2f, cy - runnerH / 2f),
                size = Size(runnerW, runnerH),
                cornerRadius = CornerRadius(runnerW / 2f, runnerW / 2f)
            )
        }
    }
}

/** Главная кнопка MD3 с тональной окраской и морфингом скругления. */
@Composable
fun GhastlyMd3PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    active: Boolean = false,
    seed: Color? = null,
    height: Dp = 54.dp
) {
    val dark = LocalGhastlyDark.current
    val baseSeed = seed ?: MaterialTheme.colorScheme.primary
    val palette = remember(baseSeed, dark) { ghastlyTonalPalette(baseSeed, dark) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = when {
            pressed -> 10.dp
            active -> 16.dp
            else -> 26.dp
        },
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 620f),
        label = "ghastlyMd3BtnCorner"
    )
    val bg = if (enabled) palette.primaryButton else palette.secondaryButton
    val fg = if (enabled) palette.onPrimaryButton else palette.body
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(corner))
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
