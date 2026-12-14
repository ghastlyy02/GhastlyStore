package com.ghastlystore.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

/**
 * Локальные настройки: постоянный id устройства и кэш профиля,
 * чтобы профиль, тема и бейджи открывались мгновенно и работали без сети.
 */
object LocalPrefs {

    private const val FILE = "ghastlystore"
    private const val KEY_DEVICE = "device_id"
    private const val KEY_PROFILE = "profile_json"
    private const val KEY_THEME = "ui_theme"
    private const val KEY_UI_MODE = "ui_mode"
    private const val KEY_UI_STYLE = "ui_style"
    private const val KEY_STREAK_DAY = "streak_day"
    private const val KEY_STREAK_COUNT = "streak_count"
    private const val KEY_KONATA = "konata_walk"
    private const val KEY_MATERIAL_SLOP = "material_slop"
    private const val KEY_DEV = "dev_unlocked"
    private const val KEY_BADGES = "unlocked_badges"
    private const val KEY_SELECTED_BADGES = "selected_badges"
    private const val KEY_BANNERS = "unlocked_banners"
    private const val KEY_BANNER_COLOR = "banner_color"
    private const val KEY_SPIN = "rotate_avatar_shape"
    private const val KEY_GHOST = "ghost_frame"
    private const val KEY_SESSION = "session_user_id"
    private const val KEY_SEEN_BADGES = "seen_badges"
    private const val KEY_AVATAR_SYNCED = "avatar_synced"

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /**
     * Локальный путь аватарки, который уже улетел в облако.
     * Нужен, чтобы не загружать один и тот же файл при каждом запуске.
     */
    fun avatarSynced(context: Context): String =
        prefs(context).getString(KEY_AVATAR_SYNCED, "") ?: ""

    fun setAvatarSynced(context: Context, localUrl: String) {
        prefs(context).edit().putString(KEY_AVATAR_SYNCED, localUrl).apply()
    }

    /** Стабильный идентификатор установки: используется как profiles.id. */
    fun deviceId(context: Context): String {
        val p = prefs(context)
        val existing = p.getString(KEY_DEVICE, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = "dev-" + UUID.randomUUID().toString()
        p.edit().putString(KEY_DEVICE, generated).apply()
        return generated
    }

    // ---------- Тема ----------

    fun theme(context: Context): UiTheme =
        UiTheme.from(prefs(context).getString(KEY_THEME, UiTheme.OCEAN.id) ?: UiTheme.OCEAN.id)

    fun setTheme(context: Context, theme: UiTheme) {
        prefs(context).edit().putString(KEY_THEME, theme.id).apply()
    }

    fun uiMode(context: Context): UiMode =
        UiMode.from(prefs(context).getString(KEY_UI_MODE, UiMode.SYSTEM.id) ?: UiMode.SYSTEM.id)

    fun setUiMode(context: Context, mode: UiMode) {
        prefs(context).edit().putString(KEY_UI_MODE, mode.id).apply()
    }

    fun uiStyle(context: Context): UiStyle =
        UiStyle.from(prefs(context).getString(KEY_UI_STYLE, UiStyle.MD3.id) ?: UiStyle.MD3.id)

    fun setUiStyle(context: Context, style: UiStyle) {
        prefs(context).edit().putString(KEY_UI_STYLE, style.id).apply()
    }

    // ---------- Смешнявки ----------

    fun konataEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_KONATA, false)

    fun setKonataEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_KONATA, enabled).apply()
    }

    fun materialSlop(context: Context): Boolean =
        prefs(context).getBoolean(KEY_MATERIAL_SLOP, false)

    fun setMaterialSlop(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_MATERIAL_SLOP, enabled).apply()
    }

    // ---------- Серии (огоньки) ----------

    fun streakDays(context: Context): Int =
        prefs(context).getInt(KEY_STREAK_COUNT, 0).coerceAtLeast(0)

    /**
     * Отмечает заход сегодня и считает серию: вчера + 1, сегодня — без
     * изменений, пропуск дня — начинаем заново с единицы. Локальные даты
     * (LocalDate) не зависят от часового пояса сервера.
     */
    fun touchStreak(context: Context): Int {
        val p = prefs(context)
        val today = LocalDate.now()
        val last = try {
            p.getString(KEY_STREAK_DAY, null)?.let { LocalDate.parse(it) }
        } catch (e: Exception) {
            null
        }
        val count = p.getInt(KEY_STREAK_COUNT, 0).coerceAtLeast(0)
        val next = when {
            last == null -> 1
            last == today -> count.coerceAtLeast(1)
            last.isAfter(today) -> 1
            last == today.minusDays(1) -> (count + 1).coerceAtMost(9_999)
            else -> 1
        }
        p.edit()
            .putString(KEY_STREAK_DAY, today.toString())
            .putInt(KEY_STREAK_COUNT, next)
            .apply()
        return next
    }

    // ---------- Dev-режим ----------

    fun devUnlocked(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DEV, false)

    fun setDevUnlocked(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_DEV, value).apply()
    }

    // ---------- Бейджи ----------

    fun unlockedBadges(context: Context): Set<BadgeKind> {
        val raw = prefs(context).getString(KEY_BADGES, null) ?: return emptySet()
        return BadgeKind.fromList(raw).toSet()
    }

    fun setUnlockedBadges(context: Context, badges: Set<BadgeKind>) {
        val joined = badges.joinToString(",") { it.id() }
        prefs(context).edit().putString(KEY_BADGES, joined).apply()
    }

    fun selectedBadges(context: Context): List<BadgeKind> {
        val raw = prefs(context).getString(KEY_SELECTED_BADGES, null) ?: return emptyList()
        return BadgeKind.fromList(raw).take(2)
    }

    fun setSelectedBadges(context: Context, badges: List<BadgeKind>) {
        val joined = badges.distinct().take(2).joinToString(",") { it.id() }
        prefs(context).edit().putString(KEY_SELECTED_BADGES, joined).apply()
    }

    // ---------- Фоны панельки ----------

    fun unlockedBanners(context: Context): Set<BannerStyle> {
        val raw = prefs(context).getString(KEY_BANNERS, null) ?: return emptySet()
        val list = raw.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { BannerStyle.from(it) }
            .filter { it.exclusive }
        return list.toSet()
    }

    fun setUnlockedBanners(context: Context, banners: Set<BannerStyle>) {
        val joined = banners.filter { it.exclusive }.joinToString(",") { it.id }
        prefs(context).edit().putString(KEY_BANNERS, joined).apply()
    }

    fun bannerColor(context: Context): Long =
        prefs(context).getLong(KEY_BANNER_COLOR, 0L)

    fun setBannerColor(context: Context, color: Long) {
        prefs(context).edit().putLong(KEY_BANNER_COLOR, color).apply()
    }

    // ---------- Аватарка ----------

    fun rotateAvatarShape(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SPIN, false)

    fun setRotateAvatarShape(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_SPIN, value).apply()
    }

    fun ghostFrame(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GHOST, false)

    fun setGhostFrame(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_GHOST, value).apply()
    }

    // ---------- Аккаунт ----------

    /** Id аккаунта, под которым выполнен вход, или null. */
    fun sessionId(context: Context): String? =
        prefs(context).getString(KEY_SESSION, null)?.takeIf { it.isNotBlank() }

    fun setSessionId(context: Context, id: String) {
        prefs(context).edit().putString(KEY_SESSION, id).apply()
    }

    /** Выход: сессия и кэш профиля стираются, настройки телефона остаются. */
    fun clearSession(context: Context) {
        prefs(context).edit()
            .remove(KEY_SESSION)
            .remove(KEY_PROFILE)
            .remove(KEY_SEEN_BADGES)
            .apply()
    }

    // ---------- Просмотренные бейджи ----------

    fun seenBadges(context: Context): Set<BadgeKind> {
        val raw = prefs(context).getString(KEY_SEEN_BADGES, null) ?: return emptySet()
        return BadgeKind.fromList(raw).toSet()
    }

    fun markBadgeSeen(context: Context, kind: BadgeKind) {
        val seen = seenBadges(context) + kind
        prefs(context).edit()
            .putString(KEY_SEEN_BADGES, seen.joinToString(",") { it.id() })
            .apply()
    }

    fun markAllBadgesSeen(context: Context, badges: Set<BadgeKind>) {
        if (badges.isEmpty()) return
        val seen = seenBadges(context) + badges
        prefs(context).edit()
            .putString(KEY_SEEN_BADGES, seen.joinToString(",") { it.id() })
            .apply()
    }

    // ---------- Кэш профиля ----------
    fun saveProfile(context: Context, profile: Profile) {
        val badges = JSONArray()
        profile.badges.forEach { badges.put(it.id()) }
        val selected = JSONArray()
        profile.selectedBadges.forEach { selected.put(it.id()) }
        val json = JSONObject().apply {
            put("id", profile.id)
            put("username", profile.username)
            put("bio", profile.bio)
            put("avatar_url", profile.avatarUrl)
            put("avatar_shape", profile.shape.id)
            put("rotate_avatar_shape", profile.rotateAvatarShape)
            put("ghost_frame", profile.ghostFrame)
            put("banner", profile.banner.id)
            put("banner_color", profile.bannerColor)
            put("badges", badges)
            put("selected_badges", selected)
        }
        prefs(context).edit().putString(KEY_PROFILE, json.toString()).apply()
    }

    fun loadProfile(context: Context, deviceId: String): Profile? {
        val raw = prefs(context).getString(KEY_PROFILE, null) ?: return null
        return try {
            val json = JSONObject(raw)
            val badges = mutableSetOf<BadgeKind>()
            val badgesArray = json.optJSONArray("badges")
            if (badgesArray != null) {
                for (index in 0 until badgesArray.length()) {
                    BadgeKind.from(badgesArray.optString(index))?.let { badges.add(it) }
                }
            }
            val selected = mutableListOf<BadgeKind>()
            val selectedArray = json.optJSONArray("selected_badges")
            if (selectedArray != null) {
                for (index in 0 until selectedArray.length()) {
                    BadgeKind.from(selectedArray.optString(index))?.let { selected.add(it) }
                }
            }
            Profile(
                id = json.optString("id", deviceId),
                username = json.optString("username"),
                bio = json.optString("bio"),
                avatarUrl = json.optString("avatar_url"),
                shape = AvatarShapeKind.from(json.optString("avatar_shape")),
                rotateAvatarShape = json.optBoolean("rotate_avatar_shape", false),
                ghostFrame = json.optBoolean("ghost_frame", false),
                banner = BannerStyle.from(json.optString("banner")),
                bannerColor = json.optLong("banner_color", 0L),
                badges = badges,
                selectedBadges = selected.take(2)
            )
        } catch (e: Exception) {
            null
        }
    }
}
