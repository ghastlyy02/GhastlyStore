package com.ghastlystore.app

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.random.Random

/**
 * Глобальное состояние «рассыпания» интерфейса.
 *
 * Живёт в одном месте на всё приложение, поэтому эффект работает на любом
 * открытом экране: каждая карточка/плитка подключена через [ShatterPiece].
 * Гравитация обновляется сенсором телефона в реальном времени.
 */
class ShatterController {
    var active by mutableStateOf(false)
        private set

    /** Растёт при каждом включении: новые экраны сразу разлетаются. */
    var generation by mutableIntStateOf(0)
        private set

    /** Вектор гравитации в координатах экрана (x вправо, y вниз). */
    var gravityX by mutableFloatStateOf(0f)
        private set
    var gravityY by mutableFloatStateOf(9.81f)
        private set

    /** Включить можно только один раз: сброс — исключительно перезаход. */
    fun enable() {
        if (active) return
        active = true
        generation++
    }

    fun updateGravity(x: Float, y: Float) {
        gravityX = x
        gravityY = y
    }
}

/** Доступ к контроллеру из любого экрана и из «Смешнявок». */
val LocalShatter = compositionLocalOf { ShatterController() }

/**
 * Подписывается на TYPE_GRAVITY (точнее и без шума), а если его нет —
 * на TYPE_ACCELEROMETER (первый кадр может быть с рывком, дальше нормально).
 */
@Composable
fun GravitySensorEffect(controller: ShatterController) {
    val context = LocalContext.current
    DisposableEffect(context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        if (manager == null) return@DisposableEffect onDispose { }
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return@DisposableEffect onDispose { }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                // Сенсорные оси: Y вверх, X влево. Экранные координаты:
                // X вправо, Y вниз. Поэтому X инвертируем, Y оставляем как
                // есть: наклон вниз -> gravityY > 0 (падение вниз), наклон
                // влево -> gravityX < 0 (падение влево).
                controller.updateGravity(-event.values[0], event.values[1])
                val z = event.values[2]
                // Телефон положили экраном вверх: падать больше некуда.
                if (z > 8.5f && abs(event.values[0]) < 1f && abs(event.values[1]) < 1f) {
                    controller.updateGravity(0f, 0f)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { manager.unregisterListener(listener) }
    }
}

private const val PX_PER_G = 1500f

/**
 * Элемент интерфейса, который умеет физически рассыпаться.
 *
 * Пока [ShatterController.active] выключен, это обычный прозрачный контейнер:
 * раскладка, клики и скролл не меняются. При включении элемент получает
 * случайный импульс, падает по вектору гравитации, отскакивает от жёстких
 * границ экрана и остаётся кликабельным и перетаскиваемым пальцем.
 */
@Composable
fun ShatterPiece(
    controller: ShatterController = LocalShatter.current,
    seed: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val view = LocalView.current
    // «Пол» — линия, по которой ходит сидящая Коната: всё рассыпавшееся
    // падает именно туда, а не в самый низ экрана под навигацией.
    val floorPx = with(density) { 96.dp.toPx() }

    // Позиция элемента в окне до всякой физики: нужна для границ экрана.
    var base by remember { mutableStateOf(Rect.Zero) }

    var dx by remember { mutableFloatStateOf(0f) }
    var dy by remember { mutableFloatStateOf(0f) }
    var vx by remember { mutableFloatStateOf(0f) }
    var vy by remember { mutableFloatStateOf(0f) }
    var rotation by remember { mutableFloatStateOf(0f) }
    var spin by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }

    val random = remember(seed) { Random(seed * 7919 + 104729) }

    /**
     * Держит элемент внутри жёстких границ экрана: 0..screenWidth и
     * 0..screenHeight. Если элемент шире/выше экрана — центрируем его.
     */
    fun clampToBounds() {
        val leftLimit = -base.left
        val rightLimit = view.width.toFloat() - base.right
        val topLimit = -base.top
        val bottomLimit = view.height.toFloat() - base.bottom - floorPx
        dx = if (leftLimit <= rightLimit) {
            dx.coerceIn(leftLimit, rightLimit)
        } else {
            (view.width.toFloat() - base.width) / 2f - base.left
        }
        dy = if (topLimit <= bottomLimit) {
            dy.coerceIn(topLimit, bottomLimit)
        } else {
            (view.height.toFloat() - base.height) / 2f - base.top - floorPx
        }
    }

    LaunchedEffect(controller.active, controller.generation) {
        if (!controller.active) {
            // Выключили — плавно возвращаем всё на свои места.
            val startX = dx
            val startY = dy
            val startRot = rotation
            var last = 0L
            while (true) {
                val done = withFrameNanos { now ->
                    if (last == 0L) last = now
                    val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    last = now
                    val k = (1f - dt * 7f).coerceIn(0f, 1f)
                    dx = startX * k
                    dy = startY * k
                    rotation = startRot * k
                    abs(dx) < 0.4f && abs(dy) < 0.4f
                }
                if (done) {
                    dx = 0f; dy = 0f; rotation = 0f; vx = 0f; vy = 0f; spin = 0f
                    break
                }
            }
            return@LaunchedEffect
        }

        // Новый экран/новое включение — красивый разлёт из исходной точки.
        val spreadX = with(density) { 90.dp.toPx() }
        val spreadY = with(density) { 40.dp.toPx() }
        dx = (random.nextFloat() - 0.5f) * spreadX
        dy = -random.nextFloat() * spreadY
        vx = (random.nextFloat() - 0.5f) * with(density) { 700.dp.toPx() }
        vy = -with(density) { 260.dp.toPx() } * random.nextFloat()
        rotation = (random.nextFloat() - 0.5f) * 26f
        spin = (random.nextFloat() - 0.5f) * 320f

        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.032f)
                last = now

                val dry = controller.gravityY.coerceIn(-20f, 20f)
                val drx = controller.gravityX.coerceIn(-20f, 20f)
                if (!dragging) {
                    vx += drx * PX_PER_G * dt
                    vy += dry * PX_PER_G * dt
                    // Сопротивление воздуха: падение не бесконечно ускоряется.
                    vx *= (1f - 0.35f * dt)
                    vy *= (1f - 0.12f * dt)
                    dx += vx * dt
                    dy += vy * dt
                    rotation += spin * dt
                    spin *= (1f - 0.9f * dt)
                }

                val leftLimit = -base.left
                val rightLimit = view.width.toFloat() - base.right
                val topLimit = -base.top
                val bottomLimit = view.height.toFloat() - base.bottom - floorPx

                if (leftLimit <= rightLimit) {
                    if (dx < leftLimit) {
                        dx = leftLimit
                        vx = -vx * 0.38f
                        spin = -spin * 0.6f
                    } else if (dx > rightLimit) {
                        dx = rightLimit
                        vx = -vx * 0.38f
                        spin = -spin * 0.6f
                    }
                } else {
                    dx = (view.width.toFloat() - base.width) / 2f - base.left
                }

                if (topLimit <= bottomLimit) {
                    if (dy < topLimit) {
                        dy = topLimit
                        vy = -vy * 0.38f
                        spin = spin * 0.7f
                    } else if (dy > bottomLimit) {
                        dy = bottomLimit
                        // Лёгкий отскок, затем трение о «пол» экрана.
                        vy = -vy * 0.32f
                        if (abs(vy) < 40f) vy = 0f
                        vx *= 0.86f
                        spin *= 0.8f
                    }
                } else {
                    dy = (view.height.toFloat() - base.height) / 2f - base.top - floorPx
                }

                // Элемент не должен бесконечно дрожать на краю.
                if (!dragging && abs(vx) < 2f && abs(dry) < 0.05f) vx = 0f
            }
        }
    }

    Box(
        modifier = modifier
            // Пока идёт рассыпание — элемент поверх карточек, подложек и
            // нижней панели, иначе аватарка «исчезает» внутри баннера.
            .zIndex(if (controller.active) 120f else 0f)
            .onGloballyPositioned { base = it.boundsInWindow() }
            .graphicsLayer {
                translationX = dx
                translationY = dy
                rotationZ = rotation
            }
            .then(
                if (controller.active) {
                    Modifier.pointerInput(controller.generation) {
                        detectDragGestures(
                            onDragStart = { dragging = true },
                            onDragEnd = { dragging = false },
                            onDragCancel = { dragging = false }
                        ) { change, dragAmount ->
                            change.consume()
                            dx += dragAmount.x
                            dy += dragAmount.y
                            // Скорость броска: сколько пикселей за кадр.
                            vx = dragAmount.x * 60f
                            vy = dragAmount.y * 60f
                            spin = (dragAmount.x * 3f).coerceIn(-420f, 420f)
                            clampToBounds()
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        content()
    }
}
