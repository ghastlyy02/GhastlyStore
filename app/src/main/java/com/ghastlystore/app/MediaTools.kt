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
     * Аватарка: читаем выбранное фото через ContentResolver, обрезаем в квадрат
     * и сжимаем в JPEG до 512 px. Если провайдер отдал поток с ошибкой —
     * копируем файл во временный и декодируем уже с диска, чтобы загрузка
     * никогда не «зависала» навсегда.
     */
    fun prepareAvatar(
        context: Context,
        uri: Uri,
        maxSize: Int = 512,
        quality: Int = 88
    ): File {
        return try {
            compressImage(context, uri, maxSize, quality)
        } catch (first: Exception) {
            val temp = File(context.cacheDir, "avatar-src-${System.currentTimeMillis()}")
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw IOException("Не удалось открыть выбранное фото")
                input.use { source ->
                    temp.outputStream().use { target -> source.copyTo(target) }
                }
                val scaled = decodeScaledFile(temp, maxSize)
                val file = File(context.cacheDir, "img-${System.currentTimeMillis()}.jpg")
                file.outputStream().use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                }
                file
            } finally {
                temp.delete()
            }
        }
    }

    private fun decodeScaledFile(file: File, maxSize: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            while (bounds.outWidth / (sample * 2) >= maxSize &&
                bounds.outHeight / (sample * 2) >= maxSize
            ) {
                sample *= 2
            }
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options)
            ?: throw IOException("Файл не похож на изображение")
        val side = minOf(decoded.width, decoded.height).coerceAtLeast(1)
        val left = (decoded.width - side) / 2
        val top = (decoded.height - side) / 2
        val cropped = Bitmap.createBitmap(decoded, left, top, side, side)
        return Bitmap.createScaledBitmap(cropped, maxSize, maxSize, true)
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

    /**
     * Фото для поста: не режем в квадрат, сжимаем через Bitmap.compress
     * в JPEG (512 px по длинной стороне, 80%). Чтение из ContentResolver
     * обёрнуто в try-catch с запасным путём через временный файл, поэтому
     * «вечной» загрузки и обрыва соединения не бывает.
     */
    fun preparePhoto(
        context: Context,
        uri: Uri,
        maxSide: Int = 512,
        quality: Int = 80
    ): File {
        val bitmap = try {
            readBitmap(context, uri, maxSide)
        } catch (first: Exception) {
            val temp = File(context.cacheDir, "photo-src-${System.currentTimeMillis()}")
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw IOException("Не удалось открыть выбранное фото")
                input.use { source ->
                    temp.outputStream().use { target -> source.copyTo(target) }
                }
                decodeScaledPhoto(temp, maxSide)
            } finally {
                temp.delete()
            }
        }
        if (bitmap.width <= 0 || bitmap.height <= 0) {
            throw IOException("Фото повреждено или пустое")
        }
        val file = File(context.cacheDir, "photo-${System.currentTimeMillis()}.jpg")
        try {
            file.outputStream().use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)) {
                    throw IOException("Не удалось сжать фото в JPEG")
                }
            }
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
        return file
    }

    private fun readBitmap(context: Context, uri: Uri, maxSide: Int): Bitmap {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Провайдер не отдал размеры изображения")
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxSide)
        }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IOException("Не удалось прочитать изображение")
        return scaleFit(decoded, maxSide)
    }

    private fun decodeScaledPhoto(file: File, maxSide: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxSide)
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options)
            ?: throw IOException("Файл не похож на изображение")
        return scaleFit(decoded, maxSide)
    }

    private fun sampleSize(width: Int, height: Int, maxSide: Int): Int {
        var sample = 1
        if (width > 0 && height > 0) {
            val longSide = maxOf(width, height)
            while (longSide / (sample * 2) >= maxSide) {
                sample *= 2
            }
        }
        return sample
    }

    private fun scaleFit(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longSide = maxOf(bitmap.width, bitmap.height).coerceAtLeast(1)
        if (longSide <= maxSide) return bitmap
        val factor = maxSide.toFloat() / longSide
        val width = (bitmap.width * factor).toInt().coerceAtLeast(1)
        val height = (bitmap.height * factor).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
