package com.ghastlystore.app

import java.security.MessageDigest

/**
 * Хеш пароля аккаунта: SHA-256 от строки «ник|пароль|соль».
 * На сервер уходит только хеш, сам пароль никуда не сохраняется.
 */
fun passwordHash(username: String, password: String): String {
    val clean = username.trim().lowercase()
    val raw = "$clean|$password|ghastly26"
    val digest = MessageDigest.getInstance("SHA-256")
    val bytes = digest.digest(raw.toByteArray(Charsets.UTF_8))
    val builder = StringBuilder(bytes.size * 2)
    bytes.forEach { byte ->
        val value = byte.toInt() and 0xFF
        if (value < 0x10) builder.append('0')
        builder.append(Integer.toHexString(value))
    }
    return builder.toString()
}
