package com.ghastlystore.app

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Минимальный клиент Supabase REST + Storage без тяжёлых SDK:
 * HttpURLConnection, org.json и корутины на Dispatchers.IO.
 */
class SupabaseClient(baseUrl: String, anonKey: String) {

    private val base = baseUrl.trim().trimEnd('/')
    private val key = anonKey.trim()

    val isConfigured: Boolean = base.startsWith("https://") && key.isNotBlank()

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

    suspend fun createApp(
        name: String,
        category: String,
        version: String,
        description: String,
        iconUrl: String,
        apkUrl: String,
        discordUrl: String
    ): StoreApp = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("name", name)
            put("category", category)
            put("version", version)
            put("description", description)
            put("icon_url", iconUrl)
            put("apk_url", apkUrl)
            put("discord_url", discordUrl)
        }
        val (code, body) = request("/rest/v1/apps", "POST", payload.toString())
        if (code !in 200..299) throw IOException("Supabase $code: ${body.take(160)}")
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        if (array.length() == 0) throw IOException("Сервер не вернул приложение")
        array.getJSONObject(0).toStoreApp()
    }

    suspend fun updateLikes(appId: String, likes: Int): Boolean = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("likes", likes.coerceAtLeast(0)).toString()
        val (code, _) = request("/rest/v1/apps?id=eq.${enc(appId)}", "PATCH", payload)
        code in 200..299
    }

    // --------------------------------------------------------------- reviews

    suspend fun fetchAllReviews(): List<Review> = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/reviews?select=id,app_id,author,rating,comment,created_at" +
                "&order=created_at.desc&limit=500",
            "GET"
        )
        if (code !in 200..299) throw IOException("Supabase $code: ${body.take(160)}")
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = ArrayList<Review>(array.length())
        for (index in 0 until array.length()) {
            result.add(array.getJSONObject(index).toReview())
        }
        result
    }

    suspend fun fetchReviews(appId: String): List<Review> = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/reviews?app_id=eq.${enc(appId)}&order=created_at.desc" +
                "&select=id,app_id,author,rating,comment,created_at",
            "GET"
        )
        if (code !in 200..299) throw IOException("Supabase $code: ${body.take(160)}")
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = ArrayList<Review>(array.length())
        for (index in 0 until array.length()) {
            result.add(array.getJSONObject(index).toReview())
        }
        result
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

    // ------------------------------------------------------------------ news

    suspend fun fetchNews(): List<NewsItem> = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/news?select=id,title,content,media_url,media_type,created_at" +
                "&order=created_at.desc&limit=100",
            "GET"
        )
        if (code !in 200..299) throw IOException("Supabase $code: ${body.take(160)}")
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = ArrayList<NewsItem>(array.length())
        for (index in 0 until array.length()) {
            result.add(array.getJSONObject(index).toNews())
        }
        result
    }

    suspend fun createNews(
        title: String,
        content: String,
        mediaUrl: String,
        mediaType: String
    ): NewsItem = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("title", title)
            put("content", content)
            put("media_url", mediaUrl)
            put("media_type", if (mediaType.equals("video", true)) "video" else "image")
        }
        val (code, body) = request("/rest/v1/news", "POST", payload.toString())
        if (code !in 200..299) throw IOException("Supabase $code: ${body.take(160)}")
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        if (array.length() == 0) throw IOException("Сервер не вернул новость")
        array.getJSONObject(0).toNews()
    }

    // -------------------------------------------------------------- profiles

    suspend fun fetchProfile(id: String): Profile? = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/profiles?id=eq.${enc(id)}&select=id,username,bio,avatar_url,cookie_shape&limit=1",
            "GET"
        )
        if (code !in 200..299) return@withContext null
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        if (array.length() == 0) null else array.getJSONObject(0).toProfile()
    }

    suspend fun fetchProfileByUsername(username: String): Profile? = withContext(Dispatchers.IO) {
        if (username.isBlank()) return@withContext null
        val (code, body) = request(
            "/rest/v1/profiles?username=eq.${enc(username)}" +
                "&select=id,username,bio,avatar_url,cookie_shape&limit=1",
            "GET"
        )
        if (code !in 200..299) return@withContext null
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        if (array.length() == 0) null else array.getJSONObject(0).toProfile()
    }

    suspend fun fetchProfilesByUsernames(names: List<String>): Map<String, Profile> =
        withContext(Dispatchers.IO) {
            val clean = names.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(60)
            if (clean.isEmpty()) return@withContext emptyMap()
            val list = clean.joinToString(",", prefix = "(", postfix = ")") { "\"${it.replace("\"", "")}\"" }
            val (code, body) = request(
                "/rest/v1/profiles?username=in.${enc(list)}" +
                    "&select=id,username,bio,avatar_url,cookie_shape",
                "GET"
            )
            if (code !in 200..299) return@withContext emptyMap()
            val array = if (body.isBlank()) JSONArray() else JSONArray(body)
            val result = HashMap<String, Profile>()
            for (index in 0 until array.length()) {
                val profile = array.getJSONObject(index).toProfile()
                result[profile.username] = profile
            }
            result
        }

    suspend fun upsertProfile(profile: Profile): Profile = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("id", profile.id)
            put("username", profile.username)
            put("bio", profile.bio)
            put("avatar_url", profile.avatarUrl)
            put("cookie_shape", profile.cookieShape)
        }
        val (code, body) = request(
            "/rest/v1/profiles",
            "POST",
            payload.toString(),
            prefer = "resolution=merge-duplicates,return=representation"
        )
        if (code !in 200..299) throw IOException("Supabase $code: ${body.take(160)}")
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        if (array.length() == 0) profile else array.getJSONObject(0).toProfile()
    }

    // --------------------------------------------------------------- reposts

    suspend fun fetchRepostIds(userId: String): Set<String> = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/reposts?user_id=eq.${enc(userId)}&select=review_id&limit=300",
            "GET"
        )
        if (code !in 200..299) return@withContext emptySet()
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        val result = HashSet<String>()
        for (index in 0 until array.length()) {
            val id = array.getJSONObject(index).optString("review_id")
            if (id.isNotBlank()) result.add(id)
        }
        result
    }

    suspend fun fetchReposts(userId: String): List<RepostItem> = withContext(Dispatchers.IO) {
        val (code, body) = request(
            "/rest/v1/reposts?user_id=eq.${enc(userId)}" +
                "&select=id,review_id,created_at&order=created_at.desc&limit=100",
            "GET"
        )
        if (code !in 200..299) return@withContext emptyList()
        val array = if (body.isBlank()) JSONArray() else JSONArray(body)
        if (array.length() == 0) return@withContext emptyList()

        val repostRows = ArrayList<Triple<String, String, String>>(array.length())
        for (index in 0 until array.length()) {
            val row = array.getJSONObject(index)
            repostRows.add(
                Triple(
                    row.optString("id"),
                    row.optString("review_id"),
                    row.optString("created_at")
                )
            )
        }

        val reviewIds = repostRows.map { it.second }.filter { it.isNotBlank() }.distinct()
        if (reviewIds.isEmpty()) return@withContext emptyList()
        val reviewList = reviewIds.joinToString(",", prefix = "(", postfix = ")") { "\"$it\"" }
        val (rcode, rbody) = request(
            "/rest/v1/reviews?id=in.${enc(reviewList)}" +
                "&select=id,app_id,author,rating,comment,created_at",
            "GET"
        )
        if (rcode !in 200..299) return@withContext emptyList()
        val rarray = if (rbody.isBlank()) JSONArray() else JSONArray(rbody)
        val reviewsById = HashMap<String, Review>()
        for (index in 0 until rarray.length()) {
            val review = rarray.getJSONObject(index).toReview()
            reviewsById[review.id] = review
        }

        val appIds = reviewsById.values.map { it.appId }.filter { it.isNotBlank() }.distinct()
        val appNames = HashMap<String, String>()
        if (appIds.isNotEmpty()) {
            val appList = appIds.joinToString(",", prefix = "(", postfix = ")") { "\"$it\"" }
            val (acode, abody) = request(
                "/rest/v1/apps?id=in.${enc(appList)}&select=id,name",
                "GET"
            )
            if (acode in 200..299) {
                val aarray = if (abody.isBlank()) JSONArray() else JSONArray(abody)
                for (index in 0 until aarray.length()) {
                    val obj = aarray.getJSONObject(index)
                    appNames[obj.optString("id")] = obj.optString("name")
                }
            }
        }

        val result = ArrayList<RepostItem>(repostRows.size)
        for (row in repostRows) {
            val review = reviewsById[row.second] ?: continue
            result.add(
                RepostItem(
                    repostId = row.first,
                    review = review,
                    appName = appNames[review.appId] ?: "Приложение"
                )
            )
        }
        result
    }

    /** true — репост сохранён (в том числе если уже был). */
    suspend fun addRepost(userId: String, reviewId: String): Boolean = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("user_id", userId)
            put("review_id", reviewId)
        }
        val (code, _) = request("/rest/v1/reposts", "POST", payload.toString())
        code in 200..299 || code == 409
    }

    suspend fun removeRepost(userId: String, reviewId: String): Boolean = withContext(Dispatchers.IO) {
        val (code, _) = request(
            "/rest/v1/reposts?user_id=eq.${enc(userId)}&review_id=eq.${enc(reviewId)}",
            "DELETE"
        )
        code in 200..299
    }

    // --------------------------------------------------------------- storage

    /** Загрузка готового файла (сжатая аватарка, JPEG новости). */
    suspend fun uploadFile(
        file: File,
        folder: String,
        mime: String,
        onProgress: (Int) -> Unit
    ): String = withContext(Dispatchers.IO) {
        upload(
            folder = folder,
            fileName = file.name,
            mime = mime,
            size = file.length(),
            onProgress = onProgress,
            open = { file.inputStream() }
        )
    }

    /** Загрузка выбранного файла напрямую из content:// (видео, APK). */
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
        upload(
            folder = folder,
            fileName = fileName,
            mime = mime,
            size = size,
            onProgress = onProgress,
            open = { resolver.openInputStream(uri) ?: throw IOException("Не удалось прочитать файл") }
        )
    }

    private fun upload(
        folder: String,
        fileName: String,
        mime: String,
        size: Long,
        onProgress: (Int) -> Unit,
        open: () -> InputStream
    ): String {
        if (!isConfigured) throw IOException("Supabase не настроен")

        val safeName = fileName
            .replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .trim('_')
            .ifBlank { "file.bin" }
        val objectName = "${System.currentTimeMillis()}-$safeName"
        val objectPath = if (folder.isBlank()) objectName else "$folder/$objectName"
        val encoded = objectPath.split("/").joinToString("/") { Uri.encode(it) }

        val connection = URL("$base/storage/v1/object/apks/$encoded")
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 20_000
            connection.readTimeout = 180_000
            connection.doOutput = true
            connection.setRequestProperty("apikey", key)
            connection.setRequestProperty("Authorization", "Bearer $key")
            connection.setRequestProperty("Content-Type", mime)
            connection.setRequestProperty("x-upsert", "true")
            connection.setRequestProperty("cache-control", "3600")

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
            if (code == 404) {
                throw IOException("Bucket apks не создан: Supabase → Storage → New bucket → apks → Public")
            }
            if (code !in 200..299) throw IOException("Storage $code: ${text.take(160)}")

            onProgress(100)
            return "$base/storage/v1/object/public/apks/$encoded"
        } finally {
            connection.disconnect()
        }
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
            connection.connectTimeout = 15_000
            connection.readTimeout = 25_000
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
            date = prettyDate(createdAt)
        )
    }

    private fun JSONObject.toStoreApp(): StoreApp = StoreApp(
        id = optString("id").ifBlank { "local-${System.currentTimeMillis()}" },
        name = optString("name").ifBlank { "Без названия" },
        category = if (optString("category").equals("MODS", ignoreCase = true)) {
            AppCategory.MODS
        } else {
            AppCategory.APPS
        },
        version = optString("version").ifBlank { "1.0.0" },
        description = optString("description"),
        iconUrl = optString("icon_url"),
        apkUrl = optString("apk_url"),
        discordUrl = optString("discord_url"),
        initialLikes = optInt("likes", 0)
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
            createdAt = createdAt
        )
    }

    private fun JSONObject.toProfile(): Profile = Profile(
        id = optString("id"),
        username = optString("username"),
        bio = optString("bio"),
        avatarUrl = optString("avatar_url"),
        cookieShape = optBoolean("cookie_shape", false)
    )
}
