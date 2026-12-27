package com.ghastlystore.app

import android.os.Bundle
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Жёсткий портрет: переворот телефона не должен ни пересоздавать
        // активити, ни ронять кадры пересчётом раскладки.
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        // Глобальный перехватчик вылетов: любой краш покажет экран CrashLog.
        CrashLog.install(applicationContext)
        enableEdgeToEdge()
        setContent {
            GhastlyStoreApp()
        }
    }
}

@Composable
fun GhastlyStoreApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val supabase = remember {
        SupabaseClient(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY)
    }
    val deviceId = remember { LocalPrefs.deviceId(context) }
    val state = remember { StoreState(context, supabase, scope, snackbar, deviceId) }

    LaunchedEffect(Unit) { state.bootstrap() }

    // Ящик сообщений обновляется сам, пока человек в приложении.
    LaunchedEffect(state.loggedIn) {
        while (state.loggedIn) {
            state.refreshNotifications()
            delay(60_000)
        }
    }

    // Тема выбирается в настройках приложения и применяется сразу ко всему приложению.
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val darkTheme = when (state.uiMode) {
        UiMode.LIGHT -> false
        UiMode.DARK -> true
        UiMode.SYSTEM -> systemDark
    }
    GhastlyTheme(
        theme = state.theme,
        darkTheme = darkTheme,
        slop = state.materialSlop,
        uiStyle = state.ghastlyUiStyle,
        refraction = state.ghastlyRefraction
    ) {
        // Surface задаёт onBackground как цвет текста по умолчанию для ВСЕГО
        // дерева: без него Text вне Surface/Scaffold (оверлеи, диалоги,
        // полноэкранные экраны) рисовался системным чёрным и сливался
        // с тёмным фоном.
        val glassStyle = state.ghastlyUiStyle == GhastlyUiStyle.LIQUID_GLASS && !state.materialSlop
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (glassStyle) {
                        Modifier.ghastlyRootSurface()
                    } else {
                        Modifier
                    }
                ),
            color = if (glassStyle) {
                ghastlyGlassRootColor(darkTheme)
            } else {
                MaterialTheme.colorScheme.background
            },
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            // Рассыпание включается глобально: контроллер и сенсор живут
            // над всем деревом, поэтому эффект доступен любому экрану.
            val shatter = remember { ShatterController() }
            GravitySensorEffect(shatter)
            CompositionLocalProvider(LocalShatter provides shatter) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AppRoot(state = state, snackbar = snackbar)
                    // Верхние уведомления-пилюли поверх любого экрана:
                    // заменяют белые системные Toast снизу.
                    TopStatusHost(modifier = Modifier.align(Alignment.TopCenter))
                }
            }
        }
    }
}

@Composable
private fun AppRoot(state: StoreState, snackbar: SnackbarHostState) {
    // Пока сессии нет — экран приветствия со входом и регистрацией.
    if (!state.loggedIn) {
        Box(modifier = Modifier.fillMaxSize()) {
            AuthScreen(state)
            state.rewardToast?.let { toast ->
                TopRewardToast(toast = toast, onDismiss = { state.dismissReward() })
            }
            state.zoomedBadge?.let { kind ->
                BadgeZoomOverlay(kind = kind, onDismiss = { state.closeBadge() })
            }
        }
        return
    }

    MainApp(state = state, snackbar = snackbar)
}

@Composable
private fun MainApp(state: StoreState, snackbar: SnackbarHostState) {
    val context = LocalContext.current

    // Тихая фоновая проверка последней версии приложения в Supabase.
    LaunchedEffect(Unit) {
        state.checkForAppUpdate(silent = true)
    }

    val backConsumes = state.publicProfileTarget != null ||
        state.authorTarget != null ||
        state.detailApp != null ||
        state.dialogTarget != null ||
        state.zoomedBadge != null ||
        state.showPublishApp ||
        state.showPublishNews ||
        state.notificationsOpen ||
        state.editingApp != null ||
        state.postComposerOpen ||
        state.repostTarget != null ||
        state.appSettingsOpen ||
        state.profileSettingsOpen ||
        state.nyEventOpen ||
        state.giftShopOpen ||
        state.funZoneOpen ||
        state.showOwnerBadge ||
        state.tab != AppTab.APPS

    var showExitDialog by remember { mutableStateOf(false) }

    // На корневом экране «Назад» не выкидывает из приложения молча:
    // сначала спрашиваем подтверждение в стиле Material You.
    BackHandler(enabled = !backConsumes) {
        showExitDialog = true
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = CardShape,
            title = {
                Text(
                    text = "Выход",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = { Text("Вы хотите выйти из приложения?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        (context as? ComponentActivity)?.finish()
                    }
                ) {
                    Text(
                        text = "Да",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Нет")
                }
            }
        )
    }

    BackHandler(enabled = backConsumes) {
        when {
            state.zoomedBadge != null -> state.closeBadge()
            state.showPublishApp -> state.showPublishApp = false
            state.showPublishNews -> state.showPublishNews = false
            state.notificationsOpen -> state.notificationsOpen = false
            state.editingApp != null -> state.closeEditApp()
            state.postComposerOpen -> state.postComposerOpen = false
            state.repostTarget != null -> state.repostTarget = null
            state.nyEventOpen -> state.nyEventOpen = false
            state.giftShopOpen -> state.closeGiftShop()
            state.funZoneOpen -> state.funZoneOpen = false
            state.appSettingsOpen -> state.requestCloseAppSettings()
            state.profileSettingsOpen -> state.profileSettingsOpen = false
            state.showOwnerBadge -> state.showOwnerBadge = false
            state.publicProfileTarget != null -> state.closePublicProfile()
            state.authorTarget != null -> state.authorTarget = null
            state.dialogTarget != null -> state.closeChat()
            state.detailApp != null -> state.closeDetail()
            else -> state.selectTab(AppTab.APPS)
        }
    }

    var pendingInstall by remember { mutableStateOf<File?>(null) }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val file = pendingInstall
        pendingInstall = null
        if (file == null) return@rememberLauncherForActivityResult
        if (ApkInstaller.canInstall(context)) {
            if (!ApkInstaller.install(context, file)) {
                state.toast("Не удалось открыть установщик")
            }
        } else {
            state.toast("Разрешение на установку не выдано")
        }
    }

    // OTA-обновление: после выдачи разрешения на установку запускаем установщик.
    val updatePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        state.installPendingUpdate()
    }
    val pendingUpdateFile = state.pendingUpdateFile
    LaunchedEffect(pendingUpdateFile) {
        if (pendingUpdateFile != null && !ApkInstaller.canInstall(context)) {
            try {
                updatePermissionLauncher.launch(ApkInstaller.permissionIntent(context))
            } catch (e: Exception) {
                state.toast("Откройте настройки и разрешите установку")
            }
        }
    }

    val downloadTarget = state.pendingDownload
    LaunchedEffect(downloadTarget?.id) {
        val app = downloadTarget ?: return@LaunchedEffect
        state.pendingDownload = null
        state.downloadingId = app.id
        state.installingId = app.id
        state.installStage = InstallStage.DOWNLOADING
        state.downloadProgress = 0
        state.downloadFraction = 0f
        state.cancelDownloadId = null
        // Скачивание живёт в постоянном scope ApkInstaller: уход с экрана
        // и закрытие шторки больше не обрывают загрузку.
        ApkInstaller.launchDownload(
            context = context,
            url = app.apkUrl,
            fileName = ApkInstaller.fileNameFor(app.name, app.version),
            appId = app.id,
            onProgress = { fraction ->
                if (state.cancelDownloadId == app.id) {
                    ApkInstaller.cancelDownload()
                } else {
                    state.downloadFraction = fraction
                    state.downloadProgress = (fraction * 100).toInt()
                }
            },
            onSuccess = { file ->
                state.downloadingId = null
                state.installStage = InstallStage.INSTALLING
                if (ApkInstaller.canInstall(context)) {
                    if (!ApkInstaller.install(context, file)) {
                        state.toast("Не удалось открыть установщик")
                        state.installStage = InstallStage.IDLE
                        state.installingId = null
                    }
                } else {
                    pendingInstall = file
                    state.toast("Разрешите установку из GhastlyStore")
                    try {
                        settingsLauncher.launch(ApkInstaller.permissionIntent(context))
                    } catch (e: Exception) {
                        state.toast("Откройте настройки и разрешите установку")
                    }
                }
            },
            onError = { error ->
                state.cancelDownloadId = null
                state.installStage = InstallStage.IDLE
                state.installingId = null
                state.downloadingId = null
                state.downloadFraction = 0f
                state.downloadProgress = 0
                if (error !is CancellationException) {
                    state.toast(error.message ?: "Не удалось скачать APK")
                }
            }
        )
    }

    // Возврат из системного установщика: кольцо исчезает, иконка
    // пружинно возвращается к 72.dp, наличие пакета перепроверяется.
    val hostActivity = context as? ComponentActivity
    DisposableEffect(hostActivity) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    state.presenceActive = true
                    if (state.installStage != InstallStage.IDLE) {
                        state.installStage = InstallStage.IDLE
                        state.installingId = null
                        state.downloadingId = null
                        state.downloadFraction = 0f
                        state.downloadProgress = 0
                        state.detailApp?.let { state.refreshInstalledState(it) }
                    }
                }
                // Свернули приложение — перестаём светиться «в сети».
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> state.presenceActive = false
                else -> Unit
            }
        }
        hostActivity?.lifecycle?.addObserver(observer)
        onDispose { hostActivity?.lifecycle?.removeObserver(observer) }
    }

    val overlayOpen = state.dialogTarget != null ||
        state.notificationsOpen ||
        state.editingApp != null
    val blurModifier = if (state.zoomedBadge != null) {
        Modifier.blur(16.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
    } else {
        Modifier
    }

    // Сохраняет состояние каждой вкладки между переключениями.
    val tabStates = rememberSaveableStateHolder()

    // Liquid Glass: снимок ленты под плавающей капсулой для AGSL-линзы.
    val glassStyle = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS
    val backdrop = rememberGraphicsLayer()
    val recordModifier = if (glassStyle) {
        Modifier.drawWithContent {
            backdrop.record { this@drawWithContent.drawContent() }
            drawLayer(backdrop)
        }
    } else {
        Modifier
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Всё содержимое приложения: при крупном просмотре бейджа размывается.
        Box(modifier = Modifier.fillMaxSize().then(recordModifier).then(blurModifier)) {
            Scaffold(
                containerColor = if (glassStyle) {
                    ghastlyGlassRootColor(LocalGhastlyDark.current)
                } else {
                    MaterialTheme.colorScheme.background
                },
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = { AppHeader(state) },
                bottomBar = {
                    if (!glassStyle && state.detailApp == null && !overlayOpen) {
                        // Нижняя панель — тоже «осколок»: при включённом
                        // рассыпании она падает и подпрыгивает вместе со всем.
                        ShatterPiece(seed = 7331) { AppBottomBar(state) }
                    }
                },
                floatingActionButton = {
                    if (state.detailApp == null && !overlayOpen && state.publicProfileTarget == null) {
                        ShatterPiece(seed = 7332) {
                            Box(modifier = Modifier.padding(bottom = if (glassStyle) 78.dp else 0.dp)) {
                                AppFab(state)
                            }
                        }
                    }
                }
            ) { innerPadding ->
                // Каждая вкладка живёт в своём SaveableStateProvider: при переходе
                // экран не пересоздаётся, скролл и поля остаются на месте,
                // поэтому переключение происходит мгновенно.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    tabStates.SaveableStateProvider(state.tab.name) {
                        val noPadding = PaddingValues(0.dp)
                        when (state.tab) {
                            AppTab.APPS -> AppsScreen(state, StoreKind.APP, noPadding)
                            AppTab.GAMES -> AppsScreen(state, StoreKind.GAME, noPadding)
                            AppTab.NEWS -> NewsScreen(state, noPadding)
                            AppTab.FEED -> FeedScreen(state, noPadding)
                            AppTab.CHATS -> DialogsScreen(state = state, contentPadding = noPadding)
                            AppTab.PROFILE -> ProfileScreen(state, noPadding)
                        }
                    }
                }
            }

            // Полноэкранная карточка приложения как в Google Play.
            state.detailApp?.let { app ->
                AppDetailScreen(state = state, app = app)
            }

            // Личные диалоги поверх вкладок.
            if (state.dialogTarget != null) {
                ChatScreen(state = state)
            }

            // Полноценный экран чужого профиля поверх вкладок (без FAB «+ Пост»).
            state.publicProfileTarget?.let { target ->
                PublicProfileScreen(state = state, profile = target)
            }
        }

        // Плавающая капсула Liquid Glass: строго по центру снизу, не прячется
        // при скролле и преломляет содержимое ленты под собой.
        if (glassStyle &&
            state.detailApp == null &&
            !overlayOpen &&
            state.publicProfileTarget == null
        ) {
            // Записанный слой фона нужен ТОЛЬКО капсуле: её AGSL-линза
            // преломляет ленту. Карточки внутри ленты не должны семплить
            // записываемый слой рекурсивно — они видят null и рисуют
            // собственный дымчатый фолбэк.
            CompositionLocalProvider(LocalGhastlyBackdrop provides backdrop) {
                GhastlyLiquidGlassNavBar(
                    state = state,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        // Мягкий новогодний снегопад поверх всех экранов и вкладок.
        // Canvas не перехватывает нажатия, а после 8 января ивент гаснет сам.
        if (isNewYearEventActive() && state.snowfallEnabled) {
            GlobalSnowfallOverlay(modifier = Modifier.fillMaxSize())
        }

        // Верхнее уведомление о награде — не размывается и всегда сверху.
        state.rewardToast?.let { toast ->
            TopRewardToast(toast = toast, onDismiss = { state.dismissReward() })
        }

        // Крупный бейдж с размытием фона.
        state.zoomedBadge?.let { kind ->
            BadgeZoomOverlay(kind = kind, onDismiss = { state.closeBadge() })
        }

        // Коната Изуми гуляет по волнистой линии внизу экрана.
        if (state.konataEnabled) {
            KonataOverlay()
        }
    }

    if (state.showPublishApp) {
        PublishAppSheet(state)
    }

    if (state.showPublishNews) {
        PublishNewsSheet(state)
    }

    if (state.notificationsOpen) {
        NotificationsSheet(state)
    }

    if (state.editingApp != null) {
        EditAppSheet(state)
    }

    if (state.postComposerOpen) {
        PostComposerSheet(state)
    }

    if (state.repostTarget != null) {
        RepostSheet(state)
    }

    if (state.showOwnerBadge) {
        OwnerBadgeDialog(onDismiss = { state.showOwnerBadge = false })
    }

    if (state.appSettingsOpen) {
        AppSettingsSheet(state)
    }

    if (state.nyEventOpen) {
        NewYearEventScreen(state)
    }

    if (state.giftShopOpen) {
        GiftShopSheet(state)
    }

    if (state.funZoneOpen) {
        FunZoneScreen(state)
    }

    // Заявка в разработчики (7 тапов по заголовку) и её разбор в ящике.
    DevApplicationDialog(state)
    DevLetterDialog(state)

    state.authorTarget?.let { name ->
        AuthorProfileSheet(state, name)
    }
}

/**
 * Карточка-уведомление о награде: плавно выезжает сверху,
 * держится пару секунд и уезжает обратно.
 */
@Composable
private fun TopRewardToast(toast: RewardToast, onDismiss: () -> Unit) {
    var visible by remember(toast.stamp) { mutableStateOf(false) }
    val glassToast = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val glassDark = LocalGhastlyDark.current
    val toastShape = RoundedCornerShape(if (glassToast) 22.dp else 24.dp)
    LaunchedEffect(toast.stamp) {
        visible = true
        delay(3200)
        visible = false
        delay(320)
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(animationSpec = tween(320)) { -it } + fadeIn(tween(220)),
            exit = slideOutVertically(animationSpec = tween(280)) { -it } + fadeOut(tween(200))
        ) {
            Surface(
                shape = toastShape,
                color = if (glassToast) {
                    ghastlyGlassCardColor(glassDark)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                tonalElevation = if (glassToast) 0.dp else 6.dp,
                shadowElevation = if (glassToast) 0.dp else 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (glassToast) Modifier.ghastlyTopGlint(toastShape, glassDark) else Modifier
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (toast.badge != null) {
                        BadgeChip(kind = toast.badge, size = 38.dp)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(softGradient()),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = toast.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = toast.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppFab(state: StoreState) {
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    when (state.tab) {
        AppTab.PROFILE -> {
            if (state.profileTab == ProfileTab.POSTS) {
                if (glass) {
                    GhastlyGlassButton(
                        text = "Пост",
                        icon = Icons.Rounded.Add,
                        onClick = { state.openPostComposer() }
                    )
                } else {
                    ExtendedFloatingActionButton(
                        onClick = { state.openPostComposer() },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Пост") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
        AppTab.NEWS -> {
            if (state.canPostNews) {
                if (glass) {
                    GhastlyGlassButton(
                        text = "Новость",
                        icon = Icons.Rounded.Add,
                        onClick = { state.showPublishNews = true }
                    )
                } else {
                    ExtendedFloatingActionButton(
                        onClick = { state.showPublishNews = true },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Новость") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
        AppTab.APPS, AppTab.GAMES -> {
            if (state.canPublishApps) {
                if (glass) {
                    GhastlyGlassButton(
                        text = if (state.tab == AppTab.GAMES) "Игра" else "Приложение",
                        icon = Icons.Rounded.Add,
                        onClick = { state.showPublishApp = true }
                    )
                } else {
                    ExtendedFloatingActionButton(
                        onClick = { state.showPublishApp = true },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text(if (state.tab == AppTab.GAMES) "Игра" else "Приложение") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
        AppTab.FEED, AppTab.CHATS -> Unit
    }
}

@Composable
private fun AppHeader(state: StoreState) {
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val headerBackground = if (glass) Color.Transparent else MaterialTheme.colorScheme.background
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(10f)
            .background(headerBackground)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                avatarUrl = state.profile?.avatarUrl ?: "",
                name = state.profile?.displayName ?: "G",
                size = 42.dp,
                shape = state.profile?.shape ?: AvatarShapeKind.COOKIE,
                spin = state.profile?.rotateAvatarShape == true,
                avatarFrame = state.profile?.avatarFrame ?: "",
                avatarAccessory = state.profile?.avatarAccessory ?: ""
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "GhastlyStore",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        // Семь быстрых тапов — заявка в разработчики.
                        modifier = Modifier.springClick { state.tapTitle() }
                    )
                    if (state.devMode || state.hasDeveloperBadge) {
                        Spacer(Modifier.width(8.dp))
                        DevBadge()
                    }
                }
                // Праздничная гирлянда с переливающимися огоньками в шапке.
                if (isNewYearEventActive()) {
                    TopGarlandBar(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 1.dp),
                        bulbCount = 10,
                        height = 12.dp
                    )
                }
                val hint = state.devHint
                Text(
                    text = when {
                        hint != null -> hint
                        state.devMode || state.hasDeveloperBadge ->
                            "Режим разработчика · публикация включена"
                        state.supabase.isConfigured -> "Магазин, новости и сообщество · онлайн"
                        else -> "Локальный режим · без облака"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hint != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (hint != null) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            if (glass) {
                // Liquid Glass: два соседних действия — одна общая дымчатая
                // капсула 44dp с центрами иконок строго через 42dp.
                GhastlyHeaderBubbleGroup(
                    actions = listOf(
                        GhastlyHeaderBubbleAction(
                            icon = Icons.Rounded.Notifications,
                            contentDescription = "Сообщения",
                            onClick = { state.openNotifications() },
                            badge = {
                                if (state.unreadNotifications > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 3.dp, end = 4.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.error),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (state.unreadNotifications > 9) "9+" else state.unreadNotifications.toString(),
                                            color = MaterialTheme.colorScheme.onError,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        ),
                        GhastlyHeaderBubbleAction(
                            icon = Icons.Rounded.Settings,
                            contentDescription = "Настройки приложения",
                            onClick = {
                                state.appSettingsOpen = true
                                state.markBadgesSeen()
                            },
                            badge = {
                                if (state.hasNewBadges) {
                                    NewBadgeDot(
                                        small = true,
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    )
                                }
                            }
                        )
                    )
                )
            } else {
                // Ящик сообщений с индикатором непрочитанных.
                Box {
                    SquareIconButton(
                        icon = Icons.Rounded.Notifications,
                        contentDescription = "Сообщения",
                        onClick = { state.openNotifications() }
                    )
                    if (state.unreadNotifications > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (state.unreadNotifications > 9) "9+" else state.unreadNotifications.toString(),
                                color = MaterialTheme.colorScheme.onError,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                // Квадратная кнопка настроек приложения правее логотипа.
                Box {
                    SquareIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Настройки приложения",
                        onClick = {
                            state.appSettingsOpen = true
                            state.markBadgesSeen()
                        }
                    )
                    if (state.hasNewBadges) {
                        NewBadgeDot(
                            small = true,
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SquareIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    if (glass) {
        GhastlyHeaderBubbleButton(
            icon = icon,
            contentDescription = contentDescription,
            onClick = onClick
        )
        return
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .size(44.dp)
            .springClick(onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun AppBottomBar(state: StoreState) {
    // MD3: плотная тональная поверхность без рамок и прозрачного стекла.
    val container = MaterialTheme.colorScheme.surfaceContainerLow
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        color = container,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.values().forEach { tab ->
                BottomTab(
                    tab = tab,
                    selected = tab == state.tab,
                    modifier = Modifier.weight(1f)
                ) {
                    state.selectTab(tab)
                }
            }
        }
    }
}

private fun tabIconFilled(tab: AppTab): ImageVector = when (tab) {
    AppTab.APPS -> Icons.Rounded.Apps
    AppTab.GAMES -> Icons.Rounded.Extension
    AppTab.FEED -> Icons.Rounded.Forum
    AppTab.CHATS -> Icons.Rounded.Chat
    AppTab.NEWS -> Icons.Rounded.Newspaper
    AppTab.PROFILE -> Icons.Rounded.Person
}

private fun tabIconOutlined(tab: AppTab): ImageVector = when (tab) {
    AppTab.APPS -> Icons.Outlined.Apps
    AppTab.GAMES -> Icons.Outlined.Extension
    AppTab.FEED -> Icons.Outlined.Forum
    AppTab.CHATS -> Icons.Outlined.Chat
    AppTab.NEWS -> Icons.Outlined.Newspaper
    AppTab.PROFILE -> Icons.Outlined.Person
}

@Composable
private fun BottomTab(
    tab: AppTab,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val iconScale = remember { Animatable(1f) }
    val pillWidth by animateDpAsState(
        targetValue = if (selected) 64.dp else 28.dp,
        animationSpec = spring<Dp>(
            dampingRatio = 0.52f,
            stiffness = 340f
        ),
        label = "bottomNavPillWidth"
    )

    LaunchedEffect(pressed) {
        if (!pressed) return@LaunchedEffect
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    LaunchedEffect(selected) {
        if (!selected) {
            iconScale.snapTo(1f)
            return@LaunchedEffect
        }
        iconScale.animateTo(1.15f, animationSpec = tween(90))
        iconScale.animateTo(
            1f,
            animationSpec = spring(dampingRatio = 0.48f, stiffness = 480f)
        )
    }

    val foreground = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            // Явно без ripple: Material-индикатор на тапе оставлял тёмный след.
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .requiredWidth(64.dp)
                .height(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(pillWidth)
                    .height(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        }
                    )
            )
            Icon(
                imageVector = if (selected) tabIconFilled(tab) else tabIconOutlined(tab),
                contentDescription = tab.label,
                tint = foreground,
                modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer {
                        scaleX = iconScale.value
                        scaleY = iconScale.value
                    }
            )
        }
        Spacer(Modifier.size(2.dp))
        Text(
            text = tab.shortLabel,
            color = foreground,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 0.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
