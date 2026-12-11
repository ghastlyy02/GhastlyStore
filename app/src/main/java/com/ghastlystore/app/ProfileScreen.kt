package com.ghastlystore.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
fun ProfileScreen(state: StoreState, contentPadding: PaddingValues) {
    val profile = state.profile
    val shape = profile?.shape ?: AvatarShapeKind.COOKIE

    val pickAvatar = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) state.uploadAvatar(uri)
    }

    LaunchedEffect(state.profileTab) {
        if (state.supabase.isConfigured) state.loadMyProfile()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BannerBox(
                style = profile?.banner ?: BannerStyle.PLAIN,
                bannerColor = profile?.bannerColor ?: 0L,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        CookieAvatar(
                            imageUrl = profile?.avatarUrl ?: "",
                            name = profile?.displayName ?: "?",
                            size = 128.dp,
                            shape = shape,
                            spin = profile?.spinShape ?: true,
                            ghostFrame = state.ghostFrameEnabled,
                            modifier = Modifier.springClick {
                                if (!state.avatarUploading) pickAvatar.launch("image/*")
                            }
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(38.dp)
                                .springClick {
                                    if (!state.avatarUploading) pickAvatar.launch("image/*")
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "Выбрать аватарку",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (state.avatarUploading) {
                        Spacer(Modifier.height(10.dp))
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

                    Spacer(Modifier.height(12.dp))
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
                            Spacer(Modifier.width(4.dp))
                            VerifiedBadge(
                                size = 20.dp,
                                onClick = { state.showOwnerBadge = true }
                            )
                        }
                    }
                    val badges = profile?.visibleBadges ?: emptyList()
                    if (badges.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        BadgesRow(
                            badges = badges,
                            size = 24.dp,
                            onBadgeClick = { state.openedBadge = it }
                        )
                    }
                    if (state.ghostFrameEnabled) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Обводка создателя · привидения на месте",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!profile?.bio.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = profile?.bio ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                state.settingsSection = SettingsSection.PROFILE
                                state.settingsOpen = true
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Настройки", fontWeight = FontWeight.SemiBold)
                        }
                        if (state.canPublishApps) {
                            Button(
                                onClick = { state.showPublishApp = true },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Публикация", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        item {
            ProfileTabs(
                current = state.profileTab,
                badges = mapOf(
                    ProfileTab.POSTS to state.myPosts.size,
                    ProfileTab.REPOSTS to state.myReposts.size,
                    ProfileTab.APPS to state.myApps.size
                ),
                onSelect = { state.profileTab = it }
            )
        }

        when (state.profileTab) {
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
                        PostCard(
                            state = state,
                            post = post,
                            showAuthor = false
                        )
                    }
                }
            }

            ProfileTab.REPOSTS -> {
                if (state.myReposts.isEmpty()) {
                    item {
                        EmptyHint(
                            icon = Icons.Rounded.Repeat,
                            title = "Репостов нет",
                            subtitle = "Репостните пост или отзыв — он появится здесь с вашей подписью"
                        )
                    }
                } else {
                    items(state.myReposts, key = { it.repostId }) { repost ->
                        RepostTile(
                            state = state,
                            repost = repost,
                            reposterName = profile?.displayName ?: "Вы",
                            reposterAvatar = profile?.avatarUrl ?: "",
                            reposterShape = profile?.shape ?: AvatarShapeKind.COOKIE,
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
                            text = "Опубликовано: ${state.myApps.size}",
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

                if (state.myApps.isEmpty()) {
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
                    items(state.myApps, key = { it.id }) { app ->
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

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "ID устройства: ${state.deviceId}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (state.supabase.isConfigured) {
                    "Профиль, посты, репосты и публикации синхронизируются с Supabase."
                } else {
                    "Supabase не настроен — данные хранятся на телефоне."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (state.settingsOpen) {
        ProfileSettingsSheet(
            state = state,
            onPickAvatar = { if (!state.avatarUploading) pickAvatar.launch("image/*") }
        )
    }
}

@Composable
private fun ProfileTabs(
    current: ProfileTab,
    badges: Map<ProfileTab, Int>,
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
            val count = badges[tab] ?: 0
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(PillShape)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            Color.Transparent
                        }
                    )
                    .springClick { onSelect(tab) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (tab == ProfileTab.APPS) "Приложения" else tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1
                )
                if (count > 0) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- настройки

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsSheet(state: StoreState, onPickAvatar: () -> Unit) {
    val profile = state.profile ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var username by remember(profile.id, profile.username) { mutableStateOf(profile.username) }
    var bio by remember(profile.id, profile.bio) { mutableStateOf(profile.bio) }
    var promo by remember { mutableStateOf("") }
    var promoResult by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = { state.settingsOpen = false },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Настройки профиля",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.weight(1f))
                if (state.canPublishApps) DevBadge()
            }
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SettingsSection.values().toList()) { section ->
                    FilterChip(
                        selected = state.settingsSection == section,
                        onClick = { state.settingsSection = section },
                        label = { Text(section.label) }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            when (state.settingsSection) {
                SettingsSection.INTERFACE -> InterfaceSection(state)
                SettingsSection.AVATAR -> AvatarSection(state, onPickAvatar)
                SettingsSection.PROMO -> PromoSection(
                    state = state,
                    promo = promo,
                    onPromoChange = { promo = it },
                    result = promoResult,
                    onApply = {
                        promoResult = state.redeemPromo(promo)
                        promo = ""
                    }
                )
                SettingsSection.BADGES -> BadgesSection(state)
                SettingsSection.PROFILE -> ProfileFormSection(
                    state = state,
                    username = username,
                    onUsernameChange = { username = it },
                    bio = bio,
                    onBioChange = { bio = it }
                )
            }
        }
    }
}

@Composable
private fun InterfaceSection(state: StoreState) {
    Column {
        Text(
            text = "Material You (Google Pixel)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Тема применяется сразу ко всему приложению",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        UiTheme.values().forEach { theme ->
            ThemeCard(
                theme = theme,
                selected = state.theme == theme,
                onClick = { state.selectTheme(theme) }
            )
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(6.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CardShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = "iOS 26 Liquid Glass",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "В разработке",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(theme: UiTheme, selected: Boolean, onClick: () -> Unit) {
    val colors = when (theme) {
        UiTheme.OCEAN -> listOf(Color(0xFF006A60), Color(0xFF3D6473), Color(0xFF9FF2E4))
        UiTheme.LAVENDER -> listOf(Color(0xFF6750A4), Color(0xFF7D5260), Color(0xFFEADDFF))
        UiTheme.MATCHA -> listOf(Color(0xFF53622F), Color(0xFF7E5636), Color(0xFFD7E8AE))
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .springClick(onClick),
        shape = CardShape,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(colors))
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = theme.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = theme.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun AvatarSection(state: StoreState, onPickAvatar: () -> Unit) {
    val profile = state.profile ?: return
    Column {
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
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(SmallShape)
                        .springClick { state.persistProfile(profile.copy(shape = kind)) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ShapePreview(kind = kind, selected = selected, size = 38.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = kind.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Surface(
            shape = SmallShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Вертящаяся форма",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Фигура плавно вращается по кругу",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = profile.spinShape,
                    onCheckedChange = { state.toggleSpinShape(it) }
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            onClick = onPickAvatar,
            modifier = Modifier.fillMaxWidth(),
            shape = SmallShape,
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Загрузить фото аватарки")
        }

        if (state.ghostFrameEnabled) {
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = SmallShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "Эксклюзивная обводка создателя включена: переливается и выпускает привидений.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun PromoSection(
    state: StoreState,
    promo: String,
    onPromoChange: (String) -> Unit,
    result: String?,
    onApply: () -> Unit
) {
    val unlockedBanners = LocalPrefs.unlockedBanners(state.context)
    Column {
        Text(
            text = "Промокоды",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Секретные коды открывают бейджи, фоны и особые эффекты.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        FormField(
            value = promo,
            onValueChange = { if (it.length <= 32) onPromoChange(it.uppercase(Locale.US)) },
            label = "Введите промокод"
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onApply,
            enabled = promo.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            shape = SmallShape,
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            Text("Активировать", fontWeight = FontWeight.SemiBold)
        }
        if (result != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = result,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.height(18.dp))
        SectionTitle("Открытые бейджи")
        Spacer(Modifier.height(8.dp))
        val unlocked = state.profile?.badges ?: emptySet()
        if (unlocked.isEmpty()) {
            Text(
                text = "Пока ни одного. Введите промокод или нажмите 7 раз на логотип.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                unlocked.forEach { kind ->
                    BadgeChip(kind = kind, size = 26.dp, onClick = { state.openedBadge = kind })
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionTitle("Открытые фоны")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BannerSwatch(style = BannerStyle.PLAIN, color = 0L, selected = false)
            BannerStyle.exclusive().forEach { style ->
                if (unlockedBanners.contains(style)) {
                    BannerSwatch(style = style, color = 0L, selected = false)
                }
            }
        }
        if (unlockedBanners.isEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Эксклюзивные фоны открываются промокодами.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BadgesSection(state: StoreState) {
    val profile = state.profile ?: return
    Column {
        Text(
            text = "Бейджи",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Рядом с ником показываются до 3 бейджей. Нажмите на бейдж, чтобы прочитать описание.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        BadgeKind.values().forEach { kind ->
            val unlocked = profile.badges.contains(kind)
            val selected = profile.selectedBadges.contains(kind)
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
                        modifier = Modifier.springClick {
                            state.openedBadge = kind
                        }
                    ) {
                        BadgeChip(kind = kind, size = 30.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = kind.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (unlocked) {
                                if (selected) "Показывается в профиле" else "Нажмите, чтобы показать"
                            } else {
                                "Закрыт · ${kind.promoCode}"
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
            text = "Dev-бейдж открывается 7 нажатиями на логотип GhastlyStore.",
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
            value = bio,
            onValueChange = { if (it.length <= 160) onBioChange(it) },
            label = "Описание (до 160 символов)",
            singleLine = false,
            minLines = 3
        )

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Фон панельки за аватаркой",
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (value == 0L) {
                                softGradient()
                            } else {
                                Brush.linearGradient(
                                    listOf(Color(value), Color(value).copy(alpha = 0.65f))
                                )
                            }
                        )
                        .springClick { state.setBannerColor(value) },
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

        Spacer(Modifier.height(12.dp))
        Text(
            text = "Узор панельки",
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
                val available = !style.exclusive || unlocked.contains(style)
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
        Button(
            onClick = { state.saveProfile(username, bio, profile.shape) },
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
