package com.ghastlystore.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.IOException

/**
 * Сжатие картинок перед загрузкой в облако и разбор имён файлов.
 *
 * Все операции чтения выбранного фото максимально защищены: проверяются
 * uri, поток и сам Bitmap, обязательно используется inSampleSize (защита от
 * OutOfMemoryError), а любой сбой провайдера превращается в понятный IOException,
 * который ловит вызывающий код. Из-за SecurityException выбор фото из обычной
 * галереи больше не роняет приложение.
 */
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

    fun mimeOf(context: Context, uri: Uri, fallback: String): String = try {
        context.contentResolver.getType(uri) ?: fallback
    } catch (e: Exception) {
        fallback
    }

    /**
     * Галереи не обязаны давать постоянный доступ к файлу: SecurityException —
     * нормальная ситуация, а не повод падать. Поэтому просто возвращаем false.
     */
    fun persistPermission(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            true
        } catch (ignored: SecurityException) {
            false
        } catch (ignored: Throwable) {
            false
        }
    }

    /** Проверяет, что uri вообще пригоден для чтения. */
    fun isValidUri(uri: Uri?): Boolean = try {
        uri != null && uri.toString().isNotBlank()
    } catch (ignored: Throwable) {
        false
    }

    /**
     * Аватарка: квадрат maxSize×maxSize. Безопасно для больших фото:
     * сначала читаются только размеры, потом декодирование с inSampleSize.
     */
    fun compressImage(
        context: Context,
        uri: Uri,
        maxSize: Int = 512,
        quality: Int = 88
    ): File {
        val target = maxSize.coerceIn(64, 2048)
        val decoded = decodeBitmap(context, uri, target)
        val square = try {
            val side = minOf(decoded.width, decoded.height).coerceAtLeast(1)
            if (side == decoded.width && side == decoded.height && side == target) {
                decoded
            } else {
                val left = (decoded.width - side) / 2
                val top = (decoded.height - side) / 2
                val cropped = if (side == decoded.width && side == decoded.height) {
                    decoded
                } else {
                    Bitmap.createBitmap(decoded, left, top, side, side)
                }
                if (cropped !== decoded) decoded.recycle()
                if (cropped.width == target) {
                    cropped
                } else {
                    Bitmap.createScaledBitmap(cropped, target, target, true).also {
                        if (it !== cropped) cropped.recycle()
                    }
                }
            }
        } catch (t: Throwable) {
            if (!decoded.isRecycled) decoded.recycle()
            throw IOException("Не удалось обработать фото: ${t.javaClass.simpleName}")
        }
        return writeJpeg(context, square, quality, "img")
    }

    /**
     * Аватарка со страховкой: если провайдер отдал поток с ошибкой, файл
     * копируется во временный и декодируется уже с диска.
     */
    fun prepareAvatar(
        context: Context,
        uri: Uri,
        maxSize: Int = 512,
        quality: Int = 88
    ): File {
        return try {
            compressImage(context, uri, maxSize, quality)
        } catch (first: Throwable) {
            val temp = File(context.cacheDir, "avatar-src-${System.currentTimeMillis()}")
            try {
                copyToTemp(context, uri, temp)
                val bitmap = decodeFileSafely(temp, maxSize)
                val side = minOf(bitmap.width, bitmap.height).coerceAtLeast(1)
                val left = (bitmap.width - side) / 2
                val top = (bitmap.height - side) / 2
                val cropped = if (side == bitmap.width && side == bitmap.height) {
                    bitmap
                } else {
                    Bitmap.createBitmap(bitmap, left, top, side, side)
                }
                val square = Bitmap.createScaledBitmap(cropped, maxSize, maxSize, true)
                writeJpeg(context, square, quality, "img")
            } catch (second: Throwable) {
                throw IOException(
                    "Не удалось открыть фото: ${second.message ?: second.javaClass.simpleName}"
                )
            } finally {
                temp.delete()
            }
        }
    }

    /**
     * Скриншот приложения: пропорции не ломаем, уменьшаем длинную сторону
     * до maxSide и сжимаем в JPEG.
     */
    fun compressScreenshot(
        context: Context,
        uri: Uri,
        maxSide: Int = 1440,
        quality: Int = 84
    ): File {
        val decoded = decodeBitmap(context, uri, maxSide)
        val longSide = maxOf(decoded.width, decoded.height).coerceAtLeast(1)
        val factor = if (longSide > maxSide) maxSide.toFloat() / longSide else 1f
        val scaled = if (factor < 1f) {
            val width = (decoded.width * factor).toInt().coerceAtLeast(1)
            val height = (decoded.height * factor).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, width, height, true)
        } else {
            decoded
        }
        return writeJpeg(context, scaled, quality, "shot")
    }

    /**
     * Фото для поста: не режем в квадрат, сжимаем через Bitmap.compress
     * в JPEG (512 px по длинной стороне, 80%).
     */
    fun preparePhoto(
        context: Context,
        uri: Uri,
        maxSide: Int = 512,
        quality: Int = 80
    ): File {
        val bitmap = try {
            decodeBitmap(context, uri, maxSide)
        } catch (first: Throwable) {
            val temp = File(context.cacheDir, "photo-src-${System.currentTimeMillis()}")
            try {
                copyToTemp(context, uri, temp)
                decodeFileSafely(temp, maxSide)
            } catch (second: Throwable) {
                throw IOException(
                    "Не удалось открыть фото: ${second.message ?: second.javaClass.simpleName}"
                )
            } finally {
                temp.delete()
            }
        }
        return writeJpeg(context, bitmap, quality, "photo")
    }

    // ------------------------------------------------------------- внутреннее

    private fun writeJpeg(context: Context, bitmap: Bitmap, quality: Int, prefix: String): File {
        val safeQuality = quality.coerceIn(40, 100)
        val file = File(context.cacheDir, "$prefix-${System.currentTimeMillis()}.jpg")
        try {
            if (bitmap.width <= 0 || bitmap.height <= 0) {
                throw IOException("Фото повреждено или пустое")
            }
            file.outputStream().use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, safeQuality, out)) {
                    throw IOException("Не удалось сжать фото в JPEG")
                }
            }
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
        return file
    }

    private fun copyToTemp(context: Context, uri: Uri, temp: File) {
        val input = try {
            context.contentResolver.openInputStream(uri)
        } catch (t: Throwable) {
            null
        } ?: throw IOException("Провайдер не отдал файл: выберите фото ещё раз")
        input.use { source ->
            temp.outputStream().use { target -> source.copyTo(target) }
        }
    }

    /**
     * Декодирует выбранное изображение с защитой от OOM и от кривых провайдеров.
     */
    private fun decodeBitmap(context: Context, uri: Uri, maxSide: Int): Bitmap {
        if (!isValidUri(uri)) throw IOException("Фото не выбрано")
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        } catch (t: Throwable) {
            // провайдер мог закрыть поток — попробуем через временный файл
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Не удалось прочитать размеры фото")
        }

        var sample = sampleSize(bounds.outWidth, bounds.outHeight, maxSide)
        var attempt = 0
        while (attempt < 4) {
            try {
                val options = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val input = resolver.openInputStream(uri)
                    ?: throw IOException("Провайдер не отдал файл")
                val decoded = input.use { BitmapFactory.decodeStream(it, null, options) }
                    ?: throw IOException("Файл не похож на изображение")
                if (decoded.width <= 0 || decoded.height <= 0) {
                    decoded.recycle()
                    throw IOException("Фото повреждено")
                }
                return scaleDown(decoded, maxSide)
            } catch (oom: OutOfMemoryError) {
                sample *= 2
                attempt++
            } catch (io: IOException) {
                throw io
            } catch (t: Throwable) {
                throw IOException("Не удалось открыть фото: ${t.javaClass.simpleName}")
            }
        }
        throw IOException("Фото слишком большое для обработки")
    }

    private fun decodeFileSafely(file: File, maxSide: Int): Bitmap {
        if (!file.exists() || file.length() <= 0L) {
            throw IOException("Пустой файл изображения")
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = sampleSize(bounds.outWidth, bounds.outHeight, maxSide)
        var attempt = 0
        while (attempt < 4) {
            try {
                val options = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = BitmapFactory.decodeFile(file.absolutePath, options)
                    ?: throw IOException("Файл не похож на изображение")
                return scaleDown(decoded, maxSide)
            } catch (oom: OutOfMemoryError) {
                sample *= 2
                attempt++
            }
        }
        throw IOException("Фото слишком большое для обработки")
    }

    private fun sampleSize(width: Int, height: Int, maxSide: Int): Int {
        if (width <= 0 || height <= 0) return 1
        val longSide = maxOf(width, height)
        var sample = 1
        while (longSide / (sample * 2) >= maxSide) {
            sample *= 2
        }
        return sample
    }

    /** Уменьшает картинку, чтобы длинная сторона была не больше maxSide. */
    private fun scaleDown(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longSide = maxOf(bitmap.width, bitmap.height).coerceAtLeast(1)
        if (longSide <= maxSide) return bitmap
        val factor = maxSide.toFloat() / longSide
        val width = (bitmap.width * factor).toInt().coerceAtLeast(1)
        val height = (bitmap.height * factor).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, width, height, true)
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }
}
