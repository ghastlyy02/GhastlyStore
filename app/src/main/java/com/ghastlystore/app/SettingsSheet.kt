package com.ghastlystore.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.rounded.DataSaverOn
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
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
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
    var cacheOpen by remember { mutableStateOf(false) }
    var mediaOpen by remember { mutableStateOf(false) }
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
        cacheOpen = false
        mediaOpen = false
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

    val sheetContainer = ghastlySheetContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)

    ModalBottomSheet(
        onDismissRequest = {
            clearNestedOverlays()
            state.closeAppSettings()
        },
        sheetState = sheetState,
        dragHandle = { PixelSheetDragHandle() },
        containerColor = sheetContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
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
                cacheOpen -> cacheOpen = false
                mediaOpen -> mediaOpen = false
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
        } else if (cacheOpen) {
            CacheSettingsPage(
                state = state,
                onBack = { cacheOpen = false }
            )
        } else if (mediaOpen) {
            MediaSettingsPage(
                state = state,
                onBack = { mediaOpen = false }
            )
        } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .ghastlyRootSurface()
                // Жест прокрутки контента не должен тянуть саму шторку.
                .blockSheetDrag()
                .verticalScroll(scroll)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 30.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveIconBubble(
                    icon = Icons.Rounded.ArrowBack,
                    contentDescription = "Назад",
                    onClick = { hideThenClose {} }
                )
                Text(
                    text = "Настройки",
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(Modifier.size(40.dp))
            }
            Spacer(Modifier.height(16.dp))
            SettingsProfileCard(
                state = state,
                onClick = {
                    hideThenClose {
                        val p = state.profile
                        if (p != null) state.openUserProfile(p.username, p.id)
                    }
                }
            )
            if (state.profile?.username?.trim().equals("!Ghastly", ignoreCase = true) == true) {
                Spacer(Modifier.height(8.dp))
                CreatorEntry(onOpen = { creatorOpen = true })
            }
            Spacer(Modifier.height(14.dp))
            SettingsGrid(
                updateAvailable = state.updateAvailable,
                onAppearance = { appearanceOpen = true },
                onAvatar = { avatarOpen = true },
                onCache = { cacheOpen = true },
                onMedia = { mediaOpen = true },
                onGiftShop = { hideThenClose { state.openGiftShop() } },
                onNyEvent = { hideThenClose { state.openNyEvent() } },
                onFunZone = { hideThenClose { state.openFunZone() } },
                onUpdate = {
                    state.updateDialogOpen = true
                    state.checkForAppUpdate(silent = true)
                }
            )

            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SettingsMenuRow(
                    icon = Icons.Rounded.Lock,
                    title = "Пароль и аккаунт",
                    subtitle = "Смена пароля по SHA-256",
                    shape = segmentedCardShape(0, 3),
                    onClick = { passwordOpen = true }
                )
                SettingsMenuRow(
                    icon = Icons.Rounded.Send,
                    title = "Telegram-канал",
                    subtitle = "@ghastlystore · новости и релизы",
                    shape = segmentedCardShape(1, 3),
                    onClick = { openUrl(context, "https://t.me/ghastlystore") }
                )
                SettingsMenuRow(
                    icon = Icons.Rounded.Apps,
                    title = "О GhastlyStore",
                    subtitle = "GhastlyStore v${BuildConfig.VERSION_NAME} · сборка ${BuildConfig.VERSION_CODE}",
                    shape = segmentedCardShape(2, 3),
                    onClick = { aboutOpen = true }
                )
            }

            Spacer(Modifier.height(18.dp))
            OutlinedButton(
                onClick = { confirmLogout = true },
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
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
            containerColor = ghastlySheetContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsProfileCard(state: StoreState, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val profile = state.profile
    val displayName = profile?.displayName?.takeIf { it.isNotBlank() }
        ?: profile?.username?.takeIf { it.isNotBlank() }
        ?: "Профиль"
    val handle = "@" + (profile?.username?.trim().orEmpty().ifBlank { "guest" })
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val shape = if (glass) RoundedCornerShape(22.dp) else RoundedCornerShape(28.dp)
    GhastlyGlassBox(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        glass = glass
    ) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = if (glass) Color.Transparent else c.surfaceContainerHigh
    ) {
    Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(
            avatarUrl = profile?.avatarUrl.orEmpty(),
            name = displayName,
            shape = profile?.shape ?: AvatarShapeKind.COOKIE,
            size = 48.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = c.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = handle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Открыть профиль",
            tint = c.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
    }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    shape: Shape,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    GhastlyGlassBox(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        glass = glass
    ) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = if (glass) Color.Transparent else c.surfaceContainerHigh
    ) {
    Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(c.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = c.onSecondaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = c.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = c.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = c.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TelegramPill(onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = c.surfaceContainerHigh,
        contentColor = c.onSurface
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceEntry(state: StoreState, onOpen: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val modeLabel = when (state.uiMode) {
        UiMode.LIGHT -> "светлая"
        UiMode.DARK -> "тёмная"
        UiMode.SYSTEM -> "как в системе"
    }
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val container = if (glass) Color.Transparent else c.surfaceContainerHigh
    val titleColor = c.onSurface
    val subtitleColor = c.onSurfaceVariant
    val shape = ghastlyCardShape()
    GhastlyGlassBox(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        glass = glass
    ) {
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = container
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
        if (!glass) ExpressiveBentoPattern(
            modifier = Modifier.matchParentSize(),
            tint = c.onSurfaceVariant,
            seed = 2,
            intensity = 0.08f
        )
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(AvatarShape(AvatarShapeKind.COOKIE))
                    .background(c.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Aa",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = c.onSurface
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
    }
}

/** Плашка «Панель создателя» — видна строго аккаунту !Ghastly. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatorEntry(onOpen: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val cardShape = ghastlyCardShape()
    GhastlyGlassBox(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        glass = glass
    ) {
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = if (glass) Color.Transparent else c.surfaceContainerHigh,
        contentColor = c.onSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(c.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = c.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Панель создателя",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = c.onSurface
                )
                Text(
                    text = "Промокоды, валюта и тест-режим",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = "Открыть панель создателя",
                tint = c.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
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
    val snowActive = isNewYearEventActive()
    val scroll = rememberScrollState()
    // Прямые токены без покадровых анимаций: смена палитры применяется
    // мгновенно, без рекомпозиции всей страницы «Оформление».
    val sectionSurface = c.surfaceContainerHigh
    val titleColor = c.onSurface
    val subtitleColor = c.onSurfaceVariant
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .ghastlyRootSurface()
            .blockSheetDrag()
            .verticalScroll(scroll)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 30.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveIconBubble(
                icon = Icons.Rounded.ArrowBack,
                contentDescription = "Назад",
                onClick = onBack
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Оформление",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor
                )
                Text(
                    text = if (state.ghastlyUiStyle == GhastlyUiStyle.MD3) {
                        "Тема, палитра, стиль и иконка приложения"
                    } else {
                        "Liquid Glass, преломление и иконка приложения"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ExpressiveToggleRow(
                checked = darkActive,
                onCheckedChange = { dark ->
                    state.selectUiMode(if (dark) UiMode.DARK else UiMode.LIGHT)
                },
                icon = Icons.Rounded.AutoAwesome,
                title = if (darkActive) "Тёмная тема" else "Светлая тема",
                subtitle = if (darkActive) {
                    "Тёмные поверхности по всему приложению"
                } else {
                    "Светлые поверхности по всему приложению"
                },
                shape = segmentedCardShape(0, 2)
            )
            ExpressiveToggleRow(
                checked = snowActive && state.snowfallEnabled,
                onCheckedChange = { state.toggleSnowfall(it) },
                icon = Icons.Rounded.AcUnit,
                title = "Новогодний снег",
                subtitle = if (snowActive) {
                    "Мягкие снежинки поверх всех экранов"
                } else {
                    "Ивент завершён · вернётся в декабре"
                },
                enabled = snowActive,
                shape = segmentedCardShape(1, 2)
            )
        }

        // Material You палитры доступны только в MD3. В Liquid Glass выбор
        // цветовых палитр полностью скрыт, вместо него — пресеты преломления.
        if (state.ghastlyUiStyle == GhastlyUiStyle.MD3) {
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
        } else {
            Spacer(Modifier.height(14.dp))
            ExpressiveWavyDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                intensity = 0.45f
            )
            Spacer(Modifier.height(14.dp))
        }
        SectionLabel(
            title = "Стиль интерфейса",
            subtitle = "MD3 или Liquid Glass — без перезапуска"
        )
        Spacer(Modifier.height(10.dp))
        GhastlyStyleSettingsSection(state)

        Spacer(Modifier.height(14.dp))
        ExpressiveWavyDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            intensity = 0.4f
        )
        Spacer(Modifier.height(14.dp))
        AppIconBento(state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemePaletteCard(
    theme: UiTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    val cardBackground = if (selected) c.primaryContainer else c.surfaceContainerHigh
    val titleColor = c.onSurface
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = cardBackground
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppIconBento(state: StoreState) {
    val c = MaterialTheme.colorScheme
    val context = state.context
    var selected by remember { mutableStateOf(LocalPrefs.appIcon(context)) }
    var busy by remember { mutableStateOf(false) }
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val dark = LocalGhastlyDark.current
    val cardShape = ghastlyCardShape(28.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (glass) Modifier.ghastlyTopGlint(cardShape, dark) else Modifier),
        shape = cardShape,
        color = if (glass) ghastlyGlassCardColor(dark) else c.surfaceContainerHigh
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
                        Surface(
                            onClick = {
                                if (!active && !busy) {
                                    busy = true
                                    selected = option.alias
                                    LocalPrefs.setAppIcon(context, option.alias)
                                    applyAppIcon(context, option.alias)
                                    busy = false
                                    state.toast("Иконка «${option.title}» включена")
                                }
                            },
                            modifier = Modifier.size(52.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) {
                                c.primary.copy(alpha = 0.16f)
                            } else {
                                c.surfaceContainerLowest.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) c.primary else c.outlineVariant.copy(alpha = 0.4f)
                            )
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                LauncherIconPreview(resId = option.iconRes, size = 42.dp)
                            }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StyleChip(
    style: UiStyle,
    active: Boolean,
    locked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val background = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val foreground = if (active) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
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

// ---------------------------------------------------------- подстраницы

@Composable
private fun SettingsSubpageHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ExpressiveIconBubble(
            icon = Icons.Rounded.ArrowBack,
            contentDescription = "Назад",
            onClick = onBack
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = c.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = c.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingText: String,
    shape: Shape,
    busy: Boolean = false,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    GhastlyGlassBox(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        glass = glass
    ) {
    Surface(
        onClick = onClick,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = if (glass) Color.Transparent else c.surfaceContainerHigh,
        contentColor = c.onSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(c.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = c.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = c.primary
                )
            } else {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = c.primary,
                    maxLines = 1
                )
            }
        }
    }
    }
}

@Composable
private fun CacheSettingsPage(state: StoreState, onBack: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val context = state.context
    val scope = rememberCoroutineScope()
    var dataBytes by remember { mutableStateOf(-1L) }
    var apkBytes by remember { mutableStateOf(-1L) }
    var cacheBusy by remember { mutableStateOf(false) }
    var apkBusy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val sizes = withContext(Dispatchers.IO) {
            dataCacheSizeBytes(context) to apkCacheSizeBytes(context)
        }
        dataBytes = sizes.first
        apkBytes = sizes.second
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .ghastlyRootSurface()
            .blockSheetDrag()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 30.dp)
    ) {
        SettingsSubpageHeader(
            title = "Кэш и память",
            subtitle = "Coil, временные файлы и скачанные APK",
            onBack = onBack
        )
        Spacer(Modifier.height(16.dp))
        SectionLabel(
            title = "Память приложения",
            subtitle = "Реальный размер файлов в кэше"
        )
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsActionRow(
                icon = Icons.Rounded.Delete,
                title = "Очистить кэш",
                subtitle = "Coil, изображения и временные данные",
                trailingText = if (dataBytes < 0L) "…" else formatSize(dataBytes),
                shape = segmentedCardShape(0, 2),
                busy = cacheBusy,
                onClick = {
                    if (!cacheBusy) {
                        cacheBusy = true
                        scope.launch {
                            val freed = withContext(Dispatchers.IO) {
                                clearDataCache(context)
                            }
                            dataBytes = withContext(Dispatchers.IO) {
                                dataCacheSizeBytes(context)
                            }
                            cacheBusy = false
                            if (freed > 0L) {
                                TopStatusManager.success(
                                    title = "Кэш очищен",
                                    subtitle = "Освобождено ${formatSize(freed)}"
                                )
                            } else {
                                TopStatusManager.show(
                                    title = "Кэш уже пуст",
                                    subtitle = "Временных файлов нет",
                                    kind = TopStatusKind.INFO
                                )
                            }
                        }
                    }
                }
            )
            SettingsActionRow(
                icon = Icons.Rounded.Download,
                title = "Очистить APK",
                subtitle = "Скачанные установщики обновлений",
                trailingText = if (apkBytes < 0L) "…" else formatSize(apkBytes),
                shape = segmentedCardShape(1, 2),
                busy = apkBusy,
                onClick = {
                    if (!apkBusy) {
                        apkBusy = true
                        scope.launch {
                            val freed = withContext(Dispatchers.IO) {
                                clearApkCache(context)
                            }
                            apkBytes = withContext(Dispatchers.IO) {
                                apkCacheSizeBytes(context)
                            }
                            apkBusy = false
                            if (freed > 0L) {
                                TopStatusManager.success(
                                    title = "APK очищены",
                                    subtitle = "Освобождено ${formatSize(freed)}"
                                )
                            } else {
                                TopStatusManager.show(
                                    title = "Скачанных APK нет",
                                    subtitle = "Очищать нечего",
                                    kind = TopStatusKind.INFO
                                )
                            }
                        }
                    }
                }
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Очистка кэша не удаляет аккаунт, настройки, посты и скачанные APK.",
            style = MaterialTheme.typography.labelSmall,
            color = c.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        val totalBytes = if (dataBytes >= 0L && apkBytes >= 0L) dataBytes + apkBytes else -1L
        Text(
            text = if (totalBytes >= 0L) {
                "Всего занято кэшем: ${formatSize(totalBytes)}"
            } else {
                "Подсчитываем занятое место…"
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = c.primary
        )
    }
}

@Composable
private fun MediaSettingsPage(state: StoreState, onBack: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val context = state.context
    var autoplay by remember { mutableStateOf(LocalPrefs.videoAutoplay(context)) }
    var sound by remember { mutableStateOf(LocalPrefs.videoSound(context)) }
    var dataSaver by remember { mutableStateOf(LocalPrefs.videoDataSaver(context)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .ghastlyRootSurface()
            .blockSheetDrag()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 30.dp)
    ) {
        SettingsSubpageHeader(
            title = "Медиа и видео",
            subtitle = "Автозапуск, звук и экономия трафика",
            onBack = onBack
        )
        Spacer(Modifier.height(16.dp))
        SectionLabel(
            title = "Видео в ленте",
            subtitle = "Применяется сразу ко всем встроенным плеерам"
        )
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ExpressiveToggleRow(
                checked = autoplay,
                onCheckedChange = { enabled ->
                    autoplay = enabled
                    LocalPrefs.setVideoAutoplay(context, enabled)
                    TopStatusManager.success(
                        title = "Автозапуск видео",
                        subtitle = if (enabled) "Включён" else "Выключен"
                    )
                },
                icon = Icons.Rounded.PlayCircle,
                title = "Автозапуск видео в ленте",
                subtitle = if (dataSaver) {
                    "Сейчас отключён экономией трафика"
                } else {
                    "Ролики запускаются сразу при прокрутке"
                },
                shape = segmentedCardShape(0, 3)
            )
            ExpressiveToggleRow(
                checked = sound,
                onCheckedChange = { enabled ->
                    sound = enabled
                    LocalPrefs.setVideoSound(context, enabled)
                    TopStatusManager.success(
                        title = "Звук видео",
                        subtitle = if (enabled) "Включён" else "Выключен"
                    )
                },
                icon = Icons.Rounded.VolumeUp,
                title = "Воспроизводить со звуком",
                subtitle = if (sound) "Звук включён" else "Видео воспроизводится без звука",
                shape = segmentedCardShape(1, 3)
            )
            ExpressiveToggleRow(
                checked = dataSaver,
                onCheckedChange = { enabled ->
                    dataSaver = enabled
                    LocalPrefs.setVideoDataSaver(context, enabled)
                    TopStatusManager.success(
                        title = "Экономия трафика",
                        subtitle = if (enabled) "Включена" else "Выключена"
                    )
                },
                icon = Icons.Rounded.DataSaverOn,
                title = "Экономия трафика",
                subtitle = "Отключает автозапуск видео в ленте",
                shape = segmentedCardShape(2, 3)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Настройки сохраняются на устройстве и действуют в ленте и новостях.",
            style = MaterialTheme.typography.labelSmall,
            color = c.onSurfaceVariant
        )
    }
}

// -------------------------------------------------------------- плитки

@Composable
private fun SettingsGrid(
    updateAvailable: Boolean,
    onAppearance: () -> Unit,
    onAvatar: () -> Unit,
    onCache: () -> Unit,
    onMedia: () -> Unit,
    onGiftShop: () -> Unit,
    onNyEvent: () -> Unit,
    onFunZone: () -> Unit,
    onUpdate: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SettingsTile(
                title = "Оформление",
                icon = Icons.Rounded.AutoAwesome,
                modifier = Modifier
                    .weight(1f)
                    .height(114.dp),
                onClick = onAppearance
            )
            SettingsTile(
                title = "Стиль аватарки",
                icon = Icons.Rounded.Face,
                modifier = Modifier
                    .weight(1f)
                    .height(114.dp),
                onClick = onAvatar
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SettingsTile(
                title = "Ларёк подарков",
                icon = Icons.Rounded.Redeem,
                modifier = Modifier
                    .weight(1f)
                    .height(114.dp),
                onClick = onGiftShop
            )
            SettingsTile(
                title = "Новогодний ларёк",
                icon = Icons.Rounded.AcUnit,
                modifier = Modifier
                    .weight(1f)
                    .height(114.dp),
                onClick = onNyEvent
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SettingsTile(
                title = "Кэш и память",
                icon = Icons.Rounded.Delete,
                modifier = Modifier
                    .weight(1f)
                    .height(114.dp),
                onClick = onCache
            )
            SettingsTile(
                title = "Медиа и видео",
                icon = Icons.Rounded.PlayCircle,
                modifier = Modifier
                    .weight(1f)
                    .height(114.dp),
                onClick = onMedia
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SettingsTile(
                title = "Смешнявки",
                icon = Icons.Rounded.Science,
                modifier = Modifier
                    .weight(1f)
                    .height(114.dp),
                onClick = onFunZone
            )
            SettingsTile(
                title = "Обновление",
                icon = Icons.Rounded.SystemUpdateAlt,
                modifier = Modifier
                    .weight(1f)
                    .height(114.dp),
                showUpdateDot = updateAvailable,
                onClick = onUpdate
            )
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SettingsTile(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    showUpdateDot: Boolean = false,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val cardShape = ghastlyCardShape()
    GhastlyGlassBox(
        modifier = modifier,
        shape = cardShape,
        glass = glass
    ) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxSize(),
        shape = cardShape,
        color = if (glass) Color.Transparent else c.surfaceContainerHigh
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = c.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (showUpdateDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF22C55E))
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = c.onSurface,
                modifier = Modifier.align(Alignment.BottomStart),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    val primaryAccent = c.primary
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val cardShape = ghastlyCardShape()
    GhastlyGlassBox(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        glass = glass
    ) {
    Surface(
        onClick = {
            state.updateDialogOpen = true
            state.checkForAppUpdate(silent = true)
        },
        shape = cardShape,
        color = if (glass) Color.Transparent else c.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
        ) {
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
                            tint = c.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Обновление приложения",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = c.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} · сборка ${BuildConfig.VERSION_CODE}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = c.onSurfaceVariant.copy(alpha = 0.82f)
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
                            tint = c.onSurfaceVariant.copy(alpha = 0.66f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                ExpressiveWavyDivider(
                    modifier = Modifier.fillMaxWidth(),
                    color = c.outlineVariant,
                    height = 12.dp,
                    amplitude = 2.dp,
                    wavelength = 22.dp,
                    strokeWidth = 1.5.dp,
                    intensity = 0.55f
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
                        color = c.onSurfaceVariant.copy(alpha = 0.92f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
        containerColor = ghastlySheetContainerColor(c.surfaceContainerLow),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { PixelSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .ghastlyRootSurface()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp)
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
                val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
                val dark = LocalGhastlyDark.current
                val notesShape = ghastlyCardShape()
                Surface(
                    shape = notesShape,
                    color = if (glass) ghastlyGlassCardColor(dark) else c.surfaceContainerHigh,
                    border = if (glass) {
                        null
                    } else {
                        BorderStroke(1.dp, c.outlineVariant.copy(alpha = 0.28f))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (glass) Modifier.ghastlyTopGlint(notesShape, dark) else Modifier)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventTeaser(onClick: () -> Unit) {
    val phase = 0f
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        shape = RoundedCornerShape(28.dp),
        color = Color.Transparent
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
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
}

@Composable
private fun SnowToggleRow(state: StoreState) {
    val active = isNewYearEventActive()
    ExpressiveToggleRow(
        checked = active && state.snowfallEnabled,
        onCheckedChange = { state.toggleSnowfall(it) },
        icon = Icons.Rounded.AcUnit,
        title = "Новогодний снег",
        subtitle = if (active) {
            "Мягкие снежинки поверх всех экранов"
        } else {
            "Ивент завершён · вернётся в декабре"
        },
        enabled = active,
        shape = segmentedCardShape(0, 1)
    )
}

// --------------------------------------------------- шторка стиля аватарки

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AvatarStyleDialog(state: StoreState, onClose: () -> Unit) {
    val profile = state.profile
    val c = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val closeSheet = {
        scope.launch {
            try {
                if (sheetState.isVisible) sheetState.hide()
            } catch (_: Throwable) {
            } finally {
                onClose()
            }
        }
        Unit
    }
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = ghastlySheetContainerColor(c.surfaceContainerLow),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .ghastlyRootSurface()
                .blockSheetDrag()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 30.dp)
        ) {
            PixelSheetDragHandle()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Стиль аватарки",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = c.onSurface
                    )
                    Text(
                        text = "Живое превью и форма маски",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.onSurfaceVariant
                    )
                }
                TextButton(onClick = closeSheet) {
                    Text("Готово", fontWeight = FontWeight.Bold, color = c.primary)
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(c.surfaceContainerHigh)
                    .padding(vertical = 22.dp),
                contentAlignment = Alignment.Center
            ) {
                CookieAvatar(
                    imageUrl = profile?.avatarUrl.orEmpty(),
                    name = profile?.displayName ?: "Профиль",
                    size = 110.dp,
                    shape = profile?.shape ?: AvatarShapeKind.COOKIE,
                    spin = profile?.rotateAvatarShape == true,
                    avatarFrame = profile?.avatarFrame.orEmpty(),
                    avatarAccessory = profile?.avatarAccessory.orEmpty(),
                    nyOutline = state.nyOutline,
                    nyAccessory = state.nyAccessory
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Форма маски",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = c.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvatarShapeKind.values().forEach { kind ->
                    val selected = profile?.shape == kind
                    Surface(
                        onClick = {
                            profile?.let { state.persistProfile(it.copy(shape = kind)) }
                        },
                        modifier = Modifier.width(68.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) c.primaryContainer else c.surfaceContainerHigh
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ShapePreview(kind = kind, selected = selected, size = 34.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = kind.label,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) c.onPrimaryContainer else c.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            ExpressiveToggleRow(
                checked = profile?.rotateAvatarShape == true,
                onCheckedChange = { state.toggleAvatarRotation(it) },
                icon = Icons.Rounded.Refresh,
                title = "Вращение формы",
                subtitle = "Маска плавно вращается, фото остаётся ровным",
                shape = segmentedCardShape(0, 1)
            )
        }
    }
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
        containerColor = ghastlySheetContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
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

private fun dataCacheSizeBytes(context: Context): Long {
    val apkPath = File(context.cacheDir, "apk").absolutePath
    val children = context.cacheDir.listFiles() ?: return 0L
    return children.filter { it.absolutePath != apkPath }.sumOf { sizeOf(it) }
}

private fun apkCacheSizeBytes(context: Context): Long =
    sizeOf(File(context.cacheDir, "apk"))

private fun cacheSizeBytes(context: Context): Long =
    dataCacheSizeBytes(context) + apkCacheSizeBytes(context)

private fun sizeOf(file: File?): Long {
    if (file == null || !file.exists()) return 0L
    if (file.isFile) return file.length()
    val children = file.listFiles() ?: return 0L
    var total = 0L
    children.forEach { total += sizeOf(it) }
    return total
}

private fun clearDataCache(context: Context): Long {
    val apkPath = File(context.cacheDir, "apk").absolutePath
    val children = context.cacheDir.listFiles() ?: return 0L
    var freed = 0L
    children.forEach { child ->
        if (child.absolutePath != apkPath) {
            freed += sizeOf(child)
            runCatching { child.deleteRecursively() }
        }
    }
    return freed
}

private fun clearApkCache(context: Context): Long {
    val children = File(context.cacheDir, "apk").listFiles() ?: return 0L
    var freed = 0L
    children.forEach { child ->
        freed += sizeOf(child)
        runCatching { child.deleteRecursively() }
    }
    return freed
}

private fun clearAppCache(context: Context): Long =
    clearDataCache(context) + clearApkCache(context)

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
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val dark = LocalGhastlyDark.current
    val cardShape = ghastlyCardShape()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (glass) Modifier.ghastlyTopGlint(cardShape, dark) else Modifier),
        shape = cardShape,
        color = if (glass) ghastlyGlassCardColor(dark) else c.surfaceContainerHigh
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
            .ghastlyRootSurface()
            .blockSheetDrag()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 36.dp)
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
        val promoGlass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
        val promoDark = LocalGhastlyDark.current
        val promoShape = ghastlyCardShape()
        Surface(
            shape = promoShape,
            color = if (promoGlass) ghastlyGlassCardColor(promoDark) else c.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (promoGlass) Modifier.ghastlyTopGlint(promoShape, promoDark) else Modifier)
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
        val grantGlass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
        val grantDark = LocalGhastlyDark.current
        val grantShape = ghastlyCardShape()
        Surface(
            shape = grantShape,
            color = if (grantGlass) ghastlyGlassCardColor(grantDark) else c.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (grantGlass) Modifier.ghastlyTopGlint(grantShape, grantDark) else Modifier)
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
        val testGlass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
        val testDark = LocalGhastlyDark.current
        val testShape = ghastlyCardShape()
        Surface(
            shape = testShape,
            color = if (testGlass) ghastlyGlassCardColor(testDark) else c.tertiaryContainer.copy(alpha = 0.7f),
            contentColor = c.onTertiaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testGlass) Modifier.ghastlyTopGlint(testShape, testDark) else Modifier)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatorChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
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
