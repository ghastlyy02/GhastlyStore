package com.ghastlystore.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

enum class AppTab(val label: String, val shortLabel: String) {
    APPS("Приложения", "Прил."),
    GAMES("Игры", "Игры"),
    FEED("Лента", "Лента"),
    NEWS("Новости", "Новости"),
    CHATS("Мессенджер", "Мессенджер"),
    PROFILE("Профиль", "Профиль")
}

/** Тип публикации: обычное приложение или игра. */
/**
 * Тип публикации в каталоге. `id` совпадает со значением колонки `kind`
 * в Supabase, `section` — подпись раздела в фильтре.
 */
enum class StoreKind(val label: String, val id: String, val section: String) {
    APP("Приложение", "app", "Приложения"),
    GAME("Игра", "game", "Игры"),
    LAUNCHER("Лаунчер", "launcher", "Лаунчеры"),
    WIDGET("Виджет", "widget", "Виджеты"),
    ICON_PACK("Иконки", "icon_pack", "Иконки"),
    WALLPAPER("Обои", "wallpaper", "Обои"),
    CUSTOM_APP("Приложение для кастома", "custom_app", "Кастом");

    companion object {
        fun from(raw: String): StoreKind =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: APP

        /** Все разделы каталога в порядке фильтра. */
        fun sections(): List<StoreKind> = values().toList()

        /** APK-разделы: их можно скачать и установить как приложение. */
        fun apkKinds(): List<StoreKind> = listOf(APP, GAME, LAUNCHER, ICON_PACK, CUSTOM_APP)
    }
}

/** Статус публикации в каталоге. */
enum class AppStatus(val label: String, val id: String) {
    RELEASED("Опубликовано", "released"),
    IN_DEVELOPMENT("В разработке", "in_development");

    companion object {
        fun from(raw: String): AppStatus =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: RELEASED
    }
}

/** Проверка модератором: ждёт, одобрено или отклонено. */
enum class ModerationStatus(val label: String, val id: String) {
    PENDING("Ждёт проверки модерации", "pending"),
    APPROVED("Одобрено", "approved"),
    REJECTED("Отклонено", "rejected");

    companion object {
        fun from(raw: String): ModerationStatus =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: APPROVED
    }
}

/**
 * Цвет подложки карточки приложения.
 * Пастельные варианты всегда рисуются с тёмным контрастным текстом.
 */
enum class CardColor(
    val label: String,
    val id: String,
    val base: Long
) {
    STANDARD("Стандартный", "standard", 0L),
    CREAM("Кремово-фиолетовый", "cream", 0xFFF2E7FA),
    GREEN("Нежно-зелёный", "green", 0xFFDDF3E2),
    BLUE("Нежно-голубой", "blue", 0xFFDDECFC);

    val pastel: Boolean get() = this != STANDARD

    companion object {
        /**
         * Цвет строго из apps.card_color. Пусто, null или незнакомое
         * значение — только тогда стандартный (без хардкода пастели).
         */
        fun from(raw: String): CardColor {
            val clean = raw.trim().lowercase(Locale.US)
            if (clean.isEmpty() || clean == "null") return STANDARD
            return values().firstOrNull { it.id == clean } ?: STANDARD
        }
    }
}

/** Обязательный тёмный контраст для пастельных карточек (и в тёмной теме). */
val PastelTitleColor: Color = Color(0xFF1C1B1F)
val PastelBodyColor: Color = Color(0xFF49454F)

/** Шесть цветных тем Material You. */
enum class UiTheme(val label: String, val id: String, val subtitle: String) {
    OCEAN("Pixel Ocean", "ocean", "Сине-мятная прохлада"),
    LAVENDER("Pixel Lavender", "lavender", "Пастельная сирень"),
    MATCHA("Pixel Matcha", "matcha", "Оливково-персиковый уют"),
    CORAL("Pixel Coral", "coral", "Кораллово-розовый закат"),
    SKY("Pixel Sky", "sky", "Небесно-голубой бриз"),
    HONEY("Pixel Honey", "honey", "Тёплый медово-золотой");

    companion object {
        fun from(raw: String): UiTheme =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: OCEAN
    }
}

/** Ник владельца проекта: только он пишет официальные новости. */
const val OWNER_USERNAME = "!Ghastly"

/** Эксклюзивный разработчик официальной карточки. */
const val OFFICIAL_DEVELOPER_ID = "owner"

/** Фиксированный UUID официальной карточки Ghastly Tok (для отзывов в Supabase). */
const val OFFICIAL_APP_ID = "a1a1a1a1-0000-4000-8000-000000000001"

const val OFFICIAL_APP_NAME = "Ghastly Tok"

fun isOwnerName(name: String): Boolean =
    name.trim().equals(OWNER_USERNAME, ignoreCase = true)

/** Формы аватарки: картинка обрезается по фигуре, маска плавно вращается. */
enum class AvatarShapeKind(val label: String, val id: String) {
    COOKIE("Печенька", "cookie"),
    CLOVER("Клевер", "clover"),
    CIRCLE("Круг", "circle"),
    SQUIRKLE("Сквиркл", "squirkle"),
    FLOWER("Цветок", "flower");

    companion object {
        fun from(raw: String): AvatarShapeKind =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: COOKIE
    }
}

/** Категории официальных новостей (фильтр в ленте). */
object NewsCategories {
    const val DEFAULT = "Обновления магазина"
    val all = listOf(
        "Обновления магазина",
        "Моды",
        "Лаунчеры",
        "Анонсы",
        "Гайды"
    )
}

/** Бейджи профиля (до трёх рядом с ником). */
enum class BadgeKind(
    val label: String,
    val short: String,
    val description: String
) {
    MODERATOR(
        "Модератор",
        "MOD",
        "Бейдж модератора: проверка приложений, удаление нарушающего контента и предупреждения авторам."
    ),
    DEVELOPER(
        "Developer",
        "DEV",
        "Бейдж разработчика. Выдаётся после одобрения заявки: 7 быстрых тапов по заголовку GhastlyStore."
    ),
    /**
     * «Первопроходец» — чисто косметический бейдж тем, кто тестировал
     * GhastlyStore до релиза 1.0.0. Служебных прав не даёт.
     */
    EARLY_TESTER(
        "Первопроходец",
        "EARLY",
        "Тестировал GhastlyStore до релиза 1.0.0"
    ),
    BRO(
        "BRO",
        "BRO",
        "Тёплый оранжевый бейдж для друзей. Выдаётся промокодом из Supabase."
    );

    companion object {
        fun from(raw: String): BadgeKind? {
            val value = raw.trim().lowercase(Locale.US)
            if (value == "tester" || value == "qa") return EARLY_TESTER
            return values().firstOrNull { it.id().equals(value, ignoreCase = true) }
        }

        fun fromList(raw: String): List<BadgeKind> =
            raw.split(',', ';', ' ')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapNotNull { from(it) }
                .distinct()
    }

    fun id(): String = name.lowercase(Locale.US)
}

/** Фон карточной панельки за аватаркой и ником. */
enum class BannerStyle(
    val label: String,
    val id: String,
    val exclusive: Boolean
) {
    PLAIN("Чистый", "plain", false),
    AURORA("Aurora", "aurora", true),
    GRID("Grid", "grid", true),
    WAVES("Waves", "waves", true),
    CONFETTI("Confetti", "confetti", true);

    companion object {
        fun from(raw: String): BannerStyle =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: PLAIN

        fun exclusive(): List<BannerStyle> = values().filter { it.exclusive }
    }
}

data class Review(
    val id: String,
    val appId: String,
    val author: String,
    val stars: Int,
    val text: String,
    val date: String,
    val initialLikes: Int = 0,
    val initialLiked: Boolean = false,
    val initialLikedByAuthor: Boolean = false,
    val createdAt: String = ""
) {
    var likes by mutableStateOf(initialLikes)
    var liked by mutableStateOf(initialLiked)
    var likedByAuthor by mutableStateOf(initialLikedByAuthor)
}

/** Запись официальной ленты (таблица news). */
data class NewsItem(
    val id: String,
    val title: String,
    val content: String,
    val mediaUrl: String,
    val mediaType: String,
    val date: String,
    val createdAt: String = "",
    val category: String = NewsCategories.DEFAULT
) {
    val hasMedia: Boolean get() = mediaUrl.isNotBlank()
    val isVideo: Boolean
        get() = mediaType.equals("video", ignoreCase = true) ||
            mediaUrl.matches(Regex(".*\\.(mp4|webm|mov|mkv|m4v)(\\?.*)?", RegexOption.IGNORE_CASE))
}

/** Пользовательский пост (таблица posts). */
data class Post(
    val id: String,
    val userId: String,
    val username: String,
    val content: String,
    val mediaUrl: String,
    val mediaType: String,
    val date: String,
    val createdAt: String = "",
    val initialLikes: Int = 0,
    val initialLiked: Boolean = false
) {
    var likes by mutableStateOf(initialLikes)
    var liked by mutableStateOf(initialLiked)
    val hasMedia: Boolean get() = mediaUrl.isNotBlank()
    val isVideo: Boolean
        get() = mediaType.equals("video", ignoreCase = true) ||
            mediaUrl.matches(Regex(".*\\.(mp4|webm|mov|mkv|m4v)(\\?.*)?", RegexOption.IGNORE_CASE))
}

/**
 * Комментарий к посту или приложению.
 * targetType: "post" | "app". Ответ хранит ссылку на родительский комментарий
 * и краткую цитату, чтобы показывать её над текстом ответа.
 */
data class Comment(
    val id: String,
    val targetType: String,
    val targetId: String,
    val userId: String,
    val username: String,
    val body: String,
    val replyToId: String = "",
    val replyToName: String = "",
    val replyToText: String = "",
    val createdAt: String = "",
    val date: String = "",
    val initialLikes: Int = 0,
    val initialLiked: Boolean = false,
    val initialLikedByAuthor: Boolean = false
) {
    var likes by mutableStateOf(initialLikes)
    var liked by mutableStateOf(initialLiked)
    var likedByAuthor by mutableStateOf(initialLikedByAuthor)
}

/** Светлая / тёмная тема или как в системе. */
enum class UiMode(val label: String, val id: String) {
    SYSTEM("Системная", "system"),
    LIGHT("Светлая", "light"),
    DARK("Тёмная", "dark");

    companion object {
        fun from(raw: String): UiMode =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: SYSTEM
    }
}

/**
 * Стиль интерфейса в духе Material 3 Expressive:
 * MD3 — спокойные карточки, Glass — полупрозрачное стекло с обводкой,
 * Expressive — крупные асимметричные формы и мягкие градиенты.
 */
enum class UiStyle(val label: String, val id: String, val subtitle: String) {
    MD3("Material You", "md3", "Спокойный Material 3"),
    GLASS("Liquid Glass", "glass", "Прозрачное стекло"),
    EXPRESSIVE("Expressive", "expressive", "Крупные живые формы");

    companion object {
        fun from(raw: String): UiStyle =
            values().firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) } ?: MD3
    }
}

/** Профиль (таблица profiles, id = уникальный device id). */
data class Profile(
    val id: String,
    val username: String,
    /** Отдельный @username (колонка `at_username`), необязателен. */
    val atUsername: String? = null,
    val bio: String,
    val avatarUrl: String,
    val shape: AvatarShapeKind = AvatarShapeKind.COOKIE,
    val rotateAvatarShape: Boolean = false,
    val ghostFrame: Boolean = false,
    /** Колонка `avatar_frame`: id выбранной обводки ("" — без обводки). */
    val avatarFrame: String = "",
    /** Колонка `avatar_accessory`: id выбранного аксессуара ("" — без аксессуара). */
    val avatarAccessory: String = "",
    val banner: BannerStyle = BannerStyle.PLAIN,
    val bannerColor: Long = 0L,
    val badges: Set<BadgeKind> = emptySet(),
    val selectedBadges: List<BadgeKind> = emptyList(),
    /** Колонка `last_seen_at` в profiles: ISO-время последней активности. */
    val lastSeenAt: String = "",
    /**
     * Колонка `unlocked_winter_items` в profiles: id новогодних предметов,
     * полученных из Адвента и ларька (например `outline:aurora`, `bg:aurora_trees`).
     * Нужна, чтобы награда не терялась при переустановке и была видна в гардеробе.
     */
    val unlockedWinterItems: Set<String> = emptySet(),
    /**
     * Колонка `advent_claimed_days` в profiles: строковые номера дней
     * (1..31), открытых в Адвент-календаре. Полный набор включает
     * тест-режим предпросмотра всех окошек для создателя.
     */
    val adventClaimedDays: Set<String> = emptySet()
) {
    val displayName: String get() = username.ifBlank { "Без имени" }
    val initial: String get() = username.trim().take(1).uppercase(Locale.getDefault()).ifBlank { "?" }
    val isOwner: Boolean get() = isOwnerName(username)
    /**
     * Бейджи рядом с ником в постах, комментариях, чатах и списках:
     * максимум два. Все остальные видны только внутри профиля.
     */
    val visibleBadges: List<BadgeKind>
        get() = selectedBadges.filter { badges.contains(it) }.distinct().take(2)

    /** Время последней активности в миллисах; null — если метки нет или она битая. */
    fun lastSeenMillis(): Long? {
        val raw = lastSeenAt.trim()
        if (raw.isEmpty()) return null
        return runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }
            .recoverCatching { Instant.parse(raw).toEpochMilli() }
            .recoverCatching {
                LocalDateTime.parse(raw).toInstant(ZoneOffset.UTC).toEpochMilli()
            }
            .getOrNull()
    }

    /** Зелёный кружок: активность меньше 2 минут назад. */
    fun isOnline(now: Long = System.currentTimeMillis()): Boolean {
        val seen = lastSeenMillis() ?: return false
        return now - seen < ONLINE_WINDOW_MS
    }

    /**
     * Статус под ником: «в сети», «был(а) 5 мин. назад», «был(а) сегодня в 14:20»,
     * «был(а) вчера в 23:10», «был(а) 21 декабря». Пустая метка — «был(а) давно».
     */
    fun presenceText(now: Long = System.currentTimeMillis()): String {
        val seen = lastSeenMillis() ?: return "был(а) давно"
        val diff = (now - seen).coerceAtLeast(0L)
        if (diff < ONLINE_WINDOW_MS) return "в сети"
        if (diff < 60L * 60_000L) {
            val minutes = (diff / 60_000L).coerceAtLeast(1L)
            return "был(а) $minutes мин. назад"
        }
        val zone = ZoneId.systemDefault()
        val seenAt = Instant.ofEpochMilli(seen).atZone(zone)
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val time = seenAt.format(TIME_FORMAT)
        return when (seenAt.toLocalDate()) {
            today -> "был(а) сегодня в $time"
            today.minusDays(1) -> "был(а) вчера в $time"
            else -> "был(а) ${seenAt.dayOfMonth} ${MONTHS_RU[seenAt.monthValue - 1]}"
        }
    }

    companion object {
        /** Окно «в сети»: 2 минуты. */
        const val ONLINE_WINDOW_MS = 2L * 60_000L
        private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        private val MONTHS_RU = listOf(
            "января", "февраля", "марта", "апреля", "мая", "июня",
            "июля", "августа", "сентября", "октября", "ноября", "декабря"
        )
    }
}

/**
 * Подарок пользователю (таблица user_gifts в Supabase).
 * Поля названы как колонки таблицы, чтобы JSON-маппинг был прямым.
 */
data class UserGift(
    val id: String,
    val gift_id: String,
    val sender_id: String,
    val sender_avatar: String = "",
    val sender_name: String = "",
    val receiver_id: String,
    val message: String = "",
    val created_at: String = ""
) {
    /** Карточка подарка из каталога (null — если подарок удалён из каталога). */
    val catalogItem: GiftCatalogItem? get() = GiftCatalog.byId(gift_id)
}

/** Векторная картинка подарка. PNG-подарки используют imageUrl в GiftCatalogItem. */
enum class GiftArt(val id: String) {
    CRYSTAL_HEART("crystal_heart"),
    GOLD_CROWN("gold_crown"),
    SPACE_GHOST("space_ghost"),
    NEON_CRYSTAL("neon_crystal"),
    HOLIDAY_CAKE("holiday_cake"),
    DIAMOND_CUP("diamond_cup")
}

/**
 * Подарок в каталоге: цена в токенах, векторная картинка или PNG.
 * Чтобы добавить новый подарок, достаточно новой записи в GiftCatalog.items.
 */
data class GiftCatalogItem(
    val id: String,
    val name: String,
    val description: String,
    val priceTokens: Int,
    val art: GiftArt,
    /** Зарезервировано под будущие PNG-подарки; для вектора пусто. */
    val imageUrl: String = "",
    /** Редкость для акцента карточки: "common", "rare", "epic", "legendary". */
    val rarity: String = "common",
    /** Имя drawable в res/drawable (например "gift_custom_1") для PNG-подарка. */
    val drawableResName: String? = null,
    /** Индивидуальный цвет фона карточки: "#1E4E8C", "#166534", "#6B21A8"… */
    val backdropColorHex: String? = null,
    /** Эксклюзивный подарок: фирменный градиент и цена продажи 70%. */
    val exclusive: Boolean = false
) {
    /** Двухуровневое оформление: эксклюзив по флагу или цене от 300 токенов. */
    val isExclusive: Boolean get() = exclusive || priceTokens >= 300
}

/**
 * Каталог подарков и витрина ларька.
 * Витрина меняется каждые 4 часа: slotIndex = epochSeconds / 14400.
 */
object GiftCatalog {
    /** Период обновления ларька — 4 часа. */
    const val SHOP_PERIOD_SECONDS: Long = 4L * 60L * 60L

    /** Сколько подарков показывается в ларьке за один слот. */
    const val SHOP_SLOT_SIZE: Int = 4

    val items: List<GiftCatalogItem> = listOf(
        GiftCatalogItem(
            id = "crystal_heart",
            name = "Хрустальное сердце",
            description = "Прозрачное сердце с мягким внутренним сиянием.",
            priceTokens = 25,
            art = GiftArt.CRYSTAL_HEART,
            rarity = "rare",
            backdropColorHex = "#6B21A8",
            exclusive = false
        ),
        GiftCatalogItem(
            id = "gold_crown",
            name = "Золотая корона",
            description = "Корона для тех, кто всегда на высоте.",
            priceTokens = 40,
            art = GiftArt.GOLD_CROWN,
            rarity = "epic",
            backdropColorHex = "#9A3412",
            exclusive = false
        ),
        GiftCatalogItem(
            id = "space_ghost",
            name = "Космический призрак",
            description = "Маленький дух в шлеме, прилетевший с орбиты.",
            priceTokens = 30,
            art = GiftArt.SPACE_GHOST,
            rarity = "rare",
            backdropColorHex = "#1E4E8C",
            exclusive = false
        ),
        GiftCatalogItem(
            id = "neon_crystal",
            name = "Неоновый кристалл",
            description = "Яркий кристалл с неоновой подсветкой граней.",
            priceTokens = 20,
            art = GiftArt.NEON_CRYSTAL,
            rarity = "common",
            backdropColorHex = "#166534",
            exclusive = false
        ),
        GiftCatalogItem(
            id = "holiday_cake",
            name = "Праздничный торт",
            description = "Свежий торт со свечкой — просто так, для настроения.",
            priceTokens = 15,
            art = GiftArt.HOLIDAY_CAKE,
            rarity = "common",
            backdropColorHex = "#9A3412",
            exclusive = false
        ),
        GiftCatalogItem(
            id = "diamond_cup",
            name = "Алмазный кубок",
            description = "Главный приз за победу в чём угодно.",
            priceTokens = 50,
            art = GiftArt.DIAMOND_CUP,
            rarity = "legendary",
            backdropColorHex = "#1E4E8C",
            exclusive = false
        ),
        GiftCatalogItem(
            id = "konata_exclusive",
            name = "Конота-тян",
            description = "Эксклюзивный синий подарок с Конотой — для самых щедрых.",
            priceTokens = 300,
            art = GiftArt.CRYSTAL_HEART,
            rarity = "legendary",
            drawableResName = "gift_custom_1",
            backdropColorHex = "#1D4ED8",
            exclusive = true
        )
    )

    fun byId(id: String): GiftCatalogItem? =
        items.firstOrNull { it.id == id.trim().lowercase(Locale.US) }

    /** Номер 4-часового слота ларька. */
    fun slotIndex(epochSeconds: Long = System.currentTimeMillis() / 1000L): Long =
        epochSeconds / SHOP_PERIOD_SECONDS

    /** Сколько секунд осталось до следующего обновления ассортимента. */
    fun secondsUntilRefresh(nowMs: Long = System.currentTimeMillis()): Long {
        val nowSec = nowMs / 1000L
        val nextBoundary = (slotIndex(nowSec) + 1L) * SHOP_PERIOD_SECONDS
        return (nextBoundary - nowSec).coerceAtLeast(0L)
    }

    /** Четыре подарка текущего слота — детерминированно меняются каждые 4 часа. */
    fun shopItems(epochSeconds: Long = System.currentTimeMillis() / 1000L): List<GiftCatalogItem> {
        if (items.isEmpty()) return emptyList()
        val count = SHOP_SLOT_SIZE.coerceAtMost(items.size)
        val start = ((slotIndex(epochSeconds) * 2L) % items.size).toInt()
        return (0 until count).map { offset -> items[(start + offset) % items.size] }
    }
}

/** Счётчики и состояние подписки для мини-карточки и профиля. */
data class SocialStats(
    val followers: Int = 0,
    val following: Int = 0,
    val friends: Int = 0,
    val iFollow: Boolean = false,
    val followsMe: Boolean = false
) {
    val mutual: Boolean get() = iFollow && followsMe
}

/** Режим экрана входа. */
enum class AuthMode(val label: String) {
    LOGIN("Вход"),
    REGISTER("Регистрация")
}

/** Личное сообщение (таблица direct_messages). */
data class DirectMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val recipientId: String,
    val recipientName: String,
    val body: String,
    val createdAt: String,
    val date: String,
    val mediaUrl: String = "",
    /** Колонка is_read в direct_messages: прочитано ли сообщение получателем. */
    val isRead: Boolean = false
) {
    val hasMedia: Boolean get() = mediaUrl.isNotBlank()
}

/** Сводка диалога для списка чатов. */
data class DialogSummary(
    val peerId: String,
    val peerName: String,
    val lastText: String,
    val lastDate: String,
    val lastCreatedAt: String,
    val outbound: Boolean,
    /** Прочитано ли наше последнее сообщение (is_read из Supabase). */
    val lastIsRead: Boolean = false
)

/** Верхнее уведомление о награде. */
data class RewardToast(
    val title: String,
    val message: String,
    val badge: BadgeKind? = null,
    val stamp: Long = System.currentTimeMillis()
)

/** Виды уведомлений, у которых в ящике есть особое поведение. */
object NotificationKinds {
    /** Заявка в разработчики, пришедшая !Ghastly и модераторам. */
    const val DEV_APPLY = "dev_apply"

    /** Та же заявка после решения конкретного модератора. */
    const val DEV_APPLY_APPROVED = "dev_apply_approved"
    const val DEV_APPLY_REJECTED = "dev_apply_rejected"

    /** Ответ заявителю. */
    const val DEV_APPROVED = "dev_approved"
    const val DEV_REJECTED = "dev_rejected"

    /** Ответ на комментарий пользователя. */
    const val COMMENT_REPLY = "comment_reply"

    fun isApplication(kind: String): Boolean =
        kind == DEV_APPLY || kind == DEV_APPLY_APPROVED || kind == DEV_APPLY_REJECTED
}

/** Уведомление в ящике сообщений (таблица notifications). */
data class AppNotification(
    val id: String,
    val userId: String,
    val title: String,
    val body: String,
    val appId: String = "",
    val appName: String = "",
    val kind: String = "info",
    val isRead: Boolean = false,
    val createdAt: String = ""
) {
    val date: String get() = prettyDateTime(createdAt)
    val opensApp: Boolean get() = appId.isNotBlank() && appName.isNotBlank()

    /** Заявка в разработчики: appId — id заявителя, appName — его ник. */
    val isDevApplication: Boolean get() = NotificationKinds.isApplication(kind)
    val devApplicationPending: Boolean get() = kind == NotificationKinds.DEV_APPLY
    val applicantId: String get() = appId
    val applicantName: String get() = appName
}

enum class RepostKind(val id: String) {
    REVIEW("review"),
    POST("post")
}

/** Репост отзыва или поста (таблица reposts). */
data class RepostItem(
    val repostId: String,
    val kind: RepostKind,
    val targetId: String,
    val review: Review? = null,
    val post: Post? = null,
    val note: String = "",
    val date: String = "",
    val appName: String = ""
) {
    val key: String get() = repostKey(kind, targetId)
}

fun repostKey(kind: RepostKind, targetId: String): String = "${kind.id}:$targetId"

/** Карточка каталога: приложение или игра. */
class StoreApp(
    val id: String,
    val name: String,
    val kind: StoreKind,
    val version: String,
    val description: String,
    val iconUrl: String,
    val apkUrl: String,
    val discordUrl: String,
    initialLikes: Int = 0,
    initialReviews: List<Review> = emptyList(),
    val status: AppStatus = AppStatus.RELEASED,
    val screenshots: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val sizeMb: Float = 0f,
    val ageRating: String = "12+",
    val downloads: Int = 0,
    val developerId: String = "",
    val developerName: String = "",
    /** Колонка `is_official`: проект самого Ghastly, а не сторонняя работа. */
    val official: Boolean = false,
    /**
     * Колонка `author_badge`: "green" — сделал сам,
     * "blue" — не моё (чужая работа), "" — обычная публикация.
     */
    val authorBadge: String = "",
    /** Колонка `is_third_party`: публикация создана не автором. */
    val isThirdParty: Boolean = false,
    val createdAt: String = "",
    val authorId: String = "",
    val isCreatorApp: Boolean = false,
    val cardColor: CardColor = CardColor.STANDARD,
    /** Колонка `winter_theme`: новогодняя тема оформления карточки. */
    val winterTheme: WinterTheme = WinterTheme.NONE,
    val moderationStatus: ModerationStatus = ModerationStatus.APPROVED,
    val whatsNew: String = "",
    /** Колонка `coming_soon`: анонс «Скоро появится» без обязательного APK. */
    val comingSoon: Boolean = false
) {
    var likes by mutableStateOf(initialLikes)
    var liked by mutableStateOf(false)
    val reviews = mutableStateListOf<Review>().apply { addAll(initialReviews) }

    val averageRating: Float
        get() = if (reviews.isEmpty()) 0f else reviews.sumOf { it.stars }.toFloat() / reviews.size

    val inDevelopment: Boolean get() = status == AppStatus.IN_DEVELOPMENT
    /** Анонс без APK: в интерфейсе показывается «В разработке (скачивание пока недоступно)». */
    val isComingSoon: Boolean get() = comingSoon
    val isGame: Boolean get() = kind == StoreKind.GAME
    /** Официальный проект Ghastly: колонка `is_official` в таблице apps. */
    val isOfficial: Boolean get() = official

    /** Зелёная галочка: «сделал сам» — бейдж green, !Ghastly или is_official. */
    val isGhastlyAuthor: Boolean
        get() = authorBadge.trim().equals("green", ignoreCase = true) ||
            (authorBadge.isBlank() && (
                official ||
                    developerName.trim().equals("!Ghastly", ignoreCase = true) ||
                    isOwnerName(developerName)
                ))

    /** Синяя галочка: «не моё» — чужая работа, выложенная в каталог. */
    val isBlueAuthor: Boolean
        get() = authorBadge.trim().equals("blue", ignoreCase = true)
    val isLauncher: Boolean get() = kind == StoreKind.LAUNCHER
    val isWidget: Boolean get() = kind == StoreKind.WIDGET
    val isIconPack: Boolean get() = kind == StoreKind.ICON_PACK
    val isWallpaper: Boolean get() = kind == StoreKind.WALLPAPER

    /** Публикация без APK: обои — фото, виджеты — файл .kwgt. */
    val isFileDrop: Boolean get() = isWallpaper || isWidget

    /** Короткая плашка формата рядом с названием в карточке. */
    val formatBadge: String
        get() = when (kind) {
            StoreKind.WALLPAPER -> "Фото"
            StoreKind.WIDGET -> ".KWGT"
            StoreKind.ICON_PACK -> "Иконки"
            StoreKind.LAUNCHER -> "Лаунчер"
            StoreKind.CUSTOM_APP -> "Кастом"
            else -> "APK"
        }

    /** Подпись главной кнопки на экране публикации. */
    val actionLabel: String
        get() = when {
            isWallpaper -> "Скачать обои"
            isWidget -> "Скачать .kwgt"
            else -> "Скачать"
        }
    /** Приложение принадлежит создателю: Ghastly Tok или публикация с !Ghastly. */
    val fromCreator: Boolean
        get() = official || isCreatorApp || isOwnerName(developerName) || developerId == OFFICIAL_DEVELOPER_ID
    val pending: Boolean get() = moderationStatus == ModerationStatus.PENDING
    val rejected: Boolean get() = moderationStatus == ModerationStatus.REJECTED
    val displayDeveloper: String
        get() = when {
            developerName.isNotBlank() -> developerName
            official || isCreatorApp || isGhastlyAuthor || isOwnerName(developerName) ||
                developerId == OFFICIAL_DEVELOPER_ID -> OWNER_USERNAME
            else -> "Независимый разработчик"
        }
    val displaySize: String
        get() = if (sizeMb > 0f) String.format(Locale.US, "%.1f МБ", sizeMb) else "— МБ"
    val displayDownloads: String
        get() = when {
            comingSoon || inDevelopment -> "В разработке (скачивание пока недоступно)"
            downloads <= 0 -> "Нет скачиваний"
            downloads < 1000 -> "$downloads скачиваний"
            else -> String.format(Locale.US, "%.1f тыс.", downloads / 1000f)
        }
    val ratingLabel: String
        get() = if (reviews.isEmpty()) "—" else String.format(Locale.US, "%.1f", averageRating)

    /** Копия карточки с изменёнными полями (лайки и отзывы сохраняются). */
    fun withChanges(
        name: String = this.name,
        description: String = this.description,
        version: String = this.version,
        kind: StoreKind = this.kind,
        authorBadge: String = this.authorBadge,
        isThirdParty: Boolean = this.isThirdParty,
        sizeMb: Float = this.sizeMb,
        iconUrl: String = this.iconUrl,
        apkUrl: String = this.apkUrl,
        cardColor: CardColor = this.cardColor,
        winterTheme: WinterTheme = this.winterTheme,
        moderationStatus: ModerationStatus = this.moderationStatus,
        whatsNew: String = this.whatsNew,
        comingSoon: Boolean = this.comingSoon,
        official: Boolean = this.official
    ): StoreApp {
        val updated = StoreApp(
            id = id,
            name = name,
            kind = kind,
            version = version,
            description = description,
            iconUrl = iconUrl,
            apkUrl = apkUrl,
            discordUrl = discordUrl,
            initialLikes = likes,
            initialReviews = reviews.toList(),
            status = status,
            screenshots = screenshots,
            tags = tags,
            sizeMb = sizeMb,
            ageRating = ageRating,
            downloads = downloads,
            developerId = developerId,
            developerName = developerName,
            official = official,
            authorBadge = authorBadge,
            isThirdParty = isThirdParty,
            createdAt = createdAt,
            authorId = authorId,
            isCreatorApp = isCreatorApp,
            cardColor = cardColor,
            winterTheme = winterTheme,
            moderationStatus = moderationStatus,
            whatsNew = whatsNew,
            comingSoon = comingSoon
        )
        updated.liked = liked
        return updated
    }
}

/** Официальная карточка создателя: Ghastly Tok в разработке. */
fun officialGhastlyTok(): StoreApp = StoreApp(
    id = OFFICIAL_APP_ID,
    name = OFFICIAL_APP_NAME,
    kind = StoreKind.APP,
    version = "0.9.0-beta",
    description = "Ghastly Tok — мод TikTok в стиле Google Pixel и Material You. " +
        "Чистый минималистичный интерфейс, пастельные акценты, плавные spring-анимации " +
        "и полная поддержка тёмной темы. Внутри: лента без лишнего шума, умные жесты, " +
        "быстрый поиск, скачивание видео и аккуратные настройки приватности. " +
        "Приложение ещё в разработке: скоро здесь появятся скриншоты и кнопка установки.",
    iconUrl = "",
    apkUrl = "",
    discordUrl = "",
    status = AppStatus.IN_DEVELOPMENT,
    screenshots = emptyList(),
    tags = listOf("Material You", "TikTok Mod", "Google Pixel"),
    sizeMb = 48.6f,
    ageRating = "12+",
    downloads = 0,
    developerId = OFFICIAL_DEVELOPER_ID,
    developerName = OWNER_USERNAME,
    official = true,
    authorId = OFFICIAL_DEVELOPER_ID,
    isCreatorApp = true,
    moderationStatus = ModerationStatus.APPROVED
)

fun formatRating(value: Float): String = String.format(Locale.US, "%.1f", value)

fun todayLabel(): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())

/** ISO-дата Supabase -> «11.12.2026, 14:05». */
fun prettyDateTime(iso: String): String {
    if (iso.isBlank()) return todayLabel()
    val cleaned = iso.substringBefore('.').substringBefore('Z').removeSuffix("+00:00")
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        val parsed: Date? = parser.parse(cleaned)
        if (parsed != null) {
            SimpleDateFormat("dd.MM.yyyy · HH:mm", Locale.getDefault()).format(parsed)
        } else iso.take(10)
    } catch (e: Exception) {
        iso.take(10)
    }
}

/** ISO-дата Supabase -> «11.12.2026». */
fun prettyDate(iso: String): String {
    if (iso.isBlank()) return todayLabel()
    val cleaned = iso.substringBefore('.').substringBefore('Z').removeSuffix("+00:00")
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        val parsed: Date? = parser.parse(cleaned)
        if (parsed != null) {
            SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(parsed)
        } else iso.take(10)
    } catch (e: Exception) {
        iso.take(10)
    }
}
