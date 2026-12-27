package com.ghastlystore.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/** Лента сообщества: посты обычных пользователей, отдельно от официальных новостей. */
@Composable
fun FeedScreen(state: StoreState, contentPadding: PaddingValues) {
    val query = state.feedQuery.trim()
    val visible by remember {
        derivedStateOf {
            val query = state.feedQuery.trim()
            state.feed.filter { post ->
                query.isBlank() ||
                    post.content.contains(query, ignoreCase = true) ||
                    post.username.contains(query, ignoreCase = true)
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(state.tabScrollReset) {
        listState.scrollToItem(0)
    }
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val dark = LocalGhastlyDark.current
    val searchShape = if (glass) RoundedCornerShape(22.dp) else RoundedCornerShape(50)

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .then(if (glass) Modifier.ghastlyRootSurface() else Modifier),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Лента сообщества",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Посты пользователей · без официальных новостей",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (glass) {
                        GhastlyHeaderBubbleButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Обновить ленту",
                            onClick = { state.refreshFeed() }
                        )
                    } else {
                        IconButton(onClick = { state.refreshFeed() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Обновить ленту")
                        }
                    }
                }
                if (glass) {
                    Spacer(Modifier.height(8.dp))
                    GhastlyCompactToggle(
                        options = listOf(AppTab.FEED.shortLabel, AppTab.NEWS.shortLabel),
                        selected = if (state.tab == AppTab.NEWS) 1 else 0,
                        onSelect = { index ->
                            val next = if (index == 1) AppTab.NEWS else AppTab.FEED
                            if (state.tab != next) state.selectTab(next)
                        }
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (glass) Modifier.ghastlyTopGlint(searchShape, dark) else Modifier)
            ) {
                OutlinedTextField(
                    value = state.feedQuery,
                    onValueChange = { state.feedQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = if (glass) searchShape else PillShape,
                    placeholder = { Text("Поиск по постам") },
                    colors = if (glass) {
                        OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ghastlyGlassCardColor(dark),
                            unfocusedContainerColor = ghastlyGlassCardColor(dark),
                            disabledContainerColor = ghastlyGlassCardColor(dark),
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            disabledBorderColor = Color.Transparent
                        )
                    } else {
                        OutlinedTextFieldDefaults.colors()
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                    },
                    trailingIcon = {
                        if (state.feedQuery.isNotBlank()) {
                            IconButton(onClick = { state.feedQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Очистить")
                            }
                        }
                    }
                )
            }
        }

        if (state.feedLoading) {
            item { LoadingRow("Обновляем ленту…") }
        }

        if (!state.feedLoading && state.feed.isNotEmpty()) {
            item {
                Text(
                    text = if (query.isBlank()) {
                        "Публикаций: ${state.feed.size}"
                    } else {
                        "Найдено: ${visible.size}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!state.feedLoading && visible.isEmpty()) {
            item {
                EmptyHint(
                    icon = Icons.Rounded.Forum,
                    title = if (state.feed.isEmpty()) "Пока тихо" else "Ничего не найдено",
                    subtitle = if (state.feed.isEmpty()) {
                        "Станьте первым: откройте профиль → «Посты» → «+ Добавить пост»"
                    } else {
                        "Попробуйте другой запрос или очистите поиск"
                    }
                )
            }
        }

        itemsIndexed(
            items = visible,
            // Стабильный ключ по id: карточки не пересоздаются при перезагрузке ленты.
            key = { _, post -> post.id }
        ) { index, post ->
            ShatterPiece(seed = index * 31 + post.id.hashCode()) {
                PostCard(state = state, post = post)
            }
        }
    }
}

/** Карточка пользовательского поста. Свои посты можно изменить или удалить. */
@Composable
fun PostCard(
    state: StoreState,
    post: Post,
    showAuthor: Boolean = true,
    modifier: Modifier = Modifier
) {
    val mine = post.userId == state.userId
    val author = state.profileForPost(post)
    var menuOpen by remember(post.id) { mutableStateOf(false) }
    var confirmDelete by remember(post.id) { mutableStateOf(false) }
    var warnOpen by remember(post.id) { mutableStateOf(false) }
    var warnText by remember(post.id) { mutableStateOf("") }
    var commentsOpen by remember(post.id) { mutableStateOf(false) }
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current

    GhastlyGlassBox(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        glass = glass
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(if (glass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow)
            .then(
                if (glass) Modifier else Modifier.border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    shape = CardShape
                )
            )
            .padding(14.dp)
    ) {
        if (showAuthor) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(
                    avatarUrl = author?.avatarUrl ?: "",
                    name = post.username,
                    size = 42.dp,
                    shape = author?.shape ?: AvatarShapeKind.COOKIE,
                    spin = author?.rotateAvatarShape == true,
                    avatarFrame = author?.avatarFrame ?: "",
                    avatarAccessory = author?.avatarAccessory ?: "",
                    onClick = { state.openUserProfile(post.username, post.userId) }
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Ник + галочка + бейджи неразрывной группой слева,
                        // растяжка и дата — уже после бейджей.
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = post.username.ifBlank { "Пользователь" },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .springClick {
                                        state.openUserProfile(post.username, post.userId)
                                    }
                            )
                            if (isOwnerName(post.username)) {
                                Spacer(Modifier.width(6.dp))
                                VerifiedBadge(
                                    size = 16.dp,
                                    onClick = { state.showOwnerBadge = true }
                                )
                            }
                            val authorBadges = author?.visibleBadges ?: emptyList()
                            if (authorBadges.isNotEmpty()) {
                                Spacer(Modifier.width(6.dp))
                                BadgesRow(
                                    badges = authorBadges,
                                    size = 16.dp,
                                    max = 2,
                                    onBadgeClick = { state.openBadge(it) }
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = post.date,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                if (mine || state.canModerate) {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Меню поста")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (mine) {
                                DropdownMenuItem(
                                    text = { Text("Изменить") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        menuOpen = false
                                        state.openPostComposer(post)
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(if (mine) "Удалить" else "Удалить (модерация)") },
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
                                    confirmDelete = true
                                }
                            )
                            if (state.canModerate && !mine) {
                                DropdownMenuItem(
                                    text = { Text("Предупредить автора") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.VerifiedUser,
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
            Spacer(Modifier.height(10.dp))
        }

        if (post.content.isNotBlank()) {
            Text(text = post.content, style = MaterialTheme.typography.bodyMedium)
        }

        if (post.hasMedia) {
            Spacer(Modifier.height(10.dp))
            PostMedia(
                url = post.mediaUrl,
                isVideo = post.isVideo,
                height = 210.dp,
                onClick = { openUrl(state.context, post.mediaUrl) }
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LikeButton(
                liked = post.liked,
                count = post.likes,
                onClick = { state.toggleLike(post) },
                compact = true
            )
            CommentPill(
                state = state,
                postId = post.id,
                open = commentsOpen,
                onClick = { commentsOpen = !commentsOpen }
            )
            val reposted = state.isReposted(RepostKind.POST, post.id)
            RepostPill(
                reposted = reposted,
                onClick = {
                    state.toggleRepost(
                        RepostTarget(
                            kind = RepostKind.POST,
                            targetId = post.id,
                            post = post
                        )
                    )
                }
            )
        }
        if (commentsOpen) {
            Spacer(Modifier.height(4.dp))
            CommentSection(
                state = state,
                targetType = "post",
                targetId = post.id,
                ownerId = post.userId,
                targetTitle = "@${post.username}",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }
    }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
            title = { Text(if (mine) "Удалить пост?" else "Удалить пост (модерация)?") },
            text = { Text("Пост исчезнет из ленты и из профиля автора. Это действие нельзя отменить.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        state.deletePost(post)
                    }
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            }
        )
    }

    if (warnOpen) {
        AlertDialog(
            onDismissRequest = { warnOpen = false },
            title = { Text("Предупреждение автору") },
            text = {
                Column {
                    Text(
                        text = "Пользователь ${post.username} получит уведомление в ящик сообщений.",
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
                        state.warnAuthor(post.userId, post.username, warnText)
                        warnOpen = false
                        warnText = ""
                    },
                    enabled = warnText.isNotBlank()
                ) {
                    Text("Отправить")
                }
            },
            dismissButton = {
                TextButton(onClick = { warnOpen = false }) { Text("Отмена") }
            }
        )
    }
}

/** Медиа поста: фото показывается сразу, видео играет прямо в карточке. */
@Composable
fun PostMedia(
    url: String,
    isVideo: Boolean,
    height: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    if (isVideo) {
        InlineVideoPlayer(
            url = url,
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(SmallShape)
        )
    } else {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(SmallShape)
                .springClick(onClick)
        )
    }
}

/** Плашка репоста над публикацией: кто репостнул, подпись и сам контент. */
@Composable
fun RepostTile(
    state: StoreState,
    repost: RepostItem,
    reposterName: String,
    reposterAvatar: String,
    reposterShape: AvatarShapeKind,
    reposterFrame: String = "",
    reposterAccessory: String = "",
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val clickModifier = if (onClick != null) Modifier.springClick(onClick) else Modifier
    val reposter = state.profileForName(reposterName)
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    GhastlyGlassBox(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        glass = glass
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(if (glass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(clickModifier)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(
                avatarUrl = reposterAvatar,
                name = reposterName,
                size = 30.dp,
                shape = reposterShape,
                spin = state.profileForName(reposterName)?.rotateAvatarShape == true,
                avatarFrame = reposterFrame,
                avatarAccessory = reposterAccessory,
                onClick = { state.openUserProfile(reposterName) }
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = reposterName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .springClick { state.openUserProfile(reposterName) }
                        )
                        if (isOwnerName(reposterName)) {
                            Spacer(Modifier.width(6.dp))
                            VerifiedBadge(size = 14.dp, onClick = { state.showOwnerBadge = true })
                        }
                        val reposterBadges = reposter?.visibleBadges ?: emptyList()
                        if (reposterBadges.isNotEmpty()) {
                            Spacer(Modifier.width(6.dp))
                            BadgesRow(
                                badges = reposterBadges,
                                size = 14.dp,
                                max = 2,
                                onBadgeClick = { state.openBadge(it) }
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "репост · ${repost.date}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            Icon(
                Icons.Rounded.Repeat,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }

        if (repost.note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = SmallShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Text(
                    text = "«${repost.note}»",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )

        val review = repost.review
        val post = repost.post
        when {
            review != null -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LabelChip(
                        text = repost.appName.ifBlank { "ОТЗЫВ" }.take(20).uppercase(),
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = review.date,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(6.dp))
                Stars(rating = review.stars.toFloat(), starSize = 14.dp)
                Spacer(Modifier.height(4.dp))
                Text(text = review.text, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "— ${review.author}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                    // Компактная зелёная плашка — строго справа от сердечка.
                    if (review.likedByAuthor) {
                        AuthorLikedBadge()
                    }
                }
            }
            post != null -> {
                if (post.content.isNotBlank()) {
                    Text(text = post.content, style = MaterialTheme.typography.bodyMedium)
                }
                if (post.hasMedia) {
                    Spacer(Modifier.height(8.dp))
                    PostMedia(
                        url = post.mediaUrl,
                        isVideo = post.isVideo,
                        height = 160.dp,
                        onClick = { openUrl(state.context, post.mediaUrl) }
                    )
                }
                Spacer(Modifier.height(6.dp))
                LikeButton(
                    liked = post.liked,
                    count = post.likes,
                    onClick = { state.toggleLike(post) },
                    compact = true
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "— ${post.username}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    }
}

/** Отзыв в листе отзывов: автор, звёзды, текст и кнопка репоста. */
@Composable
fun ReviewTile(
    state: StoreState,
    review: Review,
    onRepost: (() -> Unit)? = null,
    reposted: Boolean = false
) {
    val author = state.profileForName(review.author)
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val reviewShape = RoundedCornerShape(22.dp)
    GhastlyGlassBox(
        modifier = Modifier.fillMaxWidth(),
        shape = reviewShape,
        glass = glass
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(reviewShape)
            .then(
                if (glass) {
                    Modifier
                } else {
                    Modifier.background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.34f)
                            )
                        )
                    )
                }
            )
            .then(
                if (glass) Modifier else Modifier.border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    shape = reviewShape
                )
            )
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(
                avatarUrl = author?.avatarUrl ?: "",
                name = review.author,
                size = 34.dp,
                shape = author?.shape ?: AvatarShapeKind.COOKIE,
                spin = author?.rotateAvatarShape == true,
                avatarFrame = author?.avatarFrame ?: "",
                avatarAccessory = author?.avatarAccessory ?: "",
                onClick = { state.openUserProfile(review.author) }
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = review.author,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .springClick { state.openUserProfile(review.author) }
                    )
                    if (isOwnerName(review.author)) {
                        Spacer(Modifier.width(6.dp))
                        VerifiedBadge(size = 14.dp, onClick = { state.showOwnerBadge = true })
                    }
                    val reviewBadges = author?.visibleBadges ?: emptyList()
                    if (reviewBadges.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        BadgesRow(
                            badges = reviewBadges,
                            size = 14.dp,
                            max = 2,
                            onBadgeClick = { state.openBadge(it) }
                        )
                    }
                    // Растяжка после бейджей: они всегда сразу после ника.
                    Spacer(Modifier.weight(1f))
                }
                Stars(rating = review.stars.toFloat(), starSize = 12.dp)
            }
            Text(
                text = review.date,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(text = review.text, style = MaterialTheme.typography.bodySmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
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
                // Компактная зелёная плашка — строго справа от сердечка.
                if (review.likedByAuthor) {
                    AuthorLikedBadge()
                }
            }
            Spacer(Modifier.weight(1f))
            if (onRepost != null) {
                TextButton(onClick = onRepost, shape = PillShape) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (reposted) "В профиле" else "Репостнуть",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
    }
}

// ------------------------------------------- комментарии в карточке поста

/**
 * Плашка комментариев как в Telegram: иконка, счётчик и до трёх
 * мини-аватарок последних комментаторов. Данные приходят вместе с лентой.
 */
@Composable
private fun CommentPill(
    state: StoreState,
    postId: String,
    open: Boolean,
    onClick: () -> Unit
) {
    val preview = state.commentPreviews[postId]
    val count = preview?.count ?: (state.commentsByTarget["post:$postId"]?.size ?: 0)
    val people = if (open) emptyList() else preview?.latest.orEmpty()
    val accent = MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.onSurfaceVariant
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current

    if (glass) {
        GhastlyGlassSurface(
            shape = PillShape,
            cornerRadiusDp = 18.dp,
            pill = true,
            refraction = false,
            onClick = onClick
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Forum,
                    contentDescription = "Комментарии",
                    modifier = Modifier.size(17.dp),
                    tint = if (open) accent else idle
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = when {
                        open -> "Скрыть"
                        count > 0 -> count.toString()
                        else -> "Комментарии"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (open) accent else idle
                )
                if (people.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    CommenterStack(state = state, people = people)
                }
            }
        }
        return
    }

    Row(
        modifier = Modifier
            .clip(PillShape)
            .background(if (open) accent.copy(alpha = 0.12f) else Color.Transparent)
            .springClick(onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Forum,
            contentDescription = "Комментарии",
            modifier = Modifier.size(17.dp),
            tint = if (open) accent else idle
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = when {
                open -> "Скрыть"
                count > 0 -> count.toString()
                else -> "Комментарии"
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (open) accent else idle
        )
        if (people.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            CommenterStack(state = state, people = people)
        }
    }
}

/** Мини-аватарки: 20.dp, нахлёст 6.dp, кольцо цвета карточки. */
@Composable
private fun CommenterStack(
    state: StoreState,
    people: List<Comment>,
    size: Dp = 20.dp,
    overlap: Dp = 6.dp
) {
    val shown = people.take(3)
    if (shown.isEmpty()) return
    val step = size - overlap
    val ring = MaterialTheme.colorScheme.surfaceContainerLow

    Box(
        modifier = Modifier
            .width(step * (shown.size - 1) + size)
            .height(size)
    ) {
        // Справа налево: левая аватарка перекрывает соседнюю, как в Telegram.
        for (index in shown.lastIndex downTo 0) {
            val comment = shown[index]
            val author = state.profileForName(comment.username)
            Box(
                modifier = Modifier
                    .offset(x = step * index)
                    .size(size)
                    .background(ring, CircleShape)
                    .padding(1.5.dp)
                    .clip(CircleShape)
            ) {
                UserAvatar(
                    avatarUrl = author?.avatarUrl ?: "",
                    name = comment.username.ifBlank { "?" },
                    size = size - 3.dp,
                    shape = author?.shape ?: AvatarShapeKind.COOKIE,
                    spin = false,
                    avatarFrame = author?.avatarFrame ?: "",
                    avatarAccessory = author?.avatarAccessory ?: ""
                )
            }
        }
    }
}

/** Компактная кнопка репоста: в одну линию с лайком и комментариями. */
@Composable
private fun RepostPill(reposted: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.onSurfaceVariant
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current

    if (glass) {
        GhastlyGlassSurface(
            shape = PillShape,
            cornerRadiusDp = 18.dp,
            pill = true,
            refraction = false,
            onClick = onClick
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Repeat,
                    contentDescription = "Репост",
                    modifier = Modifier.size(17.dp),
                    tint = if (reposted) accent else idle
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (reposted) "В профиле" else "Репост",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (reposted) accent else idle
                )
            }
        }
        return
    }

    Row(
        modifier = Modifier
            .clip(PillShape)
            .background(if (reposted) accent.copy(alpha = 0.12f) else Color.Transparent)
            .springClick(onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Repeat,
            contentDescription = "Репост",
            modifier = Modifier.size(17.dp),
            tint = if (reposted) accent else idle
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = if (reposted) "В профиле" else "Репост",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (reposted) accent else idle
        )
    }
}
