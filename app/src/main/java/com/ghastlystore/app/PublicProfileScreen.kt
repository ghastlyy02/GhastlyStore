package com.ghastlystore.app

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { state.closePublicProfile() }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
            }
            Text(
                text = "Профиль",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BannerBox(
                    style = profile.banner,
                    bannerColor = profile.bannerColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            UserAvatar(
                                avatarUrl = profile.avatarUrl,
                                name = profile.displayName,
                                size = 112.dp,
                                shape = profile.shape,
                                spin = profile.rotateAvatarShape,
                                avatarFrame = profile.avatarFrame,
                                avatarAccessory = profile.avatarAccessory
                            )
                            // Зелёный кружок онлайна по last_seen_at.
                            if (profile.isOnline()) {
                                Box(
                                    modifier = Modifier
                                        // Кружок онлайна всегда поверх обводки аватарки.
                                        .zIndex(10f)
                                        .offset(x = 2.dp, y = 2.dp)
                                        .size(24.dp)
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
                        Spacer(Modifier.height(10.dp))
                        // Все бейджи — отдельным блоком над ником (а не
                        // только два «активных» для списков).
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
                        Spacer(Modifier.height(4.dp))
                        // Умный статус активности из last_seen_at.
                        Text(
                            text = profile.presenceText(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (profile.isOnline()) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (profile.isOnline()) {
                                Color(0xFF22C55E)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = profile.bio.takeIf { it.isNotBlank() } ?: "Без описания",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f))
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ProfileCounter("Друзья", stats.friends, Modifier.weight(1f))
                            ProfileCounter("Подписчики", stats.followers, Modifier.weight(1f))
                            ProfileCounter("Подписки", stats.following, Modifier.weight(1f))
                        }
                        if (!isMe) {
                            Spacer(Modifier.height(14.dp))
                            if (state.socialBusy) {
                                OutlinedButton(
                                    onClick = {},
                                    enabled = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp),
                                    shape = CircleShape
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            } else if (stats.mutual) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { state.openChatByName(profile.username) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp),
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Chat,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Написать", fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { state.toggleFollow(profile) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp),
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Text("В друзьях", fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                            } else if (stats.iFollow) {
                                OutlinedButton(
                                    onClick = { state.toggleFollow(profile) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp),
                                    shape = CircleShape
                                ) {
                                    Text("Вы подписаны", fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                Button(
                                    onClick = { state.toggleFollow(profile) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp),
                                    shape = CircleShape
                                ) {
                                    Text("Подписаться", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        if (canManageBadges) {
                            Spacer(Modifier.height(14.dp))
                            BadgeQuickPanel(
                                badges = profile.badges,
                                onToggle = { state.toggleProfileBadge(profile, it) }
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        label = { Text("Посты") }
                    )
                    FilterChip(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        label = { Text("Репосты") }
                    )
                    FilterChip(
                        selected = tab == 2,
                        onClick = { tab = 2 },
                        label = { Text("Приложения") }
                    )
                }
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
                0 -> if (posts.isEmpty()) {
                    item { EmptyTabText("Пользователь пока не публиковал посты.") }
                } else {
                    items(posts, key = { it.id }) { post ->
                        PostCard(state = state, post = post, showAuthor = false)
                    }
                }

                1 -> if (reposts.isEmpty()) {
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

                else -> if (appsByAuthor.isEmpty()) {
                    item { EmptyTabText("Пользователь пока не публиковал приложения.") }
                } else {
                    items(appsByAuthor, key = { it.id }) { app ->
                        StoreRow(state = state, app = app)
                    }
                }
            }
        }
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
