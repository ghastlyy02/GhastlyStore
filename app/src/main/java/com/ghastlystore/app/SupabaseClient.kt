package com.ghastlystore.app

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

/**
 * Активная награда из таблицы `promo_codes`.
 * rewardType — "tokens", "winter_tokens", "banner", "outline", "accessory" (или старые "badge"/"banner"),
 * rewardValue — сумма или id предмета.
 */
data class PromoReward(
    val code: String,
    val rewardType: String,
    val rewardValue: String,
    val creatorOnly: Boolean,
    val maxUses: Int = 0,
    val uses: Int = 0
)

/** Строка таблицы promo_codes для панели создателя. */
data class PromoCodeRow(
    val code: String,
    val rewardType: String,
    val rewardValue: String,
    val creatorOnly: Boolean = true,
    val maxUses: Int = 1,
    val uses: Int = 0,
    val isActive: Boolean = true,
    val createdAt: String = ""
) {
    val remaining: Int get() = (maxUses - uses).coerceAtLeast(0)
}

/** Баланс пользователя в profiles (tokens, winter_tokens). */
data class UserWallet(
    val tokens: Int = 0,
    val winterTokens: Int = 0
)

/** Последняя версия приложения из таблицы app_updates для OTA-обновления. */
data class AppUpdateInfo(
    val id: String = "",
    val versionCode: Int = 0,
    val versionName: String = "",
    val apkUrl: String = "",
    val createdAt: String = "",
    /** Описание изменений «Что нового» (колонка whats_new, может отсутствовать). */
    val whatsNew: String = ""
)

/**
 * Минимальный клиент Supabase REST + Storage без тяжёлых SDK:
 * HttpURLConnection, org.json и корутины на Dispatchers.IO.
 *
 * Новые поля (игры, скриншоты, бейджи, баннеры) читаются и пишутся
 * с цепочкой fallback-запросов: если SQL-миграция ещё не применена,
 * приложение продолжает работать со старой схемой.
 */
class SupabaseClient(baseUrl: String, anonKey: String) {

    private val base = baseUrl.trim().trimEnd('/')
    private val key = anonKey.trim()

    val isConfigured: Boolean = base.startsWith("https://") && key.isNotBlank()

    private val profileColumnsBase =
        "id,username,bio,avatar_url,avatar_shape,rotate_avatar_shape,ghost_frame," +
            "banner,banner_color,badges,selected_badges"
    private val profileColumns = "$profileColumnsBase,avatar_frame,avatar_accessory"
    private val profileColumnsPresence = "$profileColumns,last_seen_at"
    private val profileColumnsUnlocked = "$profileColumnsPresence,unlocked_winter_items"
    private val profileColumnsAt = "$profileColumnsUnlocked,at_username"
    private val profileColumnsAdvent = "$profileColumnsAt,advent_claimed_days"
    private val profileColumnsNoFrame = "$profileColumnsBase,last_seen_at"
    private val profileColumnsAuth = "$profileColumns,password_hash"
    private val profileColumnsMid = "id,username,bio,avatar_url,avatar_shape"
    private val profileColumnsLegacy = "id,username,bio,avatar_url"

    // ------------------------------------------------------------------ OTA

    /** Последняя запись app_updates: version_code / version_name / apk_url. */
    suspend fun fetchLatestAppUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/app_updates?select=*&order=version_code.desc&limit=1",
            "GET"
        )
        if (code !in 200..299) throw IOException("Supabase $code: ${body.take(160)}")
        if (body.isBlank()) return@withContext null
        val array = JSONArray(body)
        if (array.length() == 0) return@withContext null
        val row = array.getJSONObject(0)
        AppUpdateInfo(
            id = row.optString("id"),
            versionCode = row.optInt("version_code", 0),
            versionName = row.optString("version_name").trim(),
            apkUrl = row.optString("apk_url").trim(),
            createdAt = row.optString("created_at"),
            whatsNew = row.optString("whats_new").ifBlank { row.optString("whatsNew") }.trim()
        ).takeIf { it.versionCode > 0 || it.versionName.isNotBlank() || it.apkUrl.isNotBlank() }
    }

    /** Записывает новую версию в app_updates после загрузки APK в Storage. */
    suspend fun publishAppUpdate(
        versionCode: Int,
        versionName: String,
        apkUrl: String,
        whatsNew: String = ""
    ): AppUpdateInfo = withContext(Dispatchers.IO) {
        val cleanName = versionName.trim()
        val cleanUrl = apkUrl.trim()
        val cleanNotes = whatsNew.trim()
        val payload = JSONObject().apply {
            put("version_code", versionCode)
            put("version_name", cleanName)
            put("apk_url", cleanUrl)
            if (cleanNotes.isNotBlank()) put("whats_new", cleanNotes)
        }
        var response = request("/rest/v1/app_updates", "POST", payload.toString())
        // В старой схеме app_updates нет колонки whats_new — публикуем без неё.
        if (response.first !in 200..299 && payload.has("whats_new")) {
            payload.remove("whats_new")
            response = request("/rest/v1/app_updates", "POST", payload.toString())
        }
        val (code, body) = response
        if (code !in 200..299) {
            throw IOException("app_updates ($code): ${body.take(160)}")
        }
        val fallback = AppUpdateInfo(
            versionCode = versionCode,
            versionName = cleanName,
            apkUrl = cleanUrl,
            whatsNew = cleanNotes
        )
        if (body.isBlank()) return@withContext fallback
        val array = JSONArray(body)
        if (array.length() == 0) return@withContext fallback
        val row = array.getJSONObject(0)
        AppUpdateInfo(
            id = row.optString("id"),
            versionCode = row.optInt("version_code", versionCode),
            versionName = row.optString("version_name").ifBlank { cleanName },
            apkUrl = row.optString("apk_url").ifBlank { cleanUrl },
            createdAt = row.optString("created_at"),
            whatsNew = row.optString("whats_new").ifBlank { cleanNotes }
        )
    }

    // ------------------------------------------------------------------ apps

    suspend fun fetchApps(): List<StoreApp> = withContext(Dispatchers.IO) {
        val (code, body) = request("/rest/v1/apps?select=*&order=created_at.desc", "GET")
        if (code !in 200..299) throw IOException("Supabase $code: ${body.take(160)}")
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = ArrayList<StoreApp>(array.length())
        for (index in 0 until array.length()) {
            result.add(array.getJSONObject(index).toStoreApp())
        }
        result
    }

    /**
     * Публикации конкретного разработчика.
     * Фильтруем на клиенте по developer_id/author_id/developer_name без учёта
     * регистра — так в профиле видны все свои приложения независимо от
     * региона/VPN и старых записей, где заполнен только ник автора.
     */
    suspend fun fetchAppsByDeveloper(
        developerId: String,
        authorName: String = ""
    ): List<StoreApp> = withContext(Dispatchers.IO) {
        val cleanId = developerId.trim()
        val cleanName = authorName.trim().removePrefix("@")
        if (cleanId.isBlank() && cleanName.isBlank()) return@withContext emptyList()
        val (code, body) = request(
            "/rest/v1/apps?select=*&order=created_at.desc",
            "GET"
        )
        if (code !in 200..299) return@withContext emptyList()
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = ArrayList<StoreApp>(array.length())
        for (index in 0 until array.length()) {
            val app = array.getJSONObject(index).toStoreApp()
            val mine = (cleanId.isNotBlank() && (
                app.developerId.equals(cleanId, ignoreCase = true) ||
                    app.authorId.equals(cleanId, ignoreCase = true)
                )) ||
                (cleanName.isNotBlank() && (
                    app.developerName.trim().equals(cleanName, ignoreCase = true) ||
                        (isOwnerName(cleanName) && app.fromCreator)
                    ))
            if (mine) result.add(app)
        }
        result
    }

    suspend fun createApp(
        name: String,
        kind: StoreKind,
        category: String,
        version: String,
        description: String,
        iconUrl: String,
        apkUrl: String,
        discordUrl: String,
        status: AppStatus = AppStatus.RELEASED,
        screenshots: List<String> = emptyList(),
        tags: List<String> = emptyList(),
        sizeMb: Float = 0f,
        ageRating: String = "12+",
        developerId: String = "",
        developerName: String = "",
        authorId: String = "",
        isCreatorApp: Boolean = false,
        cardColor: CardColor = CardColor.STANDARD,
        winterTheme: WinterTheme = WinterTheme.NONE,
        official: Boolean = false,
        isThirdParty: Boolean = false,
        comingSoon: Boolean = false,
        moderationStatus: ModerationStatus = ModerationStatus.APPROVED
    ): StoreApp = withContext(Dispatchers.IO) {
        val screenshotsJson = JSONArray()
        screenshots.forEach { screenshotsJson.put(it) }
        val tagsJson = JSONArray()
        tags.forEach { tagsJson.put(it) }

        val payload = JSONObject().apply {
            put("name", name)
            put("category", category)
            put("version", version)
            put("description", description)
            put("icon_url", iconUrl)
            put("apk_url", apkUrl)
            put("discord_url", discordUrl)
            put("likes", 0)
            put("likes_count", 0)
            put("whats_new", "")
            put("kind", kind.id)
            put("status", status.id)
            put("screenshots", screenshotsJson)
            put("tags", tagsJson)
            put("size_mb", sizeMb.toDouble())
            put("age_rating", ageRating)
            put("downloads", 0)
            put("developer_id", developerId)
            put("developer_name", developerName)
            put("author_id", authorId)
            put("is_creator_app", isCreatorApp)
            put("is_official", official)
            put("is_third_party", isThirdParty)
            put("card_color", cardColor.id)
            put("winter_theme", winterTheme.id)
            put("moderation_status", moderationStatus.id)
            put("coming_soon", comingSoon)
        }

        val optional = listOf(
            "coming_soon",
            "winter_theme",
            "is_third_party",
            "is_official",
            "whats_new",
            "likes_count",
            "author_id",
            "is_creator_app",
            "card_color",
            "moderation_status",
            "developer_name",
            "developer_id",
            "downloads",
            "age_rating",
            "size_mb",
            "tags",
            "screenshots",
            "status",
            "kind"
        )

        var response = request("/rest/v1/apps", "POST", payload.toString())
        var removed = 0
        while (response.first !in 200..299 && removed < optional.size) {
            val column = optional[removed]
            removed++
            if (!payload.has(column)) continue
            val canRetry = response.first == 400 ||
                response.first == 404 ||
                response.second.contains("PGRST204") ||
                response.second.contains(column) ||
                response.second.contains("column") ||
                response.second.contains("schema cache")
            if (!canRetry) break
            payload.remove(column)
            response = request("/rest/v1/apps", "POST", payload.toString())
        }

        if (response.first !in 200..299) {
            throw IOException("Supabase ${response.first}: ${response.second.take(160)}")
        }
        val array = if (response.second.isBlank()) JSONArray() else JSONArray(response.second)
        if (array.length() == 0) throw IOException("Сервер не вернул приложение")
        val created = array.getJSONObject(0).toStoreApp()
        if (created.developerId.isBlank()) {
            // Старая схема: возвращаем карточку с локально привязанным разработчиком.
            return@withContext StoreApp(
                id = created.id,
                name = created.name,
                kind = kind,
                version = created.version,
                description = created.description,
                iconUrl = created.iconUrl,
                apkUrl = created.apkUrl,
                discordUrl = created.discordUrl,
                initialLikes = created.likes,
                status = status,
                screenshots = screenshots,
                tags = tags,
                sizeMb = sizeMb,
                ageRating = ageRating,
                downloads = 0,
                developerId = developerId,
                developerName = developerName,
                authorId = authorId,
                isCreatorApp = isCreatorApp,
                official = official,
                isThirdParty = isThirdParty,
                cardColor = cardColor,
                winterTheme = winterTheme,
                moderationStatus = moderationStatus,
                comingSoon = comingSoon
            )
        }
        created
    }

    suspend fun updateLikes(appId: String, likes: Int): Boolean = withContext(Dispatchers.IO) {
        val count = likes.coerceAtLeast(0)
        val payload = JSONObject()
            .put("likes", count)
            .put("likes_count", count)
        val (code, body) = request(
            "/rest/v1/apps?id=eq.${enc(appId)}",
            "PATCH",
            payload.toString()
        )
        if (code in 200..299) return@withContext true
        // Старая схема без likes_count: обновляем только привычную колонку likes.
        val canRetry = code == 400 || code == 404 ||
            body.contains("likes_count") || body.contains("PGRST204")
        if (!canRetry) return@withContext false
        val fallback = JSONObject().put("likes", count).toString()
        val (retryCode, _) = request("/rest/v1/apps?id=eq.${enc(appId)}", "PATCH", fallback)
        retryCode in 200..299
    }

    suspend fun updateDownloads(appId: String, downloads: Int): Boolean =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().put("downloads", downloads.coerceAtLeast(0)).toString()
            val (code, _) = request("/rest/v1/apps?id=eq.${enc(appId)}", "PATCH", payload)
            code in 200..299
        }

    /** Редактирование своей публикации: текст, версия, размер, иконка, APK, цвет и «Что нового». */
    suspend fun updateApp(
        appId: String,
        name: String,
        description: String,
        version: String,
        sizeMb: Float,
        iconUrl: String,
        apkUrl: String,
        cardColor: CardColor,
        winterTheme: WinterTheme? = null,
        whatsNew: String = "",
        kind: StoreKind? = null,
        authorBadge: String? = null,
        isThirdParty: Boolean? = null,
        comingSoon: Boolean? = null,
        official: Boolean? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("name", name)
            put("description", description)
            put("version", version)
            put("size_mb", sizeMb.toDouble())
            put("icon_url", iconUrl)
            put("apk_url", apkUrl)
            put("card_color", cardColor.id)
            winterTheme?.let { put("winter_theme", it.id) }
            put("whats_new", whatsNew.trim())
            // Перенос публикации в другой раздел каталога и галочка автора.
            kind?.let { put("kind", it.id) }
            authorBadge?.let { put("author_badge", it.trim()) }
            isThirdParty?.let { put("is_third_party", it) }
            comingSoon?.let { put("coming_soon", it) }
            official?.let { put("is_official", it) }
        }
        val optional = listOf(
            "coming_soon",
            "winter_theme",
            "is_third_party",
            "is_official",
            "whats_new",
            "card_color",
            "size_mb",
            "icon_url",
            "apk_url",
            "author_badge",
            "kind"
        )
        var response = request("/rest/v1/apps?id=eq.${enc(appId)}", "PATCH", payload.toString())
        var removed = 0
        while (response.first !in 200..299 && removed < optional.size) {
            val column = optional[removed]
            removed++
            if (!payload.has(column)) continue
            val body = response.second
            val canRetry = response.first == 400 || response.first == 404 ||
                body.contains("PGRST204") ||
                body.contains(column) ||
                body.contains("column") ||
                body.contains("schema cache")
            if (!canRetry) break
            payload.remove(column)
            response = request("/rest/v1/apps?id=eq.${enc(appId)}", "PATCH", payload.toString())
        }
        response.first in 200..299
    }

    /** Модерация: pending / approved / rejected. */
    suspend fun moderateApp(appId: String, status: ModerationStatus): Boolean =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().put("moderation_status", status.id).toString()
            val (code, _) = request("/rest/v1/apps?id=eq.${enc(appId)}", "PATCH", payload)
            code in 200..299
        }

    suspend fun deleteReview(reviewId: String): Boolean = withContext(Dispatchers.IO) {
        val (code, _) = request("/rest/v1/reviews?id=eq.${enc(reviewId)}", "DELETE")
        code in 200..299
    }

    /**
     * Удаление публикации из каталога: автор или !Ghastly. Сначала убираем
     * отзывы, чтобы не оставлять сирот, затем саму запись apps.
     */
    suspend fun deleteApp(appId: String): Boolean = withContext(Dispatchers.IO) {
        if (appId.isBlank()) throw IOException("Пустой id приложения")
        // Сначала отзывы, потом само приложение реальным HTTP DELETE.
        try {
            request("/rest/v1/reviews?app_id=eq.${enc(appId)}", "DELETE")
        } catch (ignored: Throwable) {
            // Отзывы могли не создаваться — главное удалить приложение.
        }
        val (code, body) = request(
            "/rest/v1/apps?id=eq.${enc(appId)}",
            "DELETE",
            prefer = "return=representation"
        )
        if (code !in 200..299) {
            // Достаём человекочитаемую причину из ответа Supabase (message/details).
            val reason = try {
                val json = JSONObject(body)
                json.optString("message").ifBlank { json.optString("details") }
            } catch (ignored: Throwable) {
                body.trim()
            }
            throw IOException(
                "Не удалось удалить ($code)" +
                    if (reason.isNotBlank()) ": ${reason.take(180)}" else ""
            )
        }
        // Supabase с Prefer: return=representation возвращает удалённые строки.
        // Пустой массив [] при успешном коде значит, что RLS не дал удалить.
        val deletedRows = try {
            JSONArray(body).length()
        } catch (ignored: Throwable) {
            if (body.isBlank()) 0 else 1
        }
        if (deletedRows == 0) {
            throw IOException(
                "Нет прав на удаление: сервер не удалил приложение (RLS). " +
                    "Возможно, оно уже удалено или принадлежит другому аккаунту"
            )
        }
        true
    }

    suspend fun deleteNews(newsId: String): Boolean = withContext(Dispatchers.IO) {
        val (code, _) = request("/rest/v1/news?id=eq.${enc(newsId)}", "DELETE")
        code in 200..299
    }

    /** Кто может проверять приложения: владелец и профили с бейджем модератора/создателя. */
    suspend fun fetchModeratorIds(): Set<String> = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/profiles?select=id,username,badges&limit=500",
            "GET"
        )
        if (code !in 200..299) return@withContext emptySet()
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = HashSet<String>()
        for (index in 0 until array.length()) {
            val row = array.optJSONObject(index) ?: continue
            val username = row.optString("username")
            val id = row.optString("id")
            if (id.isBlank()) continue
            val badges = parseStringList(row.opt("badges")).map { it.lowercase() }
            if (isOwnerName(username) ||
                badges.contains(BadgeKind.MODERATOR.id())
            ) {
                result.add(id)
            }
        }
        result
    }

    // ----------------------------------------------------------- уведомления

    suspend fun fetchNotifications(userId: String): List<AppNotification> =
        withContext(Dispatchers.IO) {
            if (userId.isBlank()) return@withContext emptyList()
            val (code, body) = request(
                "/rest/v1/notifications?user_id=eq.${enc(userId)}" +
                    "&order=created_at.desc&limit=100",
                "GET"
            )
            if (code !in 200..299) return@withContext emptyList()
            val array = if (body.isBlank()) JSONArray() else JSONArray(body)
            val result = ArrayList<AppNotification>(array.length())
            for (index in 0 until array.length()) {
                result.add(array.getJSONObject(index).toNotification())
            }
            result
        }

    suspend fun sendNotification(
        userId: String,
        title: String,
        body: String,
        appId: String = "",
        appName: String = "",
        kind: String = "info"
    ): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext false
        val payload = JSONObject().apply {
            put("user_id", userId)
            put("title", title)
            put("body", body)
            put("app_id", appId)
            put("app_name", appName)
            put("kind", kind)
        }
        val (code, _) = request("/rest/v1/notifications", "POST", payload.toString())
        code in 200..299
    }

    suspend fun markNotificationRead(id: String): Boolean = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("is_read", true).toString()
        val (code, _) = request("/rest/v1/notifications?id=eq.${enc(id)}", "PATCH", payload)
        code in 200..299
    }

    /**
     * Меняет вид уведомления — так заявка в разработчики помечается
     * решённой и кнопки «Сделать разработчиком» больше не показываются.
     */
    suspend fun updateNotificationKind(id: String, kind: String): Boolean =
        withContext(Dispatchers.IO) {
            if (id.isBlank()) return@withContext false
            val payload = JSONObject()
                .put("kind", kind)
                .put("is_read", true)
                .toString()
            val (code, _) = request("/rest/v1/notifications?id=eq.${enc(id)}", "PATCH", payload)
            code in 200..299
        }

    /**
     * Закрывает заявку сразу у всех модераторов: все ещё не решённые
     * уведомления этого заявителя получают итоговый вид и больше не
     * показывают кнопки одобрения/отклонения.
     */
    suspend fun resolveDevApplications(applicantId: String, kind: String): Boolean =
        withContext(Dispatchers.IO) {
            if (applicantId.isBlank()) return@withContext false
            val payload = JSONObject()
                .put("kind", kind)
                .put("is_read", true)
                .toString()
            val (code, _) = request(
                "/rest/v1/notifications?kind=eq.${NotificationKinds.DEV_APPLY}" +
                    "&app_id=eq.${enc(applicantId)}",
                "PATCH",
                payload
            )
            code in 200..299
        }

    suspend fun markAllNotificationsRead(userId: String): Boolean =
        withContext(Dispatchers.IO) {
            if (userId.isBlank()) return@withContext false
            val payload = JSONObject().put("is_read", true).toString()
            val (code, _) = request(
                "/rest/v1/notifications?user_id=eq.${enc(userId)}&is_read=eq.false",
                "PATCH",
                payload
            )
            code in 200..299
        }

    // ------------------------------------------------------------ промокоды

    /** Количество использований промокода: новая колонка used_count или старая uses. */
    private fun promoUsedCount(row: JSONObject): Int =
        if (row.has("used_count") && !row.isNull("used_count")) {
            row.optInt("used_count", 0)
        } else {
            row.optInt("uses", 0)
        }

    /** Значение награды: reward_value, либо числовая колонка amount. */
    private fun promoRewardValue(row: JSONObject): String {
        val value = row.optString("reward_value").trim()
        if (value.isNotEmpty()) return value
        return row.optString("amount").trim()
    }

    /** Ищет код в таблице promo_codes: только is_active = true даёт награду. */
    suspend fun fetchPromoCode(code: String): PromoReward? = withContext(Dispatchers.IO) {
        val normalized = code.trim().uppercase()
        if (normalized.isBlank()) return@withContext null
        val selects = listOf(
            "code,reward_type,reward_value,amount,max_uses,used_count",
            "code,reward_type,reward_value,amount,creator_only,max_uses,used_count",
            "code,reward_type,reward_value,creator_only,uses,max_uses",
            "code,reward_type,reward_value,creator_only"
        )
        var body = ""
        var ok = false
        for (select in selects) {
            val (status, responseBody) = request(
                "/rest/v1/promo_codes?code=eq.${enc(normalized)}" +
                    "&is_active=eq.true&select=$select&limit=1",
                "GET"
            )
            if (status in 200..299) {
                body = responseBody
                ok = true
                break
            }
        }
        if (!ok || body.isBlank()) return@withContext null
        val array = try {
            JSONArray(body)
        } catch (_: Throwable) {
            return@withContext null
        }
        val row = array.optJSONObject(0) ?: return@withContext null
        val rewardType = row.optString("reward_type").trim().lowercase()
        val rewardValue = promoRewardValue(row)
        if (rewardType.isBlank() || rewardValue.isBlank()) return@withContext null
        PromoReward(
            code = row.optString("code").trim().uppercase().ifBlank { normalized },
            rewardType = rewardType,
            rewardValue = rewardValue,
            creatorOnly = row.optBoolean("creator_only", false),
            maxUses = row.optInt("max_uses", 0),
            uses = promoUsedCount(row)
        )
    }

    /**
     * Атомарно списывает одну активацию промокода.
     * null — код не найден, неактивен или лимит активаций исчерпан.
     */
    suspend fun claimPromoCode(code: String): PromoReward? = withContext(Dispatchers.IO) {
        val promo = fetchPromoCode(code) ?: return@withContext null
        // maxUses == 0 — старая схема без лимитов либо безлимитный код.
        if (promo.maxUses <= 0) return@withContext promo
        if (promo.uses >= promo.maxUses) return@withContext null
        val next = promo.uses + 1
        // Новая схема: used_count. Старая: uses.
        val modern = request(
            "/rest/v1/promo_codes?code=eq.${enc(promo.code)}" +
                "&is_active=eq.true&used_count=eq.${promo.uses}",
            "PATCH",
            JSONObject().put("used_count", next).toString()
        )
        if (modern.first in 200..299) {
            val array = runCatching { JSONArray(modern.second) }.getOrNull()
            if (array != null && array.length() > 0) return@withContext promo.copy(uses = next)
        }
        val legacy = request(
            "/rest/v1/promo_codes?code=eq.${enc(promo.code)}" +
                "&is_active=eq.true&uses=eq.${promo.uses}",
            "PATCH",
            JSONObject().put("uses", next).toString()
        )
        if (legacy.first !in 200..299) return@withContext null
        val array = runCatching { JSONArray(legacy.second) }.getOrNull() ?: return@withContext null
        if (array.length() == 0) return@withContext null
        promo.copy(uses = next)
    }

    /** Все промокоды для панели создателя (свежие сверху). */
    suspend fun fetchPromoCodes(): List<PromoCodeRow> = withContext(Dispatchers.IO) {
        val selects = listOf(
            "code,reward_type,reward_value,amount,max_uses,used_count,is_active,created_at",
            "code,reward_type,reward_value,amount,max_uses,used_count,is_active",
            "code,reward_type,reward_value,amount,creator_only,max_uses,used_count,is_active",
            "code,reward_type,reward_value,creator_only,uses,max_uses,is_active,created_at"
        )
        var body = ""
        var ok = false
        for (select in selects) {
            val (status, responseBody) = request(
                "/rest/v1/promo_codes?select=$select&order=created_at.desc&limit=200",
                "GET"
            )
            if (status in 200..299) {
                body = responseBody
                ok = true
                break
            }
        }
        if (!ok || body.isBlank()) return@withContext emptyList()
        val array = runCatching { JSONArray(body) }.getOrNull() ?: return@withContext emptyList()
        val result = ArrayList<PromoCodeRow>(array.length())
        for (index in 0 until array.length()) {
            val row = array.optJSONObject(index) ?: continue
            val code = row.optString("code").trim()
            if (code.isBlank()) continue
            result += PromoCodeRow(
                code = code.uppercase(),
                rewardType = row.optString("reward_type").trim().lowercase(),
                rewardValue = promoRewardValue(row),
                creatorOnly = row.optBoolean("creator_only", false),
                maxUses = row.optInt("max_uses", 1),
                uses = promoUsedCount(row),
                isActive = row.optBoolean("is_active", true),
                createdAt = row.optString("created_at")
            )
        }
        result
    }

    /**
     * Создаёт промокод в таблице promo_codes.
     * Основной запрос идёт по боевым колонкам (code, reward_type, reward_value,
     * amount, max_uses, used_count = 0, is_active = true); если в базе ещё
     * старая схема — пробуем совместимые варианты и возвращаем точную ошибку.
     */
    suspend fun createPromoCode(row: PromoCodeRow): Boolean = withContext(Dispatchers.IO) {
        val normalized = row.code.trim().uppercase()
        if (normalized.isBlank()) throw IOException("Пустой код промокода")
        val cleanType = row.rewardType.trim().lowercase()
        val cleanValue = row.rewardValue.trim()
        val limit = row.maxUses.coerceAtLeast(1)
        val amount = cleanValue.toIntOrNull() ?: 0

        fun payload(
            withAmount: Boolean,
            usedCountColumn: String,
            withCreatorOnly: Boolean
        ): JSONObject = JSONObject().apply {
            put("code", normalized)
            put("reward_type", cleanType)
            put("reward_value", cleanValue)
            if (withAmount) put("amount", amount)
            if (withCreatorOnly) put("creator_only", row.creatorOnly)
            put("max_uses", limit)
            put(usedCountColumn, 0)
            put("is_active", true)
        }

        val attempts = listOf(
            payload(withAmount = true, usedCountColumn = "used_count", withCreatorOnly = false),
            payload(withAmount = true, usedCountColumn = "used_count", withCreatorOnly = true),
            payload(withAmount = true, usedCountColumn = "uses", withCreatorOnly = false),
            payload(withAmount = false, usedCountColumn = "used_count", withCreatorOnly = false),
            payload(withAmount = false, usedCountColumn = "uses", withCreatorOnly = true)
        )
        var lastStatus = 0
        var lastBody = ""
        for (attempt in attempts) {
            val (status, body) = request(
                "/rest/v1/promo_codes",
                "POST",
                attempt.toString(),
                prefer = "return=minimal"
            )
            if (status in 200..299) return@withContext true
            lastStatus = status
            lastBody = body
            // Дубликат кода и отказ прав не исправятся сменой схемы колонок.
            if (status == 409 || status == 401 || status == 403) break
        }
        throw IOException("Не удалось создать промокод ($lastStatus): ${lastBody.take(240)}")
    }

    /** Удаляет промокод из promo_codes. */
    suspend fun deletePromoCode(code: String): Boolean = withContext(Dispatchers.IO) {
        val normalized = code.trim().uppercase()
        if (normalized.isBlank()) return@withContext false
        val (status, _) = request(
            "/rest/v1/promo_codes?code=eq.${enc(normalized)}",
            "DELETE"
        )
        status in 200..299
    }

    // ------------------------------------------------------- универсальные лайки

    private fun likeId(userId: String, targetType: String, targetId: String): String =
        UUID.nameUUIDFromBytes("like|$userId|$targetType|$targetId".toByteArray(Charsets.UTF_8)).toString()

    private fun likeKey(targetType: String, targetId: String): String = "$targetType:$targetId"

    /** Ключи «app:uuid», «post:uuid», «review:uuid», «comment:uuid», которые я лайкнул. */
    suspend fun fetchLikedKeys(userId: String): Set<String> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext emptySet()
        val (code, body) = request(
            "/rest/v1/likes?user_id=eq.${enc(userId)}&select=target_type,target_id&limit=3000",
            "GET"
        )
        if (code !in 200..299) return@withContext emptySet()
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = HashSet<String>(array.length())
        for (index in 0 until array.length()) {
            val row = array.optJSONObject(index) ?: continue
            val type = row.optString("target_type")
            val id = row.optString("target_id")
            if (type.isNotBlank() && id.isNotBlank()) result.add(likeKey(type, id))
        }
        result
    }

    fun likedKey(targetType: String, targetId: String): String = likeKey(targetType, targetId)

    /** Добавляет/удаляет запись лайка конкретного пользователя. */
    suspend fun setLikeRecord(
        userId: String,
        targetType: String,
        targetId: String,
        liked: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || targetId.isBlank()) return@withContext false
        if (liked) {
            val payload = JSONObject().apply {
                put("id", likeId(userId, targetType, targetId))
                put("user_id", userId)
                put("target_type", targetType)
                put("target_id", targetId)
            }
            val (code, _) = request(
                "/rest/v1/likes",
                "POST",
                payload.toString(),
                prefer = "resolution=ignore-duplicates,return=minimal"
            )
            code in 200..299 || code == 409
        } else {
            val (code, _) = request(
                "/rest/v1/likes?user_id=eq.${enc(userId)}" +
                    "&target_type=eq.${enc(targetType)}&target_id=eq.${enc(targetId)}",
                "DELETE",
                prefer = "return=minimal"
            )
            code in 200..299
        }
    }

    /** Счётчик likes_count в таблице-цели; для apps дублируем в старое поле likes. */
    suspend fun updateLikeCount(targetType: String, targetId: String, count: Int): Boolean =
        withContext(Dispatchers.IO) {
            val safe = count.coerceAtLeast(0)
            val payload = JSONObject().put("likes_count", safe).toString()
            val path = when (targetType) {
                "app" -> "/rest/v1/apps?id=eq.${enc(targetId)}"
                "post" -> "/rest/v1/posts?id=eq.${enc(targetId)}"
                "review" -> "/rest/v1/reviews?id=eq.${enc(targetId)}"
                "comment" -> "/rest/v1/comments?id=eq.${enc(targetId)}"
                else -> return@withContext false
            }
            if (targetType == "app") return@withContext updateLikes(targetId, safe)
            val (code, body) = request(path, "PATCH", payload)
            if (code in 200..299) return@withContext true
            val canRetry = code == 400 || code == 404 ||
                body.contains("PGRST204") || body.contains("likes_count") ||
                body.contains("column")
            if (canRetry) {
                // Нет likes_count — пробуем старое поле likes у постов/отзывов.
                val legacyColumn = if (targetType == "post" || targetType == "review") "likes" else ""
                if (legacyColumn.isNotBlank()) {
                    val legacy = JSONObject().put(legacyColumn, safe).toString()
                    val (retryCode, _) = request(path, "PATCH", legacy)
                    return@withContext retryCode in 200..299
                }
            }
            false
        }

    /** Отметка «Понравилось автору» у отзыва или комментария. */
    suspend fun updateLikedByAuthor(
        targetType: String,
        targetId: String,
        likedByAuthor: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val path = when (targetType) {
            "review" -> "/rest/v1/reviews?id=eq.${enc(targetId)}"
            "comment" -> "/rest/v1/comments?id=eq.${enc(targetId)}"
            else -> return@withContext false
        }
        val payload = JSONObject().put("liked_by_author", likedByAuthor).toString()
        val (code, _) = request(path, "PATCH", payload)
        code in 200..299
    }

    // ------------------------------------------------------------- комментарии

    /** Комментарии к посту или приложению (targetType: post | app). */
    suspend fun fetchComments(targetType: String, targetId: String): List<Comment> =
        withContext(Dispatchers.IO) {
            if (targetId.isBlank()) return@withContext emptyList()
            val (code, body) = request(
                "/rest/v1/comments?target_type=eq.${enc(targetType)}" +
                    "&target_id=eq.${enc(targetId)}" +
                    "&select=*&order=created_at.asc&limit=400",
                "GET"
            )
            if (code !in 200..299) return@withContext emptyList()
            val array = if (body.isBlank()) JSONArray() else JSONArray(body)
            val result = ArrayList<Comment>(array.length())
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                result.add(item.toComment())
            }
            result
        }

    /**
     * Сводка комментариев сразу для всей ленты: сколько всего и до трёх
     * последних авторов (для мини-аватарок в карточке поста).
     */
    suspend fun fetchCommentPreviews(
        postIds: List<String>
    ): Map<String, Pair<Int, List<Comment>>> = withContext(Dispatchers.IO) {
        val ids = postIds.filter { it.isNotBlank() }.distinct()
        if (ids.isEmpty()) return@withContext emptyMap()
        val list = ids.joinToString(",", prefix = "(", postfix = ")") { "\"$it\"" }
        val (code, body) = request(
            "/rest/v1/comments?target_type=eq.post" +
                "&target_id=in.${enc(list)}" +
                "&select=*&order=created_at.desc&limit=1000",
            "GET"
        )
        if (code !in 200..299) return@withContext emptyMap()
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val counters = HashMap<String, Int>(ids.size)
        val latest = HashMap<String, ArrayList<Comment>>(ids.size)
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val target = item.optString("target_id")
            if (target.isBlank()) continue
            counters[target] = (counters[target] ?: 0) + 1
            // Порядок desc: первые три строки и есть последние комментаторы.
            val bucket = latest.getOrPut(target) { ArrayList(3) }
            if (bucket.size < 3) bucket.add(item.toComment())
        }
        ids.associateWith { id -> (counters[id] ?: 0) to (latest[id] ?: emptyList()) }
    }

    suspend fun postComment(        targetType: String,
        targetId: String,
        userId: String,
        username: String,
        body: String,
        replyToId: String = "",
        replyToName: String = "",
        replyToText: String = ""
    ): Comment = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("target_type", targetType)
            put("target_id", targetId)
            put("user_id", userId)
            put("username", username)
            put("body", body)
            put("reply_to_id", replyToId)
            put("reply_to_name", replyToName)
            put("reply_to_text", replyToText)
        }
        val optional = listOf("reply_to_text", "reply_to_name", "reply_to_id")
        var response = request("/rest/v1/comments", "POST", payload.toString())
        var removed = 0
        while (response.first !in 200..299 && removed < optional.size) {
            val column = optional[removed]
            removed++
            if (!payload.has(column)) continue
            val canRetry = response.first == 400 || response.first == 404 ||
                response.second.contains("PGRST204") ||
                response.second.contains(column) ||
                response.second.contains("column") ||
                response.second.contains("schema cache")
            if (!canRetry) break
            payload.remove(column)
            response = request("/rest/v1/comments", "POST", payload.toString())
        }
        if (response.first !in 200..299) {
            if (response.first == 404 || response.second.contains("PGRST205")) {
                throw IOException("Таблица comments не создана. Выполните SQL из README в Supabase SQL Editor.")
            }
            throw IOException("Комментарий ($response.first): ${response.second.take(180)}")
        }
        val array = if (response.second.isBlank()) JSONArray() else JSONArray(response.second)
        if (array.length() == 0) {
            Comment(
                id = "local-${System.currentTimeMillis()}",
                targetType = targetType,
                targetId = targetId,
                userId = userId,
                username = username.ifBlank { "Пользователь" },
                body = body,
                replyToId = replyToId,
                replyToName = replyToName,
                replyToText = replyToText,
                createdAt = "",
                date = todayLabel()
            )
        } else {
            array.getJSONObject(0).toComment()
        }
    }

    // --------------------------------------------------------------- reviews

    suspend fun fetchAllReviews(): List<Review> = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/reviews?select=*&order=created_at.desc&limit=500",
            "GET"
        )
        if (code !in 200..299) throw IOException("Supabase $code: ${body.take(160)}")
        parseReviews(body)
    }

    suspend fun fetchReviews(appId: String): List<Review> = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/reviews?app_id=eq.${enc(appId)}&select=*&order=created_at.desc",
            "GET"
        )
        if (code !in 200..299) throw IOException("Supabase $code: ${body.take(160)}")
        parseReviews(body)
    }

    suspend fun postReview(appId: String, author: String, stars: Int, text: String): Review =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("app_id", appId)
                put("author", author)
                put("rating", stars.coerceIn(1, 5))
                put("comment", text)
            }
            val (code, body) = request("/rest/v1/reviews", "POST", payload.toString())
            if (code !in 200..299) throw IOException("Supabase $code: ${body.take(160)}")
            val array = if (body.isBlank()) JSONArray() else JSONArray(body)
            if (array.length() > 0) {
                array.getJSONObject(0).toReview(appId)
            } else {
                Review(
                    id = "local-${System.currentTimeMillis()}",
                    appId = appId,
                    author = author,
                    stars = stars.coerceIn(1, 5),
                    text = text,
                    date = todayLabel()
                )
            }
        }

    private fun parseReviews(body: String): List<Review> {
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = ArrayList<Review>(array.length())
        for (index in 0 until array.length()) {
            result.add(array.getJSONObject(index).toReview())
        }
        return result
    }

    // ------------------------------------------------------------------ news

    suspend fun fetchNews(): List<NewsItem> = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/news?select=id,title,content,media_url,media_type,category,created_at" +
                "&order=created_at.desc&limit=100",
            "GET"
        )
        if (code !in 200..299) {
            // Колонки category может ещё не быть — читаем без неё.
            val (fallbackCode, fallbackBody) = request(
                "/rest/v1/news?select=id,title,content,media_url,media_type,created_at" +
                    "&order=created_at.desc&limit=100",
                "GET"
            )
            if (fallbackCode !in 200..299) {
                throw IOException("Supabase $fallbackCode: ${fallbackBody.take(160)}")
            }
            return@withContext parseNews(fallbackBody)
        }
        parseNews(body)
    }

    suspend fun createNews(
        title: String,
        content: String,
        mediaUrl: String,
        mediaType: String,
        category: String
    ): NewsItem = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("title", title)
            put("content", content)
            put("media_url", mediaUrl)
            put("media_type", if (mediaType.equals("video", true)) "video" else "image")
            put("category", category.ifBlank { NewsCategories.DEFAULT })
        }
        val (code, body) = request("/rest/v1/news", "POST", payload.toString())
        if (code !in 200..299) {
            // Схема без category: публикуем без неё.
            if (body.contains("category")) {
                payload.remove("category")
                val (retryCode, retryBody) = request("/rest/v1/news", "POST", payload.toString())
                if (retryCode !in 200..299) throw IOException("Supabase $retryCode: ${retryBody.take(160)}")
                val retryArray = if (retryBody.isBlank()) JSONArray() else JSONArray(retryBody)
                if (retryArray.length() == 0) throw IOException("Сервер не вернул новость")
                return@withContext retryArray.getJSONObject(0).toNews()
            }
            throw IOException("Supabase $code: ${body.take(160)}")
        }
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        if (array.length() == 0) throw IOException("Сервер не вернул новость")
        array.getJSONObject(0).toNews()
    }

    private fun parseNews(body: String): List<NewsItem> {
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = ArrayList<NewsItem>(array.length())
        for (index in 0 until array.length()) {
            result.add(array.getJSONObject(index).toNews())
        }
        return result
    }

    // ----------------------------------------------------------------- posts

    suspend fun fetchPosts(limit: Int = 100): List<Post> = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/posts?select=*&order=created_at.desc&limit=$limit",
            "GET"
        )
        if (code !in 200..299) return@withContext emptyList()
        parsePosts(body)
    }

    suspend fun fetchPostsByUser(userId: String): List<Post> = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/posts?user_id=eq.${enc(userId)}&select=*&order=created_at.desc&limit=100",
            "GET"
        )
        if (code !in 200..299) return@withContext emptyList()
        parsePosts(body)
    }

    suspend fun createPost(
        userId: String,
        username: String,
        content: String,
        mediaUrl: String,
        mediaType: String
    ): Post = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("user_id", userId)
            put("username", username)
            put("content", content)
            put("media_url", mediaUrl)
            put("media_type", mediaType)
        }
        // Если в таблице нет какой-то необязательной колонки — убираем её и пробуем снова.
        val optional = listOf("media_type", "media_url", "username", "content")
        var response = request("/rest/v1/posts", "POST", payload.toString())
        var removed = 0
        while (response.first !in 200..299 && removed < optional.size) {
            val column = optional[removed]
            removed++
            if (!payload.has(column)) continue
            val canRetry = response.first == 400 ||
                response.first == 404 ||
                response.second.contains("PGRST204") ||
                response.second.contains(column) ||
                response.second.contains("column") ||
                response.second.contains("schema cache")
            if (!canRetry) break
            payload.remove(column)
            response = request("/rest/v1/posts", "POST", payload.toString())
        }
        if (response.first !in 200..299) {
            throw IOException(postsErrorMessage(response.first, response.second))
        }
        val array = if (response.second.isBlank()) JSONArray() else JSONArray(response.second)
        if (array.length() == 0) throw IOException("Сервер не вернул пост")
        array.getJSONObject(0).toPost()
    }

    suspend fun updatePost(
        postId: String,
        content: String,
        mediaUrl: String,
        mediaType: String
    ): Post? = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("content", content)
            put("media_url", mediaUrl)
            put("media_type", mediaType)
        }
        val (code, body) = request("/rest/v1/posts?id=eq.${enc(postId)}", "PATCH", payload.toString())
        if (code !in 200..299) throw IOException(postsErrorMessage(code, body))
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        if (array.length() == 0) null else array.getJSONObject(0).toPost()
    }

    suspend fun deletePost(postId: String): Boolean = withContext(Dispatchers.IO) {
        val (code, _) = request("/rest/v1/posts?id=eq.${enc(postId)}", "DELETE")
        code in 200..299
    }

    private fun parsePosts(body: String): List<Post> {
        val array = try {
            if (body.isBlank()) JSONArray() else JSONArray(body)
        } catch (t: Throwable) {
            throw IOException("Некорректный ответ Supabase: ${t.javaClass.simpleName}")
        }
        val result = ArrayList<Post>(array.length())
        for (index in 0 until array.length()) {
            try {
                val item = array.optJSONObject(index) ?: continue
                result.add(item.toPost())
            } catch (ignored: Throwable) {
                // одна битая запись не должна ронять всю ленту
            }
        }
        return result
    }

    private fun postsErrorMessage(code: Int, body: String): String = when {
        code == 404 || body.contains("PGRST205") ->
            "Таблица posts не создана. Выполните SQL из README в Supabase SQL Editor."
        body.contains("user_id") && body.contains("uuid") ->
            "Колонка posts.user_id должна быть text, а не uuid. Выполните SQL из README."
        body.contains("null value") ->
            "В таблице posts есть обязательное поле без значения. Выполните SQL из README."
        else -> "Не удалось опубликовать пост ($code): ${body.take(180)}"
    }

    // ------------------------------------------------------- личные сообщения

    /** Переписка с одним собеседником в обе стороны. */
    suspend fun fetchMessages(meId: String, peerId: String): List<DirectMessage> =
        withContext(Dispatchers.IO) {
            val or = "(and(sender_id.eq.$meId,recipient_id.eq.$peerId)," +
                "and(sender_id.eq.$peerId,recipient_id.eq.$meId))"
            val (code, body) = request(
                "/rest/v1/direct_messages?or=${enc(or)}&select=*&order=created_at.asc&limit=400",
                "GET"
            )
            if (code !in 200..299) throw IOException(messagesErrorMessage(code, body))
            parseMessages(body)
        }

    /** Все сообщения пользователя — для списка диалогов. */
    suspend fun fetchAllMyMessages(meId: String): List<DirectMessage> =
        withContext(Dispatchers.IO) {
            val or = "(sender_id.eq.$meId,recipient_id.eq.$meId)"
            val (code, body) = request(
                "/rest/v1/direct_messages?or=${enc(or)}&select=*&order=created_at.desc&limit=400",
                "GET"
            )
            if (code !in 200..299) throw IOException(messagesErrorMessage(code, body))
            parseMessages(body)
        }

    /** Поиск по словам в переписке пользователя (входящие и исходящие). */
    suspend fun searchMessages(meId: String, query: String): List<DirectMessage> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (meId.isBlank() || clean.length < 2) return@withContext emptyList()
            val pattern = "*${clean.replace("*", "")}*"
            val or = "(sender_id.eq.$meId,recipient_id.eq.$meId)"
            val (code, body) = request(
                "/rest/v1/direct_messages?or=${enc(or)}&body=ilike.${enc(pattern)}" +
                    "&select=*&order=created_at.desc&limit=40",
                "GET"
            )
            if (code !in 200..299) return@withContext emptyList()
            parseMessages(body)
        }

    /** Удаление своего сообщения: серверная политика решает окончательно. */
    suspend fun deleteMessage(id: String): Boolean = withContext(Dispatchers.IO) {
        if (id.isBlank() || id.startsWith("local-")) return@withContext false
        val (code, _) = request("/rest/v1/direct_messages?id=eq.${enc(id)}", "DELETE")
        code in 200..299
    }

    /** Поиск людей по нику (без @) — для поиска в мессенджере. */
    suspend fun searchProfiles(query: String): List<Profile> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val pattern = "*${clean.replace("*", "")}*"
        val presence = request(
            "/rest/v1/profiles?username=ilike.${enc(pattern)}" +
                "&select=$profileColumnsPresence&order=username.asc&limit=12",
            "GET"
        )
        val response = when {
            presence.first in 200..299 -> presence
            else -> {
                val modern = request(
                    "/rest/v1/profiles?username=ilike.${enc(pattern)}" +
                        "&select=$profileColumns&order=username.asc&limit=12",
                    "GET"
                )
                val noFrame = if (modern.first in 200..299) modern else {
                    request(
                        "/rest/v1/profiles?username=ilike.${enc(pattern)}" +
                            "&select=$profileColumnsNoFrame&order=username.asc&limit=12",
                        "GET"
                    )
                }
                if (noFrame.first in 200..299) noFrame else {
                    val base = request(
                        "/rest/v1/profiles?username=ilike.${enc(pattern)}" +
                            "&select=$profileColumnsBase&order=username.asc&limit=12",
                        "GET"
                    )
                    if (base.first in 200..299) base else {
                        request(
                            "/rest/v1/profiles?username=ilike.${enc(pattern)}" +
                                "&select=$profileColumnsMid&order=username.asc&limit=12",
                            "GET"
                        )
                    }
                }
            }
        }
        if (response.first !in 200..299) return@withContext emptyList()
        val array = if (response.second.isBlank()) JSONArray() else JSONArray(response.second)
        val result = ArrayList<Profile>(array.length())
        for (index in 0 until array.length()) {
            result.add(array.getJSONObject(index).toProfile())
        }
        result
    }

    suspend fun sendMessage(
        me: Profile,
        peer: Profile,
        text: String,
        mediaUrl: String = ""
    ): DirectMessage =
        withContext(Dispatchers.IO) {
            val basePayload = JSONObject().apply {
                put("sender_id", me.id)
                put("sender_name", me.username)
                put("recipient_id", peer.id)
                put("recipient_name", peer.username)
                put("body", text)
                if (mediaUrl.isNotBlank()) put("media_url", mediaUrl)
            }
            val payload = JSONObject(basePayload.toString()).put("is_read", false)
            var response = request("/rest/v1/direct_messages", "POST", payload.toString())
            // Старая схема без колонки is_read: повторяем запрос без неё,
            // сообщение всё равно считается непрочитанным по умолчанию.
            if (response.first !in 200..299 && looksLikeMissingReadColumn(response.second)) {
                response = request("/rest/v1/direct_messages", "POST", basePayload.toString())
            }
            val (code, body) = response
            if (code !in 200..299) throw IOException(messagesErrorMessage(code, body))
            val array = if (body.isBlank()) JSONArray() else JSONArray(body)
            if (array.length() == 0) {
                DirectMessage(
                    id = "local-${System.currentTimeMillis()}",
                    senderId = me.id,
                    senderName = me.username,
                    recipientId = peer.id,
                    recipientName = peer.username,
                    body = text,
                    createdAt = "",
                    date = todayLabel(),
                    mediaUrl = mediaUrl,
                    isRead = false
                )
            } else {
                array.getJSONObject(0).toDirectMessage()
            }
        }

    /** Отметить входящие сообщения прочитанными (is_read = true в Supabase).
     * Если колонки is_read ещё нет — тихо возвращаем false без падения. */
    suspend fun markMessagesRead(ids: List<String>): Boolean = withContext(Dispatchers.IO) {
        val clean = ids.filter { it.isNotBlank() && !it.startsWith("local-") }
        if (clean.isEmpty()) return@withContext true
        val list = clean.joinToString(",")
        val payload = JSONObject().put("is_read", true).toString()
        val (code, body) = request(
            "/rest/v1/direct_messages?id=in.${enc("($list)")}",
            "PATCH",
            payload
        )
        if (code in 200..299) return@withContext true
        if (looksLikeMissingReadColumn(body)) return@withContext false
        // Прочие ошибки сети/прав не должны ломать открытие чата.
        false
    }

    private fun looksLikeMissingReadColumn(body: String): Boolean {
        val lower = body.lowercase()
        return "is_read" in lower || "pgrst204" in lower
    }

    private fun parseMessages(body: String): List<DirectMessage> {
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = ArrayList<DirectMessage>(array.length())
        for (index in 0 until array.length()) {
            result.add(array.getJSONObject(index).toDirectMessage())
        }
        return result
    }

    private fun messagesErrorMessage(code: Int, body: String): String = when {
        code == 404 || body.contains("PGRST205") ->
            "Таблица direct_messages не создана. Выполните SQL из README."
        body.contains("media_url") ->
            "Добавьте колонку direct_messages.media_url — SQL есть в README."
        looksLikeMissingReadColumn(body) ->
            "Добавьте колонку direct_messages.is_read — SQL есть в README."
        else -> "Сообщения ($code): ${body.take(180)}"
    }

    // --------------------------------------------------------------- друзья

    /** Id всех, с кем текущий пользователь в друзьях (в любую сторону). */
    suspend fun fetchFriendIds(userId: String): Set<String> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext emptySet()
        val or = "(user_id.eq.$userId,friend_id.eq.$userId)"
        val (code, body) = request(
            "/rest/v1/friendships?or=${enc(or)}&select=user_id,friend_id&limit=1000",
            "GET"
        )
        if (code !in 200..299) throw IOException(friendsErrorMessage(code, body))
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = HashSet<String>(array.length())
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val a = item.optString("user_id")
            val b = item.optString("friend_id")
            if (a == userId && b.isNotBlank()) result.add(b)
            if (b == userId && a.isNotBlank()) result.add(a)
        }
        result
    }

    /** Есть ли уже связь дружбы между двумя пользователями. */
    suspend fun isFriend(userId: String, peerId: String): Boolean =
        withContext(Dispatchers.IO) {
            if (userId.isBlank() || peerId.isBlank() || userId == peerId) {
                return@withContext false
            }
            val or = "(and(user_id.eq.$userId,friend_id.eq.$peerId)," +
                "and(user_id.eq.$peerId,friend_id.eq.$userId))"
            val (code, body) = request(
                "/rest/v1/friendships?or=${enc(or)}&select=user_id&limit=1",
                "GET"
            )
            if (code !in 200..299) throw IOException(friendsErrorMessage(code, body))
            body.trim().let { it.startsWith("[") && it.length > 2 }
        }

    suspend fun addFriend(userId: String, friendId: String) = withContext(Dispatchers.IO) {
        if (userId.isBlank() || friendId.isBlank()) return@withContext
        val payload = JSONObject().apply {
            put("user_id", userId)
            put("friend_id", friendId)
        }
        val (code, body) = request(
            "/rest/v1/friendships?on_conflict=user_id,friend_id",
            "POST",
            payload.toString(),
            prefer = "resolution=ignore-duplicates,return=minimal"
        )
        if (code !in 200..299) throw IOException(friendsErrorMessage(code, body))
    }

    suspend fun removeFriend(userId: String, friendId: String) = withContext(Dispatchers.IO) {
        if (userId.isBlank() || friendId.isBlank()) return@withContext
        val or = "(and(user_id.eq.$userId,friend_id.eq.$friendId)," +
            "and(user_id.eq.$friendId,friend_id.eq.$userId))"
        val (code, body) = request(
            "/rest/v1/friendships?or=${enc(or)}",
            "DELETE",
            prefer = "return=minimal"
        )
        if (code !in 200..299) throw IOException(friendsErrorMessage(code, body))
    }

    private fun friendsErrorMessage(code: Int, body: String): String = when {
        code == 404 || body.contains("PGRST205") ->
            "Таблица friendships не создана. Выполните SQL из README."
        body.contains("user_id") && body.contains("uuid") ->
            "friendships.user_id и friend_id должны быть text. Выполните SQL из README."
        code == 401 || code == 403 ->
            "Нет доступа к friendships: включите RLS-политики из README."
        else -> "Друзья ($code): ${body.take(180)}"
    }

    // ------------------------------------------------------------- подписки

    /** Кого читает пользователь (follower_id -> following_id). */
    suspend fun fetchFollowingIds(userId: String): Set<String> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext emptySet()
        val (code, body) = request(
            "/rest/v1/follows?follower_id=eq.${enc(userId)}&select=following_id&limit=2000",
            "GET"
        )
        if (code !in 200..299) throw IOException(followsErrorMessage(code, body))
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = HashSet<String>(array.length())
        for (index in 0 until array.length()) {
            val id = array.optJSONObject(index)?.optString("following_id").orEmpty()
            if (id.isNotBlank()) result.add(id)
        }
        result
    }

    /** Кто читает пользователя. */
    suspend fun fetchFollowerIds(userId: String): Set<String> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext emptySet()
        val (code, body) = request(
            "/rest/v1/follows?following_id=eq.${enc(userId)}&select=follower_id&limit=2000",
            "GET"
        )
        if (code !in 200..299) throw IOException(followsErrorMessage(code, body))
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = HashSet<String>(array.length())
        for (index in 0 until array.length()) {
            val id = array.optJSONObject(index)?.optString("follower_id").orEmpty()
            if (id.isNotBlank()) result.add(id)
        }
        result
    }

    /** Счётчики профиля + взаимность подписки. Друзья = взаимные подписки. */
    suspend fun fetchSocialStats(meId: String, targetId: String): SocialStats =
        withContext(Dispatchers.IO) {
            if (targetId.isBlank()) return@withContext SocialStats()
            val followers = fetchFollowerIds(targetId)
            val following = fetchFollowingIds(targetId)
            val myFollowing = when {
                meId.isBlank() -> emptySet()
                meId == targetId -> following
                else -> fetchFollowingIds(meId)
            }
            val friends = followers.count { following.contains(it) }
            SocialStats(
                followers = followers.size,
                following = following.size,
                friends = friends,
                iFollow = myFollowing.contains(targetId),
                followsMe = followers.contains(meId)
            )
        }

    suspend fun follow(meId: String, targetId: String) = withContext(Dispatchers.IO) {
        if (meId.isBlank() || targetId.isBlank() || meId == targetId) return@withContext
        val payload = JSONObject().apply {
            put("follower_id", meId)
            put("following_id", targetId)
        }
        val (code, body) = request(
            "/rest/v1/follows?on_conflict=follower_id,following_id",
            "POST",
            payload.toString(),
            prefer = "resolution=ignore-duplicates,return=minimal"
        )
        if (code !in 200..299) throw IOException(followsErrorMessage(code, body))
    }

    suspend fun unfollow(meId: String, targetId: String) = withContext(Dispatchers.IO) {
        if (meId.isBlank() || targetId.isBlank()) return@withContext
        val (code, body) = request(
            "/rest/v1/follows?follower_id=eq.${enc(meId)}&following_id=eq.${enc(targetId)}",
            "DELETE",
            prefer = "return=minimal"
        )
        if (code !in 200..299) throw IOException(followsErrorMessage(code, body))
    }

    private fun followsErrorMessage(code: Int, body: String): String = when {
        code == 404 || body.contains("PGRST205") ->
            "Таблица follows не создана. Выполните SQL из README."
        code == 401 || code == 403 ->
            "Нет доступа к follows: включите RLS-политики из README."
        else -> "Подписки ($code): ${body.take(180)}"
    }

    // -------------------------------------------------------------- profiles

    private fun profileQuery(filter: String): Pair<Int, String> {
        // Сначала пробуем колонку last_seen_at; если её ещё нет в базе —
        // молча откатываемся на набор без неё, профиль всё равно загрузится.
        // Сначала пробуем и last_seen_at, и unlocked_winter_items; если
        // колонки ещё не добавлены в базе — откатываемся без ошибок.
        val withAdvent = request(
            "/rest/v1/profiles?$filter&select=$profileColumnsAdvent&limit=1",
            "GET"
        )
        if (withAdvent.first in 200..299) return withAdvent
        val withAt = request(
            "/rest/v1/profiles?$filter&select=$profileColumnsAt&limit=1",
            "GET"
        )
        if (withAt.first in 200..299) return withAt
        val unlocked = request(
            "/rest/v1/profiles?$filter&select=$profileColumnsUnlocked&limit=1",
            "GET"
        )
        if (unlocked.first in 200..299) return unlocked
        val presence = request(
            "/rest/v1/profiles?$filter&select=$profileColumnsPresence&limit=1",
            "GET"
        )
        if (presence.first in 200..299) return presence
        val modern = request("/rest/v1/profiles?$filter&select=$profileColumns&limit=1", "GET")
        if (modern.first in 200..299) return modern
        val noFrame = request("/rest/v1/profiles?$filter&select=$profileColumnsNoFrame&limit=1", "GET")
        if (noFrame.first in 200..299) return noFrame
        val base = request("/rest/v1/profiles?$filter&select=$profileColumnsBase&limit=1", "GET")
        if (base.first in 200..299) return base
        val mid = request("/rest/v1/profiles?$filter&select=$profileColumnsMid&limit=1", "GET")
        if (mid.first in 200..299) return mid
        return request("/rest/v1/profiles?$filter&select=$profileColumnsLegacy&limit=1", "GET")
    }

    /** Отметка активности: profiles.last_seen_at = сейчас (онлайн-статус). */
    suspend fun updateLastSeen(userId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext false
        val payload = JSONObject().apply {
            put("last_seen_at", java.time.Instant.now().toString())
        }
        val response = request(
            "/rest/v1/profiles?id=eq.${enc(userId)}",
            "PATCH",
            payload.toString()
        )
        response.first in 200..299
    }

    /** Баланс пользователя в profiles (колонки tokens и winter_tokens). */
    suspend fun fetchWallet(userId: String): UserWallet? = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext null
        val (code, body) = request(
            "/rest/v1/profiles?id=eq.${enc(userId)}&select=tokens,winter_tokens&limit=1",
            "GET"
        )
        if (code !in 200..299 || body.isBlank()) return@withContext null
        val array = runCatching { JSONArray(body) }.getOrNull() ?: return@withContext null
        val row = array.optJSONObject(0) ?: return@withContext null
        if (!row.has("tokens") && !row.has("winter_tokens")) return@withContext null
        UserWallet(
            tokens = row.optInt("tokens", 0).coerceAtLeast(0),
            winterTokens = row.optInt("winter_tokens", 0).coerceAtLeast(0)
        )
    }

    /** Сохраняет баланс пользователя в profiles. */
    suspend fun updateWallet(userId: String, tokens: Int, winterTokens: Int): Boolean =
        withContext(Dispatchers.IO) {
            if (userId.isBlank()) return@withContext false
            val payload = JSONObject().apply {
                put("tokens", tokens.coerceAtLeast(0))
                put("winter_tokens", winterTokens.coerceAtLeast(0))
            }
            val (code, _) = request(
                "/rest/v1/profiles?id=eq.${enc(userId)}",
                "PATCH",
                payload.toString(),
                prefer = "return=minimal"
            )
            code in 200..299
        }

    /**
     * Начисляет валюту пользователю в Supabase и возвращает новый баланс.
     * currency: "tokens" или "winter_tokens".
     */
    suspend fun addCurrencyToUser(userId: String, currency: String, amount: Int): UserWallet =
        withContext(Dispatchers.IO) {
            val wallet = fetchWallet(userId)
                ?: throw IOException("Не удалось прочитать баланс — примените SQL с колонками tokens и winter_tokens")
            val winter = currency.equals("winter_tokens", ignoreCase = true) ||
                currency.equals("winter", ignoreCase = true)
            val updated = if (winter) {
                wallet.copy(winterTokens = (wallet.winterTokens + amount).coerceAtLeast(0))
            } else {
                wallet.copy(tokens = (wallet.tokens + amount).coerceAtLeast(0))
            }
            val payload = JSONObject().apply {
                put("tokens", updated.tokens)
                put("winter_tokens", updated.winterTokens)
            }
            val (status, body) = request(
                "/rest/v1/profiles?id=eq.${enc(userId)}",
                "PATCH",
                payload.toString(),
                prefer = "return=minimal"
            )
            if (status !in 200..299) {
                throw IOException("Не удалось начислить ($status): ${body.take(180)}")
            }
            updated
        }

    suspend fun fetchProfile(id: String): Profile? = withContext(Dispatchers.IO) {
        val response = profileQuery("id=eq.${enc(id)}")
        if (response.first !in 200..299) return@withContext null
        val array = if (response.second.isBlank()) JSONArray() else JSONArray(response.second)
        if (array.length() == 0) null else array.getJSONObject(0).toProfile()
    }

    suspend fun fetchProfileByUsername(username: String): Profile? = withContext(Dispatchers.IO) {
        if (username.isBlank()) return@withContext null
        val response = profileQuery("username=eq.${enc(username)}")
        if (response.first !in 200..299) return@withContext null
        val array = if (response.second.isBlank()) JSONArray() else JSONArray(response.second)
        if (array.length() == 0) null else array.getJSONObject(0).toProfile()
    }

    // ---------------------------------------------------------------- аккаунт

    /** Проверка занятости ника при регистрации. */
    suspend fun usernameTaken(username: String): Boolean = withContext(Dispatchers.IO) {
        if (username.isBlank()) return@withContext false
        val (code, body) = request(
            "/rest/v1/profiles?username=eq.${enc(username)}&select=id&limit=1",
            "GET"
        )
        if (code !in 200..299) {
            throw IOException(accountErrorMessage(code, body))
        }
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        array.length() > 0
    }

    /** Вход: ник + хеш пароля. null — неверные данные. */

    /** Проверяет, занят ли @username другим пользователем. */
    suspend fun atUsernameTaken(atUsername: String, exceptId: String = ""): Boolean =
        withContext(Dispatchers.IO) {
            val clean = atUsername.trim().removePrefix("@").trim()
            if (clean.isBlank()) return@withContext false
            val filter = buildString {
                append("/rest/v1/profiles?at_username=eq.${enc(clean)}")
                if (exceptId.isNotBlank()) append("&id=neq.${enc(exceptId)}")
                append("&select=id&limit=1")
            }
            val (code, body) = request(filter, "GET")
            if (code !in 200..299) return@withContext false
            val array = runCatching { JSONArray(body) }.getOrNull() ?: return@withContext false
            array.length() > 0
        }

    suspend fun findAccount(username: String, passwordHash: String): Profile? =
        withContext(Dispatchers.IO) {
            if (username.isBlank() || passwordHash.isBlank()) return@withContext null
            val (code, body) = request(
                "/rest/v1/profiles?username=eq.${enc(username)}" +
                    "&password_hash=eq.${enc(passwordHash)}" +
                    "&select=$profileColumnsAuth&limit=1",
                "GET"
            )
            if (code !in 200..299) throw IOException(accountErrorMessage(code, body))
            val array = if (body.isBlank()) JSONArray() else JSONArray(body)
            if (array.length() == 0) null else array.getJSONObject(0).toProfile()
        }

    /** Регистрация: создаёт профиль с хешем пароля. */
    suspend fun createAccount(profile: Profile, passwordHash: String): Profile =
        withContext(Dispatchers.IO) {
            val payload = profilePayload(profile).apply {
                put("password_hash", passwordHash)
            }
            val optional = listOf(
                "advent_claimed_days",
                "at_username",
                "unlocked_winter_items",
                "selected_badges",
                "badges",
                "banner_color",
                "banner",
                "avatar_accessory",
                "avatar_frame",
                "ghost_frame",
                "rotate_avatar_shape",
                "avatar_shape"
            )
            var response = request(
                "/rest/v1/profiles",
                "POST",
                payload.toString(),
                prefer = "resolution=merge-duplicates,return=representation"
            )
            var removed = 0
            while (response.first !in 200..299 && removed < optional.size) {
                val column = optional[removed]
                removed++
                if (!payload.has(column)) continue
                val canRetry = response.first == 400 ||
                    response.first == 404 ||
                    response.second.contains("PGRST204") ||
                    response.second.contains(column) ||
                    response.second.contains("column") ||
                    response.second.contains("schema cache")
                if (!canRetry) break
                payload.remove(column)
                response = request(
                    "/rest/v1/profiles",
                    "POST",
                    payload.toString(),
                    prefer = "resolution=merge-duplicates,return=representation"
                )
            }
            val (code, body) = response
            if (code !in 200..299) {
                throw IOException(accountErrorMessage(code, body))
            }
            val array = if (body.isBlank()) JSONArray() else JSONArray(body)
            if (array.length() == 0) profile else array.getJSONObject(0).toProfile()
        }

    private fun accountErrorMessage(code: Int, body: String): String = when {
        body.contains("password_hash") ->
            "В Supabase нет колонки password_hash. Выполните SQL из README в SQL Editor."
        body.contains("profiles") && (code == 404 || body.contains("PGRST205")) ->
            "Таблица profiles не создана. Выполните SQL из README в Supabase SQL Editor."
        code == 409 || body.contains("duplicate key") ->
            "Этот никнейм уже занят. Придумайте другой."
        else -> "Supabase $code: ${body.take(180)}"
    }

    suspend fun fetchProfilesByUsernames(names: List<String>): Map<String, Profile> =
        withContext(Dispatchers.IO) {
            val clean = names.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(60)
            if (clean.isEmpty()) return@withContext emptyMap()
            val list = clean.joinToString(",", prefix = "(", postfix = ")") { "\"${it.replace("\"", "")}\"" }
            val presence = request(
                "/rest/v1/profiles?username=in.${enc(list)}&select=$profileColumnsPresence",
                "GET"
            )
            val modern = if (presence.first in 200..299) {
                presence
            } else {
                request(
                    "/rest/v1/profiles?username=in.${enc(list)}&select=$profileColumns",
                    "GET"
                )
            }
            val noFrame = if (modern.first in 200..299) {
                modern
            } else {
                request(
                    "/rest/v1/profiles?username=in.${enc(list)}&select=$profileColumnsNoFrame",
                    "GET"
                )
            }
            val base = if (noFrame.first in 200..299) {
                noFrame
            } else {
                request(
                    "/rest/v1/profiles?username=in.${enc(list)}&select=$profileColumnsBase",
                    "GET"
                )
            }
            val fallback = if (base.first in 200..299) {
                base
            } else {
                request("/rest/v1/profiles?username=in.${enc(list)}&select=$profileColumnsLegacy", "GET")
            }
            if (fallback.first !in 200..299) return@withContext emptyMap()
            val array = if (fallback.second.isBlank()) JSONArray() else JSONArray(fallback.second)
            val result = HashMap<String, Profile>()
            for (index in 0 until array.length()) {
                val profile = array.getJSONObject(index).toProfile()
                result[profile.username] = profile
            }
            result
        }

    suspend fun fetchProfilesByIds(ids: List<String>): Map<String, Profile> =
        withContext(Dispatchers.IO) {
            val clean = ids.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(60)
            if (clean.isEmpty()) return@withContext emptyMap()
            val list = clean.joinToString(",", prefix = "(", postfix = ")") { "\"${it.replace("\"", "")}\"" }
            // Обязательно тянем и last_seen_at: без него в диалогах и шапке
            // чата не работал бы зелёный кружок онлайна.
            val presence = request(
                "/rest/v1/profiles?id=in.${enc(list)}&select=$profileColumnsPresence",
                "GET"
            )
            val modern = if (presence.first in 200..299) {
                presence
            } else {
                request(
                    "/rest/v1/profiles?id=in.${enc(list)}&select=$profileColumns",
                    "GET"
                )
            }
            val noFrame = if (modern.first in 200..299) {
                modern
            } else {
                request(
                    "/rest/v1/profiles?id=in.${enc(list)}&select=$profileColumnsNoFrame",
                    "GET"
                )
            }
            val base = if (noFrame.first in 200..299) {
                noFrame
            } else {
                request(
                    "/rest/v1/profiles?id=in.${enc(list)}&select=$profileColumnsBase",
                    "GET"
                )
            }
            val fallback = if (base.first in 200..299) {
                base
            } else {
                request("/rest/v1/profiles?id=in.${enc(list)}&select=$profileColumnsLegacy", "GET")
            }
            if (fallback.first !in 200..299) return@withContext emptyMap()
            val array = if (fallback.second.isBlank()) JSONArray() else JSONArray(fallback.second)
            val result = HashMap<String, Profile>()
            for (index in 0 until array.length()) {
                val profile = array.getJSONObject(index).toProfile()
                result[profile.id] = profile
            }
            result
        }

    /** Общий набор полей профиля для вставки и обновления. */
    private fun profilePayload(profile: Profile): JSONObject {
        val badgesJson = JSONArray()
        profile.badges.forEach { badgesJson.put(it.id()) }
        val selectedJson = JSONArray()
        profile.selectedBadges.forEach { selectedJson.put(it.id()) }
        val winterJson = JSONArray()
        profile.unlockedWinterItems.sorted().forEach { winterJson.put(it) }
        val adventJson = JSONArray()
        profile.adventClaimedDays.sorted().forEach { adventJson.put(it) }
        return JSONObject().apply {
            put("id", profile.id)
            put("username", profile.username)
            if (profile.atUsername != null) put("at_username", profile.atUsername) else put("at_username", JSONObject.NULL)
            put("bio", profile.bio)
            // Локальный файл нельзя писать в базу: у других людей такого пути
            // нет. Пустая строка тем более не должна затирать облачную
            // аватарку. Просто не отправляем avatar_url — значение в базе
            // останется прежним (on conflict обновляются только переданные
            // колонки). Это ключевое условие, чтобы смена формы/подложки
            // не сбрасывала аватарку.
            // В profiles попадает только публичная HTTPS-ссылка с ?t=timestamp:
            // локальные file:///content:// пути бесполезны другим людям.
            publicHttpsAvatar(profile.avatarUrl)?.let { put("avatar_url", it) }
            put("avatar_shape", profile.shape.id)
            put("rotate_avatar_shape", profile.rotateAvatarShape)
            put("ghost_frame", profile.ghostFrame)
            put("avatar_frame", profile.avatarFrame)
            put("avatar_accessory", profile.avatarAccessory)
            put("banner", profile.banner.id)
            put("banner_color", profile.bannerColor)
            put("badges", badgesJson)
            put("selected_badges", selectedJson)
            // text[]: PostgREST принимает JSON-массив строк.
            put("unlocked_winter_items", winterJson)
            put("advent_claimed_days", adventJson)
        }
    }

    suspend fun upsertProfile(profile: Profile, passwordHash: String? = null): Profile =
        withContext(Dispatchers.IO) {
            val payload = profilePayload(profile)
            if (passwordHash != null) payload.put("password_hash", passwordHash)

            val optional = listOf(
                "advent_claimed_days",
                "at_username",
                "unlocked_winter_items",
                "password_hash",
                "selected_badges",
                "badges",
                "banner_color",
                "banner",
                "avatar_accessory",
                "avatar_frame",
                "ghost_frame",
                "rotate_avatar_shape",
                "avatar_shape"
            )

        var response = request(
            "/rest/v1/profiles",
            "POST",
            payload.toString(),
            prefer = "resolution=merge-duplicates,return=representation"
        )
        var removed = 0
        while (response.first !in 200..299 && removed < optional.size) {
            val column = optional[removed]
            removed++
            if (!payload.has(column)) continue
            val canRetry = response.first == 400 ||
                response.first == 404 ||
                response.second.contains("PGRST204") ||
                response.second.contains(column) ||
                response.second.contains("column") ||
                response.second.contains("schema cache")
            if (!canRetry) break
            payload.remove(column)
            response = request(
                "/rest/v1/profiles",
                "POST",
                payload.toString(),
                prefer = "resolution=merge-duplicates,return=representation"
            )
        }
        if (response.first !in 200..299) {
            throw IOException("Supabase ${response.first}: ${response.second.take(160)}")
        }
        val array = if (response.second.isBlank()) JSONArray() else JSONArray(response.second)
        if (array.length() == 0) profile else array.getJSONObject(0).toProfile()
    }

    /** Публичная HTTPS-ссылка Storage с обязательным ?t=timestamp для сброса кэша Coil. */
    private fun publicHttpsAvatar(raw: String): String? {
        val clean = raw.trim()
        if (!clean.startsWith("https://", ignoreCase = true)) return null
        if (clean.contains("t=")) return clean
        val separator = if (clean.contains("?")) "&" else "?"
        return "$clean${separator}t=${System.currentTimeMillis()}"
    }

    /**
     * Точечное обновление аватарки: PATCH только одной колонки.
     *
     * Возвращает HTTP-код и тело ответа Supabase REST, чтобы UI мог показать
     * пользователю код сервера при ошибке.
     */
    suspend fun updateAvatarUrl(userId: String, avatarUrl: String): Pair<Int, String> =
        withContext(Dispatchers.IO) {
            if (userId.isBlank()) return@withContext (400 to "Пустой id пользователя")
            // Никаких локальных путей: только публичная HTTPS-ссылка Storage.
            val clean = publicHttpsAvatar(avatarUrl)
                ?: return@withContext (400 to "Нужна публичная HTTPS-ссылка аватарки")
            val body = JSONObject().put("avatar_url", clean).toString()
            request(
                "/rest/v1/profiles?id=eq.${enc(userId)}",
                "PATCH",
                body,
                prefer = "return=minimal"
            )
        }

    /**
     * Сохраняет бейджи профиля (быстрая выдача с чужого профиля для !Ghastly).
     * Пишем сразу badges и selected_badges; если в базе ещё старая схема
     * без selected_badges, повторяем запрос только с badges.
     */
    suspend fun updateBadges(
        userId: String,
        badges: Set<BadgeKind>,
        selected: List<BadgeKind>
    ): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext false
        val badgesJson = JSONArray()
        badges.forEach { badgesJson.put(it.id()) }
        val selectedJson = JSONArray()
        selected.forEach { selectedJson.put(it.id()) }
        val payload = JSONObject()
            .put("badges", badgesJson)
            .put("selected_badges", selectedJson)
        val (code, body) = request(
            "/rest/v1/profiles?id=eq.${enc(userId)}",
            "PATCH",
            payload.toString(),
            prefer = "return=minimal"
        )
        if (code in 200..299) return@withContext true
        // Старая схема: колонки selected_badges может не быть.
        val canRetry = code == 400 || code == 404 ||
            body.contains("PGRST204") ||
            body.contains("selected_badges") ||
            body.contains("schema cache")
        if (!canRetry) return@withContext false
        val fallback = JSONObject().put("badges", badgesJson).toString()
        val retry = request(
            "/rest/v1/profiles?id=eq.${enc(userId)}",
            "PATCH",
            fallback,
            prefer = "return=minimal"
        )
        retry.first in 200..299
    }

    // --------------------------------------------------------------- reposts

    /** Проверяет, принадлежит ли строка reposts текущему пользователю. */
    private fun isMyRepostRow(obj: JSONObject, userId: String, authorName: String): Boolean {
        val ids = listOf(
            obj.optString("user_id"),
            obj.optString("author_id")
        ).map { it.trim() }.filter { it.isNotBlank() }
        if (userId.isNotBlank() && ids.any { it.equals(userId, ignoreCase = true) }) return true
        val cleanName = authorName.trim().removePrefix("@")
        if (cleanName.isNotBlank()) {
            val names = listOf(
                obj.optString("author_name"),
                obj.optString("user_name"),
                obj.optString("username")
            ).map { it.trim() }.filter { it.isNotBlank() }
            if (names.any { it.equals(cleanName, ignoreCase = true) }) return true
        }
        return false
    }

    /** Ключи вида «review:uuid» / «post:uuid» — что я уже репостнул. */
    suspend fun fetchRepostKeys(
        userId: String,
        authorName: String = ""
    ): Set<String> = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/reposts?select=*&order=created_at.desc&limit=500",
            "GET"
        )
        if (code !in 200..299) return@withContext emptySet()
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = HashSet<String>()
        for (index in 0 until array.length()) {
            val row = array.getJSONObject(index)
            if (!isMyRepostRow(row, userId, authorName)) continue
            val reviewId = row.optString("review_id")
            val postId = row.optString("post_id")
            if (reviewId.isNotBlank()) result.add(repostKey(RepostKind.REVIEW, reviewId))
            if (postId.isNotBlank()) result.add(repostKey(RepostKind.POST, postId))
        }
        result
    }

    suspend fun fetchReposts(
        userId: String,
        authorName: String = ""
    ): List<RepostItem> = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/reposts?select=*&order=created_at.desc&limit=500",
            "GET"
        )
        if (code !in 200..299) return@withContext emptyList()
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        if (array.length() == 0) return@withContext emptyList()

        data class Row(
            val id: String,
            val kind: RepostKind,
            val target: String,
            val note: String,
            val created: String
        )

        val rows = ArrayList<Row>(array.length())
        for (index in 0 until array.length()) {
            val obj = array.getJSONObject(index)
            if (!isMyRepostRow(obj, userId, authorName)) continue
            val reviewId = obj.optString("review_id")
            val postId = obj.optString("post_id")
            val note = obj.optString("note")
            when {
                reviewId.isNotBlank() -> rows.add(
                    Row(obj.optString("id"), RepostKind.REVIEW, reviewId, note, obj.optString("created_at"))
                )
                postId.isNotBlank() -> rows.add(
                    Row(obj.optString("id"), RepostKind.POST, postId, note, obj.optString("created_at"))
                )
            }
        }
        if (rows.isEmpty()) return@withContext emptyList()

        val reviewIds = rows.filter { it.kind == RepostKind.REVIEW }.map { it.target }.distinct()
        val postIds = rows.filter { it.kind == RepostKind.POST }.map { it.target }.distinct()

        val reviewsById = HashMap<String, Review>()
        if (reviewIds.isNotEmpty()) {
            val list = reviewIds.joinToString(",", prefix = "(", postfix = ")") { "\"$it\"" }
            val (rcode, rbody) = request(
                "/rest/v1/reviews?id=in.${enc(list)}&select=*",
                "GET"
            )
            if (rcode in 200..299) {
                val rarray = if (rbody.isBlank()) JSONArray() else JSONArray(rbody)
                for (index in 0 until rarray.length()) {
                    val review = rarray.getJSONObject(index).toReview()
                    reviewsById[review.id] = review
                }
            }
        }

        val postsById = HashMap<String, Post>()
        if (postIds.isNotEmpty()) {
            val list = postIds.joinToString(",", prefix = "(", postfix = ")") { "\"$it\"" }
            val (pcode, pbody) = request(
                "/rest/v1/posts?id=in.${enc(list)}&select=*",
                "GET"
            )
            if (pcode in 200..299) {
                val parray = if (pbody.isBlank()) JSONArray() else JSONArray(pbody)
                for (index in 0 until parray.length()) {
                    val post = parray.getJSONObject(index).toPost()
                    postsById[post.id] = post
                }
            }
        }

        val appIds = reviewsById.values.map { it.appId }.filter { it.isNotBlank() }.distinct()
        val appNames = HashMap<String, String>()
        if (appIds.isNotEmpty()) {
            val list = appIds.joinToString(",", prefix = "(", postfix = ")") { "\"$it\"" }
            val (acode, abody) = request("/rest/v1/apps?id=in.${enc(list)}&select=id,name", "GET")
            if (acode in 200..299) {
                val aarray = if (abody.isBlank()) JSONArray() else JSONArray(abody)
                for (index in 0 until aarray.length()) {
                    val obj = aarray.getJSONObject(index)
                    appNames[obj.optString("id")] = obj.optString("name")
                }
            }
        }

        val result = ArrayList<RepostItem>(rows.size)
        for (row in rows) {
            when (row.kind) {
                RepostKind.REVIEW -> {
                    val review = reviewsById[row.target] ?: continue
                    result.add(
                        RepostItem(
                            repostId = row.id,
                            kind = RepostKind.REVIEW,
                            targetId = row.target,
                            review = review,
                            note = row.note,
                            date = prettyDate(row.created),
                            appName = appNames[review.appId] ?: "Приложение"
                        )
                    )
                }
                RepostKind.POST -> {
                    val post = postsById[row.target] ?: continue
                    result.add(
                        RepostItem(
                            repostId = row.id,
                            kind = RepostKind.POST,
                            targetId = row.target,
                            post = post,
                            note = row.note,
                            date = prettyDate(row.created)
                        )
                    )
                }
            }
        }
        result
    }

    /**
     * Идемпотентный репост: id считается из (пользователь + цель),
     * поэтому второй такой же репост получает 409 и не создаёт дубль.
     */
    private fun repostId(userId: String, kind: RepostKind, targetId: String): String =
        UUID.nameUUIDFromBytes("repost|$userId|${kind.id}|$targetId".toByteArray(Charsets.UTF_8)).toString()

    /**
     * Результат записи репоста. Отдельный BLOCKED нужен, чтобы экран
     * не ругался ошибкой, когда сервер в принципе не принимает запись
     * (например, на таблице нет insert-политики RLS).
     */
    enum class RepostSave { SAVED, ALREADY, BLOCKED, FAILED }

    suspend fun addRepost(
        userId: String,
        kind: RepostKind,
        targetId: String,
        note: String = ""
    ): RepostSave = withContext(Dispatchers.IO) {
        // id считается из (пользователь + цель): второй такой же репост
        // получает 409 и не создаёт дубль.
        val payload = JSONObject().apply {
            put("id", repostId(userId, kind, targetId))
            put("user_id", userId)
            // Ровно одна цель в строке: либо отзыв, либо пост.
            if (kind == RepostKind.REVIEW) put("review_id", targetId) else put("post_id", targetId)
            put("note", note)
        }
        val (code, body) = request("/rest/v1/reposts", "POST", payload.toString())
        when {
            // 409 — строка уже есть (тот же id), это не ошибка.
            code in 200..299 || code == 409 -> RepostSave.SAVED
            // 401/403 и 42501 — RLS: запись запрещена на уровне таблицы.
            code == 401 || code == 403 || body.contains("42501") -> RepostSave.BLOCKED
            // 400 — обычно несовпадение схемы: пробуем без новых колонок.
            code == 400 -> {
                val minimal = JSONObject().apply {
                    put("user_id", userId)
                    if (kind == RepostKind.REVIEW) {
                        put("review_id", targetId)
                    } else {
                        put("post_id", targetId)
                    }
                }
                val (fallbackCode, fallbackBody) = request(
                    "/rest/v1/reposts",
                    "POST",
                    minimal.toString()
                )
                when {
                    fallbackCode in 200..299 || fallbackCode == 409 -> RepostSave.SAVED
                    fallbackCode == 401 || fallbackCode == 403 ||
                        fallbackBody.contains("42501") -> RepostSave.BLOCKED
                    else -> RepostSave.FAILED
                }
            }
            else -> RepostSave.FAILED
        }
    }

    suspend fun removeRepost(userId: String, kind: RepostKind, targetId: String): Boolean =
        withContext(Dispatchers.IO) {
            val filter = if (kind == RepostKind.REVIEW) {
                "review_id=eq.${enc(targetId)}"
            } else {
                "post_id=eq.${enc(targetId)}"
            }
            val (code, _) = request("/rest/v1/reposts?user_id=eq.${enc(userId)}&$filter", "DELETE")
            code in 200..299
        }

    suspend fun setRepostNote(
        userId: String,
        kind: RepostKind,
        targetId: String,
        note: String
    ): Boolean = withContext(Dispatchers.IO) {
        val filter = if (kind == RepostKind.REVIEW) {
            "review_id=eq.${enc(targetId)}"
        } else {
            "post_id=eq.${enc(targetId)}"
        }
        val payload = JSONObject().put("note", note).toString()
        val (code, _) = request(
            "/rest/v1/reposts?user_id=eq.${enc(userId)}&$filter",
            "PATCH",
            payload
        )
        code in 200..299
    }

    // --------------------------------------------------------------- storage

    /** Загрузка готового файла (сжатая аватарка, JPEG новости, скриншот). */
    suspend fun uploadFile(
        file: File,
        folder: String,
        mime: String,
        onProgress: (Int) -> Unit
    ): String = withContext(Dispatchers.IO) {
        withRetry {
            uploadOnce(
                objectPath = buildObjectPath(folder, file.name),
                mime = mime,
                size = file.length(),
                upsert = true,
                onProgress = onProgress,
                open = { file.inputStream() }
            )
        }
    }

    /** Загрузка выбранного файла напрямую из content:// (видео, APK, фото). */
    suspend fun uploadUri(
        context: Context,
        uri: Uri,
        fileName: String,
        folder: String,
        mime: String,
        onProgress: (Int) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val size = try {
            resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        } catch (e: Exception) {
            -1L
        }
        withRetry {
            uploadOnce(
                objectPath = buildObjectPath(folder, fileName),
                mime = mime,
                size = size,
                upsert = true,
                onProgress = onProgress,
                open = {
                    resolver.openInputStream(uri)
                        ?: throw IOException("Не удалось прочитать файл")
                }
            )
        }
    }

    /**
     * Загрузка сжатого изображения из памяти (40–100 КБ вместо мегабайт).
     *
     * Первый запрос сразу после возврата из системной галереи часто падает
     * с «Software caused connection abort» — поэтому две попытки с паузой
     * 500 мс: вторая идёт уже на свежем сокете и обычно проходит.
     */
    suspend fun uploadImageBytes(
        objectPath: String,
        bytes: ByteArray,
        mime: String = "image/jpeg",
        upsert: Boolean = true,
        attempts: Int = 2,
        onProgress: (Int) -> Unit = {}
    ): String = withContext(Dispatchers.IO) {
        if (bytes.isEmpty()) throw IOException("Пустой файл")
        withRetry(attempts) {
            uploadOnce(
                objectPath = objectPath,
                mime = mime,
                size = bytes.size.toLong(),
                upsert = upsert,
                onProgress = onProgress,
                open = { ByteArrayInputStream(bytes) }
            )
        }
    }

    /**
     * Реальная загрузка JPEG аватарки в отдельный публичный бакет `avatars`.
     *
     * POST /storage/v1/object/avatars/${userId}_${System.currentTimeMillis()}.jpg
     * После успеха возвращает публичную ссылку с ?t=timestamp.
     */
    suspend fun uploadAvatarJpeg(
        userId: String,
        bytes: ByteArray,
        attempts: Int = 3,
        onProgress: (Int) -> Unit = {}
    ): String = withContext(Dispatchers.IO) {
        if (userId.isBlank()) throw IOException("Неизвестный id пользователя")
        if (bytes.isEmpty()) throw IOException("Пустой файл")
        val fileName = "${userId}_${System.currentTimeMillis()}.jpg"
        val publicUrl = withRetry(attempts) {
            uploadOnce(
                bucket = "avatars",
                objectPath = fileName,
                mime = "image/jpeg",
                size = bytes.size.toLong(),
                upsert = true,
                onProgress = onProgress,
                open = { ByteArrayInputStream(bytes) }
            )
        }
        "$publicUrl?t=${System.currentTimeMillis()}"
    }

    /** Папка + уникальное имя файла, как раньше: folder/время-имя.ext */
    private fun buildObjectPath(folder: String, fileName: String): String {
        val safeName = fileName
            .replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .trim('_')
            .ifBlank { "file.bin" }
        val objectName = "${System.currentTimeMillis()}-$safeName"
        return if (folder.isBlank()) objectName else "$folder/$objectName"
    }

    /** Повтор запроса: соединение после галереи часто уже «мёртвое». */
    private suspend fun withRetry(attempts: Int = 2, block: () -> String): String {
        val tries = attempts.coerceIn(1, 4)
        var last: Throwable? = null
        for (attempt in 0 until tries) {
            try {
                return block()
            } catch (t: Throwable) {
                last = t
                // Чуть большая пауза на каждой попытке: сразу после галереи
                // DNS/сеть бывают ещё не готовы и дают «нет доступа к интернету».
                if (attempt < tries - 1) delay(600L * (attempt + 1))
            }
        }
        throw IOException(storageErrorMessage(last), last)
    }

    /** Понятный текст вместо «Software caused connection abort». */
    private fun storageErrorMessage(error: Throwable?): String {
        val message = error?.message.orEmpty()
        return when {
            message.contains("Bucket apks", ignoreCase = true) -> message
            message.contains("abort", ignoreCase = true) ||
                message.contains("reset", ignoreCase = true) ||
                message.contains("broken pipe", ignoreCase = true) ||
                message.contains("EPIPE", ignoreCase = true) ||
                message.contains("closed", ignoreCase = true) ->
                "соединение оборвалось. Проверьте интернет и попробуйте ещё раз"
            error is java.net.SocketTimeoutException ||
                message.contains("timed out", ignoreCase = true) ->
                "сервер не ответил вовремя. Проверьте интернет и повторите"
            error is java.net.UnknownHostException ||
                message.contains("Unable to resolve host", ignoreCase = true) ->
                "нет доступа к интернету"
            message.isNotBlank() -> message
            else -> "неизвестная ошибка сети"
        }
    }

    private fun uploadOnce(
        bucket: String = "apks",
        objectPath: String,
        mime: String,
        size: Long,
        upsert: Boolean,
        onProgress: (Int) -> Unit,
        open: () -> InputStream
    ): String {
        if (!isConfigured) throw IOException("Supabase не настроен")

        val safeBucket = bucket.trim().trim('/').ifBlank { "apks" }
        val encodedBucket = Uri.encode(safeBucket)
        val encoded = objectPath.split("/").joinToString("/") { Uri.encode(it) }
        val downloadUrl = "$base/storage/v1/object/public/$encodedBucket/$encoded"

        val connection = URL("$base/storage/v1/object/$encodedBucket/$encoded")
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 30_000
            connection.readTimeout = 60_000
            connection.doOutput = true
            connection.setRequestProperty("apikey", key)
            connection.setRequestProperty("Authorization", "Bearer $key")
            connection.setRequestProperty("Content-Type", mime)
            connection.setRequestProperty("x-upsert", if (upsert) "true" else "false")
            connection.setRequestProperty("cache-control", "3600")
            // Не берём сокет из keep-alive пула: после долгой паузы (галерея,
            // камера) он часто уже закрыт сервером — отсюда connection abort.
            connection.setRequestProperty("Connection", "close")

            if (size > 0) {
                connection.setFixedLengthStreamingMode(size)
            } else {
                connection.setChunkedStreamingMode(128 * 1024)
            }

            var written = 0L
            var lastPercent = -1
            open().use { input ->
                connection.outputStream.use { output ->
                    val buffer = ByteArray(128 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        written += read
                        if (size > 0) {
                            val percent = ((written * 100) / size).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                }
            }

            val code = connection.responseCode
            val text = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: ""
            if (code !in 200..299) {
                val details = text.take(160).ifBlank { "пустой ответ сервера" }
                val hint = if (code == 404) {
                    " (проверьте бакет $safeBucket в Supabase Storage и его политики)"
                } else {
                    ""
                }
                throw IOException("Storage POST $code: $details$hint")
            }

            onProgress(100)
            return downloadUrl
        } finally {
            connection.disconnect()
        }
    }

    // ------------------------------------------------------------------ подарки

    /** Полученные подарки пользователя из таблицы user_gifts. */
    suspend fun fetchUserGifts(receiverId: String): List<UserGift> =
        withContext(Dispatchers.IO) {
            if (receiverId.isBlank()) return@withContext emptyList()
            val (code, body) = request(
                "/rest/v1/user_gifts?receiver_id=eq.${enc(receiverId)}" +
                    "&select=*&order=created_at.desc&limit=300",
                "GET"
            )
            if (code !in 200..299) return@withContext emptyList()
            val array = if (body.isBlank()) JSONArray() else JSONArray(body)
            val result = ArrayList<UserGift>(array.length())
            for (index in 0 until array.length()) {
                val row = array.optJSONObject(index) ?: continue
                val id = row.optString("id")
                val giftId = row.optString("gift_id")
                val receiver = row.optString("receiver_id")
                if (id.isBlank() || giftId.isBlank() || receiver.isBlank()) continue
                result += UserGift(
                    id = id,
                    gift_id = giftId,
                    sender_id = row.optString("sender_id"),
                    sender_avatar = row.optString("sender_avatar"),
                    sender_name = row.optString("sender_name"),
                    receiver_id = receiver,
                    message = row.optString("message"),
                    created_at = row.optString("created_at")
                )
            }
            result
        }

    /** Сохраняет отправленный/купленный подарок в user_gifts. */
    suspend fun insertUserGift(gift: UserGift): Boolean = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("id", gift.id)
            put("gift_id", gift.gift_id)
            put("sender_id", gift.sender_id)
            put("sender_avatar", gift.sender_avatar)
            put("sender_name", gift.sender_name)
            put("receiver_id", gift.receiver_id)
            put("message", gift.message)
            put("created_at", gift.created_at)
        }
        val (code, body) = request(
            "/rest/v1/user_gifts",
            "POST",
            payload.toString(),
            prefer = "return=minimal"
        )
        if (code in 200..299) return@withContext true
        throw IOException("user_gifts ($code): ${body.take(180)}")
    }

    /** Удаляет проданный подарок из коллекции. */
    suspend fun deleteUserGift(giftId: String): Boolean = withContext(Dispatchers.IO) {
        val clean = giftId.trim()
        if (clean.isBlank()) return@withContext false
        val (code, _) = request(
            "/rest/v1/user_gifts?id=eq.${enc(clean)}",
            "DELETE"
        )
        code in 200..299
    }

    // ------------------------------------------------------------------ HTTP

    private fun request(
        path: String,
        method: String,
        body: String? = null,
        prefer: String = "return=representation"
    ): Pair<Int, String> {
        val connection = URL(base + path).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = method
            connection.connectTimeout = 30_000
            connection.readTimeout = 60_000
            connection.setRequestProperty("apikey", key)
            connection.setRequestProperty("Authorization", "Bearer $key")
            connection.setRequestProperty("Accept", "application/json")
            if (body != null) {
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.setRequestProperty("Prefer", prefer)
                connection.doOutput = true
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            code to text
        } finally {
            connection.disconnect()
        }
    }

    // ---------------------------------------------------------------- parsing

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    /** Массив Supabase, строка «{a,b}» или текст с новой строки -> список. */
    private fun parseStringList(value: Any?): List<String> = when (value) {
        null -> emptyList()
        is JSONArray -> {
            val result = ArrayList<String>(value.length())
            for (index in 0 until value.length()) {
                val item = value.optString(index).trim()
                if (item.isNotEmpty()) result.add(item)
            }
            result
        }
        is String -> {
            val raw = value.trim()
            when {
                raw.isEmpty() -> emptyList()
                raw.startsWith("{") && raw.endsWith("}") -> raw
                    .removePrefix("{")
                    .removeSuffix("}")
                    .split(',')
                    .map { it.trim().trim('"') }
                    .filter { it.isNotEmpty() }
                else -> raw.split('\n', ',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            }
        }
        else -> emptyList()
    }

    /** likes_count — новый счётчик; likes — старое поле для совместимости. */
    private fun JSONObject.likeCount(): Int =
        if (has("likes_count") && optInt("likes_count", 0) > 0) {
            optInt("likes_count", 0)
        } else {
            optInt("likes", optInt("likes_count", 0))
        }

    private fun JSONObject.toReview(appIdFallback: String = ""): Review {
        val rawId = optString("id")
        val createdAt = optString("created_at")
        val appId = optString("app_id").ifBlank { appIdFallback }
        val stars = optInt("rating", optInt("stars", 5)).coerceIn(1, 5)
        val text = optString("comment").ifBlank { optString("text") }
        return Review(
            id = rawId.ifBlank { "local-$createdAt-${text.hashCode()}" },
            appId = appId,
            author = optString("author").ifBlank { "Аноним" },
            stars = stars,
            text = text,
            date = prettyDate(createdAt),
            initialLikes = likeCount(),
            initialLikedByAuthor = optBoolean("liked_by_author", false),
            createdAt = createdAt
        )
    }

    private fun JSONObject.toComment(): Comment {
        val createdAt = optString("created_at")
        val body = optString("body").ifBlank { optString("text") }
        return Comment(
            id = optString("id").ifBlank { "local-${createdAt.hashCode()}-${body.hashCode()}" },
            targetType = optString("target_type"),
            targetId = optString("target_id"),
            userId = optString("user_id"),
            username = optString("username").ifBlank { "Пользователь" },
            body = body,
            replyToId = optString("reply_to_id"),
            replyToName = optString("reply_to_name"),
            replyToText = optString("reply_to_text"),
            createdAt = createdAt,
            date = prettyDateTime(createdAt),
            initialLikes = likeCount(),
            initialLikedByAuthor = optBoolean("liked_by_author", false)
        )
    }

    private fun JSONObject.toStoreApp(): StoreApp = StoreApp(
        id = optString("id").ifBlank { "local-${System.currentTimeMillis()}" },
        name = optString("name").ifBlank { "Без названия" },
        kind = StoreKind.from(optString("kind")),
        version = optString("version").ifBlank { "1.0.0" },
        description = optString("description"),
        iconUrl = optString("icon_url"),
        apkUrl = optString("apk_url"),
        discordUrl = optString("discord_url"),
        initialLikes = if (has("likes_count") && optInt("likes_count", 0) > 0) {
            optInt("likes_count", 0)
        } else {
            optInt("likes", optInt("likes_count", 0))
        },
        status = AppStatus.from(optString("status")),
        screenshots = parseStringList(opt("screenshots")),
        tags = parseStringList(opt("tags")),
        sizeMb = optDouble("size_mb", 0.0).toFloat(),
        ageRating = optString("age_rating").ifBlank { "12+" },
        downloads = optInt("downloads", 0),
        developerId = optString("developer_id"),
        developerName = optString("developer_name"),
        official = optBoolean("is_official", false) || optString("id") == OFFICIAL_APP_ID,
        authorBadge = optString("author_badge"),
        isThirdParty = optBoolean("is_third_party", false),
        createdAt = optString("created_at"),
        authorId = optString("author_id"),
        isCreatorApp = optBoolean("is_creator_app", false) ||
            optString("id") == OFFICIAL_APP_ID ||
            isOwnerName(optString("developer_name")),
        cardColor = CardColor.from(optString("card_color")),
        winterTheme = WinterTheme.from(optString("winter_theme")),
        moderationStatus = ModerationStatus.from(optString("moderation_status")),
        whatsNew = optString("whats_new").ifBlank { optString("whatsNew") },
        comingSoon = optBoolean("coming_soon", false)
    )

    private fun JSONObject.toNotification(): AppNotification =
        AppNotification(
            id = optString("id").ifBlank { "local-${System.currentTimeMillis()}" },
            userId = optString("user_id"),
            title = optString("title").ifBlank { "Уведомление" },
            body = optString("body"),
            appId = optString("app_id"),
            appName = optString("app_name"),
            kind = optString("kind").ifBlank { "info" },
            isRead = optBoolean("is_read", false),
            createdAt = optString("created_at")
        )

    private fun JSONObject.toNews(): NewsItem {
        val createdAt = optString("created_at")
        return NewsItem(
            id = optString("id").ifBlank { "local-${createdAt.hashCode()}" },
            title = optString("title").ifBlank { "Без заголовка" },
            content = optString("content"),
            mediaUrl = optString("media_url"),
            mediaType = optString("media_type").ifBlank { "image" },
            date = prettyDateTime(createdAt),
            createdAt = createdAt,
            category = optString("category").ifBlank { NewsCategories.DEFAULT }
        )
    }

    private fun JSONObject.toPost(): Post {
        val createdAt = optString("created_at")
        return Post(
            id = optString("id").ifBlank { "local-${createdAt.hashCode()}-${optString("content").hashCode()}" },
            userId = optString("user_id"),
            username = optString("username").ifBlank { "Пользователь" },
            content = optString("content"),
            mediaUrl = optString("media_url"),
            mediaType = optString("media_type"),
            date = prettyDateTime(createdAt),
            createdAt = createdAt,
            initialLikes = likeCount()
        )
    }

    private fun JSONObject.toDirectMessage(): DirectMessage {
        val createdAt = optString("created_at")
        return DirectMessage(
            id = optString("id").ifBlank { "local-${createdAt.hashCode()}" },
            senderId = optString("sender_id"),
            senderName = optString("sender_name").ifBlank { "Пользователь" },
            recipientId = optString("recipient_id"),
            recipientName = optString("recipient_name"),
            body = optString("body"),
            createdAt = createdAt,
            date = prettyDateTime(createdAt),
            mediaUrl = optString("media_url"),
            // Колонка is_read может отсутствовать в старой схеме — тогда
            // optBoolean вернёт false и запросы продолжат работать.
            isRead = optBoolean("is_read", false)
        )
    }

    private fun JSONObject.toProfile(): Profile {
        val atUsername = if (isNull("at_username")) {
            null
        } else {
            optString("at_username").trim().takeIf { it.isNotEmpty() }
        }
        return Profile(
        id = optString("id"),
        username = optString("username"),
        atUsername = atUsername,
        bio = optString("bio"),
        avatarUrl = optString("avatar_url").trim(),
        shape = AvatarShapeKind.from(optString("avatar_shape")),
        rotateAvatarShape = optBoolean("rotate_avatar_shape", false),
        ghostFrame = optBoolean("ghost_frame", false),
        avatarFrame = optString("avatar_frame").trim(),
        avatarAccessory = optString("avatar_accessory").trim(),
        banner = BannerStyle.from(optString("banner")),
        bannerColor = optLong("banner_color", 0L),
        badges = BadgeKind.fromList(parseStringList(opt("badges")).joinToString(",")).toSet(),
        selectedBadges = BadgeKind.fromList(
            parseStringList(opt("selected_badges")).joinToString(",")
        ),
        lastSeenAt = optString("last_seen_at").trim(),
        unlockedWinterItems = parseStringList(opt("unlocked_winter_items")).toSet(),
        adventClaimedDays = parseStringList(opt("advent_claimed_days")).toSet()
        )
    }
}
