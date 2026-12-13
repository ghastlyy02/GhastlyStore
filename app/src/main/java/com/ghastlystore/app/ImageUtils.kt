package com.ghastlystore.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * Сжатие картинок перед загрузкой в Storage.
 *
 * Задача: не отправлять на сервер сырые несколько мегабайт с телефона
 * (из-за них рвалось соединение «Software caused connection abort»),
 * а отдавать аккуратный JPEG на 40–100 КБ.
 *
 * Все методы рассчитаны на вызов из Dispatchers.IO.
 */
object ImageUtils {

    /**
     * Читает выбранное фото, поворачивает по EXIF, уменьшает так, чтобы
     * большая сторона была не больше [maxSize], и возвращает JPEG в байтах.
     *
     * @param maxSize 512 для аватарки, 1280 для постов и скриншотов
     * @param quality 82 по умолчанию
     */
    fun compressToJpeg(
        context: Context,
        uri: Uri?,
        maxSize: Int = 1280,
        quality: Int = 82
    ): ByteArray {
        if (uri == null || uri.toString().isBlank()) {
            throw IOException("Фото не выбрано")
        }
        val side = maxSize.coerceIn(64, 4096)
        val safeQuality = quality.coerceIn(40, 100)

        var sample = readSampleSize(context, uri, side)
        var decoded: Bitmap? = null
        var attempt = 0
        while (decoded == null && attempt < 4) {
            try {
                decoded = decodeBitmap(context, uri, sample)
            } catch (oom: OutOfMemoryError) {
                sample *= 2
                attempt++
            }
        }
        val bitmap = decoded ?: throw IOException("Не удалось прочитать фото")

        val oriented = applyExifRotation(context, uri, bitmap)
        val scaled = scaleByLongSide(oriented, side)

        val output = ByteArrayOutputStream()
        try {
            if (!scaled.compress(Bitmap.CompressFormat.JPEG, safeQuality, output)) {
                throw IOException("Не удалось сжать фото")
            }
            val bytes = output.toByteArray()
            if (bytes.isEmpty()) throw IOException("Фото получилось пустым")
            return bytes
        } finally {
            closeQuietly(output)
            if (!scaled.isRecycled) scaled.recycle()
            if (oriented !== scaled && !oriented.isRecycled) oriented.recycle()
            if (bitmap !== oriented && !bitmap.isRecycled) bitmap.recycle()
        }
    }

    /**
     * Декодирует выбранное фото с учётом EXIF и уменьшает длинную сторону
     * до [maxSize]. Нужно кропперу аватарки: он работает с готовым Bitmap.
     */
    fun decodeOriented(context: Context, uri: Uri?, maxSize: Int = 2048): Bitmap {
        if (uri == null || uri.toString().isBlank()) {
            throw IOException("Фото не выбрано")
        }
        val side = maxSize.coerceIn(128, 4096)
        var sample = readSampleSize(context, uri, side)
        var decoded: Bitmap? = null
        var attempt = 0
        while (decoded == null && attempt < 4) {
            try {
                decoded = decodeBitmap(context, uri, sample)
            } catch (oom: OutOfMemoryError) {
                sample *= 2
                attempt++
            }
        }
        val bitmap = decoded ?: throw IOException("Не удалось прочитать фото")
        val oriented = applyExifRotation(context, uri, bitmap)
        return scaleByLongSide(oriented, side)
    }

    /** Сжимает уже готовый Bitmap (результат кадрирования) в JPEG. */
    fun bitmapToJpeg(bitmap: Bitmap, quality: Int = 90): ByteArray {
        val safeQuality = quality.coerceIn(40, 100)
        val output = ByteArrayOutputStream()
        try {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, safeQuality, output)) {
                throw IOException("Не удалось сжать фото")
            }
            val bytes = output.toByteArray()
            if (bytes.isEmpty()) throw IOException("Фото получилось пустым")
            return bytes
        } finally {
            closeQuietly(output)
        }
    }

    /** Размеры читаем отдельным проходом, чтобы не держать мегабайты в памяти. */
    private fun readSampleSize(context: Context, uri: Uri, maxSide: Int): Int {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
        } catch (t: Throwable) {
            // провайдер мог отказать: ниже проверим, что размеры вообще есть
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Не удалось прочитать фото. Выберите другое изображение.")
        }
        val longSide = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (longSide / (sample * 2) >= maxSide) {
            sample *= 2
        }
        return sample
    }

    private fun decodeBitmap(context: Context, uri: Uri, sample: Int): Bitmap {
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Провайдер не отдал файл. Выберите фото ещё раз.")
        val bitmap = try {
            input.use { BitmapFactory.decodeStream(it, null, options) }
        } catch (t: Throwable) {
            null
        } ?: throw IOException("Файл не похож на изображение")
        if (bitmap.width <= 0 || bitmap.height <= 0) {
            bitmap.recycle()
            throw IOException("Фото повреждено")
        }
        return bitmap
    }

    /** Поворот с камеры: без него фото из галереи часто приходит боком. */
    private fun applyExifRotation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val degrees = try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                when (
                    exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (t: Throwable) {
            0
        }
        if (degrees == 0) return bitmap
        return try {
            val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap && !bitmap.isRecycled) bitmap.recycle()
            rotated
        } catch (t: Throwable) {
            bitmap
        }
    }

    /** Пропорции сохраняем: уменьшаем только длинную сторону. */
    private fun scaleByLongSide(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longSide = maxOf(bitmap.width, bitmap.height).coerceAtLeast(1)
        if (longSide <= maxSide) return bitmap
        val factor = maxSide.toFloat() / longSide
        val width = (bitmap.width * factor).toInt().coerceAtLeast(1)
        val height = (bitmap.height * factor).toInt().coerceAtLeast(1)
        return try {
            val scaled = Bitmap.createScaledBitmap(bitmap, width, height, true)
            if (scaled !== bitmap && !bitmap.isRecycled) bitmap.recycle()
            scaled
        } catch (oom: OutOfMemoryError) {
            throw IOException("Не хватило памяти для обработки фото")
        }
    }

    private fun closeQuietly(stream: ByteArrayOutputStream) {
        try {
            stream.close()
        } catch (ignored: Throwable) {
            // нечего делать
        }
    }
}
