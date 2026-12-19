package com.ghastlystore.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Контур фигуры аватарки. Точка строится в полярных координатах,
 * поэтому лепестки получаются мягкими и симметричными.
 */
fun avatarShapePath(
    size: Size,
    kind: AvatarShapeKind,
    rotation: Float = 0f,
    inset: Float = 0f
): Path {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val base = (min(size.width, size.height) / 2f) - inset
    val path = Path()
    if (base <= 0f) return path

    when (kind) {
        AvatarShapeKind.CIRCLE -> {
            path.addOval(
                Rect(
                    left = cx - base,
                    top = cy - base,
                    right = cx + base,
                    bottom = cy + base
                )
            )
        }

        AvatarShapeKind.SQUIRKLE -> {
            val corner = base * 0.62f
            path.moveTo(cx - base + corner, cy - base)
            path.lineTo(cx + base - corner, cy - base)
            path.quadraticTo(cx + base, cy - base, cx + base, cy - base + corner)
            path.lineTo(cx + base, cy + base - corner)
            path.quadraticTo(cx + base, cy + base, cx + base - corner, cy + base)
            path.lineTo(cx - base + corner, cy + base)
            path.quadraticTo(cx - base, cy + base, cx - base, cy + base - corner)
            path.lineTo(cx - base, cy - base + corner)
            path.quadraticTo(cx - base, cy - base, cx - base + corner, cy - base)
            path.close()
        }

        else -> {
            val lobes: Int
            val amplitude: Float
            when (kind) {
                AvatarShapeKind.COOKIE -> {
                    lobes = 12
                    amplitude = 0.085f
                }
                AvatarShapeKind.CLOVER -> {
                    lobes = 4
                    amplitude = 0.14f
                }
                AvatarShapeKind.FLOWER -> {
                    lobes = 6
                    amplitude = 0.16f
                }
                else -> {
                    lobes = 8
                    amplitude = 0.10f
                }
            }
            val steps = 240
            val start = -PI / 2.0 + rotation
            for (index in 0..steps) {
                val angle = start + (index.toDouble() / steps) * PI * 2.0
                val wave = cos(lobes * angle).toFloat()
                val radius = base * (1f - amplitude + amplitude * wave)
                val x = cx + radius * cos(angle).toFloat()
                val y = cy + radius * sin(angle).toFloat()
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
        }
    }
    return path
}

/**
 * Поворачивает заранее построенный базовый контур через android.graphics.Matrix.
 * Синусы/косинусы при этом не пересчитываются на каждом кадре.
 */
private fun rotatedShapePath(
    base: Path,
    matrix: Matrix,
    degrees: Float,
    cx: Float,
    cy: Float,
    target: android.graphics.Path
): Path {
    if (degrees == 0f) return base
    matrix.reset()
    matrix.postRotate(degrees, cx, cy)
    target.rewind()
    base.asAndroidPath().transform(matrix, target)
    return target.asComposePath()
}

/** Shape для clip(): используется там, где нужен обычный Modifier.clip. */
class AvatarShape(
    private val kind: AvatarShapeKind,
    private val lobesHint: Float = 0f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline = Outline.Generic(avatarShapePath(size, kind, lobesHint))
}

/** «Cover» для уже декодированного локального или сетевого битмапа. */
private fun DrawScope.drawCoverBitmap(image: ImageBitmap) {
    if (image.width <= 0 || image.height <= 0) return
    val factor = maxOf(
        size.width / image.width.toFloat(),
        size.height / image.height.toFloat()
    )
    val drawWidth = image.width * factor
    val drawHeight = image.height * factor
    translate(
        left = (size.width - drawWidth) / 2f,
        top = (size.height - drawHeight) / 2f
    ) {
        scale(scaleX = factor, scaleY = factor, pivot = Offset.Zero) {
            drawImage(image)
        }
    }
}

/** Минималистичное привидение: круглая голова и волнистый низ. */
private fun DrawScope.drawGhost(
    center: Offset,
    radius: Float,
    body: Color,
    eyes: Color
) {
    if (radius <= 0f) return
    val path = Path()
    val cx = center.x
    val cy = center.y
    val r = radius
    path.moveTo(cx - r, cy + r * 0.2f)
    path.arcTo(
        rect = Rect(cx - r, cy - r * 1.05f, cx + r, cy + r * 0.95f),
        startAngleDegrees = 180f,
        sweepAngleDegrees = 180f,
        forceMoveTo = false
    )
    val bottom = cy + r * 0.95f
    path.lineTo(cx + r, bottom)
    val segment = (2f * r) / 3f
    var x = cx + r
    repeat(3) {
        path.quadraticTo(x - segment * 0.25f, bottom - r * 0.34f, x - segment * 0.5f, bottom)
        path.quadraticTo(x - segment * 0.75f, bottom - r * 0.34f, x - segment, bottom)
        x -= segment
    }
    path.lineTo(cx - r, cy + r * 0.2f)
    path.close()
    drawPath(path, body)
    drawCircle(
        color = eyes,
        radius = r * 0.14f,
        center = Offset(cx - r * 0.34f, cy - r * 0.16f)
    )
    drawCircle(
        color = eyes,
        radius = r * 0.14f,
        center = Offset(cx + r * 0.34f, cy - r * 0.16f)
    )
}

/**
 * Кэш декодированных аватарок. Ограничен не числом записей, а памятью:
 * восьмая часть кучи процесса, поэтому длинная лента не раздувает Bitmap-и.
 */
private val avatarMemoryCache = object : LruCache<String, ImageBitmap>(
    (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceAtLeast(4 * 1024)
) {
    override fun sizeOf(key: String, value: ImageBitmap): Int =
        (value.width.toLong() * value.height * 4L / 1024L).toInt().coerceAtLeast(1)
}

/** Во сколько раз уменьшить картинку, чтобы она была не больше [target] пикселей. */
private fun decodeSampleSize(width: Int, height: Int, target: Int): Int {
    var sample = 1
    while (width / sample > target || height / sample > target) sample *= 2
    return sample
}

/** Размер, в который реально рисуется аватарка: dp × плотность, с разумным потолком. */
private fun avatarTargetPx(context: Context, size: Dp): Int {
    val px = (size.value * context.resources.displayMetrics.density).toInt()
    return px.coerceIn(64, 512)
}

/** Декодирует локальное фото (file://, content:// или полный путь) с downscale. */
private fun decodeLocalAvatar(context: Context, raw: String, targetPx: Int): ImageBitmap? {
    return runCatching {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return@runCatching null
        val uri = Uri.parse(trimmed)
        val scheme = uri.scheme?.lowercase()
        val filePath: String? = when {
            scheme == "file" -> uri.path?.takeIf { it.isNotBlank() }
                ?: trimmed.removePrefix("file://").takeIf { it.isNotBlank() }
            scheme == null && trimmed.startsWith("/") -> trimmed
            else -> null
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        when {
            filePath != null -> BitmapFactory.decodeFile(filePath, bounds)
            scheme == "content" -> context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            else -> return@runCatching null
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        val options = BitmapFactory.Options().apply {
            inSampleSize = decodeSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val bitmap = when {
            filePath != null -> BitmapFactory.decodeFile(filePath, options)
            scheme == "content" -> context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
            else -> null
        }
        bitmap?.asImageBitmap()
    }.getOrNull()
}

/** Последняя удачная картинка по URL: не даёт аватарке мигнуть буквой при рекомпозиции. */
private val recentAvatarCache = LruCache<String, ImageBitmap>(96)

/**
 * Постоянный дисковый кэш картинок. Лежит в filesDir/img_cache, а не в
 * cacheDir: систему нельзя «попросить» очистить его между запусками,
 * поэтому аватарки и иконки не пропадают в букву после перезапуска.
 */
private fun avatarDiskDir(context: Context): File =
    File(context.filesDir, "img_cache").apply { runCatching { mkdirs() } }

private fun urlFileName(url: String): String {
    val digest = MessageDigest.getInstance("SHA-1")
        .digest(url.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

private fun avatarDiskFile(context: Context, url: String): File {
    return File(avatarDiskDir(context), urlFileName(url))
}

/** Старый кэш в cacheDir/avatars — читаем, чтобы перенести в постоянный. */
private fun legacyAvatarDiskFile(context: Context, url: String): File =
    File(File(context.cacheDir, "avatars"), urlFileName(url))

/**
 * Скачивает сетевой avatarUrl в фоне через HttpURLConnection, кэширует
 * байты на диск (cacheDir/avatars) и декодирует в Bitmap. Повторные
 * запуски читают файл с диска — без сети и без мигания буквой.
 */
private fun readDiskBytes(file: File): ByteArray? {
    if (!file.exists() || file.length() <= 0L) return null
    return runCatching { file.readBytes() }.getOrNull()?.takeIf { it.isNotEmpty() }
}

/** Одна попытка скачать картинку по сети. Возвращает байты или null. */
private fun downloadBytes(url: String): ByteArray? {
    return runCatching {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 12_000
            connection.readTimeout = 20_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("Accept", "image/*")
            connection.setRequestProperty("User-Agent", "GhastlyStore/1.0")
            val code = connection.responseCode
            if (code !in 200..299) return@runCatching null
            connection.inputStream.use { it.readBytes() }.takeIf { it.isNotEmpty() }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}

/**
 * Скачивает сетевую картинку в фоне через HttpURLConnection, кэширует
 * байты на диске (filesDir/img_cache) и декодирует в Bitmap. Повторные
 * запуски читают файл с диска — без сети и без мигания буквой.
 * При обрыве/VPN делает несколько повторных попыток.
 */
private fun loadRemoteAvatar(context: Context, raw: String, targetPx: Int): ImageBitmap? {
    return runCatching {
        val url = raw.trim()
        if (url.isEmpty()) return@runCatching null
        val diskFile = avatarDiskFile(context, url)
        val legacyFile = legacyAvatarDiskFile(context, url)
        val diskBytes = readDiskBytes(diskFile) ?: readDiskBytes(legacyFile)?.also { bytes ->
            // Переносим старый кэш из cacheDir в постоянный filesDir/img_cache.
            runCatching {
                val tmp = File(diskFile.parentFile, "${diskFile.name}.tmp")
                tmp.writeBytes(bytes)
                if (!tmp.renameTo(diskFile)) {
                    tmp.copyTo(diskFile, overwrite = true)
                    tmp.delete()
                }
            }
        }
        val bytes = diskBytes ?: run {
            // До трёх попыток: сеть/VPN может моргнуть на первом запросе.
            var downloaded: ByteArray? = null
            for (attempt in 0 until 3) {
                downloaded = downloadBytes(url)
                if (downloaded != null) break
                if (attempt < 2) runCatching { Thread.sleep(600L * (attempt + 1)) }
            }
            val result = downloaded ?: return@runCatching null
            // Пишем атомарно через временный файл, чтобы не оставить огрызок.
            runCatching {
                val tmp = File(diskFile.parentFile, "${diskFile.name}.tmp")
                tmp.writeBytes(result)
                if (!tmp.renameTo(diskFile)) {
                    tmp.copyTo(diskFile, overwrite = true)
                    tmp.delete()
                }
            }
            result
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        val options = BitmapFactory.Options().apply {
            inSampleSize = decodeSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
    }.getOrNull()
}

/**
 * Общий загрузчик картинок (аватарки, иконки приложений).
 * Порядок: память (LruCache) → постоянный диск (filesDir/img_cache) →
 * сеть с повторными попытками. Пока грузится новая — старая картинка
 * остаётся на экране, поэтому буква не мелькает при рекомпозиции,
 * смене размера или медленном VPN.
 */
@Composable
private fun rememberCachedBitmap(imageUrl: String, targetPx: Int): ImageBitmap? {
    val context = LocalContext.current
    val requestKey = imageUrl.trim()
    val isLocalImage = requestKey.startsWith("file:", ignoreCase = true) ||
        requestKey.startsWith("content:", ignoreCase = true) ||
        requestKey.startsWith("/")
    val remoteUrl = requestKey.takeIf {
        it.startsWith("http://", ignoreCase = true) ||
            it.startsWith("https://", ignoreCase = true)
    }
    val cacheKey = if (requestKey.isEmpty()) "" else "$requestKey@$targetPx"
    val fallbackBitmap = if (requestKey.isEmpty()) null else {
        avatarMemoryCache.get(cacheKey) ?: recentAvatarCache.get(requestKey)
    }
    val imageBitmap by produceState<ImageBitmap?>(
        initialValue = fallbackBitmap,
        key1 = cacheKey
    ) {
        if (cacheKey.isEmpty()) {
            value = null
            return@produceState
        }
        val cached = avatarMemoryCache.get(cacheKey)
        if (cached != null) {
            recentAvatarCache.put(requestKey, cached)
            value = cached
            return@produceState
        }
        var loaded: ImageBitmap? = null
        // Несколько попыток: при обрыве сети/VPN не оседаем в букву.
        for (attempt in 0 until 3) {
            loaded = withContext(Dispatchers.IO) {
                when {
                    isLocalImage -> decodeLocalAvatar(context, requestKey, targetPx)
                    remoteUrl != null -> loadRemoteAvatar(context, remoteUrl, targetPx)
                    else -> null
                }
            }
            if (loaded != null) break
            if (attempt < 2) delay(700L * (attempt + 1))
        }
        if (loaded != null) {
            avatarMemoryCache.put(cacheKey, loaded)
            recentAvatarCache.put(requestKey, loaded)
            value = loaded
        } else {
            // Не сбрасываем уже показанную картинку в пустую букву из-за
            // случайного обрыва сети — оставляем последнюю удачную.
            value = recentAvatarCache.get(requestKey)
        }
    }
    // Если картинка уже была загружена — показываем её сразу,
    // даже пока новый размер декодируется в фоне.
    return imageBitmap ?: fallbackBitmap
}

/** Иконка приложения из того же постоянного кэша (filesDir/img_cache). */
@Composable
fun rememberCachedImage(url: String, targetPx: Int = 256): ImageBitmap? =
    rememberCachedBitmap(url, targetPx)

/**
 * Аватарка-фигура: фото внутри обрезается по выбранной форме,
 * вращается только сама маска, сама картинка остаётся ровной.
 * ghostFrame рисует эксклюзивную сине-зелёную переливающуюся обводку
 * с парящими привидениями — только для создателя.
 */
@Composable
fun CookieAvatar(
    imageUrl: String,
    name: String,
    size: Dp = 96.dp,
    shape: AvatarShapeKind = AvatarShapeKind.COOKIE,
    spin: Boolean = true,
    ghostFrame: Boolean = false,
    modifier: Modifier = Modifier,
    nyOutline: NyOutline? = null,
    nyAccessory: NyAccessory? = null,
    avatarFrame: String = "",
    avatarAccessory: String = "",
    rotationProvider: (() -> Float)? = null,
    nyPhaseProvider: (() -> Float)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val canvasSize = with(density) {
        val px = size.roundToPx().coerceAtLeast(1)
        Size(px.toFloat(), px.toFloat())
    }
    // Базовые контуры строятся один раз на (shape, size), а на кадрах
    // только вращаются матрицей — без пересчёта тригонометрии.
    val baseShellPath = remember(shape, canvasSize) {
        avatarShapePath(canvasSize, shape, 0f)
    }
    val baseGhostRingPath = remember(shape, canvasSize) {
        val minSide = min(canvasSize.width, canvasSize.height)
        avatarShapePath(canvasSize, shape, 0f, inset = minSide * 0.05f)
    }
    val baseGhostInnerRingPath = remember(shape, canvasSize) {
        val minSide = min(canvasSize.width, canvasSize.height)
        avatarShapePath(
            canvasSize,
            shape,
            0f,
            inset = minSide * 0.05f + minSide * 0.032f
        )
    }
    val rotationMatrix = remember { Matrix() }
    val rotatedShellNative = remember { android.graphics.Path() }
    val rotatedGhostRingNative = remember { android.graphics.Path() }
    val rotatedGhostInnerNative = remember { android.graphics.Path() }
    // Каждый пользователь показывает строго свою обводку и аксессуар
    // из своего Profile. Пустая строка = никакой обводки.
    val frameId = avatarFrame.trim().lowercase()
    val accessoryId = avatarAccessory.trim().lowercase()
    val showGhost = frameId == "ghost" || (frameId.isEmpty() && ghostFrame)
    val frameOutline = when (frameId) {
        "ice" -> NyOutline.ICE
        "candy" -> NyOutline.CANDY
        "garland_pro" -> NyOutline.GARLAND_PRO
        else -> NyOutline.NONE
    }
    val frameAccessory = when (accessoryId) {
        "icicle" -> NyAccessory.ICICLE
        "hat" -> NyAccessory.HAT
        "garland" -> NyAccessory.GARLAND
        "candy_cane" -> NyAccessory.CANDY_CANE
        "royal_santa" -> NyAccessory.ROYAL_SANTA
        else -> NyAccessory.NONE
    }
    // Вращение считаем по кадрам, а не через rememberInfiniteTransition:
    // если в системе отключены анимации, infinite-переход замирает и форма
    // «не крутится». withFrameNanos работает в любом случае.
    var maskAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(spin, rotationProvider != null) {
        if (!spin || rotationProvider != null) {
            maskAngle = 0f
            return@LaunchedEffect
        }
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    maskAngle = (maskAngle + dt * 22.5f) % 360f
                }
                last = now
            }
        }
    }

    // Новогодние обводка и аксессуар: явные параметры нужны только для
    // примерочной, в остальных местах берём поля avatar_frame/avatar_accessory
    // конкретного пользователя (без глобального налипания по нику).
    val nyLook = if (nyOutline != null || nyAccessory != null) {
        NyLook(
            outline = nyOutline ?: NyOutline.NONE,
            accessory = nyAccessory ?: NyAccessory.NONE
        )
    } else {
        NyLook(outline = frameOutline, accessory = frameAccessory)
    }
    val nyAnimated = nyLook.outline != NyOutline.NONE || nyLook.accessory != NyAccessory.NONE
    var nyPhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(nyAnimated, nyPhaseProvider != null) {
        if (!nyAnimated || nyPhaseProvider != null) {
            nyPhase = 0f
            return@LaunchedEffect
        }
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    nyPhase = (nyPhase + dt * 0.12f) % 1f
                }
                last = now
            }
        }
    }

    // Обводку создателя анимируем только когда она реально рисуется,
    // чтобы каждая аватарка в лентах не крутила бесконечный transition впустую.
    val ghostShell = if (showGhost) {
        val ghostTransition = rememberInfiniteTransition(label = "ghostFrame")
        val ghostShimmer by ghostTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing)
            ),
            label = "ghostShimmer"
        )
        val ghostFloat by ghostTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7800, easing = LinearEasing)
            ),
            label = "ghostFloat"
        )
        Pair(ghostShimmer, ghostFloat)
    } else {
        Pair(0f, 0f)
    }

    // Локальный файл (filesDir/avatar_... через file://, content:// или путь)
    // декодируем через BitmapFactory сразу, без сети и Coil. Сетевой
    // avatarUrl (http/https) скачиваем в фоне через HttpURLConnection.
    // Если ссылка пустая/битая или декодирование не удалось — рисуем букву.
    // Ключ кэша включает размер: аватарка 36.dp не должна декодироваться в 512px.
    val targetPx = avatarTargetPx(context, size)
    val shownBitmap = rememberCachedBitmap(imageUrl, targetPx)
    val hasPhoto = shownBitmap != null
    // Пока фото грузится или ссылка битая — показываем букву, а не пустоту.
    val showLetter = !hasPhoto

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val fillBrush = Brush.linearGradient(
        listOf(primary.copy(alpha = 0.30f), tertiary.copy(alpha = 0.34f))
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val minSide = this.size.minDimension
            // Провайдеры читаются только здесь, в draw-фазе: внешние часы
            // с верхнего уровня экрана не рекомпозируют аватарку на кадре.
            val rotationDeg = if (rotationProvider != null) {
                rotationProvider().mod(360f)
            } else if (spin) {
                maskAngle
            } else {
                0f
            }
            val nyPhaseValue = nyPhaseProvider?.invoke() ?: nyPhase
            // Вращается только фигурная маска и обводка: базовый Path
            // поворачивается матрицей, а фото рисуется строго прямо.
            val shellPath = rotatedShapePath(
                baseShellPath,
                rotationMatrix,
                rotationDeg,
                center.x,
                center.y,
                rotatedShellNative
            )
            clipPath(shellPath) {
                if (hasPhoto) {
                    // Страховка: даже если битмап окажется странным,
                    // рисуем градиент вместо падения на весь экран.
                    try {
                        val bitmap = shownBitmap
                        if (bitmap != null) {
                            drawCoverBitmap(bitmap)
                        }
                    } catch (ignored: Throwable) {
                        drawPath(shellPath, fillBrush)
                    }
                } else {
                    drawPath(shellPath, fillBrush)
                }
            }
                if (showGhost) {
                    val ringPath = rotatedShapePath(
                        baseGhostRingPath,
                        rotationMatrix,
                        rotationDeg,
                        center.x,
                        center.y,
                        rotatedGhostRingNative
                    )
                    val shimmer = ghostShell.first / 360f
                    // Мягкое изумрудно-лазурное сияние вокруг контура.
                    val glowBrush = Brush.sweepGradient(
                        0.0f to GhostGreen.copy(alpha = 0.30f),
                        0.30f to GhostBlue.copy(alpha = 0.34f),
                        0.55f to Color(0xFF8B7BFF).copy(alpha = 0.26f),
                        0.80f to GhostBlue.copy(alpha = 0.30f),
                        1.0f to GhostGreen.copy(alpha = 0.30f),
                        center = center
                    )
                    drawPath(
                        path = ringPath,
                        brush = glowBrush,
                        style = Stroke(width = minSide * 0.13f)
                    )
                    val brush = Brush.sweepGradient(
                        0.0f to GhostGreen,
                        0.22f to Color(0xFF9CFFEA),
                        0.45f to GhostBlue,
                        0.68f to Color(0xFF6E8BFF),
                        0.86f to GhostBlue,
                        1.0f to GhostGreen,
                        center = center
                    )
                    drawPath(
                        path = ringPath,
                        brush = brush,
                        style = Stroke(width = minSide * 0.052f, cap = StrokeCap.Round)
                    )
                    // Бегущие белые блики по контуру. Сдвиг фазы за полный
                    // цикл равен ровно одному периоду пунктира, поэтому на
                    // стыке цикла нет рывка.
                    val dashOn = minSide * 0.14f
                    val dashOff = minSide * 0.62f
                    drawPath(
                        path = ringPath,
                        color = Color.White.copy(alpha = 0.78f),
                        style = Stroke(
                            width = minSide * 0.015f,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(
                                intervals = floatArrayOf(dashOn, dashOff),
                                phase = shimmer * (dashOn + dashOff)
                            )
                        )
                    )
                    // Второй тонкий контур внутри для эффекта стеклянной кромки.
                    val innerRing = rotatedShapePath(
                        baseGhostInnerRingPath,
                        rotationMatrix,
                        rotationDeg,
                        center.x,
                        center.y,
                        rotatedGhostInnerNative
                    )
                    drawPath(
                        path = innerRing,
                        color = Color.White.copy(alpha = 0.22f),
                        style = Stroke(width = minSide * 0.010f)
                    )
                }
                if (nyLook.outline != NyOutline.NONE) {
                    rotate(degrees = rotationDeg, pivot = center) {
                        drawNyAvatarOutline(nyLook.outline, shape, nyPhaseValue)
                    }
                }
            if (nyLook.accessory != NyAccessory.NONE) {
                drawNyAvatarAccessory(nyLook.accessory, nyPhaseValue)
            }
            if (showGhost) {
                val shimmer = ghostShell.first / 360f
                // Блики-звёздочки, облетающие контур в противофазе привидениям.
                val orbit = minSide * 0.43f
                for (index in 0 until 4) {
                    val angle = -ghostShell.second + index * (PI / 2.0).toFloat()
                    val sx = center.x + orbit * cos(angle)
                    val sy = center.y + orbit * sin(angle)
                    val pulse = 0.65f + 0.35f * sin(ghostShell.second * 2f + index).toFloat()
                    val len = minSide * 0.055f * pulse
                    val sparkColor = if (index % 2 == 0) {
                        Color(0xFFFFF6C2).copy(alpha = 0.85f)
                    } else {
                        Color.White.copy(alpha = 0.85f)
                    }
                    drawLine(
                        color = sparkColor,
                        start = Offset(sx - len, sy),
                        end = Offset(sx + len, sy),
                        strokeWidth = minSide * 0.014f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = sparkColor,
                        start = Offset(sx, sy - len),
                        end = Offset(sx, sy + len),
                        strokeWidth = minSide * 0.014f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color.White,
                        radius = minSide * 0.014f * pulse,
                        center = Offset(sx, sy)
                    )
                }
                // 4 парящих мини-привидения с мягким ореолом.
                val ghostRadius = minSide * 0.075f
                for (index in 0 until 4) {
                    val baseAngle = (index * (2 * PI / 4)).toFloat()
                    val phase = baseAngle + ghostShell.second
                    val bob = sin(ghostShell.second * 2f + index * 1.3f) * (minSide * 0.020f)
                    val centerGhost = Offset(
                        x = center.x + orbit * cos(phase),
                        y = center.y + orbit * sin(phase) + bob
                    )
                    val alpha = 0.78f + 0.22f * sin(ghostShell.second + index).toFloat()
                    val body = if (index % 2 == 0) GhostGreen else GhostBlue
                    // Ореол вокруг привидения.
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                body.copy(alpha = 0.34f),
                                body.copy(alpha = 0f)
                            ),
                            center = centerGhost,
                            radius = ghostRadius * 2.1f
                        ),
                        radius = ghostRadius * 2.1f,
                        center = centerGhost
                    )
                    drawGhost(
                        center = centerGhost,
                        radius = ghostRadius,
                        body = body.copy(alpha = alpha.coerceIn(0.65f, 1f)),
                        eyes = Color(0xFF071826).copy(alpha = 0.8f)
                    )
                    // Маленький блик на макушке привидения.
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f * shimmer + 0.25f),
                        radius = ghostRadius * 0.20f,
                        center = Offset(
                            centerGhost.x - ghostRadius * 0.28f,
                            centerGhost.y - ghostRadius * 0.38f
                        )
                    )
                }
            }
        }
        if (showLetter) {
            Text(
                text = name.trim().take(1).uppercase().ifBlank { "?" },
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Единая аватарка пользователя для всего приложения.
 *
 * Внутри — та же форма, что человек выбрал в настройках профиля
 * (печенька, клевер, круг, сквиркл, цветок). Используется в шапке,
 * ленте, комментариях, отзывах, списке чатов и в самом чате.
 */
@Composable
fun UserAvatar(
    avatarUrl: String,
    name: String,
    shape: AvatarShapeKind = AvatarShapeKind.COOKIE,
    size: Dp = 42.dp,
    spin: Boolean = false,
    ghostFrame: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    nyOutline: NyOutline? = null,
    nyAccessory: NyAccessory? = null,
    avatarFrame: String = "",
    avatarAccessory: String = "",
    rotationProvider: (() -> Float)? = null,
    nyPhaseProvider: (() -> Float)? = null
) {
    CookieAvatar(
        imageUrl = avatarUrl,
        name = name,
        size = size,
        shape = shape,
        spin = spin,
        ghostFrame = ghostFrame,
        modifier = if (onClick != null) modifier.springClick(onClick) else modifier,
        nyOutline = nyOutline,
        nyAccessory = nyAccessory,
        avatarFrame = avatarFrame,
        avatarAccessory = avatarAccessory,
        rotationProvider = rotationProvider,
        nyPhaseProvider = nyPhaseProvider
    )
}

/** Мини-превью фигуры для выбора в настройках профиля. */
@Composable
fun ShapePreview(
    kind: AvatarShapeKind,
    selected: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp
) {
    val active = MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.outline
    val fill: Color = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    Canvas(modifier = modifier.size(size)) {
        val path = avatarShapePath(this.size, kind)
        drawPath(path, fill)
        drawPath(
            path = path,
            color = if (selected) active else idle,
            style = Stroke(width = (if (selected) 2f else 1.2f).dp.toPx())
        )
        if (selected) {
            drawCircle(
                color = active,
                radius = abs(this.size.minDimension * 0.09f),
                center = Offset(this.size.width / 2f, this.size.height / 2f)
            )
        }
    }
}
