package com.ghastlystore.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// ------------------------------------------------------------ новогодний ивент

/**
 * Новогодний ивент идёт весь декабрь и до 8 января включительно
 * (неделя после Нового года), затем автоматически завершается.
 */
fun isNewYearEventActive(today: LocalDate = LocalDate.now()): Boolean {
    return today.monthValue == 12 || (today.monthValue == 1 && today.dayOfMonth <= 8)
}

/** Тексты тёплых поздравлений маскота Гастли. */
val NEW_YEAR_MASCOT_GREETINGS = listOf(
    "С наступающим Новым годом!",
    "Загляни в Адвент за снежинками!",
    "В ларьке завезли редкие обводки!"
)

// ------------------------------------------------------- зимние темы карточек

/** Темы оформления карточек приложений в каталоге (поле `winter_theme`). */
enum class WinterTheme(val id: String, val title: String, val subtitle: String) {
    NONE("", "Без темы", "Обычная карточка"),
    SNOW_TREE("snow_tree", "Снег и наряженная ёлочка", "Снежные шапки и ёлочка"),
    CANDY_ICICLE("candy_icicle", "Сосулька в снегу и леденец", "Сугроб, сосульки и леденец"),
    JUST_SNOW("just_snow", "Просто пушистый снег", "Мягкий снег сверху карточки"),
    GARLAND("garland", "Переливающаяся гирлянда", "Огоньки по контуру карточки");

    companion object {
        fun from(raw: String): WinterTheme =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: NONE
    }
}

// ----------------------------------------------------------- живой маскот

private val MascotInk = Color(0xFF2A3558)
private val MascotBlush = Color(0x66FF8EA8)
private val HatRed = Color(0xFFE11D38)
private val HatRedDark = Color(0xFFB3122A)
private val HatRedLight = Color(0xFFFF4D5E)
private val SnowWhite = Color(0xFFFFFFFF)
private val SnowSoft = Color(0xFFDCE9FF)

/**
 * Живой летающий маскот: привидение Ghastly в пушистом красно-белом колпаке.
 * Плавно парит вверх-вниз; при нажатии подпрыгивает и показывает тёплое
 * поздравление в облачке над собой.
 */
@Composable
fun NewYearGhastlyMascot(
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    bubbleOffsetY: Dp = (-76).dp
) {
    val transition = rememberInfiniteTransition(label = "mascotFloat")
    val floatPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascotFloatPhase"
    )
    val scope = rememberCoroutineScope()
    val bounce = remember { Animatable(1f) }
    val lift = remember { Animatable(0f) }
    val interaction = remember { MutableInteractionSource() }
    var greetingIndex by remember { mutableIntStateOf(-1) }
    var greetingTick by remember { mutableIntStateOf(0) }
    var bubbleVisible by remember { mutableStateOf(false) }

    LaunchedEffect(greetingTick) {
        if (greetingTick > 0) {
            bubbleVisible = true
            delay(3200)
            bubbleVisible = false
        }
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        // Облачко речи всегда поверх тела Гастли (zIndex 10) и с запасом
        // сверху, чтобы при парении/подпрыгивании тело не перекрывало текст.
        val safeBubbleOffset = minOf(bubbleOffsetY, (-64).dp)
        AnimatedVisibility(
            visible = bubbleVisible,
            enter = fadeIn(tween(150)) + scaleIn(tween(190), initialScale = 0.84f) +
                slideInVertically(tween(200)) { it / 3 },
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = safeBubbleOffset)
                .zIndex(10f)
                .widthIn(min = 150.dp, max = 230.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
            ) {
                Text(
                    text = NEW_YEAR_MASCOT_GREETINGS[
                        greetingIndex.coerceAtLeast(0) % NEW_YEAR_MASCOT_GREETINGS.size
                    ],
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = floatPhase * -6f + lift.value
                    scaleX = bounce.value
                    scaleY = bounce.value
                    rotationZ = sin(floatPhase * PI).toFloat() * 2.2f
                }
                .clickable(
                    interactionSource = interaction,
                    indication = null
                ) {
                    greetingIndex = (greetingIndex + 1) % NEW_YEAR_MASCOT_GREETINGS.size
                    greetingTick += 1
                    scope.launch {
                        bounce.animateTo(0.86f, tween(90))
                        bounce.animateTo(
                            1f,
                            spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                    scope.launch {
                        lift.animateTo(-18f, tween(150))
                        lift.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = 260f))
                    }
                }
        ) {
            drawGhastlyMascot()
        }
    }
}

/**
 * Уютная новогодняя сцена: глубокое зимнее небо, мягкий снег, наряженная
 * ёлка с шарами и звездой, подарки с бантами и парящий Гастли в колпаке.
 */
@Composable
fun NewYearGhastlyStage(
    modifier: Modifier = Modifier,
    height: Dp = 236.dp
) {
    val transition = rememberInfiniteTransition(label = "nyStage")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "nyStagePhase"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(28.dp))
        ) {
            drawWinterStageScene(phase)
        }
        // Гастли парит справа от ёлки; облачко речи с zIndex(10) строго над ним.
        NewYearGhastlyMascot(
            size = 106.dp,
            bubbleOffsetY = (-80).dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 14.dp)
                .zIndex(2f)
        )
    }
}

private fun DrawScope.drawWinterStageScene(phase: Float) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val twoPi = (PI * 2.0).toFloat()
    val unit = 1.dp.toPx()

    // Глубокий зимний ночной градиент.
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(0xFF061123),
                Color(0xFF0D254C),
                Color(0xFF17406F),
                Color(0xFF2A5F95)
            ),
            startY = 0f,
            endY = h
        )
    )

    // Мягкое лунное сияние в правом верхнем углу.
    val moonCenter = Offset(w * 0.83f, h * 0.17f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                Color(0x66BFE4FF),
                Color(0x2E9BCBFF),
                Color.White.copy(alpha = 0f)
            ),
            center = moonCenter,
            radius = h * 0.42f
        ),
        radius = h * 0.42f,
        center = moonCenter
    )
    drawCircle(
        color = Color(0xDDEEF6FF),
        radius = h * 0.05f,
        center = moonCenter
    )

    // Звёзды и мягкие снежинки в воздухе.
    for (i in 0 until 28) {
        val sx = ((i * 173 + 41) % 1000) / 1000f * w
        val sy = ((i * 97 + 13) % 1000) / 1000f * h * 0.66f
        val twinkle = 0.45f + 0.55f * sin(phase * twoPi * (0.6f + (i % 4) * 0.25f) + i).toFloat()
        val sr = (0.8f + (i % 3) * 0.5f) * unit
        drawCircle(
            color = Color(0xFFE8F4FF).copy(alpha = (0.18f + 0.42f * twinkle).coerceIn(0f, 0.7f)),
            radius = sr,
            center = Offset(sx, sy)
        )
    }
    for (i in 0 until 20) {
        val seed = ((i * 433 + 71) % 1000) / 1000f
        val depth = ((i * 71 + 29) % 100) / 100f
        val progress = (phase * (0.45f + depth * 0.55f) + ((i * 173) % 100) / 100f) % 1f
        val fx = seed * w + sin(phase * twoPi * (0.7f + depth * 0.4f) + i) * (6f + depth * 9f) * unit
        val fy = progress * h
        val radius = (1.5f + depth * 2.0f) * 0.5f * unit
        val alpha = (0.18f + depth * 0.34f) * sin(progress * PI).toFloat().coerceAtLeast(0f)
        if (fx in 0f..w && fy in 0f..h && alpha > 0.01f) {
            val c = Offset(fx, fy)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color.White.copy(alpha = alpha),
                        Color(0xFFEAF4FF).copy(alpha = alpha * 0.5f),
                        Color.White.copy(alpha = 0f)
                    ),
                    center = c,
                    radius = radius * 2.2f
                ),
                radius = radius * 2.2f,
                center = c
            )
        }
    }

    // Снежный сугроб-основание.
    val groundTop = h * 0.78f
    val ground = Path().apply {
        moveTo(0f, h)
        lineTo(0f, groundTop + h * 0.02f)
        cubicTo(
            w * 0.18f, groundTop - h * 0.04f,
            w * 0.34f, groundTop + h * 0.05f,
            w * 0.52f, groundTop + h * 0.01f
        )
        cubicTo(
            w * 0.70f, groundTop - h * 0.03f,
            w * 0.86f, groundTop + h * 0.05f,
            w, groundTop
        )
        lineTo(w, h)
        close()
    }
    drawPath(
        path = ground,
        brush = Brush.verticalGradient(
            listOf(Color(0xFFEAF5FF), Color(0xFFC2DDF9), Color(0xFF93B9E6)),
            startY = groundTop - h * 0.05f,
            endY = h
        )
    )
    drawOval(
        color = Color.White.copy(alpha = 0.30f),
        topLeft = Offset(w * 0.06f, groundTop + h * 0.04f),
        size = Size(w * 0.44f, h * 0.07f)
    )

    // Наряженная пушистая ёлка слева.
    val treeBaseY = groundTop + h * 0.07f
    val treeCx = w * 0.28f
    val treeH = h * 0.58f
    val treeW = w * 0.30f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF7A4A21), Color(0xFF4E2C12))),
        topLeft = Offset(treeCx - treeW * 0.07f, treeBaseY - h * 0.06f),
        size = Size(treeW * 0.14f, h * 0.10f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    val tierCount = 4
    for (tier in 0 until tierCount) {
        val topY = treeBaseY - treeH + treeH * tier * 0.17f
        val bottomY = treeBaseY - treeH + treeH * (0.38f + tier * 0.17f)
        val spread = treeW * (0.28f + tier * 0.10f)
        val tierPath = Path().apply {
            moveTo(treeCx, topY)
            lineTo(treeCx + spread, bottomY)
            val bumps = 4
            for (b in 0 until bumps) {
                val startX = treeCx + spread - (spread * 2f) * b / bumps
                val endX = treeCx + spread - (spread * 2f) * (b + 1) / bumps
                quadraticBezierTo(
                    (startX + endX) / 2f,
                    bottomY + h * 0.022f,
                    endX,
                    bottomY
                )
            }
            close()
        }
        drawPath(
            path = tierPath,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF25A957), Color(0xFF127A3D), Color(0xFF0A5A2E)),
                startY = topY,
                endY = bottomY
            )
        )
        // Пушистая снежная шапка на ярусе.
        val snowCap = Path().apply {
            val span = bottomY - topY
            moveTo(treeCx, topY)
            lineTo(treeCx + spread * 0.62f, topY + span * 0.62f)
            quadraticBezierTo(
                treeCx + spread * 0.28f,
                topY + span * 0.46f,
                treeCx,
                topY + span * 0.56f
            )
            quadraticBezierTo(
                treeCx - spread * 0.28f,
                topY + span * 0.46f,
                treeCx - spread * 0.62f,
                topY + span * 0.62f
            )
            close()
        }
        drawPath(snowCap, Color.White.copy(alpha = 0.72f + tier * 0.04f))
    }

    // Переливающиеся шары на ёлке.
    val ornaments = listOf(
        Triple(-0.12f, 0.70f, Color(0xFFFF5A6E)),
        Triple(0.11f, 0.60f, Color(0xFFFFD54F)),
        Triple(-0.17f, 0.48f, Color(0xFF5AB8FF)),
        Triple(0.16f, 0.39f, Color(0xFF5BE37D)),
        Triple(-0.09f, 0.29f, Color(0xFFF472B6)),
        Triple(0.08f, 0.18f, Color(0xFFFF8A5B))
    )
    ornaments.forEachIndexed { index, (dx, yFrac, color) ->
        val pulse = 0.62f + 0.38f * sin(phase * twoPi * 1.4f + index * 1.1f).toFloat()
        val c = Offset(treeCx + treeW * dx, treeBaseY - treeH + treeH * yFrac)
        val r = h * 0.020f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = 0.52f * pulse), color.copy(alpha = 0f)),
                center = c,
                radius = r * 2.8f
            ),
            radius = r * 2.8f,
            center = c
        )
        drawCircle(color = color, radius = r, center = c)
        drawCircle(
            color = Color.White.copy(alpha = 0.78f),
            radius = r * 0.32f,
            center = Offset(c.x - r * 0.28f, c.y - r * 0.30f)
        )
    }

    // Сияющая звезда на макушке.
    val starCenter = Offset(treeCx, treeBaseY - treeH - h * 0.012f)
    val starPulse = 0.78f + 0.22f * sin(phase * twoPi * 1.1f).toFloat()
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                Color(0x99FFE680),
                Color(0x33FFD54F),
                Color.White.copy(alpha = 0f)
            ),
            center = starCenter,
            radius = h * 0.11f
        ),
        radius = h * 0.11f,
        center = starCenter
    )
    drawSparkle(starCenter.x, starCenter.y, h * 0.047f * starPulse, Color(0xFFFFD54F))
    drawSparkle(starCenter.x, starCenter.y, h * 0.026f * starPulse, Color(0xFFFFFBEB))

    // Стопка праздничных подарков с бантами и бликами под ёлкой.
    fun drawGift(
        left: Float,
        top: Float,
        boxW: Float,
        boxH: Float,
        topColor: Color,
        bottomColor: Color,
        ribbon: Color
    ) {
        drawOval(
            color = Color(0x33101838),
            topLeft = Offset(left - boxW * 0.10f, top + boxH * 0.86f),
            size = Size(boxW * 1.20f, boxH * 0.24f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(topColor, bottomColor),
                startY = top + boxH * 0.14f,
                endY = top + boxH
            ),
            topLeft = Offset(left, top + boxH * 0.16f),
            size = Size(boxW, boxH * 0.84f),
            cornerRadius = CornerRadius(boxW * 0.12f, boxW * 0.12f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(topColor.copy(alpha = 0.98f), bottomColor),
                startY = top,
                endY = top + boxH * 0.30f
            ),
            topLeft = Offset(left - boxW * 0.06f, top),
            size = Size(boxW * 1.12f, boxH * 0.24f),
            cornerRadius = CornerRadius(boxW * 0.09f, boxW * 0.09f)
        )
        drawRoundRect(
            color = ribbon,
            topLeft = Offset(left + boxW * 0.42f, top),
            size = Size(boxW * 0.16f, boxH),
            cornerRadius = CornerRadius(boxW * 0.04f, boxW * 0.04f)
        )
        drawRoundRect(
            color = ribbon,
            topLeft = Offset(left - boxW * 0.06f, top + boxH * 0.34f),
            size = Size(boxW * 1.12f, boxH * 0.14f),
            cornerRadius = CornerRadius(boxW * 0.04f, boxW * 0.04f)
        )
        drawOval(
            color = ribbon,
            topLeft = Offset(left + boxW * 0.16f, top - boxH * 0.16f),
            size = Size(boxW * 0.34f, boxH * 0.22f)
        )
        drawOval(
            color = ribbon.copy(alpha = 0.84f),
            topLeft = Offset(left + boxW * 0.50f, top - boxH * 0.16f),
            size = Size(boxW * 0.34f, boxH * 0.22f)
        )
        drawCircle(
            color = Color(0xFFFFF4C2).copy(alpha = 0.85f),
            radius = boxW * 0.075f,
            center = Offset(left + boxW * 0.5f, top - boxH * 0.04f)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.30f),
            start = Offset(left + boxW * 0.14f, top + boxH * 0.34f),
            end = Offset(left + boxW * 0.14f, top + boxH * 0.78f),
            strokeWidth = boxW * 0.055f,
            cap = StrokeCap.Round
        )
    }
    drawGift(
        left = treeCx - treeW * 0.52f,
        top = treeBaseY - h * 0.015f,
        boxW = w * 0.10f,
        boxH = h * 0.11f,
        topColor = Color(0xFFFF5A6E),
        bottomColor = Color(0xFFB91C3C),
        ribbon = Color(0xFFFFE082)
    )
    drawGift(
        left = treeCx - treeW * 0.10f,
        top = treeBaseY + h * 0.015f,
        boxW = w * 0.12f,
        boxH = h * 0.095f,
        topColor = Color(0xFF5AB8FF),
        bottomColor = Color(0xFF2563EB),
        ribbon = Color(0xFFFFF1B8)
    )
    drawGift(
        left = treeCx + treeW * 0.24f,
        top = treeBaseY - h * 0.005f,
        boxW = w * 0.09f,
        boxH = h * 0.115f,
        topColor = Color(0xFFB388FF),
        bottomColor = Color(0xFF6D3FD1),
        ribbon = Color(0xFF5BE37D)
    )

    // Несколько искрящихся бликов в воздухе.
    for (i in 0 until 5) {
        val sx = w * (0.10f + i * 0.17f)
        val sy = h * (0.20f + ((i * 37) % 40) / 100f)
        val twinkle = 0.5f + 0.5f * sin(phase * twoPi * 0.8f + i * 1.7f).toFloat()
        drawSparkle(
            sx,
            sy,
            (2.4f + i * 0.4f) * unit * twinkle,
            Color(0xFFFFF6C2).copy(alpha = 0.55f + 0.35f * twinkle)
        )
    }
}

private fun DrawScope.drawGhastlyMascot() {
    val side = size.minDimension
    val ox = (size.width - side) / 2f
    val oy = (size.height - side) / 2f
    val k = side / 100f
    fun x(v: Float) = ox + v * k
    fun y(v: Float) = oy + v * k

    // Лёгкая тень-снежок под привидением.
    drawOval(
        color = Color(0x22101838),
        topLeft = Offset(x(26f), y(86f)),
        size = Size(48f * k, 9f * k)
    )

    // Тело привидения.
    val body = Path().apply {
        moveTo(x(18f), y(86f))
        lineTo(x(18f), y(50f))
        cubicTo(x(18f), y(31f), x(32f), y(21f), x(50f), y(21f))
        cubicTo(x(68f), y(21f), x(82f), y(31f), x(82f), y(50f))
        lineTo(x(82f), y(86f))
        lineTo(x(74f), y(80f))
        lineTo(x(66f), y(86f))
        lineTo(x(58f), y(80f))
        lineTo(x(50f), y(86f))
        lineTo(x(42f), y(80f))
        lineTo(x(34f), y(86f))
        lineTo(x(26f), y(80f))
        close()
    }
    drawPath(
        path = body,
        brush = Brush.verticalGradient(
            listOf(SnowWhite, Color(0xFFF4F8FF), Color(0xFFD6E5FF)),
            startY = y(21f),
            endY = y(86f)
        )
    )

    // Блик на теле.
    drawPath(
        path = Path().apply {
            moveTo(x(24f), y(52f))
            cubicTo(x(24f), y(36f), x(34f), y(27f), x(48f), y(27f))
            cubicTo(x(40f), y(29f), x(29f), y(37f), x(27f), y(52f))
            close()
        },
        color = Color.White.copy(alpha = 0.65f)
    )

    // Глаза, блики, улыбка и румянец.
    drawCircle(MascotInk, radius = 4.2f * k, center = Offset(x(41f), y(53f)))
    drawCircle(MascotInk, radius = 4.2f * k, center = Offset(x(59f), y(53f)))
    drawCircle(Color.White.copy(alpha = 0.82f), radius = 1.35f * k, center = Offset(x(39.6f), y(51.6f)))
    drawCircle(Color.White.copy(alpha = 0.82f), radius = 1.35f * k, center = Offset(x(57.6f), y(51.6f)))
    drawArc(
        color = MascotInk,
        startAngle = 18f,
        sweepAngle = 144f,
        useCenter = false,
        topLeft = Offset(x(44f), y(56f)),
        size = Size(12f * k, 9f * k),
        style = Stroke(width = 2.1f * k, cap = StrokeCap.Round)
    )
    drawCircle(MascotBlush, radius = 3.4f * k, center = Offset(x(33f), y(60f)))
    drawCircle(MascotBlush, radius = 3.4f * k, center = Offset(x(67f), y(60f)))

    // Новогодний колпак: красный конус.
    val hat = Path().apply {
        moveTo(x(20f), y(34f))
        cubicTo(x(26f), y(14f), x(48f), y(4f), x(68f), y(12f))
        cubicTo(x(77f), y(16f), x(82f), y(22f), x(85f), y(28f))
        cubicTo(x(64f), y(28f), x(40f), y(29f), x(20f), y(34f))
        close()
    }
    drawPath(
        path = hat,
        brush = Brush.linearGradient(
            listOf(HatRedLight, HatRed, HatRedDark),
            start = Offset(x(28f), y(10f)),
            end = Offset(x(82f), y(34f))
        )
    )
    // Складка на колпаке.
    drawPath(
        path = Path().apply {
            moveTo(x(28f), y(27f))
            cubicTo(x(32f), y(15f), x(46f), y(9f), x(58f), y(10f))
            cubicTo(x(46f), y(12f), x(36f), y(18f), x(33f), y(28f))
            close()
        },
        color = Color.White.copy(alpha = 0.24f)
    )

    // Белая пушистая опушка колпака.
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(SnowWhite, Color(0xFFE3EEFF)),
            startY = y(27f),
            endY = y(40f)
        ),
        topLeft = Offset(x(17f), y(27f)),
        size = Size(67f * k, 12f * k),
        cornerRadius = CornerRadius(6f * k, 6f * k)
    )
    // Пушистые бугорки на опушке.
    val fluff = listOf(21f, 29f, 37f, 45f, 53f, 61f, 69f, 77f)
    fluff.forEachIndexed { index, fx ->
        drawCircle(
            color = if (index % 2 == 0) SnowWhite else Color(0xFFEAF2FF),
            radius = 3.4f * k,
            center = Offset(x(fx), y(28.5f))
        )
        drawCircle(
            color = Color(0xFFDCE8FF),
            radius = 3.1f * k,
            center = Offset(x(fx), y(37f))
        )
    }

    // Помпон.
    drawCircle(Color(0x33101838), radius = 8.4f * k, center = Offset(x(84f), y(28.6f)))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(SnowWhite, Color(0xFFF2F7FF), Color(0xFFCFE0FF)),
            center = Offset(x(82f), y(24.5f)),
            radius = 9f * k
        ),
        radius = 8f * k,
        center = Offset(x(84f), y(27f))
    )

    // Пара снежинок-звёздочек рядом.
    drawSparkle(x(10f), y(30f), 4.2f * k, Color.White.copy(alpha = 0.8f))
    drawSparkle(x(93f), y(52f), 3.4f * k, Color.White.copy(alpha = 0.6f))
}

private fun DrawScope.drawSparkle(cx: Float, cy: Float, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(cx, cy - r)
        quadraticBezierTo(cx + r * 0.18f, cy - r * 0.18f, cx + r, cy)
        quadraticBezierTo(cx + r * 0.18f, cy + r * 0.18f, cx, cy + r)
        quadraticBezierTo(cx - r * 0.18f, cy + r * 0.18f, cx - r, cy)
        quadraticBezierTo(cx - r * 0.18f, cy - r * 0.18f, cx, cy - r)
        close()
    }
    drawPath(path, color)
}

// ----------------------------------------------------------- глобальный снегопад

/**
 * Мягкий снегопад поверх всех экранов и вкладок. Canvas не имеет обработчиков
 * нажатий, поэтому клики свободно проходят сквозь него.
 */
@Composable
fun GlobalSnowfallOverlay(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    flakeCount: Int = 68
) {
    if (!enabled) return
    val transition = rememberInfiniteTransition(label = "globalSnowfall")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "globalSnowfallPhase"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val unit = 1.dp.toPx()
        val twoPi = (PI * 2.0).toFloat()
        val count = flakeCount.coerceIn(12, 160)
        val sideMargin = 28.dp.toPx()
        fun smoothStep(x: Float): Float {
            val c = x.coerceIn(0f, 1f)
            return c * c * (3f - 2f * c)
        }
        for (index in 0 until count) {
            val seedX = ((index * 7919 + 131) % 1000) / 1000f
            val depth = ((index * 53 + 17) % 100) / 100f
            // Разная глубина: дальние снежинки меньше, медленнее и прозрачнее.
            val speed = 0.28f + depth * 0.52f + ((index * 11) % 9) * 0.015f
            val progress = (phase * speed + ((index * 137) % 100) / 100f) % 1f
            val swayFreq = 0.60f + ((index * 13) % 70) / 100f
            val swayAmp = (8f + depth * 18f) * unit
            val drift = sin(phase * twoPi * swayFreq + index * 1.37f) * swayAmp +
                sin(phase * twoPi * (swayFreq * 0.5f) + index * 0.71f) * swayAmp * 0.35f
            val fx = seedX * (w + sideMargin * 2f) + drift - sideMargin
            if (fx < -sideMargin || fx > w + sideMargin) continue
            val fy = progress * (h + 44.dp.toPx()) - 22.dp.toPx()
            // Размер снежинки 1.5.dp…3.5.dp с мягким радиальным градиентом.
            val diameter = (1.5f + depth * 2.0f) * unit
            val radius = diameter / 2f
            val softRadius = radius * 2.3f
            val baseAlpha = 0.16f + depth * 0.34f
            // Плавное появление сверху и мягкое растворение у нижнего края.
            val fadeIn = smoothStep(progress / 0.07f)
            val fadeOut = smoothStep((1f - progress) / 0.22f)
            val alpha = baseAlpha * fadeIn * fadeOut
            if (alpha <= 0.006f) continue
            val center = Offset(fx, fy)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color.White.copy(alpha = alpha),
                        Color(0xFFEAF4FF).copy(alpha = alpha * 0.55f),
                        Color.White.copy(alpha = 0f)
                    ),
                    center = center,
                    radius = softRadius
                ),
                radius = softRadius,
                center = center
            )
        }
    }
}

private fun DrawScope.drawSnowflakeSymbol(
    cx: Float,
    cy: Float,
    r: Float,
    color: Color,
    strokeWidth: Float
) {
    for (index in 0 until 6) {
        val angle = index * PI / 3.0
        val dirX = cos(angle).toFloat()
        val dirY = sin(angle).toFloat()
        val ex = cx + dirX * r
        val ey = cy + dirY * r
        drawLine(
            color = color,
            start = Offset(cx, cy),
            end = Offset(ex, ey),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        val bx = cx + dirX * r * 0.62f
        val by = cy + dirY * r * 0.62f
        val perpX = -dirY
        val perpY = dirX
        val branch = r * 0.30f
        drawLine(
            color = color,
            start = Offset(bx, by),
            end = Offset(bx + dirX * branch * 0.7f + perpX * branch, by + dirY * branch * 0.7f + perpY * branch),
            strokeWidth = strokeWidth * 0.82f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(bx, by),
            end = Offset(bx + dirX * branch * 0.7f - perpX * branch, by + dirY * branch * 0.7f - perpY * branch),
            strokeWidth = strokeWidth * 0.82f,
            cap = StrokeCap.Round
        )
    }
}

// ----------------------------------------------------------- гирлянда в шапке

private val GarlandPalette = listOf(
    Color(0xFFFF5A6E),
    Color(0xFFFFD54F),
    Color(0xFF5BE37D),
    Color(0xFF5AB8FF),
    Color(0xFFFF8AE2)
)

/** Праздничная гирлянда: провод с переливающимися цветными огоньками. */
@Composable
fun TopGarlandBar(
    modifier: Modifier = Modifier,
    bulbCount: Int = 11,
    height: Dp = 20.dp
) {
    val transition = rememberInfiniteTransition(label = "topGarland")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "topGarlandPhase"
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val unit = 1.dp.toPx()
        val swags = 4
        fun wireY(t: Float): Float {
            val swag = abs(sin(t * PI * swags)).toFloat()
            return h * 0.16f + swag * h * 0.46f
        }
        // Провод.
        val wire = Path().apply {
            val steps = 96
            for (step in 0..steps) {
                val t = step / steps.toFloat()
                val px = t * w
                val py = wireY(t)
                if (step == 0) moveTo(px, py) else lineTo(px, py)
            }
        }
        drawPath(
            path = wire,
            color = Color(0xFF3B4664).copy(alpha = 0.62f),
            style = Stroke(width = 1.5f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Лампочки.
        val count = bulbCount.coerceIn(4, 28)
        val twoPi = (PI * 2.0).toFloat()
        for (index in 0 until count) {
            val t = (index + 0.5f) / count
            val bx = t * w
            val by = wireY(t) + 3.2f * unit
            val color = GarlandPalette[index % GarlandPalette.size]
            val shimmer = 0.55f + 0.45f * ((sin(phase * twoPi * 2f + index * 1.15f) + 1f) / 2f)
            // Тёплое свечение вокруг лампочки.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = 0.36f * shimmer),
                        color.copy(alpha = 0f)
                    ),
                    center = Offset(bx, by),
                    radius = 7.5f * unit
                ),
                radius = 7.5f * unit,
                center = Offset(bx, by)
            )
            // Патрон.
            drawRoundRect(
                color = Color(0xFF2E3650),
                topLeft = Offset(bx - 1.6f * unit, by - 4.4f * unit),
                size = Size(3.2f * unit, 2.4f * unit),
                cornerRadius = CornerRadius(1f * unit, 1f * unit)
            )
            // Сама лампочка.
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f * shimmer),
                        color.copy(alpha = 0.95f),
                        color.copy(alpha = 0.78f)
                    ),
                    center = Offset(bx - 0.8f * unit, by - 0.6f * unit),
                    radius = 4.2f * unit
                ),
                topLeft = Offset(bx - 2.7f * unit, by - 2.3f * unit),
                size = Size(5.4f * unit, 6.2f * unit)
            )
        }
    }
}

// ----------------------------------------------------------- векторные награды

@Composable
fun CandyCaneReward(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    Canvas(modifier = modifier.size(size)) {
        drawCandyCaneScaled(left = 0f, top = 0f, sizePx = this.size.minDimension)
    }
}

@Composable
fun NewYearHatReward(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cs = this.size
        val s = cs.minDimension
        val ox = (cs.width - s) / 2f
        val oy = (cs.height - s) / 2f
        val k = s / 100f
        fun x(v: Float) = ox + v * k
        fun y(v: Float) = oy + v * k
        // Конус колпака.
        val cone = Path().apply {
            moveTo(x(22f), y(74f))
            cubicTo(x(30f), y(44f), x(48f), y(20f), x(68f), y(14f))
            cubicTo(x(78f), y(26f), x(82f), y(48f), x(80f), y(74f))
            close()
        }
        drawPath(
            path = cone,
            brush = Brush.linearGradient(
                listOf(HatRedLight, HatRed, HatRedDark),
                start = Offset(x(28f), y(20f)),
                end = Offset(x(80f), y(78f))
            )
        )
        // Светлая снежная полоска-узор на колпаке.
        drawPath(
            path = Path().apply {
                moveTo(x(35f), y(66f))
                quadraticBezierTo(x(48f), y(54f), x(52f), y(36f))
                quadraticBezierTo(x(60f), y(48f), x(56f), y(66f))
                close()
            },
            color = Color.White.copy(alpha = 0.22f)
        )
        // Пушистая белая опушка.
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(SnowWhite, SnowSoft),
                startY = y(68f),
                endY = y(86f)
            ),
            topLeft = Offset(x(16f), y(68f)),
            size = Size(70f * k, 16f * k),
            cornerRadius = CornerRadius(8f * k, 8f * k)
        )
        listOf(20f, 30f, 40f, 50f, 60f, 70f, 80f).forEachIndexed { i, fx ->
            drawCircle(
                color = if (i % 2 == 0) SnowWhite else Color(0xFFEAF2FF),
                radius = 4.2f * k,
                center = Offset(x(fx), y(70f))
            )
        }
        // Помпон.
        drawCircle(Color(0x33101838), radius = 12f * k, center = Offset(x(70f), y(24f)))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(SnowWhite, Color(0xFFF2F7FF), Color(0xFFCFE0FF)),
                center = Offset(x(67f), y(18f)),
                radius = 13f * k
            ),
            radius = 11.5f * k,
            center = Offset(x(70f), y(22f))
        )
        drawSparkle(x(20f), y(26f), 5f * k, Color.White.copy(alpha = 0.8f))
    }
}

@Composable
fun GlowingIcicleReward(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    val transition = rememberInfiniteTransition(label = "icicleGlow")
    val glow by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "icicleGlowAlpha"
    )
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val k = s / 100f
        // Сияние.
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    Color(0xFF9BE7FF).copy(alpha = 0.42f * glow),
                    Color(0x009BE7FF)
                ),
                center = Offset(50f * k, 46f * k),
                radius = 46f * k
            ),
            radius = 46f * k,
            center = Offset(50f * k, 46f * k)
        )
        // Сама сосулька.
        val icicle = Path().apply {
            moveTo(30f * k, 14f * k)
            lineTo(70f * k, 14f * k)
            cubicTo(70f * k, 38f * k, 60f * k, 64f * k, 50f * k, 88f * k)
            cubicTo(40f * k, 64f * k, 30f * k, 38f * k, 30f * k, 14f * k)
            close()
        }
        drawPath(
            path = icicle,
            brush = Brush.verticalGradient(
                listOf(Color.White, Color(0xFFBDEBFF), Color(0xFF62C8F5)),
                startY = 14f * k,
                endY = 88f * k
            )
        )
        // Внутренний блик.
        drawPath(
            path = Path().apply {
                moveTo(40f * k, 22f * k)
                lineTo(46f * k, 22f * k)
                cubicTo(46f * k, 42f * k, 48f * k, 58f * k, 50f * k, 74f * k)
                cubicTo(44f * k, 58f * k, 40f * k, 40f * k, 40f * k, 22f * k)
                close()
            },
            color = Color.White.copy(alpha = 0.78f)
        )
        // Контур.
        drawPath(
            path = icicle,
            color = Color(0xFF67C7F0).copy(alpha = 0.5f),
            style = Stroke(width = 1.6f * k, join = StrokeJoin.Round)
        )
        // Снежная шапка сверху.
        drawRoundRect(
            color = SnowWhite,
            topLeft = Offset(26f * k, 8f * k),
            size = Size(48f * k, 10f * k),
            cornerRadius = CornerRadius(5f * k, 5f * k)
        )
        // Блёстки.
        drawSparkle(24f * k, 40f * k, 5f * k, Color.White.copy(alpha = 0.85f * glow))
        drawSparkle(78f * k, 56f * k, 4f * k, Color.White.copy(alpha = 0.75f * glow))
    }
}

@Composable
fun MiniGarlandReward(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    val transition = rememberInfiniteTransition(label = "miniGarland")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "miniGarlandPhase"
    )
    Canvas(modifier = modifier.size(size)) {
        val unit = this.size.minDimension / 100f
        fun wireY(t: Float): Float =
            22f * unit + abs(sin(t * PI * 2f)).toFloat() * 24f * unit
        val wire = Path().apply {
            for (step in 0..48) {
                val t = step / 48f
                val px = 8f * unit + t * 84f * unit
                val py = wireY(t)
                if (step == 0) moveTo(px, py) else lineTo(px, py)
            }
        }
        drawPath(
            path = wire,
            color = Color(0xFF3B4664).copy(alpha = 0.7f),
            style = Stroke(width = 2.2f * unit, cap = StrokeCap.Round)
        )
        val colors = listOf(
            Color(0xFFFF5A6E),
            Color(0xFFFFD54F),
            Color(0xFF5BE37D),
            Color(0xFF5AB8FF),
            Color(0xFFFF8AE2)
        )
        val twoPi = (PI * 2.0).toFloat()
        for (index in 0 until 7) {
            val t = (index + 0.5f) / 7f
            val bx = 8f * unit + t * 84f * unit
            val by = wireY(t) + 5f * unit
            val color = colors[index % colors.size]
            val shimmer = 0.5f + 0.5f * ((sin(phase * twoPi + index * 0.9f) + 1f) / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(color.copy(alpha = 0.4f * shimmer), color.copy(alpha = 0f)),
                    center = Offset(bx, by),
                    radius = 12f * unit
                ),
                radius = 12f * unit,
                center = Offset(bx, by)
            )
            drawRoundRect(
                color = Color(0xFF2E3650),
                topLeft = Offset(bx - 2.4f * unit, by - 7f * unit),
                size = Size(4.8f * unit, 3.4f * unit),
                cornerRadius = CornerRadius(1.4f * unit, 1.4f * unit)
            )
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.85f * shimmer), color, color.copy(alpha = 0.82f)),
                    center = Offset(bx - 1.2f * unit, by),
                    radius = 6.4f * unit
                ),
                topLeft = Offset(bx - 4.2f * unit, by - 3f * unit),
                size = Size(8.4f * unit, 9.6f * unit)
            )
        }
        drawSparkle(15f * unit, 78f * unit, 5f * unit, Color.White.copy(alpha = 0.8f))
        drawSparkle(84f * unit, 80f * unit, 4f * unit, Color.White.copy(alpha = 0.6f))
    }
}

@Composable
fun DecoratedTreeReward(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cs = this.size
        drawDecoratedTree(
            left = 0f,
            top = 0f,
            boxWidth = cs.width,
            boxHeight = cs.height
        )
    }
}

private fun DrawScope.drawDecoratedTree(
    left: Float,
    top: Float,
    boxWidth: Float,
    boxHeight: Float
) {
    val s = min(boxWidth, boxHeight)
    val ox = left + (boxWidth - s) / 2f
    val oy = top + (boxHeight - s) / 2f
    val k = s / 100f
    fun x(v: Float) = ox + v * k
    fun y(v: Float) = oy + v * k
    // Ствол.
    drawRoundRect(
        color = Color(0xFF8D5524),
        topLeft = Offset(x(44f), y(78f)),
        size = Size(12f * k, 16f * k),
        cornerRadius = CornerRadius(3f * k, 3f * k)
    )
    // Ярусы ветвей.
    fun tier(topY: Float, bottomY: Float, spread: Float, color: Color) {
        val path = Path().apply {
            moveTo(x(50f), y(topY))
            lineTo(x(50f - spread), y(bottomY))
            lineTo(x(50f + spread), y(bottomY))
            close()
        }
        drawPath(path, color)
    }
    tier(44f, 88f, 36f, Color(0xFF0F6B34))
    tier(28f, 70f, 30f, Color(0xFF14833F))
    tier(12f, 52f, 23f, Color(0xFF1FA14F))
    // Снежные шапочки на ярусах.
    fun snowSlope(topY: Float, bottomY: Float, spread: Float, alpha: Float) {
        val path = Path().apply {
            moveTo(x(50f), y(topY))
            lineTo(x(50f - spread * 0.62f), y(topY + (bottomY - topY) * 0.62f))
            quadraticBezierTo(
                x(50f),
                y(topY + (bottomY - topY) * 0.48f),
                x(50f + spread * 0.62f),
                y(topY + (bottomY - topY) * 0.62f)
            )
            close()
        }
        drawPath(path, SnowWhite.copy(alpha = alpha))
    }
    snowSlope(12f, 52f, 23f, 0.85f)
    snowSlope(28f, 70f, 30f, 0.55f)
    // Звезда на макушке.
    drawSparkle(x(50f), y(11f), 9f * k, Color(0xFFFFD54F))
    drawSparkle(x(50f), y(11f), 5f * k, Color(0xFFFFFBEB))
    // Игрушки.
    drawCircle(Color(0xFFEF4444), radius = 3.8f * k, center = Offset(x(42f), y(72f)))
    drawCircle(Color(0xFFFDE047), radius = 3.4f * k, center = Offset(x(60f), y(64f)))
    drawCircle(Color(0xFF60A5FA), radius = 3.2f * k, center = Offset(x(38f), y(56f)))
    drawCircle(Color(0xFFF472B6), radius = 3.2f * k, center = Offset(x(58f), y(44f)))
    drawCircle(Color(0xFFEF4444), radius = 2.8f * k, center = Offset(x(45f), y(38f)))
    drawCircle(Color.White.copy(alpha = 0.7f), radius = 1f * k, center = Offset(x(41f), y(71f)))
    drawCircle(Color.White.copy(alpha = 0.7f), radius = 1f * k, center = Offset(x(59f), y(63f)))
}

@Composable
fun SnowflakeTokenReward(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cs = this.size
        val s = cs.minDimension
        val cx = cs.width / 2f
        val cy = cs.height / 2f
        val r = s * 0.42f
        // Токен-медаль.
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFE8F7FF), Color(0xFF9FD9FF), Color(0xFF4AA8E8)),
                center = Offset(cx - r * 0.3f, cy - r * 0.35f),
                radius = r * 1.6f
            ),
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.75f),
            radius = r * 0.88f,
            center = Offset(cx, cy),
            style = Stroke(width = s * 0.035f)
        )
        drawSnowflakeSymbol(
            cx = cx,
            cy = cy,
            r = r * 0.62f,
            color = Color.White,
            strokeWidth = s * 0.045f
        )
        drawSparkle(cx + r * 0.76f, cy - r * 0.72f, r * 0.22f, Color.White)
    }
}

// ----------------------------------------------------------- декор карточек

/**
 * Векторный новогодний декор поверх карточки приложения в каталоге.
 * Вызывается внутри Box размером с карточку (Canvas растянут на fillMaxSize).
 */
@Composable
fun WinterCardDecor(
    theme: WinterTheme,
    modifier: Modifier = Modifier
) {
    if (theme == WinterTheme.NONE) return
    val transition = rememberInfiniteTransition(label = "winterCardDecor")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "winterCardDecorPhase"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val unit = 1.dp.toPx()
        when (theme) {
            WinterTheme.SNOW_TREE -> {
                drawSnowCapTop(w, h, unit)
                drawSnowDriftBottom(w, h, unit)
                // Наряженная ёлочка справа внизу.
                val treeSize = min(h * 0.78f, w * 0.28f).coerceAtLeast(32f * unit)
                drawDecoratedTree(
                    left = w - treeSize - 10f * unit,
                    top = h - treeSize - 4f * unit,
                    boxWidth = treeSize,
                    boxHeight = treeSize
                )
                drawSparkle(w * 0.18f, h * 0.30f, 4f * unit, Color.White.copy(alpha = 0.7f))
            }
            WinterTheme.CANDY_ICICLE -> {
                // Сосульки, свисающие с верхнего края справа.
                drawIcicleCluster(w, unit)
                // Сугроб снизу и леденец в нём слева.
                drawSnowDriftBottom(w, h, unit, 0.72f)
                val caneSize = min(h * 0.70f, w * 0.24f).coerceAtLeast(30f * unit)
                drawCandyCaneScaled(
                    left = 12f * unit,
                    top = h - caneSize - 2f * unit,
                    sizePx = caneSize
                )
                drawSparkle(w * 0.62f, h * 0.34f, 4f * unit, Color.White.copy(alpha = 0.65f))
            }
            WinterTheme.JUST_SNOW -> {
                drawSnowCapTop(w, h, unit, fluffy = true)
                drawSparkle(w * 0.22f, h * 0.28f, 4f * unit, Color.White.copy(alpha = 0.75f))
                drawSparkle(w * 0.82f, h * 0.24f, 3.4f * unit, Color.White.copy(alpha = 0.6f))
            }
            WinterTheme.GARLAND -> {
                drawCardGarland(w, h, unit, phase)
            }
            WinterTheme.NONE -> Unit
        }
    }
}

private fun DrawScope.drawSnowCapTop(
    w: Float,
    h: Float,
    unit: Float,
    fluffy: Boolean = false
) {
    val depth = if (fluffy) 18f * unit else 12f * unit
    val base = Path().apply {
        moveTo(0f, 0f)
        lineTo(w, 0f)
        lineTo(w, depth * 0.55f)
        var x = w
        val step = max(18f * unit, w / 9f)
        while (x > 0f) {
            val nx = max(0f, x - step)
            val bump = depth * (0.35f + 0.35f * abs(sin((x / step) * 1.7f)))
            quadraticBezierTo((x + nx) / 2f, depth * 0.7f + bump, nx, depth * 0.55f)
            x = nx
        }
        close()
    }
    drawPath(
        path = base,
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.95f), Color(0xFFDCEEFF).copy(alpha = 0.82f)),
            startY = 0f,
            endY = depth
        )
    )
    // Маленькие пушистые бугорки.
    val bumps = if (fluffy) 7 else 5
    for (i in 0 until bumps) {
        val cx = w * (i + 0.5f) / bumps
        val r = depth * (if (fluffy) 0.5f else 0.34f)
        drawCircle(Color.White.copy(alpha = 0.9f), radius = r, center = Offset(cx, depth * 0.52f))
    }
}

private fun DrawScope.drawSnowDriftBottom(
    w: Float,
    h: Float,
    unit: Float,
    alpha: Float = 0.85f
) {
    val drift = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h - 10f * unit)
        cubicTo(w * 0.18f, h - 16f * unit, w * 0.34f, h - 4f * unit, w * 0.52f, h - 8f * unit)
        cubicTo(w * 0.70f, h - 12f * unit, w * 0.86f, h - 5f * unit, w, h - 10f * unit)
        lineTo(w, h)
        close()
    }
    drawPath(
        path = drift,
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = alpha), Color(0xFFE4F1FF).copy(alpha = alpha)),
            startY = h - 16f * unit,
            endY = h
        )
    )
}

private fun DrawScope.drawIcicleCluster(w: Float, unit: Float) {
    data class Icicle(val x: Float, val width: Float, val length: Float)
    val list = listOf(
        Icicle(w - 74f * unit, 10f * unit, 26f * unit),
        Icicle(w - 56f * unit, 8f * unit, 38f * unit),
        Icicle(w - 40f * unit, 11f * unit, 22f * unit),
        Icicle(w - 22f * unit, 9f * unit, 32f * unit)
    )
    list.forEach { ic ->
        val left = ic.x - ic.width / 2f
        val path = Path().apply {
            moveTo(left, 0f)
            lineTo(left + ic.width, 0f)
            quadraticBezierTo(left + ic.width * 0.55f, ic.length * 0.55f, ic.x, ic.length)
            quadraticBezierTo(left + ic.width * 0.3f, ic.length * 0.45f, left, 0f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                listOf(Color.White, Color(0xFFC6ECFF), Color(0xFF7FD4FA)),
                startY = 0f,
                endY = ic.length
            )
        )
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(left + ic.width * 0.32f, 2f * unit),
            end = Offset(ic.x - ic.width * 0.05f, ic.length * 0.62f),
            strokeWidth = 1.4f * unit,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCandyCaneScaled(left: Float, top: Float, sizePx: Float) {
    val k = sizePx / 100f
    fun x(v: Float) = left + v * k
    fun y(v: Float) = top + v * k
    val points = ArrayList<Pair<Float, Float>>()
    var py = 94f
    while (py > 42f) {
        points.add(34f to py)
        py -= 2f
    }
    val cx = 55f
    val cy = 42f
    val radius = 21f
    var angle = PI
    while (angle >= 0.0) {
        points.add((cx + cos(angle) * radius).toFloat() to (cy - sin(angle) * radius).toFloat())
        angle -= 0.14
    }
    var tailY = cy
    while (tailY < 58f) {
        points.add((cx + radius) to tailY)
        tailY += 2f
    }
    val strokeWidth = 12f * k
    val chunk = 7
    var index = 0
    while (index < points.size - 1) {
        val endIndex = min(points.size - 1, index + chunk)
        val red = (index / chunk) % 2 == 0
        val path = Path().apply {
            moveTo(x(points[index].first), y(points[index].second))
            for (j in index + 1..endIndex) {
                lineTo(x(points[j].first), y(points[j].second))
            }
        }
        drawPath(
            path = path,
            color = if (red) Color(0xFFE11D38) else SnowWhite,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        index = endIndex
    }
}

private fun roundedRectPerimeterPoint(
    t: Float,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    radius: Float
): Pair<Float, Float> {
    val rw = max(0f, width - 2f * radius)
    val rh = max(0f, height - 2f * radius)
    val arc = (PI / 2.0 * radius).toFloat()
    val perimeter = 2f * rw + 2f * rh + 4f * arc
    if (perimeter <= 0f) return left to top
    var d = (((t % 1f) + 1f) % 1f) * perimeter
    if (d < rw) return (left + radius + d) to top
    d -= rw
    if (d < arc && arc > 0f) {
        val a = -PI / 2.0 + (d / arc) * (PI / 2.0)
        return (left + width - radius + cos(a) * radius).toFloat() to
            (top + radius + sin(a) * radius).toFloat()
    }
    d -= arc
    if (d < rh) return (left + width) to (top + radius + d)
    d -= rh
    if (d < arc && arc > 0f) {
        val a = (d / arc) * (PI / 2.0)
        return (left + width - radius + cos(a) * radius).toFloat() to
            (top + height - radius + sin(a) * radius).toFloat()
    }
    d -= arc
    if (d < rw) return (left + width - radius - d) to (top + height)
    d -= rw
    if (d < arc && arc > 0f) {
        val a = PI / 2.0 + (d / arc) * (PI / 2.0)
        return (left + radius + cos(a) * radius).toFloat() to
            (top + height - radius + sin(a) * radius).toFloat()
    }
    d -= arc
    if (d < rh) return left to (top + height - radius - d)
    d -= rh
    val a = PI + (if (arc > 0f) (d / arc) * (PI / 2.0) else 0.0)
    return (left + radius + cos(a) * radius).toFloat() to
        (top + radius + sin(a) * radius).toFloat()
}

private fun DrawScope.drawCardGarland(
    w: Float,
    h: Float,
    unit: Float,
    phase: Float
) {
    val inset = 3f * unit
    val radius = 16f * unit
    val left = inset
    val top = inset
    val width = w - inset * 2f
    val height = h - inset * 2f
    // Провод по контуру карточки.
    drawRoundRect(
        color = Color(0xFF3B4664).copy(alpha = 0.28f),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(width = 1.4f * unit)
    )
    val perimeter = 2f * (width + height)
    val count = (perimeter / (30f * unit)).toInt().coerceIn(8, 28)
    val twoPi = (PI * 2.0).toFloat()
    for (i in 0 until count) {
        val t = i / count.toFloat()
        val (bx, by) = roundedRectPerimeterPoint(t, left, top, width, height, radius)
        val color = GarlandPalette[i % GarlandPalette.size]
        val shimmer = 0.5f + 0.5f * ((sin(phase * twoPi * 2f + i * 1.05f) + 1f) / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = 0.42f * shimmer), color.copy(alpha = 0f)),
                center = Offset(bx, by),
                radius = 8f * unit
            ),
            radius = 8f * unit,
            center = Offset(bx, by)
        )
        drawCircle(
            color = if (shimmer > 0.72f) Color.White else color,
            radius = 2.5f * unit,
            center = Offset(bx, by)
        )
        drawCircle(
            color = color.copy(alpha = 0.95f),
            radius = 3.6f * unit,
            center = Offset(bx, by),
            style = Stroke(width = 1.2f * unit)
        )
    }
}
