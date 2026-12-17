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
import androidx.compose.ui.graphics.drawscope.clipRect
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
    TREE("tree", "Нарядная ёлочка 🎄"),
    CANDY("candy", "Карамельный леденец со снежком"),
    AURORA("aurora", "Северное сияние"),
    GARLAND_PRO("garland_pro", "Волшебная гирлянда"),
    ICE("ice", "Ледяной кристалл");

    companion object {
        fun from(raw: String): NyOutline =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: NONE
    }
}

/** Аксессуары к аватарке из новогоднего ивента. */
enum class NyAccessory(val id: String, val title: String) {
    NONE("none", "Без аксессуара"),
    HAT("hat", "Колпак Санты с помпоном"),
    CANDY_CANE("candy_cane", "Карамельная трость"),
    ICICLE("icicle", "Сияющая сосулька"),
    BELL("bell", "Новогодний колокольчик с бантом"),
    STAR("star", "Золотая звезда"),
    SNOWMAN("snowman", "Снежный мини-снеговик"),
    GARLAND("garland", "Гирлянда"),
    ROYAL_SANTA("royal_santa", "Королевский колпак Санты");

    companion object {
        fun from(raw: String): NyAccessory =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: NONE
    }
}

/** Живые фоны профиля из новогоднего ивента. */
enum class NyBackground(val id: String, val title: String) {
    NONE("none", "Без фона"),
    WINTER_TALE_LIVE("winter_tale_live", "Зимняя сказка Live"),
    AURORA_TREES("aurora_trees", "Северное сияние в горах"),
    COZY_FIREPLACE("cozy_fireplace", "Уютный камин и гирлянды"),
    GARLAND_TOP("garland_top", "Фон с праздничной гирляндой");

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
        is NyReward.Tokens -> "$amount Новогодних жетонов"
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
        subtitle = "Ночной лес, наряженная ёлка с огоньками, подарки и мелкий падающий снег",
        price = 190,
        background = NyBackground.WINTER_TALE_LIVE
    ),
    NyShopItem(
        id = "bg:aurora_trees",
        title = "Северное сияние в горах",
        subtitle = "Переливающиеся волны сияния, звёзды и заснеженные вершины",
        price = 210,
        background = NyBackground.AURORA_TREES
    ),
    NyShopItem(
        id = "bg:cozy_fireplace",
        title = "Уютный камин и гирлянды",
        subtitle = "Тёплое золотистое свечение гирлянд, камин и мягкий снежок за окном",
        price = 230,
        background = NyBackground.COZY_FIREPLACE
    )
)

val NY_SHOP_OUTLINES = listOf(
    NyShopItem(
        id = "outline:tree",
        title = "Нарядная ёлочка 🎄",
        subtitle = "Хвойная зелёная обводка с миниатюрной ёлочкой, золотой звездой и переливающимися шариками",
        price = 180,
        outline = NyOutline.TREE
    ),
    NyShopItem(
        id = "outline:candy",
        title = "Карамельный леденец со снежком",
        subtitle = "Витая красно-белая леденцовая рамка с объёмной пушистой шапкой снега сверху",
        price = 170,
        outline = NyOutline.CANDY
    ),
    NyShopItem(
        id = "outline:aurora",
        title = "Северное сияние",
        subtitle = "Переливающийся изумрудно-фиолетовый неоновый контур с искорками",
        price = 200,
        outline = NyOutline.AURORA
    ),
    NyShopItem(
        id = "outline:garland_pro",
        title = "Волшебная гирлянда",
        subtitle = "Рамка с разноцветными мигающими огоньками по всему контуру",
        price = 160,
        outline = NyOutline.GARLAND_PRO
    ),
    NyShopItem(
        id = "outline:ice",
        title = "Ледяной кристалл",
        subtitle = "Морозная голубая обводка с сосульками по краям",
        price = 150,
        outline = NyOutline.ICE
    )
)

val NY_SHOP_ACCESSORIES = listOf(
    NyShopItem(
        id = "acc:hat",
        title = "Колпак Санты с помпоном",
        subtitle = "Красный праздничный колпак с пушистой опушкой и белым помпоном",
        price = 110,
        accessory = NyAccessory.HAT
    ),
    NyShopItem(
        id = "acc:candy_cane",
        title = "Карамельная трость",
        subtitle = "Полосатая красно-белая трость рядом с аватаркой",
        price = 90,
        accessory = NyAccessory.CANDY_CANE
    ),
    NyShopItem(
        id = "acc:icicle",
        title = "Сияющая сосулька",
        subtitle = "Ледяные сосульки с морозным бликом у края аватарки",
        price = 100,
        accessory = NyAccessory.ICICLE
    ),
    NyShopItem(
        id = "acc:bell",
        title = "Новогодний колокольчик с бантом",
        subtitle = "Золотой колокольчик с красным бантом и звонким сиянием",
        price = 120,
        accessory = NyAccessory.BELL
    ),
    NyShopItem(
        id = "acc:star",
        title = "Золотая звезда",
        subtitle = "Сияющая объёмная звезда с тёплым золотым ореолом",
        price = 130,
        accessory = NyAccessory.STAR
    ),
    NyShopItem(
        id = "acc:snowman",
        title = "Снежный мини-снеговик",
        subtitle = "Маленький улыбчивый снеговик в шарфе и шапочке",
        price = 115,
        accessory = NyAccessory.SNOWMAN
    )
)

val NY_SHOP_ITEMS = NY_SHOP_BACKGROUNDS + NY_SHOP_OUTLINES + NY_SHOP_ACCESSORIES

/** Витрина стока на один 2-часовой слот. */
data class NyStockShowcase(
    val slotIndex: Long,
    val outlines: List<NyShopItem>,
    val accessories: List<NyShopItem>,
    val background: NyShopItem
)

private const val NY_SHOP_SLOT_SECONDS = 7200L

private fun nyShopSlotIndex(nowMillis: Long): Long =
    (nowMillis / 1000L) / NY_SHOP_SLOT_SECONDS

private fun nyShopSlotRemainingMillis(nowMillis: Long): Long {
    val slot = nyShopSlotIndex(nowMillis)
    val nextSlotMillis = (slot + 1L) * NY_SHOP_SLOT_SECONDS * 1000L
    return (nextSlotMillis - nowMillis).coerceAtLeast(0L)
}

private fun nyPickDistinctIndices(size: Int, count: Int, seed: Long): List<Int> {
    if (size <= 0) return emptyList()
    val indices = MutableList(size) { it }
    var state = seed * 6364136223846793005L + 1442695040888963407L
    for (i in size - 1 downTo 1) {
        state = state * 6364136223846793005L + 1442695040888963407L
        val j = ((state ushr 33) % (i + 1)).toInt()
        val tmp = indices[i]
        indices[i] = indices[j]
        indices[j] = tmp
    }
    return indices.take(count.coerceAtMost(size))
}

/** Одинаковый для всех игроков детерминированный завоз в 2-часовом слоте. */
private fun nyStockShowcase(slotIndex: Long): NyStockShowcase {
    val outlineIndices = nyPickDistinctIndices(
        size = NY_SHOP_OUTLINES.size,
        count = 2,
        seed = slotIndex * 31L + 7L
    )
    val accessoryIndices = nyPickDistinctIndices(
        size = NY_SHOP_ACCESSORIES.size,
        count = 2,
        seed = slotIndex * 53L + 19L
    )
    val backgroundIndices = nyPickDistinctIndices(
        size = NY_SHOP_BACKGROUNDS.size,
        count = 1,
        seed = slotIndex * 71L + 43L
    )
    return NyStockShowcase(
        slotIndex = slotIndex,
        outlines = outlineIndices.map { NY_SHOP_OUTLINES[it] },
        accessories = accessoryIndices.map { NY_SHOP_ACCESSORIES[it] },
        background = NY_SHOP_BACKGROUNDS[backgroundIndices.first()]
    )
}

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

/**
 * Тест-режим создателя: все 31 окошко Адвента с 1 по 31 декабря
 * сразу открыты, чтобы видеть все подарки и награды.
 */
private fun nyAdventPreviewDays(today: LocalDate): List<NyAdventDay> {
    val year = if (today.monthValue == 1) today.year - 1 else today.year
    val start = LocalDate.of(year, 12, 1)
    return (0 until 31).map { index ->
        val date = start.plusDays(index.toLong())
        NyAdventDay(
            index = index,
            date = date,
            reward = nyAdventRewardFor(date),
            key = "ny:${date.year}:${date.dayOfYear}"
        )
    }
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
            NyBackground.COZY_FIREPLACE -> drawNyCozyFireplaceBackground(w, h, phase, dark)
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
    // Дальний ночной лес силуэтами.
    val forestColor = if (dark) Color(0xFF0B1E3A) else Color(0xFFA9C7EA)
    for (i in 0 until 9) {
        val fx = w * (0.04f + i * 0.115f)
        val fh = h * (0.20f + ((i * 37) % 20) / 100f)
        val spread = fh * 0.34f
        val treeSilhouette = Path().apply {
            moveTo(fx, h * 0.78f - fh)
            lineTo(fx - spread, h * 0.78f)
            lineTo(fx + spread, h * 0.78f)
            close()
        }
        drawPath(treeSilhouette, forestColor.copy(alpha = if (dark) 0.72f else 0.48f))
    }
    // Переливающаяся гирлянда сверху.
    drawNyGarland(w, h, unit, phase, dark, bulbCount = 10)
    // Наряженные ёлки внизу.
    val treeH = min(h * 0.52f, w * 0.36f)
    drawNyTinyTree(w * 0.16f, h + 3f * unit, treeH * 0.78f, unit, dark, phase)
    drawNyTinyTree(w * 0.50f, h + 3f * unit, treeH, unit, dark, phase)
    drawNyTinyTree(w * 0.84f, h + 3f * unit, treeH * 0.72f, unit, dark, phase)
    // Стопка подарков с бантами под главной ёлкой.
    val giftColors = listOf(
        Triple(Color(0xFFE53935), Color(0xFFB71C1C), Color(0xFFFFD54F)),
        Triple(Color(0xFF3B82F6), Color(0xFF1D4ED8), Color(0xFFFFF1B8)),
        Triple(Color(0xFF8B5CF6), Color(0xFF5B21B6), Color(0xFF5BE37D))
    )
    for (i in 0 until 3) {
        val (top, bottom, ribbon) = giftColors[i]
        val giftW = w * (0.105f - i * 0.012f)
        val giftH = h * (0.16f - i * 0.025f)
        val left = w * 0.50f - giftW * 0.5f + (i - 1) * w * 0.115f
        val topY = h * 0.955f - giftH
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(top, bottom), startY = topY, endY = topY + giftH),
            topLeft = Offset(left, topY),
            size = Size(giftW, giftH),
            cornerRadius = CornerRadius(2.5f * unit, 2.5f * unit)
        )
        drawRoundRect(
            color = ribbon,
            topLeft = Offset(left + giftW * 0.42f, topY),
            size = Size(giftW * 0.16f, giftH),
            cornerRadius = CornerRadius(1.2f * unit, 1.2f * unit)
        )
        drawRoundRect(
            color = ribbon,
            topLeft = Offset(left, topY + giftH * 0.36f),
            size = Size(giftW, giftH * 0.15f),
            cornerRadius = CornerRadius(1.2f * unit, 1.2f * unit)
        )
        drawCircle(ribbon, 2.6f * unit, Offset(left + giftW * 0.34f, topY - 1.5f * unit))
        drawCircle(ribbon.copy(alpha = 0.85f), 2.6f * unit, Offset(left + giftW * 0.66f, topY - 1.5f * unit))
        drawCircle(Color(0xFFFFF4C2), 1.5f * unit, Offset(left + giftW * 0.5f, topY + 1f * unit))
    }
    drawNySnowDrifts(w, h, unit, dark, heightFrac = 0.08f)
    // Живой мелкий падающий снег.
    drawNySnowfall(w, h, phase, unit, count = 42, alphaScale = 0.95f, speedScale = 1.35f)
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
    // Заснеженные горные вершины на переднем плане.
    drawNySnowyPeak(w * 0.24f, h + 4f * unit, h * 0.56f, w * 0.38f, dark)
    drawNySnowyPeak(w * 0.72f, h + 4f * unit, h * 0.66f, w * 0.44f, dark)
    drawNySnowyPeak(w * 0.48f, h + 4f * unit, h * 0.42f, w * 0.34f, dark)
    drawNySnowDrifts(w, h, unit, dark, heightFrac = 0.08f)
    drawNySnowfall(w, h, phase, unit, count = 26, alphaScale = if (dark) 0.85f else 0.65f)
}

private fun DrawScope.drawNySnowyPeak(
    cx: Float,
    baseY: Float,
    height: Float,
    halfW: Float,
    dark: Boolean
) {
    val peakY = baseY - height
    val mountain = Path().apply {
        moveTo(cx - halfW, baseY)
        lineTo(cx, peakY)
        lineTo(cx + halfW, baseY)
        close()
    }
    drawPath(
        path = mountain,
        brush = Brush.verticalGradient(
            if (dark) listOf(Color(0xFF35588C), Color(0xFF1B3560), Color(0xFF102244))
            else listOf(Color(0xFF8FB2DD), Color(0xFFB4CCE9), Color(0xFFD6E6FA)),
            startY = peakY,
            endY = baseY
        )
    )
    // Снежная шапка на вершине с зубчатым краем.
    val capH = height * 0.38f
    val capY = peakY + capH
    val snow = Path().apply {
        moveTo(cx, peakY)
        lineTo(cx - halfW * 0.42f, capY)
        lineTo(cx - halfW * 0.26f, capY - capH * 0.20f)
        lineTo(cx - halfW * 0.12f, capY + capH * 0.12f)
        lineTo(cx, capY - capH * 0.16f)
        lineTo(cx + halfW * 0.14f, capY + capH * 0.14f)
        lineTo(cx + halfW * 0.28f, capY - capH * 0.18f)
        lineTo(cx + halfW * 0.42f, capY)
        close()
    }
    drawPath(snow, Color.White.copy(alpha = if (dark) 0.94f else 0.90f))
    drawPath(
        path = Path().apply {
            moveTo(cx, peakY)
            lineTo(cx - halfW * 0.16f, capY - capH * 0.05f)
            lineTo(cx, capY + capH * 0.10f)
            close()
        },
        color = Color(0xFFC9E2FF).copy(alpha = 0.55f)
    )
}

private fun DrawScope.drawNyCozyFireplaceBackground(
    w: Float,
    h: Float,
    phase: Float,
    dark: Boolean
) {
    val unit = 1.dp.toPx()
    val twoPi = (PI * 2.0).toFloat()
    // Тёплая комната.
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF2B1610), Color(0xFF4A2417), Color(0xFF68351F)),
            startY = 0f,
            endY = h
        )
    )
    // Мягкое золотистое свечение от камина.
    val fireCenter = Offset(w * 0.72f, h * 0.66f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0x88FFB347), Color(0x44FF8C1A), Color(0x00FF8C1A)),
            center = fireCenter,
            radius = h * 0.78f
        ),
        radius = h * 0.78f,
        center = fireCenter
    )
    // Окно с зимним вечером и снежком.
    val winLeft = w * 0.06f
    val winTop = h * 0.20f
    val winW = w * 0.34f
    val winH = h * 0.44f
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF0B1D3A), Color(0xFF17406F), Color(0xFF2B5C92)),
            startY = winTop,
            endY = winTop + winH
        ),
        topLeft = Offset(winLeft, winTop),
        size = Size(winW, winH),
        cornerRadius = CornerRadius(5f * unit, 5f * unit)
    )
    clipRect(winLeft, winTop, winLeft + winW, winTop + winH) {
        // Луна за окном.
        drawCircle(
            color = Color(0xFFEAF4FF).copy(alpha = 0.9f),
            radius = min(winW, winH) * 0.10f,
            center = Offset(winLeft + winW * 0.72f, winTop + winH * 0.26f)
        )
        // Мелкий снежок.
        for (index in 0 until 18) {
            val seed = ((index * 173 + 31) % 1000) / 1000f
            val depth = ((index * 37 + 11) % 100) / 100f
            val progress = (phase * (0.42f + depth * 0.45f) + ((index * 61) % 100) / 100f) % 1f
            val sway = sin(phase * twoPi * (0.7f + depth * 0.3f) + index * 1.2f) * (2f + depth * 3f) * unit
            val fx = winLeft + seed * winW + sway
            val fy = winTop + progress * winH
            val r = (0.8f + depth * 1.1f) * unit
            val alpha = (0.25f + depth * 0.42f) * sin(progress * PI).toFloat().coerceAtLeast(0f)
            drawCircle(Color.White.copy(alpha = alpha), r, Offset(fx, fy))
        }
        // Сугроб на подоконнике.
        drawOval(
            color = Color.White.copy(alpha = 0.82f),
            topLeft = Offset(winLeft - winW * 0.05f, winTop + winH * 0.86f),
            size = Size(winW * 1.10f, winH * 0.22f)
        )
    }
    // Рама окна.
    drawRoundRect(
        color = Color(0xFF6E4328),
        topLeft = Offset(winLeft, winTop),
        size = Size(winW, winH),
        cornerRadius = CornerRadius(5f * unit, 5f * unit),
        style = Stroke(width = 4f * unit)
    )
    drawLine(
        color = Color(0xFF6E4328),
        start = Offset(winLeft + winW * 0.5f, winTop),
        end = Offset(winLeft + winW * 0.5f, winTop + winH),
        strokeWidth = 3f * unit
    )
    drawLine(
        color = Color(0xFF6E4328),
        start = Offset(winLeft, winTop + winH * 0.5f),
        end = Offset(winLeft + winW, winTop + winH * 0.5f),
        strokeWidth = 3f * unit
    )
    // Красные шторы по краям окна.
    val curtainColor = Color(0xFF8E1C24)
    drawPath(
        path = Path().apply {
            moveTo(winLeft - 2f * unit, winTop - 3f * unit)
            lineTo(winLeft + winW * 0.20f, winTop - 3f * unit)
            quadraticBezierTo(winLeft + winW * 0.10f, winTop + winH * 0.5f, winLeft + winW * 0.04f, winTop + winH * 0.90f)
            lineTo(winLeft - 2f * unit, winTop + winH * 0.90f)
            close()
        },
        color = curtainColor
    )
    drawPath(
        path = Path().apply {
            moveTo(winLeft + winW + 2f * unit, winTop - 3f * unit)
            lineTo(winLeft + winW * 0.80f, winTop - 3f * unit)
            quadraticBezierTo(winLeft + winW * 0.90f, winTop + winH * 0.5f, winLeft + winW * 0.96f, winTop + winH * 0.90f)
            lineTo(winLeft + winW + 2f * unit, winTop + winH * 0.90f)
            close()
        },
        color = curtainColor
    )
    // Камин.
    val fpLeft = w * 0.53f
    val fpTop = h * 0.48f
    val fpW = w * 0.38f
    val fpH = h * 0.52f
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF5A2D1E), Color(0xFF3A1B12)),
            startY = fpTop,
            endY = fpTop + fpH
        ),
        topLeft = Offset(fpLeft, fpTop),
        size = Size(fpW, fpH),
        cornerRadius = CornerRadius(5f * unit, 5f * unit)
    )
    // Каминная полка.
    drawRoundRect(
        color = Color(0xFF7A452B),
        topLeft = Offset(fpLeft - 6f * unit, fpTop - 5f * unit),
        size = Size(fpW + 12f * unit, 10f * unit),
        cornerRadius = CornerRadius(4f * unit, 4f * unit)
    )
    // Топка.
    val boxLeft = fpLeft + fpW * 0.15f
    val boxTop = fpTop + h * 0.10f
    val boxW = fpW * 0.70f
    val boxH = h * 0.34f
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF140907), Color(0xFF24100B)),
            startY = boxTop,
            endY = boxTop + boxH
        ),
        topLeft = Offset(boxLeft, boxTop),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(4f * unit, 4f * unit)
    )
    // Поленья.
    drawRoundRect(
        color = Color(0xFF4E2A17),
        topLeft = Offset(boxLeft + boxW * 0.12f, boxTop + boxH * 0.82f),
        size = Size(boxW * 0.76f, boxH * 0.13f),
        cornerRadius = CornerRadius(3f * unit, 3f * unit)
    )
    // Живое пламя.
    val flameCx = boxLeft + boxW * 0.5f
    val flameBase = boxTop + boxH * 0.86f
    val flicker = 0.5f + 0.5f * sin(phase * twoPi * 3f).toFloat()
    val flameH = boxH * (0.62f + 0.08f * flicker)
    val flameOuter = Path().apply {
        moveTo(flameCx - boxW * 0.26f, flameBase)
        quadraticBezierTo(flameCx - boxW * 0.30f, flameBase - flameH * 0.45f, flameCx - boxW * 0.06f, flameBase - flameH)
        quadraticBezierTo(flameCx + boxW * 0.02f, flameBase - flameH * 0.70f, flameCx + boxW * 0.10f, flameBase - flameH * 0.90f)
        quadraticBezierTo(flameCx + boxW * 0.30f, flameBase - flameH * 0.40f, flameCx + boxW * 0.26f, flameBase)
        close()
    }
    drawPath(
        path = flameOuter,
        brush = Brush.verticalGradient(
            listOf(Color(0xFFFFF176), Color(0xFFFF9800), Color(0xFFE53935)),
            startY = flameBase - flameH,
            endY = flameBase
        )
    )
    val flameInner = Path().apply {
        moveTo(flameCx - boxW * 0.12f, flameBase)
        quadraticBezierTo(flameCx - boxW * 0.10f, flameBase - flameH * 0.35f, flameCx, flameBase - flameH * 0.62f)
        quadraticBezierTo(flameCx + boxW * 0.14f, flameBase - flameH * 0.30f, flameCx + boxW * 0.12f, flameBase)
        close()
    }
    drawPath(flameInner, Color(0xFFFFF9C4).copy(alpha = 0.92f))
    // Носки на каминной полке.
    val stockingXs = listOf(fpLeft + fpW * 0.14f, fpLeft + fpW * 0.44f)
    stockingXs.forEachIndexed { index, sx ->
        val stockColor = if (index % 2 == 0) Color(0xFFE11D38) else Color(0xFF2E7D4F)
        drawRoundRect(
            color = stockColor,
            topLeft = Offset(sx, fpTop + 6f * unit),
            size = Size(fpW * 0.14f, h * 0.085f),
            cornerRadius = CornerRadius(3f * unit, 3f * unit)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(sx - 1f * unit, fpTop + 4f * unit),
            size = Size(fpW * 0.14f + 2f * unit, h * 0.025f),
            cornerRadius = CornerRadius(2f * unit, 2f * unit)
        )
    }
    // Гирлянда с тёплыми золотистыми огоньками.
    drawNyWarmGarland(w, h, unit, phase)
    // Мягкие искры в воздухе.
    drawNySparkle(w * 0.16f, h * 0.12f, 3.5f * unit, Color(0xFFFFE082).copy(alpha = 0.75f))
    drawNySparkle(w * 0.90f, h * 0.16f, 3f * unit, Color(0xFFFFE082).copy(alpha = 0.65f))
}

private fun DrawScope.drawNyWarmGarland(
    w: Float,
    h: Float,
    unit: Float,
    phase: Float
) {
    val swags = 4
    val top = 3f * unit
    val drop = min(22f * unit, h * 0.16f)
    fun wireY(t: Float): Float = top + abs(sin((t * PI * swags).toDouble())).toFloat() * drop
    val wire = Path().apply {
        for (step in 0..72) {
            val t = step / 72f
            val px = t * w
            val py = wireY(t)
            if (step == 0) moveTo(px, py) else lineTo(px, py)
        }
    }
    drawPath(
        path = wire,
        color = Color(0xFF3A2418),
        style = Stroke(width = 1.6f * unit, cap = StrokeCap.Round)
    )
    val twoPi = (PI * 2.0).toFloat()
    val count = 13
    for (i in 0 until count) {
        val t = (i + 0.5f) / count
        val bx = t * w
        val by = wireY(t) + 3f * unit
        val shimmer = 0.6f + 0.4f * ((sin((phase * twoPi * 2f + i * 0.8f).toDouble()) + 1.0) / 2.0).toFloat()
        val col = if (i % 3 == 0) Color(0xFFFFE082) else Color(0xFFFFB347)
        val glowR = 10f * unit
        drawCircle(
            brush = Brush.radialGradient(
                listOf(col.copy(alpha = 0.5f * shimmer), col.copy(alpha = 0f)),
                center = Offset(bx, by),
                radius = glowR
            ),
            radius = glowR,
            center = Offset(bx, by)
        )
        drawCircle(Color(0xFF3A2418), 2.4f * unit, Offset(bx, by - 2f * unit))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White, col, col.copy(alpha = 0.7f)),
                center = Offset(bx - 0.8f * unit, by - 0.8f * unit),
                radius = 4.5f * unit
            ),
            radius = 3.2f * unit,
            center = Offset(bx, by + 1f * unit)
        )
    }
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
    val baseR = minSide / 2f - ringInset
    val twoPi = (PI * 2.0).toFloat()
    when (outline) {
        NyOutline.TREE -> {
            // Хвойная зелёная рамка с пушистыми иголками.
            drawPath(
                path = ringPath,
                brush = Brush.sweepGradient(
                    0.0f to Color(0xFF1E8E4A),
                    0.33f to Color(0xFF34C46A),
                    0.66f to Color(0xFF126B36),
                    1.0f to Color(0xFF1E8E4A),
                    center = center
                ),
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            for (i in 0 until 22) {
                val angle = (i / 22f) * twoPi
                val px = center.x + cos(angle.toDouble()).toFloat() * baseR
                val py = center.y + sin(angle.toDouble()).toFloat() * baseR
                val needleTone = if (i % 2 == 0) Color(0xFF1B9A4B) else Color(0xFF0F6E37)
                drawCircle(needleTone, minSide * 0.034f, Offset(px, py))
                if (i % 4 == 0) {
                    val twinkle = 0.65f + 0.35f * sin((phase * twoPi * 2f + i).toDouble()).toFloat()
                    drawCircle(Color(0xFFFFD54F).copy(alpha = 0.9f * twinkle), minSide * 0.016f, Offset(px, py))
                }
            }
            // Миниатюрная нарядная ёлочка прямо на контуре.
            val treeCx = center.x
            val treeTop = center.y - minSide * 0.47f
            val treeBase = center.y - minSide * 0.13f
            val treeHalf = minSide * 0.15f
            drawRoundRect(
                color = Color(0xFF7A4A21),
                topLeft = Offset(treeCx - minSide * 0.024f, treeBase - minSide * 0.01f),
                size = Size(minSide * 0.048f, minSide * 0.065f),
                cornerRadius = CornerRadius(minSide * 0.012f, minSide * 0.012f)
            )
            val treeSpan = treeBase - treeTop
            for (tier in 0 until 3) {
                val tierTop = treeTop + treeSpan * 0.18f * tier
                val tierBottom = treeTop + treeSpan * (0.52f + 0.23f * tier)
                val halfW = treeHalf * (0.58f + 0.30f * tier)
                val tierPath = Path().apply {
                    moveTo(treeCx, tierTop)
                    lineTo(treeCx + halfW, tierBottom)
                    lineTo(treeCx - halfW, tierBottom)
                    close()
                }
                drawPath(
                    path = tierPath,
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF34C46A), Color(0xFF13813D), Color(0xFF0A5E2C)),
                        startY = tierTop,
                        endY = tierBottom
                    )
                )
                drawPath(
                    path = Path().apply {
                        moveTo(treeCx, tierTop)
                        lineTo(treeCx + halfW * 0.55f, tierBottom - (tierBottom - tierTop) * 0.30f)
                        lineTo(treeCx, tierBottom - (tierBottom - tierTop) * 0.14f)
                        close()
                    },
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
            // Золотая звезда на макушке.
            drawNySparkle(treeCx, treeTop, minSide * 0.060f, Color(0xFFFFD54F))
            drawNySparkle(treeCx, treeTop, minSide * 0.032f, Color(0xFFFFFBEB))
            // Переливающиеся шарики.
            val ornamentColors = listOf(
                Color(0xFFFF5A6E),
                Color(0xFFFFD54F),
                Color(0xFF5AB8FF),
                Color(0xFFF472B6)
            )
            for (i in 0 until 4) {
                val t = 0.34f + i * 0.16f
                val oy = treeTop + treeSpan * t
                val ox = treeCx + (if (i % 2 == 0) -1f else 1f) * treeHalf * (0.44f - i * 0.06f)
                val pulse = 0.62f + 0.38f * sin((phase * twoPi * 2f + i * 1.2f).toDouble()).toFloat()
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(ornamentColors[i].copy(alpha = 0.5f * pulse), ornamentColors[i].copy(alpha = 0f)),
                        center = Offset(ox, oy),
                        radius = minSide * 0.05f
                    ),
                    radius = minSide * 0.05f,
                    center = Offset(ox, oy)
                )
                drawCircle(ornamentColors[i], minSide * 0.024f, Offset(ox, oy))
                drawCircle(Color.White.copy(alpha = 0.85f), minSide * 0.009f, Offset(ox - minSide * 0.007f, oy - minSide * 0.008f))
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
            // Объёмная шапка пушистого снега сверху.
            for (i in 0..9) {
                val angle = PI + (i / 9.0) * PI
                val px = center.x + cos(angle).toFloat() * baseR * 0.94f
                val py = center.y + sin(angle).toFloat() * baseR * 0.94f
                val puff = minSide * (0.064f + 0.022f * abs(sin((i * 1.7 + phase * 2.0))).toFloat())
                drawCircle(Color(0xFFDCEBFF), puff * 1.02f, Offset(px, py + puff * 0.20f))
                drawCircle(Color.White, puff, Offset(px, py))
                drawCircle(Color.White, puff * 0.68f, Offset(px, py - puff * 0.42f))
                drawCircle(Color(0xFFEAF4FF), puff * 0.52f, Offset(px + puff * 0.40f, py + puff * 0.48f))
            }
            drawNySparkle(center.x - baseR * 0.62f, center.y - baseR * 0.80f, minSide * 0.05f, Color.White.copy(alpha = 0.9f))
            drawNySparkle(center.x + baseR * 0.56f, center.y - baseR * 0.84f, minSide * 0.038f, Color.White.copy(alpha = 0.78f))
        }
        NyOutline.AURORA -> {
            // Неоновое сияние: изумрудно-фиолетовые волны и искорки.
            val sweep = Brush.sweepGradient(
                0.0f to Color(0xFF34D399),
                0.25f to Color(0xFF22D3EE),
                0.50f to Color(0xFFA855F7),
                0.75f to Color(0xFF34D399),
                1.0f to Color(0xFF34D399),
                center = center
            )
            drawPath(
                path = ringPath,
                color = Color(0xFFA855F7).copy(alpha = 0.22f),
                style = Stroke(width = strokeW * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = ringPath,
                color = Color(0xFF34D399).copy(alpha = 0.28f),
                style = Stroke(width = strokeW * 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = ringPath,
                brush = sweep,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = ringPath,
                color = Color.White.copy(alpha = 0.48f),
                style = Stroke(width = strokeW * 0.28f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            val sparkleColors = listOf(
                Color(0xFF6EE7B7),
                Color(0xFFC084FC),
                Color(0xFF67E8F9)
            )
            val orbit = minSide * 0.445f
            for (i in 0 until 8) {
                val angle = (i / 8f) * twoPi + phase * twoPi
                val twinkle = 0.55f + 0.45f * sin((phase * twoPi * 2f + i * 1.4f).toDouble()).toFloat()
                drawNySparkle(
                    cx = center.x + cos(angle.toDouble()).toFloat() * orbit,
                    cy = center.y + sin(angle.toDouble()).toFloat() * orbit,
                    r = minSide * (0.032f + 0.016f * twinkle),
                    color = sparkleColors[i % sparkleColors.size].copy(alpha = 0.55f + 0.40f * twinkle)
                )
            }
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
        NyOutline.ICE -> {
            // Морозный голубой контур-кристалл.
            val brush = Brush.sweepGradient(
                0.0f to Color(0xFFBDEBFF),
                0.33f to Color.White,
                0.66f to Color(0xFF5EC2F2),
                1.0f to Color(0xFFBDEBFF),
                center = center
            )
            drawPath(
                path = ringPath,
                color = Color(0xFF7FD4FA).copy(alpha = 0.25f),
                style = Stroke(width = strokeW * 1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = ringPath,
                brush = brush,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = ringPath,
                color = Color.White.copy(alpha = 0.55f),
                style = Stroke(width = strokeW * 0.26f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Сосульки по нижнему и боковым краям.
            val icicleAngles = listOf(0.03f, 0.17f, 0.31f, 0.50f, 0.69f, 0.83f, 0.97f)
            icicleAngles.forEachIndexed { index, frac ->
                val angle = frac * PI.toFloat()
                val px = center.x + cos(angle.toDouble()).toFloat() * baseR
                val py = center.y + sin(angle.toDouble()).toFloat() * baseR
                val len = minSide * (0.075f + (index % 3) * 0.028f)
                val half = minSide * 0.032f
                val icicle = Path().apply {
                    moveTo(px - half, py)
                    lineTo(px + half, py)
                    lineTo(px, py + len)
                    close()
                }
                drawPath(
                    path = icicle,
                    brush = Brush.verticalGradient(
                        listOf(Color.White, Color(0xFFC6ECFF), Color(0xFF7FD4FA)),
                        startY = py,
                        endY = py + len
                    )
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(px - half * 0.3f, py + len * 0.12f),
                    end = Offset(px, py + len * 0.70f),
                    strokeWidth = minSide * 0.010f,
                    cap = StrokeCap.Round
                )
            }
            for (i in 0 until 5) {
                val angle = (i / 5f) * twoPi + phase * twoPi
                val r = minSide * 0.47f
                drawNySparkle(
                    cx = center.x + cos(angle.toDouble()).toFloat() * r,
                    cy = center.y + sin(angle.toDouble()).toFloat() * r,
                    r = minSide * 0.042f,
                    color = Color.White.copy(alpha = 0.82f)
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
        NyAccessory.BELL -> drawNyBellAccessory(ox, oy, k, phase)
        NyAccessory.STAR -> drawNyGoldenStarAccessory(ox, oy, k, phase)
        NyAccessory.SNOWMAN -> drawNySnowmanAccessory(ox, oy, k, phase)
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

private fun DrawScope.drawNyBellAccessory(
    ox: Float,
    oy: Float,
    k: Float,
    phase: Float
) {
    fun x(v: Float) = ox + v * k
    fun y(v: Float) = oy + v * k
    val twoPi = (PI * 2.0).toFloat()
    val swing = sin(phase * twoPi).toFloat() * 2.5f
    val cx = x(82f) + swing * k
    // Тёплое сияние вокруг колокольчика.
    val glowR = 26f * k
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0x66FFD54F), Color(0x00FFD54F)),
            center = Offset(cx, y(68f)),
            radius = glowR
        ),
        radius = glowR,
        center = Offset(cx, y(68f))
    )
    // Красный бант сверху.
    val knot = Offset(cx, y(52f))
    val loopLeft = Path().apply {
        moveTo(knot.x, knot.y)
        cubicTo(x(66f) + swing * k, y(40f), x(64f) + swing * k, y(56f), knot.x, knot.y)
        close()
    }
    val loopRight = Path().apply {
        moveTo(knot.x, knot.y)
        cubicTo(x(98f) + swing * k, y(40f), x(100f) + swing * k, y(56f), knot.x, knot.y)
        close()
    }
    drawPath(loopLeft, Color(0xFFE11D38))
    drawPath(loopRight, Color(0xFFE11D38))
    drawLine(
        color = Color(0xFFB3122A),
        start = knot,
        end = Offset(cx - 7f * k, y(66f)),
        strokeWidth = 3.2f * k,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFFB3122A),
        start = knot,
        end = Offset(cx + 7f * k, y(66f)),
        strokeWidth = 3.2f * k,
        cap = StrokeCap.Round
    )
    // Золотой колокольчик.
    val bell = Path().apply {
        moveTo(cx - 5f * k, y(64f))
        cubicTo(cx - 16f * k, y(64f), cx - 14f * k, y(78f), cx - 17f * k, y(86f))
        quadraticBezierTo(cx, y(91f), cx + 17f * k, y(86f))
        cubicTo(cx + 14f * k, y(78f), cx + 16f * k, y(64f), cx + 5f * k, y(64f))
        close()
    }
    drawPath(
        path = bell,
        brush = Brush.linearGradient(
            listOf(Color(0xFFFFF3B0), Color(0xFFFFD54F), Color(0xFFD99A0B)),
            start = Offset(cx - 14f * k, y(64f)),
            end = Offset(cx + 14f * k, y(88f))
        )
    )
    drawCircle(Color(0xFFFFE082), 3.6f * k, Offset(cx, y(89f)))
    drawCircle(Color(0xFF8A5A00), 4.6f * k, Offset(cx, y(93f)))
    drawCircle(Color(0xFFFFF9DB).copy(alpha = 0.85f), 1.6f * k, Offset(cx, y(53f)))
    drawLine(
        color = Color.White.copy(alpha = 0.6f),
        start = Offset(cx - 7f * k, y(69f)),
        end = Offset(cx - 10f * k, y(82f)),
        strokeWidth = 2f * k,
        cap = StrokeCap.Round
    )
    drawNySparkle(x(66f) + swing * k, y(62f), 4f * k, Color(0xFFFFE082).copy(alpha = 0.85f))
    drawNySparkle(x(98f) + swing * k, y(50f), 3f * k, Color(0xFFFFF9DB).copy(alpha = 0.8f))
}

private fun DrawScope.drawNyGoldenStarAccessory(
    ox: Float,
    oy: Float,
    k: Float,
    phase: Float
) {
    fun x(v: Float) = ox + v * k
    fun y(v: Float) = oy + v * k
    val twoPi = (PI * 2.0).toFloat()
    val pulse = 0.72f + 0.28f * sin(phase * twoPi).toFloat()
    val cx = x(80f)
    val cy = y(27f)
    val outer = 17f * k
    val inner = 7.2f * k
    // Золотой ореол.
    val glowR = 30f * k * pulse
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0x99FFE082), Color(0x44FFD54F), Color(0x00FFD54F)),
            center = Offset(cx, cy),
            radius = glowR
        ),
        radius = glowR,
        center = Offset(cx, cy)
    )
    val star = Path()
    for (i in 0 until 10) {
        val angle = -PI / 2.0 + i * PI / 5.0
        val radius = if (i % 2 == 0) outer else inner
        val px = cx + (cos(angle) * radius).toFloat()
        val py = cy + (sin(angle) * radius).toFloat()
        if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
    }
    star.close()
    drawPath(
        path = star,
        brush = Brush.linearGradient(
            listOf(Color(0xFFFFFDE7), Color(0xFFFFE082), Color(0xFFFFB300)),
            start = Offset(cx - outer, cy - outer),
            end = Offset(cx + outer, cy + outer)
        )
    )
    drawPath(
        path = star,
        color = Color.White.copy(alpha = 0.55f),
        style = Stroke(width = 1.4f * k, join = StrokeJoin.Round)
    )
    drawCircle(Color.White.copy(alpha = 0.85f), 2.6f * k, Offset(cx - 4f * k, cy - 5f * k))
    drawNySparkle(x(64f), y(16f), 3.6f * k * pulse, Color(0xFFFFF9DB))
    drawNySparkle(x(96f), y(40f), 3.0f * k * pulse, Color(0xFFFFE082))
}

private fun DrawScope.drawNySnowmanAccessory(
    ox: Float,
    oy: Float,
    k: Float,
    phase: Float
) {
    fun x(v: Float) = ox + v * k
    fun y(v: Float) = oy + v * k
    val twoPi = (PI * 2.0).toFloat()
    val bob = sin(phase * twoPi).toFloat() * 1.5f
    val cx = x(82f)
    val dy = bob * k
    // Мягкая тень и сияние.
    drawOval(
        color = Color(0x33101838),
        topLeft = Offset(cx - 14f * k, y(93f) + dy),
        size = Size(28f * k, 7f * k)
    )
    // Нижний снежный шар.
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White, Color(0xFFF0F7FF), Color(0xFFC9DDF7)),
            center = Offset(cx - 4f * k, y(84f) + dy),
            radius = 16f * k
        ),
        radius = 13f * k,
        center = Offset(cx, y(82f) + dy)
    )
    // Голова.
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White, Color(0xFFF2F8FF), Color(0xFFD4E5FA)),
            center = Offset(cx - 3f * k, y(65f) + dy),
            radius = 12f * k
        ),
        radius = 9f * k,
        center = Offset(cx, y(64f) + dy)
    )
    // Глазки-угольки и улыбка.
    drawCircle(Color(0xFF2B3142), 1.5f * k, Offset(cx - 3.2f * k, y(61.5f) + dy))
    drawCircle(Color(0xFF2B3142), 1.5f * k, Offset(cx + 3.2f * k, y(61.5f) + dy))
    drawCircle(Color(0xFFFF8A00), 1.5f * k, Offset(cx, y(66f) + dy))
    val smile = Path().apply {
        moveTo(cx - 3.5f * k, y(69f) + dy)
        quadraticBezierTo(cx, y(72f) + dy, cx + 3.5f * k, y(69f) + dy)
    }
    drawPath(smile, Color(0xFF2B3142), style = Stroke(width = 1.3f * k, cap = StrokeCap.Round))
    // Пуговки.
    drawCircle(Color(0xFF2B3142), 1.4f * k, Offset(cx, y(78f) + dy))
    drawCircle(Color(0xFF2B3142), 1.4f * k, Offset(cx, y(84f) + dy))
    // Красный шарф.
    drawRoundRect(
        color = Color(0xFFE11D38),
        topLeft = Offset(cx - 8f * k, y(72f) + dy),
        size = Size(16f * k, 4f * k),
        cornerRadius = CornerRadius(2f * k, 2f * k)
    )
    drawRoundRect(
        color = Color(0xFFB3122A),
        topLeft = Offset(cx + 4f * k, y(73f) + dy),
        size = Size(4f * k, 10f * k),
        cornerRadius = CornerRadius(1.6f * k, 1.6f * k)
    )
    // Шапочка.
    drawRoundRect(
        color = Color(0xFF2B3142),
        topLeft = Offset(cx - 7f * k, y(55f) + dy),
        size = Size(14f * k, 2.4f * k),
        cornerRadius = CornerRadius(1f * k, 1f * k)
    )
    drawRoundRect(
        color = Color(0xFF3B4664),
        topLeft = Offset(cx - 5f * k, y(47f) + dy),
        size = Size(10f * k, 8f * k),
        cornerRadius = CornerRadius(1.5f * k, 1.5f * k)
    )
    // Веточки-ручки.
    drawLine(Color(0xFF6B4226), Offset(cx - 11f * k, y(80f) + dy), Offset(cx - 20f * k, y(74f) + dy), strokeWidth = 1.8f * k, cap = StrokeCap.Round)
    drawLine(Color(0xFF6B4226), Offset(cx - 15f * k, y(78f) + dy), Offset(cx - 19f * k, y(79f) + dy), strokeWidth = 1.5f * k, cap = StrokeCap.Round)
    drawLine(Color(0xFF6B4226), Offset(cx + 11f * k, y(80f) + dy), Offset(cx + 20f * k, y(74f) + dy), strokeWidth = 1.8f * k, cap = StrokeCap.Round)
    drawLine(Color(0xFF6B4226), Offset(cx + 15f * k, y(78f) + dy), Offset(cx + 19f * k, y(79f) + dy), strokeWidth = 1.5f * k, cap = StrokeCap.Round)
    drawNySparkle(x(100f), y(56f), 3f * k, Color.White.copy(alpha = 0.85f))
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
                    // Шапка с кнопкой закрытия и счётчиком Новогодних жетонов.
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
                                text = "Новогодние жетоны за вход, посты, отзывы и Адвент",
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
                        if (state.tokens > 0) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Text(
                                    text = "${state.tokens} Токенов",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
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
    val previewAll = state.adventPreviewAll
    val active = isNewYearEventActive(today) || previewAll
    val days = if (previewAll) {
        nyAdventPreviewDays(today)
    } else {
        nyAdventCountdownDays(today, state.nyAdventClaimed)
    }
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
                                val claimed = previewAll || state.nyAdventClaimed.contains(day.key)
                                val rewardItem = nyRewardShopItem(day.reward)
                                val rewardEquipped = when (val reward = day.reward) {
                                    is NyReward.Outline -> state.nyOutline == reward.outline
                                    is NyReward.Accessory -> state.nyAccessory == reward.accessory
                                    is NyReward.Background -> state.nyBackground == reward.background
                                    is NyReward.Tokens -> false
                                }
                                NyAdventDoor(
                                    day = day,
                                    // В тест-режиме все дверки уже открыты:
                                    // не подсвечиваем одну как «сегодняшнюю».
                                    today = if (previewAll) LocalDate.of(1999, 1, 1) else today,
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
            NyAccessory.BELL,
            NyAccessory.STAR,
            NyAccessory.SNOWMAN -> Box(
                modifier = modifier,
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawNyAvatarAccessory(reward.accessory, 0.35f)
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
    val nowMillis by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(500)
        }
    }
    val slotIndex = nyShopSlotIndex(nowMillis)
    val remainingMillis = nyShopSlotRemainingMillis(nowMillis)
    val showcase = remember(slotIndex) { nyStockShowcase(slotIndex) }
    val countdown = formatNyCountdown(remainingMillis)
    val slotLabel = (slotIndex % 10000L).toString().padStart(4, '0')

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Text(
                    text = "Новогодний ларёк",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Сток как в Blox Fruits: каждые 2 часа новый завоз, одинаковый для всех игроков!",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF16325C),
                    contentColor = Color(0xFFEAF4FF),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⏳",
                            fontSize = 20.sp
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Обновление ларька через",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB9D8FF)
                            )
                            Text(
                                text = countdown,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFE082)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x33FFFFFF),
                            contentColor = Color(0xFFEAF4FF)
                        ) {
                            Text(
                                text = "Завоз #$slotLabel",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "В этом завозе: 2 обводки, 2 аксессуара и 1 элитный фон. Успей забрать до обновления!",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        NyShopGroup(
            title = "Элитный фон в завозе",
            items = listOf(showcase.background),
            state = state,
            onTryOn = onTryOn
        )
        Spacer(Modifier.height(4.dp))
        NyShopGroup(
            title = "Обводки в завозе",
            items = showcase.outlines,
            state = state,
            onTryOn = onTryOn
        )
        Spacer(Modifier.height(4.dp))
        NyShopGroup(
            title = "Аксессуары в завозе",
            items = showcase.accessories,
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
                            else -> "Цена: ${item.price} жетонов"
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
                            text = if (canBuy) "Купить · ${item.price}" else "Мало жетонов",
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
    // В предпросмотре показываем именно твою аватарку и примеряемый предмет,
    // явно передавая параметры, чтобы не подтягивались чужие обводки.
    val previewBackground = if (item.background != NyBackground.NONE) {
        item.background
    } else {
        state.nyBackground
    }
    val previewOutline = if (item.outline != NyOutline.NONE) item.outline else state.nyOutline
    val previewAccessory = if (item.accessory != NyAccessory.NONE) item.accessory else state.nyAccessory
    val avatarSize = if (item.background != NyBackground.NONE) 50.dp else 60.dp
    Box(
        modifier = Modifier
            .size(width = 90.dp, height = 84.dp)
            .clip(RoundedCornerShape(18.dp)),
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
                                MaterialTheme.colorScheme.surfaceContainerHighest,
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    )
            )
        }
        CookieAvatar(
            imageUrl = me?.avatarUrl ?: "",
            name = me?.displayName ?: "Г",
            shape = me?.shape ?: AvatarShapeKind.COOKIE,
            size = avatarSize,
            spin = false,
            nyOutline = previewOutline,
            nyAccessory = previewAccessory
        )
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
                                text = if (state.nyTokens >= item.price) "Купить · ${item.price} жетонов" else "Мало жетонов",
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
