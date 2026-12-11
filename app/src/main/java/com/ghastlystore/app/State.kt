package com.ghastlystore.app

import android.content.Context
import android.net.Uri
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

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
    val screenshotUrls: List<String> = emptyList()
) {
    fun toLocalApp(developerId: String, developerName: String): StoreApp = StoreApp(
        id = "local-${System.currentTimeMillis()}",
        name = name,
        kind = kind,
        version = version.ifBlank { "1.0.0" },
        description = description,
        iconUrl = iconUrl,
        apkUrl = apkUrl,
        discordUrl = "",
        status = AppStatus.RELEASED,
        screenshots = screenshotUrls,
        tags = listOf(category).filter { it.isNotBlank() },
        sizeMb = sizeMb,
        ageRating = ageRating,
        downloads = 0,
        developerId = developerId,
        developerName = developerName
    )
}

/** Вкладки внутри профиля. */
enum class ProfileTab(val label: String) {
    POSTS("Посты"),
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

/** Раздел настроек профиля. */
enum class SettingsSection(val label: String) {
    PROFILE("Профиль"),
    INTERFACE("Интерфейс"),
    AVATAR("Аватарка"),
    PROMO("Промокоды"),
    BADGES("Бейджи")
}

/** Всё состояние приложения: данные, вкладки, диалоги и сетевые операции. */
class StoreState(
    val context: Context,
    val supabase: SupabaseClient,
    val scope: CoroutineScope,
    val snackbar: SnackbarHostState,
    val deviceId: String
) {
    val apps = mutableStateListOf<StoreApp>()
    val news = mutableStateListOf<NewsItem>()
    val feed = mutableStateListOf<Post>()
    val authorProfiles = mutableStateMapOf<String, Profile>()
    val profilesById = mutableStateMapOf<String, Profile>()

    var tab by mutableStateOf(AppTab.APPS)
    var devMode by mutableStateOf(LocalPrefs.devUnlocked(context))
    var logoTaps by mutableIntStateOf(0)
    var devHint by mutableStateOf<String?>(null)

    // Тема
    var theme by mutableStateOf(LocalPrefs.theme(context))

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

    // Профиль
    var profile by mutableStateOf<Profile?>(null)
    var profileSaving by mutableStateOf(false)
    var avatarUploading by mutableStateOf(false)
    var avatarProgress by mutableIntStateOf(0)
    var profileTab by mutableStateOf(ProfileTab.POSTS)
    var myPosts by mutableStateOf<List<Post>>(emptyList())
    var myReposts by mutableStateOf<List<RepostItem>>(emptyList())
    var myApps by mutableStateOf<List<StoreApp>>(emptyList())
    var repostKeys by mutableStateOf<Set<String>>(emptySet())
    var openedBadge by mutableStateOf<BadgeKind?>(null)
    var settingsOpen by mutableStateOf(false)
    var settingsSection by mutableStateOf(SettingsSection.PROFILE)
    var promoInput by mutableStateOf("")

    // Диалоги и листы
    var showPin by mutableStateOf(false)
    var showPublishApp by mutableStateOf(false)
    var showPublishNews by mutableStateOf(false)
    var showOwnerBadge by mutableStateOf(false)
    var postComposerOpen by mutableStateOf(false)
    var editingPost by mutableStateOf<Post?>(null)
    var postSaving by mutableStateOf(false)
    var postProgress by mutableIntStateOf(0)
    var authorTarget by mutableStateOf<String?>(null)
    var repostTarget by mutableStateOf<RepostTarget?>(null)

    // Скачивание
    var pendingDownload by mutableStateOf<StoreApp?>(null)
    var downloadingId by mutableStateOf<String?>(null)
    var downloadProgress by mutableIntStateOf(0)

    // Публикация
    var publishing by mutableStateOf(false)
    var publishAppProgress by mutableIntStateOf(0)
    var publishNewsProgress by mutableIntStateOf(0)

    var lastError by mutableStateOf<String?>(null)

    val isOwner: Boolean get() = profile?.isOwner == true
    val canPostNews: Boolean get() = devMode || isOwner
    val canPublishApps: Boolean get() = devMode
    val ghostFrameEnabled: Boolean
        get() = profile?.ghostFrame == true &&
            profile?.badges?.contains(BadgeKind.CREATOR) == true &&
            isOwner

    fun toast(message: String) {
        scope.launch { snackbar.showSnackbar(message) }
    }

    fun bootstrap() {
        profile = LocalPrefs.loadProfile(context, deviceId)
            ?: Profile(deviceId, "", "", "", AvatarShapeKind.COOKIE)
        profile?.let { profilesById[it.id] = it }
        if (!supabase.isConfigured) return
        scope.launch { loadMyProfile() }
        refreshCatalog()
        refreshNews()
        refreshFeed()
    }

    // ------------------------------------------------------------- загрузка

    fun refreshCatalog() {
        if (!supabase.isConfigured) {
            catalogLoading = false
            return
        }
        catalogLoading = true
        scope.launch {
            try {
                val remote = supabase.fetchApps()
                val reviews = try {
                    supabase.fetchAllReviews()
                } catch (e: Exception) {
                    emptyList()
                }
                val grouped = reviews.groupBy { it.appId }

                val officialRemote = remote.firstOrNull { it.id == OFFICIAL_APP_ID }
                val official = officialCard(officialRemote)
                official.reviews.clear()
                official.reviews.addAll(grouped[OFFICIAL_APP_ID] ?: emptyList())

                val others = remote
                    .filter { it.id != OFFICIAL_APP_ID }
                    .filter { it.developerId.isNotBlank() }
                    .sortedByDescending { it.createdAt }
                others.forEach { app ->
                    app.reviews.clear()
                    app.reviews.addAll(grouped[app.id] ?: emptyList())
                }

                apps.clear()
                apps.add(official)
                apps.addAll(others)
                lastError = null
                refreshAuthorProfiles(reviews)
            } catch (e: Exception) {
                lastError = e.message ?: "Не удалось загрузить каталог"
                toast(lastError ?: "Не удалось загрузить каталог")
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
            official = true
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
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось загрузить новости")
            } finally {
                newsLoading = false
            }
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
                feed.clear()
                feed.addAll(remote)
                val ids = remote.map { it.userId }.filter { it.isNotBlank() }.distinct()
                if (ids.isNotEmpty()) {
                    val profiles = supabase.fetchProfilesByIds(ids)
                    profiles.forEach { (id, profile) -> profilesById[id] = profile }
                }
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось загрузить ленту")
            } finally {
                feedLoading = false
            }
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
        try {
            val remote = supabase.fetchProfile(deviceId)
            if (remote != null) {
                val merged = mergeLocalExtras(remote)
                profile = merged
                LocalPrefs.saveProfile(context, merged)
                profilesById[merged.id] = merged
            }
            repostKeys = supabase.fetchRepostKeys(deviceId)
            myReposts = supabase.fetchReposts(deviceId)
            myPosts = supabase.fetchPostsByUser(deviceId)
            refreshMyApps()
        } catch (e: Exception) {
            // работаем с локальным кэшем
        }
    }

    /** Объединяет серверный профиль с локально разблокированными бейджами и настройками. */
    private fun mergeLocalExtras(remote: Profile): Profile {
        val local = profile ?: remote
        val badges = (remote.badges + local.badges + LocalPrefs.unlockedBadges(context))
            .filter { it != BadgeKind.CREATOR || remote.username == OWNER_USERNAME || local.username == OWNER_USERNAME }
            .toSet()
        val selected = (if (remote.selectedBadges.isNotEmpty()) remote.selectedBadges else local.selectedBadges)
            .filter { badges.contains(it) }
            .distinct()
            .take(3)
        return remote.copy(
            spinShape = local.spinShape,
            ghostFrame = local.ghostFrame,
            banner = if (local.banner != BannerStyle.PLAIN) local.banner else remote.banner,
            bannerColor = if (local.bannerColor != 0L) local.bannerColor else remote.bannerColor,
            badges = badges,
            selectedBadges = selected
        )
    }

    fun refreshMyApps() {
        if (!supabase.isConfigured) return
        scope.launch {
            try {
                myApps = supabase.fetchAppsByDeveloper(deviceId)
            } catch (e: Exception) {
                // оставляем прошлый список
            }
        }
    }

    // -------------------------------------------------------------- профиль

    fun saveProfile(username: String, bio: String, shape: AvatarShapeKind) {
        val current = profile ?: Profile(deviceId, "", "", "", AvatarShapeKind.COOKIE)
        val wasOwner = current.isOwner
        val nowOwner = isOwnerName(username)
        var badges = current.badges
        if (nowOwner) badges = badges + BadgeKind.CREATOR
        if (wasOwner && !nowOwner) {
            badges = badges - BadgeKind.CREATOR
        }
        val updated = current.copy(
            id = deviceId,
            username = username.trim(),
            bio = bio.trim(),
            shape = shape,
            ghostFrame = if (nowOwner) current.ghostFrame else false,
            badges = badges,
            selectedBadges = current.selectedBadges.filter { badges.contains(it) }
        )
        persistProfile(updated, "Профиль сохранён")
    }

    /** Сохраняет профиль локально и в облаке (если настроено). */
    fun persistProfile(updated: Profile, successMessage: String? = null) {
        profile = updated
        LocalPrefs.saveProfile(context, updated)
        profilesById[updated.id] = updated
        if (!supabase.isConfigured) {
            successMessage?.let { toast(it) }
            return
        }
        profileSaving = true
        scope.launch {
            try {
                val saved = supabase.upsertProfile(updated)
                val merged = saved.copy(
                    badges = updated.badges,
                    selectedBadges = updated.selectedBadges,
                    spinShape = updated.spinShape,
                    ghostFrame = updated.ghostFrame,
                    banner = updated.banner,
                    bannerColor = updated.bannerColor
                )
                profile = merged
                LocalPrefs.saveProfile(context, merged)
                profilesById[merged.id] = merged
                successMessage?.let { toast(it) }
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось сохранить профиль")
            } finally {
                profileSaving = false
            }
        }
    }

    fun uploadAvatar(uri: Uri) {
        if (!supabase.isConfigured) {
            toast("Для облачных аватарок нужен Supabase")
            return
        }
        avatarUploading = true
        avatarProgress = 0
        scope.launch {
            try {
                val file = MediaTools.compressImage(context, uri, 512, 88)
                val url = supabase.uploadFile(file, "avatars", "image/jpeg") { avatarProgress = it }
                val current = profile ?: Profile(deviceId, "", "", "", AvatarShapeKind.COOKIE)
                val updated = current.copy(avatarUrl = url)
                persistProfile(updated, "Аватарка сжата до 512×512 и загружена")
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось загрузить аватарку")
            } finally {
                avatarUploading = false
                avatarProgress = 0
            }
        }
    }

    // ------------------------------------------------------------ тема/бейджи

    fun selectTheme(value: UiTheme) {
        theme = value
        LocalPrefs.setTheme(context, value)
        toast("Тема «${value.label}» включена")
    }

    fun toggleSpinShape(value: Boolean) {
        val current = profile ?: return
        persistProfile(current.copy(spinShape = value))
    }

    fun setBanner(style: BannerStyle) {
        val current = profile ?: return
        if (style.exclusive && !LocalPrefs.unlockedBanners(context).contains(style)) {
            toast("Сначала введите промокод на этот фон")
            return
        }
        persistProfile(current.copy(banner = style))
    }

    fun setBannerColor(color: Long) {
        val current = profile ?: return
        persistProfile(current.copy(bannerColor = color))
    }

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
            if (selected.size >= 3) {
                toast("Рядом с ником помещаются только 3 бейджа")
                return
            }
            selected.add(kind)
        }
        persistProfile(current.copy(selectedBadges = selected))
    }

    // ------------------------------------------------------------ Dev-режим

    /** 7 тапов по логотипу: после 4-го показываем подсказку. */
    fun tapLogo() {
        if (devMode) return
        logoTaps += 1
        when {
            logoTaps >= 7 -> {
                devHint = null
                unlockDev()
            }
            logoTaps >= 4 -> {
                val left = 7 - logoTaps
                devHint = "Осталось $left ${pluralTaps(left)} до Dev-режима..."
            }
            else -> devHint = null
        }
    }

    private fun pluralTaps(count: Int): String = when {
        count == 1 -> "нажатие"
        count in 2..4 -> "нажатия"
        else -> "нажатий"
    }

    fun unlockDev() {
        if (devMode) return
        devMode = true
        LocalPrefs.setDevUnlocked(context, true)
        val current = profile ?: Profile(deviceId, "", "", "", AvatarShapeKind.COOKIE)
        val badges = current.badges + BadgeKind.DEVELOPER
        val selected = if (current.selectedBadges.size < 3) {
            (current.selectedBadges + BadgeKind.DEVELOPER).distinct()
        } else {
            current.selectedBadges
        }
        persistProfile(current.copy(badges = badges, selectedBadges = selected))
        LocalPrefs.setUnlockedBadges(context, LocalPrefs.unlockedBadges(context) + BadgeKind.DEVELOPER)
        toast("Dev-режим разблокирован: бейдж Developer ваш")
    }

    // -------------------------------------------------------------- промокоды

    /** Возвращает текст результата для показа под полем. */
    fun redeemPromo(raw: String): String {
        val code = raw.trim().uppercase().replace(" ", "")
        if (code.isBlank()) return "Введите промокод"
        val current = profile ?: Profile(deviceId, "", "", "", AvatarShapeKind.COOKIE)

        val badge = BadgeKind.values().firstOrNull { it.promoCode.equals(code, ignoreCase = true) }
        if (badge != null) {
            if (badge == BadgeKind.CREATOR) {
                if (!current.isOwner) {
                    return "Код создателя привязан к аккаунту !Ghastly"
                }
                val updated = current.copy(
                    ghostFrame = true,
                    badges = current.badges + BadgeKind.CREATOR,
                    selectedBadges = (current.selectedBadges + BadgeKind.CREATOR).distinct().take(3)
                )
                LocalPrefs.setUnlockedBadges(
                    context,
                    LocalPrefs.unlockedBadges(context) + BadgeKind.CREATOR
                )
                LocalPrefs.setGhostFrame(context, true)
                persistProfile(updated)
                return "Код создателя принят: обводка с привидениями включена"
            }
            if (badge == BadgeKind.DEVELOPER) {
                devMode = true
                LocalPrefs.setDevUnlocked(context, true)
            }
            val unlocked = LocalPrefs.unlockedBadges(context) + badge
            LocalPrefs.setUnlockedBadges(context, unlocked)
            val selected = if (current.selectedBadges.size < 3) {
                (current.selectedBadges + badge).distinct()
            } else {
                current.selectedBadges
            }
            persistProfile(
                current.copy(
                    badges = current.badges + badge,
                    selectedBadges = selected
                )
            )
            return "Бейдж «${badge.label}» разблокирован"
        }

        val banner = BannerStyle.exclusive().firstOrNull {
            it.promoCode.equals(code, ignoreCase = true)
        }
        if (banner != null) {
            LocalPrefs.setUnlockedBanners(context, LocalPrefs.unlockedBanners(context) + banner)
            persistProfile(current.copy(banner = banner))
            return "Фон «${banner.label}» разблокирован и включён"
        }

        if (code == SECRET_PIN.uppercase()) {
            unlockDev()
            return "Dev-режим разблокирован"
        }

        return "Промокод не найден"
    }

    // ---------------------------------------------------------------- лайки

    fun toggleLike(app: StoreApp) {
        val wasLiked = app.liked
        val previous = app.likes
        app.liked = !wasLiked
        app.likes = (previous + if (app.liked) 1 else -1).coerceAtLeast(0)
        val optimistic = app.likes
        if (!supabase.isConfigured) return
        scope.launch {
            if (!supabase.updateLikes(app.id, optimistic)) {
                app.liked = wasLiked
                app.likes = previous
                toast("Не удалось сохранить лайк")
            }
        }
    }

    // ------------------------------------------------------------- отзывы

    fun submitReview(app: StoreApp, stars: Int, text: String) {
        if (stars <= 0) {
            toast("Поставьте оценку от 1 до 5 звёзд")
            return
        }
        val author = profile?.username?.takeIf { it.isNotBlank() } ?: "Гость"
        val review = Review(
            id = "local-${System.currentTimeMillis()}",
            appId = app.id,
            author = author,
            stars = stars.coerceIn(1, 5),
            text = text.trim(),
            date = todayLabel()
        )
        app.reviews.add(0, review)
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

    fun publishApp(request: PublishRequest) {
        if (publishing) return
        if (!canPublishApps) {
            toast("Публикация доступна в Dev-режиме")
            return
        }
        val me = profile ?: return
        if (!supabase.isConfigured) {
            val local = request.toLocalApp(deviceId, me.username.ifBlank { "Разработчик" })
            apps.add(0, local)
            myApps = listOf(local) + myApps
            tab = if (request.kind == StoreKind.GAME) AppTab.GAMES else AppTab.APPS
            showPublishApp = false
            toast("«${local.name}» добавлено локально")
            return
        }
        publishing = true
        publishAppProgress = 0
        scope.launch {
            try {
                val apkUrl = if (request.apkUri != null) {
                    supabase.uploadUri(
                        context = context,
                        uri = request.apkUri,
                        fileName = request.apkFileName.ifBlank { "app.apk" },
                        folder = "apk",
                        mime = "application/vnd.android.package-archive",
                        onProgress = { publishAppProgress = it }
                    )
                } else {
                    request.apkUrl.trim()
                }

                val uploadedScreenshots = ArrayList<String>()
                request.screenshotUrls.forEach { uploadedScreenshots.add(it) }
                request.screenshots.forEachIndexed { index, uri ->
                    try {
                        val file = MediaTools.compressImage(context, uri, 1280, 84)
                        val url = supabase.uploadFile(
                            file,
                            "shots",
                            "image/jpeg"
                        ) { publishAppProgress = it }
                        uploadedScreenshots.add(url)
                    } catch (e: Exception) {
                        toast("Скриншот ${index + 1} не загружен")
                    }
                }

                val created = supabase.createApp(
                    name = request.name,
                    kind = request.kind,
                    category = request.category,
                    version = request.version,
                    description = request.description,
                    iconUrl = request.iconUrl,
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
                    developerId = deviceId,
                    developerName = me.username.ifBlank { "Разработчик" }
                )
                apps.add(0, created)
                myApps = listOf(created) + myApps
                tab = if (request.kind == StoreKind.GAME) AppTab.GAMES else AppTab.APPS
                showPublishApp = false
                toast("«${created.name}» опубликовано")
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось опубликовать")
            } finally {
                publishing = false
                publishAppProgress = 0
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
                        val file = MediaTools.compressImage(context, uri, 1280, 86)
                        supabase.uploadFile(file, "news", "image/jpeg") { publishNewsProgress = it }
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
                        val file = MediaTools.compressImage(context, uri, 1280, 86)
                        supabase.uploadFile(file, "posts", "image/jpeg") { postProgress = it }
                    }
                }
                val saved = if (editing == null) {
                    supabase.createPost(
                        userId = deviceId,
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
            if (supabase.deletePost(post.id)) {
                myPosts = myPosts.filter { it.id != post.id }
                feed.removeAll { it.id == post.id }
                repostKeys = repostKeys - repostKey(RepostKind.POST, post.id)
                toast("Пост удалён")
            } else {
                toast("Не удалось удалить пост")
            }
        }
    }

    fun profileById(userId: String): Profile? = profilesById[userId]

    fun profileForPost(post: Post): Profile? =
        profilesById[post.userId]
            ?: authorProfiles[post.username]
            ?: profile?.takeIf { post.userId == deviceId }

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
        scope.launch {
            val ok = try {
                supabase.addRepost(deviceId, target.kind, target.targetId)
            } catch (e: Exception) {
                false
            }
            if (!ok) {
                repostKeys = repostKeys - key
                toast("Не удалось сохранить репост")
                return@launch
            }
            myReposts = try {
                supabase.fetchReposts(deviceId)
            } catch (e: Exception) {
                myReposts
            }
            toast("Сохранено в профиль")
        }
    }

    fun removeRepost(target: RepostTarget) {
        val key = repostKey(target.kind, target.targetId)
        scope.launch {
            if (supabase.removeRepost(deviceId, target.kind, target.targetId)) {
                repostKeys = repostKeys - key
                myReposts = myReposts.filterNot { it.key == key }
                repostTarget = null
                toast("Репост удалён")
            } else {
                toast("Не удалось удалить репост")
            }
        }
    }

    fun saveRepostNote(target: RepostTarget, note: String) {
        scope.launch {
            if (supabase.setRepostNote(deviceId, target.kind, target.targetId, note.trim())) {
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
        }
    }

    fun authorProfile(name: String): Profile? = authorProfiles[name]

    // ------------------------------------------------------------ каталог

    fun appsFor(kind: StoreKind): List<StoreApp> =
        apps.filter { it.kind == kind && it.id != OFFICIAL_APP_ID }
            .filter {
                search.isBlank() ||
                    it.name.contains(search, ignoreCase = true) ||
                    it.displayDeveloper.contains(search, ignoreCase = true) ||
                    it.tags.any { tag -> tag.contains(search, ignoreCase = true) }
            }

    fun officialApp(): StoreApp? = apps.firstOrNull { it.id == OFFICIAL_APP_ID }

    fun openDetail(app: StoreApp) {
        detailApp = app
    }

    fun closeDetail() {
        detailApp = null
    }

    // ------------------------------------------------------------ скачивание

    fun requestDownload(app: StoreApp) {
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
