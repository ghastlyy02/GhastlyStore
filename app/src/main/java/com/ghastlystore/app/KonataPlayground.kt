package com.ghastlystore.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Коната Изуми гуляет по синусоидальной линии внизу экрана (над системной
 * навигацией и нижней панелью приложения).
 *
 * Физика:
 *  - спрайт ходит вдоль волны, отражается от краёв и разворачивается;
 *  - во время шага слегка покачивается (наклон зависит от пройденного пути);
 *  - его можно схватить пальцем, утащить в любую точку и бросить;
 *  - после броска включаются гравитация и пружина: Коната падает,
 *    отскакивает от линии и, успокоившись, идёт дальше.
 *
 * Оверлей прозрачен для нажатий: перехватывает касания только сам спрайт.
 */
@Composable
fun KonataOverlay() {
    val density = LocalDensity.current
    val spriteDp = 82.dp
    val spritePx = with(density) { spriteDp.toPx() }
    val walkSpeed = with(density) { 72.dp.toPx() }
    val stepPx = with(density) { 26.dp.toPx() }
    val ampPx = with(density) { 7.dp.toPx() }
    val waveLenPx = with(density) { 210.dp.toPx() }
    val bottomInset = with(density) { 7.dp.toPx() }
    val strokeMain = with(density) { 3.dp.toPx() }
    val strokeEcho = with(density) { 2.dp.toPx() }
    val echoGap = with(density) { 13.dp.toPx() }

    val body = remember { KonataBody() }
    var area by remember { mutableStateOf(IntSize.Zero) }
    // Режим «Сломать интерфейс»: вместе со всем падает и линия с Конатой.
    val shatter = LocalShatter.current

    var posX by remember { mutableFloatStateOf(0f) }
    var posY by remember { mutableFloatStateOf(0f) }
    var facing by remember { mutableFloatStateOf(1f) }
    var tilt by remember { mutableFloatStateOf(0f) }
    var phase by remember { mutableFloatStateOf(0f) }
    var airborne by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }

    LaunchedEffect(area) {
        val w = area.width.toFloat()
        val h = area.height.toFloat()
        if (w <= 0f || h <= 0f) return@LaunchedEffect
        body.widthPx = w
        body.heightPx = h
        body.baseline = h - bottomInset
        if (!body.initialized) {
            body.x = w * 0.28f
            body.vx = walkSpeed
            body.y = konataWaveY(body.x, body.phase, ampPx, waveLenPx, body.baseline)
            body.initialized = true
        }
        body.x = body.x.coerceIn(spritePx * 0.42f, w - spritePx * 0.42f)
        if (body.walking) {
            body.y = konataWaveY(body.x, body.phase, ampPx, waveLenPx, body.baseline)
        }

        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now

                body.phase += dt * 1.35f
                if (!body.grabbed) {
                    if (body.walking) {
                        walkStep(
                            body = body,
                            dt = dt,
                            spritePx = spritePx,
                            stepPx = stepPx,
                            amp = ampPx,
                            wavelength = waveLenPx
                        )
                    } else {
                        flyStep(
                            body = body,
                            dt = dt,
                            spritePx = spritePx,
                            walkSpeed = walkSpeed,
                            amp = ampPx,
                            wavelength = waveLenPx
                        )
                    }
                } else {
                    // Держим на пальце: мягко наклоняем, как будто тянем за руку.
                    body.tilt += (-8f - body.tilt) * 0.22f
                    // Волна бежит и под пальцем: ниже неё спрайт не уходит.
                    val ground = konataWaveY(
                        body.x,
                        body.phase,
                        ampPx,
                        waveLenPx,
                        body.baseline
                    )
                    if (body.y > ground) body.y = ground
                }

                posX = body.x
                posY = body.y
                facing = body.facing
                // Разрушенный интерфейс «валится» вбок от наклона телефона.
                tilt = body.tilt + if (shatter.active) shatter.gravityX * 3.2f else 0f
                phase = body.phase
                airborne = !body.walking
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
            // Линия пола и Коната лежат на одном полу с рассыпавшимся UI:
            // при включённом эффекте наклон телефона качает и их.
            .graphicsLayer {
                if (shatter.active) {
                    rotationZ = shatter.gravityX * 1.4f
                    translationX = shatter.gravityX * 5.dp.toPx()
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val baseline = size.height - bottomInset
            drawKonataWave(
                baseline = baseline,
                phase = phase,
                amp = ampPx,
                wavelength = waveLenPx,
                color = Color(0xFF38D6FF).copy(alpha = 0.55f),
                strokeWidth = strokeMain
            )
            drawKonataWave(
                baseline = baseline - echoGap,
                phase = phase + 0.9f,
                amp = ampPx * 1.5f,
                wavelength = waveLenPx * 1.35f,
                color = Color(0xFF42F5C8).copy(alpha = 0.22f),
                strokeWidth = strokeEcho
            )
        }

        if (ready) {
            // Внешний Box НЕ разворачивается: его система координат всегда
            // «как на экране», поэтому палец влево — Коната влево.
            // Зеркальный scaleX = -1f живёт только на внутренней картинке.
            Box(
                modifier = Modifier
                    .size(spriteDp)
                    .offset {
                        IntOffset(
                            (posX - spritePx / 2f).roundToInt(),
                            (posY - spritePx).roundToInt()
                        )
                    }
                    .pointerInput(Unit) {
                        val edge = spritePx * 0.42f
                        detectDragGestures(
                            onDragStart = {
                                body.grabbed = true
                                body.walking = false
                                body.vx = 0f
                                body.vy = 0f
                            },
                            onDrag = { change, drag ->
                                change.consume()
                                body.x = (body.x + drag.x)
                                    .coerceIn(edge, (body.widthPx - edge).coerceAtLeast(edge))
                                // Полоска — твёрдый пол: ниже неё не пускаем даже пальцем.
                                val ground = konataWaveY(
                                    body.x,
                                    body.phase,
                                    ampPx,
                                    waveLenPx,
                                    body.baseline
                                )
                                body.y = (body.y + drag.y)
                                    .coerceIn(spritePx, ground.coerceAtLeast(spritePx))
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
                            scaleX = facing
                            rotationZ = tilt
                            // На лету чуть вытягиваемся — эффект «подброса».
                            scaleY = if (airborne) 1.04f else 1f
                        }
                )
            }
        }
    }
}

/** Гравитация и упругость пола: 0.55 — заметный, но не бесконечный отскок. */
private const val GRAVITY = 2300f
private const val BOUNCE_FACTOR = 0.55f

private class KonataBody {
    var widthPx = 0f
    var heightPx = 0f
    var baseline = 0f
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var phase = 0f
    var facing = 1f
    var tilt = 0f
    var walking = true
    var grabbed = false
    var initialized = false
    var flightTime = 0f
}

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
    spritePx: Float,
    stepPx: Float,
    amp: Float,
    wavelength: Float
) {
    val edge = spritePx * 0.42f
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
    body.y = konataWaveY(body.x, body.phase, amp, wavelength, body.baseline)
    // Покачивание при шаге: наклон зависит от пройденного пути.
    body.tilt = sin(body.x / stepPx) * 6f * body.facing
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
    spritePx: Float,
    walkSpeed: Float,
    amp: Float,
    wavelength: Float
) {
    val edge = spritePx * 0.42f
    body.flightTime += dt

    // Гравитация тянет вниз, пока Коната в воздухе.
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

    // Волна под текущей точкой — это groundY, твёрдый пол.
    val ground = konataWaveY(body.x, body.phase, amp, wavelength, body.baseline)
    if (body.y >= ground) {
        body.y = ground
        if (body.vy > 0f) {
            // Удар: прижимаем к линии и отбрасываем вверх с затуханием.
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
