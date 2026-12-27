package com.ghastlystore.app

import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Состояния главной кнопки приложения (Google Play-стиль). */
enum class AppActionState {
    COMING_SOON,
    IN_DEVELOPMENT,
    DOWNLOADING,
    INSTALLING,
    INSTALLED,
    UPDATE,
    FILE_DROP,
    INSTALL
}

/** Карточка приложения 1-в-1 как в Google Play. */
@Composable
fun AppDetailScreen(state: StoreState, app: StoreApp) {
    var descriptionExpanded by remember(app.id) { mutableStateOf(false) }
    var selectedStars by remember(app.id) { mutableIntStateOf(0) }
    var reviewText by remember(app.id) { mutableStateOf("") }
    var previewUrl by remember { mutableStateOf<String?>(null) }
    var rejectDialog by remember(app.id) { mutableStateOf(false) }
    var rejectReason by remember(app.id) { mutableStateOf("") }
    // Скачивание обоев / виджета в общую папку телефона (не установка APK).
    var fileBusy by remember(app.id) { mutableStateOf(false) }
    var fileProgress by remember(app.id) { mutableStateOf(0f) }
    var menuOpen by remember(app.id) { mutableStateOf(false) }
    val context = LocalContext.current
    val md3Style = LocalGhastlyUiStyle.current == GhastlyUiStyle.MD3 && !LocalSlopStyle.current
    val glassRoot = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val glassDetail = glassRoot
    val headerShape = RoundedCornerShape(if (md3Style || glassRoot) 22.dp else 24.dp)
    val darkPalette = LocalGhastlyDark.current
    val tonalSeed = remember(app.name, app.cardColor, darkPalette) { ghastlySeedForApp(app) }
    val tonal = remember(tonalSeed, darkPalette) { ghastlyTonalPalette(tonalSeed, darkPalette) }

    val stage = if (state.installingId == app.id) state.installStage else InstallStage.IDLE
    val isDownloading = stage == InstallStage.DOWNLOADING
    val isInstalling = stage == InstallStage.INSTALLING
    val ownApp = state.isAppOwner(app)
    val installed = state.isInstalled(app)
    val updateAvailable = installed && state.hasUpdate(app)
    val actionState = when {
        app.isComingSoon -> AppActionState.COMING_SOON
        app.inDevelopment -> AppActionState.IN_DEVELOPMENT
        isDownloading -> AppActionState.DOWNLOADING
        isInstalling -> AppActionState.INSTALLING
        installed && updateAvailable -> AppActionState.UPDATE
        installed -> AppActionState.INSTALLED
        app.isFileDrop -> AppActionState.FILE_DROP
        else -> AppActionState.INSTALL
    }

    LaunchedEffect(app.id) {
        state.refreshInstalledState(app)
    }

    // Возврат из системного установщика или удаления: перечитываем пакет,
    // чтобы кнопки «Удалить» / «Открыть» обновились сразу.
    val hostActivity = LocalContext.current as? ComponentActivity
    DisposableEffect(app.id, hostActivity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state.refreshInstalledState(app)
            }
        }
        hostActivity?.lifecycle?.addObserver(observer)
        onDispose { hostActivity?.lifecycle?.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (glassRoot) {
                    ghastlyGlassRootColor(darkPalette)
                } else {
                    MaterialTheme.colorScheme.background
                }
            )
            .then(if (glassRoot) Modifier.ghastlyRootSurface() else Modifier)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PinnedBackBubble(onClick = { state.closeDetail() })
                    Spacer(Modifier.weight(1f))
                    if (glassRoot) {
                        val headerActions = buildList {
                            if (state.canEditApp(app)) {
                                add(
                                    GhastlyHeaderBubbleAction(
                                        icon = Icons.Rounded.Edit,
                                        contentDescription = "Редактировать приложение",
                                        onClick = { state.openEditApp(app) }
                                    )
                                )
                            }
                            if (state.canModerate || ownApp) {
                                add(
                                    GhastlyHeaderBubbleAction(
                                        icon = Icons.Rounded.MoreVert,
                                        contentDescription = "Ещё",
                                        onClick = { menuOpen = true }
                                    )
                                )
                            }
                        }
                        Box {
                            if (headerActions.isNotEmpty()) {
                                GhastlyHeaderBubbleGroup(actions = headerActions)
                            }
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false }
                            ) {
                                if (app.apkUrl.isNotBlank()) {
                                    DropdownMenuItem(
                                        text = { Text("Скачать APK в файлы") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        onClick = {
                                            menuOpen = false
                                            state.downloadApkToFiles(app)
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        if (state.canEditApp(app)) {
                            ExpressiveIconBubble(
                                icon = Icons.Rounded.Edit,
                                contentDescription = "Редактировать приложение",
                                onClick = { state.openEditApp(app) }
                            )
                        }
                        // «Три точки»: служебные действия только для модераторов и создателя.
                        if (state.canModerate || ownApp) {
                            Spacer(Modifier.width(6.dp))
                            Box {
                                ExpressiveIconBubble(
                                    icon = Icons.Rounded.MoreVert,
                                    contentDescription = "Ещё",
                                    onClick = { menuOpen = true }
                                )
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false }
                                ) {
                                    if (app.apkUrl.isNotBlank()) {
                                        DropdownMenuItem(
                                            text = { Text("Скачать APK в файлы") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Download,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            onClick = {
                                                menuOpen = false
                                                state.downloadApkToFiles(app)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (app.fromCreator) {
                        Spacer(Modifier.width(6.dp))
                        LabelChip("Официально")
                    }
                }
            }

            // ---------- Шапка ----------
            item {
              ShatterPiece(seed = 11) {
                GhastlyGlassBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    shape = headerShape,
                    glass = glassDetail
                ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(headerShape)
                        .background(
                            if (glassDetail) {
                                Color.Transparent
                            } else if (md3Style) {
                                tonal.background
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        )
                ) {
                    GooglePattern(modifier = Modifier.matchParentSize())
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DownloadIconStage(
                            app = app,
                            stage = stage,
                            progress = state.downloadFraction
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = app.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (app.isGhastlyAuthor) {
                                    Spacer(Modifier.width(6.dp))
                                    VerifiedBadge(size = 18.dp, onClick = { state.showOwnerBadge = true })
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = app.displayDeveloper,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .springClick {
                                            if (app.displayDeveloper.isNotBlank()) {
                                                state.authorTarget = app.displayDeveloper
                                            }
                                        }
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (app.isComingSoon) {
                                    "В разработке (скачивание пока недоступно)"
                                } else {
                                    app.kind.label
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isDownloading || isInstalling) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = PillShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = if (isDownloading) {
                                            "Загрузка • ${(state.downloadFraction * 100).roundToInt()}%"
                                        } else {
                                            "Установка..."
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(
                                            horizontal = 12.dp,
                                            vertical = 5.dp
                                        )
                                    )
                                }
                            } else {
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (app.isComingSoon) {
                                        HeaderChip(
                                            text = "В разработке (скачивание пока недоступно)",
                                            container = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    HeaderChip(
                                        text = "v${app.version}",
                                        container = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (updateAvailable) {
                                        HeaderChip(
                                            text = "Обновление",
                                            container = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    } else if (installed) {
                                        HeaderChip(
                                            text = "Установлено",
                                            container = MaterialTheme.colorScheme.primary.copy(
                                                alpha = 0.12f
                                            ),
                                            contentColor = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }
              }
            }

            // ---------- Модерация ----------
            if (app.pending || app.rejected) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = if (app.pending) Color(0xFFFFF3D6) else Color(0xFFFFE4E1),
                        contentColor = Color(0xFF3A2A00)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                text = if (app.pending) "Ждёт проверки модерации"
                                else "Публикация отклонена",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (app.pending) {
                                    "Приложение появится в каталоге после одобрения модератором."
                                } else {
                                    "Исправьте замечания и сохраните изменения — мы отправим его на повторную проверку."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            if (state.canModerate && app.pending) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Панель модерации",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { state.approveApp(app) },
                            enabled = state.moderationBusyId == null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = CircleShape
                        ) {
                            Text("Одобрить и опубликовать", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { rejectDialog = true },
                            enabled = state.moderationBusyId == null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("Отклонить", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // ---------- Статистика ----------
            item {
                val statsShape = RoundedCornerShape(if (glassDetail) 22.dp else 24.dp)
                GhastlyGlassBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    shape = statsShape,
                    glass = glassDetail
                ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = statsShape,
                    color = if (glassDetail) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatColumn(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = app.ratingLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = StarAmber,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = if (app.reviews.isEmpty()) "нет оценок" else "${app.reviews.size} отзывов",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatDivider()
                        StatColumn(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = app.ageRating.removeSuffix("+"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "возраст",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatDivider()
                        StatColumn(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.displaySize,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = app.displayDownloads,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                }
            }

            // ---------- Что нового ----------
            if (app.whatsNew.isNotBlank()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        WhatsNewBlock(text = app.whatsNew)
                    }
                }
            }

            // ---------- Кнопка ----------
            item {
              ShatterPiece(seed = 12) {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    if (true) {
                        GhastlyAppActionArea(
                            state = state,
                            app = app,
                            mode = actionState,
                            fileBusy = fileBusy,
                            fileProgress = fileProgress,
                            onFileBusy = { fileBusy = it },
                            onFileProgress = { fileProgress = it }
                        )
                    } else AnimatedContent(
                        targetState = actionState,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                        },
                        label = "appActionButtons"
                    ) { mode ->
                        when (mode) {
                            AppActionState.COMING_SOON -> {
                                Button(
                                    onClick = {
                                        state.toast("В разработке (скачивание пока недоступно)")
                                    },
                                    enabled = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        disabledContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                ) {
                                    Text(
                                        text = "В разработке (скачивание пока недоступно)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                            AppActionState.IN_DEVELOPMENT -> {
                                Button(
                                    onClick = { state.toast("Приложение ещё в разработке") },
                                    enabled = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text(
                                        text = "В разработке (скачивание пока недоступно)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                            AppActionState.DOWNLOADING -> {
                                val cancelInteraction = remember { MutableInteractionSource() }
                                OutlinedButton(
                                    onClick = { state.cancelDownload(app) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .pixelSpringMorph(cancelInteraction),
                                    shape = RectangleShape,
                                    interactionSource = cancelInteraction
                                ) {
                                    Text(
                                        text = "Отмена",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            AppActionState.INSTALLING -> {
                                OutlinedButton(
                                    onClick = {},
                                    enabled = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "Установка...",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            AppActionState.INSTALLED, AppActionState.UPDATE -> {
                                val needsUpdate = mode == AppActionState.UPDATE
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val deleteInteraction = remember { MutableInteractionSource() }
                                    OutlinedButton(
                                        onClick = { state.uninstallApp(app) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                            .pixelSpringMorph(deleteInteraction),
                                        shape = RectangleShape,
                                        interactionSource = deleteInteraction
                                    ) {
                                        Text(
                                            text = "Удалить",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    val updateInteraction = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = {
                                            if (needsUpdate) {
                                                state.requestDownload(app)
                                            } else {
                                                state.openInstalledApp(app)
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                            .pixelSpringMorph(updateInteraction),
                                        shape = RectangleShape,
                                        interactionSource = updateInteraction
                                    ) {
                                        Text(
                                            text = if (needsUpdate) "Обновить" else "Открыть",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            AppActionState.FILE_DROP -> {
                                val wallpaper = app.isWallpaper
                                val fileName = fileDropName(app, wallpaper)
                                val fileInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = {
                                        if (fileBusy) return@Button
                                        if (app.apkUrl.isBlank()) {
                                            state.toast("Файл ещё не загружен автором")
                                            return@Button
                                        }
                                        fileBusy = true
                                        fileProgress = 0f
                                        // Загрузка живёт в постоянном scope ApkInstaller:
                                        // уход с экрана не обрывает скачивание.
                                        ApkInstaller.launchDownload(
                                            context = context,
                                            url = app.apkUrl,
                                            fileName = fileName,
                                            appId = app.id,
                                            onProgress = { fileProgress = it },
                                            onSuccess = { file ->
                                                val saved = ApkInstaller.saveToPublic(
                                                    context = context,
                                                    file = file,
                                                    pictures = wallpaper,
                                                    fileName = fileName
                                                )
                                                fileBusy = false
                                                fileProgress = 0f
                                                state.toast(
                                                    when {
                                                        saved == null -> "Не удалось сохранить файл"
                                                        wallpaper -> "Обои в Pictures/GhastlyStore"
                                                        else -> "Файл в Downloads/GhastlyStore"
                                                    }
                                                )
                                            },
                                            onError = { error ->
                                                fileBusy = false
                                                fileProgress = 0f
                                                if (error !is CancellationException) {
                                                    state.toast(error.message ?: "Не удалось скачать файл")
                                                }
                                            }
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .pixelSpringMorph(fileInteraction),
                                    shape = RectangleShape,
                                    interactionSource = fileInteraction
                                ) {
                                    if (fileBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Скачивание ${(fileProgress * 100).toInt()}%",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = app.actionLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            AppActionState.INSTALL -> {
                                val installInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = { state.requestDownload(app) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .pixelSpringMorph(installInteraction),
                                    shape = RectangleShape,
                                    interactionSource = installInteraction,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Установить",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
              }
            }

            // ---------- Скриншоты ----------
            if (app.screenshots.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(app.screenshots) { _, url ->
                            Box(
                                modifier = Modifier
                                    .width(210.dp)
                                    .aspectRatio(9f / 16f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .springClick { previewUrl = url }
                            ) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = "Скриншот",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }

            // ---------- Описание ----------
            item {
              ShatterPiece(seed = 13) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .springClick { descriptionExpanded = !descriptionExpanded },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Описание",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.weight(1f))
                        Icon(
                            imageVector = if (descriptionExpanded) {
                                Icons.Rounded.ExpandMore
                            } else {
                                Icons.Rounded.ChevronRight
                            },
                            contentDescription = "Развернуть описание",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (app.isThirdParty) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFDCE8FF),
                            contentColor = Color(0xFF0B3D91),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                Color(0xFF7FA9F5)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical = 6.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = Color(0xFF3B82F6),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Создано не автором публикации",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = app.description.ifBlank { "Описание пока не добавлено." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (descriptionExpanded) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (app.description.length > 180) {
                        TextButton(
                            onClick = { descriptionExpanded = !descriptionExpanded },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
                        ) {
                            Text(if (descriptionExpanded) "Свернуть" else "Читать далее")
                        }
                    }
                    if (app.tags.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(app.tags) { tag ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(
                                            horizontal = 14.dp,
                                            vertical = 8.dp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
              }
            }

            // ---------- Оцените приложение ----------
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Оцените приложение",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (ownApp) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Text(
                                text = "Вы не можете оценивать собственное приложение",
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (index in 1..5) {
                            RatingStar(
                                index = index,
                                selected = selectedStars >= index,
                                onClick = { selectedStars = index }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when (selectedStars) {
                            0 -> "Нажмите на звезду, чтобы поставить оценку"
                            1 -> "Ужасно"
                            2 -> "Плохо"
                            3 -> "Нормально"
                            4 -> "Хорошо"
                            else -> "Отлично"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (selectedStars > 0) {
                        Spacer(Modifier.height(12.dp))
                        FormField(
                            value = reviewText,
                            onValueChange = { reviewText = it },
                            label = "Ваш отзыв",
                            singleLine = false,
                            minLines = 3
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                state.submitReview(app, selectedStars, reviewText)
                                reviewText = ""
                                selectedStars = 0
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = CircleShape
                        ) {
                            Text("Опубликовать отзыв", fontWeight = FontWeight.Bold)
                        }
                    }
                    }

                    Spacer(Modifier.height(16.dp))
                    if (app.reviews.isEmpty()) {
                        Text(
                            text = "Отзывов пока нет — будьте первым.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        app.reviews.take(20).forEach { review ->
                            ReviewRow(state = state, review = review, app = app)
                        }
                    }
                }
            }
        }

        if (rejectDialog) {
            AlertDialog(
                onDismissRequest = { rejectDialog = false },
                title = { Text("Причина отклонения") },
                text = {
                    Column {
                        Text(
                            text = "Автор получит уведомление с этой причиной.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        FormField(
                            value = rejectReason,
                            onValueChange = { rejectReason = it },
                            label = "Причина",
                            singleLine = false,
                            minLines = 3
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            state.rejectApp(app, rejectReason)
                            rejectDialog = false
                            rejectReason = ""
                        },
                        enabled = rejectReason.isNotBlank()
                    ) {
                        Text("Отклонить")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { rejectDialog = false }) {
                        Text("Отмена")
                    }
                }
            )
        }

        previewUrl?.let { url ->
            Dialog(
                onDismissRequest = { previewUrl = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .springClick { previewUrl = null },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = url,
                        contentDescription = "Скриншот",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {    Column(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        content()
    }
}

@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(34.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    )
}

/** Звезда с пружинной анимацией при выборе. */
@Composable
private fun RatingStar(index: Int, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.16f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ratingStar$index"
    )
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(
            imageVector = if (selected) Icons.Rounded.Star else Icons.Outlined.StarOutline,
            contentDescription = "$index звёзд",
            tint = if (selected) StarAmber else MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )
    }
}

@Composable
private fun ReviewRow(state: StoreState, review: Review, app: StoreApp) {
    val author = state.profileForName(review.author)
    val mineReview = review.author.equals(state.profile?.username, ignoreCase = true)
    val canDelete = state.canModerate || mineReview
    var menuOpen by remember { mutableStateOf(false) }
    var warnOpen by remember { mutableStateOf(false) }
    var warnText by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            UserAvatar(
                avatarUrl = author?.avatarUrl ?: "",
                name = review.author,
                size = 36.dp,
                shape = author?.shape ?: AvatarShapeKind.COOKIE,
                spin = author?.rotateAvatarShape == true,
                avatarFrame = author?.avatarFrame ?: "",
                avatarAccessory = author?.avatarAccessory ?: "",
                onClick = { state.openUserProfile(review.author) }
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = review.author,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .springClick { state.openUserProfile(review.author) }
                )
                // Галочка !Ghastly и бейджи — строго сразу после ника.
                if (isOwnerName(review.author)) {
                    Spacer(Modifier.width(6.dp))
                    VerifiedBadge(size = 13.dp, onClick = { state.showOwnerBadge = true })
                }
                val badges = author?.visibleBadges ?: emptyList()
                if (badges.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    BadgesRow(
                        badges = badges,
                        size = 13.dp,
                        max = 2,
                        onBadgeClick = { state.openBadge(it) }
                    )
                }
                // Растяжка — после бейджей: они никогда не улетают вправо.
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = review.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (canDelete || (state.canModerate && !mineReview)) {
                    Box {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Действия с отзывом",
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            if (canDelete) {
                                DropdownMenuItem(
                                    text = { Text("Удалить отзыв") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        state.deleteReview(app, review)
                                    }
                                )
                            }
                            if (state.canModerate && !mineReview) {
                                DropdownMenuItem(
                                    text = { Text("Предупредить автора") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        warnOpen = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Stars(rating = review.stars.toFloat(), starSize = 13.dp)
            if (review.text.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = review.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LikeButton(
                    liked = review.liked,
                    count = review.likes,
                    onClick = { state.toggleLikeReview(review) },
                    compact = true
                )
                // Компактная зелёная плашка — справа от сердечка и счётчика.
                if (review.likedByAuthor) {
                    AuthorLikedBadge()
                }
            }
        }
        }
    }

    if (warnOpen) {
        AlertDialog(
            onDismissRequest = { warnOpen = false },
            title = { Text("Предупреждение автору") },
            text = {
                Column {
                    Text(
                        text = "Пользователь ${review.author} получит уведомление.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(10.dp))
                    FormField(
                        value = warnText,
                        onValueChange = { warnText = it },
                        label = "Текст предупреждения",
                        singleLine = false,
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.warnAuthor(author?.id ?: "", review.author, warnText)
                        warnOpen = false
                        warnText = ""
                    },
                    enabled = warnText.isNotBlank()
                ) {
                    Text("Отправить")
                }
            },
            dismissButton = {
                TextButton(onClick = { warnOpen = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

// -------------------------------------------------- анимация скачивания

/** Маленький тональный чип в шапке: версия, «Установлено», «Обновление». */
@Composable
private fun HeaderChip(text: String, container: Color, contentColor: Color) {
    Surface(shape = PillShape, color = container, contentColor = contentColor) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

/**
 * Иконка приложения с анимацией загрузки 1-в-1 как в Google Play
 * (Material 3 Expressive):
 *  - в покое и после отмены/установки ровно 72.dp (scale = 1f, spring);
 *  - при скачивании иконка уменьшается до 0.68f, а вокруг неё рисуются
 *    две дуги с зазором 10°: живая волнистая (загруженное) и ровная
 *    surfaceVariant (оставшееся), которая тает по мере загрузки;
 *  - при установке волна гаснет, остаётся ровное вращающееся кольцо.
 */
@Composable
private fun DownloadIconStage(
    app: StoreApp,
    stage: InstallStage,
    progress: Float
) {
    val c = MaterialTheme.colorScheme
    val isDownloading = stage == InstallStage.DOWNLOADING
    val isInstalling = stage == InstallStage.INSTALLING

    val scale by animateFloatAsState(
        targetValue = if (stage == InstallStage.IDLE) 1f else 0.68f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 350f),
        label = "appIconDownloadScale"
    )
    // Сглаженный прогресс: дуга не дёргается на скачках сетевых колбэков.
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180),
        label = "downloadAnimatedProgress"
    )
    // Волна плавно гаснет, когда загрузка сменяется установкой.
    val waveAmount by animateFloatAsState(
        targetValue = if (isDownloading) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "downloadWaveAmount"
    )
    val ringAlpha by animateFloatAsState(
        targetValue = if (isInstalling) 1f else 0f,
        animationSpec = tween(durationMillis = 380),
        label = "installRingAlpha"
    )
    val ringVisibility by animateFloatAsState(
        targetValue = if (stage == InstallStage.IDLE) 0f else 1f,
        animationSpec = tween(durationMillis = 240),
        label = "installRingVisibility"
    )

    val transition = rememberInfiniteTransition(label = "downloadRingAnim")
    // Фаза волны бежит по дуге.
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "downloadWavePhase"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "installRingRotation"
    )

    Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
        if (ringVisibility > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 3.5.dp.toPx()
                val maxAmplitude = 4.dp.toPx()
                val inset = stroke / 2f + maxAmplitude
                val arcSize = Size(
                    width = size.width - inset * 2f,
                    height = size.height - inset * 2f
                )
                val topLeft = Offset(inset, inset)
                val gapAngle = 10f
                val sweep = 360f * animatedProgress

                // Оставшаяся незагруженная дуга: ровная, с зазором на стыках.
                val remainingStart = sweep + gapAngle
                val remainingSweep = (360f - gapAngle - remainingStart).coerceAtLeast(0f)
                if (remainingSweep > 0.5f && waveAmount > 0.01f) {
                    drawArc(
                        color = c.surfaceVariant.copy(alpha = ringVisibility * waveAmount),
                        startAngle = remainingStart - 90f,
                        sweepAngle = remainingSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }

                // Живая волнистая дуга загруженного.
                if (waveAmount > 0.01f && animatedProgress > 0.001f) {
                    drawWavyArc(
                        progress = animatedProgress,
                        color = c.primary.copy(alpha = ringVisibility * waveAmount),
                        topLeft = topLeft,
                        arcSize = arcSize,
                        stroke = stroke,
                        amplitude = maxAmplitude * waveAmount,
                        phase = wavePhase
                    )
                }

                // Установка: ровное вращающееся кольцо вместо волны.
                if (ringAlpha > 0.01f) {
                    drawArc(
                        color = c.primary.copy(alpha = ringAlpha),
                        startAngle = rotation - 90f,
                        sweepAngle = 96f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(20.dp))
        ) {
            StoreAppIcon(app = app, size = 72.dp)
        }
    }
}

/**
 * Волнистая дуга прогресса Material 3 Expressive: идёт от -90° (верх),
 * синусоида бежит по фазе, а амплитуда плавно затухает к 0 у обоих
 * концов дуги (<3% и >97%), чтобы стыки с ровной дугой были идеальными.
 */
private fun DrawScope.drawWavyArc(
    progress: Float,
    color: Color,
    topLeft: Offset,
    arcSize: Size,
    stroke: Float,
    amplitude: Float,
    phase: Float
) {
    val clamped = progress.coerceIn(0f, 1f)
    if (clamped <= 0f) return
    val sweep = 360f * clamped
    val radius = arcSize.minDimension / 2f
    val center = Offset(topLeft.x + arcSize.width / 2f, topLeft.y + arcSize.height / 2f)
    // Постоянная длина волны в пикселях: частота не зависит от процента
    // загрузки, поэтому на 1% нет сжатой гармошки — волна равномерно
    // удлиняется по кругу до 100%.
    val wavelength = 16.dp.toPx().coerceAtLeast(1f)
    val arcLength = radius * Math.toRadians(sweep.toDouble()).toFloat()
    val edgeFade = minOf(arcLength * 0.35f, 3.dp.toPx()).coerceAtLeast(0.001f)
    val steps = 240
    val path = Path()
    for (index in 0..steps) {
        val t = index / steps.toFloat()
        val radians = Math.toRadians((-90f + sweep * t).toDouble())
        val distance = arcLength * t
        // Плавное затухание амплитуды только у самых концов дуги.
        val env = minOf(
            distance / edgeFade,
            (arcLength - distance) / edgeFade
        ).coerceIn(0f, 1f)
        val taper = env * env * (3f - 2f * env)
        val wave = sin(distance / wavelength * (PI * 2).toFloat() + phase) * amplitude * taper
        val r = radius + wave
        val x = center.x + (r * cos(radians)).toFloat()
        val y = center.y + (r * sin(radians)).toFloat()
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path = path, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round))
}

/** Лёгкий геометрический узор Google для шапок и пустых экранов. */
@Composable
fun GooglePattern(
    modifier: Modifier = Modifier,
    alpha: Float = 0.06f
) {
    val color = MaterialTheme.colorScheme.primary.copy(alpha = alpha)
    Canvas(modifier = modifier) {
        drawCircle(
            color = color,
            radius = size.minDimension * 0.62f,
            center = Offset(size.width * 0.92f, -size.height * 0.12f)
        )
        drawCircle(
            color = color,
            radius = size.minDimension * 0.34f,
            center = Offset(size.width * 0.04f, size.height * 1.08f)
        )
        val triangle = Path().apply {
            moveTo(size.width * 0.28f, size.height)
            lineTo(size.width * 0.50f, 0f)
            lineTo(size.width * 0.72f, size.height)
            close()
        }
        drawPath(triangle, color)
        val step = 26.dp.toPx()
        val dot = 1.3.dp.toPx()
        var x = step / 2f
        while (x < size.width) {
            var y = step / 2f
            while (y < size.height) {
                drawCircle(color = color, radius = dot, center = Offset(x, y))
                y += step
            }
            x += step
        }
    }
}

/**
 * Имя файла при скачивании обоев и виджетов: обои сохраняют своё расширение
 * (jpg/png/webp), виджеты всегда получают `.kwgt`.
 */
internal fun fileDropName(app: StoreApp, wallpaper: Boolean): String {
    val raw = app.apkUrl.substringBefore('?').substringAfterLast('/')
    val ext = raw.substringAfterLast('.', "").lowercase(Locale.US)
    val safe = app.name.trim()
        .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
        .trim('_')
        .take(40)
        .ifBlank { "ghastly" }
    return if (wallpaper) {
        if (ext in listOf("jpg", "jpeg", "png", "webp")) "$safe.$ext" else "$safe.jpg"
    } else {
        "$safe.kwgt"
    }
}
