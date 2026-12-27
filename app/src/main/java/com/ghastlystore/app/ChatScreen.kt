package com.ghastlystore.app

import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Авторские векторные реакции в пилюле над сообщением. */
private data class ChatReactionSpec(val id: String, val label: String)

private val BASE_CHAT_REACTIONS = listOf(
    ChatReactionSpec("fire", "Огонёк"),
    ChatReactionSpec("heart", "Сердце"),
    ChatReactionSpec("bolt", "Молния"),
    ChatReactionSpec("star", "Звезда"),
    ChatReactionSpec("laugh", "Смех"),
    ChatReactionSpec("like", "Палец вверх")
)

private val NY_CHAT_REACTIONS = listOf(
    ChatReactionSpec("candy", "Новогодний леденец"),
    ChatReactionSpec("snowflake", "Снежинка"),
    ChatReactionSpec("tree", "Ёлочка"),
    ChatReactionSpec("gift", "Подарок")
)

/** В период Новогоднего ивента (декабрь и первая половина января) добавляем зимние реакции. */
private fun isNewYearEventPeriod(): Boolean {
    val today = LocalDate.now()
    return today.monthValue == 12 || (today.monthValue == 1 && today.dayOfMonth <= 14)
}

private fun chatReactionsForNow(): List<ChatReactionSpec> =
    if (isNewYearEventPeriod()) BASE_CHAT_REACTIONS + NY_CHAT_REACTIONS else BASE_CHAT_REACTIONS

/** Совместимость со старыми эмодзи-реакциями. */
private fun normalizeReactionId(raw: String): String = when (raw.trim()) {
    "🔥" -> "fire"
    "❤️", "❤" -> "heart"
    "⚡", "⚡️" -> "bolt"
    "⭐", "🌟" -> "star"
    "😂", "🤣" -> "laugh"
    "👍", "👏" -> "like"
    "🍭" -> "candy"
    "❄️", "❄" -> "snowflake"
    "🎄" -> "tree"
    "🎁" -> "gift"
    else -> raw.trim()
}

/** Содержимое служебного сообщения подарка в ЛС. */
private data class GiftChatPayload(
    val giftId: String,
    val giftName: String,
    val senderName: String,
    val timestamp: String,
    val comment: String
)

private fun parseGiftMessage(body: String): GiftChatPayload? {
    if (!body.startsWith("GIFT_MSG|")) return null
    val parts = body.split("|", limit = 6)
    if (parts.size < 5) return null
    val giftId = parts[1].trim()
    if (giftId.isBlank()) return null
    return GiftChatPayload(
        giftId = giftId,
        giftName = parts[2].trim().ifBlank { "Подарок" },
        senderName = parts[3].trim().ifBlank { "Друг" },
        timestamp = parts[4].trim(),
        comment = parts.getOrNull(5)?.trim().orEmpty()
    )
}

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
    var selectedRect by remember(peer.id) { mutableStateOf<Rect?>(null) }
    var openedGift by remember(peer.id) { mutableStateOf<GiftChatPayload?>(null) }
    val context = LocalContext.current
    val giftPrefs = remember(context) {
        context.getSharedPreferences("ghastly_chat_seen_gifts", Context.MODE_PRIVATE)
    }
    var confettiKey by remember(peer.id) { mutableStateOf<String?>(null) }
    // Точные координаты каждого пузырька в корневых координатах: меню и
    // реакции появляются ровно над/под сообщением, не сдвигая его в центр.
    val bubbleBounds = remember(peer.id) { HashMap<String, Rect>() }
    val overlayActive = selected != null
    val blurRadius by animateDpAsState(
        targetValue = if (overlayActive) 14.dp else 0.dp,
        animationSpec = tween(180),
        label = "chatBlur"
    )
    val dimAlpha by animateFloatAsState(
        targetValue = if (overlayActive) 0.42f else 0f,
        animationSpec = tween(180),
        label = "chatDim"
    )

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

    // Первое открытие чата с непросмотренным входящим подарком — салют.
    LaunchedEffect(state.messages) {
        val giftMessage = state.messages.lastOrNull { message ->
            message.senderId != myId && parseGiftMessage(message.body) != null
        } ?: return@LaunchedEffect
        val payload = parseGiftMessage(giftMessage.body) ?: return@LaunchedEffect
        val key = giftMessage.id.ifBlank { "gift:${payload.giftId}:${payload.timestamp}" }
        val seen = giftPrefs.getStringSet("seen", emptySet()).orEmpty().toMutableSet()
        if (key !in seen) {
            seen += key
            giftPrefs.edit().putStringSet("seen", seen).apply()
            confettiKey = key
        }
    }

    LaunchedEffect(state.messageError) {
        state.messageError?.let { snackbar.showSnackbar(it) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .ghastlyRootSurface()
    ) {
        // Фон чата плавно размывается, пока открыто меню сообщения.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(blurRadius)
                    } else {
                        Modifier
                    }
                )
        ) {
            // Мягкие геометрические узоры Material You на фоне чата.
            ChatBackdrop(modifier = Modifier.fillMaxSize())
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
                    if (entries.isEmpty() && state.messagesLoading) {
                        LoadingRow("Загружаем переписку…")
                    } else if (entries.isEmpty()) {
                        ChatEmptyHint()
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 12.dp,
                                bottom = 16.dp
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
                                            onBounds = { rect ->
                                                bubbleBounds[message.id] = rect
                                            },
                                            onSelect = {
                                                selectedRect = bubbleBounds[message.id]
                                                selected = message
                                            },
                                            onViewGift = { openedGift = it }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Затемнение и меню поверх размытого фона; само сообщение остаётся
        // чётким на своём точном месте.
        val message = selected
        if (message != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { selected = null }
            )
            val rect = selectedRect
            if (rect != null) {
                MessageReactionOverlay(
                    state = state,
                    message = message,
                    mine = message.senderId == myId,
                    rect = rect,
                    onDismiss = { selected = null },
                    onReactionPicked = { id ->
                        state.setChatReaction(message, id)
                        selected = null
                    },
                    onReply = {
                        state.replyTo(message)
                        selected = null
                    },
                    onCopy = {
                        state.copyChatText(message.body)
                        selected = null
                    },
                    onPin = {
                        state.pinChatMessage(message)
                        selected = null
                    },
                    onDelete = {
                        state.deleteChatMessage(message)
                        selected = null
                    },
                    onViewGift = { payload ->
                        openedGift = payload
                        selected = null
                    }
                )
            }
        }

        // Салют-хлопушка поверх экрана чата на 2.5 секунды.
        confettiKey?.let { key ->
            ConfettiBurstOverlay(
                burstKey = key,
                onFinished = { if (confettiKey == key) confettiKey = null }
            )
        }

        // Карточка «Посмотреть»: увеличенный просмотр подарка.
        openedGift?.let { payload ->
            ChatGiftPreviewDialog(
                payload = payload,
                onDismiss = { openedGift = null }
            )
        }
    }
}

/**
 * Меню выбранного сообщения: пилюля векторных реакций прямо над пузырьком,
 * чёткая копия самого пузырька на его координатах и панель действий под ним.
 */
@Composable
private fun MessageReactionOverlay(
    state: StoreState,
    message: DirectMessage,
    mine: Boolean,
    rect: Rect,
    onDismiss: () -> Unit,
    onReactionPicked: (String) -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onPin: () -> Unit,
    onDelete: () -> Unit,
    onViewGift: (GiftChatPayload) -> Unit = {}
) {
    val density = LocalDensity.current
    val bubbleWidth = with(density) { rect.width.toDp() }
    val pillVisible = remember(message.id) {
        MutableTransitionState(false).apply { targetState = true }
    }
    val actionsVisible = remember(message.id) {
        MutableTransitionState(false).apply { targetState = true }
    }
    val gapPx = with(density) { 8.dp.roundToPx() }
    val edgePx = with(density) { 8.dp.roundToPx() }

    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            AnimatedVisibility(
                visibleState = pillVisible,
                enter = fadeIn(tween(140)) + scaleIn(tween(180), initialScale = 0.82f),
                exit = fadeOut(tween(100))
            ) {
                ReactionPill(
                    selectedEmoji = state.chatReactions[message.id],
                    onPick = onReactionPicked
                )
            }
            val giftPayload = parseGiftMessage(message.body)
            if (giftPayload != null) {
                ChatGiftCard(
                    state = state,
                    message = message,
                    payload = giftPayload,
                    mine = mine,
                    cardWidth = bubbleWidth,
                    modifier = Modifier
                        .width(bubbleWidth)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        ),
                    onView = { onViewGift(giftPayload) }
                )
            } else {
                ChatBubbleContent(
                    state = state,
                    message = message,
                    mine = mine,
                    modifier = Modifier
                        .width(bubbleWidth)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                )
            }
            AnimatedVisibility(
                visibleState = actionsVisible,
                enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 4 },
                exit = fadeOut(tween(100))
            ) {
                MessageActionPanel(
                    message = message,
                    onReply = onReply,
                    onCopy = onCopy,
                    onPin = onPin,
                    onDelete = onDelete
                )
            }
        }
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val pill = measurables[0].measure(loose)
        val bubbleWidthPx = rect.width.roundToInt()
            .coerceAtMost(constraints.maxWidth)
            .coerceAtLeast(0)
        val bubble = measurables[1].measure(
            Constraints(
                minWidth = bubbleWidthPx,
                maxWidth = bubbleWidthPx,
                minHeight = 0,
                maxHeight = constraints.maxHeight
            )
        )
        val panel = measurables[2].measure(loose)
        val bubbleX = rect.left.roundToInt().coerceIn(0, (constraints.maxWidth - bubble.width).coerceAtLeast(0))
        val bubbleY = rect.top.roundToInt().coerceIn(0, (constraints.maxHeight - bubble.height).coerceAtLeast(0))
        val centerX = (rect.left + rect.width / 2f).roundToInt()
        val pillX = (centerX - pill.width / 2)
            .coerceIn(edgePx, (constraints.maxWidth - pill.width - edgePx).coerceAtLeast(edgePx))
        val panelX = (centerX - panel.width / 2)
            .coerceIn(edgePx, (constraints.maxWidth - panel.width - edgePx).coerceAtLeast(edgePx))
        val pillY = (bubbleY - gapPx - pill.height).coerceAtLeast(edgePx)
        val panelY = (bubbleY + bubble.height + gapPx)
            .coerceAtMost((constraints.maxHeight - panel.height - edgePx).coerceAtLeast(edgePx))
        layout(constraints.maxWidth, constraints.maxHeight) {
            pill.place(pillX, pillY)
            bubble.place(bubbleX, bubbleY)
            panel.place(panelX, panelY)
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
            avatarFrame = peer?.avatarFrame ?: "",
            avatarAccessory = peer?.avatarAccessory ?: "",
            onClick = onClick
        )
        if (peer?.isOnline() == true) {
            Box(
                modifier = Modifier
                    // Кружок онлайна рисуется строго поверх любой обводки.
                    .zIndex(10f)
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
                    .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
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
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )
        }
    }
}

/**
 * Фон переписки в духе Google Pixel / Material You: мягкие геометрические
 * фигуры в тональных цветах палитры — большие круги, повёрнутые квадраты
 * и редкие точки. Рисуется с низкой прозрачностью, чтобы текст читался.
 */
@Composable
private fun ChatBackdrop(modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val dark = c.background.luminance() < 0.5f
    val baseAlpha = if (dark) 0.55f else 1f
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        if (glass) return@Canvas

        // Верхний правый тёплый круг.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    c.primaryContainer.copy(alpha = 0.55f * baseAlpha),
                    Color.Transparent
                ),
                center = Offset(w * 0.92f, h * 0.10f),
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = Offset(w * 0.92f, h * 0.10f)
        )

        // Нижний левый прохладный круг.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    c.tertiaryContainer.copy(alpha = 0.50f * baseAlpha),
                    Color.Transparent
                ),
                center = Offset(w * 0.05f, h * 0.86f),
                radius = w * 0.70f
            ),
            radius = w * 0.70f,
            center = Offset(w * 0.05f, h * 0.86f)
        )

        // Мягкий повёрнутый квадрат в центре (ромб-«лепесток»).
        val side = w * 0.34f
        rotate(degrees = 24f, pivot = Offset(w * 0.70f, h * 0.44f)) {
            drawRoundRect(
                color = c.secondaryContainer.copy(alpha = 0.42f * baseAlpha),
                topLeft = Offset(w * 0.70f - side / 2f, h * 0.44f - side / 2f),
                size = Size(side, side),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(side * 0.26f)
            )
        }

        // Маленький контрастный ромб ближе к левому краю.
        val small = w * 0.18f
        rotate(degrees = -18f, pivot = Offset(w * 0.22f, h * 0.30f)) {
            drawRoundRect(
                color = c.primary.copy(alpha = 0.07f * baseAlpha + if (dark) 0.05f else 0f),
                topLeft = Offset(w * 0.22f - small / 2f, h * 0.30f - small / 2f),
                size = Size(small, small),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(small * 0.30f)
            )
        }

        // Редкая сетка точек — как узор Material You Wallpaper.
        val dotColor = c.onSurface.copy(alpha = if (dark) 0.08f else 0.06f)
        val cols = 6
        for (col in 0 until cols) {
            for (row in 0 until 4) {
                val x = w * (0.12f + col * 0.16f)
                val y = h * (0.14f + row * 0.16f)
                drawCircle(color = dotColor, radius = 2.2f, center = Offset(x, y + h * 0.06f))
            }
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
    onBounds: (Rect) -> Unit,
    onSelect: () -> Unit,
    onViewGift: (GiftChatPayload) -> Unit = {}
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
                .padding(top = 3.dp, bottom = 3.dp),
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
                Spacer(Modifier.width(8.dp))
            }

            Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                val giftPayload = parseGiftMessage(message.body)
                if (giftPayload != null) {
                    ChatGiftCard(
                        state = state,
                        message = message,
                        payload = giftPayload,
                        mine = mine,
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                onBounds(coords.boundsInRoot())
                            }
                            .springClick(onSelect),
                        onView = { onViewGift(giftPayload) }
                    )
                } else {
                    ChatBubbleContent(
                        state = state,
                        message = message,
                        mine = mine,
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                onBounds(coords.boundsInRoot())
                            }
                            .springClick(onSelect)
                    )
                }
                if (reaction != null) {
                    ReactionBadge(reactionId = reaction)
                }
            }
        }
    }
}

/**
 * Векторные галочки прочтения в стиле Telegram: строго Canvas, без эмодзи
 * и текстовых «✓». Одна галочка — не прочитано, две со сдвигом вправо —
 * прочитано. Размер 16.dp, толщина 1.6.dp, круглые концы и стыки.
 */
@Composable
fun TelegramReadReceiptIcon(
    isRead: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(16.dp)) {
        val u = size.minDimension / 16f
        val stroke = 1.6.dp.toPx()
        val cap = StrokeCap.Round
        val join = StrokeJoin.Round

        fun drawCheck(offsetX: Float, scale: Float, alpha: Float) {
            val path = Path().apply {
                // Левая короткая ножка, нижний излом и длинный подъём вправо.
                moveTo((2.2f + offsetX) * u, 8.4f * u)
                lineTo((5.1f + offsetX) * u, 11.3f * u)
                lineTo((9.6f * scale + offsetX) * u, 5.0f * u)
            }
            drawPath(
                path = path,
                color = tint.copy(alpha = alpha),
                style = Stroke(
                    width = stroke,
                    cap = cap,
                    join = join
                )
            )
        }

        if (!isRead) {
            // Одна ровная галочка с пропорциями как в Telegram.
            val check = Path().apply {
                moveTo(3.6f * u, 8.5f * u)
                lineTo(6.7f * u, 11.5f * u)
                lineTo(12.4f * u, 4.8f * u)
            }
            drawPath(
                path = check,
                color = tint,
                style = Stroke(width = stroke, cap = cap, join = join)
            )
        } else {
            // Две наложенные галочки: вторая смещена вправо на ~4.5.dp
            // со сдвинутым левым хвостом, как в Telegram.
            drawCheck(offsetX = 0f, scale = 1f, alpha = 0.88f)
            drawCheck(offsetX = 4.5f, scale = 1f, alpha = 1f)
        }
    }
}

/** Пузырёк сообщения: форма, градиент, цитата, фото, текст и время. */
@Composable
private fun ChatBubbleContent(
    state: StoreState,
    message: DirectMessage,
    mine: Boolean,
    modifier: Modifier = Modifier
) {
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
    val softTone = if (mine) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }
    // Плавный тональный переход: от чистого контейнера к мягкому оттенку
    // акцента, чтобы пузырёк выглядел объёмным, но оставался спокойным.
    val brush = when (state.uiStyle) {
        UiStyle.MD3 -> Brush.linearGradient(
            colors = listOf(
                container,
                container.copy(alpha = 0.94f),
                accent.copy(alpha = 0.82f)
            )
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
        border = when (state.uiStyle) {
            UiStyle.GLASS -> BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
            UiStyle.MD3 -> BorderStroke(
                1.dp,
                softTone.copy(alpha = 0.10f)
            )
            UiStyle.EXPRESSIVE -> null
        },
        modifier = modifier.widthIn(max = 300.dp)
    ) {
        Box(modifier = Modifier.background(brush)) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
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
                        TelegramReadReceiptIcon(
                            isRead = message.isRead,
                            tint = if (message.isRead) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                            }
                        )
                    }
                }
            }
        }
    }
}

/** Квадратная карточка подарка в ЛС — двухуровневая, как в магазине. */
@Composable
private fun ChatGiftCard(
    state: StoreState,
    message: DirectMessage,
    payload: GiftChatPayload,
    mine: Boolean,
    modifier: Modifier = Modifier,
    onView: () -> Unit,
    cardWidth: Dp = 220.dp
) {
    val c = MaterialTheme.colorScheme
    val item = GiftCatalog.byId(payload.giftId)
    val exclusive = item?.isExclusive == true
    val base = giftBackdropColor(
        item?.backdropColorHex,
        if (mine) c.primary else c.tertiary
    )
    val brush = giftCardBrush(
        item = item,
        fallback = if (mine) c.primary else c.tertiary
    )
    val title = item?.name ?: payload.giftName
    Surface(
        modifier = modifier.width(cardWidth),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = giftCardBorder(
            item = item,
            selected = mine,
            fallback = if (mine) c.primary else c.tertiary
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth().background(brush)) {
            if (exclusive) {
                GiftExclusivePatterns(
                    item = item,
                    modifier = Modifier.matchParentSize()
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (exclusive) {
                        ExclusiveGiftCapsule(compact = true)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = if (exclusive) "ПОДАРОК" else "ПОДАРОК",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                        color = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = timeLabel(message),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.70f)
                    )
                    if (mine) {
                        Spacer(Modifier.width(3.dp))
                        TelegramReadReceiptIcon(
                            isRead = message.isRead,
                            tint = Color.White
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (exclusive) 146.dp else 136.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GiftArtworkAura(
                        color = base,
                        exclusive = exclusive,
                        size = if (exclusive) 146.dp else 128.dp
                    )
                    GiftArtwork(
                        art = item?.art ?: GiftArt.CRYSTAL_HEART,
                        size = 118.dp,
                        imageUrl = item?.imageUrl.orEmpty(),
                        drawableResName = item?.drawableResName
                    )
                }
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (exclusive) Color.Black.copy(alpha = 0.26f) else Color.Black.copy(alpha = 0.20f),
                    contentColor = Color.White,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = if (exclusive) 0.24f else 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (payload.comment.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "«${payload.comment}»",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "от ${payload.senderName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.74f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = PillShape,
                    color = Color.White.copy(alpha = 0.94f),
                    contentColor = Color(0xFF151515),
                    modifier = Modifier
                        .fillMaxWidth()
                        .springClick(onView)
                ) {
                    Text(
                        text = "Посмотреть",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
        }
    }
}

/** Увеличенный просмотр подарка из карточки в ЛС. */
@Composable
private fun ChatGiftPreviewDialog(
    payload: GiftChatPayload,
    onDismiss: () -> Unit
) {
    val item = GiftCatalog.byId(payload.giftId)
    val exclusive = item?.isExclusive == true
    val fallback = MaterialTheme.colorScheme.primary
    val base = giftBackdropColor(item?.backdropColorHex, fallback)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color.Transparent,
            border = giftCardBorder(item = item, selected = true, fallback = fallback),
            modifier = Modifier.width(300.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(giftCardBrush(item = item, fallback = fallback))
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
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "ПОДАРОК",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.6.sp,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(Modifier.height(12.dp))
                    if (exclusive) {
                        ExclusiveGiftCapsule()
                        Spacer(Modifier.height(10.dp))
                    }
                    Box(contentAlignment = Alignment.Center) {
                        GiftArtworkAura(
                            color = base,
                            exclusive = exclusive,
                            size = if (exclusive) 184.dp else 150.dp
                        )
                        GiftArtwork(
                            art = item?.art ?: GiftArt.CRYSTAL_HEART,
                            size = 152.dp,
                            imageUrl = item?.imageUrl.orEmpty(),
                            drawableResName = item?.drawableResName
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = item?.name ?: payload.giftName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.24f),
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (payload.comment.isNotBlank()) {
                            Text(
                                text = "«${payload.comment}»",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            text = "Подарил(а) ${payload.senderName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.92f),
                    contentColor = Color(0xFF151515),
                    modifier = Modifier
                        .fillMaxWidth()
                        .springClick(onDismiss)
                ) {
                    Text(
                        text = "Закрыть",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 11.dp)
                    )
                }
                }
            }
        }
    }
}

/** Частица конфетти для салюта-хлопушки. */
private data class ConfettiParticle(
    val angle: Float,
    val speed: Float,
    val color: Color,
    val size: Float,
    val spin: Float,
    val round: Boolean,
    val ribbon: Boolean,
    val delay: Float
)

/**
 * Плавная Canvas-анимация выстрела конфетти из хлопушки на 2.5 секунды.
 * Кадры берутся через withFrameNanos — 60/120 FPS без таймеров.
 */
@Composable
private fun ConfettiBurstOverlay(
    burstKey: String,
    onFinished: () -> Unit
) {
    val particles = remember(burstKey) {
        val rnd = Random(burstKey.hashCode())
        val palette = listOf(
            Color(0xFFFFD54F), Color(0xFFFF6F91), Color(0xFF64B5F6),
            Color(0xFF81C784), Color(0xFFBA68C8), Color(0xFFFF8A65),
            Color(0xFF4DD0E1), Color(0xFFFFFFFF)
        )
        List(96) {
            val angle = (-164f + rnd.nextFloat() * 148f) * (PI.toFloat() / 180f)
            ConfettiParticle(
                angle = angle,
                speed = 0.42f + rnd.nextFloat() * 0.74f,
                color = palette[rnd.nextInt(palette.size)],
                size = 6f + rnd.nextFloat() * 8f,
                spin = -720f + rnd.nextFloat() * 1440f,
                round = rnd.nextFloat() < 0.28f,
                ribbon = rnd.nextFloat() < 0.22f,
                delay = rnd.nextFloat() * 0.12f
            )
        }
    }
    var elapsed by remember(burstKey) { mutableStateOf(0f) }
    LaunchedEffect(burstKey) {
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val t = (now - start) / 1_000_000_000f
            elapsed = t
            if (t >= 2.5f) {
                onFinished()
                break
            }
        }
    }
    if (elapsed <= 0f || elapsed >= 2.5f) return
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val scale = (w / 1080f).coerceIn(0.65f, 1.5f)
        val origin = Offset(w * 0.5f, h * 0.72f)
        val gravity = 1500f * scale
        val t = elapsed

        // Вспышка и «чпок» хлопушки в первые доли секунды.
        if (t < 0.22f) {
            val flash = (1f - t / 0.22f).coerceIn(0f, 1f)
            drawCircle(
                color = Color.White.copy(alpha = 0.55f * flash),
                radius = (34f + t * 520f) * scale,
                center = origin
            )
            for (spoke in 0 until 14) {
                val a = (-164f + spoke * 11.2f) * (PI.toFloat() / 180f)
                val len = (70f + 190f * flash) * scale
                drawLine(
                    color = Color(0xFFFFF3B0).copy(alpha = 0.75f * flash),
                    start = origin,
                    end = Offset(
                        origin.x + cos(a) * len,
                        origin.y + sin(a) * len
                    ),
                    strokeWidth = 3.2f * scale,
                    cap = StrokeCap.Round
                )
            }
        }

        val fade = if (t > 1.7f) ((2.5f - t) / 0.8f).coerceIn(0f, 1f) else 1f
        particles.forEach { p ->
            val local = (t - p.delay).coerceAtLeast(0f)
            if (local <= 0f) return@forEach
            val v = p.speed * 1080f * scale
            val drag = 1f / (1f + 1.1f * local)
            val dx = cos(p.angle) * v * local * 0.88f * drag
            val dy = sin(p.angle) * v * local * 0.88f * drag +
                0.5f * gravity * local * local * 0.42f
            val x = origin.x + dx
            val y = origin.y + dy
            val alpha = fade * (1f - (local / 2.5f) * 0.45f).coerceIn(0f, 1f)
            val half = p.size * scale * 0.5f
            val color = p.color.copy(alpha = alpha)
            rotate(degrees = p.spin * local, pivot = Offset(x, y)) {
                if (p.round) {
                    drawCircle(color = color, radius = half, center = Offset(x, y))
                } else if (p.ribbon) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x - half * 1.7f, y - half * 0.45f),
                        size = Size(half * 3.4f, half * 0.9f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(half * 0.4f)
                    )
                } else {
                    drawRect(
                        color = color,
                        topLeft = Offset(x - half, y - half * 0.62f),
                        size = Size(half * 2f, half * 1.24f)
                    )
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
private fun ReactionBadge(reactionId: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.padding(top = 2.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            ReactionVector(id = reactionId, size = 16.dp)
        }
    }
}

/** Пилюля авторских векторных реакций над сообщением. */
@Composable
private fun ReactionPill(selectedEmoji: String?, onPick: (String) -> Unit) {
    val reactions = remember { chatReactionsForNow() }
    val selectedId = selectedEmoji?.let { normalizeReactionId(it) }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 5.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            reactions.forEach { spec ->
                val active = spec.id == selectedId
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            else Color.Transparent
                        )
                        .springClick { onPick(spec.id) },
                    contentAlignment = Alignment.Center
                ) {
                    ReactionVector(id = spec.id, size = 24.dp)
                }
            }
        }
    }
}

/** Авторская векторная иконка реакции, рисуется на Canvas без эмодзи. */
@Composable
private fun ReactionVector(
    id: String,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val key = normalizeReactionId(id)
    Canvas(modifier = modifier.size(size)) {
        val side = this.size.minDimension
        val ox = (this.size.width - side) / 2f
        val oy = (this.size.height - side) / 2f
        when (key) {
            "fire" -> drawFireReaction(ox, oy, side)
            "bolt" -> drawBoltReaction(ox, oy, side)
            "star" -> drawStarReaction(ox, oy, side)
            "laugh" -> drawLaughReaction(ox, oy, side)
            "like" -> drawLikeReaction(ox, oy, side)
            "candy" -> drawCandyReaction(ox, oy, side)
            "snowflake" -> drawSnowflakeReaction(ox, oy, side)
            "tree" -> drawTreeReaction(ox, oy, side)
            "gift" -> drawGiftReaction(ox, oy, side)
            else -> drawHeartReaction(ox, oy, side)
        }
    }
}

private fun DrawScope.drawHeartReaction(ox: Float, oy: Float, s: Float) {
    val path = Path().apply {
        moveTo(ox + 0.50f * s, oy + 0.88f * s)
        cubicTo(
            ox + 0.44f * s, oy + 0.81f * s,
            ox + 0.10f * s, oy + 0.58f * s,
            ox + 0.10f * s, oy + 0.33f * s
        )
        cubicTo(
            ox + 0.10f * s, oy + 0.14f * s,
            ox + 0.37f * s, oy + 0.08f * s,
            ox + 0.50f * s, oy + 0.27f * s
        )
        cubicTo(
            ox + 0.63f * s, oy + 0.08f * s,
            ox + 0.90f * s, oy + 0.14f * s,
            ox + 0.90f * s, oy + 0.33f * s
        )
        cubicTo(
            ox + 0.90f * s, oy + 0.58f * s,
            ox + 0.56f * s, oy + 0.81f * s,
            ox + 0.50f * s, oy + 0.88f * s
        )
        close()
    }
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            listOf(Color(0xFFFF8FA3), Color(0xFFF43F5E), Color(0xFFBE123C)),
            start = Offset(ox + 0.2f * s, oy + 0.15f * s),
            end = Offset(ox + 0.8f * s, oy + 0.85f * s)
        )
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = 0.075f * s,
        center = Offset(ox + 0.30f * s, oy + 0.34f * s)
    )
}

private fun DrawScope.drawFireReaction(ox: Float, oy: Float, s: Float) {
    val outer = Path().apply {
        moveTo(ox + 0.50f * s, oy + 0.94f * s)
        cubicTo(ox + 0.22f * s, oy + 0.94f * s, ox + 0.10f * s, oy + 0.68f * s, ox + 0.22f * s, oy + 0.46f * s)
        cubicTo(ox + 0.29f * s, oy + 0.34f * s, ox + 0.40f * s, oy + 0.29f * s, ox + 0.37f * s, oy + 0.08f * s)
        cubicTo(ox + 0.56f * s, oy + 0.18f * s, ox + 0.67f * s, oy + 0.36f * s, ox + 0.62f * s, oy + 0.50f * s)
        cubicTo(ox + 0.71f * s, oy + 0.44f * s, ox + 0.76f * s, oy + 0.36f * s, ox + 0.77f * s, oy + 0.28f * s)
        cubicTo(ox + 0.93f * s, oy + 0.47f * s, ox + 0.95f * s, oy + 0.72f * s, ox + 0.82f * s, oy + 0.84f * s)
        cubicTo(ox + 0.74f * s, oy + 0.91f * s, ox + 0.63f * s, oy + 0.94f * s, ox + 0.50f * s, oy + 0.94f * s)
        close()
    }
    drawPath(
        path = outer,
        brush = Brush.verticalGradient(
            listOf(Color(0xFFFFE066), Color(0xFFFF9800), Color(0xFFE53935)),
            startY = oy + 0.08f * s,
            endY = oy + 0.94f * s
        )
    )
    val inner = Path().apply {
        moveTo(ox + 0.50f * s, oy + 0.88f * s)
        cubicTo(ox + 0.36f * s, oy + 0.88f * s, ox + 0.30f * s, oy + 0.74f * s, ox + 0.37f * s, oy + 0.60f * s)
        cubicTo(ox + 0.42f * s, oy + 0.51f * s, ox + 0.48f * s, oy + 0.48f * s, ox + 0.50f * s, oy + 0.38f * s)
        cubicTo(ox + 0.60f * s, oy + 0.48f * s, ox + 0.72f * s, oy + 0.64f * s, ox + 0.66f * s, oy + 0.77f * s)
        cubicTo(ox + 0.62f * s, oy + 0.84f * s, ox + 0.57f * s, oy + 0.88f * s, ox + 0.50f * s, oy + 0.88f * s)
        close()
    }
    drawPath(path = inner, color = Color(0xFFFFF59D).copy(alpha = 0.92f))
}

private fun DrawScope.drawBoltReaction(ox: Float, oy: Float, s: Float) {
    val path = Path().apply {
        moveTo(ox + 0.60f * s, oy + 0.06f * s)
        lineTo(ox + 0.22f * s, oy + 0.55f * s)
        lineTo(ox + 0.46f * s, oy + 0.55f * s)
        lineTo(ox + 0.38f * s, oy + 0.94f * s)
        lineTo(ox + 0.80f * s, oy + 0.42f * s)
        lineTo(ox + 0.55f * s, oy + 0.42f * s)
        lineTo(ox + 0.68f * s, oy + 0.06f * s)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            listOf(Color(0xFFFFF176), Color(0xFFFFC107), Color(0xFFFF8F00)),
            startY = oy + 0.06f * s,
            endY = oy + 0.94f * s
        )
    )
    drawPath(path = path, color = Color(0xFFFFFDE7).copy(alpha = 0.5f), style = Stroke(width = 0.035f * s, join = StrokeJoin.Round))
}

private fun DrawScope.drawStarReaction(ox: Float, oy: Float, s: Float) {
    val cx = ox + 0.50f * s
    val cy = oy + 0.52f * s
    val path = Path()
    for (index in 0 until 10) {
        val radius = if (index % 2 == 0) 0.44f * s else 0.19f * s
        val angle = -PI / 2.0 + index * PI / 5.0
        val x = cx + (cos(angle) * radius).toFloat()
        val y = cy + (sin(angle) * radius).toFloat()
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(
        path = path,
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFF9C4), Color(0xFFFFD54F), Color(0xFFFFA000)),
            center = Offset(ox + 0.42f * s, oy + 0.38f * s),
            radius = 0.55f * s
        )
    )
}

private fun DrawScope.drawLaughReaction(ox: Float, oy: Float, s: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFF59D), Color(0xFFFFD54F), Color(0xFFFFA726)),
            center = Offset(ox + 0.40f * s, oy + 0.34f * s),
            radius = 0.62f * s
        ),
        radius = 0.46f * s,
        center = Offset(ox + 0.50f * s, oy + 0.50f * s)
    )
    val face = Color(0xFF4A2600)
    // Закрытые от смеха глаза-дуги.
    drawArc(
        color = face,
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(ox + 0.26f * s, oy + 0.33f * s),
        size = Size(0.18f * s, 0.14f * s),
        style = Stroke(width = 0.055f * s, cap = StrokeCap.Round)
    )
    drawArc(
        color = face,
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(ox + 0.56f * s, oy + 0.33f * s),
        size = Size(0.18f * s, 0.14f * s),
        style = Stroke(width = 0.055f * s, cap = StrokeCap.Round)
    )
    // Широкая улыбка с язычком.
    drawArc(
        color = face,
        startAngle = 10f,
        sweepAngle = 160f,
        useCenter = true,
        topLeft = Offset(ox + 0.25f * s, oy + 0.44f * s),
        size = Size(0.50f * s, 0.40f * s)
    )
    drawArc(
        color = Color(0xFFFF8A80),
        startAngle = 40f,
        sweepAngle = 100f,
        useCenter = true,
        topLeft = Offset(ox + 0.36f * s, oy + 0.60f * s),
        size = Size(0.28f * s, 0.18f * s)
    )
}

private fun DrawScope.drawLikeReaction(ox: Float, oy: Float, s: Float) {
    val path = Path().apply {
        moveTo(ox + 0.18f * s, oy + 0.47f * s)
        lineTo(ox + 0.32f * s, oy + 0.47f * s)
        lineTo(ox + 0.42f * s, oy + 0.16f * s)
        quadraticBezierTo(ox + 0.45f * s, oy + 0.06f * s, ox + 0.54f * s, oy + 0.06f * s)
        quadraticBezierTo(ox + 0.64f * s, oy + 0.06f * s, ox + 0.62f * s, oy + 0.20f * s)
        lineTo(ox + 0.58f * s, oy + 0.40f * s)
        lineTo(ox + 0.82f * s, oy + 0.40f * s)
        quadraticBezierTo(ox + 0.94f * s, oy + 0.40f * s, ox + 0.92f * s, oy + 0.52f * s)
        lineTo(ox + 0.86f * s, oy + 0.78f * s)
        quadraticBezierTo(ox + 0.84f * s, oy + 0.88f * s, ox + 0.74f * s, oy + 0.88f * s)
        lineTo(ox + 0.34f * s, oy + 0.88f * s)
        quadraticBezierTo(ox + 0.26f * s, oy + 0.88f * s, ox + 0.22f * s, oy + 0.82f * s)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            listOf(Color(0xFF93C5FD), Color(0xFF3B82F6), Color(0xFF1D4ED8)),
            start = Offset(ox + 0.2f * s, oy + 0.1f * s),
            end = Offset(ox + 0.85f * s, oy + 0.9f * s)
        )
    )
    // Манжета рукава.
    drawRoundRect(
        color = Color(0xFF1E40AF),
        topLeft = Offset(ox + 0.12f * s, oy + 0.54f * s),
        size = Size(0.14f * s, 0.28f * s),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(0.05f * s)
    )
}

private fun DrawScope.drawCandyReaction(ox: Float, oy: Float, s: Float) {
    // Палочка леденца.
    drawLine(
        color = Color(0xFFE7C9A9),
        start = Offset(ox + 0.56f * s, oy + 0.60f * s),
        end = Offset(ox + 0.72f * s, oy + 0.96f * s),
        strokeWidth = 0.10f * s,
        cap = StrokeCap.Round
    )
    val cx = ox + 0.44f * s
    val cy = oy + 0.40f * s
    val radius = 0.34f * s
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFF9EC7), Color(0xFFF43F5E), Color(0xFFBE123C)),
            center = Offset(ox + 0.34f * s, oy + 0.30f * s),
            radius = 0.5f * s
        ),
        radius = radius,
        center = Offset(cx, cy)
    )
    listOf(0f, 120f, 240f).forEach { startAngle ->
        drawArc(
            color = Color.White.copy(alpha = 0.9f),
            startAngle = startAngle,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = Offset(cx - radius * 0.66f, cy - radius * 0.66f),
            size = Size(radius * 1.32f, radius * 1.32f),
            style = Stroke(width = 0.055f * s, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawSnowflakeReaction(ox: Float, oy: Float, s: Float) {
    val cx = ox + 0.50f * s
    val cy = oy + 0.50f * s
    val color = Color(0xFF7DD3FC)
    val inner = Color(0xFFE0F2FE)
    for (index in 0 until 6) {
        val angle = index * PI / 3.0
        val dirX = cos(angle).toFloat()
        val dirY = sin(angle).toFloat()
        val endX = cx + dirX * 0.43f * s
        val endY = cy + dirY * 0.43f * s
        drawLine(
            color = color,
            start = Offset(cx, cy),
            end = Offset(endX, endY),
            strokeWidth = 0.07f * s,
            cap = StrokeCap.Round
        )
        // Небольшие боковые веточки на каждом луче.
        val bx = cx + dirX * 0.27f * s
        val by = cy + dirY * 0.27f * s
        val branch = 0.13f * s
        val perpX = -dirY
        val perpY = dirX
        drawLine(
            color = color,
            start = Offset(bx, by),
            end = Offset(bx + dirX * branch * 0.6f + perpX * branch, by + dirY * branch * 0.6f + perpY * branch),
            strokeWidth = 0.055f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(bx, by),
            end = Offset(bx + dirX * branch * 0.6f - perpX * branch, by + dirY * branch * 0.6f - perpY * branch),
            strokeWidth = 0.055f * s,
            cap = StrokeCap.Round
        )
    }
    drawCircle(color = inner, radius = 0.075f * s, center = Offset(cx, cy))
}

private fun DrawScope.drawTreeReaction(ox: Float, oy: Float, s: Float) {
    drawRoundRect(
        color = Color(0xFF8D5524),
        topLeft = Offset(ox + 0.44f * s, oy + 0.76f * s),
        size = Size(0.12f * s, 0.16f * s),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(0.03f * s)
    )
    fun tier(top: Float, bottom: Float, spread: Float, color: Color) {
        val path = Path().apply {
            moveTo(ox + 0.50f * s, oy + top * s)
            lineTo(ox + (0.50f - spread) * s, oy + bottom * s)
            lineTo(ox + (0.50f + spread) * s, oy + bottom * s)
            close()
        }
        drawPath(path = path, color = color)
    }
    tier(0.42f, 0.86f, 0.34f, Color(0xFF15803D))
    tier(0.26f, 0.66f, 0.28f, Color(0xFF16A34A))
    tier(0.12f, 0.44f, 0.20f, Color(0xFF22C55E))
    // Звёздочка на макушке.
    drawCircle(color = Color(0xFFFFD54F), radius = 0.055f * s, center = Offset(ox + 0.50f * s, oy + 0.11f * s))
    // Игрушки.
    drawCircle(color = Color(0xFFEF4444), radius = 0.035f * s, center = Offset(ox + 0.42f * s, oy + 0.74f * s))
    drawCircle(color = Color(0xFFFDE047), radius = 0.032f * s, center = Offset(ox + 0.60f * s, oy + 0.62f * s))
    drawCircle(color = Color(0xFF60A5FA), radius = 0.03f * s, center = Offset(ox + 0.38f * s, oy + 0.54f * s))
}

private fun DrawScope.drawGiftReaction(ox: Float, oy: Float, s: Float) {
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(Color(0xFFFF8FA3), Color(0xFFE11D48)),
            start = Offset(ox + 0.18f * s, oy + 0.4f * s),
            end = Offset(ox + 0.82f * s, oy + 0.9f * s)
        ),
        topLeft = Offset(ox + 0.18f * s, oy + 0.42f * s),
        size = Size(0.64f * s, 0.44f * s),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(0.07f * s)
    )
    drawRoundRect(
        color = Color(0xFFF43F5E),
        topLeft = Offset(ox + 0.14f * s, oy + 0.32f * s),
        size = Size(0.72f * s, 0.15f * s),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(0.05f * s)
    )
    // Ленты крест-накрест.
    drawRect(
        color = Color(0xFFFFF3C4),
        topLeft = Offset(ox + 0.43f * s, oy + 0.32f * s),
        size = Size(0.14f * s, 0.54f * s)
    )
    drawRect(
        color = Color(0xFFFFF3C4),
        topLeft = Offset(ox + 0.18f * s, oy + 0.58f * s),
        size = Size(0.64f * s, 0.10f * s)
    )
    // Бантик.
    drawOval(
        color = Color(0xFFFDE68A),
        topLeft = Offset(ox + 0.28f * s, oy + 0.10f * s),
        size = Size(0.22f * s, 0.22f * s)
    )
    drawOval(
        color = Color(0xFFFDE68A),
        topLeft = Offset(ox + 0.50f * s, oy + 0.10f * s),
        size = Size(0.22f * s, 0.22f * s)
    )
    drawCircle(
        color = Color(0xFFFFFBEB),
        radius = 0.055f * s,
        center = Offset(ox + 0.50f * s, oy + 0.22f * s)
    )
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

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        contentColor = tint,
        modifier = Modifier.widthIn(min = 64.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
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
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ChatInputBar(state: StoreState, peer: Profile) {
    var draft by remember(peer.id) { mutableStateOf("") }
    val pickPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) state.sendImage(uri)
    }
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val dark = LocalGhastlyDark.current
    val inputShape = if (glass) RoundedCornerShape(22.dp) else CircleShape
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
                onClick = {
                    if (!state.messageUploading) pickPhoto.launch("image/*")
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(46.dp)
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(if (glass) Modifier.ghastlyTopGlint(inputShape, dark) else Modifier)
            ) {
                TextField(
                    value = draft,
                    onValueChange = { if (it.length <= 1000) draft = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Написать…") },
                    shape = inputShape,
                    maxLines = 4,
                    enabled = !state.messagesSending,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = if (glass) {
                            ghastlyGlassCardColor(dark)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        unfocusedContainerColor = if (glass) {
                            ghastlyGlassCardColor(dark)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        disabledContainerColor = if (glass) {
                            ghastlyGlassCardColor(dark)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    )
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = {
                    if (canSend) {
                        state.sendMessage(draft)
                        draft = ""
                    }
                },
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
                modifier = Modifier.size(48.dp)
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

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun QuickChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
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
    val listState = rememberLazyListState()
    LaunchedEffect(state.tabScrollReset) {
        listState.scrollToItem(0)
    }
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .ghastlyRootSurface()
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
            if (glass) {
                GhastlyHeaderBubbleGroup(
                    actions = listOf(
                        GhastlyHeaderBubbleAction(
                            icon = if (state.chatSearchOpen) {
                                Icons.Rounded.Close
                            } else {
                                Icons.Rounded.Search
                            },
                            contentDescription = "Поиск",
                            onClick = {
                                if (state.chatSearchOpen) {
                                    state.closeChatSearch()
                                } else {
                                    state.openChatSearch()
                                }
                            }
                        ),
                        GhastlyHeaderBubbleAction(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Обновить диалоги",
                            onClick = { state.refreshDialogs() }
                        )
                    )
                )
            } else {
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
                state = listState,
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
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val dark = LocalGhastlyDark.current
    val searchShape = if (glass) RoundedCornerShape(22.dp) else RoundedCornerShape(50)
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (glass) Modifier.ghastlyTopGlint(searchShape, dark) else Modifier)
            ) {
                TextField(
                    value = state.chatSearchQuery,
                    onValueChange = { state.searchChats(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Ник или слово из переписки") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = if (glass) searchShape else CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = if (glass) {
                            ghastlyGlassCardColor(dark)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        unfocusedContainerColor = if (glass) {
                            ghastlyGlassCardColor(dark)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        // Ветвление без return: ранний выход из Column разваливает группы.
        // Индикатор показываем только когда старых результатов ещё нет.
        if (state.chatSearchBusy && state.chatFoundPeople.isEmpty() && state.chatFoundMessages.isEmpty()) {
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

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun PersonResultRow(person: Profile, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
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

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun MessageResultRow(message: DirectMessage, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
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

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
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
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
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
                    if (dialog.outbound) {
                        Spacer(Modifier.width(4.dp))
                        TelegramReadReceiptIcon(
                            isRead = dialog.lastIsRead,
                            tint = if (dialog.lastIsRead) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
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
