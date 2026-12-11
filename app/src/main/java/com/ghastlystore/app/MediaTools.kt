package com.ghastlystore.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.IOException

/** Сжатие картинок перед загрузкой в облако и разбор имён файлов. */
object MediaTools {

    fun displayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) cursor.getString(index) else null
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    fun mimeOf(context: Context, uri: Uri, fallback: String): String =
        context.contentResolver.getType(uri) ?: fallback

    /**
     * Сжимает картинку: аватарки — квадрат 512×512 (как просили),
     * картинки новостей — квадрат до 1280 пикселей.
     */
    fun compressImage(
        context: Context,
        uri: Uri,
        maxSize: Int = 512,
        quality: Int = 88
    ): File {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val width = bounds.outWidth
        val height = bounds.outHeight

        var sample = 1
        if (width > 0 && height > 0) {
            while (width / (sample * 2) >= maxSize && height / (sample * 2) >= maxSize) {
                sample *= 2
            }
        }

        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IOException("Не удалось прочитать изображение")

        val side = minOf(decoded.width, decoded.height).coerceAtLeast(1)
        val left = (decoded.width - side) / 2
        val top = (decoded.height - side) / 2
        val cropped = Bitmap.createBitmap(decoded, left, top, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, maxSize, maxSize, true)

        val file = File(context.cacheDir, "img-${System.currentTimeMillis()}.jpg")
        file.outputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
        return file
    }

    /**
     * Скриншот приложения: пропорции не ломаем, просто уменьшаем
     * длинную сторону до maxSide и сжимаем в JPEG.
     */
    fun compressScreenshot(
        context: Context,
        uri: Uri,
        maxSide: Int = 1440,
        quality: Int = 84
    ): File {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val width = bounds.outWidth
        val height = bounds.outHeight

        var sample = 1
        if (width > 0 && height > 0) {
            val longSide = maxOf(width, height)
            while (longSide / (sample * 2) >= maxSide) {
                sample *= 2
            }
        }

        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IOException("Не удалось прочитать скриншот")

        val longSide = maxOf(decoded.width, decoded.height).coerceAtLeast(1)
        val factor = if (longSide > maxSide) maxSide.toFloat() / longSide else 1f
        val targetWidth = (decoded.width * factor).toInt().coerceAtLeast(1)
        val targetHeight = (decoded.height * factor).toInt().coerceAtLeast(1)
        val scaled = if (factor < 1f) {
            Bitmap.createScaledBitmap(decoded, targetWidth, targetHeight, true)
        } else {
            decoded
        }

        val file = File(context.cacheDir, "shot-${System.currentTimeMillis()}.jpg")
        file.outputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
        return file
    }
}
