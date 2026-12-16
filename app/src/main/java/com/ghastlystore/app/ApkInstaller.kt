package com.ghastlystore.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/** Этап установки APK: нужен экрану приложения для анимации вокруг иконки. */
enum class InstallStage { IDLE, DOWNLOADING, INSTALLING }

/**
 * Скачивание APK в cache/apk, чтение packageName из архива и запуск
 * системного установщика через FileProvider.
 */
object ApkInstaller {

    /**
     * Постоянный scope для загрузок. Он не привязан к composition, поэтому
     * уход с экрана или закрытие шторки не обрывает скачивание и не даёт
     * ошибку «The coroutine scope left the composition».
     */
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Колбэки возвращаем в главный поток: UI-состояние меняется безопасно. */
    private val mainHandler = Handler(Looper.getMainLooper())

    private var downloadJob: Job? = null

    /** Файл, который прямо сейчас качается, и цель для его удаления. */
    @Volatile
    private var currentFile: File? = null

    /** Идёт ли сейчас загрузка, запущенная через [launchDownload]. */
    val isDownloading: Boolean get() = downloadJob?.isActive == true

    /**
     * Отмена текущей загрузки: кнопка «Отмена» на экране приложения.
     * Корутина отменяется мгновенно, а недокачанный файл сразу удаляется,
     * чтобы следующий запуск не подхватил битый APK из кэша.
     */
    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        currentFile?.let { file ->
            try {
                if (file.exists()) file.delete()
            } catch (_: Throwable) {
            }
        }
        currentFile = null
    }

    /**
     * Загружает APK вне composition. Прогресс, успех и ошибка приходят
     * в главном потоке. Повторный вызов отменяет предыдущую загрузку.
     */
    fun launchDownload(
        context: Context,
        url: String,
        fileName: String,
        appId: String? = null,
        onProgress: (Float) -> Unit,
        onSuccess: (File) -> Unit,
        onError: (Throwable) -> Unit
    ): Job {
        val appContext = context.applicationContext
        downloadJob?.cancel()
        currentFile = null
        val job = downloadScope.launch {
            try {
                val file = download(
                    context = appContext,
                    url = url,
                    fileName = fileName,
                    appId = appId,
                    onProgress = { fraction -> mainHandler.post { onProgress(fraction) } }
                )
                currentFile = null
                mainHandler.post { onSuccess(file) }
            } catch (t: Throwable) {
                currentFile = null
                // Отмена — не ошибка сети: экран всё равно должен сбросить состояние.
                mainHandler.post { onError(t) }
            }
        }
        downloadJob = job
        return job
    }

    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun permissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )

    fun fileNameFor(name: String, version: String): String {
        val safeName = name
            .replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .trim('_')
            .ifBlank { "app" }
        val safeVersion = version
            .replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .trim('_')
        return if (safeVersion.isBlank()) "$safeName.apk" else "$safeName-$safeVersion.apk"
    }

    // ------------------------------------------------------ пакеты и запуск

    /** packageName прямо из скачанного APK, без установки. */
    fun packageNameOf(context: Context, file: File): String? = try {
        context.packageManager
            .getPackageArchiveInfo(file.path, 0)
            ?.packageName
            ?.takeIf { it.isNotBlank() }
    } catch (t: Throwable) {
        null
    }

    /** Установлена ли версия пакета на телефоне. */
    fun isPackageInstalled(context: Context, packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (t: Throwable) {
            false
        }
    }

    /** Версия установленного пакета (versionName), если он есть на устройстве. */
    fun installedVersion(context: Context, packageName: String?): String? {
        if (packageName.isNullOrBlank()) return null
        return try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(packageName, 0)?.versionName
        } catch (t: Throwable) {
            null
        }
    }

    /** Intent запуска установленного приложения. */
    fun launchIntent(context: Context, packageName: String?): Intent? {
        if (packageName.isNullOrBlank()) return null
        return try {
            context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } catch (t: Throwable) {
            null
        }
    }

    fun launch(context: Context, packageName: String?): Boolean {
        val intent = launchIntent(context, packageName) ?: return false
        return try {
            context.startActivity(intent)
            true
        } catch (t: Throwable) {
            false
        }
    }

    /** Системный диалог удаления приложения. */
    fun uninstallIntent(packageName: String?): Intent? {
        if (packageName.isNullOrBlank()) return null
        return Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun uninstall(context: Context, packageName: String?): Boolean {
        val intent = uninstallIntent(packageName) ?: return false
        return try {
            context.startActivity(intent)
            true
        } catch (t: Throwable) {
            false
        }
    }

    fun install(context: Context, file: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    // ------------------------------------------------- общая папка телефона

    /** Куда складывать скачанное: обои — Pictures/GhastlyStore, остальное — Downloads. */
    fun publicDir(context: Context, pictures: Boolean): File {
        @Suppress("DEPRECATION")
        val root = android.os.Environment.getExternalStoragePublicDirectory(
            if (pictures) {
                android.os.Environment.DIRECTORY_PICTURES
            } else {
                android.os.Environment.DIRECTORY_DOWNLOADS
            }
        )
        return File(root, "GhastlyStore").apply { mkdirs() }
    }

    /**
     * Кладёт скачанный файл в общую папку телефона.
     * Обои попадают в галерею (MediaScanner), виджеты — в Downloads.
     */
    fun saveToPublic(
        context: Context,
        file: File,
        pictures: Boolean,
        fileName: String = file.name
    ): File? = try {
        val target = File(publicDir(context, pictures), fileName)
        file.copyTo(target, overwrite = true)
        if (pictures) {
            android.media.MediaScannerConnection.scanFile(
                context,
                arrayOf(target.absolutePath),
                null,
                null
            )
        }
        target
    } catch (t: Throwable) {
        null
    }

    // --------------------------------------------------------------- загрузка

    /**
     * Качает APK и отдаёт точный прогресс 0f..1f. После скачивания читает
     * packageName из архива и запоминает его в LocalPrefs по id приложения.
     */
    suspend fun download(
        context: Context,
        url: String,
        fileName: String,
        appId: String? = null,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "apk").apply { mkdirs() }
        val target = File(directory, fileName)
        currentFile = target

        fun rememberPackage(file: File) {
            val pkg = packageNameOf(context, file) ?: return
            if (!appId.isNullOrBlank()) LocalPrefs.setApkPackage(context, appId, pkg)
        }

        if (target.exists() && target.length() > 0) {
            onProgress(1f)
            rememberPackage(target)
            return@withContext target
        }

        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "GhastlyStore/0.1")
        }

        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")

            val total = connection.contentLengthLong
            var downloaded = 0L
            var lastFraction = -1

            connection.inputStream.use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        // Кнопка «Отмена» на экране приложения отменяет корутину:
                        // проверяем это на каждом блоке и сразу выходим.
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            val fraction = (downloaded.toFloat() / total.toFloat())
                                .coerceIn(0f, 1f)
                            // Отдаём шаг не чаще 0.5%, чтобы не дёргать UI.
                            val step = (fraction * 200).toInt()
                            if (step != lastFraction) {
                                lastFraction = step
                                onProgress(fraction)
                            }
                        }
                    }
                }
            }

            if (target.length() == 0L) throw IOException("Пустой файл")

            if (target.length() < 10 * 1024) throw IOException("Файл слишком маленький — это не APK")

            val header = ByteArray(2)
            target.inputStream().use { it.read(header) }
            if (header[0] != 0x50.toByte() || header[1] != 0x4B.toByte()) {
                throw IOException("Ссылка не ведёт на APK")
            }

            onProgress(1f)
            rememberPackage(target)
            target
        } catch (e: Throwable) {
            // Любой обрыв, включая отмену корутины, не оставляет огрызок APK.
            try {
                if (target.exists()) target.delete()
            } catch (_: Throwable) {
            }
            throw e
        } finally {
            connection.disconnect()
        }
    }
}
