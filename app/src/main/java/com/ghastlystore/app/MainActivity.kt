package com.ghastlystore.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GhastlyTheme {
                GhastlyStoreApp()
            }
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

    val downloadTarget = state.pendingDownload
    LaunchedEffect(downloadTarget?.id) {
        val app = downloadTarget ?: return@LaunchedEffect
        state.pendingDownload = null
        state.downloadingId = app.id
        state.downloadProgress = 0
        try {
            val file = ApkInstaller.download(
                context = context,
                url = app.apkUrl,
                fileName = ApkInstaller.fileNameFor(app.name, app.version),
                onProgress = { state.downloadProgress = it }
            )
            if (ApkInstaller.canInstall(context)) {
                if (!ApkInstaller.install(context, file)) {
                    state.toast("Не удалось открыть установщик")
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
        } catch (e: Exception) {
            state.toast(e.message ?: "Не удалось скачать APK")
        } finally {
            state.downloadingId = null
            state.downloadProgress = 0
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { AppHeader(state) },
        bottomBar = { AppBottomBar(state) },
        floatingActionButton = { AppFab(state) }
    ) { innerPadding ->
        AnimatedContent(
            targetState = state.tab,
            transitionSpec = {
                val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                (
                    fadeIn(animationSpec = tween(220)) +
                        slideInHorizontally(animationSpec = tween(280)) { it / 9 * direction }
                    ) togetherWith (
                    fadeOut(animationSpec = tween(140)) +
                        slideOutHorizontally(animationSpec = tween(200)) { -it / 14 * direction }
                    )
            },
            label = "tabContent"
        ) { tab ->
            when (tab) {
                AppTab.STORE -> StoreScreen(state, innerPadding)
                AppTab.NEWS -> NewsScreen(state, innerPadding)
                AppTab.FEED -> FeedScreen(state, innerPadding)
                AppTab.PROFILE -> ProfileScreen(state, innerPadding)
            }
        }
    }

    if (state.showPin) {
        PinDialog(
            onDismiss = { state.showPin = false },
            onSuccess = {
                state.showPin = false
                state.devMode = true
                state.toast("Dev-режим включён")
            }
        )
    }

    if (state.showPublishApp) {
        PublishAppSheet(state)
    }

    if (state.showPublishNews) {
        PublishNewsSheet(state)
    }

    if (state.reviewsTarget != null) {
        ReviewsSheet(state)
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

    state.authorTarget?.let { name ->
        AuthorProfileSheet(state, name)
    }
}

@Composable
private fun AppFab(state: StoreState) {
    when (state.tab) {
        AppTab.PROFILE -> {
            if (state.profileTab == ProfileTab.POSTS) {
                ExtendedFloatingActionButton(
                    onClick = { state.openPostComposer() },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Пост") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        AppTab.NEWS -> {
            if (state.canPostNews) {
                ExtendedFloatingActionButton(
                    onClick = { state.showPublishNews = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Новость") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        AppTab.STORE -> {
            if (state.devMode) {
                ExtendedFloatingActionButton(
                    onClick = { state.showPublishApp = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Приложение") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        AppTab.FEED -> Unit
    }
}

@Composable
private fun AppHeader(state: StoreState) {
    var taps by remember { mutableStateOf(0) }
    var lastTapAt by remember { mutableStateOf(0L) }

    val registerTap: () -> Unit = {
        val now = System.currentTimeMillis()
        taps = if (now - lastTapAt > 1200L) 1 else taps + 1
        lastTapAt = now
        if (taps >= 5) {
            taps = 0
            state.showPin = true
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 10.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { registerTap() },
                    onLongPress = { state.showPin = true }
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        CookieAvatar(
            imageUrl = state.profile?.avatarUrl ?: "",
            name = state.profile?.displayName ?: "G",
            size = 42.dp,
            shape = state.profile?.shape ?: AvatarShapeKind.COOKIE,
            spin = true
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "GhastlyStore",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (state.devMode) {
                    Spacer(Modifier.width(8.dp))
                    DevBadge()
                }
            }
            Text(
                text = when {
                    state.devMode -> "Режим разработчика · публикация включена"
                    state.supabase.isConfigured -> "Магазин, новости и сообщество · онлайн"
                    else -> "Локальный режим · без облака"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AppBottomBar(state: StoreState) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .navigationBarsPadding()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)),
            shadowElevation = 10.dp,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppTab.values().forEach { tab ->
                    BottomTab(
                        tab = tab,
                        selected = tab == state.tab,
                        modifier = Modifier.weight(1f)
                    ) { state.tab = tab }
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab): ImageVector = when (tab) {
    AppTab.STORE -> Icons.Rounded.Storefront
    AppTab.NEWS -> Icons.Rounded.Newspaper
    AppTab.FEED -> Icons.Rounded.Forum
    AppTab.PROFILE -> Icons.Rounded.Person
}

@Composable
private fun BottomTab(
    tab: AppTab,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.93f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bottomTabScale"
    )
    val background by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(240),
        label = "bottomTabBg"
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(240),
        label = "bottomTabFg"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(background)
            .springClick(onClick)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tabIcon(tab),
            contentDescription = tab.label,
            tint = foreground,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.size(3.dp))
        Text(
            text = tab.label,
            color = foreground,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 0.sp,
            maxLines = 1
        )
    }
}
