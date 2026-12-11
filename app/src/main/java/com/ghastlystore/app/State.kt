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

data class PublishRequest(
    val name: String,
    val category: AppCategory,
    val version: String,
    val description: String,
    val iconUrl: String,
    val apkUrl: String,
    val discordUrl: String,
    val apkUri: Uri?,
    val apkFileName: String
) {
    fun toLocalApp(): StoreApp = StoreApp(
        id = "local-${System.currentTimeMillis()}",
        name = name,
        category = category,
        version = version,
        description = description,
        iconUrl = iconUrl,
        apkUrl = apkUrl,
        discordUrl = discordUrl
    )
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
    val authorProfiles = mutableStateMapOf<String, Profile>()

    var tab by mutableStateOf(AppTab.STORE)
    var devMode by mutableStateOf(false)
    var search by mutableStateOf("")
    var categoryFilter by mutableStateOf<AppCategory?>(null)

    var catalogLoading by mutableStateOf(false)
    var newsLoading by mutableStateOf(false)

    var profile by mutableStateOf<Profile?>(null)
    var profileSaving by mutableStateOf(false)
    var avatarUploading by mutableStateOf(false)
    var avatarProgress by mutableIntStateOf(0)
    var myReposts by mutableStateOf<List<RepostItem>>(emptyList())
    var repostIds by mutableStateOf<Set<String>>(emptySet())

    var showPin by mutableStateOf(false)
    var showPublishApp by mutableStateOf(false)
    var showPublishNews by mutableStateOf(false)
    var reviewsTarget by mutableStateOf<StoreApp?>(null)
    var authorTarget by mutableStateOf<String?>(null)

    var pendingDownload by mutableStateOf<StoreApp?>(null)
    var downloadingId by mutableStateOf<String?>(null)
    var downloadProgress by mutableIntStateOf(0)

    var publishing by mutableStateOf(false)
    var publishAppProgress by mutableIntStateOf(0)
    var publishNewsProgress by mutableIntStateOf(0)

    var lastError by mutableStateOf<String?>(null)

    fun toast(message: String) {
        scope.launch { snackbar.showSnackbar(message) }
    }

    fun bootstrap() {
        profile = LocalPrefs.loadProfile(context, deviceId)
            ?: Profile(deviceId, "", "", "", false)
        if (!supabase.isConfigured) return
        scope.launch { loadMyProfile() }
        refreshCatalog()
        refreshNews()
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
                remote.forEach { app ->
                    app.reviews.clear()
                    app.reviews.addAll(grouped[app.id] ?: emptyList())
                }
                apps.clear()
                apps.addAll(remote)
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
                profile = remote
                LocalPrefs.saveProfile(context, remote)
            }
            repostIds = supabase.fetchRepostIds(deviceId)
            myReposts = supabase.fetchReposts(deviceId)
        } catch (e: Exception) {
            // работаем с локальным кэшем
        }
    }

    // -------------------------------------------------------------- профиль

    fun saveProfile(username: String, bio: String, cookieShape: Boolean) {
        val current = profile ?: Profile(deviceId, "", "", "", false)
        val updated = current.copy(
            id = deviceId,
            username = username.trim(),
            bio = bio.trim(),
            cookieShape = cookieShape
        )
        profile = updated
        LocalPrefs.saveProfile(context, updated)

        if (!supabase.isConfigured) {
            toast("Профиль сохранён на телефоне")
            return
        }
        profileSaving = true
        scope.launch {
            try {
                val saved = supabase.upsertProfile(updated)
                profile = saved
                LocalPrefs.saveProfile(context, saved)
                toast("Профиль сохранён в облаке")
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
                val current = profile ?: Profile(deviceId, "", "", "", false)
                val updated = current.copy(avatarUrl = url)
                profile = updated
                LocalPrefs.saveProfile(context, updated)
                if (updated.username.isNotBlank()) {
                    val saved = supabase.upsertProfile(updated)
                    profile = saved
                    LocalPrefs.saveProfile(context, saved)
                }
                toast("Аватарка сжата до 512×512 и загружена")
            } catch (e: Exception) {
                toast(e.message ?: "Не удалось загрузить аватарку")
            } finally {
                avatarUploading = false
                avatarProgress = 0
            }
        }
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

    // ------------------------------------------------------------ публикация

    fun publishApp(request: PublishRequest) {
        if (publishing) return
        if (!supabase.isConfigured) {
            val local = request.toLocalApp()
            apps.add(0, local)
            tab = AppTab.STORE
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
                        fileName = request.apkFileName,
                        folder = "apk",
                        mime = "application/vnd.android.package-archive",
                        onProgress = { publishAppProgress = it }
                    )
                } else {
                    request.apkUrl
                }
                val created = supabase.createApp(
                    name = request.name,
                    category = request.category.name,
                    version = request.version,
                    description = request.description,
                    iconUrl = request.iconUrl,
                    apkUrl = apkUrl,
                    discordUrl = request.discordUrl
                )
                apps.add(0, created)
                tab = AppTab.STORE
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
        uri: Uri?,
        fileName: String
    ) {
        if (publishing) return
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
                    mediaType = mediaType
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

    // -------------------------------------------------------------- репосты

    fun toggleRepost(review: Review) {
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
        scope.launch {
            val already = repostIds.contains(review.id)
            val ok = if (already) {
                supabase.removeRepost(deviceId, review.id)
            } else {
                supabase.addRepost(deviceId, review.id)
            }
            if (!ok) {
                toast("Не удалось сохранить репост")
                return@launch
            }
            repostIds = if (already) repostIds - review.id else repostIds + review.id
            myReposts = try {
                supabase.fetchReposts(deviceId)
            } catch (e: Exception) {
                myReposts
            }
            toast(if (already) "Репост убран из профиля" else "Отзыв сохранён в профиле")
        }
    }

    fun authorProfile(name: String): Profile? = authorProfiles[name]

    // ------------------------------------------------------------ скачивание

    fun requestDownload(app: StoreApp) {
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
