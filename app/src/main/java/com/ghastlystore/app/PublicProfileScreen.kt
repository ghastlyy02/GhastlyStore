package com.ghastlystore.app

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/**
 * Полноценный экран чужого профиля: оформлен так же, как свой, но без
 * плавающей кнопки «+ Пост». Открывается из мини-карточки по кнопке
 * «Перейти в профиль».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicProfileScreen(state: StoreState, profile: Profile) {
    var tab by remember(profile.id) { mutableIntStateOf(0) }
    var posts by remember(profile.id) { mutableStateOf<List<Post>>(emptyList()) }
    var reposts by remember(profile.id) { mutableStateOf<List<RepostItem>>(emptyList()) }
    var appsByAuthor by remember(profile.id) { mutableStateOf<List<StoreApp>>(emptyList()) }
    var loading by remember(profile.id) { mutableStateOf(state.supabase.isConfigured) }

    LaunchedEffect(profile.id) {
        state.loadSocial(profile.id)
        state.loadUserGifts(profile.id)
        // Свежий avatar_url и бейджи из profiles: чужой профиль не должен
        // жить только на локальном кэше текущего пользователя.
        state.refreshPublicProfileNow(profile)
        if (!state.supabase.isConfigured) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        try {
            posts = state.supabase.fetchPostsByUser(profile.id)
            reposts = state.supabase.fetchReposts(profile.id)
            appsByAuthor = state.supabase.fetchAppsByDeveloper(profile.id)
            val keys = state.likedKeys
            posts = posts.map { post ->
                if (keys.contains(state.supabase.likedKey("post", post.id))) {
                    post.liked = true
                }
                post
            }
            reposts.forEach { item ->
                item.post?.let { post ->
                    if (keys.contains(state.supabase.likedKey("post", post.id))) {
                        post.liked = true
                    }
                }
                item.review?.let { review ->
                    if (keys.contains(state.supabase.likedKey("review", review.id))) {
                        review.liked = true
                    }
                }
            }
            appsByAuthor.forEach { app ->
                if (keys.contains(state.supabase.likedKey("app", app.id))) {
                    app.liked = true
                }
                app.reviews.forEach { review ->
                    if (keys.contains(state.supabase.likedKey("review", review.id))) {
                        review.liked = true
                    }
                }
            }
        } catch (e: Exception) {
            // Экран остаётся с пустыми вкладками.
        } finally {
            loading = false
        }
    }

    val stats = if (state.socialStatsId == profile.id) state.socialStats else SocialStats()
    val isMe = profile.id == state.userId ||
        profile.username.equals(state.profile?.username, ignoreCase = true)
    // Быстрая выдача бейджей: только для залогиненного !Ghastly (без учёта
    // регистра) и только на чужом профиле.
    val canManageBadges = !isMe && isOwnerName(state.profile?.username.orEmpty())

    val listState = rememberLazyListState()
    val smoothProgress = rememberProfileSmoothProgress(listState, scrollSpan = 92.dp)
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .ghastlyRootSurface()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (glass) {
                GhastlyHeaderBubbleButton(
                    icon = Icons.Rounded.ArrowBack,
                    contentDescription = "Назад",
                    onClick = { state.closePublicProfile() }
                )
            } else {
                IconButton(onClick = { state.closePublicProfile() }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
                }
            }
            Text(
                text = "Профиль",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .navigationBarsPadding()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 2.dp,
                    bottom = 120.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ProfileHeaderWithMetaball(
                        profile = profile,
                        progress = smoothProgress,
                        avatarSize = 112.dp,
                        online = profile.isOnline(),
                        scrollSpan = 92.dp
                    ) {
                        // Все бейджи — отдельным блоком над ником.
                        val badges = BadgeKind.values().filter { profile.badges.contains(it) }
                        if (badges.isNotEmpty()) {
                            BadgesRow(
                                badges = badges,
                                size = 22.dp,
                                max = Int.MAX_VALUE,
                                onBadgeClick = { state.openBadge(it) }
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (profile.isOwner) {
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
                        if (!isMe) {
                            PublicActionRow(
                                state = state,
                                profile = profile,
                                stats = stats
                            )
                        }
                        PublicInfoCards(profile = profile)
                        // Счётчики соцсети — мягкой тональной карточкой.
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ProfileCounter("Друзья", stats.friends, Modifier.weight(1f))
                                ProfileCounter("Подписчики", stats.followers, Modifier.weight(1f))
                                ProfileCounter("Подписки", stats.following, Modifier.weight(1f))
                            }
                        }
                        if (state.socialBusy) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Обновляем подписку…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (canManageBadges) {
                            BadgeQuickPanel(
                                badges = profile.badges,
                                onToggle = { state.toggleProfileBadge(profile, it) }
                            )
                        }
                    }
                }

                item {
                    PublicTabs(current = tab, onSelect = { tab = it })
                }

                if (loading) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                    }
                } else when (tab) {
                    0 -> {
                        item {
                            PublicGiftShelf(
                                state = state,
                                profile = profile,
                                gifts = state.giftsFor(profile.id)
                            )
                        }
                        item {
                            Text(
                                text = "Посты",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (posts.isEmpty()) {
                            item { EmptyTabText("Пользователь пока не публиковал посты.") }
                        } else {
                            items(posts, key = { it.id }) { post ->
                                PostCard(state = state, post = post, showAuthor = false)
                            }
                        }
                    }

                    1 -> if (appsByAuthor.isEmpty()) {
                        item { EmptyTabText("Пользователь пока не публиковал приложения.") }
                    } else {
                        items(appsByAuthor, key = { it.id }) { app ->
                            StoreRow(state = state, app = app)
                        }
                    }

                    else -> if (reposts.isEmpty()) {
                        item { EmptyTabText("Пользователь пока ничего не репостил.") }
                    } else {
                        items(reposts, key = { it.repostId }) { repost ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Репост",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (repost.note.isNotBlank()) {
                                        Text(
                                            text = repost.note,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    when {
                                        repost.post != null -> PostCard(
                                            state = state,
                                            post = repost.post,
                                            showAuthor = false
                                        )
                                        repost.review != null -> ReviewTile(
                                            state = state,
                                            review = repost.review
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Та же чёрная двойная капля, что и в своём профиле.
            ProfileDropletOverlay(
                progress = smoothProgress,
                profile = profile,
                shape = profile.shape,
                avatarSize = 112.dp,
                listTopPadding = 2.dp,
                scrollSpan = 92.dp,
                online = profile.isOnline()
            )
        }
    }
}

// --------------------------------------------------- кнопки-пузырьки и карточки

/** Ряд из 4 круглых кнопок-пузырьков в стиле Telegram/iOS. */
@Composable
private fun PublicActionRow(
    state: StoreState,
    profile: Profile,
    stats: SocialStats
) {
    val c = MaterialTheme.colorScheme
    var menuOpen by remember(profile.id) { mutableStateOf(false) }
    val following = stats.mutual || stats.iFollow
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PublicActionBubble(
            icon = Icons.Rounded.Chat,
            label = "Чат",
            container = c.primaryContainer,
            content = c.onPrimaryContainer,
            modifier = Modifier.weight(1f),
            onClick = { state.openChatByName(profile.username) }
        )
        PublicActionBubble(
            icon = Icons.Rounded.Redeem,
            label = "Подарок",
            container = c.tertiaryContainer,
            content = c.onTertiaryContainer,
            modifier = Modifier.weight(1f),
            onClick = { state.openGiftShop(profile) }
        )
        PublicActionBubble(
            icon = if (following) Icons.Rounded.Check else Icons.Rounded.PersonAdd,
            label = if (following) "В друзьях" else "Подписаться",
            container = c.secondaryContainer,
            content = c.onSecondaryContainer,
            modifier = Modifier.weight(1f),
            onClick = { if (!state.socialBusy) state.toggleFollow(profile) }
        )
        Box(modifier = Modifier.weight(1f)) {
            PublicActionBubble(
                icon = Icons.Rounded.MoreHoriz,
                label = "Ещё",
                container = c.surfaceContainerHigh,
                content = c.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                onClick = { menuOpen = true }
            )
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Обновить профиль") },
                    onClick = {
                        menuOpen = false
                        state.refreshPublicProfileNow(profile)
                        state.toast("Профиль обновлён")
                    }
                )
                DropdownMenuItem(
                    text = { Text("Открыть чат") },
                    onClick = {
                        menuOpen = false
                        state.openChatByName(profile.username)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Закрыть профиль") },
                    onClick = {
                        menuOpen = false
                        state.closePublicProfile()
                    }
                )
            }
        }
    }
}

@Composable
private fun PublicActionBubble(
    icon: ImageVector,
    label: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = container,
            contentColor = content,
            shadowElevation = 1.dp,
            modifier = Modifier
                .size(54.dp)
                .springClick(onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(23.dp)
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

/** Тональные карточки @username, био и статуса онлайна. */
@Composable
private fun PublicInfoCards(profile: Profile) {
    val c = MaterialTheme.colorScheme
    val online = profile.isOnline()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PublicInfoCard(
            icon = Icons.Rounded.Person,
            caption = "@username",
            value = "@${profile.atUsername?.takeIf { it.isNotBlank() } ?: profile.username}",
            container = c.primaryContainer,
            content = c.onPrimaryContainer
        )
        PublicInfoCard(
            icon = Icons.Rounded.Article,
            caption = "О себе",
            value = profile.bio.takeIf { it.isNotBlank() } ?: "Пользователь не рассказал о себе",
            container = c.secondaryContainer,
            content = c.onSecondaryContainer
        )
        PublicInfoCard(
            icon = Icons.Rounded.Chat,
            caption = "Статус",
            value = profile.presenceText(),
            container = c.tertiaryContainer,
            content = c.onTertiaryContainer,
            valueColor = if (online) Color(0xFF22C55E) else c.onSurface
        )
    }
}

@Composable
private fun PublicInfoCard(
    icon: ImageVector,
    caption: String,
    value: String,
    container: Color,
    content: Color,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val c = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = c.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = valueColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Тональные вкладки «Подарки / Приложения / Репосты». */
@Composable
private fun PublicTabs(current: Int, onSelect: (Int) -> Unit) {
    val tabs = listOf(
        Triple(0, "Подарки", Icons.Rounded.Redeem),
        Triple(1, "Приложения", Icons.Rounded.Extension),
        Triple(2, "Репосты", Icons.Rounded.Repeat)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PillShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEach { (index, label, icon) ->
            val selected = index == current
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(PillShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    )
                    .springClick { onSelect(index) }
                    .padding(vertical = 9.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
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

@Composable
private fun PublicGiftShelf(state: StoreState, profile: Profile, gifts: List<UserGift>) {
    val c = MaterialTheme.colorScheme
    var viewedGift by remember(profile.id) { mutableStateOf<UserGift?>(null) }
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
                        text = "Подарки пользователя",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Подарки, отправленные @${profile.username}, появятся здесь",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.onSurfaceVariant
                    )
                }
            }
        }
        return
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Подарки",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "${gifts.size} шт.",
                style = MaterialTheme.typography.labelSmall,
                color = c.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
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
private fun ProfileCounter(label: String, count: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyTabText(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Компактная панель выдачи бейджей Material 3 — видна только аккаунту
 * !Ghastly на чужом профиле. Каждый чип добавляет или снимает бейдж,
 * изменения сразу уходят в profiles.badges в Supabase.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BadgeQuickPanel(
    badges: Set<BadgeKind>,
    onToggle: (BadgeKind) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Бейджи · быстрая выдача",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Developer здесь больше не выдаётся: бейдж появится только
            // после одобрения заявки из 7 тапов по заголовку.
            BadgeKind.values().filter { it != BadgeKind.DEVELOPER }.forEach { kind ->
                val selected = badges.contains(kind)
                FilterChip(
                    selected = selected,
                    onClick = { onToggle(kind) },
                    label = { Text(kind.label) },
                    leadingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    } else {
                        null
                    }
                )
            }
        }
    }
}
