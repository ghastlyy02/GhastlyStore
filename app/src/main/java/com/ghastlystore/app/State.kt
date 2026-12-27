package com.ghastlystore.app

import android.content.Context
import android.app.DownloadManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

/** Заявка на публикацию приложения или игры из Dev-режима. */
data class PublishRequest(
    val name: String,
    val kind: StoreKind,
    val category: String,
    val version: String,
    val description: String,
    val iconUrl: String,
    val apkUrl: String,
    val apkUri: Uri?,
    val apkFileName: String,
    val sizeMb: Float,
    val ageRating: String,
    val screenshots: List<Uri> = emptyList(),
    val screenshotUrls: List<String> = emptyList(),
    val cardColor: CardColor = CardColor.STANDARD,
    val iconUri: Uri? = null,
    /** Официальный проект !Ghastly: колонка `is_official`. */
    val official: Boolean = false,
    /** Сделано не мной: колонка `is_third_party`. */
    val isThirdParty: Boolean = false,
    /** Новогодняя тема карточки: колонка `winter_theme`. */
    val winterTheme: WinterTheme = WinterTheme.NONE,
    /** Анонс «Скоро появится» без обязательного APK: колонка `coming_soon`. */
    val comingSoon: Boolean = false
) {
    fun toLocalApp(
        developerId: String,
        developerName: String,
        moderationStatus: ModerationStatus = ModerationStatus.APPROVED,
        isCreatorApp: Boolean = isOwnerName(developerName)
    ): StoreApp = StoreApp(
        id = "local-${System.currentTimeMillis()}",
        name = name,
        kind = kind,
        version = version.ifBlank { "1.0.0" },
        description = description,
        iconUrl = iconUrl.ifBlank { iconUri?.toString() ?: "" },
        apkUrl = apkUrl,
        discordUrl = "",
        status = AppStatus.RELEASED,
        screenshots = screenshotUrls,
        tags = listOf(category).filter { it.isNotBlank() },
        sizeMb = sizeMb,
        ageRating = ageRating,
        downloads = 0,
        developerId = developerId,
        developerName = developerName,
        authorId = developerId,
        isCreatorApp = isCreatorApp,
        cardColor = cardColor,
        winterTheme = winterTheme,
        official = official,
        isThirdParty = isThirdParty,
        moderationStatus = moderationStatus,
        comingSoon = comingSoon
    )
}

/** Вкладки внутри профиля. */
enum class ProfileTab(val label: String) {
    POSTS("Посты"),
    GIFTS("Подарки"),
    REPOSTS("Репосты"),
    APPS("Игры и приложения")
}

/** Цель репоста: отзыв или пост + подпись. */
data class RepostTarget(
    val kind: RepostKind,
    val targetId: String,
    val note: String = "",
    val review: Review? = null,
    val post: Post? = null,
    val appName: String = ""
)

/** Сводка комментариев поста для ленты: счётчик и до трёх последних авторов. */
data class CommentPreview(
    val count: Int = 0,
    val latest: List<Comment> = emptyList()
)

/** Разделы настроек профиля (только внешний вид аккаунта). */enum class SettingsSection(val label: String) {
    PROFILE("Профиль"),
    AVATAR("Аватарка"),
    FRAME("Обводка и аксессуары"),
    BADGES("Бейджи"),
    PANEL("Панелька")
}

private val NY_OUTLINE_IDS = setOf("ice", "candy", "garland_pro")
private val NY_ACCESSORY_IDS = setOf("icicle", "hat", "garland", "candy_cane", "royal_santa")

/** Все дни месяца для тест-режима Адвента: "1".."31". */
val ADVENT_ALL_DAYS: Set<String> = (1..31).map { it.toString() }.toSet()

/** Сериализует карточку каталога в локальный кэш SharedPreferences. */
private fun catalogAppToJson(app: StoreApp): JSONObject = JSONObject().apply {
    put("id", app.id)
    put("name", app.name)
    put("kind", app.kind.id)
    put("version", app.version)
    put("description", app.description)
    put("iconUrl", app.iconUrl)
    put("apkUrl", app.apkUrl)
    put("discordUrl", app.discordUrl)
    put("likes", app.likes)
    put("status", app.status.id)
    put("screenshots", JSONArray(app.screenshots))
    put("tags", JSONArray(app.tags))
    put("sizeMb", app.sizeMb.toDouble())
    put("ageRating", app.ageRating)
    put("downloads", app.downloads)
    put("developerId", app.developerId)
    put("developerName", app.developerName)
    put("official", app.official)
    put("authorBadge", app.authorBadge)
    put("isThirdParty", app.isThirdParty)
    put("createdAt", app.createdAt)
    put("authorId", app.authorId)
    put("isCreatorApp", app.isCreatorApp)
    put("cardColor", app.cardColor.id)
    put("winterTheme", app.winterTheme.id)
    put("moderationStatus", app.moderationStatus.id)
    put("whatsNew", app.whatsNew)
    put("comingSoon", app.comingSoon)
}

private fun stringList(json: JSONObject, key: String): List<String> {
    val array = json.optJSONArray(key) ?: return emptyList()
    val result = ArrayList<String>(array.length())
    for (i in 0 until array.length()) {
        val value = array.optString(i).trim()
        if (value.isNotEmpty()) result += value
    }
    return result
}

/** Восстанавливает карточку каталога из локального кэша. */
private fun catalogAppFromJson(json: JSONObject): StoreApp? = runCatching {
    val id = json.optString("id").trim()
    if (id.isBlank()) return@runCatching null
    StoreApp(
        id = id,
        name = json.optString("name"),
        kind = StoreKind.from(json.optString("kind")),
        version = json.optString("version"),
        description = json.optString("description"),
        iconUrl = json.optString("iconUrl"),
        apkUrl = json.optString("apkUrl"),
        discordUrl = json.optString("discordUrl"),
        initialLikes = json.optInt("likes", 0),
        status = AppStatus.from(json.optString("status")),
        screenshots = stringList(json, "screenshots"),
        tags = stringList(json, "tags"),
        sizeMb = json.optDouble("sizeMb", 0.0).toFloat(),
        ageRating = json.optString("ageRating", "12+"),
        downloads = json.optInt("downloads", 0),
        developerId = json.optString("developerId"),
        developerName = json.optString("developerName"),
        official = json.optBoolean("official", false),
        authorBadge = json.optString("authorBadge"),
        isThirdParty = json.optBoolean("isThirdParty", false),
        createdAt = json.optString("createdAt"),
        authorId = json.optString("authorId"),
        isCreatorApp = json.optBoolean("isCreatorApp", false),
        cardColor = CardColor.from(json.optString("cardColor")),
        winterTheme = WinterTheme.from(json.optString("winterTheme")),
        moderationStatus = ModerationStatus.from(json.optString("moderationStatus")),
        whatsNew = json.optString("whatsNew"),
        comingSoon = json.optBoolean("comingSoon", false)
    )
}.getOrNull()

/** Всё состояние приложения: аккаунт, данные, вкладки, диалоги и сеть. */
class StoreState(
    val context: Context,
    val supabase: SupabaseClient,
    val scope: CoroutineScope,
    val snackbar: SnackbarHostState,
    val deviceId: String
) {
    val apps = mutableStateListOf<StoreApp>()
    private val catalogPrefs by lazy {
        context.getSharedPreferences("ghastly_catalog_cache", Context.MODE_PRIVATE)
    }
    val news = mutableStateListOf<NewsItem>()
    val feed = mutableStateListOf<Post>()
    val authorProfiles = mutableStateMapOf<String, Profile>()
    val profilesById = mutableStateMapOf<String, Profile>()

    var tab by mutableStateOf(AppTab.APPS)
    /** Растёт при переключении вкладки — экраны сбрасывают прокрутку наверх. */
    var tabScrollReset by mutableIntStateOf(0)
    var devMode by mutableStateOf(LocalPrefs.devUnlocked(context))
    // 7 быстрых тапов по заголовку «GhastlyStore» — заявка в разработчики.
    var titleTaps by mutableIntStateOf(0)
    private var lastTitleTapAt = 0L
    var devHint by mutableStateOf<String?>(null)

    // Тема
    var theme by mutableStateOf(LocalPrefs.theme(context))
    var uiMode by mutableStateOf(LocalPrefs.uiMode(context))
    var uiStyle by mutableStateOf(LocalPrefs.uiStyle(context))
    // Новый переключатель стилей GhastlyStore: MD3 (по умолчанию) и Liquid Glass.
    var ghastlyUiStyle by mutableStateOf(LocalPrefs.ghastlyUiStyle(context))
    var ghastlyRefraction by mutableStateOf(LocalPrefs.ghastlyRefraction(context))
    /** Растёт при смене темы/палитры: шторка настроек сбрасывает вложенные модалки. */
    var appearanceRevision by mutableIntStateOf(0)
        private set
    /** Растёт при внешнем запросе закрыть настройки (системная «Назад»). */
    var appSettingsCloseRequest by mutableIntStateOf(0)
        private set

    // Смешнявки: Коната на волнистой линии и «Материал Слоп».
    var konataEnabled by mutableStateOf(LocalPrefs.konataEnabled(context))
    var materialSlop by mutableStateOf(LocalPrefs.materialSlop(context))

    // Новогодний снегопад поверх всех экранов (до 8 января включительно).
    var snowfallEnabled by mutableStateOf(LocalPrefs.snowfallEnabled(context))

    // Новогодний ивент: Новогодние жетоны (winter_tokens) тратятся в ларьке.
    private val bootAccountId: String =
        LocalPrefs.sessionId(context)?.takeIf { it.isNotBlank() } ?: deviceId
    var nyTokens by mutableStateOf(LocalPrefs.nyTokens(context, bootAccountId))
    val winterTokens: Int get() = nyTokens
    // Токены (tokens) — редкая постоянная валюта: промокоды и редкие награды Адвента.
    var tokens by mutableStateOf(LocalPrefs.tokens(context, bootAccountId))
    // Подарки: полученные текущим пользователем и кэш по id профиля.
    var receivedGifts by mutableStateOf(LocalPrefs.receivedGifts(context))
    val giftsByUser = mutableStateMapOf<String, List<UserGift>>()
    var giftShopOpen by mutableStateOf(false)
    var giftShopTarget by mutableStateOf<Profile?>(null)
    var giftSending by mutableStateOf(false)
    var nyOwned by mutableStateOf(LocalPrefs.nyOwned(context))
    var nyOutline by mutableStateOf(NyOutline.from(LocalPrefs.nyOutline(context)))
    var nyAccessory by mutableStateOf(NyAccessory.from(LocalPrefs.nyAccessory(context)))
    var nyBackground by mutableStateOf(NyBackground.from(LocalPrefs.nyBackground(context)))
    var nyAdventClaimed by mutableStateOf(LocalPrefs.nyAdventClaimed(context))

    // Сезонные оверлеи
    var nyEventOpen by mutableStateOf(false)
    var funZoneOpen by mutableStateOf(false)

    // Аккаунт и сессия
    var sessionId by mutableStateOf<String?>(LocalPrefs.sessionId(context))
    var authMode by mutableStateOf(AuthMode.LOGIN)
    var authError by mutableStateOf<String?>(null)
    var authLoading by mutableStateOf(false)
    var authPrefillUser by mutableStateOf("")
    val loggedIn: Boolean get() = sessionId != null

    // Магазин
    var search by mutableStateOf("")
    var kindFilter by mutableStateOf(StoreKind.APP)
    var catalogLoading by mutableStateOf(false)
    var detailApp by mutableStateOf<StoreApp?>(null)

    // Новости: поиск и интересы
    var newsLoading by mutableStateOf(false)
    var newsQuery by mutableStateOf("")
    var newsSearchOpen by mutableStateOf(false)
    var newsFilterOpen by mutableStateOf(false)
    var selectedNewsCategories by mutableStateOf(NewsCategories.all.toSet())

    // Лента сообщества
    var feedLoading by mutableStateOf(false)
    var feedQuery by mutableStateOf("")

    // Универсальные лайки и комментарии (посты / приложения)
    var likedKeys by mutableStateOf<Set<String>>(emptySet())
    val commentsByTarget = mutableStateMapOf<String, List<Comment>>()

    /** Лента: счётчик и последние комментаторы постов — грузятся вместе с постами. */
    val commentPreviews = mutableStateMapOf<String, CommentPreview>()
    var commentsLoadingKey by mutableStateOf<String?>(null)
    var commentSending by mutableStateOf(false)

    // Профиль
    var profile by mutableStateOf<Profile?>(null)
    var profileSaving by mutableStateOf(false)
    var avatarUploading by mutableStateOf(false)
    var avatarProgress by mutableIntStateOf(0)
    private var avatarRetryJob: Job? = null
    var profileTab by mutableStateOf(ProfileTab.POSTS)
    var myPosts by mutableStateOf<List<Post>>(emptyList())
    var myReposts by mutableStateOf<List<RepostItem>>(emptyList())
    var myApps by mutableStateOf<List<StoreApp>>(emptyList())
    var repostKeys by mutableStateOf<Set<String>>(emptySet())

    // Бейджи: увеличенный просмотр и индикатор новинок
    var zoomedBadge by mutableStateOf<BadgeKind?>(null)
    var hasNewBadges by mutableStateOf(false)
    var profileSettingsOpen by mutableStateOf(false)
    var profileSettingsSection by mutableStateOf(SettingsSection.PROFILE)
    var appSettingsOpen by mutableStateOf(false)
    var promoMessage by mutableStateOf<String?>(null)
    var promoBusy by mutableStateOf(false)
    var passwordBusy by mutableStateOf(false)
        private set

    // Верхние уведомления о наградах
    var rewardToast by mutableStateOf<RewardToast?>(null)

    // Заявки в разработчики: окно заявки и развёрнутое письмо модератора.
    var devApplicationOpen by mutableStateOf(false)
    var devApplySending by mutableStateOf(false)
    var devApplyError by mutableStateOf<String?>(null)
    var devLetter by mutableStateOf<AppNotification?>(null)
    var devLetterBusy by mutableStateOf(false)
    var devRejectOpen by mutableStateOf(false)
    var devRejectReason by mutableStateOf("")
    var devRejectError by mutableStateOf<String?>(null)

    val hasDeveloperBadge: Boolean
        get() = profile?.badges?.contains(BadgeKind.DEVELOPER) == true

    // Ящик уведомлений
    var notifications by mutableStateOf<List<AppNotification>>(emptyList())
    var notificationsOpen by mutableStateOf(false)
    var notificationsLoading by mutableStateOf(false)
    private var moderatorIds: Set<String> = emptySet()

    // Редактирование приложения разработчиком
    var editingApp by mutableStateOf<StoreApp?>(null)
    var editingSaving by mutableStateOf(false)
    var editingProgress by mutableIntStateOf(0)
    private var editingAppJob: Job? = null
    var deletingApp by mutableStateOf(false)
    var moderationBusyId by mutableStateOf<String?>(null)

    // Личные сообщения
    var dialogTarget by mutableStateOf<Profile?>(null)
    var messages by mutableStateOf<List<DirectMessage>>(emptyList())
    var messagesLoading by mutableStateOf(false)
    var messagesSending by mutableStateOf(false)
    var messageError by mutableStateOf<String?>(null)
    var messageUploading by mutableStateOf(false)
    var messageUploadProgress by mutableIntStateOf(0)
    var dialogs by mutableStateOf<List<DialogSummary>>(emptyList())
    var dialogsLoading by mutableStateOf(false)

    // Друзья: id пользователей, с которыми есть связь (таблица friendships)
    var friendIds by mutableStateOf<Set<String>>(emptySet())
    var friendBusyId by mutableStateOf<String?>(null)

    // Диалоги и листы
    var showPublishApp by mutableStateOf(false)
    var showPublishNews by mutableStateOf(false)
    var showOwnerBadge by mutableStateOf(false)
    var postComposerOpen by mutableStateOf(false)
    var editingPost by mutableStateOf<Post?>(null)
    var postSaving by mutableStateOf(false)
    var postProgress by mutableIntStateOf(0)
    var authorTarget by mutableStateOf<String?>(null)
    var publicProfileTarget by mutableStateOf<Profile?>(null)
    var repostTarget by mutableStateOf<RepostTarget?>(null)

    // Социальные счётчики
    var mySocialStats by mutableStateOf(SocialStats())
    var socialStats by mutableStateOf(SocialStats())
    var socialStatsId by mutableStateOf("")
    var socialBusy by mutableStateOf(false)

    // Скачивание
    var pendingDownload by mutableStateOf<StoreApp?>(null)
    var downloadingId by mutableStateOf<String?>(null)
    var downloadProgress by mutableIntStateOf(0)
    var downloadFraction by mutableStateOf(0f)

    /** IDLE / DOWNLOADING / INSTALLING — управляет анимацией вокруг иконки. */
    var installStage by mutableStateOf(InstallStage.IDLE)
    var installingId by mutableStateOf<String?>(null)

    /** Пакеты, найденные на телефоне: appId -> packageName. */
    val installedPackages = mutableStateMapOf<String, String>()

    /** Растёт при перепроверке PackageManager, чтобы кнопки сразу обновились. */
    var installedRevision by mutableIntStateOf(0)

    // OTA-обновления приложения (таблица app_updates + bucket apks)
    var latestUpdate by mutableStateOf<AppUpdateInfo?>(null)
    var updateChecking by mutableStateOf(false)
    var updateError by mutableStateOf<String?>(null)
    var updateDialogOpen by mutableStateOf(false)
    var updateAvailable by mutableStateOf(false)
    var updateInstalling by mutableStateOf(false)
    var updateDownloadProgress by mutableIntStateOf(0)
    var updateUploading by mutableStateOf(false)
    var updateUploadProgress by mutableIntStateOf(0)
    var pendingUpdateFile by mutableStateOf<File?>(null)

    // Публикация
    var publishing by mutableStateOf(false)
    private var publishAppJob: Job? = null
    var publishAppProgress by mutableIntStateOf(0)
    var publishNewsProgress by mutableIntStateOf(0)

    var lastError by mutableStateOf<String?>(null)

    /** Id текущего аккаунта: под ним пишутся посты, отзывы, репосты и чаты. */
    val userId: String
        get() = profile?.id?.takeIf { it.isNotBlank() } ?: sessionId ?: deviceId

    /** После входа доверяем серверному балансу и перезаписываем локальный кэш. */
    private var overwriteWalletFromServer: Boolean = false

    val isOwner: Boolean get() = profile?.isOwner == true
    /** Панель создателя видна строго аккаунту !Ghastly. */
    val isCreator: Boolean
        get() = profile?.username?.trim().equals(OWNER_USERNAME, ignoreCase = true) == true
    /**
     * Аккаунт создателя !Ghastly или включённый тест-режим: все узоры
     * панельки и новогодние панельки открыты сразу, без промокодов.
     */
    val allCosmeticsUnlocked: Boolean
        get() = isCreator || devMode
    /**
     * Тест-режим предпросмотра Адвента: у создателя открыты все 31 дверка,
     * если в profiles.advent_claimed_days сохранён полный набор дней месяца.
     */
    val adventPreviewAll: Boolean
        get() = isCreator && (
            profile?.adventClaimedDays?.containsAll(ADVENT_ALL_DAYS) == true ||
                nyAdventClaimed.size >= ADVENT_ALL_DAYS.size
            )
    val canPostNews: Boolean get() = isOwner
    val canPublishApps: Boolean get() = devMode || hasDeveloperBadge

    /** Модерация: владелец аккаунта !Ghastly или бейдж модератора. */
    val canModerate: Boolean
        get() = isOwner || profile?.badges?.contains(BadgeKind.MODERATOR) == true

    val unreadNotifications: Int get() = notifications.count { !it.isRead }
    val ghostFrameEnabled: Boolean
        get() {
            val me = profile ?: return false
            if (!me.isOwner) return false
            val frameId = me.avatarFrame.trim().lowercase()
            return frameId == "ghost" || (frameId.isEmpty() && me.ghostFrame)
        }

    fun toast(message: String) {
        // Верхняя Material-пилюля вместо белой системной плашки снизу.
        TopStatusManager.notify(message)
    }

    // --------------------------------------------------------- онлайн-статус

    /** Пока приложение на экране — метка last_seen_at обновляется каждые 45 сек. */
    var presenceActive by mutableStateOf(true)
    private var presenceJob: Job? = null

    private fun startPresence() {
        if (presenceJob?.isActive == true) return
        presenceJob = scope.launch {
            while (true) {
                if (presenceActive && loggedIn) {
                    // Локальную метку обновляем сразу, чтобы свой профиль
                    // показывал «в сети», даже пока летит запрос в облако.
                    val nowIso = java.time.Instant.now().toString()
                    profile?.let { me ->
                        if (me.id == userId) {
                            val fresh = me.copy(lastSeenAt = nowIso)
                            profile = fresh
                            profilesById[fresh.id] = fresh
                        }
                    }
                    if (supabase.isConfigured) {
                        try {
                            supabase.updateLastSeen(userId)
                        } catch (ignored: Throwable) {
                            // Нет сети — не страшно: отметимся на следующем круге.
                        }
                    }
                }
                delay(45_000L)
            }
        }
    }

    // ------------------------------------------------------------- аккаунт

    /** Проверка ника и пароля перед регистрацией и входом. */
    fun validateCredentials(username: String, password: String): String? = when {
        username.length < 3 -> "Никнейм должен быть от 3 символов"
        username.length > 24 -> "Никнейм длиннее 24 символов"
        username.any { it.isWhitespace() } -> "В никнейме не должно быть пробелов"
        password.length < 6 -> "Пароль должен быть от 6 символов"
        password.length > 64 -> "Пароль слишком длинный"
        else -> null
    }

    fun login(usernameRaw: String, password: String) {
        if (authLoading) return
        val username = usernameRaw.trim()
        val problem = validateCredentials(username, password)
        if (problem != null) {
            authError = problem
            return
        }
        if (!supabase.isConfigured) {
            authError = "Supabase не настроен: вход недоступен"
            return
        }
        authLoading = true
        authError = null
        scope.launch {
            try {
                val found = supabase.findAccount(username, passwordHash(username, password))
                if (found == null) {
                    authError = "Неверный ник или пароль"
                } else {
                    completeAuth(found)
                }
            } catch (e: Exception) {
                authError = e.message ?: "Не удалось войти"
            } finally {
                authLoading = false
            }
        }
    }

    fun register(usernameRaw: String, password: String, atUsernameRaw: String = "") {
        if (authLoading) return
        val username = usernameRaw.trim()
        val atUsername = normalizeAtUsername(atUsernameRaw)
        val problem = validateCredentials(username, password)
        if (problem != null) {
            authError = problem
            return
        }
        if (atUsername.isNotEmpty() && atUsername.length < 3) {
            authError = "Юзернейм должен быть от 3 символов"
            return
        }
        if (!supabase.isConfigured) {
            authError = "Supabase не настроен: регистрация недоступна"
            return
        }
        authLoading = true
        authError = null
        scope.launch {
            try {
                if (supabase.usernameTaken(username)) {
                    authError = "Этот никнейм уже занят. Придумайте другой."
                    return@launch
                }
                val draft = Profile(
                    id = deviceId,
                    username = username,
                    atUsername = atUsername.takeIf { it.isNotEmpty() },
                    bio = "",
                    avatarUrl = "",
                    shape = AvatarShapeKind.COOKIE
                )
                val created = supabase.createAccount(
                    profile = draft,
                    passwordHash = passwordHash(username, password)
                )
                profilesById[created.id] = created
                authMode = AuthMode.LOGIN
                authPrefillUser = created.username.ifBlank { username }
                authError = null
                showReward(
                    title = "Регистрация успешна!",
                    message = "Теперь залогиньтесь, пожалуйста"
                )
            } catch (e: Exception) {
                authError = e.message ?: "Не удалось зарегистрироваться"
            } finally {
                authLoading = false
            }
        }
    }

    /** Вход выполнен: кэшируем сессию и подгружаем данные аккаунта. */
    fun completeAuth(account: Profile) {
        sessionId = account.id
        LocalPrefs.setSessionId(context, account.id)
        profile = account
        profilesById[account.id] = account
        // Баланс строго своего аккаунта: подхватываем ключи user.id, затем сервер перезапишет их.
        tokens = LocalPrefs.tokens(context, account.id)
        nyTokens = LocalPrefs.nyTokens(context, account.id)
        overwriteWalletFromServer = true
        LocalPrefs.saveProfile(context, account)
        devMode = LocalPrefs.devUnlocked(context)
        refreshBadgeNotice()
        authError = null
        authPrefillUser = account.username
        tab = AppTab.APPS
        syncNyCosmetics()
        awardNyLoginTokens()
        if (!supabase.isConfigured) return
        scope.launch { loadMyProfile() }
        refreshCatalog()
        refreshNews()
        refreshFeed()
        refreshDialogs()
        refreshFriends()
        refreshMySocial()
        refreshNotifications()
    }

    fun logout() {
        LocalPrefs.clearSession(context)
        sessionId = null
        profile = null
        // При выходе обнуляем баланс в памяти: следующий аккаунт не увидит чужой кэш.
        tokens = 0
        nyTokens = 0
        overwriteWalletFromServer = false
        myPosts = emptyList()
        myReposts = emptyList()
        myApps = emptyList()
        repostKeys = emptySet()
        LocalPrefs.setLocalReposts(context, emptySet())
        dialogs = emptyList()
        dialogTarget = null
        messages = emptyList()
        apps.clear()
        news.clear()
        feed.clear()
        commentsByTarget.clear()
        commentPreviews.clear()
        likedKeys = emptySet()
        commentSending = false
        detailApp = null
        notifications = emptyList()
        notificationsOpen = false
        editingApp = null
        deletingApp = false
        showOwnerBadge = false
        authorTarget = null
        publicProfileTarget = null
        repostTarget = null
        socialStats = SocialStats()
        mySocialStats = SocialStats()
        appSettingsOpen = false
        updateDialogOpen = false
        profileSettingsOpen = false
        devApplicationOpen = false
        devApplyError = null
        devLetter = null
        devRejectOpen = false
        devRejectReason = ""
        nyEventOpen = false
        funZoneOpen = false
        NyCosmeticsStore.bindSelf(
            outline = nyOutline,
            accessory = nyAccessory,
            background = nyBackground
        )
        authMode = AuthMode.LOGIN
        authError = null
        authPrefillUser = ""
        hasNewBadges = false
        zoomedBadge = null
        tab = AppTab.APPS
        toast("Вы вышли из аккаунта")
    }

    fun bootstrap() {
        // Онлайн-статус: раз в 45 секунд обновляем profiles.last_seen_at.
        startPresence()
        if (sessionId == null) {
            refreshBadgeNotice()
            return
        }
        profile = LocalPrefs.loadProfile(context, sessionId ?: deviceId)?.let { cached ->
            // Битая (удалённая) локальная копия не должна блокировать показ
            // буквы: сбрасываем её, чтобы аватарка не выглядела «пустой».
            if (isLocalAvatarUrl(cached.avatarUrl) && localAvatarUrl(cached) == null) {
                cached.copy(avatarUrl = "")
            } else {
                cached
            }
        }
        profile?.let { profilesById[it.id] = it }
        syncNyCosmetics()
        refreshBadgeNotice()
        awardNyLoginTokens()
        if (!supabase.isConfigured) return
        // Аватарка могла остаться локальной после сбоя сети — догружаем.
        retryPendingAvatarUpload()
        scope.launch { loadMyProfile() }
        refreshCatalog()
        refreshNews()
        refreshFeed()
        refreshDialogs()
        refreshFriends()
        refreshMySocial()
        refreshNotifications()
    }

    // ------------------------------------------------------------- загрузка

    /** Раздаёт свежие сердечки из таблицы likes всем загруженным сущностям. */
    private fun applyLikedKeys(keys: Set<String>) {
        likedKeys = keys
        apps.forEach { app ->
            app.liked = keys.contains(supabase.likedKey("app", app.id))
            app.reviews.forEach { review ->
                review.liked = keys.contains(supabase.likedKey("review", review.id))
            }
        }
        feed.forEach { post ->
            post.liked = keys.contains(supabase.likedKey("post", post.id))
        }
        myPosts.forEach { post ->
            post.liked = keys.contains(supabase.likedKey("post", post.id))
        }
        myApps.forEach { app ->
            app.liked = keys.contains(supabase.likedKey("app", app.id))
            app.reviews.forEach { review ->
                review.liked = keys.contains(supabase.likedKey("review", review.id))
            }
        }
        myReposts.forEach { item ->
            item.post?.let { post ->
                post.liked = keys.contains(supabase.likedKey("post", post.id))
            }
            item.review?.let { review ->
                review.liked = keys.contains(supabase.likedKey("review", review.id))
            }
        }
        commentsByTarget.values.forEach { list ->
            list.forEach { comment ->
                comment.liked = keys.contains(supabase.likedKey("comment", comment.id))
            }
        }
    }

    private suspend fun syncLikedKeys(): Set<String> {
        if (!supabase.isConfigured) return likedKeys
        val keys = try {
            supabase.fetchLikedKeys(userId)
        } catch (e: Exception) {
            return likedKeys
        }
        applyLikedKeys(keys)
        return keys
    }

    /** Локальный кэш каталога: показываем его, пока не пришёл успешный ответ. */
    private fun restoreCatalogCache() {
        if (apps.isNotEmpty()) return
        val raw = runCatching { catalogPrefs.getString("apps_json", null) }.getOrNull() ?: return
        if (raw.isBlank()) return
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return
        val restored = ArrayList<StoreApp>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            catalogAppFromJson(item)?.let { restored += it }
        }
        if (restored.isNotEmpty() && apps.isEmpty()) {
            apps.addAll(restored.sortedByDescending { it.createdAt })
        }
    }

    /** Сохраняет одобренные карточки каталога в локальный кэш. */
    private fun saveCatalogCache() {
        runCatching {
            val array = JSONArray()
            apps.filter { it.moderationStatus == ModerationStatus.APPROVED }
                .forEach { array.put(catalogAppToJson(it)) }
            catalogPrefs.edit().putString("apps_json", array.toString()).apply()
        }
    }

    fun refreshCatalog() {
        // Сначала поднимаем последний удачный снимок каталога, чтобы
        // сетевой таймаут или VPN-сбой не оставляли пустой список.
        restoreCatalogCache()
        if (!supabase.isConfigured) {
            catalogLoading = false
            return
        }
        catalogLoading = true
        scope.launch {
            try {
                val remote = supabase.fetchApps()
                val others = remote
                    .filter { it.id != OFFICIAL_APP_ID }
                    .filter { it.developerId.isNotBlank() }
                    .sortedByDescending { it.createdAt }
                val hadApps = apps.any { it.id != OFFICIAL_APP_ID }
                // Пустой ответ (таймаут, VPN, сбой сети) не затирает
                // уже загруженный каталог и локальный кэш.
                if (others.isEmpty() && (remote.isEmpty() || hadApps)) {
                    if (remote.isNotEmpty()) {
                        val official = officialCard(remote.firstOrNull { it.id == OFFICIAL_APP_ID })
                        val index = apps.indexOfFirst { it.id == OFFICIAL_APP_ID }
                        if (index >= 0) apps[index] = official else apps.add(0, official)
                    }
                    lastError = null
                    applyLikedKeys(likedKeys)
                    return@launch
                }

                val reviews = try {
                    withTimeout(15_000L) { supabase.fetchAllReviews() }
                } catch (e: Exception) {
                    emptyList()
                }
                val grouped = reviews.groupBy { it.appId }

                val officialRemote = remote.firstOrNull { it.id == OFFICIAL_APP_ID }
                val official = officialCard(officialRemote)
                official.reviews.clear()
                official.reviews.addAll(grouped[OFFICIAL_APP_ID] ?: emptyList())

                others.forEach { app ->
                    app.reviews.clear()
                    app.reviews.addAll(grouped[app.id] ?: emptyList())
                }

                apps.clear()
                apps.add(official)
                apps.addAll(others)
                saveCatalogCache()
                lastError = null
                applyLikedKeys(likedKeys)
                refreshAuthorProfiles(reviews)
                syncLikedKeys()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Любая ошибка сети оставляет прежний каталог (или кэш) на месте.
                lastError = e.message ?: "Не удалось загрузить каталог"
                if (apps.isEmpty()) {
                    toast(lastError ?: "Не удалось загрузить каталог")
                }
            } finally {
                catalogLoading = false
            }
        }
    }

    /** Официальная карточка: всегда «В разработке», данные берём с сервера. */
    private fun officialCard(remote: StoreApp?): StoreApp {
        val base = officialGhastlyTok()
        if (remote == null) return base
        return StoreApp(
            id = base.id,
            name = base.name,
            kind = base.kind,
            version = remote.version.ifBlank { base.version },
            description = remote.description.ifBlank { base.description },
            iconUrl = remote.iconUrl,
            apkUrl = "",
            discordUrl = remote.discordUrl,
            initialLikes = remote.likes,
            status = AppStatus.IN_DEVELOPMENT,
            screenshots = remote.screenshots,
            tags = if (remote.tags.isEmpty()) base.tags else remote.tags,
            sizeMb = if (remote.sizeMb > 0f) remote.sizeMb else base.sizeMb,
            ageRating = remote.ageRating.ifBlank { base.ageRating },
            downloads = 0,
            developerId = OFFICIAL_DEVELOPER_ID,
            developerName = OWNER_USERNAME,
            official = true,
            authorId = OFFICIAL_DEVELOPER_ID,
            isCreatorApp = true,
            // Цвет берём строго из apps.card_color. Если в базе пусто/null,
            // CardColor.from уже вернёт STANDARD — хардкод здесь не нужен
            // и не должен затирать выбранный создателем пастельный цвет.
            cardColor = remote.cardColor,
            moderationStatus = ModerationStatus.APPROVED,
            whatsNew = remote.whatsNew
        )
    }

    fun refreshNews() {
        if (!supabase.isConfigured) {
            newsLoading = false
            return
        }
        newsLoading = true
        scope.launch {
            try {
                val remote = supabase.fetchNews()
                news.clear()
                news.addAll(remote)
                if (remote.isNotEmpty()) refreshOwnerProfile()
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось загрузить новости")
            } finally {
                newsLoading = false
            }
        }
    }

    private suspend fun refreshOwnerProfile() {
        if (profilesById.values.any { it.username.equals(OWNER_USERNAME, ignoreCase = true) }) return
        try {
            val owner = supabase.fetchProfileByUsername(OWNER_USERNAME)
            if (owner != null) {
                profilesById[owner.id] = owner
                authorProfiles[owner.username] = owner
            }
        } catch (e: Exception) {
            // некритично
        }
    }

    fun refreshFeed() {
        if (!supabase.isConfigured) {
            feedLoading = false
            return
        }
        feedLoading = true
        scope.launch {
            try {
                val remote = supabase.fetchPosts()
                // Защита от дублей: одинаковые id в LazyColumn ломают ключи
                // и приложение падает при прокрутке.
                val unique = ArrayList<Post>(remote.size)
                val seenIds = HashSet<String>(remote.size)
                remote.forEach { post ->
                    if (seenIds.add(post.id)) unique.add(post)
                }
                feed.clear()
                feed.addAll(unique)
                applyLikedKeys(likedKeys)
                val ids = unique.map { it.userId }.filter { it.isNotBlank() }.distinct()
                if (ids.isNotEmpty()) {
                    val profiles = supabase.fetchProfilesByIds(ids)
                    profiles.forEach { (id, loaded) ->
                        profilesById[id] = loaded
                        // Заодно кладём в кэш по нику: карточки постов и
                        // комментарии ищут автора через profileForName(),
                        // поэтому Coil получает avatar_url из profiles для
                        // всех пользователей, а не только для текущего.
                        if (loaded.username.isNotBlank()) {
                            authorProfiles[loaded.username] = loaded
                        }
                    }
                }
                // Комментарии едут сразу с лентой: счётчик и последние авторы
                // для плашки под постом, без открытия комментариев.
                loadCommentPreviews(unique.map { it.id })
                syncLikedKeys()
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось загрузить ленту")
            } finally {
                feedLoading = false
            }
        }
    }

    /** Один запрос на всю ленту: счётчики и до трёх последних комментаторов. */
    private suspend fun loadCommentPreviews(postIds: List<String>) {
        if (postIds.isEmpty()) return
        try {
            supabase.fetchCommentPreviews(postIds).forEach { (id, data) ->
                val latest = data.second
                commentPreviews[id] = CommentPreview(count = data.first, latest = latest)
                refreshCommentProfiles(latest)
            }
        } catch (e: Exception) {
            // Лента работает и без аватарок комментаторов.
        }
    }

    private suspend fun refreshAuthorProfiles(reviews: List<Review>) {
        val names = reviews.map { it.author }.distinct().take(40)
        if (names.isEmpty()) return
        try {
            val remote = supabase.fetchProfilesByUsernames(names)
            remote.forEach { (key, value) -> authorProfiles[key] = value }
        } catch (e: Exception) {
            // некритично: аватарки авторов просто не подгрузятся
        }
    }

    suspend fun loadMyProfile() {
        if (sessionId == null) return
        try {
            val remote = supabase.fetchProfile(userId)
            if (remote != null) {
                val merged = mergeLocalExtras(remote)
                profile = merged
                LocalPrefs.saveProfile(context, merged)
                profilesById[merged.id] = merged
                if (merged.username.isNotBlank()) authorProfiles[merged.username] = merged
                syncNyStateFromProfile(merged)
                syncNyCosmetics()
                refreshBadgeNotice()
                // Если локально уже есть полученные награды, а в облаке их
                // ещё нет — досылаем unlocked_winter_items в Supabase.
                if (merged.unlockedWinterItems != remote.unlockedWinterItems) {
                    runCatching { supabase.upsertProfile(merged) }
                }
                // Если в облаке аватарки ещё нет, а локальная есть — дошлём.
                retryPendingAvatarUpload()
            }
            val forceServerWallet = overwriteWalletFromServer
            overwriteWalletFromServer = false
            syncWalletFromCloud(forceServer = forceServerWallet)
            val myName = profile?.username.orEmpty()
            repostKeys = supabase.fetchRepostKeys(userId, myName) + LocalPrefs.localReposts(context)
            myReposts = supabase.fetchReposts(userId, myName)
            mergeLocalReposts()
            myPosts = supabase.fetchPostsByUser(userId)
            applyLikedKeys(likedKeys)
            refreshMyApps()
            syncLikedKeys()
            loadMyGifts()
        } catch (e: Exception) {
            // работаем с локальным кэшем
        }
    }

    /** Объединяет серверный профиль с локально разблокированными бейджами и настройками. */
    private fun mergeLocalExtras(remote: Profile): Profile {
        val local = profile ?: remote
        val badges = (remote.badges + local.badges + LocalPrefs.unlockedBadges(context))
            .toSet()
        val selected = (if (remote.selectedBadges.isNotEmpty()) remote.selectedBadges else local.selectedBadges)
            .filter { badges.contains(it) }
            .distinct()
        // Неотправленный локальный URI (file:// или content://) важнее
        // серверной ссылки, чтобы мгновенное превью не потерялось. А вот
        // свежий avatar_url из profiles важнее старой облачной ссылки в кэше.
        val pendingLocal = if (isLocalAvatarUrl(local.avatarUrl)) {
            localAvatarUrl(local)
        } else {
            null
        }
        val remoteAvatar = remote.avatarUrl.takeIf {
            it.isNotBlank() && !isLocalAvatarUrl(it)
        }
        val localPublic = local.avatarUrl.takeIf { isRemoteAvatarUrl(it) }
        val localOutlineId = if (nyOutline != NyOutline.NONE) nyOutline.id else ""
        val localAccId = if (nyAccessory != NyAccessory.NONE) nyAccessory.id else ""
        val mergedFrame = remote.avatarFrame.trim().ifBlank {
            local.avatarFrame.trim().ifBlank { localOutlineId }
        }
        val mergedAccessory = remote.avatarAccessory.trim().ifBlank {
            local.avatarAccessory.trim().ifBlank { localAccId }
        }
        return remote.copy(
            avatarUrl = pendingLocal ?: remoteAvatar ?: localPublic ?: "",
            rotateAvatarShape = local.rotateAvatarShape,
            ghostFrame = mergedFrame == "ghost" || local.ghostFrame,
            avatarFrame = mergedFrame,
            avatarAccessory = mergedAccessory,
            atUsername = remote.atUsername?.takeIf { it.isNotBlank() } ?: local.atUsername,
            banner = if (local.banner != BannerStyle.PLAIN) local.banner else remote.banner,
            bannerColor = if (local.bannerColor != 0L) local.bannerColor else remote.bannerColor,
            badges = badges,
            selectedBadges = selected,
            // Полученные награды не теряем: объединяем облако, локальный профиль и кэш ивента.
            unlockedWinterItems = remote.unlockedWinterItems + local.unlockedWinterItems + nyOwned
        )
    }

    fun refreshMyApps() {
        if (!supabase.isConfigured) return
        scope.launch {
            try {
                val username = profile?.username.orEmpty()
                val remote = supabase.fetchAppsByDeveloper(userId, username)
                // Не теряем локальные/недавно опубликованные карточки, если
                // сервер вернул не всё из-за региона или задержки репликации.
                val merged = (remote + myApps)
                    .distinctBy { it.id }
                    .filter { app ->
                        app.developerId.equals(userId, ignoreCase = true) ||
                            app.authorId.equals(userId, ignoreCase = true) ||
                            (username.isNotBlank() && app.developerName.trim()
                                .equals(username.trim(), ignoreCase = true)) ||
                            (isOwner && app.fromCreator)
                    }
                myApps = merged.ifEmpty { remote }
                applyLikedKeys(likedKeys)
            } catch (e: Exception) {
                // оставляем прошлый список
            }
        }
    }

    // -------------------------------------------------------------- профиль

    /** Оставляет в @username только латиницу, цифры и `_` (без `@`). */
    private fun normalizeAtUsername(raw: String): String = raw.trim()
        .removePrefix("@")
        .trim()
        .filter { ch -> ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch == '_' }
        .take(24)

    fun saveProfile(
        username: String,
        bio: String,
        shape: AvatarShapeKind,
        atUsername: String = ""
    ) {
        val current = profile ?: return
        val nowOwner = isOwnerName(username)
        val badges = current.badges
        val cleanAt = normalizeAtUsername(atUsername)
        // Бейдж «Создатель» упразднён: у !Ghastly есть только зелёная
        // галочка Verified рядом с ником, отдельный бейдж не выдаём.
        val updated = current.copy(
            id = userId,
            username = username.trim(),
            atUsername = cleanAt.takeIf { it.isNotEmpty() },
            bio = bio.trim(),
            shape = shape,
            ghostFrame = if (nowOwner) current.ghostFrame else false,
            avatarFrame = if (!nowOwner && current.avatarFrame == "ghost") "" else current.avatarFrame,
            badges = badges,
            selectedBadges = current.selectedBadges.filter { badges.contains(it) }
        )
        if (cleanAt.isNotEmpty()) {
            val duplicateLocal = profilesById.values.any {
                it.id != current.id && it.atUsername.equals(cleanAt, ignoreCase = true)
            }
            if (duplicateLocal) {
                toast("Юзернейм @$cleanAt уже занят")
                return
            }
            if (supabase.isConfigured && !profileSaving) {
                profileSaving = true
                scope.launch {
                    val taken = runCatching {
                        withContext(Dispatchers.IO) { supabase.atUsernameTaken(cleanAt, userId) }
                    }.getOrDefault(false)
                    profileSaving = false
                    if (taken) {
                        toast("Юзернейм @$cleanAt уже занят")
                    } else {
                        persistProfile(updated, "Профиль сохранён")
                    }
                }
                return
            }
        }
        persistProfile(updated, "Профиль сохранён")
    }

    /** Сохраняет профиль локально и в облаке (если настроено). */
    fun persistProfile(updated: Profile, successMessage: String? = null) {
        profile = updated
        LocalPrefs.saveProfile(context, updated)
        profilesById[updated.id] = updated
        syncNyCosmetics()
        refreshBadgeNotice()
        if (!supabase.isConfigured) {
            successMessage?.let { toast(it) }
            return
        }
        profileSaving = true
        scope.launch {
            try {
                val saved = supabase.upsertProfile(updated)
                // Аватарка: never-пустое значение. Локальный файл показываем
                // как есть (он уже на телефоне), а пустой ответ сервера не
                // должен затирать ранее выбранную аватарку. Это критично при
                // смене формы/подложки: профиль пересохраняется целиком.
                val mergedAvatar = when {
                    isLocalAvatarUrl(updated.avatarUrl) -> updated.avatarUrl
                    saved.avatarUrl.isNotBlank() -> saved.avatarUrl
                    else -> updated.avatarUrl
                }
                val merged = saved.copy(
                    avatarUrl = mergedAvatar,
                    atUsername = updated.atUsername ?: saved.atUsername,
                    badges = updated.badges,
                    selectedBadges = updated.selectedBadges,
                    rotateAvatarShape = updated.rotateAvatarShape,
                    ghostFrame = updated.avatarFrame == "ghost" || updated.ghostFrame,
                    avatarFrame = updated.avatarFrame,
                    avatarAccessory = updated.avatarAccessory,
                    banner = updated.banner,
                    bannerColor = updated.bannerColor,
                    unlockedWinterItems = saved.unlockedWinterItems + updated.unlockedWinterItems,
                    adventClaimedDays = saved.adventClaimedDays + updated.adventClaimedDays
                )
                profile = merged
                LocalPrefs.saveProfile(context, merged)
                profilesById[merged.id] = merged
                syncNyCosmetics()
                successMessage?.let { toast(it) }
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось сохранить профиль")
            } finally {
                profileSaving = false
            }
        }
    }

    /**
     * Реальная загрузка JPEG в бакет `avatars` и точечный PATCH profiles.avatar_url.
     * При ошибке PATCH показывает Toast с HTTP-кодом сервера и возвращает null.
     */
    private suspend fun uploadAvatarToCloud(
        userId: String,
        bytes: ByteArray,
        attempts: Int = 3,
        onProgress: (Int) -> Unit = {}
    ): String? {
        val publicUrl = withContext(Dispatchers.IO) {
            supabase.uploadAvatarJpeg(
                userId = userId,
                bytes = bytes,
                attempts = attempts,
                onProgress = onProgress
            )
        }
        val (code, body) = withContext(Dispatchers.IO) {
            supabase.updateAvatarUrl(userId, publicUrl)
        }
        if (code !in 200..299) {
            val details = body.trim().take(180)
            toast(
                "Ошибка сохранения аватарки: profiles HTTP $code — " +
                    details.ifBlank { "пустой ответ сервера" } +
                    ". Фото оставлено локально"
            )
            return null
        }
        return publicUrl
    }

    /**
     * Загрузка аватарки с мгновенным локальным превью.
     *
     * Сначала выбранное фото сразу показывается в профиле (content:// / file://),
     * затем в фоне сжимается в JPEG 85% / 512 px, сохраняется локальная копия,
     * уходит в Storage → avatars и точечным PATCH обновляет profiles.avatar_url.
     * При любой ошибке локальное фото остаётся в превью и показывается Toast
     * с точным кодом и текстом ошибки.
     */
    fun uploadAvatar(uri: Uri) {
        if (avatarUploading) return
        if (!MediaTools.isValidUri(uri)) {
            toast("Фото не выбрано — попробуйте ещё раз")
            return
        }
        val me = profile
        if (me == null || me.id.isBlank()) {
            toast("Сначала войдите в аккаунт")
            return
        }
        val localPreview = uri.toString()
        // Мгновенное превью: пользователь видит новое фото ещё до сжатия и сети.
        applyAvatar(me.copy(avatarUrl = localPreview), successMessage = null)
        LocalPrefs.setAvatarSynced(context, "")
        avatarUploading = true
        avatarProgress = 0
        scope.launch {
            try {
                // Галереи не обязаны отдавать постоянный доступ: SecurityException
                // здесь — норма, поэтому просто игнорируем результат.
                MediaTools.persistPermission(context, uri)
                // Чтение байтов через contentResolver.openInputStream(uri),
                // EXIF-поворот и JPEG 85% — только в IO, максимум 512 px.
                val bytes = withContext(Dispatchers.IO) {
                    ImageUtils.compressToJpeg(
                        context,
                        uri,
                        maxSize = 512,
                        quality = 85,
                        maxBytes = ImageUtils.AVATAR_MAX_BYTES
                    )
                }
                // Долговечная локальная копия: переживает обрыв сети и перезапуск.
                val localFileUrl = withContext(Dispatchers.IO) {
                    val dir = context.filesDir
                    val file = File(dir, "avatar_${me.id}_${System.currentTimeMillis()}.jpg")
                    file.outputStream().use { it.write(bytes) }
                    try {
                        dir.listFiles()?.forEach { old ->
                            if (old.name.startsWith("avatar_${me.id}_") && old.name != file.name) {
                                old.delete()
                            }
                        }
                    } catch (ignored: Throwable) {
                    }
                    Uri.fromFile(file).toString()
                }
                // Если пользователь ещё не менял превью — подменяем content:// на file://.
                val current = profile?.takeIf { it.id == me.id } ?: me
                if (current.avatarUrl == localPreview) {
                    applyAvatar(current.copy(avatarUrl = localFileUrl), successMessage = null)
                }
                if (!supabase.isConfigured) {
                    toast("Supabase не настроен — аватарка сохранена на телефоне")
                    return@launch
                }
                val publicUrl = withTimeout(25_000L) {
                    uploadAvatarToCloud(
                        userId = me.id,
                        bytes = bytes,
                        attempts = 3,
                        onProgress = { avatarProgress = it }
                    ) ?: return@withTimeout null
                } ?: return@launch
                if (publicUrl.isBlank()) return@launch
                LocalPrefs.setAvatarSynced(context, localFileUrl)
                val latest = profile?.takeIf { it.id == me.id } ?: me
                // На телефоне оставляем локальную копию: она рисуется мгновенно
                // и не пропадает, если Coil не смог показать облачную ссылку.
                // publicUrl уже записан в profiles.avatar_url для остальных.
                applyAvatar(
                    latest.copy(avatarUrl = localFileUrl),
                    successMessage = "Аватарка обновлена"
                )
            } catch (t: Throwable) {
                val reason = when (t) {
                    is kotlinx.coroutines.TimeoutCancellationException ->
                        "превышено время ожидания (25 с). Проверьте интернет/VPN"
                    else -> t.message?.takeIf { it.isNotBlank() } ?: t.javaClass.simpleName
                }
                // Локальное превью не откатываем: фото остаётся в профиле.
                toast("Ошибка загрузки аватарки: $reason. Фото оставлено локально")
            } finally {
                // Индикатор «Сжимаем и загружаем 100%» гаснет при любом исходе.
                avatarUploading = false
                avatarProgress = 0
            }
        }
    }

    /**
     * Загружает уже кадрированную аватарку 512×512.
     *
     * Главное правило: аватарка сначала сохраняется на телефон и сразу
     * показывается в UI — даже без интернета и без Supabase. Затем копия
     * уходит в Storage, и ссылка в профиле заменяется облачной. Так аватарка
     * «ставится» всегда, а не только при удачном запросе к серверу.
     */
    fun uploadAvatarBitmap(bitmap: Bitmap) {
        if (avatarUploading) {
            if (!bitmap.isRecycled) bitmap.recycle()
            return
        }
        val me = profile
        if (me == null || me.id.isBlank()) {
            toast("Сначала войдите в аккаунт")
            if (!bitmap.isRecycled) bitmap.recycle()
            return
        }
        avatarUploading = true
        avatarProgress = 0
        scope.launch {
            try {
                // Сжимаем один раз и используем байты и для файла, и для Storage.
                // avatarJpeg гарантирует 512 px и размер в пределах лимита.
                val bytes = withContext(Dispatchers.IO) {
                    ImageUtils.avatarJpeg(bitmap)
                }
                val localUrl = withContext(Dispatchers.IO) {
                    val dir = context.filesDir
                    val file = File(dir, "avatar_${me.id}_${System.currentTimeMillis()}.jpg")
                    try {
                        file.outputStream().use { it.write(bytes) }
                    } catch (t: Throwable) {
                        throw IOException("не удалось сохранить файл: ${t.message}")
                    }
                    // Старые локальные копии больше не нужны.
                    try {
                        dir.listFiles()?.forEach { old ->
                            if (old.name.startsWith("avatar_${me.id}_") && old.name != file.name) {
                                old.delete()
                            }
                        }
                    } catch (ignored: Throwable) {
                    }
                    Uri.fromFile(file).toString()
                }
                // Мгновенное обновление: аватарка видна до всякой сети.
                applyAvatar(me.copy(avatarUrl = localUrl), successMessage = null)
                // Новый файл ещё не в облаке — сбрасываем отметку о синхронизации.
                LocalPrefs.setAvatarSynced(context, "")

                if (!supabase.isConfigured) {
                    toast("Аватарка обновлена на телефоне")
                    return@launch
                }

                val publicUrl = withTimeout(25_000L) {
                    uploadAvatarToCloud(
                        userId = me.id,
                        bytes = bytes,
                        attempts = 3,
                        onProgress = { avatarProgress = it }
                    ) ?: return@withTimeout null
                } ?: return@launch
                // Облачная копия готова: в profiles уже публичный avatar_url
                // (его увидят другие). На этом телефоне оставляем локальный
                // файл, чтобы аватарка не «мигала и не исчезала» после загрузки.
                if (publicUrl.isBlank()) return@launch
                LocalPrefs.setAvatarSynced(context, localUrl)
                val latest = profile?.takeIf { it.id == me.id } ?: me
                applyAvatar(
                    latest.copy(avatarUrl = localUrl),
                    successMessage = "Аватарка обновлена"
                )
            } catch (t: Throwable) {
                val reason = t.message?.takeIf { it.isNotBlank() } ?: when (t) {
                    is kotlinx.coroutines.TimeoutCancellationException ->
                        "превышено время ожидания (25 с)"
                    else -> t.javaClass.simpleName
                }
                // Локальная копия уже применена — аватарка не пропадёт.
                // Догрузим в облако автоматически, когда появится связь.
                toast("Ошибка загрузки аватарки в облако: $reason. Аватарка сохранена на телефоне")
            } finally {
                avatarUploading = false
                avatarProgress = 0
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    /**
     * Если аватарка осталась только на телефоне (облако не ответило),
     * догружаем её в Storage при следующем запуске или заходе в профиль.
     * Так «нет доступа к интернету» больше не оставляет аватарку локальной
     * навсегда — она сама уедет в облако, когда связь появится.
     */
    private fun retryPendingAvatarUpload() {
        if (avatarUploading) return
        val me = profile ?: return
        if (!isLocalAvatarUrl(me.avatarUrl)) return
        if (!supabase.isConfigured) return
        // Этот файл уже загружали — повторять не нужно.
        if (LocalPrefs.avatarSynced(context) == me.avatarUrl) return
        if (avatarRetryJob?.isActive == true) return
        val uri = try {
            Uri.parse(me.avatarUrl)
        } catch (t: Throwable) {
            return
        }
        if (uri.scheme == "file") {
            val path = uri.path ?: return
            val file = File(path)
            if (!file.exists() || file.length() <= 0L) return
        }
        avatarRetryJob = scope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) {
                    if (uri.scheme == "content") {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: throw IOException("Не удалось открыть локальное фото")
                    } else {
                        val path = uri.path ?: throw IOException("Пустой путь фото")
                        File(path).readBytes()
                    }
                }
                val publicUrl = uploadAvatarToCloud(
                    userId = me.id,
                    bytes = bytes,
                    attempts = 3
                ) ?: return@launch
                // Облачная копия готова: публичная ссылка уже в profiles,
                // а на телефоне оставляем локальный файл для мгновенного показа.
                if (publicUrl.isBlank()) return@launch
                LocalPrefs.setAvatarSynced(context, me.avatarUrl)
            } catch (ignored: Throwable) {
                // Снова нет связи — попробуем при следующем запуске.
            }
        }
    }

    /** Применяет новую аватарку ко всем местным кэшам и хранилищу. */
    private fun applyAvatar(updated: Profile, successMessage: String?) {
        profile = updated
        profilesById[updated.id] = updated
        if (updated.username.isNotBlank()) authorProfiles[updated.username] = updated
        LocalPrefs.saveProfile(context, updated)
        syncNyCosmetics()
        successMessage?.let { toast(it) }
    }

    /** Валидная удалённая ссылка: Coil должен грузить только http:// и https://. */
    private fun isRemoteAvatarUrl(url: String): Boolean =
        url.startsWith("http://", ignoreCase = true) ||
            url.startsWith("https://", ignoreCase = true)

    /** Локальный URI выбранного фото (галерея/content:// или сохранённый file://). */
    private fun isLocalAvatarUrl(url: String): Boolean =
        url.startsWith("file:") || url.startsWith("content:")

    /** Локальный URI аватарки (если он есть) важнее старой облачной ссылки. */
    private fun localAvatarUrl(local: Profile): String? {
        val url = local.avatarUrl
        if (!isLocalAvatarUrl(url)) return null
        // content:// проверяем лениво при декодировании через contentResolver.
        if (url.startsWith("content:")) return url
        return try {
            val path = Uri.parse(url).path
            if (path != null && File(path).exists()) url else null
        } catch (t: Throwable) {
            null
        }
    }

    // ------------------------------------------------------------ тема/бейджи

    /**
     * Принудительно очищает все временные модальные флаги настроек.
     * Вызывается после скрытия шторки, чтобы не осталось висящего диалога.
     */
    fun closeAppSettings() {
        updateDialogOpen = false
        appSettingsOpen = false
    }

    /**
     * Просит открытую шторку настроек красиво скрыться, а не размонтироваться
     * посреди анимации. Шторка сама вызовет [closeAppSettings] после hide().
     */
    fun requestCloseAppSettings() {
        updateDialogOpen = false
        appSettingsCloseRequest += 1
    }

    /** Убирает временные окна до перекомпоновки темы, чтобы они не зависли. */
    private fun resetTransientModalsBeforeThemeChange() {
        updateDialogOpen = false
    }

    fun selectTheme(value: UiTheme) {
        resetTransientModalsBeforeThemeChange()
        theme = value
        LocalPrefs.setTheme(context, value)
        appearanceRevision += 1
        toast("Тема «${value.label}» включена")
    }

    fun selectUiMode(value: UiMode) {
        resetTransientModalsBeforeThemeChange()
        uiMode = value
        LocalPrefs.setUiMode(context, value)
        appearanceRevision += 1
        toast("Тема: ${value.label.lowercase()}")
    }

    fun selectUiStyle(value: UiStyle) {
        resetTransientModalsBeforeThemeChange()
        uiStyle = value
        LocalPrefs.setUiStyle(context, value)
        appearanceRevision += 1
        toast("Стиль интерфейса: ${value.label}")
    }

    /** Мгновенное переключение MD3 <-> Liquid Glass без перезапуска. */
    fun selectGhastlyUiStyle(value: GhastlyUiStyle) {
        resetTransientModalsBeforeThemeChange()
        ghastlyUiStyle = value
        LocalPrefs.setGhastlyUiStyle(context, value)
        appearanceRevision += 1
        toast("Стиль: ${value.label}")
    }

    /** Смена показателя преломления линзы Liquid Glass. */
    fun selectGhastlyRefraction(value: GhastlyRefractionPreset) {
        resetTransientModalsBeforeThemeChange()
        ghastlyRefraction = value
        LocalPrefs.setGhastlyRefraction(context, value)
        appearanceRevision += 1
        toast("Преломление: ${value.label} · n = ${value.n}")
    }

    init {
        restoreCatalogCache()
        syncNyCosmetics()
        awardNyLoginTokens()
    }

    fun openNyEvent() {
        syncNyCosmetics()
        nyEventOpen = true
    }

    // --------------------------------------------------- новогодний ивент

    /** Подтягивает выбранные в профиле обводку/аксессуар в состояние ивента. */
    private fun syncNyStateFromProfile(me: Profile) {
        val frame = me.avatarFrame.trim().lowercase()
        val acc = me.avatarAccessory.trim().lowercase()
        val outline = NyOutline.from(frame)
        val nextOutline = if (outline != NyOutline.NONE) outline else NyOutline.NONE
        if (nextOutline != nyOutline) {
            nyOutline = nextOutline
            LocalPrefs.setNyOutline(context, nextOutline.id)
        }
        val accessory = NyAccessory.from(acc)
        val nextAccessory = if (accessory != NyAccessory.NONE) accessory else NyAccessory.NONE
        if (nextAccessory != nyAccessory) {
            nyAccessory = nextAccessory
            LocalPrefs.setNyAccessory(context, nextAccessory.id)
        }
        // Награды Адвента/ларёк, пришедшие из облака, сразу кладём в гардероб.
        if (me.unlockedWinterItems.isNotEmpty()) {
            val mergedOwned = nyOwned + me.unlockedWinterItems
            if (mergedOwned != nyOwned) {
                nyOwned = mergedOwned
                LocalPrefs.setNyOwned(context, mergedOwned)
            }
        }
    }

    /** Синхронизирует выбранный новогодний образ с CookieAvatar по нику. */
    private fun syncNyCosmetics() {
        val me = profile
        if (me == null) {
            NyCosmeticsStore.bindSelf(
                outline = nyOutline,
                accessory = nyAccessory,
                background = nyBackground
            )
            return
        }
        val names = buildList {
            add(me.username)
            if (me.displayName.isNotBlank()) add(me.displayName)
        }.toTypedArray()
        NyCosmeticsStore.bindSelf(
            *names,
            outline = nyOutline,
            accessory = nyAccessory,
            background = nyBackground
        )
    }

    /** Новогодние жетоны (winter_tokens) — валюта новогоднего ларька. */
    private fun addNyTokens(amount: Int) {
        val next = (nyTokens + amount).coerceAtLeast(0)
        nyTokens = next
        LocalPrefs.setNyTokens(context, next, userId)
        pushWallet()
    }

    /** Токены (tokens) — редкая постоянная валюта. */
    private fun addTokens(amount: Int) {
        val next = (tokens + amount).coerceAtLeast(0)
        tokens = next
        LocalPrefs.setTokens(context, next, userId)
        pushWallet()
    }

    /** Заливает локальный баланс в profiles (tokens, winter_tokens). */
    private fun pushWallet() {
        if (!supabase.isConfigured || sessionId == null) return
        val id = userId
        if (id.isBlank()) return
        val t = tokens
        val w = nyTokens
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) { supabase.updateWallet(id, t, w) }
            }
        }
    }

    /** Подтягивает баланс из облака (начисления от создателя). */
    private suspend fun syncWalletFromCloud(forceServer: Boolean = false) {
        if (!supabase.isConfigured) return
        val wallet = runCatching {
            withContext(Dispatchers.IO) { supabase.fetchWallet(userId) }
        }.getOrNull() ?: return
        val nextTokens = if (!forceServer && wallet.tokens == 0 && tokens > 0) tokens else wallet.tokens
        val nextWinter = if (!forceServer && wallet.winterTokens == 0 && nyTokens > 0) nyTokens else wallet.winterTokens
        if (nextTokens != tokens) {
            tokens = nextTokens
            LocalPrefs.setTokens(context, nextTokens, userId)
        }
        if (nextWinter != nyTokens) {
            nyTokens = nextWinter
            LocalPrefs.setNyTokens(context, nextWinter, userId)
        }
        if (wallet.tokens != nextTokens || wallet.winterTokens != nextWinter) {
            runCatching {
                withContext(Dispatchers.IO) {
                    supabase.updateWallet(userId, nextTokens, nextWinter)
                }
            }
        }
    }

    /** Ежедневные Новогодние жетоны за вход в приложение в период ивента. */
    private fun awardNyLoginTokens() {
        if (!isNewYearEventActive()) return
        val today = LocalDate.now().toString()
        if (LocalPrefs.nyLastLogin(context) == today) return
        LocalPrefs.setNyLastLogin(context, today)
        addNyTokens(5)
    }

    private fun persistNyCosmetics() {
        LocalPrefs.setNyOwned(context, nyOwned)
        LocalPrefs.setNyOutline(context, nyOutline.id)
        LocalPrefs.setNyAccessory(context, nyAccessory.id)
        LocalPrefs.setNyBackground(context, nyBackground.id)
        syncNyCosmetics()
        val current = profile ?: return
        val outlineId = if (nyOutline == NyOutline.NONE) "" else nyOutline.id
        val accessoryId = if (nyAccessory == NyAccessory.NONE) "" else nyAccessory.id
        val currentFrame = current.avatarFrame.trim().lowercase()
        val currentAcc = current.avatarAccessory.trim().lowercase()
        val frameId = when {
            outlineId.isNotEmpty() -> outlineId
            currentFrame in NY_OUTLINE_IDS -> ""
            else -> currentFrame
        }
        val accValue = when {
            accessoryId.isNotEmpty() -> accessoryId
            currentAcc in NY_ACCESSORY_IDS -> ""
            else -> currentAcc
        }
        // Все полученные предметы (включая награды Адвента) попадают в
        // profiles.unlocked_winter_items и в локальный профиль.
        val mergedItems = current.unlockedWinterItems + nyOwned
        if (frameId != currentFrame || accValue != currentAcc || mergedItems != current.unlockedWinterItems) {
            persistProfile(
                current.copy(
                    avatarFrame = frameId,
                    avatarAccessory = accValue,
                    ghostFrame = frameId == "ghost",
                    unlockedWinterItems = mergedItems
                )
            )
        }
    }

    private fun equipNyReward(reward: NyReward, equip: Boolean = true) {
        when (reward) {
            is NyReward.Tokens -> addNyTokens(reward.amount)
            is NyReward.Outline -> {
                val itemId = "outline:${reward.outline.id}"
                if (reward.outline != NyOutline.NONE) {
                    nyOwned = nyOwned + itemId
                    if (equip) nyOutline = reward.outline
                }
            }
            is NyReward.Accessory -> {
                val itemId = "acc:${reward.accessory.id}"
                if (reward.accessory != NyAccessory.NONE) {
                    nyOwned = nyOwned + itemId
                    if (equip) nyAccessory = reward.accessory
                }
            }
            is NyReward.Background -> {
                val itemId = "bg:${reward.background.id}"
                if (reward.background != NyBackground.NONE) {
                    nyOwned = nyOwned + itemId
                    if (equip) nyBackground = reward.background
                }
            }
        }
    }

    /** Забирает награду дня Адвент-календаря (только доступный день текущей недели). */
    fun claimNyAdventReward(dayKey: String, reward: NyReward) {
        if (!isNewYearEventActive()) {
            toast("Новогодний ивент ещё не начался")
            return
        }
        if (nyAdventClaimed.contains(dayKey)) return
        val day = currentNyAdventWeek().firstOrNull { it.key == dayKey } ?: return
        if (!nyAdventDayAvailable(day.date)) {
            toast("Этот день ещё не наступил")
            return
        }
        nyAdventClaimed = nyAdventClaimed + dayKey
        LocalPrefs.setNyAdventClaimed(context, nyAdventClaimed)
        equipNyReward(day.reward, equip = true)
        // Гарантированно фиксируем ID предмета в коллекции и профиле
        // (локально + unlocked_winter_items в Supabase), чтобы он сразу
        // появился в гардеробе и его можно было надеть.
        nyRewardItemId(day.reward)?.let { itemId ->
            nyOwned = nyOwned + itemId
        }
        persistNyCosmetics()
        // Редко и по чуть-чуть: по воскресеньям в Адвенте падает 1 Токен.
        val bonusToken = day.date.dayOfWeek.value == 7
        if (bonusToken) addTokens(1)
        toast(
            "Награда получена: ${day.reward.title}" +
                if (bonusToken) " · +1 Токен" else ""
        )
    }

    /** ID предмета из награды для коллекции `nyOwned` / `unlocked_winter_items`. */
    private fun nyRewardItemId(reward: NyReward): String? = when (reward) {
        is NyReward.Tokens -> null
        is NyReward.Outline ->
            if (reward.outline == NyOutline.NONE) null else "outline:${reward.outline.id}"
        is NyReward.Accessory ->
            if (reward.accessory == NyAccessory.NONE) null else "acc:${reward.accessory.id}"
        is NyReward.Background ->
            if (reward.background == NyBackground.NONE) null else "bg:${reward.background.id}"
    }

    /** Покупка предмета в Новогоднем ларьке за снежинки-токены. */
    fun buyNyItem(item: NyShopItem): Boolean {
        if (item.id in nyOwned) return true
        if (nyTokens < item.price) {
            toast("Не хватает ${item.price - nyTokens} новогодних жетонов")
            return false
        }
        addNyTokens(-item.price)
        nyOwned = nyOwned + item.id
        persistNyCosmetics()
        toast("Куплено: ${item.title}")
        return true
    }

    /** Надеть купленный или полученный предмет. */
    fun equipNyItem(item: NyShopItem) {
        if (item.id !in nyOwned) return
        when {
            item.background != NyBackground.NONE -> nyBackground = item.background
            item.outline != NyOutline.NONE -> nyOutline = item.outline
            item.accessory != NyAccessory.NONE -> nyAccessory = item.accessory
        }
        persistNyCosmetics()
        toast("Надето: ${item.title}")
    }

    /** Снять предмет, если он сейчас надет. */
    fun unequipNyItem(item: NyShopItem) {
        when {
            item.background != NyBackground.NONE && nyBackground == item.background ->
                nyBackground = NyBackground.NONE
            item.outline != NyOutline.NONE && nyOutline == item.outline ->
                nyOutline = NyOutline.NONE
            item.accessory != NyAccessory.NONE && nyAccessory == item.accessory ->
                nyAccessory = NyAccessory.NONE
        }
        persistNyCosmetics()
    }

    /** Гардероб профиля: выбирает живой новогодний фон или выключает его. */
    fun selectNyBackground(background: NyBackground) {
        if (background != NyBackground.NONE &&
            !allCosmeticsUnlocked &&
            "bg:${background.id}" !in nyOwned
        ) {
            toast("Сначала разблокируйте этот фон в Новогоднем ивенте")
            return
        }
        nyBackground = background
        persistNyCosmetics()
    }

    /** Полученные подарки: локальный кэш + облако (user_gifts). */
    fun loadMyGifts() {
        val local = LocalPrefs.receivedGifts(context)
        val cached = receivedGifts + local
        if (cached.isNotEmpty()) {
            receivedGifts = cached.distinctBy { it.id }.sortedByDescending { it.created_at }
            LocalPrefs.setReceivedGifts(context, receivedGifts)
        }
        if (!supabase.isConfigured || userId.isBlank()) return
        scope.launch {
            try {
                val remote = withContext(Dispatchers.IO) {
                    supabase.fetchUserGifts(userId)
                }
                if (remote.isNotEmpty()) {
                    val merged = (remote + receivedGifts)
                        .distinctBy { it.id }
                        .sortedByDescending { it.created_at }
                    receivedGifts = merged
                    giftsByUser[userId] = merged
                    LocalPrefs.setReceivedGifts(context, merged)
                }
            } catch (e: Exception) {
                // Локальный кэш подарков остаётся доступен без сети.
            }
        }
    }

    /** Загружает подарки для чужого профиля и кэширует их по receiver_id. */
    fun loadUserGifts(receiverId: String) {
        if (receiverId.isBlank()) return
        if (receiverId == userId) {
            giftsByUser[receiverId] = receivedGifts
        } else {
            val local = LocalPrefs.receivedGifts(context)
                .filter { it.receiver_id == receiverId }
            val existing = giftsByUser[receiverId].orEmpty()
            if (local.isNotEmpty() || existing.isNotEmpty()) {
                giftsByUser[receiverId] = (existing + local).distinctBy { it.id }
            }
        }
        if (!supabase.isConfigured) return
        scope.launch {
            try {
                val remote = withContext(Dispatchers.IO) {
                    supabase.fetchUserGifts(receiverId)
                }
                if (remote.isNotEmpty()) {
                    val merged = (remote + giftsByUser[receiverId].orEmpty())
                        .distinctBy { it.id }
                        .sortedByDescending { it.created_at }
                    giftsByUser[receiverId] = merged
                }
            } catch (e: Exception) {
                // Показываем то, что уже есть локально.
            }
        }
    }

    /** Подарки, полученные пользователем [receiverId] (для сетки в профиле). */
    fun giftsFor(receiverId: String): List<UserGift> =
        if (receiverId == userId) {
            receivedGifts.ifEmpty { giftsByUser[receiverId].orEmpty() }
                .ifEmpty { LocalPrefs.receivedGifts(context).filter { it.receiver_id == receiverId } }
        } else {
            giftsByUser[receiverId] ?: LocalPrefs.receivedGifts(context)
                .filter { it.receiver_id == receiverId }
        }

    fun openGiftShop(target: Profile? = null) {
        giftShopTarget = target?.takeIf { it.id != userId }
        giftShopOpen = true
    }

    fun closeGiftShop() {
        if (giftSending) return
        giftShopOpen = false
        giftShopTarget = null
    }

    private fun persistGift(gift: UserGift, receiverId: String) {
        if (receiverId == userId) {
            receivedGifts = (receivedGifts + gift)
                .distinctBy { it.id }
                .sortedByDescending { it.created_at }
            LocalPrefs.setReceivedGifts(context, receivedGifts)
            giftsByUser[userId] = receivedGifts
        }
        val cached = giftsByUser[receiverId].orEmpty()
        if (receiverId != userId || cached.isNotEmpty()) {
            giftsByUser[receiverId] = (cached + gift)
                .distinctBy { it.id }
                .sortedByDescending { it.created_at }
        }
        if (supabase.isConfigured) {
            scope.launch {
                runCatching { withContext(Dispatchers.IO) { supabase.insertUserGift(gift) } }
            }
        }
    }

    /** Окно на продажу полученного подарка — 48 часов с момента вручения. */
    private val giftSellWindowMs: Long get() = 48L * 60L * 60L * 1000L

    private fun parseGiftCreatedAtMs(raw: String): Long? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        return runCatching { java.time.OffsetDateTime.parse(clean).toInstant().toEpochMilli() }
            .recoverCatching { java.time.Instant.parse(clean).toEpochMilli() }
            .recoverCatching {
                java.time.LocalDateTime.parse(clean).toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
            }
            .getOrNull()
    }

    /** Сколько миллисекунд осталось на продажу подарка (0 — окно закрыто). */
    fun giftSellRemainingMs(
        gift: UserGift,
        nowMs: Long = System.currentTimeMillis()
    ): Long {
        val created = parseGiftCreatedAtMs(gift.created_at) ?: nowMs
        return (created + giftSellWindowMs - nowMs).coerceAtLeast(0L)
    }

    /** 70% от цены подарка — сумма продажи. */
    fun giftSellPrice(item: GiftCatalogItem): Int =
        (item.priceTokens * 70 / 100).coerceAtLeast(if (item.priceTokens > 0) 1 else 0)

    fun canSellGift(gift: UserGift): Boolean =
        gift.receiver_id == userId &&
            gift.catalogItem != null &&
            giftSellRemainingMs(gift) > 0L

    /** Продажа полученного подарка в течение 48 часов: удаляем и начисляем токены. */
    fun sellGift(gift: UserGift): Boolean {
        if (gift.receiver_id != userId) {
            toast("Продать можно только свой подарок")
            return false
        }
        val item = gift.catalogItem
        if (item == null) {
            toast("Подарок отсутствует в каталоге")
            return false
        }
        if (giftSellRemainingMs(gift) <= 0L) {
            toast("48 часов прошло — подарок в коллекции навсегда")
            return false
        }
        val price = giftSellPrice(item)
        val next = receivedGifts.filterNot { it.id == gift.id }
        receivedGifts = next
        giftsByUser[userId] = next
        giftsByUser[gift.receiver_id] = next
        LocalPrefs.setReceivedGifts(context, next)
        addTokens(price)
        if (supabase.isConfigured) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) { supabase.deleteUserGift(gift.id) }
                }
            }
        }
        showReward(
            title = "Подарок продан",
            message = "«${item.name}» продан за $price Токенов"
        )
        toast("Подарок продан · +$price Токенов")
        return true
    }

    /** Служебное сообщение подарка в ЛС: GIFT_MSG|id|name|sender|timestamp|comment. */
    private fun deliverGiftMessage(receiver: Profile, me: Profile?, item: GiftCatalogItem, comment: String) {
        val senderId = me?.id ?: userId
        val senderUsername = me?.username ?: "Аноним"
        val senderName = (me?.displayName ?: "Аноним").replace("|", "/")
        val giftName = item.name.replace("|", "/")
        val timestamp = System.currentTimeMillis().toString()
        val body = "GIFT_MSG|${item.id}|$giftName|$senderName|$timestamp|${comment.trim()}"
        val local = DirectMessage(
            id = "gift-local-${System.currentTimeMillis()}",
            senderId = senderId,
            senderName = senderUsername,
            recipientId = receiver.id,
            recipientName = receiver.username,
            body = body,
            createdAt = "",
            date = "только что",
            isRead = false
        )
        if (dialogTarget?.id == receiver.id) {
            messages = messages + local
        }
        if (!supabase.isConfigured || me == null) return
        scope.launch {
            try {
                val saved = supabase.sendMessage(me, receiver, body)
                if (dialogTarget?.id == receiver.id) {
                    messages = if (messages.any { it.id == local.id }) {
                        messages.map { if (it.id == local.id) saved else it }
                    } else {
                        messages + saved
                    }
                }
                refreshDialogs()
            } catch (e: Exception) {
                if (dialogTarget?.id == receiver.id) {
                    messages = messages.filterNot { it.id == local.id }
                }
            }
        }
    }

    /** Покупка подарка себе в коллекцию за Токены. */
    fun buyGiftForSelf(item: GiftCatalogItem, message: String = ""): Boolean {
        if (giftSending) return false
        if (tokens < item.priceTokens) {
            toast("Не хватает ${item.priceTokens - tokens} Токенов")
            return false
        }
        val me = profile
        if (sessionId == null && me == null) {
            toast("Сначала войдите в аккаунт")
            return false
        }
        addTokens(-item.priceTokens)
        val gift = UserGift(
            id = "gift-${userId}-${System.currentTimeMillis().toString(36)}-" +
                (System.nanoTime() % 1000L).toString().padStart(3, '0'),
            gift_id = item.id,
            sender_id = userId,
            sender_avatar = me?.avatarUrl.orEmpty(),
            sender_name = me?.displayName ?: "Вы",
            receiver_id = userId,
            message = message.trim().take(160),
            created_at = java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC).toString()
        )
        persistGift(gift, userId)
        toast("Подарок «${item.name}» добавлен в коллекцию")
        return true
    }

    /** Покупка подарка и отправка другому пользователю с подписью. */
    fun sendGift(item: GiftCatalogItem, receiver: Profile, message: String): Boolean {
        if (giftSending) return false
        if (receiver.id == userId) return buyGiftForSelf(item, message)
        if (tokens < item.priceTokens) {
            toast("Не хватает ${item.priceTokens - tokens} Токенов")
            return false
        }
        val me = profile
        if (sessionId == null && me == null) {
            toast("Сначала войдите в аккаунт")
            return false
        }
        giftSending = true
        addTokens(-item.priceTokens)
        val gift = UserGift(
            id = "gift-${userId}-${System.currentTimeMillis().toString(36)}-" +
                (System.nanoTime() % 1000L).toString().padStart(3, '0'),
            gift_id = item.id,
            sender_id = userId,
            sender_avatar = me?.avatarUrl.orEmpty(),
            sender_name = me?.displayName ?: "Аноним",
            receiver_id = receiver.id,
            message = message.trim().take(160),
            created_at = java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC).toString()
        )
        persistGift(gift, receiver.id)
        deliverGiftMessage(receiver, me, item, message)
        giftSending = false
        toast("Подарок «${item.name}» отправлен пользователю ${receiver.displayName}")
        return true
    }

    fun openFunZone() {
        funZoneOpen = true
    }

    fun toggleKonata(enabled: Boolean) {
        konataEnabled = enabled
        LocalPrefs.setKonataEnabled(context, enabled)
        toast(if (enabled) "Коната вышла погулять 🐾" else "Коната ушла домой")
    }

    fun toggleMaterialSlop(enabled: Boolean) {
        materialSlop = enabled
        LocalPrefs.setMaterialSlop(context, enabled)
        toast(if (enabled) "Материал Слоп включён 💩" else "Нормальная тема вернулась")
    }

    fun toggleSnowfall(enabled: Boolean) {
        snowfallEnabled = enabled
        LocalPrefs.setSnowfallEnabled(context, enabled)
        toast(if (enabled) "Новогодний снегопад включён ❄" else "Снегопад выключен")
    }

    fun toggleAvatarRotation(value: Boolean) {
        val current = profile ?: return
        persistProfile(current.copy(rotateAvatarShape = value))
    }

    /** Гардероб профиля: выбирает обводку или полностью выключает её. */
    fun setAvatarFrame(id: String) {
        val current = profile ?: return
        val clean = id.trim().lowercase()
        val updated = when (clean) {
            "", "none" -> {
                nyOutline = NyOutline.NONE
                LocalPrefs.setNyOutline(context, nyOutline.id)
                current.copy(avatarFrame = "", ghostFrame = false)
            }
            "ghost" -> {
                if (!current.isOwner) {
                    toast("Эта обводка доступна только !Ghastly")
                    return
                }
                nyOutline = NyOutline.NONE
                LocalPrefs.setNyOutline(context, nyOutline.id)
                current.copy(avatarFrame = "ghost", ghostFrame = true)
            }
            else -> {
                val outline = NyOutline.from(clean)
                if (outline == NyOutline.NONE) return
                if (!nyOwned.contains("outline:${outline.id}")) {
                    toast("Сначала разблокируйте эту обводку в Новогоднем ивенте")
                    return
                }
                nyOutline = outline
                LocalPrefs.setNyOutline(context, outline.id)
                current.copy(avatarFrame = outline.id, ghostFrame = false)
            }
        }
        persistProfile(updated, "Обводка сохранена")
    }

    /** Гардероб профиля: выбирает аксессуар или выключает его. */
    fun setAvatarAccessory(id: String) {
        val current = profile ?: return
        val clean = id.trim().lowercase()
        val updated = when (clean) {
            "", "none" -> {
                nyAccessory = NyAccessory.NONE
                LocalPrefs.setNyAccessory(context, nyAccessory.id)
                current.copy(avatarAccessory = "")
            }
            else -> {
                val accessory = NyAccessory.from(clean)
                if (accessory == NyAccessory.NONE) return
                if (!nyOwned.contains("acc:${accessory.id}")) {
                    toast("Сначала разблокируйте этот аксессуар в Новогоднем ивенте")
                    return
                }
                nyAccessory = accessory
                LocalPrefs.setNyAccessory(context, accessory.id)
                current.copy(avatarAccessory = accessory.id)
            }
        }
        persistProfile(updated, "Аксессуар сохранён")
    }

    fun setBanner(style: BannerStyle) {
        val current = profile ?: return
        if (style.exclusive &&
            !allCosmeticsUnlocked &&
            !LocalPrefs.unlockedBanners(context).contains(style)
        ) {
            toast("Сначала введите промокод на этот фон")
            return
        }
        persistProfile(current.copy(banner = style))
    }

    fun setBannerColor(color: Long) {
        val current = profile ?: return
        persistProfile(current.copy(bannerColor = color))
    }

    /** Ручной выбор бейджей: 0–3 слота, можно снять все. */
    fun toggleBadgeSelection(kind: BadgeKind) {
        val current = profile ?: return
        if (!current.badges.contains(kind)) {
            toast("Этот бейдж ещё не разблокирован")
            return
        }
        val selected = current.selectedBadges.toMutableList()
        if (selected.contains(kind)) {
            selected.remove(kind)
        } else {
            if (selected.size >= 2) {
                toast("Рядом с ником помещаются только 2 бейджа")
                return
            }
            selected.add(kind)
        }
        persistProfile(current.copy(selectedBadges = selected.distinct()))
    }

    // -------------------------------------------------------- индикатор бейджей

    fun refreshBadgeNotice() {
        val badges = profile?.badges ?: emptySet()
        val seen = LocalPrefs.seenBadges(context)
        hasNewBadges = badges.any { !seen.contains(it) }
    }

    fun markBadgesSeen() {
        val badges = profile?.badges ?: emptySet()
        LocalPrefs.markAllBadgesSeen(context, badges)
        hasNewBadges = false
    }

    fun openBadge(kind: BadgeKind) {
        zoomedBadge = kind
    }

    fun closeBadge() {
        zoomedBadge = null
    }

    // ------------------------------------------------------------ уведомления

    fun showReward(title: String, message: String, badge: BadgeKind? = null) {
        rewardToast = RewardToast(title = title, message = message, badge = badge)
    }

    fun dismissReward() {
        rewardToast = null
    }

    // ------------------------------------------------------------ Dev-режим

    /**
     * Семь быстрых тапов по заголовку «GhastlyStore». Если бейджа dev ещё
     * нет — открываем заявку в разработчики. Повторный отсчёт сбрасывается,
     * если между тапами прошло больше 1,6 секунды.
     */
    fun tapTitle() {
        val now = System.currentTimeMillis()
        titleTaps = if (now - lastTitleTapAt > 1_600L) 1 else titleTaps + 1
        lastTitleTapAt = now
        if (titleTaps >= 7) {
            titleTaps = 0
            devHint = null
            if (hasDeveloperBadge) {
                toast("Бейдж разработчика уже есть")
            } else if (profile == null) {
                toast("Сначала войдите в аккаунт")
            } else if (!supabase.isConfigured) {
                toast("Для заявки нужен Supabase")
            } else {
                devApplyError = null
                devApplicationOpen = true
            }
            return
        }
        devHint = when {
            hasDeveloperBadge -> null
            titleTaps >= 4 -> {
                val left = 7 - titleTaps
                "Ещё $left ${pluralTaps(left)} до заявки в разработчики…"
            }
            else -> null
        }
    }

    private fun pluralTaps(count: Int): String = when {
        count == 1 -> "тап"
        count in 2..4 -> "тапа"
        else -> "тапов"
    }

    // -------------------------------------------------- заявки в разработчики

    fun closeDevApplication() {
        if (devApplySending) return
        devApplicationOpen = false
        devApplyError = null
        titleTaps = 0
    }

    /**
     * Заявка сохраняется в Supabase как уведомление каждому модератору и
     * !Ghastly (таблица notifications, kind = dev_apply). app_id — id
     * заявителя, app_name — его ник: по ним модератор одобряет или отклоняет.
     */
    fun submitDevApplication(text: String) {
        val current = profile ?: run {
            devApplyError = "Сначала войдите в аккаунт"
            return
        }
        val trimmed = text.trim()
        if (trimmed.length < 20) {
            devApplyError = "Расскажите чуть подробнее — хотя бы 20 символов"
            return
        }
        if (trimmed.length > 1200) {
            devApplyError = "Слишком длинно: максимум 1200 символов"
            return
        }
        if (!supabase.isConfigured) {
            devApplyError = "Заявка уходит только через Supabase"
            return
        }
        if (devApplySending) return
        devApplySending = true
        devApplyError = null
        scope.launch {
            try {
                val recipients = withContext(Dispatchers.IO) {
                    supabase.fetchModeratorIds()
                }
                if (recipients.isEmpty()) {
                    devApplyError = "Не нашли модераторов для отправки"
                    return@launch
                }
                val letter = trimmed +
                    "\n\nЗаявитель: ${current.displayName} (@${current.username})"
                var sent = 0
                for (id in recipients) {
                    val ok = withContext(Dispatchers.IO) {
                        supabase.sendNotification(
                            userId = id,
                            title = "Заявка в разработчики",
                            body = letter,
                            appId = current.id,
                            appName = current.username,
                            kind = NotificationKinds.DEV_APPLY
                        )
                    }
                    if (ok) sent++
                }
                if (sent == 0) {
                    devApplyError = "Сервер не принял заявку. Попробуйте позже"
                    return@launch
                }
                devApplicationOpen = false
                titleTaps = 0
                devHint = null
                showReward(
                    title = "Заявка отправлена",
                    message = "Модераторы рассмотрят её и ответят уведомлением"
                )
            } catch (e: Exception) {
                devApplyError = "Не удалось отправить: ${e.message ?: "ошибка сети"}"
            } finally {
                devApplySending = false
            }
        }
    }

    /** Развернуть письмо-заявку из ящика уведомлений. */
    fun openDevLetter(note: AppNotification) {
        markNotificationRead(note)
        devLetter = note
        devRejectOpen = false
        devRejectReason = ""
        devRejectError = null
    }

    fun closeDevLetter() {
        if (devLetterBusy) return
        devLetter = null
        devRejectOpen = false
        devRejectReason = ""
        devRejectError = null
    }

    fun openDevReject() {
        if (devLetterBusy) return
        devRejectError = null
        devRejectReason = ""
        devRejectOpen = true
    }

    fun closeDevReject() {
        if (devLetterBusy) return
        devRejectOpen = false
        devRejectReason = ""
        devRejectError = null
    }

    /** Одобрение: бейдж dev в profiles.badges + уведомление заявителю. */
    fun approveDevApplication(note: AppNotification) {
        if (!canModerate) {
            toast("Одобрять заявки могут только $OWNER_USERNAME и модераторы")
            return
        }
        if (!supabase.isConfigured || devLetterBusy) return
        val applicantId = note.applicantId
        if (applicantId.isBlank()) {
            toast("В заявке нет id заявителя")
            return
        }
        devLetterBusy = true
        scope.launch {
            try {
                val target = withContext(Dispatchers.IO) { supabase.fetchProfile(applicantId) }
                if (target == null) {
                    toast("Профиль заявителя не найден")
                    return@launch
                }
                val badges = target.badges + BadgeKind.DEVELOPER
                // Developer ставим первым: он попадает в видимые бейджи у ника.
                val selected = (listOf(BadgeKind.DEVELOPER) + target.selectedBadges)
                    .distinct()
                val saved = withContext(Dispatchers.IO) {
                    supabase.updateBadges(target.id, badges, selected)
                }
                if (!saved) {
                    toast("Не удалось выдать бейдж разработчика")
                    return@launch
                }
                val updated = target.copy(badges = badges, selectedBadges = selected)
                profilesById[updated.id] = updated
                if (updated.username.isNotBlank()) authorProfiles[updated.username] = updated
                if (publicProfileTarget?.id == updated.id) publicProfileTarget = updated
                if (profile?.id == updated.id) profile = updated

                withContext(Dispatchers.IO) {
                    supabase.sendNotification(
                        userId = target.id,
                        title = "Заявка одобрена",
                        body = "Поздравляем! Вам выдан бейдж «Developer». " +
                            "Заходите в «Профиль», чтобы он появился рядом с ником.",
                        kind = NotificationKinds.DEV_APPROVED
                    )
                }
                withContext(Dispatchers.IO) {
                    supabase.resolveDevApplications(
                        applicantId,
                        NotificationKinds.DEV_APPLY_APPROVED
                    )
                }
                notifications = notifications.map {
                    if (it.isDevApplication && it.applicantId == applicantId &&
                        it.devApplicationPending
                    ) {
                        it.copy(kind = NotificationKinds.DEV_APPLY_APPROVED, isRead = true)
                    } else {
                        it
                    }
                }
                devLetter = null
                devRejectOpen = false
                toast("${target.displayName} теперь разработчик")
            } catch (e: Exception) {
                toast("Не удалось одобрить: ${e.message ?: "ошибка сети"}")
            } finally {
                devLetterBusy = false
            }
        }
    }

    /** Отклонение: причина уходит заявителю отдельным уведомлением. */
    fun rejectDevApplication(note: AppNotification, reason: String) {
        if (!canModerate) {
            toast("Отклонять заявки могут только $OWNER_USERNAME и модераторы")
            return
        }
        if (!supabase.isConfigured || devLetterBusy) return
        val trimmed = reason.trim()
        if (trimmed.length < 8) {
            devRejectError = "Напишите причину хотя бы в 8 символов"
            return
        }
        val applicantId = note.applicantId
        if (applicantId.isBlank()) {
            devRejectError = "В заявке нет id заявителя"
            return
        }
        devRejectError = null
        devLetterBusy = true
        scope.launch {
            try {
                val delivered = withContext(Dispatchers.IO) {
                    supabase.sendNotification(
                        userId = applicantId,
                        title = "Заявка отклонена",
                        body = "Причина: $trimmed",
                        kind = NotificationKinds.DEV_REJECTED
                    )
                }
                if (!delivered) {
                    devRejectError = "Сервер не принял уведомление"
                    return@launch
                }
                withContext(Dispatchers.IO) {
                    supabase.resolveDevApplications(
                        applicantId,
                        NotificationKinds.DEV_APPLY_REJECTED
                    )
                }
                notifications = notifications.map {
                    if (it.isDevApplication && it.applicantId == applicantId &&
                        it.devApplicationPending
                    ) {
                        it.copy(kind = NotificationKinds.DEV_APPLY_REJECTED, isRead = true)
                    } else {
                        it
                    }
                }
                devLetter = null
                devRejectOpen = false
                devRejectReason = ""
                toast("Заявка отклонена, причина отправлена")
            } catch (e: Exception) {
                devRejectError = "Не удалось отклонить: ${e.message ?: "ошибка сети"}"
            } finally {
                devLetterBusy = false
            }
        }
    }

    /**
     * Секретный PIN включает только режим публикации. Бейдж Developer
     * здесь не выдаётся: его можно получить исключительно одобрением заявки.
     */
    fun unlockDev() {
        if (devMode) return
        devMode = true
        LocalPrefs.setDevUnlocked(context, true)
        showReward(
            title = "Dev-режим включён",
            message = "Публикация приложений доступна. Бейдж Developer выдаётся по заявке"
        )
    }

    // -------------------------------------------------------------- промокоды

    /**
     * Бейджи-должности. Их выдаёт только модерация/админка —
     * никакой промокод не должен открывать роль.
     */
    private val roleBadges = setOf(
        BadgeKind.MODERATOR,
        BadgeKind.DEVELOPER
    )

    /** Служебные слова в value кода: даже «badge» с таким значением не выдаём. */
    private val roleWords = setOf(
        "creator", "moderator", "mod", "developer", "dev", "admin", "owner",
        "staff", "curator", "создатель", "модератор", "разработчик"
    )

    /**
     * Промокод из таблицы `promo_codes`. Разрешены только косметика и ивенты:
     * фоны панельки и обычные бейджи. Должности кодами не выдаются.
     */
    fun redeemPromo(raw: String) {
        if (promoBusy) return
        val code = raw.trim().uppercase(Locale.US)
        if (code.isBlank()) {
            promoMessage = "Введите промокод"
            return
        }
        val current = profile
        if (current == null) {
            promoMessage = "Сначала войдите в аккаунт"
            return
        }
        if (!supabase.isConfigured) {
            promoMessage = "Supabase не настроен"
            return
        }
        promoBusy = true
        promoMessage = "Проверяем промокод…"
        scope.launch {
            try {
                val promo = withContext(Dispatchers.IO) {
                    supabase.claimPromoCode(code)
                }
                if (promo == null) {
                    promoMessage = "Промокод не найден, неактивен или закончился"
                    return@launch
                }
                val latest = profile?.takeIf { it.id == current.id } ?: current
                // creator_only — не роль, а ограничение доступа к коду.
                if (promo.creatorOnly && !latest.isOwner) {
                    promoMessage = "Промокод не найден или неактивен"
                    return@launch
                }
                when (promo.rewardType) {
                    "badge" -> grantCosmeticBadge(promo.rewardValue, latest)
                    "banner" -> grantPanelBanner(promo.rewardValue, latest)
                    "tokens", "token" -> grantPromoTokens(promo.rewardValue, winter = false)
                    "winter_tokens", "winter_token", "winter" ->
                        grantPromoTokens(promo.rewardValue, winter = true)
                    "outline", "frame", "avatar_frame" ->
                        grantWinterCosmetic("outline", promo.rewardValue)
                    "accessory", "acc", "avatar_accessory" ->
                        grantWinterCosmetic("accessory", promo.rewardValue)
                    else -> promoMessage = "Промокоды выдают только токены, фон, обводку и аксессуары"
                }
            } catch (t: Throwable) {
                promoMessage = "Не удалось проверить промокод: " +
                    (t.message?.takeIf { it.isNotBlank() } ?: "ошибка сети")
            } finally {
                promoBusy = false
            }
        }
    }

    /** Токены или Новогодние жетоны из промокода. */
    private fun grantPromoTokens(rawValue: String, winter: Boolean) {
        val amount = rawValue.trim().toIntOrNull()?.coerceIn(1, 100_000) ?: 1
        if (winter) {
            addNyTokens(amount)
            promoMessage = "Вам начислено $amount Новогодних жетонов"
            toast("+$amount Новогодних жетонов")
        } else {
            addTokens(amount)
            promoMessage = "Вам начислено $amount Токенов"
            toast("+$amount Токенов")
        }
    }

    /** Обводка или аксессуар из промокода (новогодняя косметика). */
    private fun grantWinterCosmetic(kind: String, rawValue: String) {
        val value = rawValue.trim().lowercase(Locale.US)
            .removePrefix("outline:").removePrefix("acc:").removePrefix("accessory:")
        if (kind == "outline") {
            val outline = NyOutline.values().firstOrNull {
                it != NyOutline.NONE && it.id == value
            }
            if (outline == null) {
                promoMessage = "Награда промокода недоступна"
                return
            }
            nyOwned = nyOwned + "outline:${outline.id}"
            nyOutline = outline
            persistNyCosmetics()
            showReward(title = "Поздравляем!", message = "Вы получили обводку «${outline.title}»")
            promoMessage = "Поздравляем! Вы получили обводку «${outline.title}»"
        } else {
            val accessory = NyAccessory.values().firstOrNull {
                it != NyAccessory.NONE && it.id == value
            }
            if (accessory == null) {
                promoMessage = "Награда промокода недоступна"
                return
            }
            nyOwned = nyOwned + "acc:${accessory.id}"
            nyAccessory = accessory
            persistNyCosmetics()
            showReward(title = "Поздравляем!", message = "Вы получили аксессуар «${accessory.title}»")
            promoMessage = "Поздравляем! Вы получили аксессуар «${accessory.title}»"
        }
    }

    // ------------------------------------------------------ панель создателя

    /**
     * Начисляет Токены или Новогодние жетоны пользователю.
     * Баланс хранится в profiles (tokens, winter_tokens); себе — ещё и локально.
     */
    fun grantCreatorCurrency(rawUsername: String, currency: String, amount: Int) {
        if (!isCreator) {
            toast("Панель создателя доступна только !Ghastly")
            return
        }
        if (!supabase.isConfigured) {
            toast("Supabase не настроен")
            return
        }
        val clean = rawUsername.trim().removePrefix("@").trim()
        if (clean.isEmpty()) {
            toast("Введите @username или ник пользователя")
            return
        }
        if (amount <= 0 || amount > 1_000_000) {
            toast("Сумма должна быть от 1 до 1 000 000")
            return
        }
        scope.launch {
            try {
                val target = profilesById.values.firstOrNull {
                    it.username.equals(clean, ignoreCase = true) || it.id == clean
                } ?: withContext(Dispatchers.IO) { supabase.fetchProfileByUsername(clean) }
                if (target == null) {
                    toast("Пользователь @$clean не найден")
                    return@launch
                }
                val updated = withContext(Dispatchers.IO) {
                    supabase.addCurrencyToUser(target.id, currency, amount)
                }
                if (target.id == userId) {
                    tokens = updated.tokens
                    LocalPrefs.setTokens(context, updated.tokens, userId)
                    nyTokens = updated.winterTokens
                    LocalPrefs.setNyTokens(context, updated.winterTokens, userId)
                }
                profilesById[target.id] = target
                val winter = currency.startsWith("winter", ignoreCase = true)
                val label = if (winter) "Новогодних жетонов" else "Токенов"
                toast("Начислено $amount $label пользователю @${target.username}")
            } catch (e: Exception) {
                toast("Ошибка начисления: ${e.message ?: "сеть"}")
            }
        }
    }

    /** Тест-режим создателя: весь Адвент, вся косметика и запас валют. */
    fun unlockEverythingForCreator() {
        if (!isCreator) {
            toast("Панель создателя доступна только !Ghastly")
            return
        }
        // Включаем тест-режим навсегда: все узоры и новогодние панельки
        // остаются открытыми и после перезапуска приложения.
        if (!devMode) {
            devMode = true
            LocalPrefs.setDevUnlocked(context, true)
        }
        LocalPrefs.setUnlockedBanners(
            context,
            LocalPrefs.unlockedBanners(context) + BannerStyle.exclusive()
        )
        val allItems = buildSet {
            NyOutline.values().filter { it != NyOutline.NONE }.forEach { add("outline:${it.id}") }
            NyAccessory.values().filter { it != NyAccessory.NONE }.forEach { add("acc:${it.id}") }
            NyBackground.values().filter { it != NyBackground.NONE }.forEach { add("bg:${it.id}") }
            NY_SHOP_ITEMS.forEach { add(it.id) }
        }
        nyOwned = nyOwned + allItems
        // Открываем весь Адвент-календарь: все окошки декабря и января.
        val today = LocalDate.now()
        val startYear = if (today.monthValue == 1) today.year - 1 else today.year
        var date = LocalDate.of(startYear, 12, 1)
        val end = LocalDate.of(startYear + 1, 1, 8)
        val keys = mutableSetOf<String>()
        while (!date.isAfter(end)) {
            keys += "ny:${date.year}:${date.dayOfYear}"
            date = date.plusDays(1)
        }
        nyAdventClaimed = nyAdventClaimed + keys
        LocalPrefs.setNyAdventClaimed(context, nyAdventClaimed)
        LocalPrefs.setNyOwned(context, nyOwned)
        syncNyCosmetics()
        // profiles.unlocked_winter_items + advent_claimed_days: все дни
        // месяца строками "1".."31" (одним сохранением, без гонки запросов).
        val current = profile
        if (current != null) {
            persistProfile(
                current.copy(
                    unlockedWinterItems = current.unlockedWinterItems + allItems,
                    adventClaimedDays = current.adventClaimedDays + ADVENT_ALL_DAYS
                )
            )
        } else {
            persistNyCosmetics()
        }
        addTokens(1000)
        addNyTokens(2000)
        pushWallet()
        toast("Тест-режим: всё открыто · +1000 Токенов и +2000 жетонов")
    }

    /** Косметический бейдж из кода. Роли и служебные значения отсекаются. */
    private fun grantCosmeticBadge(rawValue: String, latest: Profile) {
        if (isRoleReward(rawValue)) {
            promoMessage = "Должностные бейджи промокодами не выдаются"
            return
        }
        val badge = BadgeKind.from(rawValue)
        if (badge == null || badge in roleBadges) {
            promoMessage = "Должностные бейджи промокодами не выдаются"
            return
        }
        LocalPrefs.setUnlockedBadges(context, LocalPrefs.unlockedBadges(context) + badge)
        persistProfile(latest.copy(badges = latest.badges + badge))
        refreshBadgeNotice()
        showReward(
            title = "Поздравляем!",
            message = "Вы получили бейдж «${badge.label}»",
            badge = badge
        )
        promoMessage = "Поздравляем! Вы получили бейдж «${badge.label}»"
    }

    /** Фон карточной панельки — ивентовая косметика. */
    private fun grantPanelBanner(rawValue: String, latest: Profile) {
        val banner = BannerStyle.values().firstOrNull {
            it != BannerStyle.PLAIN && it.id.equals(rawValue.trim(), ignoreCase = true)
        }
        if (banner == null) {
            promoMessage = "Награда промокода недоступна"
            return
        }
        LocalPrefs.setUnlockedBanners(context, LocalPrefs.unlockedBanners(context) + banner)
        persistProfile(latest.copy(banner = banner))
        showReward(
            title = "Поздравляем!",
            message = "Вы получили фон панельки «${banner.label}»"
        )
        promoMessage = "Поздравляем! Вы получили фон панельки «${banner.label}»"
    }

    /** true, если значение кода похоже на должность, а не на косметику. */
    private fun isRoleReward(rawValue: String): Boolean {
        val value = rawValue.trim().lowercase(Locale.US)
        if (value.isEmpty()) return true
        return roleWords.any { word ->
            value == word || value.startsWith("${word}_") || value.startsWith("$word-") ||
                value.startsWith("$word.")
        }
    }

    // ------------------------------------------------------------ пароль

    /** Меняет пароль: сверяет старый хеш и обновляет password_hash в Supabase. */
    fun changePassword(oldPassword: String, newPassword: String) {
        if (passwordBusy) return
        val current = profile ?: run {
            toast("Сначала войдите в аккаунт")
            return
        }
        if (oldPassword.isBlank()) {
            toast("Введите старый пароль")
            return
        }
        if (newPassword.length < 6) {
            toast("Новый пароль должен быть не короче 6 символов")
            return
        }
        passwordBusy = true
        scope.launch {
            try {
                val account = withContext(Dispatchers.IO) {
                    if (supabase.isConfigured) {
                        supabase.findAccount(
                            current.username,
                            passwordHash(current.username, oldPassword)
                        )
                    } else {
                        current
                    }
                }
                if (account == null) {
                    toast("Старый пароль неверный")
                    return@launch
                }
                val newHash = passwordHash(current.username, newPassword)
                if (supabase.isConfigured) {
                    withContext(Dispatchers.IO) {
                        supabase.upsertProfile(current, newHash)
                    }
                }
                toast("Пароль обновлён")
            } catch (t: Throwable) {
                toast(t.message?.takeIf { it.isNotBlank() } ?: "Не удалось сменить пароль")
            } finally {
                passwordBusy = false
            }
        }
    }

    // ------------------------------------------------------- установка APK

    /** id приложения, чью загрузку пользователь отменил. */
    var cancelDownloadId by mutableStateOf<String?>(null)

    fun cancelDownload(app: StoreApp) {
        if (downloadingId != app.id && installingId != app.id) return
        // Мгновенная отмена: рвём корутину ApkInstaller, удаляем недокачанный
        // файл и сразу возвращаем экран в IDLE (иконка пружинно вернётся к 1f).
        cancelDownloadId = app.id
        ApkInstaller.cancelDownload()
        installStage = InstallStage.IDLE
        installingId = null
        downloadingId = null
        downloadFraction = 0f
        downloadProgress = 0
        toast("Загрузка отменена")
    }

    /** Локально скачанный APK этой версии, если он ещё лежит в кэше. */
    private fun cachedApkFile(app: StoreApp): File =
        File(File(context.cacheDir, "apk"), ApkInstaller.fileNameFor(app.name, app.version))

    /** packageName и versionCode из локального .apk через PackageManager. */
    private fun archivePackageInfo(app: StoreApp): android.content.pm.PackageInfo? = try {
        val file = cachedApkFile(app)
        if (file.exists() && file.length() > 0) {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        } else {
            null
        }
    } catch (t: Throwable) {
        null
    }

    /** packageName приложения: из памяти, настроек или из локального .apk. */
    fun packageNameFor(app: StoreApp): String? {
        val known = installedPackages[app.id]?.takeIf { it.isNotBlank() }
            ?: LocalPrefs.apkPackage(context, app.id)
        if (!known.isNullOrBlank()) return known
        val fromApk = archivePackageInfo(app)?.packageName?.takeIf { it.isNotBlank() }
        if (fromApk != null) installedPackages[app.id] = fromApk
        return fromApk
    }

    private fun installedPackageInfo(app: StoreApp): android.content.pm.PackageInfo? {
        val pkg = packageNameFor(app) ?: return null
        return try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(pkg, 0)
        } catch (t: Throwable) {
            null
        }
    }

    private fun packageVersionCode(info: android.content.pm.PackageInfo): Long =
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }

    fun isInstalled(app: StoreApp): Boolean {
        installedRevision
        return installedPackageInfo(app) != null
    }

    fun installedVersionOf(app: StoreApp): String? {
        installedRevision
        return installedPackageInfo(app)?.versionName
    }

    fun installedVersionCodeOf(app: StoreApp): Long {
        installedRevision
        return installedPackageInfo(app)?.let { packageVersionCode(it) } ?: 0L
    }

    /** true, если установленный пакет старее серверной версии или нового APK. */
    fun hasUpdate(app: StoreApp): Boolean {
        val installed = run {
            installedRevision
            installedPackageInfo(app)
        } ?: return false
        val archive = archivePackageInfo(app)
        if (archive != null) {
            val installedCode = packageVersionCode(installed)
            val archiveCode = packageVersionCode(archive)
            if (archiveCode > 0L && installedCode > 0L && archiveCode > installedCode) return true
            val archiveName = archive.versionName
            val installedName = installed.versionName
            if (archiveName != null && installedName != null &&
                compareVersions(archiveName, installedName) > 0
            ) return true
        }
        val installedName = installed.versionName ?: return false
        return compareVersions(app.version, installedName) > 0
    }

    /** Перечитывает наличие пакета на телефоне после установщика/удаления. */
    fun refreshInstalledState(app: StoreApp) {
        val info = installedPackageInfo(app)
        if (info != null) {
            val pkg = info.packageName.takeIf { it.isNotBlank() } ?: packageNameFor(app)
            if (pkg != null) installedPackages[app.id] = pkg
        } else if (packageNameFor(app) != null) {
            installedPackages.remove(app.id)
        }
        installedRevision++
    }

    fun openInstalledApp(app: StoreApp) {
        if (!ApkInstaller.launch(context, packageNameFor(app))) {
            toast("Приложение ещё не установлено")
        }
    }

    fun uninstallApp(app: StoreApp) {
        if (!ApkInstaller.uninstall(context, packageNameFor(app))) {
            toast("Не удалось открыть удаление")
        }
    }

    private fun compareVersions(remote: String, local: String): Int {
        val a = versionParts(remote)
        val b = versionParts(local)
        val size = maxOf(a.size, b.size)
        for (index in 0 until size) {
            val left = a.getOrElse(index) { 0 }
            val right = b.getOrElse(index) { 0 }
            if (left != right) return left.compareTo(right)
        }
        return 0
    }

    private fun versionParts(raw: String): List<Int> =
        raw.split('.', '-', '_', ' ')
            .mapNotNull { part -> part.takeWhile { it.isDigit() }.toIntOrNull() }

    // ---------------------------------------------------------------- лайки
    /** Id владельца публикации: author_id, а для старых записей — developer_id. */
    fun appOwnerId(app: StoreApp?): String =
        app?.authorId?.takeIf { it.isNotBlank() }
            ?: app?.developerId?.takeIf { it.isNotBlank() }
            ?: ""

    /** Текущий пользователь — автор этой публикации? */
    fun isAppOwner(app: StoreApp): Boolean {
        val owner = appOwnerId(app)
        return owner.isNotBlank() && owner == userId
    }

    private fun commitLike(
        targetType: String,
        targetId: String,
        liked: Boolean,
        count: Int,
        badgeChanged: Boolean = false,
        badgeValue: Boolean = false,
        onRevert: () -> Unit
    ) {
        if (!supabase.isConfigured) return
        val key = supabase.likedKey(targetType, targetId)
        val me = userId
        scope.launch {
            try {
                if (!supabase.setLikeRecord(me, targetType, targetId, liked)) {
                    throw IOException("Не удалось сохранить лайк")
                }
                if (!supabase.updateLikeCount(targetType, targetId, count)) {
                    throw IOException("Не удалось обновить счётчик")
                }
                if (badgeChanged) {
                    supabase.updateLikedByAuthor(targetType, targetId, badgeValue)
                }
                likedKeys = if (liked) likedKeys + key else likedKeys - key
            } catch (e: Exception) {
                onRevert()
                toast("Не удалось сохранить лайк: ${e.message ?: "нет сети"}")
            }
        }
    }

    private fun applyAppLikeEverywhere(appId: String, liked: Boolean, count: Int) {
        apps.forEach { app ->
            if (app.id == appId) {
                app.liked = liked
                app.likes = count
            }
        }
        myApps.forEach { app ->
            if (app.id == appId) {
                app.liked = liked
                app.likes = count
            }
        }
    }

    private fun applyPostLikeEverywhere(postId: String, liked: Boolean, count: Int) {
        feed.forEach { post ->
            if (post.id == postId) {
                post.liked = liked
                post.likes = count
            }
        }
        myPosts.forEach { post ->
            if (post.id == postId) {
                post.liked = liked
                post.likes = count
            }
        }
        myReposts.forEach { item ->
            item.post?.let { post ->
                if (post.id == postId) {
                    post.liked = liked
                    post.likes = count
                }
            }
        }
    }

    private fun applyReviewLikeEverywhere(
        reviewId: String,
        liked: Boolean,
        count: Int,
        likedByAuthor: Boolean?
    ) {
        fun apply(review: Review) {
            if (review.id == reviewId) {
                review.liked = liked
                review.likes = count
                if (likedByAuthor != null) review.likedByAuthor = likedByAuthor
            }
        }
        apps.forEach { app -> app.reviews.forEach(::apply) }
        myApps.forEach { app -> app.reviews.forEach(::apply) }
        myReposts.forEach { item -> item.review?.let(::apply) }
    }

    fun toggleLike(app: StoreApp) {
        val wasLiked = app.liked
        val previous = app.likes
        val newLiked = !wasLiked
        val optimistic = (previous + if (newLiked) 1 else -1).coerceAtLeast(0)
        app.liked = newLiked
        app.likes = optimistic
        applyAppLikeEverywhere(app.id, newLiked, optimistic)
        commitLike(
            targetType = "app",
            targetId = app.id,
            liked = newLiked,
            count = optimistic,
            onRevert = {
                app.liked = wasLiked
                app.likes = previous
                applyAppLikeEverywhere(app.id, wasLiked, previous)
            }
        )
    }

    fun toggleLike(post: Post) {
        val wasLiked = post.liked
        val previous = post.likes
        val newLiked = !wasLiked
        val optimistic = (previous + if (newLiked) 1 else -1).coerceAtLeast(0)
        post.liked = newLiked
        post.likes = optimistic
        applyPostLikeEverywhere(post.id, newLiked, optimistic)
        commitLike(
            targetType = "post",
            targetId = post.id,
            liked = newLiked,
            count = optimistic,
            onRevert = {
                post.liked = wasLiked
                post.likes = previous
                applyPostLikeEverywhere(post.id, wasLiked, previous)
            }
        )
    }

    fun toggleLikeReview(review: Review) {
        val wasLiked = review.liked
        val previous = review.likes
        val wasByAuthor = review.likedByAuthor
        val newLiked = !wasLiked
        val optimistic = (previous + if (newLiked) 1 else -1).coerceAtLeast(0)
        val app = apps.firstOrNull { it.id == review.appId }
            ?: myApps.firstOrNull { it.id == review.appId }
        val owner = appOwnerId(app)
        val byAuthor = owner.isNotBlank() && userId.isNotBlank() && owner == userId
        review.liked = newLiked
        review.likes = optimistic
        if (byAuthor) review.likedByAuthor = newLiked
        applyReviewLikeEverywhere(
            review.id,
            newLiked,
            optimistic,
            if (byAuthor) newLiked else null
        )
        commitLike(
            targetType = "review",
            targetId = review.id,
            liked = newLiked,
            count = optimistic,
            badgeChanged = byAuthor,
            badgeValue = newLiked,
            onRevert = {
                review.liked = wasLiked
                review.likes = previous
                review.likedByAuthor = wasByAuthor
                applyReviewLikeEverywhere(
                    review.id,
                    wasLiked,
                    previous,
                    if (byAuthor) wasByAuthor else null
                )
            }
        )
    }

    /**
     * Лайк комментария. ownerId — автор поста или приложения, под которым
     * оставлен комментарий: его лайк помечается как «Понравилось автору».
     */
    fun toggleLikeComment(comment: Comment, ownerId: String) {
        val wasLiked = comment.liked
        val previous = comment.likes
        val wasByAuthor = comment.likedByAuthor
        val newLiked = !wasLiked
        val optimistic = (previous + if (newLiked) 1 else -1).coerceAtLeast(0)
        val byAuthor = ownerId.isNotBlank() && userId.isNotBlank() && ownerId == userId
        comment.liked = newLiked
        comment.likes = optimistic
        if (byAuthor) comment.likedByAuthor = newLiked
        commitLike(
            targetType = "comment",
            targetId = comment.id,
            liked = newLiked,
            count = optimistic,
            badgeChanged = byAuthor,
            badgeValue = newLiked,
            onRevert = {
                comment.liked = wasLiked
                comment.likes = previous
                comment.likedByAuthor = wasByAuthor
            }
        )
    }

    // ----------------------------------------------------------- комментарии

    private suspend fun refreshCommentProfiles(comments: List<Comment>) {
        val names = comments.map { it.username }.filter { it.isNotBlank() }.distinct().take(60)
        if (names.isNotEmpty()) {
            try {
                supabase.fetchProfilesByUsernames(names).forEach { (key, loaded) ->
                    authorProfiles[key] = loaded
                    if (loaded.id.isNotBlank()) profilesById[loaded.id] = loaded
                }
            } catch (e: Exception) {
                // некритично: аватарки комментариев просто не подгрузятся
            }
        }
        val ids = comments.map { it.userId }.filter { it.isNotBlank() }.distinct().take(60)
        if (ids.isNotEmpty()) {
            try {
                supabase.fetchProfilesByIds(ids).forEach { (id, loaded) ->
                    profilesById[id] = loaded
                    if (loaded.username.isNotBlank()) {
                        authorProfiles[loaded.username] = loaded
                    }
                }
            } catch (e: Exception) {
                // некритично
            }
        }
    }

    fun loadComments(targetType: String, targetId: String, force: Boolean = false) {
        if (targetId.isBlank()) return
        val key = "$targetType:$targetId"
        if (!force && (commentsByTarget.containsKey(key) || commentsLoadingKey == key)) return
        if (!supabase.isConfigured) {
            if (!commentsByTarget.containsKey(key)) commentsByTarget[key] = emptyList()
            return
        }
        commentsLoadingKey = key
        scope.launch {
            try {
                val remote = supabase.fetchComments(targetType, targetId)
                remote.forEach { comment ->
                    comment.liked = likedKeys.contains(supabase.likedKey("comment", comment.id))
                }
                commentsByTarget[key] = remote
                if (targetType == "post") {
                    commentPreviews[targetId] = CommentPreview(
                        count = remote.size,
                        latest = remote.takeLast(3).reversed()
                    )
                }
                refreshCommentProfiles(remote)
                if (remote.isNotEmpty()) syncLikedKeys()
            } catch (e: Exception) {
                toast("Не удалось загрузить комментарии: ${e.message ?: "нет сети"}")
            } finally {
                if (commentsLoadingKey == key) commentsLoadingKey = null
            }
        }
    }

    fun sendComment(
        targetType: String,
        targetId: String,
        body: String,
        replyTo: Comment? = null,
        targetTitle: String = ""
    ) {
        val text = body.trim()
        if (text.isBlank()) {
            toast("Напишите комментарий")
            return
        }
        if (commentSending) return
        val me = profile
        val username = me?.username?.takeIf { it.isNotBlank() }
        if (username == null) {
            toast("Войдите в аккаунт, чтобы комментировать")
            return
        }
        if (!supabase.isConfigured) {
            toast("Комментарии доступны онлайн")
            return
        }
        val key = "$targetType:$targetId"
        commentSending = true
        scope.launch {
            try {
                val saved = supabase.postComment(
                    targetType = targetType,
                    targetId = targetId,
                    userId = userId,
                    username = username,
                    body = text,
                    replyToId = replyTo?.id ?: "",
                    replyToName = replyTo?.username ?: "",
                    replyToText = replyTo?.body?.take(180) ?: ""
                )
                saved.liked = likedKeys.contains(supabase.likedKey("comment", saved.id))
                commentsByTarget[key] = commentsByTarget[key].orEmpty() + saved
                if (targetType == "post") {
                    val preview = commentPreviews[targetId] ?: CommentPreview()
                    commentPreviews[targetId] = preview.copy(
                        count = preview.count + 1,
                        latest = (listOf(saved) + preview.latest).take(3)
                    )
                }
                val parent = replyTo
                if (parent != null &&
                    parent.userId.isNotBlank() &&
                    parent.userId != userId
                ) {
                    supabase.sendNotification(
                        userId = parent.userId,
                        title = "Ответ на ваш комментарий",
                        body = "@$username ответил: ${text.take(140)}",
                        appId = if (targetType == "app") targetId else "",
                        appName = if (targetType == "app") targetTitle else "",
                        kind = NotificationKinds.COMMENT_REPLY
                    )
                }
            } catch (e: Exception) {
                toast("Не удалось отправить комментарий: ${e.message ?: "нет сети"}")
            } finally {
                commentSending = false
            }
        }
    }

    // ------------------------------------------------------------- отзывы

    fun submitReview(app: StoreApp, stars: Int, text: String) {
        if (isAppOwner(app)) {
            toast("Вы не можете оценивать собственное приложение")
            return
        }
        if (stars <= 0) {
            toast("Поставьте оценку от 1 до 5 звёзд")
            return
        }
        val me = profile
        val author = me?.username?.takeIf { it.isNotBlank() }
        if (author == null) {
            toast("Войдите в аккаунт, чтобы оценить приложение")
            return
        }
        // Один пользователь — одна оценка на приложение.
        if (app.reviews.any { it.author.equals(author, ignoreCase = true) }) {
            toast("Вы уже оценили это приложение")
            return
        }
        val review = Review(
            id = "local-${System.currentTimeMillis()}",
            appId = app.id,
            author = author,
            stars = stars.coerceIn(1, 5),
            text = text.trim(),
            date = todayLabel()
        )
        app.reviews.add(0, review)
        if (isNewYearEventActive()) addNyTokens(3)
        if (!supabase.isConfigured) {
            toast("Отзыв сохранён на телефоне")
            return
        }
        scope.launch {
            try {
                val saved = supabase.postReview(app.id, author, review.stars, review.text)
                app.reviews.removeAll { it.id == review.id }
                app.reviews.add(0, saved)
                toast("Отзыв опубликован")
            } catch (e: Exception) {
                toast("Отзыв сохранён локально: ${e.message}")
            }
        }
    }

    // ------------------------------------------------------------ публикация

    /** Мгновенно отменяет текущую загрузку публикации и сбрасывает флаги. */
    fun cancelPublishing() {
        publishAppJob?.cancel()
        publishAppJob = null
        publishing = false
        publishAppProgress = 0
    }

    fun publishApp(request: PublishRequest) {
        if (publishing) return
        if (!canPublishApps) {
            toast("Публикация доступна в Dev-режиме")
            return
        }
        val me = profile ?: return
        val creator = isOwnerName(me.username)
        val initialStatus =
            if (canModerate) ModerationStatus.APPROVED else ModerationStatus.PENDING
        if (!supabase.isConfigured) {
            val local = request.toLocalApp(
                developerId = userId,
                developerName = me.username.ifBlank { "Разработчик" },
                moderationStatus = initialStatus,
                isCreatorApp = creator
            )
            apps.add(0, local)
            saveCatalogCache()
            myApps = listOf(local) + myApps
            tab = if (request.kind == StoreKind.GAME) AppTab.GAMES else AppTab.APPS
            showPublishApp = false
            toast(
                if (local.pending) "«${local.name}» отправлено на модерацию"
                else "«${local.name}» добавлено локально"
            )
            return
        }
        publishing = true
        publishAppProgress = 0
        // Папка и mime зависят от типа: обои — картинка, виджеты — .kwgt, остальное — APK.
        val uploadFolder = when (request.kind) {
            StoreKind.WALLPAPER -> "wallpapers"
            StoreKind.WIDGET -> "widgets"
            else -> "apk"
        }
        val uploadMime = when (request.kind) {
            StoreKind.WALLPAPER -> "image/*"
            StoreKind.WIDGET -> "application/octet-stream"
            else -> "application/vnd.android.package-archive"
        }
        val job = scope.launch {
            try {
                val apkUrl = if (request.apkUri != null) {
                    supabase.uploadUri(
                        context = context,
                        uri = request.apkUri,
                        fileName = request.apkFileName.ifBlank { "app.apk" },
                        folder = uploadFolder,
                        mime = uploadMime,
                        onProgress = { publishAppProgress = it }
                    )
                } else {
                    request.apkUrl.trim()
                }

                val uploadedScreenshots = ArrayList<String>()
                request.screenshotUrls.forEach { uploadedScreenshots.add(it) }
                request.screenshots.forEachIndexed { index, uri ->
                    try {
                        val bytes = withContext(Dispatchers.IO) {
                            ImageUtils.compressToJpeg(context, uri, maxSize = 1280, quality = 82)
                        }
                        val url = withContext(Dispatchers.IO) {
                            supabase.uploadImageBytes(
                                objectPath = "shots/${userId}_${System.currentTimeMillis()}_$index.jpg",
                                bytes = bytes,
                                mime = "image/jpeg",
                                onProgress = { publishAppProgress = it }
                            )
                        }
                        uploadedScreenshots.add(url)
                    } catch (e: Throwable) {
                        toast("Скриншот ${index + 1} не загружен: ${e.message ?: "нет сети"}")
                    }
                }

                val iconFinal = if (request.iconUri != null) {
                    try {
                        val bytes = withContext(Dispatchers.IO) {
                            ImageUtils.compressToJpeg(context, request.iconUri, maxSize = 512, quality = 88)
                        }
                        withContext(Dispatchers.IO) {
                            supabase.uploadImageBytes(
                                objectPath = "icons/${userId}_${System.currentTimeMillis()}.jpg",
                                bytes = bytes,
                                mime = "image/jpeg",
                                onProgress = { publishAppProgress = it }
                            )
                        }
                    } catch (e: Throwable) {
                        toast("Иконка не загружена: ${e.message ?: "нет сети"}")
                        request.iconUrl.trim()
                    }
                } else {
                    request.iconUrl.trim()
                }

                val created = supabase.createApp(
                    name = request.name,
                    kind = request.kind,
                    category = request.category,
                    version = request.version,
                    description = request.description,
                    iconUrl = iconFinal,
                    apkUrl = apkUrl,
                    discordUrl = "",
                    status = AppStatus.RELEASED,
                    screenshots = uploadedScreenshots,
                    tags = listOfNotNull(
                        request.category.takeIf { it.isNotBlank() },
                        request.kind.label
                    ),
                    sizeMb = request.sizeMb,
                    ageRating = request.ageRating,
                    developerId = userId,
                    developerName = me.username.ifBlank { "Разработчик" },
                    authorId = userId,
                    isCreatorApp = creator,
                    cardColor = request.cardColor,
                    winterTheme = request.winterTheme,
                    official = request.official && creator,
                    isThirdParty = request.isThirdParty,
                    comingSoon = request.comingSoon,
                    moderationStatus = initialStatus
                )
                apps.add(0, created)
                saveCatalogCache()
                myApps = listOf(created) + myApps
                tab = if (request.kind == StoreKind.GAME) AppTab.GAMES else AppTab.APPS
                showPublishApp = false
                if (created.pending) {
                    toast("«${created.name}» отправлено на модерацию")
                    notifyModerators(created)
                } else {
                    toast("«${created.name}» опубликовано")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось опубликовать")
            } finally {
                if (publishAppJob == coroutineContext[Job]) {
                    publishing = false
                    publishAppProgress = 0
                    publishAppJob = null
                }
            }
        }
        publishAppJob = job
    }

    // ------------------------------------------------------- уведомления

    fun refreshNotifications() {
        val me = userId
        if (!supabase.isConfigured || me.isBlank()) return
        scope.launch {
            notificationsLoading = true
            try {
                notifications = supabase.fetchNotifications(me)
            } catch (e: Exception) {
                // Таблица notifications может быть ещё не создана.
            } finally {
                notificationsLoading = false
            }
        }
    }

    fun openNotifications() {
        notificationsOpen = true
        refreshNotifications()
    }

    fun markNotificationRead(note: AppNotification) {
        if (!note.isRead) {
            notifications = notifications.map {
                if (it.id == note.id) it.copy(isRead = true) else it
            }
        }
        if (!supabase.isConfigured) return
        scope.launch {
            try {
                supabase.markNotificationRead(note.id)
            } catch (e: Exception) {
            }
        }
    }

    fun markAllNotificationsRead() {
        notifications = notifications.map { it.copy(isRead = true) }
        if (!supabase.isConfigured) return
        val me = userId
        scope.launch {
            try {
                supabase.markAllNotificationsRead(me)
            } catch (e: Exception) {
            }
        }
    }

    /** Нажатие на уведомление: прочитано + сразу открываем детали приложения. */
    fun openNotification(note: AppNotification) {
        // Заявка в разработчики открывается письмом, а не карточкой приложения:
        // в app_id здесь лежит id заявителя, а не приложения.
        if (note.isDevApplication) {
            openDevLetter(note)
            return
        }
        markNotificationRead(note)
        notificationsOpen = false
        if (note.appId.isBlank()) return
        val existing = apps.firstOrNull { it.id == note.appId }
        if (existing != null) {
            openDetail(existing)
            return
        }
        if (!supabase.isConfigured) {
            toast("Приложение недоступно")
            return
        }
        scope.launch {
            try {
                val found = supabase.fetchApps().firstOrNull { it.id == note.appId }
                if (found == null) {
                    toast("Приложение не найдено")
                } else {
                    if (apps.none { it.id == found.id }) apps.add(0, found)
                    openDetail(found)
                }
            } catch (e: Exception) {
                toast("Не удалось открыть приложение")
            }
        }
    }

    // --------------------------------------------------------- модерация

    fun isMine(app: StoreApp): Boolean =
        (app.authorId.isNotBlank() && app.authorId == userId) ||
            (app.developerId.isNotBlank() && app.developerId == userId) ||
            (isOwner && app.fromCreator)

    fun canEditApp(app: StoreApp): Boolean = (canModerate && isOwner) || isMine(app)

    private fun authorIdOf(app: StoreApp): String =
        app.authorId.ifBlank { app.developerId }

    private suspend fun loadModeratorIds(): Set<String> {
        if (moderatorIds.isNotEmpty()) return moderatorIds
        moderatorIds = try {
            supabase.fetchModeratorIds()
        } catch (e: Exception) {
            emptySet()
        }
        return moderatorIds
    }

    private suspend fun notifyModerators(app: StoreApp) {
        val ids = loadModeratorIds()
        ids.filter { it.isNotBlank() && it != userId }.forEach { id ->
            try {
                supabase.sendNotification(
                    userId = id,
                    title = "Новое приложение ждёт модерации",
                    body = "Это приложение ждёт модерации, пожалуйста проверьте его!",
                    appId = app.id,
                    appName = app.name,
                    kind = "moderation"
                )
            } catch (e: Exception) {
            }
        }
    }

    private fun replaceApp(updated: StoreApp) {
        val index = apps.indexOfFirst { it.id == updated.id }
        if (index >= 0) apps[index] = updated else apps.add(0, updated)
        myApps = myApps.map { if (it.id == updated.id) updated else it }
        if (detailApp?.id == updated.id) detailApp = updated
        if (editingApp?.id == updated.id) editingApp = updated
    }

    fun approveApp(app: StoreApp) {
        if (!canModerate || moderationBusyId != null) return
        if (!supabase.isConfigured) {
            toast("Модерация доступна онлайн")
            return
        }
        moderationBusyId = app.id
        scope.launch {
            try {
                if (!supabase.moderateApp(app.id, ModerationStatus.APPROVED)) {
                    toast("Не удалось одобрить приложение")
                    return@launch
                }
                replaceApp(app.withChanges(moderationStatus = ModerationStatus.APPROVED))
                val author = authorIdOf(app)
                if (author.isNotBlank() && author != OFFICIAL_DEVELOPER_ID) {
                    try {
                        supabase.sendNotification(
                            userId = author,
                            title = "Приложение опубликовано",
                            body = "Ваше приложение прошло модерацию и опубликовалось в сторе!",
                            appId = app.id,
                            appName = app.name,
                            kind = "approved"
                        )
                    } catch (e: Exception) {
                    }
                }
                toast("«${app.name}» опубликовано")
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось одобрить приложение")
            } finally {
                moderationBusyId = null
            }
        }
    }

    fun rejectApp(app: StoreApp, reason: String) {
        if (!canModerate || moderationBusyId != null) return
        if (!supabase.isConfigured) {
            toast("Модерация доступна онлайн")
            return
        }
        val why = reason.trim().ifBlank { "правила магазина нарушены" }
        moderationBusyId = app.id
        scope.launch {
            try {
                if (!supabase.moderateApp(app.id, ModerationStatus.REJECTED)) {
                    toast("Не удалось отклонить приложение")
                    return@launch
                }
                replaceApp(app.withChanges(moderationStatus = ModerationStatus.REJECTED))
                val author = authorIdOf(app)
                if (author.isNotBlank() && author != OFFICIAL_DEVELOPER_ID) {
                    try {
                        supabase.sendNotification(
                            userId = author,
                            title = "Приложение не прошло модерацию",
                            body = "Ваше приложение не прошло модерацию. Причина: $why",
                            appId = app.id,
                            appName = app.name,
                            kind = "rejected"
                        )
                    } catch (e: Exception) {
                    }
                }
                toast("«${app.name}» отклонено")
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось отклонить приложение")
            } finally {
                moderationBusyId = null
            }
        }
    }

    /** Предупреждение автору поста или отзыва — уведомлением в ящик. */
    fun warnAuthor(targetId: String, targetName: String, text: String) {
        if (!canModerate) return
        val reason = text.trim().ifBlank { "Пожалуйста, соблюдайте правила сообщества." }
        val id = targetId.ifBlank { profileForName(targetName)?.id ?: "" }
        if (id.isBlank()) {
            toast("Не удалось найти автора")
            return
        }
        if (!supabase.isConfigured) return
        scope.launch {
            try {
                val ok = supabase.sendNotification(
                    userId = id,
                    title = "Предупреждение от модерации",
                    body = reason,
                    kind = "warning"
                )
                toast(if (ok) "Предупреждение отправлено" else "Не удалось отправить предупреждение")
            } catch (e: Exception) {
                toast("Не удалось отправить предупреждение")
            }
        }
    }

    fun openEditApp(app: StoreApp) {
        if (!canEditApp(app)) {
            toast("Редактировать может только автор")
            return
        }
        editingApp = app
    }

    fun closeEditApp() {
        // Закрытие редактора во время загрузки мгновенно отменяет сохранение.
        if (editingSaving) cancelEditing()
        editingApp = null
    }

    /** Отменяет текущее сохранение редактора и сбрасывает индикаторы загрузки. */
    fun cancelEditing() {
        editingAppJob?.cancel()
        editingAppJob = null
        editingSaving = false
        editingProgress = 0
    }

    /**
     * Удаление публикации из каталога. Доступно автору приложения и
     * аккаунту !Ghastly. Подтверждение спрашивает UI, здесь — сама запись.
     */
    fun deleteApp(app: StoreApp) {
        if (deletingApp) return
        if (!canEditApp(app)) {
            toast("Удалить может только автор")
            return
        }
        if (!supabase.isConfigured) {
            toast("Удаление доступно онлайн")
            return
        }
        deletingApp = true
        scope.launch {
            try {
                val ok = withContext(Dispatchers.IO) { supabase.deleteApp(app.id) }
                if (!ok) {
                    toast("Не удалось удалить приложение")
                    return@launch
                }
                // Убираем из всех локальных списков, чтобы карточка не вернулась
                // после закрытия или перезагрузки каталога.
                apps.removeAll { it.id == app.id }
                myApps = myApps.filterNot { it.id == app.id }
                installedPackages.remove(app.id)
                if (detailApp?.id == app.id) closeDetail()
                if (editingApp?.id == app.id) editingApp = null
                toast("Приложение удалено")
            } catch (e: Exception) {
                toast(e.message?.takeIf { it.isNotBlank() } ?: "Не удалось удалить приложение")
            } finally {
                deletingApp = false
            }
        }
    }

    /** Сохранение своей публикации: новый APK, иконка и остальные поля. */
    fun saveEditedApp(
        app: StoreApp,
        name: String,
        description: String,
        version: String,
        sizeMb: Float,
        iconUrl: String,
        cardColor: CardColor,
        apkUri: Uri?,
        apkFileName: String,
        iconUri: Uri?,
        whatsNew: String,
        kind: StoreKind = app.kind,
        authorBadge: String = app.authorBadge,
        isThirdParty: Boolean = app.isThirdParty,
        winterTheme: WinterTheme = app.winterTheme,
        comingSoon: Boolean = app.comingSoon,
        official: Boolean = app.official
    ) {
        if (editingSaving) return
        if (!canEditApp(app)) {
            toast("Редактировать может только автор")
            return
        }
        val changes = whatsNew.trim()
        val finalOfficial = if (isCreator) official else app.official
        if (apkUri != null && changes.isBlank()) {
            toast("Опишите изменения в блоке «• Что нового»")
            return
        }
        if (!supabase.isConfigured) {
            toast("Редактирование доступно онлайн")
            return
        }
        editingSaving = true
        editingProgress = 0
        val job = scope.launch {
            try {
                val newApkUrl = if (apkUri != null) {
                    supabase.uploadUri(
                        context = context,
                        uri = apkUri,
                        fileName = apkFileName.ifBlank { "update.apk" },
                        folder = "apk",
                        mime = "application/vnd.android.package-archive",
                        onProgress = { editingProgress = it }
                    )
                } else {
                    app.apkUrl
                }
                val newIconUrl = if (iconUri != null) {
                    val bytes = withContext(Dispatchers.IO) {
                        ImageUtils.compressToJpeg(context, iconUri, maxSize = 512, quality = 88)
                    }
                    withContext(Dispatchers.IO) {
                        supabase.uploadImageBytes(
                            objectPath = "icons/${app.id}_${System.currentTimeMillis()}.jpg",
                            bytes = bytes,
                            mime = "image/jpeg",
                            onProgress = { editingProgress = it }
                        )
                    }
                } else {
                    iconUrl.trim()
                }
                val ok = supabase.updateApp(
                    appId = app.id,
                    name = name,
                    description = description,
                    version = version,
                    sizeMb = sizeMb,
                    iconUrl = newIconUrl,
                    apkUrl = newApkUrl,
                    cardColor = cardColor,
                    winterTheme = winterTheme,
                    whatsNew = changes,
                    kind = kind,
                    authorBadge = authorBadge,
                    isThirdParty = isThirdParty,
                    comingSoon = comingSoon,
                    official = finalOfficial
                )
                if (!ok) {
                    toast("Не удалось сохранить изменения")
                    return@launch
                }
                var updated = app.withChanges(
                    name = name,
                    description = description,
                    version = version,
                    sizeMb = sizeMb,
                    iconUrl = newIconUrl,
                    apkUrl = newApkUrl,
                    cardColor = cardColor,
                    winterTheme = winterTheme,
                    whatsNew = changes,
                    kind = kind,
                    authorBadge = authorBadge,
                    isThirdParty = isThirdParty,
                    comingSoon = comingSoon,
                    official = finalOfficial
                )
                saveCatalogCache()
                // Отклонённую публикацию после правок снова отправляем на проверку.
                if (app.rejected && !canModerate) {
                    if (supabase.moderateApp(app.id, ModerationStatus.PENDING)) {
                        updated = updated.withChanges(moderationStatus = ModerationStatus.PENDING)
                    }
                }
                replaceApp(updated)
                editingApp = null
                toast(
                    if (updated.pending) "Изменения отправлены на модерацию"
                    else "Приложение обновлено"
                )
                if (updated.pending) notifyModerators(updated)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось сохранить изменения")
            } finally {
                if (editingAppJob == coroutineContext[Job]) {
                    editingSaving = false
                    editingProgress = 0
                    editingAppJob = null
                }
            }
        }
        editingAppJob = job
    }

    /** Модератору: сохранить APK в Downloads без запуска установки. */
    fun downloadApkToFiles(app: StoreApp) {
        val url = app.apkUrl.trim()
        if (!url.startsWith("http", ignoreCase = true)) {
            toast("У приложения нет ссылки на APK")
            return
        }
        try {
            val safeName = app.name.replace(Regex("[^A-Za-z0-9._-]+"), "_")
                .trim('_')
                .ifBlank { "app" }
            val version = app.version.replace(Regex("[^A-Za-z0-9._-]+"), "_")
            val fileName = "$safeName-$version.apk"
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle("${app.name} — APK")
                .setDescription("Сохраняется в Downloads")
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                .setMimeType("application/vnd.android.package-archive")
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            toast("APK сохраняется в Downloads: $fileName")
        } catch (e: Exception) {
            toast("Не удалось скачать APK: ${e.message ?: "нет доступа"}")
        }
    }

    fun deleteReview(app: StoreApp, review: Review) {
        if (!canModerate && !review.author.equals(profile?.username, ignoreCase = true)) return
        if (!supabase.isConfigured) {
            app.reviews.removeAll { it.id == review.id }
            return
        }
        scope.launch {
            try {
                if (supabase.deleteReview(review.id)) {
                    app.reviews.removeAll { it.id == review.id }
                    toast("Отзыв удалён")
                } else {
                    toast("Не удалось удалить отзыв")
                }
            } catch (e: Exception) {
                toast("Не удалось удалить отзыв: ${e.message ?: "нет сети"}")
            }
        }
    }

    fun deleteNews(item: NewsItem) {
        if (!canModerate) return
        if (!supabase.isConfigured) {
            news.removeAll { it.id == item.id }
            return
        }
        scope.launch {
            try {
                if (supabase.deleteNews(item.id)) {
                    news.removeAll { it.id == item.id }
                    toast("Новость удалена")
                } else {
                    toast("Не удалось удалить новость")
                }
            } catch (e: Exception) {
                toast("Не удалось удалить новость: ${e.message ?: "нет сети"}")
            }
        }
    }

    fun publishNews(
        title: String,
        content: String,
        mediaUrl: String,
        mediaType: String,
        category: String,
        uri: Uri?,
        fileName: String
    ) {
        if (publishing) return
        if (!canPostNews) {
            toast("Новости публикует только владелец")
            return
        }
        if (!supabase.isConfigured) {
            toast("Новости публикуются в Supabase")
            return
        }
        publishing = true
        publishNewsProgress = 0
        scope.launch {
            try {
                val finalUrl = when {
                    uri == null -> mediaUrl.trim()
                    mediaType.equals("video", true) -> supabase.uploadUri(
                        context = context,
                        uri = uri,
                        fileName = fileName.ifBlank { "video.mp4" },
                        folder = "news",
                        mime = MediaTools.mimeOf(context, uri, "video/mp4"),
                        onProgress = { publishNewsProgress = it }
                    )
                    else -> {
                        val bytes = withContext(Dispatchers.IO) {
                            ImageUtils.compressToJpeg(context, uri, maxSize = 1280, quality = 82)
                        }
                        withContext(Dispatchers.IO) {
                            supabase.uploadImageBytes(
                                objectPath = "news/${userId}_${System.currentTimeMillis()}.jpg",
                                bytes = bytes,
                                mime = "image/jpeg",
                                onProgress = { publishNewsProgress = it }
                            )
                        }
                    }
                }
                val item = supabase.createNews(
                    title = title,
                    content = content,
                    mediaUrl = finalUrl,
                    mediaType = mediaType,
                    category = category
                )
                news.add(0, item)
                tab = AppTab.NEWS
                showPublishNews = false
                toast("Новость опубликована")
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось опубликовать новость")
            } finally {
                publishing = false
                publishNewsProgress = 0
            }
        }
    }

    // ----------------------------------------------------------------- посты

    fun openPostComposer(post: Post? = null) {
        val me = profile
        if (me == null || me.username.isBlank()) {
            toast("Сначала заполните профиль")
            tab = AppTab.PROFILE
            return
        }
        editingPost = post
        postComposerOpen = true
    }

    fun savePost(content: String, uri: Uri?, fileName: String, mediaType: String) {
        if (postSaving) return
        val me = profile ?: return
        if (!supabase.isConfigured) {
            toast("Посты публикуются в Supabase")
            return
        }
        val editing = editingPost
        if (editing == null && content.isBlank() && uri == null) {
            toast("Добавьте текст или медиа")
            return
        }
        postSaving = true
        postProgress = 0
        scope.launch {
            try {
                var mediaUrl = editing?.mediaUrl ?: ""
                var type = editing?.mediaType ?: ""
                if (uri != null) {
                    type = if (mediaType.equals("video", true)) "video" else "image"
                    mediaUrl = if (type == "video") {
                        supabase.uploadUri(
                            context = context,
                            uri = uri,
                            fileName = fileName.ifBlank { "video.mp4" },
                            folder = "posts",
                            mime = MediaTools.mimeOf(context, uri, "video/mp4"),
                            onProgress = { postProgress = it }
                        )
                    } else {
                        val bytes = withContext(Dispatchers.IO) {
                            ImageUtils.compressToJpeg(context, uri, maxSize = 1280, quality = 82)
                        }
                        withContext(Dispatchers.IO) {
                            supabase.uploadImageBytes(
                                objectPath = "posts/${userId}_${System.currentTimeMillis()}.jpg",
                                bytes = bytes,
                                mime = "image/jpeg",
                                onProgress = { postProgress = it }
                            )
                        }
                    }
                }
                val saved = if (editing == null) {
                    supabase.createPost(
                        userId = userId,
                        username = me.username,
                        content = content.trim(),
                        mediaUrl = mediaUrl,
                        mediaType = type
                    )
                } else {
                    supabase.updatePost(editing.id, content.trim(), mediaUrl, type)
                }
                if (saved != null) {
                    myPosts = listOf(saved) + myPosts.filter { it.id != saved.id }
                    feed.removeAll { it.id == saved.id }
                    feed.add(0, saved)
                    profilesById[userId] = me
                    if (editing == null && isNewYearEventActive()) {
                        addNyTokens(5)
                    }
                }
                postComposerOpen = false
                editingPost = null
                toast(if (editing == null) "Пост опубликован" else "Пост обновлён")
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось сохранить пост")
            } finally {
                postSaving = false
                postProgress = 0
            }
        }
    }

    fun deletePost(post: Post) {
        if (!supabase.isConfigured) return
        scope.launch {
            try {
                if (supabase.deletePost(post.id)) {
                    myPosts = myPosts.filter { it.id != post.id }
                    feed.removeAll { it.id == post.id }
                    repostKeys = repostKeys - repostKey(RepostKind.POST, post.id)
                    toast("Пост удалён")
                } else {
                    toast("Не удалось удалить пост")
                }
            } catch (e: Exception) {
                toast("Не удалось удалить пост: ${e.message ?: "нет сети"}")
            }
        }
    }

    fun profileById(userId: String): Profile? = profilesById[userId]

    fun profileForPost(post: Post): Profile? =
        profilesById[post.userId]
            ?: authorProfiles[post.username]
            ?: profile?.takeIf { post.userId == userId }

    /** Профиль по нику: свой, из кэша постов или из кэша отзывов. */
    fun profileForName(name: String): Profile? {
        val clean = name.trim()
        if (clean.isBlank()) return null
        val own = profile
        if (own != null && own.username.equals(clean, ignoreCase = true)) return own
        profilesById.values.firstOrNull { it.username.equals(clean, ignoreCase = true) }
            ?.let { return it }
        return authorProfiles.values.firstOrNull { it.username.equals(clean, ignoreCase = true) }
    }

    /** Профиль автора комментария: сначала по id, затем по нику. */
    fun profileForComment(comment: Comment): Profile? =
        profileById(comment.userId) ?: profileForName(comment.username)

    // -------------------------------------------------------------- репосты

    fun isReposted(kind: RepostKind, targetId: String): Boolean =
        repostKeys.contains(repostKey(kind, targetId))

    fun toggleRepost(target: RepostTarget) {
        val key = repostKey(target.kind, target.targetId)
        val already = repostKeys.contains(key)
        if (already) {
            // Повторное нажатие — меню управления репостом, а не новый репост.
            repostTarget = target
            return
        }
        val me = profile
        if (me == null || me.username.isBlank()) {
            toast("Сначала заполните профиль")
            tab = AppTab.PROFILE
            return
        }
        if (!supabase.isConfigured) {
            toast("Репосты сохраняются в Supabase")
            return
        }
        repostKeys = repostKeys + key
        // Оптимистично показываем репост во вкладке профиля сразу,
        // не дожидаясь ответа сети (медленный VPN больше не «теряет» его).
        val optimistic = localRepostItem(target)?.copy(date = "только что")
        if (optimistic != null) {
            myReposts = listOf(optimistic) +
                myReposts.filterNot { it.key == optimistic.key }
        }
        scope.launch {
            val result = try {
                supabase.addRepost(userId, target.kind, target.targetId, target.note)
            } catch (e: Exception) {
                SupabaseClient.RepostSave.FAILED
            }
            when (result) {
                SupabaseClient.RepostSave.SAVED,
                SupabaseClient.RepostSave.ALREADY -> {
                    myReposts = try {
                        supabase.fetchReposts(userId)
                    } catch (e: Exception) {
                        myReposts
                    }
                    toast("Сохранено в профиль")
                }
                // Таблица reposts не принимает вставку (нет insert-политики):
                // репост всё равно сохраняем, только на этом устройстве.
                SupabaseClient.RepostSave.BLOCKED -> {
                    saveLocalRepost(target)
                    toast("Сохранено на устройстве")
                }
                SupabaseClient.RepostSave.FAILED -> {
                    repostKeys = repostKeys - key
                    myReposts = myReposts.filterNot { it.key == key }
                    toast("Не удалось сохранить репост")
                }
            }
        }
    }

    /** Репост, который сервер не принял: держим ключ и карточку локально. */
    private fun saveLocalRepost(target: RepostTarget) {
        val key = repostKey(target.kind, target.targetId)
        LocalPrefs.setLocalReposts(context, LocalPrefs.localReposts(context) + key)
        val item = localRepostItem(target) ?: return
        myReposts = listOf(item) + myReposts.filterNot { it.key == key }
    }

    /** Карточка локального репоста из поста или отзыва, который уже в памяти. */
    private fun localRepostItem(target: RepostTarget): RepostItem? {
        val post = target.post ?: feed.firstOrNull { it.id == target.targetId }
        if (target.kind == RepostKind.POST && post == null) return null
        return RepostItem(
            repostId = "local:${repostKey(target.kind, target.targetId)}",
            kind = target.kind,
            targetId = target.targetId,
            review = target.review,
            post = post,
            note = target.note,
            date = "на устройстве",
            appName = target.appName
        )
    }

    /** Перечитать свои репосты: серверные + локальные, без потери оптимистичных. */
    fun refreshMyReposts() {
        if (!supabase.isConfigured) {
            mergeLocalReposts()
            return
        }
        scope.launch {
            val username = profile?.username.orEmpty()
            try {
                val remote = supabase.fetchReposts(userId, username)
                val merged = (remote + myReposts).distinctBy { it.key }
                myReposts = merged
            } catch (e: Exception) {
                // Оставляем то, что уже есть в памяти.
            }
            mergeLocalReposts()
        }
    }

    /** Добавляет к серверным репостам те, что сохранены только на телефоне. */
    private fun mergeLocalReposts() {
        val local = LocalPrefs.localReposts(context)
        if (local.isEmpty()) return
        val items = local.mapNotNull { key ->
            val separator = key.indexOf(':')
            if (separator <= 0) return@mapNotNull null
            val kind = RepostKind.values()
                .firstOrNull { it.id == key.substring(0, separator) }
                ?: return@mapNotNull null
            localRepostItem(RepostTarget(kind, key.substring(separator + 1)))
        }
        if (items.isEmpty()) return
        val known = myReposts.map { it.key }.toSet()
        myReposts = myReposts + items.filterNot { it.key in known }
    }

    fun removeRepost(target: RepostTarget) {
        val key = repostKey(target.kind, target.targetId)
        // Локальный репост удаляем без сети: сервер о нём не знает.
        val local = LocalPrefs.localReposts(context)
        if (key in local) {
            LocalPrefs.setLocalReposts(context, local - key)
            repostKeys = repostKeys - key
            myReposts = myReposts.filterNot { it.key == key }
            repostTarget = null
            toast("Репост удалён")
            return
        }
        scope.launch {
            try {
                if (supabase.removeRepost(userId, target.kind, target.targetId)) {
                    repostKeys = repostKeys - key
                    myReposts = myReposts.filterNot { it.key == key }
                    repostTarget = null
                    toast("Репост удалён")
                } else {
                    toast("Не удалось удалить репост")
                }
            } catch (e: Exception) {
                toast("Не удалось удалить репост: ${e.message ?: "нет сети"}")
            }
        }
    }

    fun saveRepostNote(target: RepostTarget, note: String) {
        val key = repostKey(target.kind, target.targetId)
        if (key in LocalPrefs.localReposts(context)) {
            myReposts = myReposts.map {
                if (it.key == key) it.copy(note = note.trim()) else it
            }
            repostTarget = null
            toast(if (note.isBlank()) "Подпись убрана" else "Подпись сохранена")
            return
        }
        scope.launch {
            try {
                if (supabase.setRepostNote(userId, target.kind, target.targetId, note.trim())) {
                    myReposts = myReposts.map {
                        if (it.key == repostKey(target.kind, target.targetId)) {
                            it.copy(note = note.trim())
                        } else {
                            it
                        }
                    }
                    repostTarget = null
                    toast(if (note.isBlank()) "Подпись убрана" else "Подпись сохранена")
                } else {
                    toast("Не удалось сохранить подпись")
                }
            } catch (e: Exception) {
                toast("Не удалось сохранить подпись: ${e.message ?: "нет сети"}")
            }
        }
    }

    fun authorProfile(name: String): Profile? = authorProfiles[name]

    // ------------------------------------------------------- личные сообщения

    fun openChatByName(name: String) {
        if (name.isBlank()) return
        if (name.trim().equals(profile?.username, ignoreCase = true)) {
            toast("Это ваш профиль")
            return
        }
        val cached = profileForName(name)
        if (cached != null && cached.id.isNotBlank()) {
            openChat(cached)
            return
        }
        if (!supabase.isConfigured) {
            toast("Чаты работают через Supabase")
            return
        }
        scope.launch {
            try {
                val remote = supabase.fetchProfileByUsername(name.trim())
                if (remote == null) {
                    toast("Профиль «${name.trim()}» не найден")
                } else {
                    profilesById[remote.id] = remote
                    if (remote.username.isNotBlank()) authorProfiles[remote.username] = remote
                    openChat(remote)
                }
            } catch (e: Exception) {
                toast("Не удалось открыть чат: ${e.message}")
            }
        }
    }

    fun openChat(peer: Profile) {
        if (peer.id == userId) {
            toast("Это ваш профиль")
            return
        }
        chatReplyTo = null
        chatPinned = null
        chatSearchOpen = false
        chatUnread.remove(peer.id)
        dialogTarget = peer
        profilesById[peer.id] = peer
        if (peer.username.isNotBlank()) authorProfiles[peer.username] = peer
        messages = emptyList()
        messageError = null
        refreshMessages()
        // Свежий avatar_url из profiles: в чате не должно быть устаревшего
        // фото, даже если локальный кэш был заполнен давно.
        if (supabase.isConfigured && peer.id.isNotBlank()) {
            scope.launch {
                try {
                    val remote = supabase.fetchProfile(peer.id) ?: return@launch
                    profilesById[remote.id] = remote
                    if (remote.username.isNotBlank()) authorProfiles[remote.username] = remote
                    if (dialogTarget?.id == remote.id) dialogTarget = remote
                } catch (e: Exception) {
                    // Остаёмся на локальном кэше.
                }
            }
        }
    }

    fun closeChat() {
        dialogTarget = null
        messages = emptyList()
        messageError = null
        chatReplyTo = null
        chatPinned = null
        chatSearchOpen = false
        chatSearchQuery = ""
        chatFoundPeople.clear()
        chatFoundMessages.clear()
    }

    fun refreshMessages() {
        if (!supabase.isConfigured) return
        messagesLoading = true
        scope.launch {
            try {
                loadMessages()
                messageError = null
            } catch (e: Exception) {
                messageError = e.message ?: "Не удалось загрузить сообщения"
            } finally {
                messagesLoading = false
            }
        }
    }

    /** Тихое обновление для автоопроса в открытом диалоге. */
    suspend fun loadMessages() {
        val peer = dialogTarget ?: return
        if (!supabase.isConfigured) return
        val fetched = supabase.fetchMessages(userId, peer.id)
        // Открытый диалог: входящие от собеседника сразу считаются
        // прочитанными — локально (две галочки) и в Supabase (is_read).
        val unreadIncoming = fetched.filter {
            it.senderId == peer.id && !it.isRead
        }
        messages = if (unreadIncoming.isEmpty()) {
            fetched
        } else {
            fetched.map {
                if (it.senderId == peer.id) it.copy(isRead = true) else it
            }
        }
        if (unreadIncoming.isNotEmpty()) {
            val ids = unreadIncoming.map { it.id }
            scope.launch {
                runCatching { supabase.markMessagesRead(ids) }
            }
        }
        // Открытый диалог считается прочитанным: запоминаем метку.
        val newest = messages.lastOrNull { it.senderId == peer.id }?.createdAt.orEmpty()
        if (newest.isNotBlank()) {
            LocalPrefs.setChatReadMarker(context, peer.id, newest)
        }
        chatUnread.remove(peer.id)
    }

    fun sendMessage(text: String) {
        val peer = dialogTarget ?: return
        val me = profile ?: return
        val body = text.trim()
        if (body.isBlank() || messagesSending) return
        if (chatIsLocked()) {
            toast("Дождитесь ответа собеседника")
            return
        }
        messagesSending = true
        val quote = chatReplyTo?.body?.take(80)
        chatReplyTo = null
        val local = DirectMessage(
            id = "local-${System.currentTimeMillis()}",
            senderId = me.id,
            senderName = me.username,
            recipientId = peer.id,
            recipientName = peer.username,
            body = body,
            createdAt = "",
            date = "только что",
            isRead = false
        )
        messages = messages + local
        if (!supabase.isConfigured) {
            messagesSending = false
            return
        }
        scope.launch {
            try {
                val saved = supabase.sendMessage(me, peer, body)
                messages = messages.map { if (it.id == local.id) saved else it }
                if (!quote.isNullOrBlank() && !saved.id.startsWith("local-")) {
                    chatReplyQuotes[saved.id] = quote
                } else if (!quote.isNullOrBlank()) {
                    chatReplyQuotes[local.id] = quote
                }
                refreshDialogs()
            } catch (e: Exception) {
                messages = messages.filterNot { it.id == local.id }
                toast("Сообщение не отправлено: ${e.message}")
            } finally {
                messagesSending = false
            }
        }
    }

    /** Фото в текущий диалог: сжатие 1280 px, 2 попытки загрузки. */
    fun sendImage(uri: Uri) {
        val peer = dialogTarget ?: return
        val me = profile ?: return
        if (messageUploading) return
        if (chatIsLocked()) {
            toast("Дождитесь ответа собеседника")
            return
        }
        if (!supabase.isConfigured) {
            toast("Чаты работают через Supabase")
            return
        }
        messageUploading = true
        messageUploadProgress = 0
        scope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) {
                    ImageUtils.compressToJpeg(context, uri, maxSize = 1280, quality = 82)
                }
                val objectPath = "chat/${me.id}_${System.currentTimeMillis()}.jpg"
                val url = withContext(Dispatchers.IO) {
                    supabase.uploadImageBytes(
                        objectPath = objectPath,
                        bytes = bytes,
                        mime = "image/jpeg",
                        onProgress = { messageUploadProgress = it }
                    )
                }
                val saved = supabase.sendMessage(me, peer, text = "", mediaUrl = url)
                messages = messages + saved
                refreshDialogs()
            } catch (e: Exception) {
                toast("Фото не отправлено: ${e.message ?: "нет сети"}")
            } finally {
                messageUploading = false
                messageUploadProgress = 0
            }
        }
    }

    fun openDialogs() {
        authorTarget = null
        detailApp = null
        tab = AppTab.CHATS
        refreshDialogs()
    }

    fun refreshDialogs() {
        if (!supabase.isConfigured) return
        dialogsLoading = true
        scope.launch {
            try {
                loadDialogs()
            } catch (e: Exception) {
                // таблица может быть ещё не создана
            } finally {
                dialogsLoading = false
            }
        }
    }

    private suspend fun loadDialogs() {
        val me = userId
        val all = supabase.fetchAllMyMessages(me)
        val byPeer = LinkedHashMap<String, DirectMessage>()
        all.forEach { message ->
            val peerId = if (message.senderId == me) message.recipientId else message.senderId
            if (peerId.isBlank() || peerId == me) return@forEach
            if (!byPeer.containsKey(peerId)) byPeer[peerId] = message
        }
        val peerIds = byPeer.keys.filter { it.isNotBlank() }
        if (peerIds.isNotEmpty()) {
            // Подтягиваем профили диалогов всегда, а не только «недостающие»:
            // так avatar_url у собеседников обновляется после смены фото.
            val remote = try {
                supabase.fetchProfilesByIds(peerIds)
            } catch (e: Exception) {
                emptyMap()
            }
            remote.forEach { (id, loaded) ->
                profilesById[id] = loaded
                if (loaded.username.isNotBlank()) authorProfiles[loaded.username] = loaded
            }
        }
        // Непрочитанные: входящие новее последней прочитанной метки.
        chatUnread.clear()
        byPeer.forEach { (peerId, _) ->
            if (dialogTarget?.id == peerId) return@forEach
            val marker = LocalPrefs.chatReadMarker(context, peerId)
            val count = all.count { incoming ->
                incoming.senderId == peerId &&
                    incoming.createdAt.isNotBlank() &&
                    incoming.createdAt > marker
            }
            if (count > 0) chatUnread[peerId] = count
        }
        dialogs = byPeer.map { (peerId, message) ->
            val peer = profilesById[peerId]
            val peerName = peer?.username?.takeIf { it.isNotBlank() }
                ?: if (message.senderId == peerId) message.senderName else message.recipientName
            DialogSummary(
                peerId = peerId,
                peerName = peerName.ifBlank { "Пользователь" },
                lastText = message.body,
                lastDate = message.date,
                lastCreatedAt = message.createdAt,
                outbound = message.senderId == me,
                lastIsRead = message.isRead
            )
        }
    }

    fun dialogProfile(dialog: DialogSummary): Profile? =
        profileById(dialog.peerId) ?: profileForName(dialog.peerName)

    // ------------------------------------- мессенджер: ответы, закреп, реакции

    /** Сообщение, на которое сейчас отвечаем (цитата над полем ввода). */
    var chatReplyTo by mutableStateOf<DirectMessage?>(null)
    /** Закреплённое сообщение в шапке диалога. */
    var chatPinned by mutableStateOf<DirectMessage?>(null)
    /** Локальные реакции: id сообщения → id векторной реакции. */
    val chatReactions = mutableStateMapOf<String, String>()
    /** Цитаты ответов: id отправленного сообщения → текст, на который отвечали. */
    val chatReplyQuotes = mutableStateMapOf<String, String>()

    /** Непрочитанные по peerId: пересчитываются при загрузке списка чатов. */
    val chatUnread = mutableStateMapOf<String, Int>()

    var chatSearchOpen by mutableStateOf(false)
    var chatSearchQuery by mutableStateOf("")
    var chatSearchBusy by mutableStateOf(false)
    val chatFoundPeople = mutableStateListOf<Profile>()
    val chatFoundMessages = mutableStateListOf<DirectMessage>()

    /**
     * Запрос на переписку: если собеседник ещё не ответил, отправлять можно
     * только одно приветственное сообщение — дальше плашка ожидания ответа.
     */
    fun chatIsLocked(): Boolean {
        val peer = dialogTarget ?: return false
        // Собеседник ответил — переписка полностью открыта.
        if (messages.any { it.senderId == peer.id }) return false
        // До ответа разрешено ровно одно приветственное сообщение.
        return messages.count { it.senderId == userId } >= 1
    }

    fun replyTo(message: DirectMessage?) {
        chatReplyTo = message
    }

    /** Копирование текста сообщения в буфер обмена. */
    fun copyChatText(text: String) {
        if (text.isBlank()) return
        try {
            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE)
                as? android.content.ClipboardManager
            manager?.setPrimaryClip(
                android.content.ClipData.newPlainText("Сообщение", text)
            )
            toast("Скопировано")
        } catch (e: Exception) {
            toast("Не удалось скопировать")
        }
    }

    fun pinChatMessage(message: DirectMessage?) {
        chatPinned = message
    }

    fun setChatReaction(message: DirectMessage, reactionId: String) {
        if (chatReactions[message.id] == reactionId) {
            chatReactions.remove(message.id)
        } else {
            chatReactions[message.id] = reactionId
        }
    }

    fun deleteChatMessage(message: DirectMessage) {
        messages = messages.filterNot { it.id == message.id }
        chatReactions.remove(message.id)
        chatReplyQuotes.remove(message.id)
        if (chatPinned?.id == message.id) chatPinned = null
        if (message.id.startsWith("local-")) return
        scope.launch {
            try {
                supabase.deleteMessage(message.id)
            } catch (e: Exception) {
                toast("Не удалось удалить: ${e.message ?: "нет сети"}")
            }
        }
    }

    fun openChatSearch() {
        chatSearchOpen = true
        chatSearchQuery = ""
        chatFoundPeople.clear()
        chatFoundMessages.clear()
    }

    fun closeChatSearch() {
        chatSearchOpen = false
        chatSearchQuery = ""
        chatFoundPeople.clear()
        chatFoundMessages.clear()
    }

    /** Поиск сразу по людям (@username) и по словам в сообщениях. */
    fun searchChats(raw: String) {
        chatSearchQuery = raw
        chatFoundPeople.clear()
        chatFoundMessages.clear()
        val query = raw.trim().removePrefix("@")
        if (query.length < 2) return
        chatSearchBusy = true
        scope.launch {
            try {
                val local = (authorProfiles.values + profilesById.values)
                    .distinctBy { it.id }
                    .filter { it.id != userId && it.username.contains(query, ignoreCase = true) }
                    .take(6)
                chatFoundPeople.addAll(local)
                if (!supabase.isConfigured) return@launch
                val people = runCatching { supabase.searchProfiles(query) }.getOrDefault(emptyList())
                val found = runCatching { supabase.searchMessages(userId, query) }
                    .getOrDefault(emptyList())
                people.forEach { loaded ->
                    profilesById[loaded.id] = loaded
                    if (loaded.username.isNotBlank()) authorProfiles[loaded.username] = loaded
                }
                chatFoundPeople.clear()
                chatFoundPeople.addAll((local + people).distinctBy { it.id }.take(12))
                chatFoundMessages.addAll(found.take(30))
            } finally {
                chatSearchBusy = false
            }
        }
    }

    // --------------------------------------------------------------- друзья

    fun refreshFriends() {
        if (!supabase.isConfigured || userId.isBlank()) return
        scope.launch {
            try {
                friendIds = supabase.fetchFriendIds(userId)
            } catch (e: Exception) {
                // таблица friendships может быть ещё не создана — молча живём дальше
            }
        }
    }

    fun isFriend(id: String): Boolean = id.isNotBlank() && friendIds.contains(id)

    fun addFriend(peer: Profile) {
        if (peer.id.isBlank() || peer.id == userId) return
        if (friendBusyId != null) return
        friendBusyId = peer.id
        scope.launch {
            try {
                supabase.addFriend(userId, peer.id)
                friendIds = friendIds + peer.id
                toast("${peer.displayName} теперь в друзьях")
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось добавить в друзья")
            } finally {
                friendBusyId = null
            }
        }
    }

    fun removeFriend(peer: Profile) {
        if (peer.id.isBlank() || friendBusyId != null) return
        friendBusyId = peer.id
        scope.launch {
            try {
                supabase.removeFriend(userId, peer.id)
                friendIds = friendIds - peer.id
                toast("${peer.displayName} удалён(а) из друзей")
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось удалить из друзей")
            } finally {
                friendBusyId = null
            }
        }
    }

    /** Клик по нику или аватарке: чужой профиль — шторка, свой — вкладка профиля. */
    fun openUserProfile(name: String, id: String = "") {
        val clean = name.trim()
        if (clean.isBlank()) return
        val mineId = id.isNotBlank() && id == userId
        val mineName = clean.equals(profile?.username?.trim(), ignoreCase = true)
        if (mineId || mineName) {
            authorTarget = null
            detailApp = null
            tab = AppTab.PROFILE
            return
        }
        if (id.isNotBlank()) {
            profilesById[id]?.let { authorProfiles[it.username] = it }
        }
        authorTarget = clean
        socialStatsId = ""
    }

    fun closeMiniProfile() {
        authorTarget = null
    }

    fun openFullProfile(peer: Profile) {
        authorTarget = null
        publicProfileTarget = peer
        profilesById[peer.id] = peer
        if (peer.username.isNotBlank()) authorProfiles[peer.username] = peer
        loadSocial(peer.id)
    }

    fun closePublicProfile() {
        publicProfileTarget = null
    }

    /** Перечитывает чужой профиль из Supabase — свежие avatar_url и бейджи. */
    fun refreshPublicProfileNow(target: Profile) {
        if (!supabase.isConfigured || target.id.isBlank()) return
        scope.launch {
            try {
                val remote = supabase.fetchProfile(target.id) ?: return@launch
                profilesById[remote.id] = remote
                if (remote.username.isNotBlank()) authorProfiles[remote.username] = remote
                if (publicProfileTarget?.id == remote.id) publicProfileTarget = remote
            } catch (e: Exception) {
                // Некритично: показываем то, что уже есть в кэше.
            }
        }
    }

    /**
     * Быстрая выдача/снятие бейджа на чужом профиле. Доступно только
     * аккаунту !Ghastly (проверка без учёта регистра). Изменение сразу
     * видно в UI, затем сохраняется в profiles.badges / selected_badges.
     */
    fun toggleProfileBadge(target: Profile, badge: BadgeKind) {
        if (!isOwnerName(profile?.username.orEmpty())) {
            toast("Управление бейджами доступно только $OWNER_USERNAME")
            return
        }
        if (badge == BadgeKind.DEVELOPER) {
            toast("Бейдж Developer выдаётся только через одобрение заявки")
            return
        }
        if (!supabase.isConfigured) {
            toast("Для выдачи бейджей нужен Supabase")
            return
        }
        val had = target.badges.contains(badge)
        val badges = if (had) target.badges - badge else target.badges + badge
        // selected_badges — до трёх бейджей рядом с ником.
        val selected = if (had) {
            target.selectedBadges.filter { it != badge }
        } else {
            (target.selectedBadges + badge).distinct()
        }
        val updated = target.copy(badges = badges, selectedBadges = selected)

        fun publish(value: Profile) {
            profilesById[value.id] = value
            if (value.username.isNotBlank()) authorProfiles[value.username] = value
            if (publicProfileTarget?.id == value.id) publicProfileTarget = value
        }

        publish(updated)
        scope.launch {
            try {
                val saved = withContext(Dispatchers.IO) {
                    supabase.updateBadges(updated.id, badges, selected)
                }
                if (!saved) throw IOException("сервер отклонил запрос")
                toast(
                    if (had) "Бейдж «${badge.label}» снят"
                    else "Бейдж «${badge.label}» выдан"
                )
            } catch (e: Exception) {
                // Откатываем оптимистичное изменение, чтобы UI не врал.
                publish(target)
                toast("Не удалось изменить бейджи: ${e.message ?: "ошибка сети"}")
            }
        }
    }

    // -------------------------------------------------------------- подписки

    fun refreshMySocial() {
        if (!supabase.isConfigured || userId.isBlank()) return
        scope.launch {
            try {
                mySocialStats = supabase.fetchSocialStats(userId, userId)
            } catch (e: Exception) {
                // таблица follows может быть ещё не создана
            }
        }
    }

    /** Загружает счётчики и состояние подписки для мини-карточки/профиля. */
    fun loadSocial(peerId: String) {
        if (peerId.isBlank() || !supabase.isConfigured) return
        socialStatsId = peerId
        scope.launch {
            try {
                socialStats = supabase.fetchSocialStats(userId, peerId)
            } catch (e: Exception) {
                socialStats = SocialStats()
            }
        }
    }

    /** Подписка/отписка. Взаимная подписка автоматически делает друзьями. */
    fun toggleFollow(peer: Profile) {
        if (peer.id.isBlank() || peer.id == userId || socialBusy) return
        val wasFollowing = socialStats.iFollow
        socialBusy = true
        scope.launch {
            try {
                if (wasFollowing) {
                    supabase.unfollow(userId, peer.id)
                } else {
                    supabase.follow(userId, peer.id)
                }
                socialStats = supabase.fetchSocialStats(userId, peer.id)
                mySocialStats = supabase.fetchSocialStats(userId, userId)
                toast(
                    if (wasFollowing) "Вы отписались от ${peer.displayName}"
                    else "Вы подписались на ${peer.displayName}"
                )
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось изменить подписку")
            } finally {
                socialBusy = false
            }
        }
    }

    // ------------------------------------------------------------ каталог

    fun appsFor(kind: StoreKind): List<StoreApp> =
        apps.filter { it.kind == kind && it.id != OFFICIAL_APP_ID }
            .filter { app ->
                // Одобренное видят все; на проверке — модераторы и сам автор.
                app.moderationStatus == ModerationStatus.APPROVED ||
                    canModerate ||
                    isMine(app)
            }
            .filter {
                search.isBlank() ||
                    it.name.contains(search, ignoreCase = true) ||
                    it.displayDeveloper.contains(search, ignoreCase = true) ||
                    it.tags.any { tag -> tag.contains(search, ignoreCase = true) }
            }

    /** Приложения и игры, опубликованные с профиля !Ghastly. */
    fun creatorApps(kind: StoreKind): List<StoreApp> =
        apps.filter {
            it.kind == kind &&
                it.id != OFFICIAL_APP_ID &&
                it.fromCreator &&
                (it.moderationStatus == ModerationStatus.APPROVED || canModerate || isMine(it))
        }

    fun regularAppsFor(kind: StoreKind): List<StoreApp> =
        appsFor(kind).filterNot { it.fromCreator }

    fun officialApp(): StoreApp? = apps.firstOrNull { it.id == OFFICIAL_APP_ID }

    fun openDetail(app: StoreApp) {
        detailApp = app
    }

    fun closeDetail() {
        detailApp = null
    }

    /** Переключение нижней вкладки со сбросом прокрутки наверх. */
    fun selectTab(next: AppTab) {
        tab = next
        detailApp = null
        tabScrollReset++
    }

    // ------------------------------------------------------------ OTA

    /** Проверяет последнюю версию в Supabase (app_updates). */
    fun checkForAppUpdate(silent: Boolean = false) {
        if (updateChecking) return
        if (!supabase.isConfigured) {
            if (!silent) {
                updateError = "Supabase не настроен"
                toast("Проверка обновлений недоступна без сети")
            }
            return
        }
        updateChecking = true
        if (!silent) updateError = null
        scope.launch {
            try {
                val latest = supabase.fetchLatestAppUpdate()
                latestUpdate = latest
                updateAvailable = latest != null && latest.versionCode > BuildConfig.VERSION_CODE
                updateError = null
                if (!silent) {
                    val label = latest?.versionName?.takeIf { it.isNotBlank() }
                        ?: latest?.versionCode?.toString().orEmpty()
                    toast(
                        when {
                            latest == null -> "Записей об обновлениях пока нет"
                            updateAvailable -> "Доступно обновление $label"
                            else -> "У вас последняя версия"
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateError = e.message?.takeIf { it.isNotBlank() }
                    ?: "Не удалось проверить обновления"
                if (!silent) toast(updateError ?: "Не удалось проверить обновления")
            } finally {
                updateChecking = false
            }
        }
    }

    /** Скачивает APK новой версии и открывает системный установщик. */
    fun downloadAndInstallUpdate() {
        val info = latestUpdate ?: run {
            toast("Сначала проверьте обновления")
            return
        }
        if (updateInstalling) return
        if (info.apkUrl.isBlank()) {
            updateError = "В app_updates не указан apk_url"
            toast(updateError ?: "")
            return
        }
        updateInstalling = true
        updateDownloadProgress = 0
        updateError = null
        val versionLabel = info.versionName.ifBlank { info.versionCode.toString() }
        val fileName = ApkInstaller.fileNameFor("GhastlyStore", versionLabel)
        ApkInstaller.launchDownload(
            context = context,
            url = info.apkUrl,
            fileName = fileName,
            appId = "app_update",
            onProgress = { fraction ->
                updateDownloadProgress = (fraction * 100f).toInt().coerceIn(0, 100)
            },
            onSuccess = { file ->
                updateInstalling = false
                updateDownloadProgress = 100
                pendingUpdateFile = file
                if (ApkInstaller.canInstall(context)) {
                    if (!ApkInstaller.install(context, file)) {
                        toast("Не удалось открыть установщик")
                    }
                } else {
                    // Разрешение на установку запрашивает MainActivity по pendingUpdateFile.
                    toast("Разрешите установку из GhastlyStore")
                }
            },
            onError = { error ->
                updateInstalling = false
                updateDownloadProgress = 0
                if (error !is CancellationException) {
                    val message = error.message?.takeIf { it.isNotBlank() }
                        ?: "Не удалось скачать обновление"
                    updateError = message
                    toast(message)
                }
            }
        )
    }

    /** Повторная попытка установки после выдачи разрешения на установку. */
    fun installPendingUpdate() {
        val file = pendingUpdateFile ?: return
        if (!ApkInstaller.canInstall(context)) {
            toast("Разрешение на установку не выдано")
            return
        }
        if (ApkInstaller.install(context, file)) {
            pendingUpdateFile = null
        } else {
            toast("Не удалось открыть установщик")
        }
    }

    /** !Ghastly: загружает APK в Storage и пишет новую версию в app_updates. */
    fun publishOtaUpdate(
        uri: Uri,
        fileName: String,
        versionCode: Int,
        versionName: String,
        whatsNew: String = ""
    ) {
        if (updateUploading) return
        if (!isCreator) {
            toast("Выкладывать обновления может только !Ghastly")
            return
        }
        if (!supabase.isConfigured) {
            updateError = "Supabase не настроен"
            toast(updateError ?: "")
            return
        }
        if (versionCode <= 0 || versionName.isBlank()) {
            toast("Укажите версию и version code")
            return
        }
        updateUploading = true
        updateUploadProgress = 0
        updateError = null
        scope.launch {
            try {
                val apkUrl = supabase.uploadUri(
                    context = context,
                    uri = uri,
                    fileName = fileName.ifBlank { "GhastlyStore-$versionName.apk" },
                    folder = "updates",
                    mime = "application/vnd.android.package-archive",
                    onProgress = { updateUploadProgress = it }
                )
                val saved = supabase.publishAppUpdate(
                    versionCode = versionCode,
                    versionName = versionName.trim(),
                    apkUrl = apkUrl,
                    whatsNew = whatsNew.trim()
                )
                updateUploadProgress = 100
                latestUpdate = saved
                updateAvailable = saved.versionCode > BuildConfig.VERSION_CODE
                toast("Обновление ${saved.versionName.ifBlank { versionCode.toString() }} выложено")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = e.message?.takeIf { it.isNotBlank() }
                    ?: "Не удалось выложить обновление"
                updateError = message
                toast(message)
            } finally {
                updateUploading = false
            }
        }
    }

    // ------------------------------------------------------------ скачивание

    fun requestDownload(app: StoreApp) {
        if (app.comingSoon) {
            toast("В разработке (скачивание пока недоступно)")
            return
        }
        if (app.inDevelopment) {
            toast("Приложение ещё в разработке")
            return
        }
        if (downloadingId != null) {
            toast("Дождитесь завершения текущей загрузки")
            return
        }
        if (app.apkUrl.isBlank()) {
            toast("Ссылка на APK не указана")
            return
        }
        pendingDownload = app
    }
}
