package com.ghastlystore.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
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
    private const val KEY_GHASTLY_UI_STYLE = "ghastly_ui_style"
    private const val KEY_GHASTLY_REFRACTION = "ghastly_refraction"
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
    private const val KEY_VIDEO_AUTOPLAY = "video_autoplay"
    private const val KEY_VIDEO_SOUND = "video_sound"
    private const val KEY_VIDEO_DATA_SAVER = "video_data_saver"
    private const val KEY_APP_ICON = "app_icon_alias"
    private const val KEY_SNOWFALL = "new_year_snowfall"
    private const val KEY_NY_TOKENS = "ny_tokens"
    private const val KEY_TOKENS = "tokens"
    private const val KEY_RECEIVED_GIFTS = "received_gifts_json"
    private const val KEY_NY_OWNED = "ny_owned"
    private const val KEY_NY_OUTLINE = "ny_outline"
    private const val KEY_NY_ACCESSORY = "ny_accessory"
    private const val KEY_NY_BACKGROUND = "ny_background"
    private const val KEY_NY_ADVENT = "ny_advent_claimed"
    private const val KEY_NY_LAST_LOGIN = "ny_last_login"
    private const val KEY_CHAT_READ_PREFIX = "chat_read_"
    private const val APK_PACKAGE_PREFIX = "apk_pkg_"
    private const val KEY_LOCAL_REPOSTS = "local_reposts"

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

    /** Быстрый переключатель «Светлая / Тёмная»: пишет явный выбор в UiMode. */
    fun setDarkMode(context: Context, dark: Boolean) {
        setUiMode(context, if (dark) UiMode.DARK else UiMode.LIGHT)
    }

    fun uiStyle(context: Context): UiStyle =
        UiStyle.from(prefs(context).getString(KEY_UI_STYLE, UiStyle.MD3.id) ?: UiStyle.MD3.id)

    fun setUiStyle(context: Context, style: UiStyle) {
        prefs(context).edit().putString(KEY_UI_STYLE, style.id).apply()
    }

    // ---------- GhastlyStore: MD3 / Liquid Glass ----------

    fun ghastlyUiStyle(context: Context): GhastlyUiStyle =
        GhastlyUiStyle.from(prefs(context).getString(KEY_GHASTLY_UI_STYLE, GhastlyUiStyle.MD3.id))

    fun setGhastlyUiStyle(context: Context, style: GhastlyUiStyle) {
        prefs(context).edit().putString(KEY_GHASTLY_UI_STYLE, style.id).apply()
    }

    fun ghastlyRefraction(context: Context): GhastlyRefractionPreset =
        GhastlyRefractionPreset.from(
            prefs(context).getString(KEY_GHASTLY_REFRACTION, GhastlyRefractionPreset.GLASS.id)
        )

    fun setGhastlyRefraction(context: Context, preset: GhastlyRefractionPreset) {
        prefs(context).edit().putString(KEY_GHASTLY_REFRACTION, preset.id).apply()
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

    // ---------- Медиа ----------

    /** Автозапуск видео в ленте и новостях. По умолчанию выключен — экономит трафик. */
    fun videoAutoplay(context: Context): Boolean =
        prefs(context).getBoolean(KEY_VIDEO_AUTOPLAY, false)

    fun setVideoAutoplay(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_VIDEO_AUTOPLAY, enabled).apply()
    }

    /** Звук встроенных видео; по умолчанию включён. */
    fun videoSound(context: Context): Boolean =
        prefs(context).getBoolean(KEY_VIDEO_SOUND, true)

    fun setVideoSound(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_VIDEO_SOUND, enabled).apply()
    }

    /** Экономия трафика: отключает автозапуск и лишнюю загрузку видео. */
    fun videoDataSaver(context: Context): Boolean =
        prefs(context).getBoolean(KEY_VIDEO_DATA_SAVER, false)

    fun setVideoDataSaver(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_VIDEO_DATA_SAVER, enabled).apply()
    }

    // ---------- чаты ----------

    /** ISO-метка последнего прочитанного сообщения в диалоге с peerId. */
    fun chatReadMarker(context: Context, peerId: String): String {
        if (peerId.isBlank()) return ""
        return prefs(context).getString(KEY_CHAT_READ_PREFIX + peerId, "") ?: ""
    }

    fun setChatReadMarker(context: Context, peerId: String, createdAt: String) {
        if (peerId.isBlank() || createdAt.isBlank()) return
        prefs(context).edit().putString(KEY_CHAT_READ_PREFIX + peerId, createdAt).apply()
    }

    // ---------- иконка приложения ----------

    /** Выбранный alias иконки: `.IconDefault`, `.IconMinecraft`, `.IconIos26`, `.IconPink`. */
    fun appIcon(context: Context): String =
        prefs(context).getString(KEY_APP_ICON, ".IconDefault") ?: ".IconDefault"

    fun setAppIcon(context: Context, alias: String) {
        prefs(context).edit().putString(KEY_APP_ICON, alias).apply()
    }

    // ---------- Новогодний снегопад ----------

    /** Глобальный снегопад поверх всех экранов. По умолчанию включён в период ивента. */
    fun snowfallEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SNOWFALL, true)

    fun setSnowfallEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SNOWFALL, enabled).apply()
    }

    // ---------- APK ----------

    /** packageName скачанного APK, запомненный по id приложения в каталоге. */
    fun apkPackage(context: Context, appId: String): String? {
        if (appId.isBlank()) return null
        return prefs(context)
            .getString(APK_PACKAGE_PREFIX + appId, null)
            ?.takeIf { it.isNotBlank() }
    }

    fun setApkPackage(context: Context, appId: String, packageName: String) {
        if (appId.isBlank() || packageName.isBlank()) return
        prefs(context).edit()
            .putString(APK_PACKAGE_PREFIX + appId, packageName)
            .apply()
    }

    // ---------- Локальные репосты ----------

    /** Ключи «post:uuid» для репостов, которые удалось сохранить только на телефоне. */
    fun localReposts(context: Context): Set<String> {
        val raw = prefs(context).getString(KEY_LOCAL_REPOSTS, null) ?: return emptySet()
        if (raw.isBlank()) return emptySet()
        return raw.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    fun setLocalReposts(context: Context, keys: Set<String>) {
        val joined = keys.filter { it.isNotBlank() }.joinToString("\n")
        prefs(context).edit().putString(KEY_LOCAL_REPOSTS, joined).apply()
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
        return BadgeKind.fromList(raw)
    }

    fun setSelectedBadges(context: Context, badges: List<BadgeKind>) {
        val joined = badges.distinct().joinToString(",") { it.id() }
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
            put("at_username", profile.atUsername.orEmpty())
            put("bio", profile.bio)
            put("avatar_url", profile.avatarUrl)
            put("avatar_shape", profile.shape.id)
            put("rotate_avatar_shape", profile.rotateAvatarShape)
            put("ghost_frame", profile.ghostFrame)
            put("avatar_frame", profile.avatarFrame)
            put("avatar_accessory", profile.avatarAccessory)
            put("banner", profile.banner.id)
            put("banner_color", profile.bannerColor)
            put("badges", badges)
            put("selected_badges", selected)
            val winterItems = JSONArray()
            profile.unlockedWinterItems.sorted().forEach { winterItems.put(it) }
            put("unlocked_winter_items", winterItems)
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
            val winterItems = mutableSetOf<String>()
            val winterArray = json.optJSONArray("unlocked_winter_items")
            if (winterArray != null) {
                for (index in 0 until winterArray.length()) {
                    val item = winterArray.optString(index).trim()
                    if (item.isNotEmpty()) winterItems.add(item)
                }
            }
            Profile(
                id = json.optString("id", deviceId),
                username = json.optString("username"),
                atUsername = json.optString("at_username").trim().takeIf { it.isNotEmpty() },
                bio = json.optString("bio"),
                avatarUrl = json.optString("avatar_url"),
                shape = AvatarShapeKind.from(json.optString("avatar_shape")),
                rotateAvatarShape = json.optBoolean("rotate_avatar_shape", false),
                ghostFrame = json.optBoolean("ghost_frame", false),
                avatarFrame = json.optString("avatar_frame", ""),
                avatarAccessory = json.optString("avatar_accessory", ""),
                banner = BannerStyle.from(json.optString("banner")),
                bannerColor = json.optLong("banner_color", 0L),
                badges = badges,
                selectedBadges = selected,
                unlockedWinterItems = winterItems
            )
        } catch (e: Exception) {
            null
        }
    }

    // ---------- Токены и подарки ----------

    private fun balanceKey(base: String, userId: String): String =
        if (userId.isBlank()) base else "${base}_$userId"

    /** Токены (tokens) — редкая постоянная валюта; ключ строго привязан к id пользователя. */
    fun tokens(context: Context, userId: String = ""): Int =
        prefs(context).getInt(balanceKey(KEY_TOKENS, userId), 0).coerceAtLeast(0)

    fun setTokens(context: Context, value: Int, userId: String = "") {
        prefs(context).edit()
            .putInt(balanceKey(KEY_TOKENS, userId), value.coerceAtLeast(0))
            .apply()
    }

    /** Полученные подарки (UserGift) в JSON — работают и без сети. */
    fun receivedGifts(context: Context): List<UserGift> {
        val raw = prefs(context).getString(KEY_RECEIVED_GIFTS, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val result = ArrayList<UserGift>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            val giftId = obj.optString("gift_id")
            val receiverId = obj.optString("receiver_id")
            if (id.isBlank() || giftId.isBlank() || receiverId.isBlank()) continue
            result += UserGift(
                id = id,
                gift_id = giftId,
                sender_id = obj.optString("sender_id"),
                sender_avatar = obj.optString("sender_avatar"),
                sender_name = obj.optString("sender_name"),
                receiver_id = receiverId,
                message = obj.optString("message"),
                created_at = obj.optString("created_at")
            )
        }
        return result
    }

    fun setReceivedGifts(context: Context, gifts: List<UserGift>) {
        val array = JSONArray()
        gifts.forEach { gift ->
            array.put(
                JSONObject().apply {
                    put("id", gift.id)
                    put("gift_id", gift.gift_id)
                    put("sender_id", gift.sender_id)
                    put("sender_avatar", gift.sender_avatar)
                    put("sender_name", gift.sender_name)
                    put("receiver_id", gift.receiver_id)
                    put("message", gift.message)
                    put("created_at", gift.created_at)
                }
            )
        }
        prefs(context).edit().putString(KEY_RECEIVED_GIFTS, array.toString()).apply()
    }

    // ---------- Новогодний ивент: жетоны, коллекция и Адвент ----------
    fun nyTokens(context: Context, userId: String = ""): Int =
        prefs(context).getInt(balanceKey(KEY_NY_TOKENS, userId), 30).coerceAtLeast(0)

    fun setNyTokens(context: Context, value: Int, userId: String = "") {
        prefs(context).edit()
            .putInt(balanceKey(KEY_NY_TOKENS, userId), value.coerceAtLeast(0))
            .apply()
    }

    fun nyOwned(context: Context): Set<String> {
        val raw = prefs(context).getString(KEY_NY_OWNED, null) ?: return emptySet()
        if (raw.isBlank()) return emptySet()
        return raw.split("|").filter { it.isNotBlank() }.toSet()
    }

    fun setNyOwned(context: Context, owned: Set<String>) {
        prefs(context).edit().putString(KEY_NY_OWNED, owned.joinToString("|")).apply()
    }

    fun nyOutline(context: Context): String =
        prefs(context).getString(KEY_NY_OUTLINE, "none") ?: "none"

    fun setNyOutline(context: Context, id: String) {
        prefs(context).edit().putString(KEY_NY_OUTLINE, id).apply()
    }

    fun nyAccessory(context: Context): String =
        prefs(context).getString(KEY_NY_ACCESSORY, "none") ?: "none"

    fun setNyAccessory(context: Context, id: String) {
        prefs(context).edit().putString(KEY_NY_ACCESSORY, id).apply()
    }

    fun nyBackground(context: Context): String =
        prefs(context).getString(KEY_NY_BACKGROUND, "none") ?: "none"

    fun setNyBackground(context: Context, id: String) {
        prefs(context).edit().putString(KEY_NY_BACKGROUND, id).apply()
    }

    fun nyAdventClaimed(context: Context): Set<String> {
        val raw = prefs(context).getString(KEY_NY_ADVENT, null) ?: return emptySet()
        if (raw.isBlank()) return emptySet()
        return raw.split("|").filter { it.isNotBlank() }.toSet()
    }

    fun setNyAdventClaimed(context: Context, keys: Set<String>) {
        prefs(context).edit().putString(KEY_NY_ADVENT, keys.joinToString("|")).apply()
    }

    fun nyLastLogin(context: Context): String =
        prefs(context).getString(KEY_NY_LAST_LOGIN, "") ?: ""

    fun setNyLastLogin(context: Context, day: String) {
        prefs(context).edit().putString(KEY_NY_LAST_LOGIN, day).apply()
    }
}
