package com.ghastlystore.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Эмодзи-реакции в пилюле над сообщением. */
private val CHAT_REACTIONS = listOf("👀", "🔥", "🎉", "👍", "❤️", "😂")

/**
 * Личный диалог в стиле Telegram:
 * плавающие пузырьки «Назад» и «Три точки», закреп сверху,
 * бабблы с хвостиками, цитаты ответов, двойные галочки и реакции.
 */
@Composable
fun ChatScreen(state: StoreState) {
    // Ранний return внутри composable ломает стек групп композиции,
    // поэтому вместо `?: return` — обычное ветвление.
    val peer = state.dialogTarget
    if (peer != null) {
        ChatDialogContent(state = state, peer = peer)
    }
}

@Composable
private fun ChatDialogContent(state: StoreState, peer: Profile) {
    val myId = state.userId
    val listState = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    val entries = remember(state.messages) { buildChatEntries(state.messages) }
    var selected by remember(peer.id) { mutableStateOf<DirectMessage?>(null) }

    LaunchedEffect(peer.id) {
        while (true) {
            try {
                state.loadMessages()
            } catch (e: Exception) {
                // тихо: сеть может моргнуть, следующая попытка через 4 секунды
            }
            delay(4000)
        }
    }

    LaunchedEffect(state.messages.size) {
        if (entries.isNotEmpty()) {
            listState.animateScrollToItem(entries.lastIndex)
        }
    }

    LaunchedEffect(state.messageError) {
        state.messageError?.let { snackbar.showSnackbar(it) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = { ChatTopBar(state = state, peer = peer) },
            bottomBar = { ChatInputBar(state = state, peer = peer) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (entries.isEmpty()) {
                    ChatEmptyHint()
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 10.dp,
                            bottom = 14.dp
                        )
                    ) {
                        items(entries, key = { it.key }) { entry ->
                            val message = entry.message
                            if (message == null) {
                                DayDivider(label = entry.dayLabel.orEmpty())
                            } else {
                                ShatterPiece(seed = message.id.hashCode()) {
                                    ChatMessageRow(
                                        state = state,
                                        message = message,
                                        mine = message.senderId == myId,
                                        peer = peer,
                                        lastInSeries = entry.lastInSeries,
                                        onSelect = { selected = message }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Меню сообщения: затемнение, пилюля реакций над бабблом и действия под ним.
        selected?.let { message ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .springClick { selected = null },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .springClick { },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ReactionPill(
                        selectedEmoji = state.chatReactions[message.id],
                        onPick = { emoji ->
                            state.setChatReaction(message, emoji)
                            selected = null
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    MessageOverlayBubble(state = state, message = message, mine = message.senderId == myId)
                    Spacer(Modifier.height(12.dp))
                    MessageActionPanel(
                        message = message,
                        onReply = {
                            state.replyTo(message)
                            selected = null
                        },
                        onCopy = { state.copyChatText(message.body) },
                        onPin = {
                            state.pinChatMessage(message)
                            selected = null
                        },
                        onDelete = {
                            state.deleteChatMessage(message)
                            selected = null
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatEmptyHint() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.ChatBubbleOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(44.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Пока ни одного сообщения",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Отправьте одно приветствие — переписка откроется после ответа.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** Аватарка с зелёным кружком онлайна в правом нижнем углу. */
@Composable
fun PresenceAvatar(peer: Profile?, name: String, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Box(contentAlignment = Alignment.BottomEnd) {
        UserAvatar(
            avatarUrl = peer?.avatarUrl ?: "",
            name = name,
            size = size,
            shape = peer?.shape ?: AvatarShapeKind.COOKIE,
            spin = peer?.rotateAvatarShape == true,
            ghostFrame = peer?.ghostFrame == true &&
                peer.badges.contains(BadgeKind.CREATOR) &&
                peer.isOwner,
            onClick = onClick
        )
        if (peer?.isOnline() == true) {
            Box(
                modifier = Modifier
                    .offset(x = 1.dp, y = 1.dp)
                    .size(size * 0.28f)
                    .clip(CircleShape)
                    .background(Color(0xFF22C55E))
                    .border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
private fun ChatTopBar(state: StoreState, peer: Profile) {
    val badges = peer.visibleBadges
    val online = peer.isOnline()
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PinnedBackBubble(onClick = { state.closeChat() })
                Spacer(Modifier.width(6.dp))
                PresenceAvatar(
                    peer = peer,
                    name = peer.displayName,
                    size = 42.dp,
                    onClick = { state.openUserProfile(peer.username, peer.id) }
                )
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .springClick { state.openUserProfile(peer.username, peer.id) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = peer.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (peer.isOwner) {
                            Spacer(Modifier.width(5.dp))
                            VerifiedBadge(size = 15.dp, onClick = { state.showOwnerBadge = true })
                        }
                        if (badges.isNotEmpty()) {
                            Spacer(Modifier.width(5.dp))
                            BadgesRow(
                                badges = badges,
                                size = 16.dp,
                                onBadgeClick = { state.openBadge(it) }
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = when {
                            state.messagesLoading && state.messages.isEmpty() -> "загружаем переписку…"
                            online -> "в сети"
                            else -> peer.presenceText()
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (online) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (online) Color(0xFF22C55E) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(4.dp))
                Box {
                    ExpressiveIconBubble(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "Действия диалога",
                        onClick = { menuOpen = true }
                    )
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        DropdownMenuItem(
                            text = { Text("Обновить переписку") },
                            onClick = {
                                menuOpen = false
                                state.refreshMessages()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Поиск по сообщениям") },
                            onClick = {
                                menuOpen = false
                                state.closeChat()
                                state.openChatSearch()
                            }
                        )
                        if (state.chatPinned != null) {
                            DropdownMenuItem(
                                text = { Text("Открепить сообщение") },
                                onClick = {
                                    menuOpen = false
                                    state.pinChatMessage(null)
                                }
                            )
                        }
                    }
                }
            }

            // Закреплённое сообщение — полоской под шапкой.
            state.chatPinned?.let { pinned ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = pinned.body.ifBlank { "фото" },
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .springClick { state.pinChatMessage(null) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Открепить",
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayDivider(label: String) {
    // Без раннего return: пустая метка просто не рисуется.
    if (label.isNotBlank()) DayDividerContent(label = label)
}

@Composable
private fun DayDividerContent(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun ChatMessageRow(
    state: StoreState,
    message: DirectMessage,
    mine: Boolean,
    peer: Profile,
    lastInSeries: Boolean,
    onSelect: () -> Unit
) {
    // Плавное появление новых сообщений: лёгкий подъём, масштаб и фейд.
    val appears = remember(message.id) {
        MutableTransitionState(false).apply { targetState = true }
    }
    val reaction = state.chatReactions[message.id]
    AnimatedVisibility(
        visibleState = appears,
        enter = fadeIn(tween(180)) +
            slideInVertically(tween(240)) { it / 3 } +
            scaleIn(tween(220), initialScale = 0.94f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
        ) {
            if (!mine) {
                if (lastInSeries) {
                    PresenceAvatar(
                        peer = peer,
                        name = peer.displayName,
                        size = 28.dp,
                        onClick = { state.openUserProfile(peer.username, peer.id) }
                    )
                } else {
                    Spacer(Modifier.size(28.dp))
                }
                Spacer(Modifier.width(6.dp))
            }

            // Асимметричные баблы: большой внешний радиус, аккуратный хвостик
            // со стороны отправителя. Формы и прозрачность следуют стилю UI.
            val corner = when (state.uiStyle) {
                UiStyle.MD3 -> 22.dp
                UiStyle.GLASS -> 20.dp
                UiStyle.EXPRESSIVE -> 28.dp
            }
            val tail = when (state.uiStyle) {
                UiStyle.MD3 -> 7.dp
                UiStyle.GLASS -> 6.dp
                UiStyle.EXPRESSIVE -> 11.dp
            }
            val shape = if (mine) {
                RoundedCornerShape(corner, corner, tail, corner)
            } else {
                RoundedCornerShape(corner, corner, corner, tail)
            }
            val container = if (mine) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            }
            val accent = if (mine) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val brush = when (state.uiStyle) {
                UiStyle.MD3 -> Brush.linearGradient(
                    listOf(container, container.copy(alpha = 0.88f))
                )
                UiStyle.GLASS -> Brush.linearGradient(
                    listOf(
                        container.copy(alpha = 0.76f),
                        accent.copy(alpha = 0.52f)
                    )
                )
                UiStyle.EXPRESSIVE -> Brush.linearGradient(
                    listOf(container, accent.copy(alpha = 0.78f))
                )
            }

            Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                Surface(
                    shape = shape,
                    color = Color.Transparent,
                    contentColor = if (mine) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    border = if (state.uiStyle == UiStyle.GLASS) {
                        BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    } else {
                        null
                    },
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .springClick(onSelect)
                ) {
                    Box(modifier = Modifier.background(brush)) {
                        Column(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                        ) {
                            state.chatReplyQuotes[message.id]?.let { quote ->
                                ReplyQuote(text = quote)
                                Spacer(Modifier.height(6.dp))
                            }
                            if (message.hasMedia) {
                                AsyncImage(
                                    model = message.mediaUrl,
                                    contentDescription = "Фото в сообщении",
                                    modifier = Modifier
                                        .widthIn(max = 230.dp)
                                        .heightIn(max = 260.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                                if (message.body.isNotBlank()) Spacer(Modifier.height(6.dp))
                            }
                            if (message.body.isNotBlank()) {
                                Text(
                                    text = message.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    letterSpacing = 0.1.sp
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Row(
                                modifier = Modifier.align(Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = timeLabel(message),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (mine) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                                    }
                                )
                                if (mine) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.DoneAll,
                                        contentDescription = "Доставлено",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                if (reaction != null) {
                    ReactionBadge(emoji = reaction)
                }
            }
        }
    }
}

/** Цитата ответа внутри баббла. */
@Composable
private fun ReplyQuote(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.10f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(26.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
        )
    }
}

@Composable
private fun ReactionBadge(emoji: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.padding(top = 2.dp)
    ) {
        Text(
            text = emoji,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

/** Пилюля реакций над сообщением. */
@Composable
private fun ReactionPill(selectedEmoji: String?, onPick: (String) -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CHAT_REACTIONS.forEach { emoji ->
                val active = emoji == selectedEmoji
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            else Color.Transparent
                        )
                        .springClick { onPick(emoji) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(text = emoji, fontSize = 20.sp)
                }
            }
        }
    }
}

/** Увеличенный баббл выбранного сообщения по центру экрана. */
@Composable
private fun MessageOverlayBubble(state: StoreState, message: DirectMessage, mine: Boolean) {
    val container = if (mine) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = container,
        contentColor = if (mine) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
        modifier = Modifier.widthIn(max = 300.dp)
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            if (message.hasMedia) {
                AsyncImage(
                    model = message.mediaUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .widthIn(max = 220.dp)
                        .heightIn(max = 220.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
                if (message.body.isNotBlank()) Spacer(Modifier.height(6.dp))
            }
            if (message.body.isNotBlank()) {
                Text(text = message.body, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = timeLabel(message),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

/** Действия под сообщением: Ответить, Копировать, Закрепить, Удалить. */
@Composable
private fun MessageActionPanel(
    message: DirectMessage,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onPin: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActionButton(
                icon = Icons.Rounded.Reply,
                label = "Ответить",
                enabled = true,
                onClick = onReply
            )
            ActionButton(
                icon = Icons.Rounded.ContentCopy,
                label = "Копировать",
                enabled = message.body.isNotBlank(),
                onClick = onCopy
            )
            ActionButton(
                icon = Icons.Rounded.PushPin,
                label = "Закрепить",
                enabled = true,
                onClick = onPin
            )
            ActionButton(
                icon = Icons.Rounded.Delete,
                label = "Удалить",
                enabled = true,
                tint = MaterialTheme.colorScheme.error,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .springClick { if (enabled) onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .widthIn(min = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) tint else tint.copy(alpha = 0.35f),
            maxLines = 1
        )
    }
}

/** Плашка ожидания ответа вместо поля ввода после первого приветствия. */
@Composable
private fun AwaitingReplyPlate(peer: Profile) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "Ждём ответа ${peer.displayName}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Переписка откроется сразу после ответа",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Аккуратная капсула ввода: ответ-цитата, реакции, фото и отправка. */
@Composable
private fun ChatInputBar(state: StoreState, peer: Profile) {
    var draft by remember(peer.id) { mutableStateOf("") }
    val pickPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) state.sendImage(uri)
    }
    val locked = state.chatIsLocked()
    val canSend = draft.isNotBlank() && !state.messagesSending && !locked

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .navigationBarsPadding()
            .imePadding()
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        state.chatReplyTo?.let { reply ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Ответ ${reply.senderName}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = reply.body.ifBlank { "фото" },
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .springClick { state.replyTo(null) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Отменить ответ",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (locked) {
            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                AwaitingReplyPlate(peer = peer)
            }
        } else {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuickChip("👍") { draft = appendEmoji(draft, "👍") }
            QuickChip("❤️") { draft = appendEmoji(draft, "❤️") }
            QuickChip("😂") { draft = appendEmoji(draft, "😂") }
            QuickChip("🔥") { draft = appendEmoji(draft, "🔥") }
            QuickChip("Привет!") { draft = appendText(draft, "Привет!") }
            QuickChip("Как дела?") { draft = appendText(draft, "Как дела?") }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(46.dp)
                    .springClick {
                        if (!state.messageUploading) pickPhoto.launch("image/*")
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (state.messageUploading) {
                        CircularProgressIndicator(
                            progress = { state.messageUploadProgress / 100f },
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = "Отправить фото",
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            TextField(
                value = draft,
                onValueChange = { if (it.length <= 1000) draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Написать…") },
                shape = CircleShape,
                maxLines = 4,
                enabled = !state.messagesSending,
                textStyle = MaterialTheme.typography.bodyMedium,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                )
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = if (canSend) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                contentColor = if (canSend) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .size(48.dp)
                    .springClick {
                        if (canSend) {
                            state.sendMessage(draft)
                            draft = ""
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (state.messagesSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = "Отправить",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (state.messageUploading) {
            LinearProgressIndicator(
                progress = { state.messageUploadProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }
        }
    }
}

@Composable
private fun QuickChip(label: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.springClick(onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 12.sp,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

private fun appendEmoji(current: String, emoji: String): String =
    if (current.isBlank()) emoji else "$current $emoji"

private fun appendText(current: String, text: String): String =
    if (current.isBlank()) text else "$current $text"

/**
 * Мессенджер: список чатов как в Telegram (аватарка, ник, время,
 * превью, непрочитанные) и поиск по людям и словам в сообщениях.
 */
@Composable
fun DialogsScreen(state: StoreState, contentPadding: PaddingValues = PaddingValues()) {
    LaunchedEffect(Unit) {
        if (!state.dialogsLoading) state.refreshDialogs()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Мессенджер",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (state.chatSearchOpen) {
                        "Поиск по людям и сообщениям"
                    } else {
                        "Личные переписки с сообществом"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ExpressiveIconBubble(
                icon = if (state.chatSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                contentDescription = "Поиск",
                onClick = {
                    if (state.chatSearchOpen) state.closeChatSearch() else state.openChatSearch()
                }
            )
            Spacer(Modifier.width(6.dp))
            ExpressiveIconBubble(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Обновить диалоги",
                onClick = { state.refreshDialogs() }
            )
        }

        // Никаких ранних return внутри Column: он ломает стек групп
        // композиции и приложение падает. Только ветвление if / else.
        if (state.chatSearchOpen) {
            ChatSearchPanel(state = state)
        } else if (state.dialogsLoading && state.dialogs.isEmpty()) {
            LoadingRow("Загружаем диалоги…")
        } else if (state.dialogs.isEmpty()) {
            EmptyHint(
                icon = Icons.Rounded.Forum,
                title = "Диалогов пока нет",
                subtitle = "Откройте чужой профиль и нажмите «Написать», " +
                    "чтобы начать переписку."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(state.dialogs, key = { it.peerId }) { dialog ->
                    val peer = state.dialogProfile(dialog)
                    DialogRow(
                        dialog = dialog,
                        peer = peer,
                        unread = state.chatUnread[dialog.peerId] ?: 0,
                        onBadgeClick = { state.openBadge(it) },
                        onOpenProfile = {
                            if (peer != null) {
                                state.openUserProfile(peer.username, peer.id)
                            } else {
                                state.openUserProfile(dialog.peerName)
                            }
                        },
                        onClick = {
                            if (peer != null) {
                                state.openChat(peer)
                            } else {
                                state.openChatByName(dialog.peerName)
                            }
                        }
                    )
                }
            }
        }
    }
}

/** Поиск: люди по @username и найденные сообщения. */
@Composable
private fun ChatSearchPanel(state: StoreState) {
    Column(modifier = Modifier.fillMaxSize()) {
        TextField(
            value = state.chatSearchQuery,
            onValueChange = { state.searchChats(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text("Ник или слово из переписки") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )
        Spacer(Modifier.height(10.dp))

        // Ветвление без return: ранний выход из Column разваливает группы.
        if (state.chatSearchBusy) {
            LoadingRow("Ищем…")
        } else if (state.chatSearchQuery.trim().length < 2) {
            EmptyHint(
                icon = Icons.Rounded.Search,
                title = "Начните вводить",
                subtitle = "Минимум 2 символа: ник без @ или слово из сообщений."
            )
        } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (state.chatFoundPeople.isNotEmpty()) {
                item {
                    Text(
                        text = "Люди",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 2.dp)
                    )
                }
                items(state.chatFoundPeople, key = { "p-${it.id}" }) { person ->
                    PersonResultRow(
                        person = person,
                        onClick = {
                            state.closeChatSearch()
                            state.openChat(person)
                        }
                    )
                }
            }
            if (state.chatFoundMessages.isNotEmpty()) {
                item {
                    Text(
                        text = "Сообщения",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp, top = 10.dp, bottom = 2.dp)
                    )
                }
                items(state.chatFoundMessages, key = { "m-${it.id}" }) { message ->
                    val peerId = if (message.senderId == state.userId) {
                        message.recipientId
                    } else {
                        message.senderId
                    }
                    val peerName = if (message.senderId == state.userId) {
                        message.recipientName
                    } else {
                        message.senderName
                    }
                    MessageResultRow(
                        message = message,
                        onClick = {
                            state.closeChatSearch()
                            val cached = state.profileById(peerId)
                            if (cached != null) {
                                state.openChat(cached)
                            } else {
                                state.openChatByName(peerName)
                            }
                        }
                    )
                }
            }
            if (state.chatFoundPeople.isEmpty() && state.chatFoundMessages.isEmpty()) {
                item {
                    Text(
                        text = "Никого и ничего не нашли",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun PersonResultRow(person: Profile, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .springClick(onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PresenceAvatar(peer = person, name = person.displayName, size = 42.dp, onClick = onClick)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = person.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = person.presenceText(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (person.isOnline()) Color(0xFF22C55E)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MessageResultRow(message: DirectMessage, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .springClick(onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = message.senderName.ifBlank { "Сообщение" },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = message.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = message.body.ifBlank { "фото" },
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DialogRow(
    dialog: DialogSummary,
    peer: Profile?,
    unread: Int,
    onBadgeClick: (BadgeKind) -> Unit,
    onOpenProfile: () -> Unit,
    onClick: () -> Unit
) {
    val badges = peer?.visibleBadges ?: emptyList()
    val online = peer?.isOnline() == true
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .springClick(onClick),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PresenceAvatar(
                peer = peer,
                name = dialog.peerName,
                size = 52.dp,
                onClick = onOpenProfile
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dialog.peerName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .springClick(onOpenProfile)
                    )
                    if (isOwnerName(dialog.peerName)) {
                        Spacer(Modifier.width(5.dp))
                        VerifiedBadge(size = 14.dp, onClick = { })
                    }
                    if (badges.isNotEmpty()) {
                        Spacer(Modifier.width(5.dp))
                        BadgesRow(
                            badges = badges,
                            size = 16.dp,
                            onBadgeClick = onBadgeClick
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = when {
                            online -> "в сети"
                            dialog.lastText.isBlank() -> "фото"
                            else -> (if (dialog.outbound) "Вы: " else "") + dialog.lastText
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (online) Color(0xFF22C55E)
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = dialog.lastDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unread > 0) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (unread > 0) {
                    Spacer(Modifier.height(3.dp))
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                        Text(
                            text = unread.coerceAtMost(99).toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------- группировка

private data class ChatEntry(
    val key: String,
    val dayLabel: String? = null,
    val message: DirectMessage? = null,
    val lastInSeries: Boolean = false
)

private fun buildChatEntries(messages: List<DirectMessage>): List<ChatEntry> {
    val entries = ArrayList<ChatEntry>(messages.size + 4)
    var currentDay = ""
    messages.forEachIndexed { index, message ->
        val day = messageDayKey(message)
        if (day != currentDay) {
            currentDay = day
            entries.add(
                ChatEntry(
                    key = "day-$day-$index",
                    dayLabel = messageDayLabel(message)
                )
            )
        }
        val next = messages.getOrNull(index + 1)
        val lastInSeries = next == null ||
            next.senderId != message.senderId ||
            messageDayKey(next) != day
        entries.add(
            ChatEntry(
                key = "msg-${message.id}",
                message = message,
                lastInSeries = lastInSeries
            )
        )
    }
    return entries
}

private fun messageDayKey(message: DirectMessage): String {
    val created = message.createdAt.trim()
    if (created.length >= 10) return created.take(10)
    return message.date.substringBefore(" ·").trim().ifBlank { "today" }
}

private fun messageDayLabel(message: DirectMessage): String {
    val key = messageDayKey(message)
    if (key == "today") return "Сегодня"
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    if (key == today) return "Сегодня"
    val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        .format(Date(System.currentTimeMillis() - 86_400_000L))
    if (key == yesterday) return "Вчера"
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(key)
        if (parsed != null) {
            SimpleDateFormat("d MMMM", Locale.getDefault()).format(parsed)
        } else {
            key
        }
    } catch (e: Exception) {
        key
    }
}

private fun timeLabel(message: DirectMessage): String {
    val time = message.date.substringAfter(" · ", "").trim()
    return time.ifBlank { message.date }.ifBlank { "только что" }
}
