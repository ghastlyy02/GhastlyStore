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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Личный диалог в стиле Material You:
 * шапка с аватаркой и ником, группировка сообщений по дням,
 * бабблы с мини-аватаркой у последнего сообщения серии и
 * капсула ввода с быстрыми реакциями и отправкой фото.
 */
@Composable
fun ChatScreen(state: StoreState) {
    val peer = state.dialogTarget ?: return
    val myId = state.userId
    val listState = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    val entries = remember(state.messages) { buildChatEntries(state.messages) }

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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                            ChatMessageRow(
                                state = state,
                                message = message,
                                mine = message.senderId == myId,
                                peer = peer,
                                lastInSeries = entry.lastInSeries
                            )
                        }
                    }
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
            text = "Напишите первым — сообщение появится у собеседника.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun ChatTopBar(state: StoreState, peer: Profile) {
    val badges = peer.visibleBadges
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { state.closeChat() }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
            }
            UserAvatar(
                avatarUrl = peer.avatarUrl,
                name = peer.displayName,
                size = 42.dp,
                shape = peer.shape,
                spin = peer.rotateAvatarShape == true,
                ghostFrame = peer.ghostFrame &&
                    peer.badges.contains(BadgeKind.CREATOR) &&
                    peer.isOwner,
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
                        Spacer(Modifier.width(3.dp))
                        VerifiedBadge(size = 15.dp, onClick = { state.showOwnerBadge = true })
                    }
                    if (badges.isNotEmpty()) {
                        Spacer(Modifier.width(4.dp))
                        BadgesRow(
                            badges = badges,
                            size = 16.dp,
                            onBadgeClick = { state.openBadge(it) }
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (state.messagesLoading && state.messages.isEmpty()) {
                            "загружаем переписку…"
                        } else {
                            "личный диалог"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state.streakDays > 0) {
                        Spacer(Modifier.width(6.dp))
                        StreakChip(days = state.streakDays) { state.openStreak() }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakChip(days: Int, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .height(19.dp)
            .springClick(onClick),
        shape = PillShape,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.LocalFireDepartment,
                contentDescription = "Серия",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(11.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = "$days",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun DayDivider(label: String) {
    if (label.isBlank()) return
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
    lastInSeries: Boolean
) {
    // Плавное появление новых сообщений: лёгкий подъём, масштаб и фейд.
    val appears = remember(message.id) {
        MutableTransitionState(false).apply { targetState = true }
    }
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
                    UserAvatar(
                        avatarUrl = peer.avatarUrl,
                        name = peer.displayName,
                        size = 28.dp,
                        shape = peer.shape,
                        spin = peer.rotateAvatarShape == true,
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
                modifier = Modifier.widthIn(max = 300.dp)
            ) {
                Box(modifier = Modifier.background(brush)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                    ) {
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
                        Text(
                            text = timeLabel(message),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (mine) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                            },
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }
        }
    }
}

/** Аккуратная капсула ввода: быстрые реакции, фото и отправка. */
@Composable
private fun ChatInputBar(state: StoreState, peer: Profile) {
    var draft by remember(peer.id) { mutableStateOf("") }
    val pickPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) state.sendImage(uri)
    }
    val canSend = draft.isNotBlank() && !state.messagesSending

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .navigationBarsPadding()
            .imePadding()
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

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
 * Список диалогов. Используется как вкладка «Чаты» в нижней навигации.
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
                    text = "Чаты",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Личные переписки с сообществом",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { state.refreshDialogs() }) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Обновить диалоги"
                )
            }
        }

        when {
            state.dialogsLoading && state.dialogs.isEmpty() ->
                LoadingRow("Загружаем диалоги…")

            state.dialogs.isEmpty() -> EmptyHint(
                icon = Icons.Rounded.Forum,
                title = "Диалогов пока нет",
                subtitle = "Откройте чужой профиль и нажмите «Написать», " +
                    "чтобы начать переписку."
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(state.dialogs, key = { it.peerId }) { dialog ->
                    val peer = state.dialogProfile(dialog)
                    DialogRow(
                        dialog = dialog,
                        peer = peer,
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

@Composable
private fun DialogRow(
    dialog: DialogSummary,
    peer: Profile?,
    onBadgeClick: (BadgeKind) -> Unit,
    onOpenProfile: () -> Unit,
    onClick: () -> Unit
) {
    val badges = peer?.visibleBadges ?: emptyList()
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
            UserAvatar(
                avatarUrl = peer?.avatarUrl ?: "",
                name = dialog.peerName,
                size = 46.dp,
                shape = peer?.shape ?: AvatarShapeKind.COOKIE,
                spin = peer?.rotateAvatarShape == true,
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
                        Spacer(Modifier.width(3.dp))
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
                Text(
                    text = if (dialog.lastText.isBlank()) "фото" else {
                        (if (dialog.outbound) "Вы: " else "") + dialog.lastText
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = dialog.lastDate,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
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
