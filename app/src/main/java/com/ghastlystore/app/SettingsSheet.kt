package com.ghastlystore.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.MutableState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.random.Random
import kotlin.math.PI
import kotlin.math.sin

/**
 * Настройки в эстетике Google Pixel / Material You Expressive:
 * пастельная шапка с логотипом-печенькой, блок оформления с палитрами
 * и плотная бенто-сетка из шести реальных настроек приложения.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSettingsSheet(state: StoreState) {
    // Шторка закрывается только через аккуратный hide(): это не даёт
    // ModalBottomSheet размонтироваться в зависшем состоянии при смене темы.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = state.context
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()

    var confirmLogout by remember { mutableStateOf(false) }
    var appearanceOpen by remember { mutableStateOf(false) }
    var creatorOpen by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }
    var avatarOpen by remember { mutableStateOf(false) }
    var passwordOpen by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var handledCloseRequest by remember { mutableStateOf(state.appSettingsCloseRequest) }

    val clearTransientModals = {
        aboutOpen = false
        avatarOpen = false
        passwordOpen = false
        confirmLogout = false
        state.updateDialogOpen = false
    }

    val clearNestedOverlays = {
        appearanceOpen = false
        creatorOpen = false
        clearTransientModals()
    }

    val hideThenClose: (() -> Unit) -> Unit = { after ->
        if (!closing) {
            closing = true
            scope.launch {
                try {
                    if (sheetState.isVisible) sheetState.hide()
                } catch (_: Throwable) {
                } finally {
                    clearNestedOverlays()
                    state.closeAppSettings()
                    closing = false
                    after()
                }
            }
        }
    }

    // Системный «Назад» из MainActivity не размонтирует шторку: просим её
    // сначала красиво скрыться и только потом очищаем все флаги.
    LaunchedEffect(state.appSettingsCloseRequest) {
        val request = state.appSettingsCloseRequest
        if (request != handledCloseRequest) {
            handledCloseRequest = request
            clearNestedOverlays()
            try {
                if (sheetState.isVisible) sheetState.hide()
            } catch (_: Throwable) {
            } finally {
                clearNestedOverlays()
                state.closeAppSettings()
            }
        }
    }

    // Смена темы/палитры не должна оставлять вложенные модалки висеть:
    // сама шторка и открытая страница «Оформление» остаются на месте,
    // сбрасываются только временные диалоги/листы.
    LaunchedEffect(state.appearanceRevision) {
        clearTransientModals()
    }

    var autoplay by remember { mutableStateOf(LocalPrefs.videoAutoplay(context)) }
    var cacheBytes by remember { mutableStateOf(-1L) }
    var cacheBusy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        cacheBytes = withContext(Dispatchers.IO) { cacheSizeBytes(context) }
    }

    val sheetContainer by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.surfaceContainerLow,
        label = "settingsSheetContainer"
    )

    ModalBottomSheet(
        onDismissRequest = {
            clearNestedOverlays()
            state.closeAppSettings()
        },
        sheetState = sheetState,
        dragHandle = null,
        containerColor = sheetContainer
    ) {
        BackHandler(enabled = true) {
            when {
                confirmLogout -> confirmLogout = false
                aboutOpen -> aboutOpen = false
                avatarOpen -> avatarOpen = false
                passwordOpen -> passwordOpen = false
                state.updateDialogOpen -> state.updateDialogOpen = false
                appearanceOpen -> appearanceOpen = false
                creatorOpen -> creatorOpen = false
                else -> hideThenClose {}
            }
        }
        if (appearanceOpen) {
            AppearanceSettingsPage(
                state = state,
                onBack = { appearanceOpen = false }
            )
        } else if (creatorOpen) {
            CreatorPanelPage(
                state = state,
                onBack = { creatorOpen = false }
            )
        } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Жест прокрутки контента не должен тянуть саму шторку.
                .blockSheetDrag()
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 30.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Настройки",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            SettingsHero(state = state, onClose = { hideThenClose {} })
            Spacer(Modifier.height(16.dp))
            AppearanceEntry(state, onOpen = { appearanceOpen = true })
            Spacer(Modifier.height(14.dp))
            ExpressiveWavyDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                intensity = 0.5f
            )
            Spacer(Modifier.height(12.dp))
            if (state.profile?.username?.trim().equals("!Ghastly", ignoreCase = true) == true) {
                CreatorEntry(onOpen = { creatorOpen = true })
                Spacer(Modifier.height(12.dp))
            }
            SectionLabel(
                title = "Полезные настройки",
                subtitle = "Только то, что действительно что-то меняет"
            )
            Spacer(Modifier.height(12.dp))
            SettingsGrid(
                state = state,
                autoplay = autoplay,
                cacheLabel = if (cacheBytes < 0) "Считаем…" else formatSize(cacheBytes),
                cacheBusy = cacheBusy,
                onAvatar = { avatarOpen = true },
                onPassword = { passwordOpen = true },
                onClearCache = {
                    if (!cacheBusy) {
                        cacheBusy = true
                        scope.launch {
                            val freed = withContext(Dispatchers.IO) { clearAppCache(context) }
                            cacheBytes = withContext(Dispatchers.IO) { cacheSizeBytes(context) }
                            cacheBusy = false
                            state.toast("Очищено ${formatSize(freed)}")
                        }
                    }
                },
                onToggleAutoplay = {
                    autoplay = !autoplay
                    LocalPrefs.setVideoAutoplay(context, autoplay)
                    state.toast(
                        if (autoplay) "Видео запускается автоматически" else "Автозапуск видео выключен"
                    )
                },
                onGiftShop = { hideThenClose { state.openGiftShop() } },
                onFunZone = { hideThenClose { state.openFunZone() } },
                onAbout = { aboutOpen = true }
            )

            Spacer(Modifier.height(14.dp))
            ExpressiveWavyDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                color = MaterialTheme.colorScheme.tertiary,
                intensity = 0.42f
            )
            Spacer(Modifier.height(12.dp))
            UpdateSettingsCard(state = state)

            Spacer(Modifier.height(14.dp))
            ExpressiveWavyDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                intensity = 0.5f
            )
            Spacer(Modifier.height(14.dp))
            EventTeaser(
                onClick = { hideThenClose { state.openNyEvent() } }
            )
            Spacer(Modifier.height(14.dp))
            ExpressiveWavyDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                color = MaterialTheme.colorScheme.secondary,
                intensity = 0.42f
            )
            Spacer(Modifier.height(14.dp))
            PromoCard(state = state)

            Spacer(Modifier.height(16.dp))
            ExpressiveWavyDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                intensity = 0.38f
            )
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = { confirmLogout = true },
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Icon(
                    Icons.Rounded.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Выйти из аккаунта",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Выход стирает сессию на этом телефоне. Аккаунт и все посты " +
                    "остаются в Supabase — можно войти снова.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        }
    }

    if (avatarOpen) {
        AvatarStyleDialog(state = state, onClose = { avatarOpen = false })
    }

    if (passwordOpen) {
        PasswordDialog(state = state, onClose = { passwordOpen = false })
    }

    if (state.updateDialogOpen) {
        AppUpdateDialog(state = state)
    }

    if (aboutOpen) {
        AlertDialog(
            onDismissRequest = { aboutOpen = false },
            icon = { Icon(Icons.Rounded.Apps, contentDescription = null) },
            title = { Text("GhastlyStore", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    Text(
                        text = "Магазин приложений и игр сообщества: публикации, " +
                            "отзывы, лента, репосты и личные чаты.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Версия v${BuildConfig.VERSION_NAME} · сборка " +
                            "${BuildConfig.VERSION_CODE}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Автор и разработка — !Ghastly. Спасибо сообществу, " +
                            "тестерам и всем, кто присылает идеи и баг-репорты.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { aboutOpen = false }) { Text("Закрыть") }
            }
        )
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            icon = {
                Icon(
                    Icons.Rounded.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Выйти из аккаунта?", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    text = "Вы вернётесь на экран приветствия. Чтобы снова попасть " +
                        "в профиль, понадобится ник и пароль.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmLogout = false
                        state.logout()
                    }
                ) {
                    Text("Выйти", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text("Отмена") }
            }
        )
    }
}

// ---------------------------------------------------------------- шапка

@Composable
private fun SettingsHero(state: StoreState, onClose: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val primaryContainer by animateColorAsState(c.primaryContainer, label = "settingsHeroPrimary")
    val secondaryContainer by animateColorAsState(c.secondaryContainer, label = "settingsHeroSecondary")
    val tertiaryContainer by animateColorAsState(c.tertiaryContainer, label = "settingsHeroTertiary")
    val onPrimaryContainer by animateColorAsState(c.onPrimaryContainer, label = "settingsHeroOnPrimary")
    val surfaceColor by animateColorAsState(c.surface, label = "settingsHeroSurface")
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        primaryContainer,
                        secondaryContainer,
                        tertiaryContainer
                    )
                )
            )
    ) {
        ExpressiveHeaderGlow(
            modifier = Modifier.matchParentSize(),
            tint = Color.White,
            secondaryTint = c.tertiary,
            intensity = 0.9f
        )
        ExpressiveBentoPattern(
            modifier = Modifier.matchParentSize(),
            tint = onPrimaryContainer,
            seed = 3,
            intensity = 0.5f
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .pressableMaterial { onClose() },
                    shape = CircleShape,
                    color = surfaceColor.copy(alpha = 0.6f),
                    contentColor = c.onSurface
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.ArrowBack,
                            contentDescription = "Назад",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                TelegramPill { openUrl(state.context, "https://t.me/ghastlystore") }
            }

            Spacer(Modifier.height(4.dp))
            // Внутри фигуры-печеньки — настоящая иконка приложения, а не буква.
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(AvatarShape(AvatarShapeKind.COOKIE))
                    .background(
                        Brush.linearGradient(listOf(c.primary, c.tertiary))
                    )
                    .border(
                        width = 2.dp,
                        color = surfaceColor.copy(alpha = 0.85f),
                        shape = AvatarShape(AvatarShapeKind.COOKIE)
                    ),
                contentAlignment = Alignment.Center
            ) {
                LauncherIconPreview(
                    resId = R.mipmap.ic_launcher_default,
                    size = 64.dp
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "GhastlyStore",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (state.canPublishApps) {
                    Spacer(Modifier.width(6.dp))
                    DevBadge()
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = onPrimaryContainer.copy(alpha = 0.82f)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Магазин сообщества · Material You",
                style = MaterialTheme.typography.labelSmall,
                color = onPrimaryContainer.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TelegramPill(onClick: () -> Unit) {
    Surface(
        modifier = Modifier.springClick(onClick),
        shape = PillShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.62f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Send,
                contentDescription = null,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "@ghastlystore",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ----------------------------------------------------------- оформление

/** Карточка-вход в отдельный экран «Оформление» из главного списка настроек. */
@Composable
private fun AppearanceEntry(state: StoreState, onOpen: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val modeLabel = when (state.uiMode) {
        UiMode.LIGHT -> "светлая"
        UiMode.DARK -> "тёмная"
        UiMode.SYSTEM -> "как в системе"
    }
    val container by animateColorAsState(c.surfaceContainerHigh, label = "appearanceEntryContainer")
    val primaryContainer by animateColorAsState(c.primaryContainer, label = "appearanceEntryPrimary")
    val tertiaryContainer by animateColorAsState(c.tertiaryContainer, label = "appearanceEntryTertiary")
    val titleColor by animateColorAsState(c.onSurface, label = "appearanceEntryTitle")
    val subtitleColor by animateColorAsState(c.onSurfaceVariant, label = "appearanceEntrySubtitle")
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(container)
            .background(
                Brush.linearGradient(
                    listOf(
                        primaryContainer.copy(alpha = 0.52f),
                        container.copy(alpha = 0.92f),
                        tertiaryContainer.copy(alpha = 0.34f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.42f),
                        c.primary.copy(alpha = 0.20f),
                        c.outlineVariant.copy(alpha = 0.28f)
                    )
                ),
                shape = shape
            )
            .clipToBounds()
            .pressableMaterial(onOpen)
    ) {
        ExpressiveBentoPattern(
            modifier = Modifier.matchParentSize(),
            tint = c.primary,
            seed = 2,
            intensity = 0.85f
        )
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(AvatarShape(AvatarShapeKind.COOKIE))
                    .background(
                        Brush.linearGradient(listOf(primaryContainer, tertiaryContainer))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Aa",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = c.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Оформление",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor
                )
                Text(
                    text = "${state.theme.label} · $modeLabel · иконка и снег",
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = "Открыть оформление",
                tint = subtitleColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** Пункт «Панель создателя 👑» — виден строго аккаунту !Ghastly. */
@Composable
private fun CreatorEntry(onOpen: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .springClick(onOpen),
        shape = RoundedCornerShape(26.dp),
        color = c.tertiaryContainer.copy(alpha = 0.85f),
        contentColor = c.onTertiaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(AvatarShape(AvatarShapeKind.COOKIE))
                    .background(
                        Brush.linearGradient(
                            listOf(c.tertiaryContainer, c.primaryContainer)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = c.onTertiaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Панель создателя 👑",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Промокоды, выдача валюты и тест-режим !Ghastly",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.onTertiaryContainer.copy(alpha = 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = "Открыть панель создателя",
                tint = c.onTertiaryContainer,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** Отдельная вкладка «Оформление»: тема, 6 палитр, стиль, иконка и снег. */
@Composable
private fun AppearanceSettingsPage(state: StoreState, onBack: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val systemDark = isSystemInDarkTheme()
    val darkActive = when (state.uiMode) {
        UiMode.DARK -> true
        UiMode.LIGHT -> false
        UiMode.SYSTEM -> systemDark
    }
    val scroll = rememberScrollState()
    val sectionSurface by animateColorAsState(c.surfaceContainerHigh, label = "appearanceSectionSurface")
    val sectionBorder by animateColorAsState(c.outlineVariant, label = "appearanceSectionBorder")
    val titleColor by animateColorAsState(c.onSurface, label = "appearancePageTitle")
    val subtitleColor by animateColorAsState(c.onSurfaceVariant, label = "appearancePageSubtitle")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .blockSheetDrag()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 30.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .pressableMaterial(onBack),
                shape = CircleShape,
                color = sectionSurface,
                contentColor = titleColor
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.ArrowBack,
                        contentDescription = "Назад",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Оформление",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor
                )
                Text(
                    text = "Тема, палитра, стиль и иконка приложения",
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = sectionSurface,
            border = BorderStroke(1.dp, sectionBorder.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (darkActive) "Тёмная тема" else "Светлая тема",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor
                    )
                    Text(
                        text = if (darkActive) {
                            "Тёмные поверхности по всему приложению"
                        } else {
                            "Светлые поверхности по всему приложению"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = subtitleColor
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = darkActive,
                    onCheckedChange = { dark ->
                        state.selectUiMode(if (dark) UiMode.DARK else UiMode.LIGHT)
                    }
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        ExpressiveWavyDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            intensity = 0.45f
        )
        Spacer(Modifier.height(14.dp))
        SectionLabel(
            title = "Цветовая палитра",
            subtitle = "6 тем Material You — применяются сразу"
        )
        Spacer(Modifier.height(10.dp))
        UiTheme.values().toList().chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { theme ->
                    ThemePaletteCard(
                        theme = theme,
                        selected = state.theme == theme,
                        onClick = { state.selectTheme(theme) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(8.dp))
        ExpressiveWavyDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            color = c.tertiary,
            height = 12.dp,
            intensity = 0.38f
        )
        Spacer(Modifier.height(12.dp))
        SectionLabel(
            title = "Стиль интерфейса",
            subtitle = "Material You уже активен"
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            UiStyle.values().forEach { style ->
                StyleChip(
                    style = style,
                    active = style == UiStyle.MD3,
                    locked = style != UiStyle.MD3,
                    onClick = {
                        if (style == UiStyle.MD3) {
                            state.selectUiStyle(UiStyle.MD3)
                        } else {
                            state.toast("Стиль «${style.label}» скоро появится")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Expressive и Liquid Glass готовим к следующему обновлению.",
            style = MaterialTheme.typography.labelSmall,
            color = c.onSurfaceVariant
        )

        Spacer(Modifier.height(14.dp))
        ExpressiveWavyDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            intensity = 0.4f
        )
        Spacer(Modifier.height(14.dp))
        AppIconBento(state)

        Spacer(Modifier.height(16.dp))
        SnowToggleRow(state)
    }
}

@Composable
private fun ThemePaletteCard(
    theme: UiTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    val cardBackground by animateColorAsState(
        targetValue = if (selected) c.primaryContainer.copy(alpha = 0.55f) else c.surfaceContainerLow,
        label = "paletteCardBackground"
    )
    val cardBorder by animateColorAsState(
        targetValue = if (selected) c.primary else c.outlineVariant.copy(alpha = 0.45f),
        label = "paletteCardBorder"
    )
    val titleColor by animateColorAsState(c.onSurface, label = "paletteCardTitle")
    Surface(
        modifier = modifier.pressableMaterial(onClick),
        shape = RoundedCornerShape(22.dp),
        color = cardBackground,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = cardBorder
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    paletteColors(theme).forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (selected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Выбрана",
                        tint = c.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = theme.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = theme.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = c.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ------------------------------------------------------- иконка приложения

/** Пять сменных иконок: alias в манифесте + адаптивный ресурс для превью. */
private enum class AppIconOption(
    val alias: String,
    val title: String,
    @DrawableRes val iconRes: Int
) {
    DEFAULT(".IconDefault", "Pixel", R.mipmap.ic_launcher_default),
    MINECRAFT(".IconMinecraft", "Minecraft", R.mipmap.ic_launcher_minecraft),
    IOS26(".IconIos26", "iOS 26", R.mipmap.ic_launcher_ios26),
    PINK(".IconPink", "Розовая", R.mipmap.ic_launcher_pink),
    NEW_YEAR(".IconNewYear", "Новогодняя", R.mipmap.ic_launcher_newyear)
}

/**
 * Бенто-блок «Иконка приложения»: живой предпросмотр пяти иконок
 * и переключение alias через PackageManager (выбор помнит LocalPrefs).
 */
@Composable
private fun AppIconBento(state: StoreState) {
    val c = MaterialTheme.colorScheme
    val context = state.context
    var selected by remember { mutableStateOf(LocalPrefs.appIcon(context)) }
    var busy by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = c.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            Text(
                text = "Иконка приложения",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Значок на рабочем столе сменится через пару секунд",
                style = MaterialTheme.typography.labelSmall,
                color = c.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppIconOption.values().forEach { option ->
                    val active = option.alias == selected
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (active) {
                                        c.primary.copy(alpha = 0.16f)
                                    } else {
                                        c.surfaceContainerLowest.copy(alpha = 0.55f)
                                    }
                                )
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) c.primary else c.outlineVariant.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .springClick {
                                    if (!active && !busy) {
                                        busy = true
                                        selected = option.alias
                                        LocalPrefs.setAppIcon(context, option.alias)
                                        applyAppIcon(context, option.alias)
                                        busy = false
                                        state.toast("Иконка «${option.title}» включена")
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            LauncherIconPreview(resId = option.iconRes, size = 42.dp)
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = option.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) c.primary else c.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/** Рисует адаптивную иконку в Bitmap — Compose не умеет painterResource для adaptive-icon. */
@Composable
private fun LauncherIconPreview(@DrawableRes resId: Int, size: Dp) {
    val context = LocalContext.current
    val bitmap = remember(resId) {
        runCatching {
            val drawable = ContextCompat.getDrawable(context, resId)
                ?: return@runCatching null
            val px = 144
            val target = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(target)
            drawable.setBounds(0, 0, px, px)
            drawable.draw(canvas)
            target.asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.size(size)
        )
    }
}

/**
 * Включает выбранный alias и выключает остальные.
 * DONT_KILL_APP — иначе смена иконки закрывает запущенное приложение.
 */
private fun applyAppIcon(context: Context, alias: String) {
    val pm = context.packageManager
    val packageName = context.packageName
    AppIconOption.values().forEach { option ->
        val component = ComponentName(packageName, packageName + option.alias)
        val state = if (option.alias == alias) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        runCatching {
            pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
        }
    }
}

@Composable
private fun PaletteDot(theme: UiTheme, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.1f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "paletteScale"
    )
    Box(
        modifier = Modifier
            .size(38.dp)
            .springClick(onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size((34 * scale).dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(paletteColors(theme)))
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = theme.label,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

private fun paletteColors(theme: UiTheme): List<Color> = when (theme) {
    UiTheme.OCEAN -> listOf(Color(0xFF006A60), Color(0xFF3D6473), Color(0xFF9FF2E4))
    UiTheme.LAVENDER -> listOf(Color(0xFF6750A4), Color(0xFF7D5260), Color(0xFFEADDFF))
    UiTheme.MATCHA -> listOf(Color(0xFF53622F), Color(0xFF7E5636), Color(0xFFD7E8AE))
    UiTheme.CORAL -> listOf(Color(0xFF9C4146), Color(0xFF8B5000), Color(0xFFFFDADA))
    UiTheme.SKY -> listOf(Color(0xFF0B57D0), Color(0xFF00639B), Color(0xFFD3E3FD))
    UiTheme.HONEY -> listOf(Color(0xFF7A5900), Color(0xFF4A6363), Color(0xFFFFDF9E))
}

@Composable
private fun StyleChip(
    style: UiStyle,
    active: Boolean,
    locked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val background by animateColorAsState(
        targetValue = if (active) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        label = "styleChipBackground"
    )
    val foreground by animateColorAsState(
        targetValue = if (active) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "styleChipContent"
    )
    Surface(
        modifier = modifier.pressableMaterial(onClick),
        shape = PillShape,
        color = background,
        contentColor = foreground
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (active) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = foreground,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                } else if (locked) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = foreground,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = if (style == UiStyle.MD3) "Material You" else style.label,
                    color = foreground,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            if (locked) {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = PillShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = "Скоро появится",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------- плитки

@Composable
private fun SettingsGrid(
    state: StoreState,
    autoplay: Boolean,
    cacheLabel: String,
    cacheBusy: Boolean,
    onAvatar: () -> Unit,
    onPassword: () -> Unit,
    onClearCache: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onGiftShop: () -> Unit,
    onFunZone: () -> Unit,
    onAbout: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SettingsTile(
                title = "Стиль аватарки",
                subtitle = "Форма, вращение и панелька",
                icon = Icons.Rounded.Face,
                container = c.primaryContainer,
                contentColor = c.onPrimaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .height(136.dp),
                onClick = onAvatar
            )
            SettingsTile(
                title = "Пароль и аккаунт",
                subtitle = "Смена пароля по SHA-256",
                icon = Icons.Rounded.Lock,
                container = c.secondaryContainer,
                contentColor = c.onSecondaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .height(136.dp),
                onClick = onPassword
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SettingsTile(
                title = "Кэш и память",
                subtitle = when {
                    cacheBusy -> "Очищаем временные файлы…"
                    cacheLabel == "Считаем…" -> "Считаем размер кэша…"
                    else -> "Сейчас занято $cacheLabel"
                },
                icon = Icons.Rounded.Delete,
                container = c.tertiaryContainer,
                contentColor = c.onTertiaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .height(136.dp),
                badge = if (cacheBusy) null else "Очистить",
                onClick = onClearCache
            )
            SettingsTile(
                title = "Медиа и видео",
                subtitle = "Автозапуск видео в ленте",
                icon = Icons.Rounded.PlayCircle,
                container = c.surfaceContainerHigh,
                contentColor = c.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .height(136.dp),
                trailing = {
                    Switch(
                        checked = autoplay,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = c.onPrimary,
                            checkedTrackColor = c.primary,
                            uncheckedThumbColor = c.onSurfaceVariant,
                            uncheckedTrackColor = c.surfaceVariant
                        )
                    )
                },
                onClick = onToggleAutoplay
            )
        }
        SettingsTile(
            title = "Ларёк подарков",
            subtitle = "${state.tokens} Токенов · все подарки доступны сразу",
            icon = Icons.Rounded.Redeem,
            container = c.tertiaryContainer.copy(alpha = 0.75f),
            contentColor = c.onTertiaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            badge = "Подарки",
            onClick = onGiftShop
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SettingsTile(
                title = "Смешнявки",
                subtitle = "Коната, Материал Слоп и физика",
                icon = Icons.Rounded.Science,
                container = c.primaryContainer.copy(alpha = 0.75f),
                contentColor = c.onPrimaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .height(136.dp),
                onClick = onFunZone
            )
            SettingsTile(
                title = "О GhastlyStore",
                subtitle = "Версия, автор и сообщество",
                icon = Icons.Rounded.Apps,
                container = c.secondaryContainer.copy(alpha = 0.75f),
                contentColor = c.onSecondaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .height(136.dp),
                onClick = onAbout
            )
        }
    }
}

@Composable
private fun SettingsTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    container: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    badge: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val animatedContainer by animateColorAsState(container, label = "tileContainer")
    val animatedContent by animateColorAsState(contentColor, label = "tileContent")
    val animatedSurfaceHigh by animateColorAsState(c.surfaceContainerHigh, label = "tileSurfaceHigh")
    val shape = RoundedCornerShape(26.dp)
    // Каждая плитка — отдельный «осколок» глобального рассыпания.
    ShatterPiece(seed = title.hashCode(), modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                // Многослойная тональность: surfaceContainerHigh + цветной тон плитки.
                .background(animatedSurfaceHigh)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            animatedContainer.copy(alpha = 0.92f),
                            animatedContainer.copy(alpha = 0.66f),
                            animatedSurfaceHigh.copy(alpha = 0.96f)
                        )
                    )
                )
                // Тонкая стеклянно-тональная рамка 1.dp.
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.40f),
                            animatedContent.copy(alpha = 0.18f),
                            c.outlineVariant.copy(alpha = 0.24f)
                        )
                    ),
                    shape = shape
                )
                .clipToBounds()
                .pressableMaterial(onClick)
        ) {
            ExpressiveHeaderGlow(
                modifier = Modifier.matchParentSize(),
                tint = Color.White,
                secondaryTint = animatedContainer,
                intensity = 0.6f
            )
            ExpressiveBentoPattern(
                modifier = Modifier.matchParentSize(),
                tint = animatedContent,
                seed = title.hashCode(),
                intensity = 0.9f
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = animatedContent.copy(alpha = 0.16f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 16.dp, y = 18.dp)
                    .size(104.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = animatedContent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = animatedContent.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (badge != null) {
                        Surface(
                            shape = PillShape,
                            color = animatedContent.copy(alpha = 0.16f),
                            contentColor = animatedContent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (trailing != null) {
                        trailing()
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateSettingsCard(state: StoreState) {
    val c = MaterialTheme.colorScheme
    val latest = state.latestUpdate
    val latestName = latest?.versionName?.takeIf { it.isNotBlank() }
        ?: latest?.versionCode?.toString().orEmpty()
    val status = when {
        state.updateChecking -> "Проверяем последнюю версию…"
        state.updateAvailable && latest != null -> "Доступно обновление v$latestName"
        latest != null -> "Установлена последняя версия"
        else -> "Версия ${BuildConfig.VERSION_NAME} · сборка ${BuildConfig.VERSION_CODE}"
    }
    val primaryContainer by animateColorAsState(c.primaryContainer, label = "updateCardPrimary")
    val secondaryContainer by animateColorAsState(c.secondaryContainer, label = "updateCardSecondary")
    val tertiaryContainer by animateColorAsState(c.tertiaryContainer, label = "updateCardTertiary")
    val onPrimaryContainer by animateColorAsState(c.onPrimaryContainer, label = "updateCardOnPrimary")
    val primaryAccent by animateColorAsState(c.primary, label = "updateCardAccent")
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.18f)),
        modifier = Modifier
            .fillMaxWidth()
            .pressableMaterial {
                state.updateDialogOpen = true
                state.checkForAppUpdate(silent = true)
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            primaryContainer,
                            secondaryContainer.copy(alpha = 0.92f),
                            tertiaryContainer.copy(alpha = 0.88f)
                        )
                    )
                )
        ) {
            ExpressiveHeaderGlow(
                modifier = Modifier.matchParentSize(),
                tint = Color.White,
                secondaryTint = primaryAccent,
                intensity = 0.7f
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(primaryAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = null,
                            tint = onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Обновление приложения",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = onPrimaryContainer
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} · сборка ${BuildConfig.VERSION_CODE}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = onPrimaryContainer.copy(alpha = 0.72f)
                        )
                    }
                    if (state.updateAvailable) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = onPrimaryContainer.copy(alpha = 0.66f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                ExpressiveWavyDivider(
                    modifier = Modifier.fillMaxWidth(),
                    color = onPrimaryContainer,
                    height = 12.dp,
                    amplitude = 2.dp,
                    wavelength = 34.dp,
                    strokeWidth = 1.4.dp,
                    intensity = 0.35f
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (state.updateAvailable) Color(0xFF22C55E)
                                else primaryAccent.copy(alpha = 0.72f)
                            )
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = onPrimaryContainer.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppUpdateDialog(state: StoreState) {
    val c = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var otaUri by remember { mutableStateOf<Uri?>(null) }
    var otaVersionName by remember { mutableStateOf(BuildConfig.VERSION_NAME) }
    var otaVersionCode by remember { mutableStateOf((BuildConfig.VERSION_CODE + 1).toString()) }
    var otaWhatsNew by remember { mutableStateOf("") }
    var showOtaForm by remember { mutableStateOf(false) }
    val apkPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null) otaUri = uri }
    val latest = state.latestUpdate
    val latestName = latest?.versionName?.takeIf { it.isNotBlank() }
        ?: latest?.versionCode?.toString().orEmpty()
    val canDownload = state.updateAvailable &&
        !latest?.apkUrl.isNullOrBlank() &&
        !state.updateInstalling
    val notes = latest?.whatsNew?.trim().orEmpty()

    ModalBottomSheet(
        onDismissRequest = {
            if (!state.updateUploading) state.updateDialogOpen = false
        },
        sheetState = sheetState,
        containerColor = c.surfaceContainerLow,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 24.dp)
        ) {
            // Выразительный баннер Material You Expressive на Canvas.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF4F46E5),
                                Color(0xFF9333EA),
                                Color(0xFFEC4899),
                                Color(0xFFF59E0B)
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val minSide = size.minDimension
                    // Мягкие концентрические волны справа.
                    val waveCenter = Offset(w * 0.84f, h * 0.42f)
                    for (index in 1..4) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.10f),
                            radius = minSide * (0.12f + 0.07f * index),
                            center = waveCenter,
                            style = Stroke(width = 1.6f)
                        )
                    }
                    // Фирменные сквирклы.
                    val squiggle = Path()
                    val steps = 36
                    for (step in 0..steps) {
                        val t = step / steps.toFloat()
                        val x = w * 0.46f + t * w * 0.46f
                        val y = h * 0.80f + sin(t * PI.toFloat() * 4f) * 9f
                        if (step == 0) squiggle.moveTo(x, y) else squiggle.lineTo(x, y)
                    }
                    drawPath(
                        path = squiggle,
                        color = Color.White.copy(alpha = 0.20f),
                        style = Stroke(
                            width = 2.4f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    // Четырёхлистники.
                    val clovers = listOf(
                        Offset(w * 0.12f, h * 0.20f) to minSide * 0.035f,
                        Offset(w * 0.88f, h * 0.24f) to minSide * 0.028f,
                        Offset(w * 0.22f, h * 0.82f) to minSide * 0.026f
                    )
                    clovers.forEach { (point, r) ->
                        val petal = Color.White.copy(alpha = 0.16f)
                        drawCircle(petal, radius = r * 0.62f, center = Offset(point.x + r, point.y))
                        drawCircle(petal, radius = r * 0.62f, center = Offset(point.x - r, point.y))
                        drawCircle(petal, radius = r * 0.62f, center = Offset(point.x, point.y + r))
                        drawCircle(petal, radius = r * 0.62f, center = Offset(point.x, point.y - r))
                    }
                    // 4-лучевые звёздочки-искры.
                    val sparkles = listOf(
                        Offset(w * 0.36f, h * 0.18f) to minSide * 0.055f,
                        Offset(w * 0.68f, h * 0.22f) to minSide * 0.040f,
                        Offset(w * 0.58f, h * 0.72f) to minSide * 0.050f,
                        Offset(w * 0.14f, h * 0.56f) to minSide * 0.036f
                    )
                    sparkles.forEach { (point, radius) ->
                        drawFourPointSparkle(
                            center = point,
                            radius = radius,
                            color = Color.White.copy(alpha = 0.26f)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ОБНОВЛЕНИЕ ПРИЛОЖЕНИЯ",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            if (state.updateAvailable && latestName.isNotBlank()) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "→ v$latestName",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Сборка ${BuildConfig.VERSION_CODE}" +
                                if (state.updateAvailable && latest != null) {
                                    " · новая сборка ${latest.versionCode}"
                                } else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = PillShape,
                            color = Color.Black.copy(alpha = 0.24f),
                            contentColor = Color.White,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (state.updateAvailable) Color(0xFF22C55E)
                                            else Color.White.copy(alpha = 0.72f)
                                        )
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        state.updateChecking -> "Проверяем обновления…"
                                        state.updateAvailable -> "Доступно обновление"
                                        latest != null -> "Последняя версия"
                                        else -> "Готово к проверке"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (notes.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = c.surfaceContainerHigh,
                    border = BorderStroke(1.dp, c.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Что нового",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = c.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.onSurfaceVariant
                        )
                    }
                }
            } else if (!state.updateChecking && latest == null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Данные о новой версии ещё не загружены",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant
                )
            }

            val error = state.updateError
            if (!error.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.error,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (state.updateInstalling) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Скачиваем обновление… ${state.updateDownloadProgress}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = c.primary
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(PillShape)
                        .background(c.surfaceContainerHighest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(state.updateDownloadProgress / 100f)
                            .height(10.dp)
                            .clip(PillShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(c.primary, c.tertiary)
                                )
                            )
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            if (state.updateAvailable) {
                Button(
                    onClick = { state.downloadAndInstallUpdate() },
                    enabled = canDownload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.updateInstalling) {
                            "Скачиваем… ${state.updateDownloadProgress}%"
                        } else {
                            "Обновить"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { state.checkForAppUpdate(silent = false) },
                    enabled = !state.updateChecking && !state.updateInstalling,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.updateChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text("Проверить обновления")
                }
            } else {
                OutlinedButton(
                    onClick = { state.checkForAppUpdate(silent = false) },
                    enabled = !state.updateChecking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    if (state.updateChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Проверяем…",
                            fontWeight = FontWeight.ExtraBold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Проверить обновления",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            if (state.isCreator) {
                Spacer(Modifier.height(16.dp))
                ExpressiveWavyDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    color = c.tertiary,
                    height = 12.dp,
                    intensity = 0.4f
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showOtaForm = !showOtaForm },
                    enabled = !state.updateUploading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Выложить обновление по воздуху",
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showOtaForm) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "APK загрузится в Supabase Storage, а версия и описание — в app_updates.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { apkPicker.launch("*/*") },
                        enabled = !state.updateUploading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = SmallShape
                    ) {
                        Icon(
                            Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (otaUri == null) "Выбрать .apk" else "APK выбран",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    FormField(
                        value = otaVersionName,
                        onValueChange = { otaVersionName = it },
                        label = "Версия (version_name)",
                        enabled = !state.updateUploading
                    )
                    Spacer(Modifier.height(6.dp))
                    FormField(
                        value = otaVersionCode,
                        onValueChange = { otaVersionCode = it.filter { ch -> ch.isDigit() } },
                        label = "version_code",
                        enabled = !state.updateUploading,
                        keyboardType = KeyboardType.Number
                    )
                    Spacer(Modifier.height(6.dp))
                    FormField(
                        value = otaWhatsNew,
                        onValueChange = { otaWhatsNew = it },
                        label = "Описание изменений (Что нового)",
                        singleLine = false,
                        minLines = 3,
                        enabled = !state.updateUploading
                    )
                    if (state.updateUploading) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Загрузка… ${state.updateUploadProgress}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = c.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(PillShape)
                                .background(c.surfaceContainerHighest)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(state.updateUploadProgress / 100f)
                                    .height(8.dp)
                                    .clip(PillShape)
                                    .background(c.primary)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val uri = otaUri
                            val code = otaVersionCode.toIntOrNull()
                            val name = otaVersionName.trim()
                            when {
                                uri == null -> state.toast("Выберите APK-файл")
                                name.isBlank() -> state.toast("Укажите версию")
                                code == null || code <= 0 -> state.toast("Введите version_code")
                                else -> state.publishOtaUpdate(
                                    uri = uri,
                                    fileName = "GhastlyStore-$name.apk",
                                    versionCode = code,
                                    versionName = name,
                                    whatsNew = otaWhatsNew
                                )
                            }
                        },
                        enabled = !state.updateUploading && otaUri != null,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = if (state.updateUploading) {
                                "Загрузка… ${state.updateUploadProgress}%"
                            } else {
                                "Опубликовать обновление"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            TextButton(
                onClick = { state.updateDialogOpen = false },
                enabled = !state.updateUploading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Закрыть")
            }
        }
    }
}

@Composable
private fun EventTeaser(onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "eventTeaser")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eventTeaserPhase"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF06132B),
                        Color(0xFF0D2B58),
                        Color(0xFF1B4D8F),
                        Color(0xFF2F72BD)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(1100f, 900f)
                )
            )
            .clipToBounds()
            .pressableMaterial(onClick)
    ) {
        // Мягкое лунное сияние и мерцающие снежинки на фоне.
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val moon = Offset(w * 0.72f, h * 0.24f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x44BFE4FF), Color.White.copy(alpha = 0f)),
                    center = moon,
                    radius = h * 0.62f
                ),
                radius = h * 0.62f,
                center = moon
            )
            val twoPi = (PI * 2.0).toFloat()
            val unit = 1.dp.toPx()
            for (index in 0 until 24) {
                val sx = ((index * 173 + 41) % 1000) / 1000f * w
                val sy = ((index * 97 + 13) % 1000) / 1000f * h * 0.88f
                val twinkle = 0.42f + 0.58f *
                    sin(phase * twoPi * (0.5f + (index % 3) * 0.28f) + index * 1.1f).toFloat()
                val r = (1.5f + ((index * 17) % 5) * 0.4f) * unit
                val c = Offset(sx, sy)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = 0.45f * twinkle),
                            Color(0xFFEAF4FF).copy(alpha = 0.18f * twinkle),
                            Color.White.copy(alpha = 0f)
                        ),
                        center = c,
                        radius = r * 2.4f
                    ),
                    radius = r * 2.4f,
                    center = c
                )
            }
        }

        // Переливающаяся гирлянда сверху.
        TopGarlandBar(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            bulbCount = 15,
            height = 26.dp
        )

        // Векторная нарядная ёлочка справа.
        DecoratedTreeReward(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 4.dp),
            size = 118.dp
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 128.dp, top = 38.dp, bottom = 14.dp)
        ) {
            Text(
                text = "Новогодний ивент",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFF4F9FF)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Адвент-календарь, ларёк и снежинки уже ждут",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD9E9FF).copy(alpha = 0.86f)
            )
            Spacer(Modifier.weight(1f))
            Surface(
                shape = PillShape,
                color = Color(0xFFEAF5FF),
                contentColor = Color(0xFF0B2A52),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Открыть ивент ❄️",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SnowToggleRow(state: StoreState) {
    val c = MaterialTheme.colorScheme
    val active = isNewYearEventActive()
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = c.surfaceContainerLow.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, c.outlineVariant.copy(alpha = 0.32f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Новогодний снег",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (active) {
                        "Мягкие снежинки поверх всех экранов"
                    } else {
                        "Ивент завершён · вернётся в декабре"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = c.onSurfaceVariant
                )
            }
            Switch(
                checked = active && state.snowfallEnabled,
                onCheckedChange = { state.toggleSnowfall(it) },
                enabled = active
            )
        }
    }
}

// ------------------------------------------------------------ диалоги

@Composable
private fun AvatarStyleDialog(state: StoreState, onClose: () -> Unit) {
    val profile = state.profile
    val c = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onClose,
        icon = { Icon(Icons.Rounded.Face, contentDescription = null) },
        title = { Text("Стиль аватарки", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column {
                Text(
                    text = "Форма маски",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AvatarShapeKind.values().forEach { kind ->
                        val selected = profile?.shape == kind
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(SmallShape)
                                .springClick {
                                    profile?.let { state.persistProfile(it.copy(shape = kind)) }
                                }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ShapePreview(kind = kind, selected = selected, size = 30.dp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = kind.label,
                                fontSize = 9.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) c.primary else c.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = SmallShape,
                    color = c.surfaceVariant.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Вращение формы",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Маска крутится, фото остаётся ровным",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = profile?.rotateAvatarShape == true,
                            onCheckedChange = { state.toggleAvatarRotation(it) }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Фон панельки профиля",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BannerStyle.values().forEach { banner ->
                        val selected = profile?.banner == banner
                        val locked = banner.exclusive &&
                            !state.allCosmeticsUnlocked &&
                            !LocalPrefs.unlockedBanners(state.context).contains(banner)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(SmallShape)
                                .springClick { state.setBanner(banner) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        Brush.linearGradient(bannerSwatchColors(banner))
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) c.onSurface else c.outlineVariant,
                                        shape = RoundedCornerShape(9.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    selected -> Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = banner.label,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    locked -> Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = banner.label,
                                fontSize = 8.sp,
                                color = if (selected) c.primary else c.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("Готово") }
        }
    )
}

private fun bannerSwatchColors(style: BannerStyle): List<Color> = when (style) {
    BannerStyle.PLAIN -> listOf(Color(0xFFB8C0CC), Color(0xFFE2E8F0))
    BannerStyle.AURORA -> listOf(Color(0xFF2E7D8F), Color(0xFF7DE3C3))
    BannerStyle.GRID -> listOf(Color(0xFF4A5A8A), Color(0xFFA9B6E8))
    BannerStyle.WAVES -> listOf(Color(0xFF2563EB), Color(0xFF60C7F5))
    BannerStyle.CONFETTI -> listOf(Color(0xFFB34A8F), Color(0xFFFFC66B))
}

@Composable
private fun PasswordDialog(state: StoreState, onClose: () -> Unit) {
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var repeatPassword by remember { mutableStateOf("") }
    val mismatch = repeatPassword.isNotBlank() && newPassword != repeatPassword
    val canSave = oldPassword.isNotBlank() &&
        newPassword.length >= 6 &&
        newPassword == repeatPassword &&
        !state.passwordBusy

    AlertDialog(
        onDismissRequest = onClose,
        icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        title = { Text("Пароль и аккаунт", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column {
                FormField(
                    value = oldPassword,
                    onValueChange = { oldPassword = it },
                    label = "Старый пароль",
                    keyboardType = KeyboardType.Password
                )
                Spacer(Modifier.height(8.dp))
                FormField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = "Новый пароль (от 6 символов)",
                    keyboardType = KeyboardType.Password
                )
                Spacer(Modifier.height(8.dp))
                FormField(
                    value = repeatPassword,
                    onValueChange = { repeatPassword = it },
                    label = "Повторите новый пароль",
                    isError = mismatch,
                    keyboardType = KeyboardType.Password
                )
                if (mismatch) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Пароли не совпадают",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "На сервер уходит только SHA-256 хеш — сам пароль " +
                        "никуда не сохраняется.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    state.changePassword(oldPassword, newPassword)
                    onClose()
                }
            ) {
                Text(if (state.passwordBusy) "Сохраняем…" else "Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text("Отмена") }
        }
    )
}

// ---------------------------------------------------------------- кэш

private fun cacheSizeBytes(context: Context): Long {
    var total = sizeOf(context.cacheDir)
    val apkCache = File(context.cacheDir, "apk")
    if (apkCache.exists()) total += sizeOf(apkCache)
    return total
}

private fun sizeOf(file: File?): Long {
    if (file == null || !file.exists()) return 0L
    if (file.isFile) return file.length()
    val children = file.listFiles() ?: return 0L
    var total = 0L
    children.forEach { total += sizeOf(it) }
    return total
}

private fun clearAppCache(context: Context): Long {
    val targets = listOf(
        context.cacheDir,
        File(context.cacheDir, "apk"),
        File(context.cacheDir, "image_cache")
    )
    var freed = 0L
    targets.forEach { dir ->
        val children = dir.listFiles() ?: return@forEach
        children.forEach { child ->
            freed += sizeOf(child)
            runCatching { child.deleteRecursively() }
        }
    }
    return freed
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return "0 МБ"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.1f МБ", mb)
    } else {
        String.format(Locale.US, "%.0f КБ", bytes / 1024.0)
    }
}

// --------------------------------------------------------- промокод

/**
 * Карточка промокода: только косметика и ивентовые подарки.
 * Должности и служебные бейджи кодами не выдаются — это делает модерация.
 */
@Composable
private fun PromoCard(state: StoreState) {
    val c = MaterialTheme.colorScheme
    var code by remember { mutableStateOf("") }
    val message = state.promoMessage

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = c.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(c.secondaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Redeem,
                        contentDescription = null,
                        tint = c.onSecondaryContainer,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Промокод",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Косметика, фоны и ивентовые подарки. " +
                            "Должности кодами не выдаются.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            ExpressiveWavyDivider(
                modifier = Modifier.fillMaxWidth(),
                color = c.secondary,
                height = 12.dp,
                amplitude = 2.dp,
                wavelength = 34.dp,
                strokeWidth = 1.4.dp,
                intensity = 0.35f
            )
            Spacer(Modifier.height(8.dp))
            FormField(
                value = code,
                onValueChange = { if (it.length <= 32) code = it.uppercase(Locale.US) },
                label = "Введите код",
                keyboardType = KeyboardType.Ascii,
                enabled = !state.promoBusy
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    state.redeemPromo(code)
                    code = ""
                },
                enabled = code.isNotBlank() && !state.promoBusy,
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                if (state.promoBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = c.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (state.promoBusy) "Проверяем…" else "Активировать",
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (message != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (message.startsWith("Поздравляем")) c.primary else c.error
                )
            }
        }
    }
}

// ------------------------------------------------------ панель создателя

@Composable
private fun CreatorPanelPage(state: StoreState, onBack: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    if (state.profile?.username?.trim().equals("!Ghastly", ignoreCase = true) != true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Панель создателя 👑",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Доступ только для аккаунта !Ghastly.",
                style = MaterialTheme.typography.bodySmall,
                color = c.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onBack, shape = PillShape) { Text("Назад") }
        }
        return
    }

    var promos by remember { mutableStateOf<List<PromoCodeRow>>(emptyList()) }
    var promosLoading by remember { mutableStateOf(true) }
    var promosError by remember { mutableStateOf<String?>(null) }

    val reloadPromos: () -> Unit = {
        if (!state.supabase.isConfigured) {
            promosLoading = false
            promosError = "Supabase не настроен"
        } else {
            promosLoading = true
            scope.launch {
                try {
                    promos = withContext(Dispatchers.IO) { state.supabase.fetchPromoCodes() }
                    promosError = null
                } catch (e: Exception) {
                    promosError = e.message ?: "Не удалось загрузить промокоды"
                } finally {
                    promosLoading = false
                }
            }
        }
    }
    LaunchedEffect(Unit) { reloadPromos() }

    var code by remember { mutableStateOf("") }
    var rewardType by remember { mutableStateOf("tokens") }
    var rewardValue by remember { mutableStateOf("50") }
    var maxUses by remember { mutableStateOf("1") }
    var creating by remember { mutableStateOf(false) }

    var grantUsername by remember { mutableStateOf("") }
    var grantCurrency by remember { mutableStateOf("tokens") }
    var grantAmount by remember { mutableStateOf("100") }
    var granting by remember { mutableStateOf(false) }

    val rewardTypes = listOf(
        Triple("tokens", "Токены", true),
        Triple("winter_tokens", "Новогодние жетоны", true),
        Triple("banner", "Фон профиля", false),
        Triple("outline", "Обводка аватарки", false),
        Triple("accessory", "Аксессуар", false)
    )
    val currentType = rewardTypes.firstOrNull { it.first == rewardType } ?: rewardTypes.first()
    val valueOptions: List<Pair<String, String>> = when (rewardType) {
        "banner" -> BannerStyle.exclusive().map { it.id to it.label }
        "outline" -> NyOutline.values()
            .filter { it != NyOutline.NONE }
            .map { it.id to it.title }
        "accessory" -> NyAccessory.values()
            .filter { it != NyAccessory.NONE }
            .map { it.id to it.title }
        else -> emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .blockSheetDrag()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 36.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PinnedBackBubble(onClick = onBack)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Панель создателя 👑",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Только для !Ghastly · Токенов: ${state.tokens} · Жетонов: ${state.nyTokens}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---------- Конструктор промокодов ----------
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = c.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Конструктор промокодов",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Код сохраняется в таблицу promo_codes. Награда выдаётся при активации в настройках.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) {
                        FormField(
                            value = code,
                            onValueChange = {
                                if (it.length <= 24) code = it.uppercase(Locale.US)
                            },
                            label = "Код промокода",
                            keyboardType = KeyboardType.Ascii,
                            enabled = !creating
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                            val suffix = (1..6).map { alphabet[Random.nextInt(alphabet.length)] }.joinToString("")
                            code = "GHASTLY-$suffix"
                        },
                        shape = PillShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text("Случайный", fontSize = 12.sp)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Тип награды",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rewardTypes.forEach { (id, label, _) ->
                        CreatorChip(
                            label = label,
                            active = rewardType == id,
                            onClick = {
                                rewardType = id
                                rewardValue = when (id) {
                                    "tokens", "winter_tokens" -> "50"
                                    "banner" -> BannerStyle.exclusive().firstOrNull()?.id ?: "aurora"
                                    "outline" -> NyOutline.values()
                                        .firstOrNull { it != NyOutline.NONE }?.id ?: "tree"
                                    "accessory" -> NyAccessory.values()
                                        .firstOrNull { it != NyAccessory.NONE }?.id ?: "hat"
                                    else -> ""
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                if (currentType.third) {
                    FormField(
                        value = rewardValue,
                        onValueChange = { input ->
                            rewardValue = input.filter { it.isDigit() }.take(7)
                        },
                        label = if (rewardType == "winter_tokens") {
                            "Сколько Новогодних жетонов дать"
                        } else {
                            "Сколько Токенов дать"
                        },
                        keyboardType = KeyboardType.Number,
                        enabled = !creating
                    )
                } else {
                    Text(
                        text = "Что именно выдать",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        valueOptions.forEach { (id, label) ->
                            CreatorChip(
                                label = label,
                                active = rewardValue == id,
                                onClick = { rewardValue = id }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                FormField(
                    value = maxUses,
                    onValueChange = { input ->
                        maxUses = input.filter { it.isDigit() }.take(5)
                    },
                    label = "Лимит активаций (например 1, 5, 50)",
                    keyboardType = KeyboardType.Number,
                    enabled = !creating
                )

                Spacer(Modifier.height(12.dp))
                val parsedMaxUses = maxUses.toIntOrNull() ?: 0
                val amountOk = if (currentType.third) {
                    (rewardValue.toIntOrNull() ?: 0) in 1..1_000_000
                } else {
                    rewardValue.isNotBlank()
                }
                Button(
                    onClick = {
                        val normalized = code.trim().uppercase(Locale.US)
                        if (normalized.isBlank()) {
                            state.toast("Введите код промокода")
                            return@Button
                        }
                        if (!amountOk) {
                            state.toast("Укажите корректную награду")
                            return@Button
                        }
                        if (parsedMaxUses <= 0) {
                            state.toast("Лимит активаций должен быть больше 0")
                            return@Button
                        }
                        creating = true
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    state.supabase.createPromoCode(
                                        PromoCodeRow(
                                            code = normalized,
                                            rewardType = rewardType,
                                            rewardValue = rewardValue,
                                            creatorOnly = false,
                                            maxUses = parsedMaxUses,
                                            uses = 0,
                                            isActive = true
                                        )
                                    )
                                }
                                val done = "Промокод $normalized создан · лимит $parsedMaxUses"
                                state.toast(done)
                                state.showReward(title = "Промокод создан", message = done)
                                code = ""
                                reloadPromos()
                            } catch (e: Exception) {
                                val error = e.message ?: "Не удалось создать промокод"
                                state.toast(error)
                                state.showReward(
                                    title = "Не удалось создать промокод",
                                    message = error
                                )
                            } finally {
                                creating = false
                            }
                        }
                    },
                    enabled = !creating,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    if (creating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = c.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = if (creating) "Создаём…" else "Создать промокод",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Активные промокоды",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (promosLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        TextButton(onClick = reloadPromos) { Text("Обновить") }
                    }
                }
                if (promosError != null) {
                    Text(
                        text = promosError ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.error
                    )
                }
                val activePromos = promos.filter { it.isActive }
                if (!promosLoading && activePromos.isEmpty()) {
                    Text(
                        text = "Активных промокодов пока нет.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                } else {
                    activePromos.forEach { promo ->
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = c.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = promo.code,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = creatorPromoRewardLabel(promo.rewardType, promo.rewardValue),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (promo.maxUses <= 0) {
                                            "Без лимита · использован ${promo.uses} раз"
                                        } else {
                                            "Осталось ${promo.remaining} из ${promo.maxUses} активаций"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (promo.remaining > 0) c.primary else c.error
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                runCatching { state.supabase.deletePromoCode(promo.code) }
                                                    .getOrDefault(false)
                                            }
                                            if (ok) {
                                                state.toast("Промокод ${promo.code} удалён")
                                                reloadPromos()
                                            } else {
                                                state.toast("Не удалось удалить промокод")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Удалить промокод",
                                        tint = c.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ---------- Выдача валюты пользователям ----------
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = c.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Выдача валюты пользователям",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Баланс обновляется в Supabase (profiles.tokens / profiles.winter_tokens).",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                FormField(
                    value = grantUsername,
                    onValueChange = { grantUsername = it.take(40) },
                    label = "@username или ник пользователя",
                    enabled = !granting
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CreatorChip(
                        label = "Токены",
                        active = grantCurrency == "tokens",
                        onClick = { grantCurrency = "tokens" }
                    )
                    CreatorChip(
                        label = "Новогодние жетоны",
                        active = grantCurrency == "winter_tokens",
                        onClick = { grantCurrency = "winter_tokens" }
                    )
                }
                Spacer(Modifier.height(10.dp))
                FormField(
                    value = grantAmount,
                    onValueChange = { input ->
                        grantAmount = input.filter { it.isDigit() }.take(7)
                    },
                    label = "Сумма к начислению",
                    keyboardType = KeyboardType.Number,
                    enabled = !granting
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val clean = grantUsername.trim().removePrefix("@").trim()
                        val amount = grantAmount.toIntOrNull() ?: 0
                        if (clean.isEmpty()) {
                            state.toast("Введите @username или ник")
                            return@Button
                        }
                        if (amount <= 0) {
                            state.toast("Введите сумму больше 0")
                            return@Button
                        }
                        granting = true
                        scope.launch {
                            state.grantCreatorCurrency(clean, grantCurrency, amount)
                            granting = false
                        }
                    },
                    enabled = !granting && grantUsername.isNotBlank() && grantAmount.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text(
                        text = if (granting) "Начисляем…" else "Начислить",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ---------- Тест-режим создателя ----------
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = c.tertiaryContainer.copy(alpha = 0.7f),
            contentColor = c.onTertiaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Тест-режим создателя",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Откроет весь Адвент, добавит все фоны, обводки и аксессуары в unlocked_winter_items и начислит 1000 Токенов и 2000 жетонов.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.onTertiaryContainer.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { state.unlockEverythingForCreator() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text(
                        text = "Открыть всё себе (Тест-режим создателя)",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CreatorChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.springClick(onClick),
        shape = PillShape,
        color = if (active) c.primary else c.surfaceContainerLow,
        contentColor = if (active) c.onPrimary else c.onSurfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
            maxLines = 2,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

private fun creatorPromoRewardLabel(type: String, value: String): String = when (type) {
    "tokens", "token" -> "$value Токенов"
    "winter_tokens", "winter_token", "winter" -> "$value Новогодних жетонов"
    "banner" -> "Фон профиля: ${BannerStyle.from(value).label}"
    "outline", "frame", "avatar_frame" -> "Обводка: ${NyOutline.from(value).title}"
    "accessory", "acc", "avatar_accessory" -> "Аксессуар: ${NyAccessory.from(value).title}"
    "badge" -> "Бейдж: $value"
    else -> "$type · $value"
}

@Composable
private fun SectionLabel(title: String, subtitle: String) {    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold
    )
    Spacer(Modifier.height(2.dp))
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * Не даёт `ModalBottomSheet` перехватывать вертикальную прокрутку контента:
 * весь остаток скролла поглощается, поэтому шторка не тянется пальцем
 * внутри списка и не закрывается случайно. Закрыть её можно только
 * кнопкой «Назад» в шапке или системным жестом.
 */
fun Modifier.blockSheetDrag(): Modifier = this.nestedScroll(
    object : NestedScrollConnection {
        override fun onPreScroll(
            available: Offset,
            source: NestedScrollSource
        ): Offset = Offset.Zero

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset = available
    }
)

/**
 * «Умный» свайп длинных шторок: разрешает шторке закрыться свайпом
 * только если палец опустился на верхнюю шапку/ручку, пока список
 * действительно в самом верху. Прокрутка контента ниже поглощается
 * [blockSheetDrag], поэтому случайно шторка не дёргается.
 */
fun Modifier.sheetHeaderSwipeGate(
    allowHide: MutableState<Boolean>,
    canStart: () -> Boolean
): Modifier = this.pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        if (canStart()) allowHide.value = true
    }
}
