package com.ghastlystore.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Экран личного диалога в стиле Pixel / Material You.
 * Сообщения подгружаются автоматически каждые 4 секунды,
 * сверху — ник и бейджи собеседника.
 */
@Composable
fun ChatScreen(state: StoreState) {
    val peer = state.dialogTarget ?: return
    val myId = state.userId
    val listState = rememberLazyListState()
    var draft by remember(peer.id) { mutableStateOf("") }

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
        val last = state.messages.lastIndex
        if (last >= 0) listState.animateScrollToItem(last)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            ChatTopBar(state = state, peer = peer)

            Box(modifier = Modifier.weight(1f)) {
                if (state.messages.isEmpty()) {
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
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(state.messages, key = { it.id }) { message ->
                            MessageBubble(message = message, mine = message.senderId == myId)
                        }
                    }
                }

                state.messageError?.let { error ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(12.dp),
                        shape = SmallShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 1000) draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Сообщение…") },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                    enabled = !state.messagesSending
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = if (draft.isBlank() || state.messagesSending) {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = if (draft.isBlank() || state.messagesSending) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .springClick {
                            if (draft.isNotBlank() && !state.messagesSending) {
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
        }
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
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { state.closeChat() }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
            }
            CookieAvatar(
                imageUrl = peer.avatarUrl,
                name = peer.displayName,
                size = 40.dp,
                shape = peer.shape,
                spin = false,
                ghostFrame = peer.ghostFrame &&
                    peer.badges.contains(BadgeKind.CREATOR) &&
                    peer.isOwner
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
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
                }
                if (badges.isNotEmpty()) {
                    Spacer(Modifier.height(3.dp))
                    BadgesRow(
                        badges = badges,
                        size = 17.dp,
                        onBadgeClick = { state.openBadge(it) }
                    )
                } else {
                    Text(
                        text = "личный диалог",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: DirectMessage, mine: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = if (mine) {
                RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
            } else {
                RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
            },
            color = if (mine) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = if (mine) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.fillMaxWidth(0.82f)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(
                    text = message.body,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = message.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (mine) {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    },
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

/**
 * Список личных диалогов: последний собеседник, превью сообщения и время.
 */
@Composable
fun DialogsScreen(state: StoreState) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { state.closeDialogs() }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
                }
                Icon(
                    imageVector = Icons.Rounded.Forum,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Диалоги",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { state.refreshDialogs() }) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = "Обновить"
                    )
                }
            }

            if (state.dialogsLoading && state.dialogs.isEmpty()) {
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.dialogs, key = { it.peerId }) { dialog ->
                        val peer = state.dialogProfile(dialog)
                        DialogRow(
                            dialog = dialog,
                            peer = peer,
                            onBadgeClick = { state.openBadge(it) },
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
}

@Composable
private fun DialogRow(
    dialog: DialogSummary,
    peer: Profile?,
    onBadgeClick: (BadgeKind) -> Unit,
    onClick: () -> Unit
) {
    val badges = peer?.visibleBadges ?: emptyList()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .springClick(onClick),
        shape = SmallShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CookieAvatar(
                imageUrl = peer?.avatarUrl ?: "",
                name = dialog.peerName,
                size = 46.dp,
                shape = peer?.shape ?: AvatarShapeKind.COOKIE,
                spin = false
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
                        modifier = Modifier.weight(1f, fill = false)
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
                    text = (if (dialog.outbound) "Вы: " else "") + dialog.lastText,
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
