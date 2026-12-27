package com.ghastlystore.app

import android.os.SystemClock

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.StarHalf
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Мгновенный клик без ripple и без задержки: индикатор Material
 * не создаётся вовсе, поэтому отклик приходит в том же кадре.
 */
fun Modifier.instantClick(onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    this.clickable(
        interactionSource = interaction,
        indication = null,
        onClick = onClick
    )
}

/**
 * Нажатие с мягкой пружиной — применяется к карточкам и кнопкам.
 *
 * Масштаб живёт в [Animatable] и читается только внутри `graphicsLayer`,
 * то есть в фазе отрисовки. Нажатие больше не вызывает ни рекомпозицию,
 * ни повторный layout — карточка не «дёргает» список при тапе.
 */
fun Modifier.springClick(onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(interaction) {
        interaction.interactions.collect { event ->
            when (event) {
                is PressInteraction.Press -> scope.launch {
                    scale.animateTo(
                        0.965f,
                        spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)
                    )
                }
                is PressInteraction.Release,
                is PressInteraction.Cancel -> scope.launch {
                    scale.animateTo(
                        1f,
                        spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)
                    )
                }
            }
        }
    }
    this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

/**
 * Фирменный импульсный морфинг Google Pixel: капсула/круг при любом,
 * даже самом коротком тапе упруго сжимается в мягкий скруглённый квадрат
 * и с живой пружиной отскакивает обратно.
 *
 * Скругление и масштаб считаются внутри `graphicsLayer`, поэтому
 * анимация не вызывает рекомпозицию соседних карточек и держит 120 FPS.
 */
fun Modifier.pixelSpringMorph(
    interactionSource: MutableInteractionSource,
    isCircle: Boolean = false
): Modifier = composed {
    val scale = remember { Animatable(1f) }
    val morph = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(interactionSource) {
        var pressStartTime = 0L
        var animationJob: Job? = null
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    pressStartTime = SystemClock.uptimeMillis()
                    animationJob?.cancel()
                    animationJob = scope.launch {
                        coroutineScope {
                            launch {
                                scale.animateTo(
                                    targetValue = 0.94f,
                                    animationSpec = tween(durationMillis = 90)
                                )
                            }
                            launch {
                                morph.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 90)
                                )
                            }
                        }
                    }
                }
                is PressInteraction.Release,
                is PressInteraction.Cancel -> {
                    val elapsed = SystemClock.uptimeMillis() - pressStartTime
                    animationJob?.cancel()
                    animationJob = scope.launch {
                        if (interaction is PressInteraction.Release && elapsed < 90L) {
                            // Быстрый тап: доводим квадрат за 65 мс и сразу
                            // без паузы отпружиниваем обратно в круг.
                            coroutineScope {
                                launch {
                                    scale.animateTo(
                                        targetValue = 0.94f,
                                        animationSpec = tween(durationMillis = 65)
                                    )
                                }
                                launch {
                                    morph.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(durationMillis = 65)
                                    )
                                }
                            }
                        }
                        val elastic = spring<Float>(
                            dampingRatio = 0.54f,
                            stiffness = 380f
                        )
                        coroutineScope {
                            launch { scale.animateTo(1f, animationSpec = elastic) }
                            launch { morph.animateTo(0f, animationSpec = elastic) }
                        }
                    }
                }
            }
        }
    }

    this.graphicsLayer {
        val pressAmount = morph.value
        scaleX = scale.value
        scaleY = scale.value
        val minSide = minOf(size.width, size.height)
        if (minSide > 0f) {
            val restCorner = minSide / 2f
            val pressedCorner = (if (isCircle) 13.dp else 12.dp)
                .toPx()
                .coerceAtMost(restCorner)
            val corner = (restCorner + (pressedCorner - restCorner) * pressAmount)
                .coerceIn(0f, restCorner)
            shape = RoundedCornerShape(corner.toDp())
            clip = true
        }
    }
}

/**
 * Форма элемента сегментированного списка: внешние углы 24dp,
 * внутренние — 10dp в Liquid Glass и 6dp в MD3.
 */
@Composable
fun segmentedCardShape(index: Int, count: Int): Shape {
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val inner = if (glass) 10.dp else 6.dp
    val outer = if (glass) 22.dp else 24.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(
            topStart = outer,
            topEnd = outer,
            bottomStart = inner,
            bottomEnd = inner
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = inner,
            topEnd = inner,
            bottomStart = outer,
            bottomEnd = outer
        )
        else -> RoundedCornerShape(inner)
    }
}

/**
 * Строка-тумблер в стиле Material 3 Expressive / ttcuz:
 * слева иконка-подложка 40dp, которая при включении пружинисто
 * поворачивается на 90° и морфирует из идеального круга в мягкую
 * 10-волновую «печеньку», а сама иконка остаётся ровной.
 * Справа — пружинный Pixel-тумблер с векторной галочкой.
 */
@Composable
fun ExpressiveToggleRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(24.dp)
) {
    val c = MaterialTheme.colorScheme
    val morphSpring = spring<Float>(dampingRatio = 0.55f, stiffness = 260f)
    val morph by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = morphSpring,
        label = "toggleCookieMorph"
    )
    val rotation by animateFloatAsState(
        targetValue = if (checked) 90f else 0f,
        animationSpec = morphSpring,
        label = "toggleCookieRotation"
    )
    val colorMix = morph.coerceIn(0f, 1f)
    val interaction = remember { MutableInteractionSource() }
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val resolvedShape = if (glass) RoundedCornerShape(22.dp) else shape

    GhastlyGlassBox(
        modifier = modifier.fillMaxWidth(),
        shape = resolvedShape,
        glass = glass
    ) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(resolvedShape)
            .background(if (glass) Color.Transparent else c.surfaceContainerHigh)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled
            ) { onCheckedChange(!checked) },
        shape = resolvedShape,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { rotationZ = rotation }
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseRadius = minOf(size.width, size.height) * 0.45f
                    val samples = 80
                    val wavePath = Path()
                    for (i in 0..samples) {
                        val angle = (i.toFloat() / samples.toFloat()) * (2f * PI.toFloat())
                        val wave = 1f + morph * 0.085f * sin(10f * angle)
                        val radius = baseRadius * wave
                        val x = center.x + cos(angle) * radius
                        val y = center.y + sin(angle) * radius
                        if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                    }
                    wavePath.close()
                    drawPath(
                        path = wavePath,
                        color = lerp(c.surfaceContainerHighest, c.secondaryContainer, colorMix)
                    )
                    if (colorMix > 0.02f) {
                        val chip = c.onSecondaryContainer.copy(alpha = 0.24f * colorMix)
                        val chipRadius = baseRadius * 0.075f
                        drawCircle(
                            color = chip,
                            radius = chipRadius,
                            center = Offset(
                                center.x - baseRadius * 0.32f,
                                center.y - baseRadius * 0.20f
                            )
                        )
                        drawCircle(
                            color = chip,
                            radius = chipRadius,
                            center = Offset(
                                center.x + baseRadius * 0.25f,
                                center.y - baseRadius * 0.30f
                            )
                        )
                        drawCircle(
                            color = chip,
                            radius = chipRadius,
                            center = Offset(
                                center.x + baseRadius * 0.05f,
                                center.y + baseRadius * 0.30f
                            )
                        )
                    }
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = lerp(c.onSurfaceVariant, c.onSecondaryContainer, colorMix),
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            PixelExpressiveSwitch(
                checked = checked,
                enabled = enabled
            )
        }
    }
    }
}

@Composable
fun PixelExpressiveSwitch(
    checked: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    val switchSpring = spring<Float>(dampingRatio = 0.54f, stiffness = 270f)
    val thumbSpring = spring<Dp>(dampingRatio = 0.54f, stiffness = 270f)
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = switchSpring,
        label = "expressiveSwitchProgress"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = thumbSpring,
        label = "expressiveSwitchOffset"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (checked) 24.dp else 16.dp,
        animationSpec = thumbSpring,
        label = "expressiveSwitchThumb"
    )
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(CircleShape)
            .background(
                lerp(
                    c.surfaceContainerHighest,
                    c.primary,
                    if (enabled) clamped else clamped * 0.4f
                )
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(start = thumbOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(lerp(c.onSurfaceVariant, c.onPrimary, clamped)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = c.onPrimary,
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer {
                        alpha = clamped
                        val iconScale = 0.55f + 0.45f * clamped
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
        }
    }
}

/** Нажатие с мягкой пружиной для премиальных карточек. */
fun Modifier.pressableMaterial(onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(interaction) {
        interaction.interactions.collect { event ->
            when (event) {
                is PressInteraction.Press -> scope.launch {
                    scale.animateTo(
                        0.975f,
                        spring(dampingRatio = 0.7f, stiffness = 450f)
                    )
                }
                is PressInteraction.Release,
                is PressInteraction.Cancel -> scope.launch {
                    scale.animateTo(
                        1f,
                        spring(dampingRatio = 0.7f, stiffness = 450f)
                    )
                }
            }
        }
    }
    this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

/** Фирменная короткая пилюля-ручка нижних шторок Google Pixel. */
@Composable
fun PixelSheetDragHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(32.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
        )
    }
}

// ------------------------------------------------ Expressive Material You UI

/**
 * Плавная волнистая линия-разделитель в стиле Material You Expressive:
 * тонкая синусоида из кубических кривых Безье (по половине периода волны),
 * с мягким затуханием амплитуды к краям и лёгким живым течением.
 */
@Composable
fun ExpressiveWavyDivider(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    height: Dp = 12.dp,
    amplitude: Dp = 2.5.dp,
    wavelength: Dp = 22.dp,
    strokeWidth: Dp = 1.5.dp,
    intensity: Float = 1f
) {
    val waveColor = if (color == Color.Unspecified) {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    } else {
        color
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val stroke = strokeWidth.toPx().coerceAtLeast(1f)
        val amp = amplitude.toPx().coerceIn(0f, ((h - stroke) / 2f).coerceAtLeast(0f))
        val len = wavelength.toPx().coerceAtLeast(8f)
        val mid = h / 2f
        val twoPi = (PI * 2.0).toFloat()
        val phaseShift = 0f
        val halfPeriod = len / 2f
        val edgeFade = (w * 0.16f).coerceAtLeast(1f)

        fun taperAt(x: Float): Float {
            val t = (minOf(x, w - x) / edgeFade).coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }
        fun yAt(x: Float): Float =
            mid + sin((x / len) * twoPi + phaseShift) * amp * taperAt(x)
        fun dyAt(x: Float): Float =
            cos((x / len) * twoPi + phaseShift) * amp * taperAt(x) * (twoPi / len)

        val path = Path()
        path.moveTo(0f, yAt(0f))
        var x = 0f
        while (x < w) {
            val nextX = minOf(x + halfPeriod, w)
            val dx = nextX - x
            val y0 = yAt(x)
            val y1 = yAt(nextX)
            val handle = dx / 3f
            path.cubicTo(
                x + handle, y0 + dyAt(x) * handle,
                nextX - handle, y1 - dyAt(nextX) * handle,
                nextX, y1
            )
            x = nextX
        }

        drawPath(
            path = path,
            color = waveColor.copy(alpha = waveColor.alpha * intensity),
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/** Мягкие радиальные подсветки для шапок и премиальных поверхностей. */
@Composable
fun ExpressiveHeaderGlow(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    secondaryTint: Color = MaterialTheme.colorScheme.tertiary,
    intensity: Float = 1f
) {
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    if (glass) return
    val first = tint
    val second = secondaryTint
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val c1 = Offset(w * 0.12f, h * 0.04f)
        val r1 = maxOf(w, h) * 0.55f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(first.copy(alpha = 0.24f * intensity), Color.Transparent),
                center = c1,
                radius = r1
            ),
            radius = r1,
            center = c1
        )
        val c2 = Offset(w * 0.9f, h * 0.88f)
        val r2 = maxOf(w, h) * 0.48f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(second.copy(alpha = 0.18f * intensity), Color.Transparent),
                center = c2,
                radius = r2
            ),
            radius = r2,
            center = c2
        )
    }
}

/**
 * Геометрический паттерн Material You: сквиркл-волна, четырёхлистник
 * и 4-лучевые звёздочки-искры. Кладётся водяным знаком в угол карточки.
 */
@Composable
fun ExpressiveBentoPattern(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    seed: Int = 0,
    intensity: Float = 1f
) {
    val ink = tint
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val phase = (seed % 7) * 0.35f
        val twoPi = (PI * 2.0).toFloat()

        val wave = Path()
        val startX = w * 0.06f
        val endX = w * 0.94f
        val waveY = h * 0.78f
        val amp = minOf(6.dp.toPx(), h * 0.08f)
        val wavelength = maxOf(18.dp.toPx(), w * 0.22f)
        val steps = 48
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = startX + (endX - startX) * t
            val y = waveY + sin((x / wavelength) * twoPi + phase) * amp
            if (i == 0) wave.moveTo(x, y) else wave.lineTo(x, y)
        }
        drawPath(
            path = wave,
            color = ink.copy(alpha = 0.15f * intensity),
            style = Stroke(
                width = 1.8.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        val cloverCenter = Offset(w * 0.78f, h * 0.24f)
        val cloverR = minOf(5.5.dp.toPx(), w * 0.055f)
        val cloverColor = ink.copy(alpha = 0.12f * intensity)
        drawCircle(
            color = cloverColor,
            radius = cloverR,
            center = Offset(cloverCenter.x - cloverR * 0.72f, cloverCenter.y)
        )
        drawCircle(
            color = cloverColor,
            radius = cloverR,
            center = Offset(cloverCenter.x + cloverR * 0.72f, cloverCenter.y)
        )
        drawCircle(
            color = cloverColor,
            radius = cloverR,
            center = Offset(cloverCenter.x, cloverCenter.y - cloverR * 0.72f)
        )
        drawCircle(
            color = cloverColor,
            radius = cloverR,
            center = Offset(cloverCenter.x, cloverCenter.y + cloverR * 0.72f)
        )

        drawFourPointSparkle(
            center = Offset(w * 0.22f, h * 0.24f),
            radius = 7.dp.toPx(),
            color = ink.copy(alpha = 0.18f * intensity)
        )
        drawFourPointSparkle(
            center = Offset(w * 0.88f, h * 0.52f),
            radius = 4.5.dp.toPx(),
            color = ink.copy(alpha = 0.14f * intensity)
        )
        drawFourPointSparkle(
            center = Offset(w * 0.42f, h * 0.56f),
            radius = 3.dp.toPx(),
            color = ink.copy(alpha = 0.13f * intensity)
        )
    }
}

// ------------------------------------------------- верхние уведомления-пилюли

/** Тип верхнего уведомления: цвет иконки и подпись под заголовком. */
enum class TopStatusKind { SUCCESS, INFO, ERROR, REWARD }

data class TopStatus(
    val stamp: Int,
    val title: String,
    val subtitle: String,
    val kind: TopStatusKind
)

/**
 * Глобальный менеджер верхних уведомлений. Любое действие приложения
 * показывает аккуратную пилюлю под статус-баром вместо белого системного
 * Toast внизу экрана. Пилюля не перехватывает клики и исчезает сама.
 */
object TopStatusManager {
    var current by mutableStateOf<TopStatus?>(null)
        private set

    private var stamp = 0

    fun show(
        title: String,
        subtitle: String = "",
        kind: TopStatusKind = TopStatusKind.SUCCESS
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        stamp += 1
        current = TopStatus(
            stamp = stamp,
            title = cleanTitle,
            subtitle = subtitle.trim(),
            kind = kind
        )
    }

    /** Разбирает обычное сообщение на заголовок и подробности и сам выбирает тип. */
    fun notify(message: String) {
        val text = message.trim()
        if (text.isEmpty()) return
        val lower = text.lowercase()
        val kind = when {
            lower.contains("не удалось") ||
                lower.contains("ошибка") ||
                lower.contains("нет прав") ||
                lower.contains("не хватает") ||
                lower.contains("нельзя") ||
                lower.contains("заблокирован") ||
                lower.contains("сбой") ||
                lower.contains("не получилось") -> TopStatusKind.ERROR
            lower.contains("награда") ||
                lower.contains("куплено") ||
                lower.contains("получено") ||
                lower.contains("поздрав") ||
                lower.contains("бейдж") ||
                lower.contains("подарок") -> TopStatusKind.REWARD
            else -> TopStatusKind.SUCCESS
        }
        val separator = when {
            text.contains(": ") -> ": "
            text.contains(" — ") -> " — "
            else -> ""
        }
        val title = if (separator.isEmpty()) text else text.substringBefore(separator)
        val details = if (separator.isEmpty()) "" else text.substringAfter(separator)
        show(
            title = title,
            subtitle = details.ifBlank { defaultSubtitle(kind) },
            kind = kind
        )
    }

    fun error(title: String, subtitle: String = "") =
        show(title, subtitle.ifBlank { defaultSubtitle(TopStatusKind.ERROR) }, TopStatusKind.ERROR)

    fun success(title: String, subtitle: String = "") =
        show(title, subtitle.ifBlank { defaultSubtitle(TopStatusKind.SUCCESS) }, TopStatusKind.SUCCESS)

    fun dismiss(target: Int) {
        if (current?.stamp == target) current = null
    }

    private fun defaultSubtitle(kind: TopStatusKind): String = when (kind) {
        TopStatusKind.SUCCESS -> "Готово"
        TopStatusKind.INFO -> "Подробности"
        TopStatusKind.ERROR -> "Проверьте действие"
        TopStatusKind.REWARD -> "Поздравляем!"
    }
}

/**
 * Хост верхних пилюль: вызывается один раз поверх всего интерфейса.
 * Сама плашка не кликабельна, поэтому не блокирует работу под ней.
 */
@Composable
fun TopStatusHost(modifier: Modifier = Modifier) {
    val active = TopStatusManager.current
    var lastShown by remember { mutableStateOf<TopStatus?>(null) }
    LaunchedEffect(active?.stamp) {
        val item = active ?: return@LaunchedEffect
        lastShown = item
        delay(2500)
        TopStatusManager.dismiss(item.stamp)
    }
    val data = active ?: lastShown
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = active != null,
            enter = slideInVertically(
                animationSpec = androidx.compose.animation.core.tween(240)
            ) { -it } + fadeIn(androidx.compose.animation.core.tween(180)),
            exit = fadeOut(androidx.compose.animation.core.tween(160)) +
                slideOutVertically(
                    animationSpec = androidx.compose.animation.core.tween(200)
                ) { -it / 2 }
        ) {
            if (data != null) TopStatusPill(data)
        }
    }
}

@Composable
private fun TopStatusPill(status: TopStatus) {
    val scheme = MaterialTheme.colorScheme
    val accent = when (status.kind) {
        TopStatusKind.SUCCESS -> Color(0xFF1E9E55)
        TopStatusKind.INFO -> scheme.primary
        TopStatusKind.ERROR -> scheme.error
        TopStatusKind.REWARD -> Color(0xFFB26A00)
    }
    val icon = when (status.kind) {
        TopStatusKind.SUCCESS -> Icons.Rounded.CheckCircle
        TopStatusKind.INFO -> Icons.Rounded.Info
        TopStatusKind.ERROR -> Icons.Rounded.ErrorOutline
        TopStatusKind.REWARD -> Icons.Rounded.Celebration
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = scheme.surfaceContainerHigh,
        contentColor = scheme.onSurface,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = status.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (status.subtitle.isNotBlank()) {
                    Text(
                        text = status.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun Stars(
    rating: Float,
    starSize: Dp = 16.dp,
    onSelect: ((Int) -> Unit)? = null
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..5) {
            val filled = rating >= i - 0.5f
            val icon = when {
                rating >= i.toFloat() -> Icons.Rounded.Star
                filled -> Icons.Rounded.StarHalf
                else -> Icons.Rounded.StarBorder
            }
            if (onSelect != null) {
                IconButton(onClick = { onSelect(i) }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = icon,
                        contentDescription = "$i звёзд",
                        tint = if (filled) StarAmber else MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.size(starSize)
                    )
                }
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (filled) StarAmber else MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(starSize)
                )
            }
        }
    }
}

/**
 * Капсула DEV: тот же градиент, что у круглого бейджа разработчика,
 * с иконкой кода и тонкой светлой обводкой.
 */
@Composable
fun DevBadge(modifier: Modifier = Modifier) {
    val capsule = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(capsule)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFB3C6FF), Color(0xFF6D8BF5), Color(0xFF3F52C4))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.34f), capsule)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Code,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(11.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = "DEV",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}

/** Зелёная галочка владельца. Нажатие открывает окно «Владелец и создатель». */
@Composable
fun VerifiedBadge(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    onClick: (() -> Unit)? = null
) {
    // Премиальная печать: зелёный градиент, светлая обводка и белая галочка.
    val sealShape = CircleShape
    val icon: @Composable (Modifier) -> Unit = { m ->
        Box(
            modifier = m
                .size(size)
                .clip(sealShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF63E394),
                            Color(0xFF1E9E55),
                            Color(0xFF0E6B3A)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.38f), sealShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = "Владелец и создатель GhastlyStore",
                tint = Color.White,
                modifier = Modifier.size(size * 0.66f)
            )
        }
    }
    if (onClick != null) {
        Box(
            modifier = modifier
                .size(size + 8.dp)
                .springClick(onClick),
            contentAlignment = Alignment.Center
        ) {
            icon(Modifier)
        }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            icon(Modifier)
        }
    }
}

@Composable
fun LabelChip(
    text: String,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = container,
        contentColor = content,
        modifier = Modifier.slopTilt(2)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun SectionTitle(text: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isError: Boolean = false,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    colors: TextFieldColors? = null
) {
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    if (glass) {
        val dark = LocalGhastlyDark.current
        val shape = RoundedCornerShape(22.dp)
        val card = if (colors != null) {
            if (dark) Color(0xFF151820) else Color(0xFF20232C)
        } else {
            ghastlyGlassCardColor(dark)
        }
        val glassColors = if (colors != null) {
            OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                disabledTextColor = Color.White.copy(alpha = 0.55f),
                cursorColor = Color.White,
                errorCursorColor = Color.White,
                focusedContainerColor = card,
                unfocusedContainerColor = card,
                disabledContainerColor = card,
                errorContainerColor = card,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                errorBorderColor = Color.Transparent,
                focusedLabelColor = Color.White,
                unfocusedLabelColor = Color.White.copy(alpha = 0.65f),
                disabledLabelColor = Color.White.copy(alpha = 0.4f),
                focusedLeadingIconColor = Color.White,
                unfocusedLeadingIconColor = Color.White.copy(alpha = 0.6f),
                focusedTrailingIconColor = Color.White,
                unfocusedTrailingIconColor = Color.White.copy(alpha = 0.7f)
            )
        } else {
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = card,
                unfocusedContainerColor = card,
                disabledContainerColor = card,
                errorContainerColor = card,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                errorBorderColor = Color.Transparent
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .ghastlyTopGlint(shape, dark)
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = singleLine,
                minLines = minLines,
                isError = isError,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                colors = glassColors,
                shape = shape
            )
        }
        return
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = singleLine,
        minLines = minLines,
        isError = isError,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = colors ?: OutlinedTextFieldDefaults.colors(),
        shape = SmallShape
    )
}

@Composable
fun LoadingRow(text: String = "Загрузка…", modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun EmptyHint(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            // Лёгкий геометрический узор Google вместо резких рамок.
            GooglePattern(modifier = Modifier.matchParentSize(), alpha = 0.06f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(softGradient(), RoundedCornerShape(26.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

/** Универсальная кнопка лайка: сердечко + счётчик likes_count. */
@Composable
fun LikeButton(
    liked: Boolean,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val tint = if (liked) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    if (glass) {
        GhastlyGlassSurface(
            modifier = modifier,
            shape = RoundedCornerShape(50),
            cornerRadiusDp = 18.dp,
            pill = true,
            refraction = false,
            onClick = onClick
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (compact) 8.dp else 11.dp,
                    vertical = if (compact) 5.dp else 7.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (liked) "Убрать лайк" else "Поставить лайк",
                    tint = tint,
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = count.coerceAtLeast(0).toString(),
                    style = if (compact) {
                        MaterialTheme.typography.labelSmall
                    } else {
                        MaterialTheme.typography.labelMedium
                    },
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
            }
        }
        return
    }
    val md3Tint = if (liked) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val container = if (liked) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
    } else {
        Color.Transparent
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .springClick(onClick)
            .padding(
                horizontal = if (compact) 6.dp else 9.dp,
                vertical = if (compact) 4.dp else 6.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (liked) "Убрать лайк" else "Поставить лайк",
            tint = md3Tint,
            modifier = Modifier.size(if (compact) 16.dp else 18.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = count.coerceAtLeast(0).toString(),
            style = if (compact) {
                MaterialTheme.typography.labelSmall
            } else {
                MaterialTheme.typography.labelMedium
            },
            fontWeight = FontWeight.Bold,
            color = md3Tint
        )
    }
}

/** Мятная Material You капсула «Понравилось автору». */
@Composable
fun AuthorLikedBadge(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFFDFF7E8))
            .border(1.dp, Color(0xFF8FDDB0), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = null,
            tint = Color(0xFF1E9E55),
            modifier = Modifier.size(12.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = "Понравилось автору",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0E6B3A)
        )
    }
}

/** Заголовок в стиле Google Play: зелёный кружочек и «• Что нового». */
@Composable
fun WhatsNewHeader(modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(Color(0xFF1E9E55))
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "• Что нового",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Красивый блок «• Что нового» с текстом изменений версии. */
@Composable
fun WhatsNewBlock(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .slopFrame(3)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, Color(0xFF1E9E55).copy(alpha = 0.28f), shape)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        WhatsNewHeader()
        Spacer(Modifier.height(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Комментарии к посту или приложению с лайками, ответами и плашкой
 * «Ответ для @ник» над полем ввода. Ответы показывают цитату родителя.
 */
@Composable
fun CommentSection(
    state: StoreState,
    targetType: String,
    targetId: String,
    ownerId: String,
    targetTitle: String = "",
    modifier: Modifier = Modifier
) {
    val key = "$targetType:$targetId"
    val comments = state.commentsByTarget[key].orEmpty()
    val loading = state.commentsLoadingKey == key
    var replyTarget by remember(targetType, targetId) { mutableStateOf<Comment?>(null) }
    var text by remember(targetType, targetId) { mutableStateOf("") }

    LaunchedEffect(targetType, targetId) {
        state.loadComments(targetType, targetId)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Комментарии",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            if (comments.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = comments.size.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (loading && comments.isEmpty()) {
            LoadingRow("Загружаем комментарии…")
        } else if (comments.isEmpty()) {
            Text(
                text = "Комментариев пока нет — напишите первым.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            comments.forEach { comment ->
                CommentRow(
                    state = state,
                    comment = comment,
                    ownerId = ownerId,
                    onReply = { replyTarget = comment }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        val reply = replyTarget
        if (reply != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ответ для @${reply.username}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Отмена",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .instantClick { replyTarget = null }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        FormField(
            value = text,
            onValueChange = { text = it },
            label = if (reply != null) "Ответ для @${reply.username}" else "Комментарий",
            singleLine = false,
            minLines = 2
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = {
                    val to = replyTarget
                    state.sendComment(
                        targetType = targetType,
                        targetId = targetId,
                        body = text,
                        replyTo = to,
                        targetTitle = targetTitle
                    )
                    text = ""
                    replyTarget = null
                },
                enabled = text.isNotBlank() && !state.commentSending,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = if (state.commentSending) "Отправляем…" else "Отправить",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CommentRow(
    state: StoreState,
    comment: Comment,
    ownerId: String,
    onReply: () -> Unit
) {
    val author = state.profileForComment(comment)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            UserAvatar(
                avatarUrl = author?.avatarUrl ?: "",
                name = comment.username,
                size = 32.dp,
                shape = author?.shape ?: AvatarShapeKind.COOKIE,
                spin = author?.rotateAvatarShape == true,
                avatarFrame = author?.avatarFrame ?: "",
                avatarAccessory = author?.avatarAccessory ?: "",
                onClick = { state.openUserProfile(comment.username, comment.userId) }
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = comment.username.ifBlank { "Пользователь" },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .springClick {
                                state.openUserProfile(comment.username, comment.userId)
                            }
                    )
                    // Галочка !Ghastly и бейджи идут строго сразу после ника,
                    // без растяжки перед ними — никогда не улетают вправо.
                    if (isOwnerName(comment.username)) {
                        Spacer(Modifier.width(6.dp))
                        VerifiedBadge(
                            size = 14.dp,
                            onClick = { state.showOwnerBadge = true }
                        )
                    }
                    val badges = author?.visibleBadges ?: emptyList()
                    if (badges.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        BadgesRow(
                            badges = badges,
                            size = 14.dp,
                            max = 2,
                            onBadgeClick = { state.openBadge(it) }
                        )
                    }
                }
                Text(
                    text = comment.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (comment.replyToName.isNotBlank() || comment.replyToText.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = SmallShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            if (comment.replyToName.isNotBlank()) {
                                Text(
                                    text = "Ответ для @${comment.replyToName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (comment.replyToText.isNotBlank()) {
                                Text(
                                    text = "«${comment.replyToText}»",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(text = comment.body, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LikeButton(
                            liked = comment.liked,
                            count = comment.likes,
                            onClick = { state.toggleLikeComment(comment, ownerId) },
                            compact = true
                        )
                        // Компактная зелёная плашка — строго справа от сердечка.
                        if (comment.likedByAuthor) {
                            AuthorLikedBadge()
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .instantClick(onReply)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Reply,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Ответить", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

/**
 * Круглая «пузырьковая» кнопка в стиле Material You Expressive:
 * 40dp, тональная поверхность, тонкая обводка и лёгкое пружинное нажатие.
 */
@Composable
fun ExpressiveIconBubble(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val interaction = remember { MutableInteractionSource() }
    if (glass) {
        GhastlyHeaderBubbleButton(
            icon = icon,
            contentDescription = contentDescription ?: "",
            onClick = onClick,
            modifier = modifier
        )
        return
    }
    Surface(
        modifier = modifier
            .size(40.dp)
            .slopFrame(1)
            .pixelSpringMorph(interaction, isCircle = true)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        shape = RectangleShape,
        color = c.surfaceContainerHigh,
        contentColor = c.onSurface
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Тот же пузырёк со стрелкой назад — для прижатых шапок экранов. */
@Composable
fun PinnedBackBubble(onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExpressiveIconBubble(
        icon = Icons.Rounded.ArrowBack,
        contentDescription = "Назад",
        onClick = onClick,
        modifier = modifier
    )
}
