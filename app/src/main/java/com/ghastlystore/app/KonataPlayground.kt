package com.ghastlystore.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Четыре Конаты Изуми гуляют по синусоидальной линии внизу экрана
 * (над системной навигацией и нижней панелью приложения).
 *
 *  - две маленькие (0.65x) и две большие (1.0x);
 *  - у каждой своя скорость, направление, перетаскивание и отскок от линии;
 *  - тап по любой Конате — пружинный подскок и 3–5 плавающих сердечек;
 *  - две большие Конаты иногда целуются: сближаются, замирают лицом к лицу
 *    на 1.5 секунды и выпускают фонтанчик сердечек (шанс 35%, кулдаун 8–10 с).
 *
 * Оверлей прозрачен для нажатий: перехватывает касания только сам спрайт.
 */
@Composable
fun KonataOverlay() {
    val density = LocalDensity.current
    val baseSprite = with(density) { 82.dp.toPx() }
    val smallScale = 0.65f
    val bigScale = 1f
    val smallSize = baseSprite * smallScale
    val bigSize = baseSprite * bigScale
    val ampPx = with(density) { 7.dp.toPx() }
    val waveLenPx = with(density) { 210.dp.toPx() }
    val bottomInset = with(density) { 7.dp.toPx() }
    val strokeMain = with(density) { 3.dp.toPx() }
    val strokeEcho = with(density) { 2.dp.toPx() }
    val echoGap = with(density) { 13.dp.toPx() }
    val kissDistance = with(density) { 84.dp.toPx() }
    val hopImpulse = with(density) { 240.dp.toPx() }
    val heartSpread = with(density) { 34.dp.toPx() }

    // Две маленькие, две большие. Разные скорости и стороны — не толпа.
    val bodies = remember {
        listOf(
            KonataBody(smallSize, with(density) { 58.dp.toPx() }, 1f),
            KonataBody(smallSize, with(density) { 84.dp.toPx() }, -1f),
            KonataBody(bigSize, with(density) { 66.dp.toPx() }, 1f),
            KonataBody(bigSize, with(density) { 96.dp.toPx() }, -1f)
        )
    }
    val hearts = remember { mutableStateListOf<HeartParticle>() }
    val random = remember { Random(System.nanoTime()) }

    var area by remember { mutableStateOf(IntSize.Zero) }
    var tick by remember { mutableFloatStateOf(0f) }
    var ready by remember { mutableStateOf(false) }
    var nextKissAt by remember { mutableFloatStateOf(4f) }
    var kissRolled by remember { mutableStateOf(false) }

    fun spawnHeart(x: Float, y: Float, energy: Float = 1f) {
        val colors = listOf(
            Color(0xFFFF7CAD),
            Color(0xFFFF9BC7),
            Color(0xFFFFC1D9),
            Color(0xFFB388FF)
        )
        hearts.add(
            HeartParticle(
                x = x + random.nextFloat() * heartSpread - heartSpread / 2f,
                y = y + random.nextFloat() * heartSpread * 0.35f,
                vx = random.nextFloat() * 60f - 30f,
                vy = -with(density) { (70.dp.toPx() + random.nextFloat() * 55.dp.toPx()) } * energy,
                life = 1.25f + random.nextFloat() * 0.55f,
                maxLife = 1.8f,
                size = with(density) { (8.dp.toPx() + random.nextFloat() * 6.dp.toPx()) } * energy,
                color = colors[random.nextInt(colors.size)],
                sway = random.nextFloat() * 6.28f
            )
        )
    }

    fun tapBody(index: Int) {
        val body = bodies[index]
        if (body.kissing) return
        body.hopVy = -hopImpulse
        body.tilt = (if (body.facing >= 0f) 7f else -7f)
        val count = 3 + random.nextInt(3)
        repeat(count) {
            spawnHeart(
                x = body.x,
                y = body.y + body.hopY - body.spritePx * 0.9f
            )
        }
    }

    LaunchedEffect(area) {
        val w = area.width.toFloat()
        val h = area.height.toFloat()
        if (w <= 0f || h <= 0f) return@LaunchedEffect
        bodies.forEachIndexed { index, body ->
            body.widthPx = w
            body.baseline = h - bottomInset
            if (!body.initialized) {
                body.x = w * (0.16f + 0.22f * index)
                body.vx = body.walkSpeed * body.startDir
                body.y = konataWaveY(
                    body.x, 0f, ampPx, waveLenPx, body.baseline
                )
                body.initialized = true
            }
            body.x = body.x.coerceIn(body.spritePx * 0.42f, w - body.spritePx * 0.42f)
        }

        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                tick += dt

                // ---------- поцелуи больших Конат ----------
                val left = bodies[2]
                val right = bodies[3]
                if (left.kissing && right.kissing) {
                    left.kissTime += dt
                    right.kissTime += dt
                    // Наклон навстречу друг другу.
                    left.tilt += (12f - left.tilt) * 0.2f
                    right.tilt += (-12f - right.tilt) * 0.2f
                    // Фонтанчик сердечек между ними.
                    if (random.nextFloat() < dt * 6f) {
                        spawnHeart(
                            x = (left.x + right.x) / 2f,
                            y = left.y - left.spritePx * 1.1f,
                            energy = 1.15f
                        )
                    }
                    if (left.kissTime > 1.5f) {
                        left.kissing = false
                        right.kissing = false
                        left.kissTime = 0f
                        right.kissTime = 0f
                        left.walking = true
                        right.walking = true
                        left.vx = left.walkSpeed
                        right.vx = -right.walkSpeed
                        left.tilt = 0f
                        right.tilt = 0f
                        nextKissAt = tick + 8f + random.nextFloat() * 2f
                        kissRolled = false
                    }
                } else {
                    val dist = abs(left.x - right.x)
                    if (dist < kissDistance && !left.grabbed && !right.grabbed &&
                        left.walking && right.walking
                    ) {
                        if (!kissRolled && tick >= nextKissAt) {
                            kissRolled = true
                            if (random.nextFloat() < 0.35f) {
                                left.kissing = true
                                right.kissing = true
                                left.kissTime = 0f
                                right.kissTime = 0f
                                left.walking = false
                                right.walking = false
                                left.vx = 0f
                                right.vx = 0f
                                // Лицом друг к другу: левая смотрит вправо.
                                left.facing = 1f
                                right.facing = -1f
                                // Выравниваем по середине, чтобы стояли ровно.
                                val mid = (left.x + right.x) / 2f
                                left.x = mid - left.spritePx * 0.55f
                                right.x = mid + right.spritePx * 0.55f
                                repeat(4) {
                                    spawnHeart(mid, left.y - left.spritePx, 1.1f)
                                }
                            }
                        }
                    } else if (dist > kissDistance * 1.35f) {
                        kissRolled = false
                    }
                }

                // ---------- физика каждой Конаты ----------
                bodies.forEach { body ->
                    // Пружинный подскок от тапа.
                    if (body.hopVy != 0f || body.hopY != 0f) {
                        body.hopVy += GRAVITY * dt
                        body.hopY += body.hopVy * dt
                        if (body.hopY >= 0f) {
                            body.hopY = 0f
                            body.hopVy = 0f
                        }
                    }
                    when {
                        body.kissing -> {
                            // Стоим на месте, но остаёмся на волне, пока она бежит.
                            body.y = konataWaveY(
                                body.x, tick.dmdPhase(), ampPx, waveLenPx, body.baseline
                            )
                        }
                        body.grabbed -> {
                            body.tilt += (-8f - body.tilt) * 0.22f
                            val ground = konataWaveY(
                                body.x, tick.dmdPhase(), ampPx, waveLenPx, body.baseline
                            )
                            if (body.y > ground) body.y = ground
                        }
                        body.walking -> walkStep(
                            body = body,
                            dt = dt,
                            phase = tick.dmdPhase(),
                            amp = ampPx,
                            wavelength = waveLenPx
                        )
                        else -> flyStep(
                            body = body,
                            dt = dt,
                            phase = tick.dmdPhase(),
                            walkSpeed = body.walkSpeed,
                            amp = ampPx,
                            wavelength = waveLenPx
                        )
                    }
                }

                // ---------- сердечки ----------
                if (hearts.isNotEmpty()) {
                    var i = 0
                    while (i < hearts.size) {
                        val heart = hearts[i]
                        heart.life -= dt
                        if (heart.life <= 0f) {
                            hearts.removeAt(i)
                            continue
                        }
                        heart.y += heart.vy * dt
                        heart.vy *= (1f - 0.55f * dt)
                        heart.x += heart.vx * dt + sin(heart.life * 7f + heart.sway) * 18f * dt
                        i++
                    }
                }

                ready = true
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            // Оставляем нижнюю панель приложения кликабельной: линия идёт выше неё.
            .padding(bottom = 76.dp)
            .onSizeChanged {
                if (it.width != area.width || it.height != area.height) area = it
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val baseline = size.height - bottomInset
            drawKonataWave(
                baseline = baseline,
                phase = tick.dmdPhase(),
                amp = ampPx,
                wavelength = waveLenPx,
                color = Color(0xFF38D6FF).copy(alpha = 0.55f),
                strokeWidth = strokeMain
            )
            drawKonataWave(
                baseline = baseline - echoGap,
                phase = tick.dmdPhase() + 0.9f,
                amp = ampPx * 1.5f,
                wavelength = waveLenPx * 1.35f,
                color = Color(0xFF42F5C8).copy(alpha = 0.22f),
                strokeWidth = strokeEcho
            )
        }

        if (ready) {
            bodies.forEachIndexed { index, body ->
                // Внешний Box НЕ разворачивается: его система координат всегда
                // «как на экране», поэтому палец влево — Коната влево.
                // Зеркальный scaleX = -1f живёт только на внутренней картинке.
                Box(
                    modifier = Modifier
                        .size(with(density) { body.spritePx.toDp() })
                        .offset {
                            IntOffset(
                                (body.x - body.spritePx / 2f).roundToInt(),
                                (body.y + body.hopY - body.spritePx).roundToInt()
                            )
                        }
                        .zIndex(
                            when {
                                body.kissing -> 2f
                                body.grabbed -> 3f
                                else -> 1f
                            }
                        )
                        .pointerInput(body) {
                            detectTapGestures(onTap = { tapBody(index) })
                        }
                        .pointerInput(body) {
                            val edge = body.spritePx * 0.42f
                            detectDragGestures(
                                onDragStart = {
                                    // Схватили во время поцелуя — расцепляем пару,
                                    // иначе вторая большая Коната застынет навсегда.
                                    if (body.kissing) {
                                        bodies[2].kissing = false
                                        bodies[3].kissing = false
                                        bodies[2].kissTime = 0f
                                        bodies[3].kissTime = 0f
                                        bodies[2].walking = true
                                        bodies[3].walking = true
                                    }
                                    body.grabbed = true
                                    body.walking = false
                                    body.kissing = false
                                    body.vx = 0f
                                    body.vy = 0f
                                },
                                onDrag = { change, drag ->
                                    change.consume()
                                    body.x = (body.x + drag.x)
                                        .coerceIn(
                                            edge,
                                            (body.widthPx - edge).coerceAtLeast(edge)
                                        )
                                    // Полоска — твёрдый пол: ниже неё не пускаем.
                                    val ground = konataWaveY(
                                        body.x,
                                        tick.dmdPhase(),
                                        ampPx,
                                        waveLenPx,
                                        body.baseline
                                    )
                                    body.y = (body.y + drag.y)
                                        .coerceIn(
                                            body.spritePx,
                                            ground.coerceAtLeast(body.spritePx)
                                        )
                                    // Грубая оценка скорости пальца для броска.
                                    body.vx = (drag.x * 42f).coerceIn(-2400f, 2400f)
                                    body.vy = (drag.y * 42f).coerceIn(-2400f, 2400f)
                                },
                                onDragEnd = {
                                    body.grabbed = false
                                    body.walking = false
                                    body.flightTime = 0f
                                },
                                onDragCancel = {
                                    body.grabbed = false
                                    body.walking = false
                                    body.flightTime = 0f
                                }
                            )
                        }
                ) {
                    Image(
                        painter = painterResource(R.drawable.konata_chibi),
                        contentDescription = "Коната Изуми гуляет по экрану",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                // Зеркалим только саму картинку, вместе с наклоном.
                                scaleX = body.facing
                                rotationZ = body.tilt
                                // Подскок: чуть вытягиваемся в прыжке.
                                scaleY = if (body.hopY < -2f) 1.06f else 1f
                            }
                    )
                }
            }
        }

        // Сердечки рисуются поверх спрайтов.
        Canvas(modifier = Modifier.fillMaxSize()) {
            // tick читается здесь специально: Canvas перерисовывается каждый
            // кадр, поэтому сердечки плавно летят и тают.
            val frame = tick
            hearts.forEach { heart ->
                val progress = (heart.life / heart.maxLife).coerceIn(0f, 1f)
                val sway = sin(frame * 2.4f + heart.sway) * heart.size * 0.35f
                drawHeart(
                    center = Offset(heart.x + sway, heart.y),
                    radius = heart.size * (0.55f + 0.45f * progress),
                    color = heart.color,
                    alpha = progress.coerceIn(0f, 1f)
                )
            }
        }
    }
}

/** Фаза волны из накопленного времени: линия бежит плавно. */
private fun Float.dmdPhase(): Float = this * 1.35f

/** Гравитация и упругость пола: 0.55 — заметный, но не бесконечный отскок. */
private const val GRAVITY = 2300f
private const val BOUNCE_FACTOR = 0.55f

private class KonataBody(
    val spritePx: Float,
    val walkSpeed: Float,
    val startDir: Float
) {
    var widthPx = 0f
    var baseline = 0f
    var x = 0f
    var y = 0f
    var vx = walkSpeed * startDir
    var vy = 0f
    var facing = if (startDir >= 0f) 1f else -1f
    var tilt = 0f
    var hopY = 0f
    var hopVy = 0f
    var walking = true
    var grabbed = false
    var kissing = false
    var kissTime = 0f
    var initialized = false
    var flightTime = 0f
}

private class HeartParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val size: Float,
    val color: Color,
    val sway: Float
)

/** Одна и та же синусоида для физики и для отрисовки. */
private fun konataWaveY(
    x: Float,
    phase: Float,
    amp: Float,
    wavelength: Float,
    baseline: Float
): Float = baseline - amp * sin((x / wavelength) * 2f * PI.toFloat() + phase)

/** Спокойный шаг вдоль волны: отражение от краёв, разворот и покачивание. */
private fun walkStep(
    body: KonataBody,
    dt: Float,
    phase: Float,
    amp: Float,
    wavelength: Float
) {
    val edge = body.spritePx * 0.42f
    body.x += body.vx * dt
    if (body.x < edge) {
        body.x = edge
        body.vx = abs(body.vx)
    }
    if (body.x > body.widthPx - edge) {
        body.x = body.widthPx - edge
        body.vx = -abs(body.vx)
    }
    body.facing = if (body.vx >= 0f) 1f else -1f
    body.y = konataWaveY(body.x, phase, amp, wavelength, body.baseline)
    // Покачивание при шаге: наклон зависит от пройденного пути.
    body.tilt = sin(body.x / (body.spritePx * 0.32f)) * 6f * body.facing
}

/**
 * Полёт после броска: настоящая гравитация и удар о волну, которая
 * работает как твёрдый пол. Ниже groundY Коната не опускается никогда:
 * при касании Y прижимается к линии, а скоростьY инвертируется с
 * затуханием — так она честно отпрыгивает от полосочки.
 */
private fun flyStep(
    body: KonataBody,
    dt: Float,
    phase: Float,
    walkSpeed: Float,
    amp: Float,
    wavelength: Float
) {
    val edge = body.spritePx * 0.42f
    body.flightTime += dt

    body.vy += GRAVITY * dt
    body.y += body.vy * dt

    body.x += body.vx * dt
    body.vx *= (1f - 1.4f * dt).coerceIn(0.55f, 1f)
    if (body.x < edge) {
        body.x = edge
        body.vx = abs(body.vx) * 0.55f
    }
    if (body.x > body.widthPx - edge) {
        body.x = body.widthPx - edge
        body.vx = -abs(body.vx) * 0.55f
    }

    body.facing = if (body.vx >= 0.01f) 1f else if (body.vx <= -0.01f) -1f else body.facing
    body.tilt = (body.vx / walkSpeed * 22f).coerceIn(-26f, 26f)

    val ground = konataWaveY(body.x, phase, amp, wavelength, body.baseline)
    if (body.y >= ground) {
        body.y = ground
        if (body.vy > 0f) {
            body.vy = -abs(body.vy) * BOUNCE_FACTOR
        }
        body.vx *= 0.90f
        if (abs(body.vy) < 46f || body.flightTime > 8f) {
            body.y = ground
            body.vy = 0f
            body.walking = true
            body.flightTime = 0f
            body.vx = if (body.facing >= 0f) walkSpeed else -walkSpeed
        }
    }
}

/** Волна из плавных сегментов: линия «дышит» и бежит вместе с фазой. */
private fun DrawScope.drawKonataWave(
    baseline: Float,
    phase: Float,
    amp: Float,
    wavelength: Float,
    color: Color,
    strokeWidth: Float
) {
    if (size.width <= 0f) return
    val path = Path()
    val step = 7f
    var x = -step
    var first = true
    while (x <= size.width + step) {
        val y = konataWaveY(x, phase, amp, wavelength, baseline)
        if (first) {
            path.moveTo(x, y)
            first = false
        } else {
            path.lineTo(x, y)
        }
        x += step
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Светлая точка-«камушек» на гребне для живости.
    val dotX = ((size.width * 0.18f) + ((phase * 40f) % (size.width * 0.6f)))
    drawCircle(
        color = color.copy(alpha = 0.35f),
        radius = strokeWidth * 1.4f,
        center = Offset(dotX, konataWaveY(dotX, phase, amp, wavelength, baseline))
    )
}

/** Аккуратное сердечко из двух кубических кривых. */
private fun DrawScope.drawHeart(
    center: Offset,
    radius: Float,
    color: Color,
    alpha: Float
) {
    if (radius <= 0f) return
    val s = radius
    val path = Path().apply {
        moveTo(center.x, center.y + s * 0.75f)
        cubicTo(
            center.x - s * 0.55f, center.y + s * 0.35f,
            center.x - s * 1.05f, center.y - s * 0.25f,
            center.x, center.y - s * 0.55f
        )
        cubicTo(
            center.x + s * 1.05f, center.y - s * 0.25f,
            center.x + s * 0.55f, center.y + s * 0.35f,
            center.x, center.y + s * 0.75f
        )
        close()
    }
    drawPath(path = path, color = color.copy(alpha = alpha.coerceIn(0f, 1f)))
}
