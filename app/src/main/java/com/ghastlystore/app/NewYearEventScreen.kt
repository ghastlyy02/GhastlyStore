package com.ghastlystore.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// ------------------------------------------------------------ новогодние награды

/** Обводки аватарки из новогоднего ивента. */
enum class NyOutline(val id: String, val title: String) {
    NONE("none", "Без обводки"),
    ICE("ice", "Базовая ледяная обводка"),
    CANDY("candy", "Красно-белый леденец со снежком"),
    GARLAND_PRO("garland_pro", "Сияющая гирлянда Pro");

    companion object {
        fun from(raw: String): NyOutline =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: NONE
    }
}

/** Аксессуары к аватарке из новогоднего ивента. */
enum class NyAccessory(val id: String, val title: String) {
    NONE("none", "Без аксессуара"),
    ICICLE("icicle", "Сосулька рядом с аватаркой"),
    HAT("hat", "Новогодняя шапка"),
    GARLAND("garland", "Гирлянда"),
    CANDY_CANE("candy_cane", "Карамельный леденец-трость"),
    ROYAL_SANTA("royal_santa", "Королевский колпак Санты");

    companion object {
        fun from(raw: String): NyAccessory =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: NONE
    }
}

/** Живые фоны профиля из новогоднего ивента. */
enum class NyBackground(val id: String, val title: String) {
    NONE("none", "Без фона"),
    GARLAND_TOP("garland_top", "Фон с праздничной гирляндой"),
    WINTER_TALE_LIVE("winter_tale_live", "Зимняя сказка Live"),
    AURORA_TREES("aurora_trees", "Северное сияние и ёлки");

    companion object {
        fun from(raw: String): NyBackground =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: NONE
    }
}

/** Награда дня Адвент-календаря. */
sealed class NyReward {
    data class Tokens(val amount: Int) : NyReward()
    data class Outline(val outline: NyOutline) : NyReward()
    data class Accessory(val accessory: NyAccessory) : NyReward()
    data class Background(val background: NyBackground) : NyReward()
}

val NyReward.title: String
    get() = when (this) {
        is NyReward.Tokens -> "$amount снежинок-токенов"
        is NyReward.Outline -> outline.title
        is NyReward.Accessory -> accessory.title
        is NyReward.Background -> background.title
    }

val NyReward.itemId: String?
    get() = when (this) {
        is NyReward.Tokens -> null
        is NyReward.Outline -> "outline:${outline.id}"
        is NyReward.Accessory -> "acc:${accessory.id}"
        is NyReward.Background -> "bg:${background.id}"
    }

/** Товар Новогоднего ларька. */
data class NyShopItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val price: Int,
    val outline: NyOutline = NyOutline.NONE,
    val accessory: NyAccessory = NyAccessory.NONE,
    val background: NyBackground = NyBackground.NONE
)

val NY_SHOP_BACKGROUNDS = listOf(
    NyShopItem(
        id = "bg:winter_tale_live",
        title = "Зимняя сказка Live",
        subtitle = "Живой падающий снег, переливающаяся гирлянда и наряженные ёлки",
        price = 120,
        background = NyBackground.WINTER_TALE_LIVE
    ),
    NyShopItem(
        id = "bg:aurora_trees",
        title = "Северное сияние и ёлки",
        subtitle = "Переливающееся сияние над заснеженными ёлками",
        price = 100,
        background = NyBackground.AURORA_TREES
    )
)

val NY_SHOP_OUTLINES = listOf(
    NyShopItem(
        id = "outline:candy",
        title = "Красно-белый леденец со снежком",
        subtitle = "Витая красно-белая обводка с пушистым снежным слоем сверху",
        price = 150,
        outline = NyOutline.CANDY
    ),
    NyShopItem(
        id = "outline:garland_pro",
        title = "Сияющая гирлянда Pro",
        subtitle = "Переливающиеся огоньки по всему контуру аватарки",
        price = 130,
        outline = NyOutline.GARLAND_PRO
    )
)

val NY_SHOP_ACCESSORIES = listOf(
    NyShopItem(
        id = "acc:candy_cane",
        title = "Карамельный леденец-трость",
        subtitle = "Полосатая трость рядом с аватаркой",
        price = 90,
        accessory = NyAccessory.CANDY_CANE
    ),
    NyShopItem(
        id = "acc:royal_santa",
        title = "Королевский колпак Санты",
        subtitle = "Большой праздничный колпак с золотой короной и помпоном",
        price = 110,
        accessory = NyAccessory.ROYAL_SANTA
    )
)

val NY_SHOP_ITEMS = NY_SHOP_BACKGROUNDS + NY_SHOP_OUTLINES + NY_SHOP_ACCESSORIES

/** Текущий образ пользователя: выбранные обводка, аксессуар и фон. */
data class NyLook(
    val outline: NyOutline = NyOutline.NONE,
    val accessory: NyAccessory = NyAccessory.NONE,
    val background: NyBackground = NyBackground.NONE
)

/**
 * Глобальное хранилище выбранных новогодних косметических предметов.
 * CookieAvatar сам смотрит сюда по нику, поэтому обводки и аксессуары
 * появляются сразу в профиле, постах, комментариях и мессенджере.
 */
object NyCosmeticsStore {
    private val looks = mutableStateMapOf<String, NyLook>()
    private var selfKeys: Set<String> = emptySet()

    fun normalize(name: String): String =
        name.trim().removePrefix("@").lowercase(Locale.ROOT)

    fun bindSelf(
        vararg names: String,
        outline: NyOutline,
        accessory: NyAccessory,
        background: NyBackground
    ) {
        selfKeys.forEach { looks.remove(it) }
        val keys = names.map { normalize(it) }.filter { it.isNotBlank() }.toSet()
        selfKeys = keys
        val look = NyLook(outline = outline, accessory = accessory, background = background)
        keys.forEach { looks[it] = look }
    }

    fun of(name: String): NyLook {
        val key = normalize(name)
        if (key.isEmpty()) return NyLook()
        return looks[key] ?: NyLook()
    }
}

// ------------------------------------------------------------ Адвент-календарь

private val NY_ADVENT_POOL = listOf(
    NyReward.Tokens(5),
    NyReward.Outline(NyOutline.CANDY),
    NyReward.Accessory(NyAccessory.CANDY_CANE),
    NyReward.Tokens(8),
    NyReward.Background(NyBackground.WINTER_TALE_LIVE),
    NyReward.Accessory(NyAccessory.ICICLE),
    NyReward.Tokens(10),
    NyReward.Outline(NyOutline.GARLAND_PRO),
    NyReward.Accessory(NyAccessory.ROYAL_SANTA),
    NyReward.Tokens(12),
    NyReward.Background(NyBackground.AURORA_TREES),
    NyReward.Accessory(NyAccessory.HAT),
    NyReward.Tokens(15),
    NyReward.Outline(NyOutline.ICE),
    NyReward.Background(NyBackground.GARLAND_TOP),
    NyReward.Accessory(NyAccessory.GARLAND),
    NyReward.Tokens(7),
    NyReward.Tokens(9),
    NyReward.Tokens(11),
    NyReward.Tokens(14),
    NyReward.Tokens(18)
)

data class NyAdventDay(
    val index: Int,
    val date: LocalDate,
    val reward: NyReward,
    val key: String
)

/** Награда конкретной даты: пул плавно сдвигается каждую неделю. */
private fun nyAdventRewardFor(date: LocalDate): NyReward {
    val anchor = if (date.monthValue == 1) {
        LocalDate.of(date.year - 1, 12, 1)
    } else {
        LocalDate.of(date.year, 12, 1)
    }
    val daysSince = ChronoUnit.DAYS.between(anchor, date).coerceAtLeast(0L)
    val weekIndex = (daysSince / 7L).toInt()
    val dayInWeek = (daysSince % 7L).toInt()
    val offset = (weekIndex * 5) % NY_ADVENT_POOL.size
    return NY_ADVENT_POOL[(offset + dayInWeek) % NY_ADVENT_POOL.size]
}

/**
 * Семь дней текущей недели, отсчитываемой от 1 декабря.
 * Награды сдвигаются каждую новую неделю до Нового года и до 8 января.
 */
fun currentNyAdventWeek(today: LocalDate = LocalDate.now()): List<NyAdventDay> {
    val anchor = if (today.monthValue == 1) {
        LocalDate.of(today.year - 1, 12, 1)
    } else {
        LocalDate.of(today.year, 12, 1)
    }
    val daysSince = ChronoUnit.DAYS.between(anchor, today).coerceAtLeast(0L)
    val weekIndex = (daysSince / 7L).toInt().coerceAtLeast(0)
    val weekStart = anchor.plusDays(weekIndex * 7L)
    return (0 until 7).map { index ->
        val date = weekStart.plusDays(index.toLong())
        NyAdventDay(
            index = index,
            date = date,
            reward = nyAdventRewardFor(date),
            key = "ny:${date.year}:${date.dayOfYear}"
        )
    }
}

/**
 * Видимая сетка Адвент-календаря: открытые прошлые окошки + все дни
 * начиная с сегодняшнего до Нового года (в январе — до конца ивента).
 */
private fun nyAdventCountdownDays(
    today: LocalDate,
    claimedKeys: Set<String>
): List<NyAdventDay> {
    val end = if (today.monthValue == 1) {
        LocalDate.of(today.year, 1, 8)
    } else {
        LocalDate.of(today.year, 12, 31)
    }
    val list = mutableListOf<NyAdventDay>()
    // Открытые прошлые дни текущей недели показываем как трофеи с галочкой.
    val week = currentNyAdventWeek(today)
    week.forEach { day ->
        if (day.date.isBefore(today) && claimedKeys.contains(day.key)) {
            list += day
        }
    }
    if (!today.isAfter(end)) {
        var date = today
        var index = list.size
        while (!date.isAfter(end)) {
            list += NyAdventDay(
                index = index,
                date = date,
                reward = nyAdventRewardFor(date),
                key = "ny:${date.year}:${date.dayOfYear}"
            )
            date = date.plusDays(1)
            index++
        }
    }
    return list
}

private fun nyMillisUntilMidnight(): Long {
    val now = LocalDateTime.now()
    val next = now.toLocalDate().plusDays(1).atStartOfDay()
    return ChronoUnit.MILLIS.between(now, next).coerceAtLeast(0L)
}

private fun formatNyCountdown(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds)
}

fun nyAdventDayAvailable(date: LocalDate, today: LocalDate = LocalDate.now()): Boolean {
    if (date.isAfter(today)) return false
    val year = if (today.monthValue == 1) today.year else today.year + 1
    val end = LocalDate.of(year, 1, 8)
    return !date.isAfter(end) && isNewYearEventActive(today)
}

private val NyDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale("ru"))

// ------------------------------------------------------------ живой фон профиля

private val NyGarlandColors = listOf(
    Color(0xFFFF5A6E),
    Color(0xFFFFD54F),
    Color(0xFF5BE37D),
    Color(0xFF5AB8FF),
    Color(0xFFFF8AE2)
)

/**
 * Живой новогодний фон для шапки профиля и превью.
 * В светлой теме палитра пастельная, в тёмной — глубокая синяя,
 * чтобы текст onSurface оставался читаемым.
 */
@Composable
fun NewYearBackgroundArt(
    background: NyBackground,
    modifier: Modifier = Modifier
) {
    if (background == NyBackground.NONE) return
    val transition = rememberInfiniteTransition(label = "nyBackground")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "nyBackgroundPhase"
    )
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Canvas(modifier = modifier) {
        val w = this.size.width
        val h = this.size.height
        if (w <= 0f || h <= 0f) return@Canvas
        when (background) {
            NyBackground.GARLAND_TOP -> drawNyGarlandTopBackground(w, h, phase, dark)
            NyBackground.WINTER_TALE_LIVE -> drawNyWinterTaleBackground(w, h, phase, dark)
            NyBackground.AURORA_TREES -> drawNyAuroraBackground(w, h, phase, dark)
            NyBackground.NONE -> Unit
        }
    }
}

private fun DrawScope.drawNyGarlandTopBackground(
    w: Float,
    h: Float,
    phase: Float,
    dark: Boolean
) {
    val unit = 1.dp.toPx()
    drawRect(
        brush = Brush.verticalGradient(
            if (dark) listOf(Color(0xFF0D1D3B), Color(0xFF1A2E58))
            else listOf(Color(0xFFE4F0FF), Color(0xFFF5F0FF)),
            startY = 0f,
            endY = h
        )
    )
    drawNySnowDrifts(w, h, unit, dark, heightFrac = 0.10f)
    drawNyGarland(w, h, unit, phase, dark, bulbCount = 12)
    drawNySnowfall(w, h, phase, unit, count = 16, alphaScale = if (dark) 0.9f else 0.7f)
    drawNySparkle(w * 0.12f, h * 0.46f, 5f * unit, Color.White.copy(alpha = 0.7f))
    drawNySparkle(w * 0.86f, h * 0.54f, 4f * unit, Color.White.copy(alpha = 0.6f))
}

private fun DrawScope.drawNyWinterTaleBackground(
    w: Float,
    h: Float,
    phase: Float,
    dark: Boolean
) {
    val unit = 1.dp.toPx()
    drawRect(
        brush = Brush.verticalGradient(
            if (dark) listOf(Color(0xFF07152E), Color(0xFF10264D), Color(0xFF1B3766))
            else listOf(Color(0xFFC9E2FF), Color(0xFFDDEBFF), Color(0xFFF4F9FF)),
            startY = 0f,
            endY = h
        )
    )
    // Луна с мягким сиянием.
    val moon = Offset(w * 0.82f, h * 0.24f)
    val moonR = min(w, h) * 0.32f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                Color.White.copy(alpha = if (dark) 0.38f else 0.55f),
                Color.White.copy(alpha = 0f)
            ),
            center = moon,
            radius = moonR
        ),
        radius = moonR,
        center = moon
    )
    drawCircle(
        Color.White.copy(alpha = if (dark) 0.9f else 0.82f),
        radius = min(w, h) * 0.065f,
        center = moon
    )
    // Переливающаяся гирлянда сверху.
    drawNyGarland(w, h, unit, phase, dark, bulbCount = 10)
    // Наряженные ёлки внизу.
    val treeH = min(h * 0.52f, w * 0.36f)
    drawNyTinyTree(w * 0.16f, h + 3f * unit, treeH * 0.78f, unit, dark, phase)
    drawNyTinyTree(w * 0.50f, h + 3f * unit, treeH, unit, dark, phase)
    drawNyTinyTree(w * 0.84f, h + 3f * unit, treeH * 0.72f, unit, dark, phase)
    drawNySnowDrifts(w, h, unit, dark, heightFrac = 0.08f)
    // Живой падающий снег.
    drawNySnowfall(w, h, phase, unit, count = 34, alphaScale = 0.95f, speedScale = 1.35f)
}

private fun DrawScope.drawNyAuroraBackground(
    w: Float,
    h: Float,
    phase: Float,
    dark: Boolean
) {
    val unit = 1.dp.toPx()
    drawRect(
        brush = Brush.verticalGradient(
            if (dark) listOf(Color(0xFF061026), Color(0xFF0F2247), Color(0xFF18325F))
            else listOf(Color(0xFFD7DCFF), Color(0xFFE6EEFF), Color(0xFFF3F8FF)),
            startY = 0f,
            endY = h
        )
    )
    // Звёзды.
    val twoPi = (PI * 2.0).toFloat()
    for (i in 0 until 14) {
        val sx = ((i * 173 + 41) % 100) / 100f * w
        val sy = ((i * 97 + 23) % 55) / 100f * h
        val twinkle = 0.45f + 0.55f * ((sin((phase * twoPi * 2f + i * 1.1f).toDouble()) + 1.0) / 2.0).toFloat()
        drawNySparkle(sx, sy, (2.5f + (i % 3) * 1.2f) * unit, Color.White.copy(alpha = twinkle * if (dark) 0.9f else 0.75f))
    }
    // Северное сияние: несколько волнистых полупрозрачных лент.
    val bands = listOf(
        Triple(Color(0xFF5BE37D), 0.28f, 1.0f),
        Triple(Color(0xFF5AB8FF), 0.40f, 0.82f),
        Triple(Color(0xFFC084FC), 0.22f, 0.7f)
    )
    bands.forEachIndexed { index, (color, baseFrac, strength) ->
        val centerY = h * baseFrac
        val amp = h * 0.07f
        val bandH = h * 0.20f
        val path = Path()
        val steps = 40
        for (step in 0..steps) {
            val t = step / steps.toFloat()
            val x = t * w
            val y = centerY + sin((t * twoPi * 1.5f + phase * twoPi + index * 1.3f).toDouble()).toFloat() * amp
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        for (step in steps downTo 0) {
            val t = step / steps.toFloat()
            val x = t * w
            val y = centerY + sin((t * twoPi * 1.5f + phase * twoPi + index * 1.3f).toDouble()).toFloat() * amp +
                bandH * (0.75f + 0.25f * sin((t * twoPi * 2f + index).toDouble()).toFloat())
            path.lineTo(x, y)
        }
        path.close()
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                listOf(
                    color.copy(alpha = (if (dark) 0.46f else 0.30f) * strength),
                    color.copy(alpha = 0f)
                ),
                startY = centerY - amp,
                endY = centerY + bandH
            )
        )
    }
    // Заснеженные ёлки на переднем плане.
    val treeH = min(h * 0.48f, w * 0.32f)
    drawNyTinyTree(w * 0.22f, h + 3f * unit, treeH * 0.85f, unit, dark, phase)
    drawNyTinyTree(w * 0.66f, h + 3f * unit, treeH, unit, dark, phase)
    drawNySnowDrifts(w, h, unit, dark, heightFrac = 0.11f)
    drawNySnowfall(w, h, phase, unit, count = 18, alphaScale = if (dark) 0.85f else 0.65f)
}

// ------------------------------------------------------------ помощники отрисовки

private fun DrawScope.drawNySparkle(cx: Float, cy: Float, r: Float, color: Color) {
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

private fun DrawScope.drawNySnowfall(
    w: Float,
    h: Float,
    phase: Float,
    unit: Float,
    count: Int,
    alphaScale: Float,
    speedScale: Float = 1f
) {
    val twoPi = (PI * 2.0).toFloat()
    for (index in 0 until count) {
        val seedX = ((index * 618_033 + 97) % 1000) / 1000f
        val speed = (0.55f + ((index * 37) % 60) / 100f) * speedScale
        val progress = (phase * speed + ((index * 131) % 100) / 100f) % 1f
        val drift = sin((phase * twoPi * (1f + (index % 4) * 0.35f) + index * 1.27f).toDouble()).toFloat() *
            (4f + (index % 5) * 2f) * unit
        val rawX = seedX * w + drift
        val fx = ((rawX % w) + w) % w
        val fy = progress * (h + 16f * unit) - 8f * unit
        val radius = (1.2f + ((index * 17) % 7) * 0.42f) * unit
        val baseAlpha = (0.35f + ((index * 23) % 50) / 100f) * alphaScale
        val edge = min(1f, progress * 8f) * min(1f, (1f - progress) * 5f)
        val alpha = (baseAlpha * edge).coerceIn(0f, 0.9f)
        if (alpha > 0.02f) {
            drawCircle(Color.White.copy(alpha = alpha), radius, Offset(fx, fy))
        }
    }
}

private fun DrawScope.drawNySnowDrifts(
    w: Float,
    h: Float,
    unit: Float,
    dark: Boolean,
    heightFrac: Float
) {
    val driftH = h * heightFrac
    val drift = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h - driftH * 0.55f)
        cubicTo(w * 0.20f, h - driftH * 1.05f, w * 0.38f, h - driftH * 0.18f, w * 0.56f, h - driftH * 0.55f)
        cubicTo(w * 0.74f, h - driftH * 0.90f, w * 0.88f, h - driftH * 0.25f, w, h - driftH * 0.50f)
        lineTo(w, h)
        close()
    }
    drawPath(
        path = drift,
        brush = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (dark) 0.90f else 0.88f),
                Color(0xFFDCEEFF).copy(alpha = if (dark) 0.82f else 0.80f)
            ),
            startY = h - driftH,
            endY = h
        )
    )
}

private fun DrawScope.drawNyGarland(
    w: Float,
    h: Float,
    unit: Float,
    phase: Float,
    dark: Boolean,
    bulbCount: Int
) {
    val swags = max(3, (w / (95f * unit)).toInt())
    val top = 3f * unit
    val drop = min(30f * unit, h * 0.18f)
    fun wireY(t: Float): Float = top + abs(sin((t * PI * swags).toDouble())).toFloat() * drop
    val wire = Path().apply {
        for (step in 0..96) {
            val t = step / 96f
            val px = t * w
            val py = wireY(t)
            if (step == 0) moveTo(px, py) else lineTo(px, py)
        }
    }
    drawPath(
        path = wire,
        color = Color(0xFF3B4664).copy(alpha = if (dark) 0.85f else 0.65f),
        style = Stroke(width = 1.6f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    val colors = NyGarlandColors
    val count = bulbCount.coerceIn(4, 24)
    val twoPi = (PI * 2.0).toFloat()
    for (i in 0 until count) {
        val t = (i + 0.5f) / count
        val bx = t * w
        val by = wireY(t) + 4f * unit
        val mix = ((sin((phase * twoPi + i * 0.83f).toDouble()) + 1.0) / 2.0).toFloat()
        val color = lerp(colors[i % colors.size], colors[(i + 2) % colors.size], mix)
        val shimmer = 0.6f + 0.4f * mix
        val glowR = 9f * unit
        drawCircle(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = 0.45f * shimmer), color.copy(alpha = 0f)),
                center = Offset(bx, by),
                radius = glowR
            ),
            radius = glowR,
            center = Offset(bx, by)
        )
        drawRoundRect(
            color = Color(0xFF2E3650),
            topLeft = Offset(bx - 2f * unit, by - 5f * unit),
            size = Size(4f * unit, 3f * unit),
            cornerRadius = CornerRadius(1.2f * unit, 1.2f * unit)
        )
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.9f * shimmer), color, color.copy(alpha = 0.8f)),
                center = Offset(bx - 0.8f * unit, by - 0.5f * unit),
                radius = 4.5f * unit
            ),
            topLeft = Offset(bx - 3f * unit, by - 2.6f * unit),
            size = Size(6f * unit, 7f * unit)
        )
    }
}

private fun DrawScope.drawNyTinyTree(
    cx: Float,
    baseY: Float,
    height: Float,
    unit: Float,
    dark: Boolean,
    phase: Float
) {
    val width = height * 0.58f
    val trunkW = width * 0.14f
    drawRoundRect(
        color = if (dark) Color(0xFF3A2A22) else Color(0xFF8D5524),
        topLeft = Offset(cx - trunkW / 2f, baseY - height * 0.18f),
        size = Size(trunkW, height * 0.20f),
        cornerRadius = CornerRadius(2f * unit, 2f * unit)
    )
    for (i in 0 until 3) {
        val tierBottom = baseY - height * (0.12f + 0.24f * i)
        val tierTop = tierBottom - height * 0.40f
        val spread = width * (0.5f - 0.12f * i)
        val tier = Path().apply {
            moveTo(cx, tierTop)
            lineTo(cx - spread, tierBottom)
            lineTo(cx + spread, tierBottom)
            close()
        }
        drawPath(
            path = tier,
            brush = Brush.verticalGradient(
                if (dark) listOf(Color(0xFF1FA14F), Color(0xFF0F6B34))
                else listOf(Color(0xFF2DB463), Color(0xFF14833F)),
                startY = tierTop,
                endY = tierBottom
            )
        )
        val snow = Path().apply {
            moveTo(cx, tierTop)
            lineTo(cx - spread * 0.55f, tierTop + (tierBottom - tierTop) * 0.55f)
            quadraticBezierTo(
                cx,
                tierTop + (tierBottom - tierTop) * 0.42f,
                cx + spread * 0.55f,
                tierTop + (tierBottom - tierTop) * 0.55f
            )
            close()
        }
        drawPath(snow, Color.White.copy(alpha = 0.75f))
    }
    // Макушка-звезда и игрушки.
    drawNySparkle(cx, baseY - height, 4.5f * unit, Color(0xFFFFD54F))
    val ornamentColors = listOf(Color(0xFFEF4444), Color(0xFFFDE047), Color(0xFF60A5FA), Color(0xFFF472B6))
    val twinkle = 0.75f + 0.25f * sin((phase * 2.0 * PI).toFloat())
    for (i in 0 until 4) {
        val oy = baseY - height * (0.20f + 0.16f * i)
        val ox = cx + (if (i % 2 == 0) -1f else 1f) * width * (0.18f - 0.02f * i)
        drawCircle(
            color = ornamentColors[i % ornamentColors.size].copy(alpha = twinkle),
            radius = 2.2f * unit,
            center = Offset(ox, oy)
        )
    }
}

// ------------------------------------------------------------ косметика аватарки

/**
 * Новогодняя обводка вокруг формы аватарки.
 * Вызывается из CookieAvatar внутри Canvas в повёрнутой системе координат.
 */
fun DrawScope.drawNyAvatarOutline(
    outline: NyOutline,
    shape: AvatarShapeKind,
    phase: Float
) {
    if (outline == NyOutline.NONE) return
    val full = this.size
    val minSide = full.minDimension
    val center = Offset(full.width / 2f, full.height / 2f)
    val ringInset = minSide * 0.03f
    val ringPath = avatarShapePath(full, shape, 0f, inset = ringInset)
    val strokeW = minSide * 0.075f
    val twoPi = (PI * 2.0).toFloat()
    when (outline) {
        NyOutline.ICE -> {
            val brush = Brush.sweepGradient(
                0.0f to Color(0xFFBDEBFF),
                0.33f to Color.White,
                0.66f to Color(0xFF6EC8F5),
                1.0f to Color(0xFFBDEBFF),
                center = center
            )
            drawPath(
                path = ringPath,
                brush = brush,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            for (i in 0 until 6) {
                val angle = (i / 6f) * twoPi + phase * twoPi
                val r = minSide * 0.455f
                drawNySparkle(
                    cx = center.x + cos(angle.toDouble()).toFloat() * r,
                    cy = center.y + sin(angle.toDouble()).toFloat() * r,
                    r = minSide * 0.045f,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
        NyOutline.CANDY -> {
            // Белая основа, поверх — витые красные полосы.
            drawPath(
                path = ringPath,
                color = Color.White,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            val dash = minSide * 0.13f
            drawPath(
                path = ringPath,
                color = Color(0xFFE11D38),
                style = Stroke(
                    width = strokeW * 0.84f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        intervals = floatArrayOf(dash, dash),
                        phase = phase * dash * 2f
                    )
                )
            )
            drawPath(
                path = ringPath,
                color = Color.White.copy(alpha = 0.20f),
                style = Stroke(width = strokeW * 0.26f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Пушистый снежный слой сверху.
            val base = minSide / 2f - ringInset
            for (i in 0..7) {
                val angle = PI + (i / 7.0) * PI
                val px = center.x + cos(angle).toFloat() * base * 0.95f
                val py = center.y + sin(angle).toFloat() * base * 0.95f
                val puff = minSide * (0.058f + 0.018f * abs(sin((i * 1.7 + phase * 2.0))).toFloat())
                drawCircle(Color.White, puff, Offset(px, py))
                drawCircle(Color(0xFFDCEEFF), puff * 0.8f, Offset(px, py + puff * 0.28f))
                drawCircle(Color.White, puff * 0.68f, Offset(px, py + puff * 0.56f))
            }
            drawNySparkle(center.x - base * 0.62f, center.y - base * 0.78f, minSide * 0.05f, Color.White.copy(alpha = 0.9f))
        }
        NyOutline.GARLAND_PRO -> {
            drawPath(
                path = ringPath,
                color = Color(0xFF33405F).copy(alpha = 0.85f),
                style = Stroke(width = strokeW * 0.55f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            val colors = NyGarlandColors
            val count = 12
            val rOrbit = minSide * 0.44f
            for (i in 0 until count) {
                val angle = (i / count.toFloat()) * twoPi - PI.toFloat() / 2f
                val bx = center.x + cos(angle.toDouble()).toFloat() * rOrbit
                val by = center.y + sin(angle.toDouble()).toFloat() * rOrbit
                val col = colors[i % colors.size]
                val shimmer = 0.55f + 0.45f * ((sin((phase * twoPi * 2f + i * 1.1f).toDouble()) + 1.0) / 2.0).toFloat()
                val glowR = minSide * 0.085f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(col.copy(alpha = 0.5f * shimmer), col.copy(alpha = 0f)),
                        center = Offset(bx, by),
                        radius = glowR
                    ),
                    radius = glowR,
                    center = Offset(bx, by)
                )
                drawCircle(Color(0xFF2E3650), minSide * 0.04f, Offset(bx, by))
                drawCircle(col.copy(alpha = 0.95f), minSide * 0.034f, Offset(bx, by))
                drawCircle(
                    Color.White.copy(alpha = 0.85f * shimmer),
                    minSide * 0.016f,
                    Offset(bx - minSide * 0.008f, by - minSide * 0.008f)
                )
            }
        }
        NyOutline.NONE -> Unit
    }
}

/** Новогодний аксессуар поверх аватарки (не вращается вместе с формой). */
fun DrawScope.drawNyAvatarAccessory(
    accessory: NyAccessory,
    phase: Float
) {
    if (accessory == NyAccessory.NONE) return
    val full = this.size
    val s = full.minDimension
    if (s <= 0f) return
    val ox = (full.width - s) / 2f
    val oy = (full.height - s) / 2f
    val k = s / 100f
    when (accessory) {
        NyAccessory.ICICLE -> drawNyIcicleAccessory(ox, oy, k, phase)
        NyAccessory.HAT -> drawNySantaHat(ox, oy, k, royal = false)
        NyAccessory.ROYAL_SANTA -> drawNySantaHat(ox, oy, k, royal = true)
        NyAccessory.GARLAND -> drawNyGarlandAccessory(ox, oy, k, phase)
        NyAccessory.CANDY_CANE -> drawNyCandyCaneScaled(
            left = ox + 62f * k,
            top = oy + 40f * k,
            sizePx = 52f * k
        )
        NyAccessory.NONE -> Unit
    }
}

private fun DrawScope.drawNyIcicleAccessory(
    ox: Float,
    oy: Float,
    k: Float,
    phase: Float
) {
    val twoPi = (PI * 2.0).toFloat()
    val glow = 0.72f + 0.28f * sin((phase * twoPi).toDouble()).toFloat()
    data class Icicle(val cx: Float, val half: Float, val len: Float)
    val list = listOf(
        Icicle(77f, 6f, 30f),
        Icicle(85f, 5f, 44f),
        Icicle(93f, 4.5f, 26f)
    )
    list.forEach { ic ->
        val top = oy + 14f * k
        val left = ox + (ic.cx - ic.half) * k
        val path = Path().apply {
            moveTo(left, top)
            lineTo(ox + (ic.cx + ic.half) * k, top)
            quadraticBezierTo(
                ox + (ic.cx + ic.half * 0.55f) * k,
                oy + (14f + ic.len * 0.55f) * k,
                ox + ic.cx * k,
                oy + (14f + ic.len) * k
            )
            quadraticBezierTo(
                ox + (ic.cx - ic.half * 0.3f) * k,
                oy + (14f + ic.len * 0.45f) * k,
                left,
                top
            )
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                listOf(Color.White, Color(0xFFC6ECFF), Color(0xFF7FD4FA)),
                startY = top,
                endY = oy + (14f + ic.len) * k
            )
        )
        drawLine(
            color = Color.White.copy(alpha = 0.88f),
            start = Offset(ox + (ic.cx - ic.half * 0.25f) * k, oy + 18f * k),
            end = Offset(ox + ic.cx * k, oy + (14f + ic.len * 0.62f) * k),
            strokeWidth = 1.4f * k,
            cap = StrokeCap.Round
        )
    }
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(ox + 68f * k, oy + 8f * k),
        size = Size(30f * k, 8f * k),
        cornerRadius = CornerRadius(4f * k, 4f * k)
    )
    drawNySparkle(
        cx = ox + 68f * k,
        cy = oy + 34f * k,
        r = 4.5f * k,
        color = Color.White.copy(alpha = 0.85f * glow)
    )
}

private fun DrawScope.drawNySantaHat(
    ox: Float,
    oy: Float,
    k: Float,
    royal: Boolean
) {
    fun x(v: Float) = ox + v * k
    fun y(v: Float) = oy + v * k
    // Красный конус колпака.
    val cone = Path().apply {
        moveTo(x(22f), y(34f))
        cubicTo(x(28f), y(14f), x(48f), y(2f), x(66f), y(8f))
        cubicTo(x(78f), y(12f), x(82f), y(22f), x(80f), y(32f))
        cubicTo(x(62f), y(28f), x(42f), y(29f), x(22f), y(34f))
        close()
    }
    drawPath(
        path = cone,
        brush = Brush.linearGradient(
            listOf(Color(0xFFFF4D5E), Color(0xFFE11D38), Color(0xFFB3122A)),
            start = Offset(x(28f), y(8f)),
            end = Offset(x(80f), y(36f))
        )
    )
    // Светлая складка.
    drawPath(
        path = Path().apply {
            moveTo(x(30f), y(27f))
            cubicTo(x(34f), y(15f), x(46f), y(8f), x(58f), y(9f))
            cubicTo(x(47f), y(12f), x(38f), y(18f), x(35f), y(28f))
            close()
        },
        color = Color.White.copy(alpha = 0.26f)
    )
    // Королевская золотая корона на опушке.
    if (royal) {
        val crown = Path().apply {
            moveTo(x(24f), y(30f))
            lineTo(x(27f), y(16f))
            lineTo(x(36f), y(24f))
            lineTo(x(45f), y(12f))
            lineTo(x(54f), y(24f))
            lineTo(x(63f), y(16f))
            lineTo(x(66f), y(30f))
            close()
        }
        drawPath(
            path = crown,
            brush = Brush.verticalGradient(
                listOf(Color(0xFFFFE98A), Color(0xFFFFC837), Color(0xFFD99A0B)),
                startY = y(12f),
                endY = y(32f)
            )
        )
        drawCircle(Color(0xFFE11D38), 1.9f * k, Offset(x(45f), y(22f)))
        drawCircle(Color(0xFF5AB8FF), 1.7f * k, Offset(x(35f), y(27f)))
        drawCircle(Color(0xFF5BE37D), 1.7f * k, Offset(x(55f), y(27f)))
    }
    // Пушистая белая опушка.
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color.White, Color(0xFFE3EEFF)),
            startY = y(26f),
            endY = y(40f)
        ),
        topLeft = Offset(x(18f), y(26f)),
        size = Size(66f * k, 13f * k),
        cornerRadius = CornerRadius(6.5f * k, 6.5f * k)
    )
    val fluff = listOf(23f, 31f, 39f, 47f, 55f, 63f, 71f, 79f)
    fluff.forEachIndexed { index, fx ->
        drawCircle(
            color = if (index % 2 == 0) Color.White else Color(0xFFEAF2FF),
            radius = 3.7f * k,
            center = Offset(x(fx), y(28f))
        )
        drawCircle(Color(0xFFDCE8FF), radius = 3.3f * k, center = Offset(x(fx), y(37f)))
    }
    // Помпон.
    val tipX = if (royal) x(78f) else x(79f)
    val tipY = if (royal) y(12f) else y(10f)
    val pomR = (if (royal) 8.4f else 7.6f) * k
    drawCircle(Color(0x33101838), pomR, Offset(tipX, tipY + 1.5f * k))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White, Color(0xFFF2F7FF), Color(0xFFCFE0FF)),
            center = Offset(tipX - pomR * 0.25f, tipY - pomR * 0.3f),
            radius = pomR * 1.25f
        ),
        radius = pomR,
        center = Offset(tipX, tipY)
    )
    if (royal) {
        drawNySparkle(x(18f), y(22f), 4.5f * k, Color(0xFFFFE98A))
        drawNySparkle(x(86f), y(34f), 3.5f * k, Color.White.copy(alpha = 0.85f))
    }
}

private fun DrawScope.drawNyGarlandAccessory(
    ox: Float,
    oy: Float,
    k: Float,
    phase: Float
) {
    fun wireY(v: Float): Float {
        val t = (v - 8f) / 84f
        return oy + (18f + abs(sin((t * PI * 2.0).toDouble())).toFloat() * 18f) * k
    }
    fun px(v: Float) = ox + v * k
    val wire = Path().apply {
        for (step in 0..48) {
            val v = 8f + (step / 48f) * 84f
            val wx = px(v)
            val wy = wireY(v)
            if (step == 0) moveTo(wx, wy) else lineTo(wx, wy)
        }
    }
    drawPath(
        path = wire,
        color = Color(0xFF3B4664).copy(alpha = 0.78f),
        style = Stroke(width = 2.2f * k, cap = StrokeCap.Round)
    )
    val colors = NyGarlandColors
    val twoPi = (PI * 2.0).toFloat()
    for (index in 0 until 6) {
        val v = 8f + ((index + 0.5f) / 6f) * 84f
        val bx = px(v)
        val by = wireY(v) + 4.5f * k
        val color = colors[index % colors.size]
        val shimmer = 0.55f + 0.45f * ((sin((phase * twoPi * 2f + index * 0.9f).toDouble()) + 1.0) / 2.0).toFloat()
        val glowR = 11f * k
        drawCircle(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = 0.42f * shimmer), color.copy(alpha = 0f)),
                center = Offset(bx, by),
                radius = glowR
            ),
            radius = glowR,
            center = Offset(bx, by)
        )
        drawRoundRect(
            color = Color(0xFF2E3650),
            topLeft = Offset(bx - 2f * k, by - 6f * k),
            size = Size(4f * k, 3f * k),
            cornerRadius = CornerRadius(1.2f * k, 1.2f * k)
        )
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.85f * shimmer), color, color.copy(alpha = 0.82f)),
                center = Offset(bx - 1f * k, by),
                radius = 5.5f * k
            ),
            topLeft = Offset(bx - 3.6f * k, by - 2.6f * k),
            size = Size(7.2f * k, 8.4f * k)
        )
    }
}

private fun DrawScope.drawNyCandyCaneScaled(
    left: Float,
    top: Float,
    sizePx: Float
) {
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
            color = if (red) Color(0xFFE11D38) else Color.White,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        index = endIndex
    }
    drawNySparkle(x(84f), y(24f), 5f * k, Color.White.copy(alpha = 0.85f))
}

// ------------------------------------------------------------ экран ивента

@Composable
fun NewYearEventScreen(state: StoreState) {
    var tab by remember { mutableStateOf(0) }
    var tryOn by remember { mutableStateOf<NyShopItem?>(null) }
    val scroll = rememberScrollState()
    LaunchedEffect(tab) { scroll.scrollTo(0) }

    Dialog(
        onDismissRequest = { state.nyEventOpen = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .verticalScroll(scroll)
                        .padding(horizontal = 16.dp)
                        .padding(top = 14.dp, bottom = 40.dp)
                ) {
                    // Шапка с кнопкой закрытия и счётчиком снежинок.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(42.dp)
                                .springClick { state.nyEventOpen = false }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Закрыть",
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Новогодний ивент",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Снежинки за вход, посты, отзывы и Адвент",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF16325C),
                            contentColor = Color(0xFFEAF4FF)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SnowflakeTokenReward(size = 22.dp)
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = state.nyTokens.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Уютная зимняя сцена с парящим Гастли в колпаке.
                    NewYearGhastlyStage(height = 236.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Гастли поздравляет!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Нажми на Гастли — он скажет пожелание",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NyTabPill(
                            title = "Адвент-календарь",
                            selected = tab == 0,
                            modifier = Modifier.weight(1f)
                        ) { tab = 0 }
                        NyTabPill(
                            title = "Новогодний ларёк",
                            selected = tab == 1,
                            modifier = Modifier.weight(1f)
                        ) { tab = 1 }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (tab == 0) {
                        NyAdventSection(state)
                    } else {
                        NyShopSection(state, onTryOn = { tryOn = it })
                    }
                }

                tryOn?.let { item ->
                    NyTryOnOverlay(
                        state = state,
                        item = item,
                        onDismiss = { tryOn = null }
                    )
                }
            }
        }
    }
}

@Composable
private fun NyTabPill(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.springClick(onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun NyAdventSection(state: StoreState) {
    val today = LocalDate.now()
    val active = isNewYearEventActive(today)
    val days = nyAdventCountdownDays(today, state.nyAdventClaimed)
    val countdownMs by produceState(initialValue = nyMillisUntilMidnight()) {
        while (true) {
            value = nyMillisUntilMidnight()
            delay(500)
        }
    }
    val countdown = formatNyCountdown(countdownMs)
    var celebrationReward by remember { mutableStateOf<NyReward?>(null) }
    var celebrationDate by remember { mutableStateOf(today) }
    var celebrationVisible by remember { mutableStateOf(false) }
    LaunchedEffect(celebrationVisible) {
        if (celebrationVisible) {
            delay(3200)
            celebrationVisible = false
        }
    }
    val transition = rememberInfiniteTransition(label = "adventBackdrop")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "adventBackdropPhase"
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF8E1C24), Color(0xFFB71C1C))
                    )
                )
        ) {
            // Полотно календаря: падающий снег, гирлянда и еловые ветки.
            Box(modifier = Modifier.fillMaxWidth()) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawAdventBackdrop(phase)
                }
                TopGarlandBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    bulbCount = 15,
                    height = 26.dp
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 42.dp, bottom = 18.dp)
                ) {
                    Text(
                        text = "Адвент-календарь",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFFF4D6)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Открывай по одному окошку каждый день до Нового года. Каждую неделю — новые подарки!",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFE6C7).copy(alpha = 0.86f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x40000000),
                        contentColor = Color(0xFFFFE9A8),
                        border = BorderStroke(1.dp, Color(0x66FFD54F))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⏳ До нового окошка",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFE6C7)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = countdown,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFE082)
                            )
                        }
                    }
                    if (!active) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0x33FFFFFF),
                            contentColor = Color.White,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Ивент завершился 8 января. До встречи в декабре!",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    days.chunked(4).forEach { rowDays ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowDays.forEach { day ->
                                val claimed = state.nyAdventClaimed.contains(day.key)
                                val rewardItem = nyRewardShopItem(day.reward)
                                val rewardEquipped = when (val reward = day.reward) {
                                    is NyReward.Outline -> state.nyOutline == reward.outline
                                    is NyReward.Accessory -> state.nyAccessory == reward.accessory
                                    is NyReward.Background -> state.nyBackground == reward.background
                                    is NyReward.Tokens -> false
                                }
                                NyAdventDoor(
                                    day = day,
                                    today = today,
                                    claimed = claimed,
                                    active = active,
                                    rewardEquipped = rewardEquipped,
                                    rewardItem = rewardItem,
                                    countdown = countdown,
                                    onOpen = {
                                        state.claimNyAdventReward(day.key, day.reward)
                                        celebrationReward = day.reward
                                        celebrationDate = day.date
                                        celebrationVisible = true
                                    },
                                    onEquipToggle = {
                                        if (rewardItem != null) {
                                            if (rewardEquipped) state.unequipNyItem(rewardItem)
                                            else state.equipNyItem(rewardItem)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(4 - rowDays.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }

        // Поздравительное уведомление вылетает сверху карточки.
        AnimatedVisibility(
            visible = celebrationVisible,
            enter = slideInVertically(tween(360)) { -it } +
                fadeIn(tween(240)) +
                scaleIn(tween(320), initialScale = 0.92f),
            exit = slideOutVertically(tween(280)) { -it } + fadeOut(tween(220)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(10f)
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            celebrationReward?.let { reward ->
                NyAdventCelebration(reward = reward, date = celebrationDate)
            }
        }
    }
}

@Composable
private fun NyAdventDoor(
    day: NyAdventDay,
    today: LocalDate,
    claimed: Boolean,
    active: Boolean,
    rewardEquipped: Boolean,
    rewardItem: NyShopItem?,
    countdown: String,
    onOpen: () -> Unit,
    onEquipToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isToday = day.date == today
    val isFuture = day.date.isAfter(today)
    val claimable = active && isToday && !claimed
    var justOpened by remember(day.key) { mutableStateOf(false) }
    val flip by animateFloatAsState(
        targetValue = if (justOpened || claimed) 180f else 0f,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "adventDoorFlip"
    )
    val showBack = if (isToday) flip >= 90f else claimed
    val layerRotation = if (showBack) flip - 180f else flip
    val interaction = when {
        claimable -> Modifier.springClick {
            justOpened = true
            onOpen()
        }
        claimed && rewardItem != null -> Modifier.springClick(onEquipToggle)
        else -> Modifier
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .graphicsLayer {
                    rotationY = layerRotation
                    cameraDistance = 12f * density
                }
                .then(
                    if (isToday && !claimed) {
                        Modifier.shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(18.dp),
                            ambientColor = Color(0x99FFD54F),
                            spotColor = Color(0x99FFD54F)
                        )
                    } else Modifier
                )
                .clip(RoundedCornerShape(18.dp))
                .background(
                    when {
                        showBack -> Brush.verticalGradient(
                            listOf(Color(0xFFFFF8E7), Color(0xFFF7E3B5))
                        )
                        isToday -> Brush.linearGradient(
                            listOf(Color(0xFFFFF6D0), Color(0xFFFFD54F))
                        )
                        else -> Brush.verticalGradient(
                            listOf(Color(0xFF74151C), Color(0xFF4E0A10))
                        )
                    }
                )
                .border(
                    BorderStroke(
                        if (isToday && !showBack) 2.dp else 1.5.dp,
                        if (showBack) Color(0xFFFFD54F)
                        else if (isToday) Color(0xFFFFF3C4)
                        else Color(0x80FFD54F)
                    ),
                    RoundedCornerShape(18.dp)
                )
                .then(interaction),
            contentAlignment = Alignment.Center
        ) {
            if (showBack) {
                NyRewardArt(
                    reward = day.reward,
                    modifier = Modifier.size(38.dp),
                    size = 38.dp
                )
                // Галочка полученного трофея.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF22C55E)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Получено",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            } else {
                Text(
                    text = day.date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = if (isToday) Color(0xFF8E1C24) else Color(0xFFFFE082),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 7.dp, top = 5.dp)
                )
                NyAdventBow(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 5.dp, top = 4.dp),
                    size = 21.dp
                )
                Text(
                    text = "?",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 30.sp,
                    color = if (isToday) Color(0xFF8E1C24) else Color(0xFFFFE082),
                    modifier = Modifier.align(Alignment.Center)
                )
                if (isToday) {
                    Text(
                        text = "❄",
                        fontSize = 10.sp,
                        color = Color(0xFF8E1C24).copy(alpha = 0.75f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        val caption: String
        val captionColor: Color
        when {
            claimed && isToday -> {
                caption = "${day.date.format(NyDateFormatter)} · получено"
                captionColor = Color(0xFFFFE6C7)
            }
            claimed && rewardItem != null -> {
                caption = if (rewardEquipped) "Надето ✓ · ${day.reward.title}"
                else "Надеть · ${day.reward.title}"
                captionColor = Color(0xFFFFE6C7)
            }
            claimed -> {
                caption = day.reward.title
                captionColor = Color(0xFFFFE6C7)
            }
            isToday && !active -> {
                caption = "Ивент завершён"
                captionColor = Color.White.copy(alpha = 0.72f)
            }
            isToday -> {
                caption = "Нажми, чтобы открыть подарок!"
                captionColor = Color(0xFFFFF0B8)
            }
            day.date == today.plusDays(1) -> {
                caption = "Откроется завтра • ${day.date.format(NyDateFormatter)}\n$countdown"
                captionColor = Color(0xFFFFE6C7)
            }
            isFuture -> {
                caption = "Откроется ${day.date.format(NyDateFormatter)}"
                captionColor = Color.White.copy(alpha = 0.72f)
            }
            else -> {
                caption = "Недоступно"
                captionColor = Color.White.copy(alpha = 0.72f)
            }
        }
        Text(
            text = caption,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = if (isToday && !claimed) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = captionColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NyAdventCelebration(
    reward: NyReward,
    date: LocalDate,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFFFFF8E1),
        contentColor = Color(0xFF5D1218),
        shadowElevation = 10.dp,
        border = BorderStroke(1.5.dp, Color(0xFFFFD54F))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NyRewardArt(
                reward = reward,
                modifier = Modifier.size(40.dp),
                size = 40.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Поздравляем! 🎉",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Окошко ${date.format(NyDateFormatter)} открыто: ${reward.title}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF8E1C24)
                )
            }
        }
    }
}

@Composable
private fun NyAdventBow(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val knot = Offset(w * 0.5f, h * 0.52f)
        val ribbon = Color(0xFFFF5A6E)
        val ribbonDark = Color(0xFFC81E3A)
        val left = Path().apply {
            moveTo(knot.x, knot.y)
            cubicTo(w * 0.08f, h * 0.02f, w * 0.00f, h * 0.62f, knot.x, knot.y)
            close()
        }
        val right = Path().apply {
            moveTo(knot.x, knot.y)
            cubicTo(w * 0.92f, h * 0.02f, w * 1.00f, h * 0.62f, knot.x, knot.y)
            close()
        }
        drawPath(left, ribbon)
        drawPath(right, ribbon)
        drawLine(
            color = ribbonDark,
            start = knot,
            end = Offset(w * 0.30f, h * 0.98f),
            strokeWidth = w * 0.13f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = ribbonDark,
            start = knot,
            end = Offset(w * 0.70f, h * 0.98f),
            strokeWidth = w * 0.13f,
            cap = StrokeCap.Round
        )
        drawCircle(color = Color(0xFFFFE082), radius = w * 0.13f, center = knot)
    }
}

private fun DrawScope.drawAdventBackdrop(phase: Float) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val unit = 1.dp.toPx()
    val twoPi = (PI * 2.0).toFloat()
    val glowCenter = Offset(w * 0.5f, 0f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0x44FFE082), Color(0x00FFE082)),
            center = glowCenter,
            radius = w * 0.85f
        ),
        radius = w * 0.85f,
        center = glowCenter
    )
    // Еловые ветки в верхних углах.
    val branchScale = (w / 360f).coerceIn(0.72f, 1.25f)
    drawPineBough(
        start = Offset(-2f * unit, h * 0.012f),
        end = Offset(w * 0.28f, h * 0.105f),
        scale = branchScale,
        color = Color(0xFF0E4D2B)
    )
    drawPineBough(
        start = Offset(-2f * unit, h * 0.075f),
        end = Offset(w * 0.22f, h * 0.17f),
        scale = branchScale * 0.9f,
        color = Color(0xFF16633A)
    )
    drawPineBough(
        start = Offset(w + 2f * unit, h * 0.012f),
        end = Offset(w * 0.72f, h * 0.105f),
        scale = branchScale,
        color = Color(0xFF0E4D2B)
    )
    drawPineBough(
        start = Offset(w + 2f * unit, h * 0.075f),
        end = Offset(w * 0.78f, h * 0.17f),
        scale = branchScale * 0.9f,
        color = Color(0xFF16633A)
    )
    // Мелкий падающий снег.
    for (index in 0 until 44) {
        val depth = ((index * 53 + 19) % 100) / 100f
        val seedX = ((index * 241 + 37) % 1000) / 1000f
        val speed = 0.35f + depth * 0.55f
        val progress = (phase * speed + ((index * 97) % 100) / 100f) % 1f
        val sway = sin(phase * twoPi * (0.7f + (index % 4) * 0.2f) + index * 1.3f) *
            (4f + depth * 8f) * unit
        val fx = seedX * w + sway
        val fy = progress * (h + 24f * unit) - 12f * unit
        if (fx < -4f * unit || fx > w + 4f * unit) continue
        val fade = sin(progress * PI).toFloat().coerceIn(0f, 1f)
        val baseRadius = (0.8f + depth * 1.25f) * unit
        val alpha = (0.16f + depth * 0.42f) * fade
        if (alpha <= 0.01f) continue
        val center = Offset(fx, fy)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    Color.White.copy(alpha = alpha),
                    Color(0xFFFFF1D6).copy(alpha = alpha * 0.5f),
                    Color.White.copy(alpha = 0f)
                ),
                center = center,
                radius = baseRadius * 2.3f
            ),
            radius = baseRadius * 2.3f,
            center = center
        )
    }
}

private fun DrawScope.drawPineBough(
    start: Offset,
    end: Offset,
    scale: Float,
    color: Color
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = sqrt(dx * dx + dy * dy)
    if (len <= 0f) return
    val nx = -dy / len
    val ny = dx / len
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = 2.6f * scale,
        cap = StrokeCap.Round
    )
    val needlePairs = 11
    for (i in 0 until needlePairs) {
        val t = 0.10f + i * (0.86f / needlePairs)
        val px = start.x + dx * t
        val py = start.y + dy * t
        val needleLen = (13f - t * 6f) * scale
        for (side in listOf(-1f, 1f)) {
            val ex = px + dx / len * needleLen * 0.45f + nx * side * needleLen
            val ey = py + dy / len * needleLen * 0.45f + ny * side * needleLen
            drawLine(
                color = color.copy(alpha = 0.94f),
                start = Offset(px, py),
                end = Offset(ex, ey),
                strokeWidth = 1.8f * scale,
                cap = StrokeCap.Round
            )
        }
    }
    for (i in 0 until 5) {
        val t = 0.18f + i * 0.16f
        val px = start.x + dx * t
        val py = start.y + dy * t
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = 1.3f * scale,
            center = Offset(px, py - 1.5f * scale)
        )
    }
}

private fun nyRewardShopItem(reward: NyReward): NyShopItem? = when (reward) {
    is NyReward.Outline -> NyShopItem(
        id = "outline:${reward.outline.id}",
        title = reward.outline.title,
        subtitle = "",
        price = 0,
        outline = reward.outline
    )
    is NyReward.Accessory -> NyShopItem(
        id = "acc:${reward.accessory.id}",
        title = reward.accessory.title,
        subtitle = "",
        price = 0,
        accessory = reward.accessory
    )
    is NyReward.Background -> NyShopItem(
        id = "bg:${reward.background.id}",
        title = reward.background.title,
        subtitle = "",
        price = 0,
        background = reward.background
    )
    is NyReward.Tokens -> null
}

private fun nyAdventDayLabel(day: NyAdventDay, today: LocalDate): String {
    val date = day.date.format(NyDateFormatter)
    return if (day.date == today) "Сегодня · $date" else "День ${day.index + 1} · $date"
}

@Composable
private fun NyRewardArt(
    reward: NyReward,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp
) {
    when (reward) {
        is NyReward.Tokens -> SnowflakeTokenReward(modifier = modifier, size = size)
        is NyReward.Outline -> Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val shell = avatarShapePath(this.size, AvatarShapeKind.COOKIE)
                drawPath(shell, Color.White.copy(alpha = 0.28f))
                drawNyAvatarOutline(reward.outline, AvatarShapeKind.COOKIE, 0.25f)
            }
        }
        is NyReward.Accessory -> when (reward.accessory) {
            NyAccessory.ICICLE -> GlowingIcicleReward(modifier = modifier, size = size)
            NyAccessory.HAT -> NewYearHatReward(modifier = modifier, size = size)
            NyAccessory.GARLAND -> MiniGarlandReward(modifier = modifier, size = size)
            NyAccessory.CANDY_CANE -> CandyCaneReward(modifier = modifier, size = size)
            NyAccessory.ROYAL_SANTA -> Box(
                modifier = modifier,
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawNyAvatarAccessory(NyAccessory.ROYAL_SANTA, 0.35f)
                }
            }
            else -> SnowflakeTokenReward(modifier = modifier, size = size)
        }
        is NyReward.Background -> Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(14.dp))
        ) {
            NewYearBackgroundArt(
                background = reward.background,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun NyShopSection(
    state: StoreState,
    onTryOn: (NyShopItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Новогодний ларёк",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Элитные награды за снежинки-токены. Любой предмет можно примерить, купить и надеть.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        NyShopGroup(
            title = "Живые фоны профиля",
            items = NY_SHOP_BACKGROUNDS,
            state = state,
            onTryOn = onTryOn
        )
        Spacer(Modifier.height(4.dp))
        NyShopGroup(
            title = "Элитные обводки аватарки",
            items = NY_SHOP_OUTLINES,
            state = state,
            onTryOn = onTryOn
        )
        Spacer(Modifier.height(4.dp))
        NyShopGroup(
            title = "Редкие аксессуары к аватарке",
            items = NY_SHOP_ACCESSORIES,
            state = state,
            onTryOn = onTryOn
        )
    }
}

@Composable
private fun NyShopGroup(
    title: String,
    items: List<NyShopItem>,
    state: StoreState,
    onTryOn: (NyShopItem) -> Unit
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary
    )
    items.forEach { item ->
        NyShopItemCard(state = state, item = item, onTryOn = onTryOn)
    }
}

@Composable
private fun NyShopItemCard(
    state: StoreState,
    item: NyShopItem,
    onTryOn: (NyShopItem) -> Unit
) {
    val owned = state.nyOwned.contains(item.id)
    val equipped = nyItemEquipped(state, item)
    val canBuy = state.nyTokens >= item.price
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NyShopPreview(item = item, state = state)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when {
                            equipped -> "Надето"
                            owned -> "В коллекции"
                            else -> "Цена: ${item.price} ❄"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = when {
                            equipped -> Color(0xFF22C55E)
                            owned -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onTryOn(item) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Примерить",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
                when {
                    equipped -> OutlinedButton(
                        onClick = { state.unequipNyItem(item) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Снять",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    owned -> Button(
                        onClick = { state.equipNyItem(item) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Надеть",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                    else -> Button(
                        onClick = { state.buyNyItem(item) },
                        enabled = canBuy,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (canBuy) "Купить · ${item.price}" else "Мало ❄",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NyShopPreview(
    item: NyShopItem,
    state: StoreState
) {
    val me = state.profile
    Box(
        modifier = Modifier
            .size(width = 76.dp, height = 66.dp)
            .clip(RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (item.background != NyBackground.NONE) {
            NewYearBackgroundArt(
                background = item.background,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            )
            CookieAvatar(
                imageUrl = me?.avatarUrl ?: "",
                name = me?.displayName ?: "Г",
                shape = me?.shape ?: AvatarShapeKind.COOKIE,
                size = 54.dp,
                spin = false,
                nyOutline = item.outline,
                nyAccessory = item.accessory
            )
        }
    }
}

private fun nyItemEquipped(state: StoreState, item: NyShopItem): Boolean = when {
    item.background != NyBackground.NONE -> state.nyBackground == item.background
    item.outline != NyOutline.NONE -> state.nyOutline == item.outline
    item.accessory != NyAccessory.NONE -> state.nyAccessory == item.accessory
    else -> false
}

@Composable
private fun NyTryOnOverlay(
    state: StoreState,
    item: NyShopItem,
    onDismiss: () -> Unit
) {
    val me = state.profile
    val owned = state.nyOwned.contains(item.id)
    val equipped = nyItemEquipped(state, item)
    val previewBackground = if (item.background != NyBackground.NONE) {
        item.background
    } else {
        state.nyBackground
    }
    val previewOutline = if (item.outline != NyOutline.NONE) item.outline else state.nyOutline
    val previewAccessory = if (item.accessory != NyAccessory.NONE) item.accessory else state.nyAccessory

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .springClick(onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .springClick { }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Примерка",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (previewBackground != NyBackground.NONE) {
                        NewYearBackgroundArt(
                            background = previewBackground,
                            modifier = Modifier.matchParentSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surfaceContainerHigh,
                                            MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    )
                                )
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        CookieAvatar(
                            imageUrl = me?.avatarUrl ?: "",
                            name = me?.displayName ?: "Г",
                            shape = me?.shape ?: AvatarShapeKind.COOKIE,
                            size = 104.dp,
                            spin = me?.rotateAvatarShape == true,
                            nyOutline = previewOutline,
                            nyAccessory = previewAccessory
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = me?.displayName ?: "Твой профиль",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Закрыть", maxLines = 1)
                    }
                    when {
                        equipped -> Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Надето", maxLines = 1)
                        }
                        owned -> Button(
                            onClick = {
                                state.equipNyItem(item)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Надеть", maxLines = 1)
                        }
                        else -> Button(
                            onClick = {
                                if (state.buyNyItem(item)) {
                                    state.equipNyItem(item)
                                    onDismiss()
                                }
                            },
                            enabled = state.nyTokens >= item.price,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (state.nyTokens >= item.price) "Купить · ${item.price} ❄" else "Мало ❄",
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
