package com.ghastlystore.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(state: StoreState, contentPadding: PaddingValues) {
    val profile = state.profile
    val shape = profile?.shape ?: AvatarShapeKind.COOKIE
    // При «Сломать интерфейс» подложка перестаёт обрезать содержимое:
    // аватарка падает поверх экрана, а не исчезает внутри баннера.
    val shatter = LocalShatter.current

    // После выбора фото открывается квадратный кроппер как в Telegram:
    // можно двигать и масштабировать снимок, а «Готово» отдаёт Bitmap 512×512.
    var cropUri by remember { mutableStateOf<Uri?>(null) }
    val pickAvatar = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) {
            state.toast("Фото не выбрано")
        } else {
            cropUri = uri
        }
    }

    val myUsername = profile?.username?.trim().orEmpty()
    val ownerAccount = profile?.isOwner == true
    // Показываем абсолютно все свои публикации, даже если фильтр в облаке
    // не сработал из-за author_id/author_name или смены региона.
    val allMyApps = (state.myApps + state.apps)
        .distinctBy { it.id }
        .filter { app ->
            app.developerId.equals(state.userId, ignoreCase = true) ||
                app.authorId.equals(state.userId, ignoreCase = true) ||
                (myUsername.isNotBlank() && app.developerName.equals(myUsername, ignoreCase = true)) ||
                (ownerAccount && (
                    app.official ||
                        app.isCreatorApp ||
                        app.developerId.equals(OFFICIAL_DEVELOPER_ID, ignoreCase = true) ||
                        isOwnerName(app.developerName)
                    ))
        }
    val allMyReposts = state.myReposts
        .distinctBy { it.key }

    LaunchedEffect(state.profileTab) {
        if (state.supabase.isConfigured) state.loadMyProfile()
        // Вкладка «Подарки» подтягивает свежие подарки из user_gifts.
        if (state.profileTab == ProfileTab.GIFTS) state.loadMyGifts()
        // Вкладка «Репосты» всегда перечитывает список: оптимистичные
        // локальные репосты и серверные не должны теряться.
        if (state.profileTab == ProfileTab.REPOSTS) state.refreshMyReposts()
    }

    val listState = rememberLazyListState()
    // При переключении нижней вкладки и возврате в «Профиль» — наверх к шапке.
    LaunchedEffect(state.tabScrollReset) {
        listState.scrollToItem(0)
    }
    // Одна вязкая пружина на шапку и каплю: движение остаётся синхронным.
    // Возвращаем State, а не Float: значение читается в draw/layer-фазе,
    // поэтому скролл не перекомпоновывает весь экран на каждом кадре.
    val smoothProgress = rememberProfileSmoothProgressState(listState, scrollSpan = 100.dp)
    // Непрерывные часы аватарки и обводки живут на верхнем уровне экрана,
    // вне LazyColumn и скролл-контейнера: фаза никогда не сбрасывается.
    val avatarAnimation = rememberInfiniteTransition(label = "profileAvatarAnimation")
    val avatarAngle = avatarAnimation.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing)
        ),
        label = "profileAvatarAngle"
    )
    val outlinePhase = avatarAnimation.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8400, easing = LinearEasing)
        ),
        label = "profileOutlinePhase"
    )
    val avatarRotation: () -> Float = {
        if (profile?.rotateAvatarShape == true) avatarAngle.value else 0f
    }
    val outlinePhaseProvider: () -> Float = { outlinePhase.value }

    Box(modifier = Modifier.fillMaxSize().ghastlyRootSurface()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .clipToBounds()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = 120.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ProfileHeaderWithMetaball(
                        profile = profile,
                        progressState = smoothProgress,
                        avatarSize = 128.dp,
                        online = profile?.isOnline() == true,
                        scrollSpan = 100.dp,
                        shatterActive = shatter.active,
                        avatarUploading = state.avatarUploading,
                        avatarProgress = state.avatarProgress,
                        avatarRotation = avatarRotation,
                        nyPhaseProvider = outlinePhaseProvider,
                        background = {
                            if (state.nyBackground != NyBackground.NONE) {
                                NewYearBackgroundArt(
                                    background = state.nyBackground,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                        }
                    ) {
                        // Все бейджи профиля — аккуратным блоком НАД ником.
                        val allBadges = profile?.let { p ->
                            BadgeKind.values().filter { p.badges.contains(it) }
                        } ?: emptyList()
                        if (allBadges.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                allBadges.forEach { kind ->
                                    BadgeChip(
                                        kind = kind,
                                        size = 24.dp,
                                        onClick = { state.openBadge(kind) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = profile?.displayName ?: "Без имени",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            if (profile?.isOwner == true) {
                                Spacer(Modifier.width(5.dp))
                                VerifiedBadge(
                                    size = 20.dp,
                                    onClick = { state.showOwnerBadge = true }
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProfileActionRow(
                            state = state,
                            onPickAvatar = { if (!state.avatarUploading) pickAvatar.launch("image/*") }
                        )
                        ExpressiveWavyDivider(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp),
                            intensity = 0.42f
                        )
                        ProfileInfoCards(
                            profile = profile,
                            onEditUsername = {
                                state.profileSettingsSection = SettingsSection.PROFILE
                                state.profileSettingsOpen = true
                            }
                        )
                    }
                }

                item {
                    ProfileTabs(
                        current = state.profileTab,
                        onSelect = { state.profileTab = it }
                    )
                }

                when (state.profileTab) {
                    ProfileTab.GIFTS -> {
                        item {
                            MyGiftsGrid(state = state)
                        }
                    }

                    ProfileTab.POSTS -> {
                        item {
                            Button(
                                onClick = { state.openPostComposer() },
                                enabled = !state.postSaving,
                                modifier = Modifier.fillMaxWidth(),
                                shape = SmallShape,
                                contentPadding = PaddingValues(vertical = 13.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Добавить пост", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (state.myPosts.isEmpty()) {
                            item {
                                EmptyHint(
                                    icon = Icons.Rounded.Article,
                                    title = "Постов пока нет",
                                    subtitle = "Нажмите «Добавить пост», чтобы поделиться текстом, фото или видео"
                                )
                            }
                        } else {
                            items(state.myPosts, key = { it.id }) { post ->
                                ShatterPiece(seed = post.id.hashCode()) {
                                    PostCard(
                                        state = state,
                                        post = post,
                                        showAuthor = false
                                    )
                                }
                            }
                        }
                    }

                    ProfileTab.REPOSTS -> {
                        val reposts = allMyReposts
                        if (reposts.isEmpty()) {
                            item {
                                EmptyHint(
                                    icon = Icons.Rounded.Repeat,
                                    title = "Репостов нет",
                                    subtitle = "Репостните пост или отзыв — он появится здесь с вашей подписью"
                                )
                            }
                        } else {
                            items(reposts, key = { it.key }) { repost ->
                                RepostTile(
                                    state = state,
                                    repost = repost,
                                    reposterName = profile?.displayName ?: "Вы",
                                    reposterAvatar = profile?.avatarUrl ?: "",
                                    reposterShape = profile?.shape ?: AvatarShapeKind.COOKIE,
                                    reposterFrame = profile?.avatarFrame ?: "",
                                    reposterAccessory = profile?.avatarAccessory ?: "",
                                    onClick = {
                                        state.repostTarget = RepostTarget(
                                            kind = repost.kind,
                                            targetId = repost.targetId,
                                            note = repost.note,
                                            review = repost.review,
                                            post = repost.post,
                                            appName = repost.appName
                                        )
                                    }
                                )
                            }
                        }
                    }

                    ProfileTab.APPS -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Мои публикации",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.weight(1f))
                                if (state.canPublishApps) {
                                    OutlinedButton(
                                        onClick = { state.showPublishApp = true },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Новое")
                                    }
                                }
                            }
                        }

                        if (allMyApps.isEmpty()) {
                            item {
                                EmptyHint(
                                    icon = Icons.Rounded.Extension,
                                    title = "Публикаций нет",
                                    subtitle = if (state.canPublishApps) {
                                        "Опубликуйте приложение или игру — они появятся здесь и в каталоге"
                                    } else {
                                        "Здесь появятся приложения и игры, которые вы опубликуете"
                                    }
                                )
                            }
                        } else {
                            items(allMyApps, key = { it.id }) { app ->
                                Column {
                                    StoreRow(state = state, app = app)
                                    Text(
                                        text = "${app.kind.label} · ${if (app.inDevelopment) "в разработке" else "в каталоге"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 76.dp, bottom = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

            }

            // Та же чёрная двойная капля, что и в чужом профиле.
            ProfileDropletOverlay(
                progressState = smoothProgress,
                profile = profile,
                shape = shape,
                avatarSize = 128.dp,
                listTopPadding = 6.dp,
                scrollSpan = 100.dp,
                online = profile?.isOnline() == true,
                avatarRotation = avatarRotation,
                nyPhaseProvider = outlinePhaseProvider
            )
        }

        if (state.profileSettingsOpen) {
            ProfileSettingsSheet(
                state = state,
                onPickAvatar = { if (!state.avatarUploading) pickAvatar.launch("image/*") },
                avatarRotation = avatarRotation,
                nyPhaseProvider = outlinePhaseProvider
            )
        }

        // Квадратный кроппер поверх экрана: выбранное место и масштаб сразу
        // превращаются в аватарку 512×512, локальное превью — мгновенно.
        cropUri?.let { uri ->
            AvatarCropperDialog(
                uri = uri,
                onCancel = { cropUri = null },
                onConfirm = { bitmap ->
                    cropUri = null
                    state.uploadAvatarBitmap(bitmap)
                }
            )
        }
    }
}

// --------------------------------------------------- кнопки-пузырьки и карточки

/** Ряд круглых кнопок-пузырьков как в Telegram/iOS. */
@Composable
private fun ProfileActionRow(state: StoreState, onPickAvatar: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProfileActionBubble(
            icon = Icons.Rounded.Settings,
            label = "Настройки профиля",
            container = c.primaryContainer,
            content = c.onPrimaryContainer,
            badge = state.hasNewBadges,
            modifier = Modifier.weight(1f),
            onClick = {
                state.profileSettingsSection = SettingsSection.PROFILE
                state.profileSettingsOpen = true
            }
        )
        ProfileActionBubble(
            icon = Icons.Rounded.Add,
            label = "Публикация",
            container = c.secondaryContainer,
            content = c.onSecondaryContainer,
            modifier = Modifier.weight(1f),
            onClick = {
                if (state.canPublishApps) {
                    state.showPublishApp = true
                } else {
                    state.toast("Публикация пока недоступна для этого аккаунта")
                }
            }
        )
        ProfileActionBubble(
            icon = Icons.Rounded.CameraAlt,
            label = "Аватарка",
            container = c.tertiaryContainer,
            content = c.onTertiaryContainer,
            modifier = Modifier.weight(1f),
            onClick = onPickAvatar
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ProfileActionBubble(
    icon: ImageVector,
    label: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    badge: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                modifier = Modifier
                    .size(58.dp)
                    .pixelSpringMorph(interaction, isCircle = true)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick
                    ),
                shape = RectangleShape,
                color = container,
                contentColor = content
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            if (badge) {
                NewBadgeDot(
                    modifier = Modifier
                        .offset(x = (-2).dp, y = 2.dp)
                        .clip(CircleShape)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Тональные карточки: отдельный @username, био и статус онлайна. */
@Composable
private fun ProfileInfoCards(profile: Profile?, onEditUsername: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val online = profile?.isOnline() == true
    val handle = profile?.atUsername?.trim().orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileInfoCard(
            icon = Icons.Rounded.Person,
            caption = "@username",
            value = if (handle.isNotBlank()) "@$handle" else "Указать @username",
            container = c.primaryContainer,
            content = c.onPrimaryContainer,
            valueColor = if (handle.isNotBlank()) c.onSurface else c.primary,
            onClick = onEditUsername
        )
        ExpressiveWavyDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            color = c.primary,
            height = 10.dp,
            amplitude = 2.dp,
            wavelength = 36.dp,
            strokeWidth = 1.3.dp,
            intensity = 0.28f
        )
        ProfileInfoCard(
            icon = Icons.Rounded.Article,
            caption = "О себе",
            value = if (!profile?.bio.isNullOrBlank()) {
                profile?.bio ?: ""
            } else {
                "Расскажите о себе в настройках профиля"
            },
            container = c.secondaryContainer,
            content = c.onSecondaryContainer
        )
        ExpressiveWavyDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            color = c.tertiary,
            height = 10.dp,
            amplitude = 2.dp,
            wavelength = 36.dp,
            strokeWidth = 1.3.dp,
            intensity = 0.28f
        )
        ProfileInfoCard(
            icon = Icons.Rounded.Forum,
            caption = "Статус",
            value = profile?.presenceText() ?: "был(а) давно",
            valueColor = if (online) Color(0xFF22C55E) else c.onSurface,
            container = c.tertiaryContainer,
            content = c.onTertiaryContainer
        )
    }
}

@Composable
private fun ProfileInfoCard(
    icon: ImageVector,
    caption: String,
    value: String,
    container: Color,
    content: Color,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null
) {
    val c = MaterialTheme.colorScheme
    val containerColor = container
    val contentColor = content
    val valueTint = valueColor
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val dark = LocalGhastlyDark.current
    val surfaceLow = if (glass) ghastlyGlassCardColor(dark) else c.surfaceContainerLow
    val shape = RoundedCornerShape(if (glass) 22.dp else 24.dp)
    Surface(
        shape = shape,
        color = surfaceLow,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (glass) Modifier.ghastlyTopGlint(shape, dark) else Modifier)
            .then(if (onClick != null) Modifier.pressableMaterial(onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.78f)
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = valueTint,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
    }
}

/**
 * Сетка из 3 колонок с полученными подарками пользователя (как в Telegram):
 * в левом верхнем углу каждой карточки — мини-аватарка отправителя.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyGiftsGrid(state: StoreState) {
    val c = MaterialTheme.colorScheme
    val gifts = state.giftsFor(state.userId)
    var viewedGift by remember { mutableStateOf<UserGift?>(null) }
    Column {
        if (gifts.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = c.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(c.tertiaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Redeem,
                            contentDescription = null,
                            tint = c.onTertiaryContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Подарков пока нет",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Купите подарок в ларьке или попросите друзей — он появится здесь",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                gifts.chunked(3).forEach { rowGifts ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowGifts.forEach { gift ->
                            ReceivedGiftCard(
                                gift = gift,
                                modifier = Modifier.weight(1f),
                                onClick = { viewedGift = gift }
                            )
                        }
                        repeat(3 - rowGifts.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    val picked = viewedGift
    if (picked != null) {
        GiftCollectionSheet(
            state = state,
            gift = picked,
            onDismiss = { viewedGift = null }
        )
    }
}

@Composable
fun ReceivedGiftCard(
    gift: UserGift,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val c = MaterialTheme.colorScheme
    val item = gift.catalogItem
    val exclusive = item?.isExclusive == true
    val hasBackdrop = !item?.backdropColorHex.isNullOrBlank()
    val base = giftBackdropColor(item?.backdropColorHex, c.surfaceContainerHigh)
    val onBackdrop = if (exclusive || hasBackdrop) Color.White else c.onSurface
    val onBackdropSoft = if (exclusive || hasBackdrop) {
        Color.White.copy(alpha = 0.82f)
    } else {
        c.onSurfaceVariant
    }
    val clickModifier = if (onClick != null) {
        Modifier.springClick(onClick)
    } else {
        Modifier
    }
    Surface(
        modifier = modifier.then(clickModifier),
        shape = RoundedCornerShape(if (exclusive) 24.dp else 20.dp),
        color = Color.Transparent,
        border = giftCardBorder(
            item = item,
            selected = false,
            fallback = c.surfaceContainerHigh
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(giftCardBrush(item = item, fallback = c.surfaceContainerHigh))
        ) {
            if (exclusive) {
                GiftExclusivePatterns(
                    item = item,
                    modifier = Modifier.matchParentSize()
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(if (exclusive) 86.dp else 78.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GiftArtworkAura(
                            color = base,
                            exclusive = exclusive,
                            size = if (exclusive) 86.dp else 78.dp
                        )
                        GiftArtwork(
                            art = item?.art ?: GiftArt.CRYSTAL_HEART,
                            size = if (exclusive) 72.dp else 68.dp,
                            imageUrl = item?.imageUrl.orEmpty(),
                            drawableResName = item?.drawableResName
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(
                                if (exclusive || hasBackdrop) Color.Black.copy(alpha = 0.28f)
                                else c.surfaceContainerHigh
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        UserAvatar(
                            avatarUrl = gift.sender_avatar,
                            name = gift.sender_name.ifBlank { "Аноним" },
                            size = 22.dp,
                            shape = AvatarShapeKind.CIRCLE
                        )
                    }
                    if (exclusive) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                        ) {
                            ExclusiveGiftCapsule(compact = true)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item?.name ?: "Подарок",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = onBackdrop,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (gift.message.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = gift.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = onBackdropSoft,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Остаток 48-часового окна продажи в формате ЧЧ:ММ. */
private fun formatGiftSellRemaining(remainingMs: Long): String {
    val totalSeconds = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    return String.format(Locale.US, "%02d:%02d", hours, minutes)
}

/** Дата и время получения подарка в читаемом виде. */
private fun formatGiftDate(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank()) return "—"
    val instant = runCatching {
        java.time.OffsetDateTime.parse(clean).toInstant()
    }.recoverCatching {
        java.time.Instant.parse(clean)
    }.recoverCatching {
        java.time.LocalDateTime.parse(clean).toInstant(java.time.ZoneOffset.UTC)
    }.getOrNull() ?: return clean
    return try {
        val formatter = java.time.format.DateTimeFormatter.ofPattern(
            "d MMMM yyyy, HH:mm",
            Locale("ru")
        )
        instant.atZone(java.time.ZoneId.systemDefault()).format(formatter)
    } catch (e: Exception) {
        clean
    }
}

/**
 * Шторка просмотра подарка в стиле Telegram: крупная картинка на фирменном
 * фоне с радиальным свечением, таблица «От / Дата / Стоимость», обмен в
 * течение 48 часов и синяя кнопка OK.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiftCollectionSheet(
    state: StoreState,
    gift: UserGift,
    onDismiss: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val item = gift.catalogItem
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nowMs by remember(gift.id) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(gift.id) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val remainingMs = state.giftSellRemainingMs(gift, nowMs)
    val isMine = gift.receiver_id == state.userId
    val canSell = isMine && remainingMs > 0L && item != null
    val sellPrice = item?.let { state.giftSellPrice(it) } ?: 0
    val giftCost = item?.priceTokens ?: 0
    val exclusive = item?.isExclusive == true
    val hasBackdrop = exclusive || !item?.backdropColorHex.isNullOrBlank()
    val base = giftBackdropColor(item?.backdropColorHex, c.surfaceContainerHigh)
    val backdrop = giftCardBrush(item = item, fallback = c.surfaceContainerHigh)
    val onBackdrop = if (hasBackdrop) Color.White else c.onSurface
    val onBackdropSoft = if (hasBackdrop) Color.White.copy(alpha = 0.82f) else c.onSurfaceVariant
    val senderProfile = state.profilesById[gift.sender_id]
    val senderName = gift.sender_name.ifBlank {
        senderProfile?.username?.ifBlank { "Аноним" } ?: "Аноним"
    }
    val senderHandle = when {
        senderProfile != null && senderProfile.username.isNotBlank() -> "@${senderProfile.username}"
        gift.sender_name.isNotBlank() -> "@${gift.sender_name.trim()}"
        else -> ""
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ghastlySheetContainerColor(
            lerp(
                c.surfaceContainerLow,
                base,
                if (exclusive) 0.24f else 0.08f
            )
        ),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { PixelSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (glass) Modifier.ghastlyRootSurface() else Modifier)
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(if (exclusive) 208.dp else 196.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(backdrop)
                    .border(
                        border = giftCardBorder(
                            item = item,
                            selected = true,
                            fallback = c.surfaceContainerHigh
                        ),
                        shape = RoundedCornerShape(30.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (exclusive) {
                    GiftExclusivePatterns(
                        item = item,
                        modifier = Modifier.matchParentSize()
                    )
                }
                GiftArtworkAura(
                    color = base,
                    exclusive = exclusive,
                    size = if (exclusive) 174.dp else 148.dp
                )
                GiftArtwork(
                    art = item?.art ?: GiftArt.CRYSTAL_HEART,
                    size = if (exclusive) 132.dp else 122.dp,
                    imageUrl = item?.imageUrl.orEmpty(),
                    drawableResName = item?.drawableResName
                )
                if (exclusive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        ExclusiveGiftCapsule(compact = true)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Подарок",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = onBackdropSoft
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = item?.name ?: "Подарок",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                color = onBackdrop
            )
            if (!item?.description.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item?.description.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = onBackdropSoft,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(14.dp))

            // Таблица-карточка: От / Дата / Стоимость.
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = c.surfaceContainerHigh,
                border = BorderStroke(1.dp, c.outlineVariant.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "От",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.onSurfaceVariant,
                            modifier = Modifier.width(56.dp)
                        )
                        UserAvatar(
                            avatarUrl = gift.sender_avatar,
                            name = senderName,
                            size = 34.dp,
                            shape = AvatarShapeKind.CIRCLE
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onDismiss()
                                    state.openUserProfile(senderName, gift.sender_id)
                                }
                        ) {
                            Text(
                                text = senderName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (senderHandle.isNotBlank()) {
                                Text(
                                    text = senderHandle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            modifier = Modifier.clickable {
                                val target = senderProfile ?: Profile(
                                    id = gift.sender_id,
                                    username = senderName,
                                    bio = "",
                                    avatarUrl = gift.sender_avatar
                                )
                                onDismiss()
                                state.openGiftShop(target)
                            },
                            shape = PillShape,
                            color = c.primary,
                            contentColor = c.onPrimary
                        ) {
                            Text(
                                text = "отправить подарок",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .height(1.dp)
                            .background(c.outlineVariant.copy(alpha = 0.25f))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Дата",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.onSurfaceVariant,
                            modifier = Modifier.width(76.dp)
                        )
                        Text(
                            text = formatGiftDate(gift.created_at),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .height(1.dp)
                            .background(c.outlineVariant.copy(alpha = 0.25f))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Стоимость",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.onSurfaceVariant,
                            modifier = Modifier.width(76.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = Color(0xFFFFB300),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$giftCost Токенов",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = c.onSurface
                        )
                    }
                }
            }

            if (isMine) {
                Spacer(Modifier.height(14.dp))
                if (canSell) {
                    Text(
                        text = "Осталось на раздумья: ${formatGiftSellRemaining(remainingMs)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = c.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (state.sellGift(gift)) onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Text(
                            text = "Обменять на $sellPrice Токенов",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = c.secondaryContainer,
                        contentColor = c.onSecondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "В коллекции навсегда",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text(
                    text = "OK",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun rememberProfileSmoothProgress(
    listState: LazyListState,
    scrollSpan: Dp = 100.dp
): Float {
    val density = LocalDensity.current
    val spanPx = with(density) { scrollSpan.toPx() }.coerceAtLeast(1f)
    val rawProgress by remember(listState, spanPx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / spanPx).coerceIn(0f, 1f)
            }
        }
    }
    val smoothProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 320f),
        label = "profileSmoothProgress"
    )
    return smoothProgress
}

/** State-версия прогресса для чтения в draw/layer-фазе без рекомпозиции. */
@Composable
private fun rememberProfileSmoothProgressState(
    listState: LazyListState,
    scrollSpan: Dp = 100.dp
): State<Float> {
    val density = LocalDensity.current
    val spanPx = with(density) { scrollSpan.toPx() }.coerceAtLeast(1f)
    val rawProgress = remember(listState, spanPx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / spanPx).coerceIn(0f, 1f)
            }
        }
    }
    return animateFloatAsState(
        targetValue = rawProgress.value,
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 320f),
        label = "profileSmoothProgress"
    )
}

/**
 * Единая чистая шапка профиля: подложка с параллаксом, аватарка и
 * растворяющийся блок бейджей/ника. Используется и в своём, и в чужом профиле.
 */
@Composable
fun ProfileHeaderWithMetaball(
    profile: Profile?,
    progress: Float = 0f,
    progressState: State<Float>? = null,
    avatarSize: Dp = 128.dp,
    online: Boolean = true,
    scrollSpan: Dp = 100.dp,
    shatterActive: Boolean = false,
    avatarUploading: Boolean = false,
    avatarProgress: Int = 0,
    avatarRotation: (() -> Float)? = null,
    nyPhaseProvider: (() -> Float)? = null,
    background: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val density = LocalDensity.current
    val scrollSpanPx = with(density) { scrollSpan.toPx() }
    val progressProvider = remember(progressState, progress) {
        val provider: () -> Float = if (progressState != null) {
            { progressState.value }
        } else {
            { progress }
        }
        provider
    }
    val baseCorner = if (LocalSlopStyle.current) 0.dp else 28.dp
    BannerBox(
        style = profile?.banner ?: BannerStyle.PLAIN,
        bannerColor = profile?.bannerColor ?: 0L,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val currentProgress = progressProvider()
                val currentCollapse = currentProgress.coerceIn(0f, 1f)
                translationY = currentProgress * scrollSpanPx * 0.45f
                transformOrigin = TransformOrigin(0.5f, 0f)
                val zoom = 1f + currentProgress * 0.08f
                scaleX = zoom
                // Плавно уменьшаем высоту подложки, не обрывая её скачком.
                scaleY = zoom * (1f - currentCollapse * 0.72f)
                alpha = (1f - currentCollapse * 1.45f).coerceIn(0f, 1f)
                // Скругляем нижние углы по мере того, как подложка уходит.
                shape = RoundedCornerShape(
                    topStart = baseCorner,
                    topEnd = baseCorner,
                    bottomStart = baseCorner * (1f - currentCollapse).coerceIn(0f, 1f),
                    bottomEnd = baseCorner * (1f - currentCollapse).coerceIn(0f, 1f)
                )
                clip = true
            }
            .then(if (shatterActive) Modifier else Modifier.clip(CardShape))
    ) {
        background()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ShatterPiece(seed = 21) {
                Box(
                    contentAlignment = Alignment.BottomEnd,
                    modifier = Modifier.graphicsLayer {
                        alpha = if (progressProvider() <= 0.005f) 1f else 0f
                    }
                ) {
                    UserAvatar(
                        avatarUrl = profile?.avatarUrl ?: "",
                        name = profile?.displayName ?: "?",
                        size = avatarSize,
                        shape = profile?.shape ?: AvatarShapeKind.COOKIE,
                        spin = avatarRotation == null && profile?.rotateAvatarShape == true,
                        avatarFrame = profile?.avatarFrame ?: "",
                        avatarAccessory = profile?.avatarAccessory ?: "",
                        modifier = Modifier,
                        rotationProvider = avatarRotation,
                        nyPhaseProvider = nyPhaseProvider
                    )
                    if (online) {
                        Box(
                            modifier = Modifier
                                .zIndex(10f)
                                .offset(x = 2.dp, y = 2.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                                .border(
                                    3.dp,
                                    MaterialTheme.colorScheme.surface,
                                    CircleShape
                                )
                        )
                    }
                }
            }

            if (avatarUploading) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        progress = { avatarProgress / 100f },
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Сжимаем и загружаем $avatarProgress%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    val currentProgress = progressProvider()
                    alpha = (1f - currentProgress * 1.6f).coerceIn(0f, 1f)
                    translationY = -currentProgress * 24.dp.toPx()
                }
            ) {
                content()
            }
        }
    }
}

/**
 * Настоящая плавная Metaball-капля как в Telegram:
 * на Canvas под шапкой (y = 0f) рисуются две реальные чёрные окружности —
 * верхняя полусфера, выплывающая из шапки, и нижний круг вокруг аватарки.
 * Пока они далеко, их соединяют две симметричные перемычки Безье по
 * касательным: сначала капли тянутся навстречу, затем мягко сливаются,
 * аватарка сжимается и бесшовно уходит под шапку.
 */
private data class ProfileDropParams(
    val p: Float,
    val scale: Float,
    val centerY: Float,
    val dropAlpha: Float,
    val rTop: Float,
    val rBottom: Float
)

@Composable
fun ProfileDropletOverlay(
    profile: Profile?,
    shape: AvatarShapeKind,
    progress: Float = 0f,
    progressState: State<Float>? = null,
    avatarSize: Dp = 128.dp,
    listTopPadding: Dp = 6.dp,
    scrollSpan: Dp = 100.dp,
    online: Boolean = false,
    avatarRotation: (() -> Float)? = null,
    nyPhaseProvider: (() -> Float)? = null
) {
    val density = LocalDensity.current
    val startCenterY = with(density) { (listTopPadding + 22.dp + avatarSize / 2f).toPx() }
    val baseRadius = with(density) { (avatarSize / 2f).toPx() }
    val spanPx = with(density) { scrollSpan.toPx() }
    val progressProvider = remember(progressState, progress) {
        val provider: () -> Float = if (progressState != null) {
            { progressState.value }
        } else {
            { progress }
        }
        provider
    }
    // Параметры Metaball считаются через derivedStateOf и читаются только
    // в draw/layer-фазе — скролл не вызывает лишних рекомпозиций.
    val drop by remember(progressProvider, startCenterY, baseRadius, spanPx) {
        derivedStateOf {
            val p = progressProvider().coerceIn(0f, 1f)
            val split = 0.35f
            val phase1 = (p / split).coerceIn(0f, 1f)
            val phase2 = ((p - split) / (1f - split)).coerceIn(0f, 1f)
            val scale = if (p <= split) {
                1f - 0.06f * phase1
            } else {
                0.94f - 0.79f * phase2
            }.coerceIn(0f, 1f)
            val headRadius = baseRadius * scale
            val centerAtSplit = (startCenterY - spanPx * split * 0.5f)
                .coerceAtLeast(baseRadius * 1.02f)
            val targetCenterY = -baseRadius * 0.18f
            val centerY = if (p <= split) {
                (startCenterY - spanPx * p * 0.5f).coerceAtLeast(baseRadius * 1.02f)
            } else {
                centerAtSplit + (targetCenterY - centerAtSplit) * phase2
            }
            val visible = p > 0.005f
            val dropAlpha = if (!visible) {
                0f
            } else {
                (1f - ((p - 0.72f) / 0.28f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
            }
            // Верхняя полусфера плавно выплывает из-под шапки (y = 0).
            val quarterPi = (PI / 2.0).toFloat()
            val rTop = baseRadius * 0.22f * sin(phase1 * quarterPi)
            // Сверху аватарки мягко надувается купол rBottom и обволакивает её.
            val dome = sin(phase2 * quarterPi)
            val rBottom = headRadius * (0.92f + 0.14f * dome)
            ProfileDropParams(p, scale, centerY, dropAlpha, rTop, rBottom)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val params = drop
            if (params.p <= 0.005f) return@Canvas
            val w = size.width
            if (w <= 0f) return@Canvas
            val cx = w / 2f
            val topY = 0f
            val bottomY = params.centerY
            val rTop = params.rTop
            val rBottom = params.rBottom
            val dropAlpha = params.dropAlpha
            val dropColor = Color(0xFF0B0B0E)

            // Две реальные чёрные окружности: верхняя полусфера и купол аватарки.
            if (rTop > 0.5f) {
                drawCircle(
                    color = dropColor,
                    radius = rTop,
                    center = Offset(cx, topY),
                    alpha = dropAlpha
                )
            }
            if (rBottom > 0.5f) {
                drawCircle(
                    color = dropColor,
                    radius = rBottom,
                    center = Offset(cx, bottomY),
                    alpha = dropAlpha
                )
            }

            // Настоящая вогнутая перемычка Metaball по касательным углам
            // (atan2 + вязкость v = 0.55f для контрольных точек cubicTo).
            val dy = bottomY - topY
            val d = hypot(0f, dy)
            val bridgeReach = baseRadius * 0.42f
            if (rTop > 0.5f && rBottom > 0.5f && dy > 0f &&
                d < rTop + rBottom + bridgeReach
            ) {
                val viscosity = 0.55f
                val raw = ((rTop + rBottom + bridgeReach - d) / bridgeReach)
                    .coerceIn(0f, 1f)
                // Плавное включение перемычки без рывка на границе bridgeReach.
                val connect = raw * raw * (3f - 2f * raw)
                if (connect > 0.01f) {
                    // Ось от верхней капли к нижней; геометрия не зависит от x.
                    val axis = atan2(dy, 0f)
                    val maxTangent = 1.34f
                    // Вязкий коэффициент замедляет раскрытие «талии» у капель.
                    val beta = maxTangent * connect *
                        (1f - viscosity + viscosity * connect)
                    val span = (dy - rTop * cos(beta) - rBottom * cos(beta))
                        .coerceAtLeast(0f)
                    if (span > 0.5f) {
                        val bridge = Path()
                        for (side in listOf(-1f, 1f)) {
                            val topAngle = axis - side * beta
                            val bottomAngle = axis + PI.toFloat() + side * beta
                            val pTop = Offset(
                                cx + rTop * cos(topAngle),
                                topY + rTop * sin(topAngle)
                            )
                            val pBottom = Offset(
                                cx + rBottom * cos(bottomAngle),
                                bottomY + rBottom * sin(bottomAngle)
                            )
                            // Касательные к окружностям в точках стыка:
                            // без изломов и острых углов на границе перемычки.
                            val tangentTop = Offset(
                                side * -sin(topAngle),
                                side * cos(topAngle)
                            )
                            val tangentBottom = Offset(
                                side * sin(bottomAngle),
                                -side * cos(bottomAngle)
                            )
                            // Вязкий хвост Безье; ручка не пересекает ось симметрии,
                            // поэтому перемычка остаётся вогнутой без заломов.
                            val inward = minOf(abs(pTop.x - cx), abs(pBottom.x - cx))
                                .coerceAtLeast(0.001f)
                            val tangentX = maxOf(
                                abs(tangentTop.x),
                                abs(tangentBottom.x),
                                0.001f
                            )
                            val handle = minOf(
                                span * viscosity,
                                inward * 0.92f / tangentX
                            )
                            val cp1 = pTop + tangentTop * handle
                            val cp2 = pBottom + tangentBottom * handle
                            if (side < 0f) {
                                bridge.moveTo(pTop.x, pTop.y)
                                bridge.cubicTo(
                                    cp1.x, cp1.y,
                                    cp2.x, cp2.y,
                                    pBottom.x, pBottom.y
                                )
                            } else {
                                bridge.lineTo(pBottom.x, pBottom.y)
                                bridge.cubicTo(
                                    cp2.x, cp2.y,
                                    cp1.x, cp1.y,
                                    pTop.x, pTop.y
                                )
                                bridge.close()
                            }
                        }
                        drawPath(bridge, dropColor, alpha = dropAlpha)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = with(density) { (startCenterY - baseRadius).toDp() })
                .graphicsLayer {
                    val params = drop
                    translationY = params.centerY - startCenterY
                    scaleX = params.scale
                    scaleY = params.scale
                    alpha = params.dropAlpha
                }
        ) {
            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier = Modifier.size(avatarSize)
            ) {
                UserAvatar(
                    avatarUrl = profile?.avatarUrl ?: "",
                    name = profile?.displayName ?: "?",
                    size = avatarSize,
                    shape = shape,
                    spin = avatarRotation == null && profile?.rotateAvatarShape == true,
                    avatarFrame = profile?.avatarFrame ?: "",
                    avatarAccessory = profile?.avatarAccessory ?: "",
                    modifier = Modifier,
                    rotationProvider = avatarRotation,
                    nyPhaseProvider = nyPhaseProvider
                )
                // Зелёный кружок онлайна виден только у реально онлайн
                // пользователя и гаснет сразу при начале скролла.
                if (online) {
                    Box(
                        modifier = Modifier
                            .zIndex(10f)
                            .offset(x = 2.dp, y = 2.dp)
                            .size(22.dp)
                            .graphicsLayer {
                                alpha = if (drop.p <= 0.05f) 1f else 0f
                            }
                            .clip(CircleShape)
                            .background(Color(0xFF22C55E))
                            .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    )
                }
            }
        }
    }
}

/** Маленький восклицательный знак «есть новинки». */
@Composable
fun NewBadgeDot(modifier: Modifier = Modifier, small: Boolean = false) {
    val size = if (small) 13.dp else 15.dp
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.error),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "!",
            color = MaterialTheme.colorScheme.onError,
            fontSize = if (small) 8.sp else 9.sp,
            fontWeight = FontWeight.Black,
            lineHeight = 9.sp
        )
    }
}

@Composable
private fun ProfileTabs(
    current: ProfileTab,
    onSelect: (ProfileTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PillShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ProfileTab.values().forEach { tab ->
            val selected = tab == current
            val label = when (tab) {
                ProfileTab.GIFTS -> "Подарки"
                ProfileTab.POSTS -> "Посты"
                ProfileTab.APPS -> "Приложения"
                ProfileTab.REPOSTS -> "Репосты"
            }
            val icon = when (tab) {
                ProfileTab.GIFTS -> Icons.Rounded.Redeem
                ProfileTab.POSTS -> Icons.Rounded.Article
                ProfileTab.APPS -> Icons.Rounded.Extension
                ProfileTab.REPOSTS -> Icons.Rounded.Repeat
            }
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .pixelSpringMorph(interaction)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        }
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = null
                    ) { onSelect(tab) }
                    .padding(vertical = 9.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- настройки

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsSheet(
    state: StoreState,
    onPickAvatar: () -> Unit,
    avatarRotation: (() -> Float)? = null,
    nyPhaseProvider: (() -> Float)? = null
) {
    val profile = state.profile ?: return
    val allowHide = remember { mutableStateOf(false) }
    // Лямбда стабильна: rememberModalBottomSheetState использует её как ключ
    // rememberSaveable, и новый экземпляр на каждую рекомпозицию пересоздавал
    // бы SheetState, заставляя шторку заново выезжать при каждом переключателе.
    val confirmValueChange = remember<(SheetValue) -> Boolean> {
        { target -> target != SheetValue.Hidden || allowHide.value }
    }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        // Свайп-закрытие только с верхней шапки при прокрутке в самом верху.
        confirmValueChange = confirmValueChange
    )
    val dismiss = { state.profileSettingsOpen = false }
    val sheetScroll = rememberScrollState()

    var username by remember(profile.id, profile.username) { mutableStateOf(profile.username) }
    var atUsername by remember(profile.id, profile.atUsername) {
        mutableStateOf(profile.atUsername.orEmpty())
    }
    var bio by remember(profile.id, profile.bio) { mutableStateOf(profile.bio) }
    var seen by remember { mutableStateOf(LocalPrefs.seenBadges(state.context)) }
    // Активная вкладка живёт прямо в шторке: переключение мгновенное
    // и не зависит от пересоздания внешнего экрана.
    var selectedSection by remember { mutableStateOf(state.profileSettingsSection) }

    LaunchedEffect(selectedSection) {
        if (selectedSection == SettingsSection.BADGES) {
            state.markBadgesSeen()
        }
    }

    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = ghastlySheetContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (glass) Modifier.ghastlyRootSurface() else Modifier)
                // Прокрутка внутри шторки не должна тянуть и закрывать её.
                .blockSheetDrag()
                .verticalScroll(sheetScroll)
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .sheetHeaderSwipeGate(allowHide) { sheetScroll.value == 0 },
                verticalAlignment = Alignment.CenterVertically
            ) {
                PinnedBackBubble(onClick = dismiss)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Настройки профиля",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.weight(1f))
                if (state.canPublishApps) DevBadge() else Spacer(Modifier.size(40.dp))
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsSection.values().forEach { section ->
                    key(section) {
                        val selected = selectedSection == section
                        val c = MaterialTheme.colorScheme
                        Surface(
                            onClick = {
                                selectedSection = section
                                state.profileSettingsSection = section
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) c.primaryContainer else c.surfaceContainerHigh,
                            contentColor = if (selected) c.onPrimaryContainer else c.onSurfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = section.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                if (section == SettingsSection.BADGES && state.hasNewBadges) {
                                    Spacer(Modifier.width(4.dp))
                                    NewBadgeDot(small = true)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            key(selectedSection) {
                when (selectedSection) {
                    SettingsSection.PROFILE -> ProfileFormSection(
                        state = state,
                        username = username,
                        onUsernameChange = { username = it },
                        atUsername = atUsername,
                        onAtUsernameChange = { atUsername = it },
                        bio = bio,
                        onBioChange = { bio = it }
                    )
                    SettingsSection.AVATAR -> AvatarSection(
                        state = state,
                        onPickAvatar = onPickAvatar,
                        avatarRotation = avatarRotation,
                        nyPhaseProvider = nyPhaseProvider
                    )
                    SettingsSection.FRAME -> FrameSection(
                        state = state,
                        avatarRotation = avatarRotation,
                        nyPhaseProvider = nyPhaseProvider
                    )
                    SettingsSection.BADGES -> BadgesSection(state, seen)
                    SettingsSection.PANEL -> PanelSection(state)
                }
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AvatarSection(
    state: StoreState,
    onPickAvatar: () -> Unit,
    avatarRotation: (() -> Float)? = null,
    nyPhaseProvider: (() -> Float)? = null
) {
    val profile = state.profile ?: return
    Column {
        // Главная карточка выбора фото аватарки: всегда сверху раздела,
        // с крупным превью текущей аватарки и иконкой камеры.
        Surface(
            onClick = {
                if (!state.avatarUploading) onPickAvatar()
            },
            shape = CardShape,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    UserAvatar(
                        avatarUrl = profile.avatarUrl,
                        name = profile.displayName,
                        size = 120.dp,
                        shape = profile.shape,
                        spin = avatarRotation == null && profile.rotateAvatarShape,
                        avatarFrame = profile.avatarFrame,
                        avatarAccessory = profile.avatarAccessory,
                        rotationProvider = avatarRotation,
                        nyPhaseProvider = nyPhaseProvider
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Выбрать фото аватарки",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                if (state.avatarUploading) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            progress = { state.avatarProgress / 100f },
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Сжимаем и загружаем ${state.avatarProgress}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Выбрать фото аватарки",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Нажмите, чтобы выбрать фото · квадратная рамка как в Telegram · JPEG 512 px (85%) → avatars",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "Форма аватарки",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Вращается только фигурная маска — фото внутри остаётся ровным",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AvatarShapeKind.values().forEach { kind ->
                val selected = kind == profile.shape
                Surface(
                    onClick = { state.persistProfile(profile.copy(shape = kind)) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ShapePreview(kind = kind, selected = selected, size = 38.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = kind.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        ExpressiveToggleRow(
            checked = profile.rotateAvatarShape,
            onCheckedChange = { state.toggleAvatarRotation(it) },
            icon = Icons.Rounded.Refresh,
            title = "Вращение формы аватарки",
            subtitle = "Фигура плавно вращается, фото остаётся ровным",
            shape = segmentedCardShape(0, 1)
        )

        if (profile.avatarFrame == "ghost") {
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = SmallShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "Эксклюзивная обводка создателя включена: сияет изумрудно-лазурным контуром и выпускает мини-привидений.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun FrameSection(
    state: StoreState,
    avatarRotation: (() -> Float)? = null,
    nyPhaseProvider: (() -> Float)? = null
) {
    val profile = state.profile ?: return
    val isOwner = profile.isOwner
    val frames = buildList {
        add("" to "Без обводки")
        if (isOwner) add("ghost" to "Обводка создателя · привидения")
        // Показываем все полученные обводки — ID совпадают с наградами
        // Адвента и Новогоднего ларька ("outline:<id>").
        NyOutline.values()
            .filter {
                it != NyOutline.NONE &&
                    (state.allCosmeticsUnlocked || state.nyOwned.contains("outline:${it.id}"))
            }
            .forEach { add(it.id to it.title) }
    }
    val accessories = buildList {
        add("" to "Без аксессуара")
        // Все полученные аксессуары ("acc:<id>").
        NyAccessory.values()
            .filter {
                it != NyAccessory.NONE &&
                    (state.allCosmeticsUnlocked || state.nyOwned.contains("acc:${it.id}"))
            }
            .forEach { add(it.id to it.title) }
    }
    Column {
        Text(
            text = "Обводка и аксессуары",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Выберите обводку и аксессуар для аватарки. Выбор сохраняется в профиле и виден другим пользователям.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))

        // Живой предпросмотр текущего образа.
        Surface(
            shape = CardShape,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CookieAvatar(
                    imageUrl = profile.avatarUrl,
                    name = profile.displayName,
                    size = 112.dp,
                    shape = profile.shape,
                    spin = avatarRotation == null && profile.rotateAvatarShape,
                    avatarFrame = profile.avatarFrame,
                    avatarAccessory = profile.avatarAccessory,
                    nyOutline = state.nyOutline,
                    nyAccessory = state.nyAccessory,
                    rotationProvider = avatarRotation,
                    nyPhaseProvider = nyPhaseProvider
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = profile.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (profile.avatarFrame.isBlank()) {
                        "Обводка выключена"
                    } else {
                        "Обводка: ${frames.firstOrNull { it.first == profile.avatarFrame }?.second ?: profile.avatarFrame}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (profile.avatarAccessory.isNotBlank()) {
                    Text(
                        text = "Аксессуар: ${accessories.firstOrNull { it.first == profile.avatarAccessory }?.second ?: profile.avatarAccessory}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "Обводка",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        frames.forEach { (id, title) ->
            val selected = profile.avatarFrame == id
            Surface(
                onClick = { state.setAvatarFrame(id) },
                shape = SmallShape,
                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NyAvatarMiniPreview(
                        shape = profile.shape,
                        outline = if (id == "ghost") NyOutline.NONE else NyOutline.from(id),
                        ghostRing = id == "ghost",
                        accessory = NyAccessory.NONE
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Выбрано",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Аксессуар",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        accessories.forEach { (id, title) ->
            val selected = profile.avatarAccessory == id
            Surface(
                onClick = { state.setAvatarAccessory(id) },
                shape = SmallShape,
                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NyAvatarMiniPreview(
                        shape = profile.shape,
                        outline = NyOutline.NONE,
                        accessory = NyAccessory.from(id)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Выбрано",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Новые фоны, обводки и аксессуары открываются в Новогоднем ивенте, Адвент-календаре и ларьке.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Уменьшенное Canvas-превью обводки/аксессуара без буквы-заглушки. */
@Composable
private fun NyAvatarMiniPreview(
    shape: AvatarShapeKind,
    outline: NyOutline = NyOutline.NONE,
    accessory: NyAccessory = NyAccessory.NONE,
    ghostRing: Boolean = false,
    size: Dp = 46.dp
) {
    val c = MaterialTheme.colorScheme
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val avatarPath = avatarShapePath(this.size, shape, 0f)
        drawPath(
            path = avatarPath,
            brush = Brush.linearGradient(
                colors = listOf(c.secondaryContainer, c.primaryContainer),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )
        if (ghostRing) {
            val ringPath = avatarShapePath(
                this.size,
                shape,
                0f,
                inset = this.size.minDimension * 0.05f
            )
            val ringBrush = Brush.sweepGradient(
                0.0f to Color(0xFF34D399),
                0.25f to Color(0xFF38BDF8),
                0.5f to Color(0xFF8B7BFF),
                0.75f to Color(0xFF38BDF8),
                1.0f to Color(0xFF34D399),
                center = Offset(w / 2f, h / 2f)
            )
            drawPath(
                path = ringPath,
                brush = ringBrush,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = this.size.minDimension * 0.07f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            )
        }
        if (outline != NyOutline.NONE) {
            drawNyAvatarOutline(outline, shape, 0.25f)
        }
        if (accessory != NyAccessory.NONE) {
            drawNyAvatarAccessory(accessory, 0.25f)
        }
    }
}

@Composable
private fun BadgesSection(state: StoreState, seen: Set<BadgeKind>) {
    val profile = state.profile ?: return
    val selectedCount = profile.selectedBadges.count { profile.badges.contains(it) }
    Column {
        Text(
            text = "Бейджи",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Отметьте бейджи — все заработанные видны в профиле, " +
                "а рядом с ником в постах и диалогах показываются первые два.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Surface(
            shape = SmallShape,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        ) {
            Text(
                text = if (selectedCount == 0) {
                    "Бейджи ещё не выбраны"
                } else {
                    "Выбрано: $selectedCount"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        BadgeKind.values().forEach { kind ->
            val unlocked = profile.badges.contains(kind)
            val selected = profile.selectedBadges.contains(kind)
            val isNew = unlocked && !seen.contains(kind)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = SmallShape,
                color = if (selected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.springClick { state.openBadge(kind) }
                    ) {
                        BadgeChip(kind = kind, size = 30.dp)
                        if (isNew) {
                            NewBadgeDot(
                                small = true,
                                modifier = Modifier.align(Alignment.TopEnd)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = kind.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (isNew) {
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ) {
                                    Text(
                                        text = "НОВЫЙ",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (unlocked) {
                                if (selected) "Показывается рядом с ником" else "Нажмите, чтобы надеть"
                            } else {
                                "Закрыт"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (unlocked) {
                        Checkbox(
                            checked = selected,
                            onCheckedChange = { state.toggleBadgeSelection(kind) }
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Нажмите на бейдж, чтобы рассмотреть его крупно. " +
                "Dev-бейдж открывается 7 нажатиями на логотип GhastlyStore.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun PanelSection(state: StoreState) {
    val profile = state.profile ?: return
    Column {
        Text(
            text = "Панелька за аватаркой",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Цвет и узор карточки, на которой стоит ваш профиль.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Цвет",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            bannerColorChoices.forEach { value ->
                val selected = profile.bannerColor == value
                Surface(
                    onClick = { state.setBannerColor(value) },
                    modifier = Modifier.size(34.dp),
                    shape = CircleShape,
                    color = Color.Transparent
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (value == 0L) {
                                    softGradient()
                                } else {
                                    Brush.linearGradient(
                                        listOf(Color(value), Color(value).copy(alpha = 0.65f))
                                    )
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (value == 0L) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    Color.White
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "Узор",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "4 эксклюзивных узора открываются промокодами",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val unlocked = LocalPrefs.unlockedBanners(state.context)
            BannerStyle.values().forEach { style ->
                val available = !style.exclusive || state.allCosmeticsUnlocked || unlocked.contains(style)
                val selected = profile.banner == style
                Box(contentAlignment = Alignment.Center) {
                    BannerSwatch(
                        style = style,
                        color = profile.bannerColor,
                        selected = selected,
                        modifier = Modifier.springClick {
                            if (available) {
                                state.setBanner(style)
                            } else {
                                state.toast("Фон «${style.label}» закрыт промокодом")
                            }
                        }
                    )
                    if (!available) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.Black.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = "Тематические и живые панельки",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Сезонные и постоянные живые сцены · в тест-режиме и для создателя открыты все",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NyBackground.values().forEach { bg ->
                val available = bg == NyBackground.NONE ||
                    state.allCosmeticsUnlocked ||
                    state.nyOwned.contains("bg:${bg.id}")
                val selected = state.nyBackground == bg
                Column(
                    modifier = Modifier
                        .width(112.dp)
                        .springClick {
                            if (available) {
                                state.selectNyBackground(bg)
                            } else {
                                state.toast("Фон «${bg.title}» открывается в Новогоднем ивенте")
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(softGradient())
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bg != NyBackground.NONE) {
                            NewYearBackgroundArt(
                                background = bg,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.32f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Выбрано",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else if (!available) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.38f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = "Закрыто",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = bg.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Чтобы вернуться к обычному цвету и узору, выберите «Без фона».",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfileFormSection(
    state: StoreState,
    username: String,
    onUsernameChange: (String) -> Unit,
    atUsername: String,
    onAtUsernameChange: (String) -> Unit,
    bio: String,
    onBioChange: (String) -> Unit
) {
    val profile = state.profile ?: return
    Column {
        Text(
            text = "Профиль",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))
        FormField(
            value = username,
            onValueChange = { if (it.length <= 24) onUsernameChange(it) },
            label = "Никнейм"
        )
        Spacer(Modifier.height(12.dp))
        FormField(
            value = atUsername,
            onValueChange = { input ->
                val clean = input.trim().removePrefix("@")
                    .filter { ch ->
                        (ch in 'a'..'z') || (ch in 'A'..'Z') || (ch in '0'..'9') || ch == '_'
                    }
                    .take(24)
                onAtUsernameChange(clean)
            },
            label = "Юзернейм (@username)"
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Необязательно — можно указать позже. Латиница, цифры и _",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        FormField(
            value = bio,
            onValueChange = { if (it.length <= 160) onBioChange(it) },
            label = "Описание (до 160 символов)",
            singleLine = false,
            minLines = 3
        )

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Форму аватарки, вращение, бейджи и панельку настраивайте " +
                "на соседних вкладках.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                val cleanHandle = atUsername.trim().removePrefix("@")
                if (cleanHandle.isNotEmpty() && cleanHandle.length < 3) {
                    state.toast("Юзернейм должен быть от 3 символов")
                } else {
                    state.saveProfile(username, bio, profile.shape, cleanHandle)
                }
            },
            enabled = username.isNotBlank() && !state.profileSaving,
            modifier = Modifier.fillMaxWidth(),
            shape = SmallShape,
            contentPadding = PaddingValues(vertical = 14.dp)
        ) {
            if (state.profileSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.width(8.dp))
                Text("Сохраняем…", fontWeight = FontWeight.SemiBold)
            } else {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Сохранить профиль", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
