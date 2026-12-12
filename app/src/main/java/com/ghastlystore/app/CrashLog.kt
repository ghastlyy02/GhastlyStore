package com.ghastlystore.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Process
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Глобальный перехватчик вылетов.
 *
 * Любая необработанная ошибка сохраняется в files/last_crash.txt и открывает
 * отдельный экран CrashLog (он живёт в процессе «:crash», поэтому не умирает
 * вместе с упавшим процессом). В логе — полный стектрейс, модель телефона,
 * версия Android и версия приложения; лог можно скопировать одной кнопкой.
 */
object CrashLog {

    private const val FILE_NAME = "last_crash.txt"
    private const val PREFS = "crash_log"
    private const val KEY_PENDING = "pending"

    private fun logFile(context: Context): File = File(context.filesDir, FILE_NAME)

    /** Ставит глобальный обработчик. Вызывается в MainActivity.onCreate. */
    fun install(context: Context) {
        val app = context.applicationContext
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                write(app, thread, error)
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_PENDING, true)
                    .apply()
                val intent = Intent(app, CrashActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                    )
                }
                app.startActivity(intent)
                // Даём системе время поднять процесс :crash с экраном ошибки.
                Thread.sleep(500)
            } catch (ignored: Throwable) {
                // если экран показать не удалось — не мешаем системе закрыть приложение
            }
            Process.killProcess(Process.myPid())
            kotlin.system.exitProcess(10)
        }
    }

    /** Собирает и сохраняет лог. Возвращает текст, который увидит пользователь. */
    fun write(context: Context, thread: Thread?, error: Throwable): String {
        val text = buildText(context, thread, error)
        try {
            logFile(context).writeText(text)
        } catch (ignored: Throwable) {
            // нет доступа к файлу — экран всё равно покажет лог из памяти
        }
        lastText = text
        return text
    }

    @Volatile
    private var lastText: String? = null

    /** Последний лог: сначала пробуем память, потом файл. */
    fun read(context: Context): String? {
        lastText?.let { if (it.isNotBlank()) return it }
        return try {
            val file = logFile(context)
            if (file.exists()) file.readText().takeIf { it.isNotBlank() } else null
        } catch (ignored: Throwable) {
            null
        }
    }

    fun hasPending(context: Context): Boolean = try {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_PENDING, false)
    } catch (ignored: Throwable) {
        false
    }

    fun markViewed(context: Context) {
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_PENDING, false)
                .apply()
        } catch (ignored: Throwable) {
            // не критично
        }
    }

    fun clear(context: Context) {
        lastText = null
        try {
            logFile(context).delete()
        } catch (ignored: Throwable) {
            // не критично
        }
        markViewed(context)
    }

    private fun buildText(context: Context, thread: Thread?, error: Throwable): String {
        val time = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        val trace = StringWriter().also { writer ->
            PrintWriter(writer).use { printer -> error.printStackTrace(printer) }
        }.toString()
        return buildString {
            appendLine("GhastlyStore — CrashLog")
            appendLine("Время: $time")
            appendLine("Версия: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Устройство: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Поток: ${thread?.name ?: "неизвестно"}")
            appendLine("Ошибка: ${error.javaClass.name}: ${error.message ?: "—"}")
            appendLine()
            appendLine("Стектрейс:")
            append(trace)
            error.cause?.let { cause ->
                appendLine()
                appendLine("Причина: ${cause.javaClass.name}: ${cause.message ?: "—"}")
                val causeTrace = StringWriter().also { writer ->
                    PrintWriter(writer).use { printer -> cause.printStackTrace(printer) }
                }.toString()
                append(causeTrace)
            }
        }
    }
}

/** Отдельный экран ошибки. Живёт в процессе «:crash» и переживает падение. */
class CrashActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val log = CrashLog.read(applicationContext) ?: "Лог не найден"
        CrashLog.markViewed(applicationContext)
        setContent {
            MaterialTheme {
                CrashLogScreen(
                    log = log,
                    onRestart = {
                        val intent = packageManager.getLaunchIntentForPackage(packageName)
                            ?: Intent(this, MainActivity::class.java)
                        intent.addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP
                        )
                        try {
                            startActivity(intent)
                        } catch (ignored: Throwable) {
                            // если не получилось — просто закрываем экран
                        }
                        finishAffinity()
                    }
                )
            }
        }
    }
}

@Composable
private fun CrashLogScreen(log: String, onRestart: () -> Unit) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    val dark = Color(0xFF14131A)
    val soft = Color(0xFFE7E4EF)

    Surface(modifier = Modifier.fillMaxSize(), color = dark) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Приложение остановилось",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                text = "Ниже полный лог ошибки. Скопируйте его и отправьте разработчику — " +
                    "так баг найдётся быстрее. Данные и аккаунт не пострадали.",
                style = MaterialTheme.typography.bodySmall,
                color = soft.copy(alpha = 0.8f)
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1E1C26)
            ) {
                Text(
                    text = log,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    ),
                    color = soft
                )
            }

            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                        as? ClipboardManager
                    try {
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText("GhastlyStore crash log", log)
                        )
                        copied = true
                    } catch (ignored: Throwable) {
                        copied = false
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp)
            ) {
                Text(
                    text = if (copied) "Лог скопирован" else "Скопировать лог",
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp)
            ) {
                Text("Перезапустить приложение", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.size(2.dp))
        }
    }
}
