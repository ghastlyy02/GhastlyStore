package com.ghastlystore.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppCategory(val label: String, val shortLabel: String) {
    MODS("Моды", "MOD"),
    APPS("Приложения", "APP")
}

enum class AppTab(val label: String) {
    STORE("Магазин"),
    NEWS("Новости"),
    PROFILE("Профиль")
}

data class Review(
    val id: String,
    val appId: String,
    val author: String,
    val stars: Int,
    val text: String,
    val date: String
)

/** Запись ленты новостей (таблица news). */
data class NewsItem(
    val id: String,
    val title: String,
    val content: String,
    val mediaUrl: String,
    val mediaType: String,
    val date: String,
    val createdAt: String = ""
) {
    val hasMedia: Boolean get() = mediaUrl.isNotBlank()
    val isVideo: Boolean
        get() = mediaType.equals("video", ignoreCase = true) ||
            mediaUrl.matches(Regex(".*\\.(mp4|webm|mov|mkv|m4v)(\\?.*)?", RegexOption.IGNORE_CASE))
}

/** Профиль (таблица profiles, id = уникальный device id). */
data class Profile(
    val id: String,
    val username: String,
    val bio: String,
    val avatarUrl: String,
    val cookieShape: Boolean
) {
    val displayName: String get() = username.ifBlank { "Без имени" }
    val initial: String get() = username.trim().take(1).uppercase(Locale.getDefault()).ifBlank { "?" }
}

/** Отзыв, сохранённый пользователем в профиль (таблица reposts). */
data class RepostItem(
    val repostId: String,
    val review: Review,
    val appName: String
)

class StoreApp(
    val id: String,
    val name: String,
    val category: AppCategory,
    val version: String,
    val description: String,
    val iconUrl: String,
    val apkUrl: String,
    val discordUrl: String,
    initialLikes: Int = 0,
    initialReviews: List<Review> = emptyList()
) {
    var likes by mutableStateOf(initialLikes)
    var liked by mutableStateOf(false)
    val reviews = mutableStateListOf<Review>().apply { addAll(initialReviews) }

    val averageRating: Float
        get() = if (reviews.isEmpty()) 0f else reviews.sumOf { it.stars }.toFloat() / reviews.size
}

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
