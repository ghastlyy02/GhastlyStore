package com.ghastlystore.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

/**
 * Панель главных действий карточки приложения.
 * MD3 — интерактивные пружинные группы кнопок с тональной палитрой и
 * волнистым прогрессом; Liquid Glass — капсульные стеклянные кнопки
 * с ростом/растяжением и собственной оптической полосой прогресса.
 */
@Composable
fun GhastlyAppActionArea(
    state: StoreState,
    app: StoreApp,
    mode: AppActionState,
    fileBusy: Boolean,
    fileProgress: Float,
    onFileBusy: (Boolean) -> Unit,
    onFileProgress: (Float) -> Unit
) {
    val context = LocalContext.current
    val style = LocalGhastlyUiStyle.current
    val dark = LocalGhastlyDark.current
    val seed = remember(app.name, app.cardColor, dark) { ghastlySeedForApp(app) }
    val palette = remember(seed, dark) { ghastlyTonalPalette(seed, dark) }

    val startFileDownload: () -> Unit = {
        if (!fileBusy) {
            if (app.apkUrl.isBlank()) {
                state.toast("Файл ещё не загружен автором")
            } else {
                val wallpaper = app.isWallpaper
                val fileName = fileDropName(app, wallpaper)
                onFileBusy(true)
                onFileProgress(0f)
                ApkInstaller.launchDownload(
                    context = context,
                    url = app.apkUrl,
                    fileName = fileName,
                    appId = app.id,
                    onProgress = { onFileProgress(it) },
                    onSuccess = { file ->
                        val saved = ApkInstaller.saveToPublic(
                            context = context,
                            file = file,
                            pictures = wallpaper,
                            fileName = fileName
                        )
                        onFileBusy(false)
                        onFileProgress(0f)
                        state.toast(
                            when {
                                saved == null -> "Не удалось сохранить файл"
                                wallpaper -> "Обои в Pictures/GhastlyStore"
                                else -> "Файл в Downloads/GhastlyStore"
                            }
                        )
                    },
                    onError = { error ->
                        onFileBusy(false)
                        onFileProgress(0f)
                        if (error !is CancellationException) {
                            state.toast(error.message ?: "Не удалось скачать файл")
                        }
                    }
                )
            }
        }
    }

    if (style == GhastlyUiStyle.LIQUID_GLASS) {
        when (mode) {
            AppActionState.COMING_SOON -> GhastlyGlassButton(
                text = "В разработке (скачивание пока недоступно)",
                onClick = { state.toast("В разработке (скачивание пока недоступно)") },
                modifier = Modifier.fillMaxWidth(),
                enabled = false,
                primary = false
            )
            AppActionState.IN_DEVELOPMENT -> GhastlyGlassButton(
                text = "В разработке (скачивание пока недоступно)",
                onClick = { state.toast("Приложение ещё в разработке") },
                modifier = Modifier.fillMaxWidth(),
                enabled = false,
                primary = false
            )
            AppActionState.DOWNLOADING -> Column(Modifier.fillMaxWidth()) {
                GhastlyGlassButton(
                    text = "Отмена",
                    onClick = { state.cancelDownload(app) },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.Close,
                    primary = false,
                    active = true
                )
                Spacer(Modifier.height(10.dp))
                GhastlyGlassProgressBar(
                    progress = state.downloadFraction,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            AppActionState.INSTALLING -> GhastlyGlassButton(
                text = "Установка...",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                enabled = false,
                primary = true,
                active = true
            )
            AppActionState.INSTALLED, AppActionState.UPDATE -> {
                val needsUpdate = mode == AppActionState.UPDATE
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GhastlyGlassButton(
                        text = "Удалить",
                        onClick = { state.uninstallApp(app) },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Delete,
                        primary = false
                    )
                    GhastlyGlassButton(
                        text = if (needsUpdate) "Обновить" else "Открыть",
                        onClick = {
                            if (needsUpdate) state.requestDownload(app)
                            else state.openInstalledApp(app)
                        },
                        modifier = Modifier.weight(1f),
                        icon = if (needsUpdate) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                        primary = true,
                        active = needsUpdate
                    )
                }
            }
            AppActionState.FILE_DROP -> Column(Modifier.fillMaxWidth()) {
                if (fileBusy) {
                    GhastlyGlassProgressBar(
                        progress = fileProgress,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                }
                GhastlyGlassButton(
                    text = if (fileBusy) "Скачивание ${(fileProgress * 100).toInt()}%" else app.actionLabel,
                    onClick = startFileDownload,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.Download,
                    primary = true,
                    active = fileBusy
                )
            }
            AppActionState.INSTALL -> GhastlyGlassButton(
                text = "Установить",
                onClick = { state.requestDownload(app) },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.Download,
                primary = true
            )
        }
        return
    }

    // ---------------- MD3 Expressive ----------------
    val groupContainer = palette.secondaryButton
    val groupContent = palette.title
    val groupActive = palette.primaryButton
    val groupActiveContent = palette.onPrimaryButton

    when (mode) {
        AppActionState.COMING_SOON -> GhastlyMd3PrimaryButton(
            text = "В разработке (скачивание пока недоступно)",
            onClick = { state.toast("В разработке (скачивание пока недоступно)") },
            modifier = Modifier.fillMaxWidth(),
            enabled = false,
            seed = seed
        )
        AppActionState.IN_DEVELOPMENT -> GhastlyMd3PrimaryButton(
            text = "В разработке (скачивание пока недоступно)",
            onClick = { state.toast("Приложение ещё в разработке") },
            modifier = Modifier.fillMaxWidth(),
            enabled = false,
            seed = seed
        )
        AppActionState.DOWNLOADING -> Column(Modifier.fillMaxWidth()) {
            GhastlyWavyProgressIndicator(
                progress = state.downloadFraction,
                active = true,
                modifier = Modifier.fillMaxWidth(),
                trackColor = palette.progressTrack,
                fillColor = palette.primaryButton,
                dividerColor = palette.onPrimaryButton
            )
            Spacer(Modifier.height(8.dp))
            GhastlyExpressiveButtonGroup(
                actions = listOf(
                    GhastlyGroupAction(
                        label = "Отмена",
                        onClick = { state.cancelDownload(app) },
                        icon = Icons.Rounded.Close,
                        active = true
                    )
                ),
                modifier = Modifier.fillMaxWidth(),
                containerColor = groupContainer,
                contentColor = groupContent,
                activeColor = groupActive,
                activeContentColor = groupActiveContent
            )
        }
        AppActionState.INSTALLING -> GhastlyExpressiveButtonGroup(
            actions = listOf(
                GhastlyGroupAction(
                    label = "Установка...",
                    onClick = {},
                    enabled = false,
                    active = true
                )
            ),
            modifier = Modifier.fillMaxWidth(),
            containerColor = groupContainer,
            contentColor = groupContent,
            activeColor = groupActive,
            activeContentColor = groupActiveContent
        )
        AppActionState.INSTALLED, AppActionState.UPDATE -> {
            val needsUpdate = mode == AppActionState.UPDATE
            GhastlyExpressiveButtonGroup(
                actions = listOf(
                    GhastlyGroupAction(
                        label = "Удалить",
                        onClick = { state.uninstallApp(app) },
                        icon = Icons.Rounded.Delete
                    ),
                    GhastlyGroupAction(
                        label = if (needsUpdate) "Обновить" else "Открыть",
                        onClick = {
                            if (needsUpdate) state.requestDownload(app)
                            else state.openInstalledApp(app)
                        },
                        icon = if (needsUpdate) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                        active = needsUpdate
                    )
                ),
                modifier = Modifier.fillMaxWidth(),
                containerColor = groupContainer,
                contentColor = groupContent,
                activeColor = groupActive,
                activeContentColor = groupActiveContent
            )
        }
        AppActionState.FILE_DROP -> Column(Modifier.fillMaxWidth()) {
            if (fileBusy) {
                GhastlyWavyProgressIndicator(
                    progress = fileProgress,
                    active = true,
                    modifier = Modifier.fillMaxWidth(),
                    trackColor = palette.progressTrack,
                    fillColor = palette.primaryButton,
                    dividerColor = palette.onPrimaryButton
                )
                Spacer(Modifier.height(8.dp))
            }
            GhastlyExpressiveButtonGroup(
                actions = listOf(
                    GhastlyGroupAction(
                        label = if (fileBusy) {
                            "Скачивание ${(fileProgress * 100).toInt()}%"
                        } else {
                            app.actionLabel
                        },
                        onClick = startFileDownload,
                        icon = Icons.Rounded.Download,
                        active = fileBusy
                    )
                ),
                modifier = Modifier.fillMaxWidth(),
                containerColor = groupContainer,
                contentColor = groupContent,
                activeColor = groupActive,
                activeContentColor = groupActiveContent
            )
        }
        AppActionState.INSTALL -> GhastlyExpressiveButtonGroup(
            actions = listOf(
                GhastlyGroupAction(
                    label = "Установить",
                    onClick = { state.requestDownload(app) },
                    icon = Icons.Rounded.Download
                )
            ),
            modifier = Modifier.fillMaxWidth(),
            containerColor = groupActive,
            contentColor = groupActiveContent,
            activeColor = groupActive,
            activeContentColor = groupActiveContent
        )
    }
}

/** Лёгкая стеклянная полоса прогресса для режима Liquid Glass. */
@Composable
fun GhastlyGlassProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val safe = progress.coerceIn(0f, 1f)
    val c = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .height(12.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.18f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(safe)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            c.primary.copy(alpha = 0.88f),
                            c.tertiary.copy(alpha = 0.94f)
                        )
                    )
                )
        )
    }
}
