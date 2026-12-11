package com.ghastlystore.app

import android.content.Context
import org.json.JSONObject
import java.util.UUID

/**
 * Локальные настройки: постоянный id устройства и кэш профиля,
 * чтобы профиль открывался мгновенно и работал без сети.
 */
object LocalPrefs {

    private const val FILE = "ghastlystore"
    private const val KEY_DEVICE = "device_id"
    private const val KEY_PROFILE = "profile_json"

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Стабильный идентификатор установки: используется как profiles.id. */
    fun deviceId(context: Context): String {
        val p = prefs(context)
        val existing = p.getString(KEY_DEVICE, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = "dev-" + UUID.randomUUID().toString()
        p.edit().putString(KEY_DEVICE, generated).apply()
        return generated
    }

    fun saveProfile(context: Context, profile: Profile) {
        val json = JSONObject().apply {
            put("id", profile.id)
            put("username", profile.username)
            put("bio", profile.bio)
            put("avatar_url", profile.avatarUrl)
            put("avatar_shape", profile.shape.id)
        }
        prefs(context).edit().putString(KEY_PROFILE, json.toString()).apply()
    }

    fun loadProfile(context: Context, deviceId: String): Profile? {
        val raw = prefs(context).getString(KEY_PROFILE, null) ?: return null
        return try {
            val json = JSONObject(raw)
            Profile(
                id = json.optString("id", deviceId),
                username = json.optString("username"),
                bio = json.optString("bio"),
                avatarUrl = json.optString("avatar_url"),
                shape = AvatarShapeKind.from(json.optString("avatar_shape"))
            )
        } catch (e: Exception) {
            null
        }
    }
}
