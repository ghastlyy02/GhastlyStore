package com.ghastlystore.app

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/** Формат таймера ларька: 03:24:10. */
fun formatGiftShopCountdown(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

/**
 * Постоянный Ларёк подарков: ассортимент из 4 подарков меняется каждые
 * 4 часа (slotIndex = epochSeconds / 14400), таймер обновления живой.
 * Подарок можно купить себе в коллекцию или отправить другому пользователю
 * с подписью за Токены (state.tokens).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiftShopSheet(state: StoreState) {
    if (!state.giftShopOpen) return
    val c = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()

    // Постоянный ларёк: весь каталог доступен сразу, без ротации по слотам.
    val shopItems = GiftCatalog.items

    var selfMode by remember { mutableStateOf(state.giftShopTarget == null) }
    var receiver by remember { mutableStateOf(state.giftShopTarget) }
    var searchQuery by remember { mutableStateOf("") }
    var searchBusy by remember { mutableStateOf(false) }
    var selectedGift by remember { mutableStateOf<GiftCatalogItem?>(null) }
    var message by remember { mutableStateOf("") }

    val candidates = state.profilesById.values
        .filter { it.id != state.userId && it.username.isNotBlank() }
        .distinctBy { it.id }
        .take(12)

    ModalBottomSheet(
        onDismissRequest = { state.closeGiftShop() },
        sheetState = sheetState,
        dragHandle = null,
        containerColor = c.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .blockSheetDrag()
                .verticalScroll(scroll)
                .padding(horizontal = 18.dp)
                .padding(top = 12.dp, bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PinnedBackBubble(onClick = { state.closeGiftShop() })
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Ларёк подарков",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = PillShape,
                    color = c.primaryContainer,
                    contentColor = c.onPrimaryContainer
                ) {
                    Text(
                        text = "${state.tokens} Токенов",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = c.tertiaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Все подарки доступны сразу",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = c.onTertiaryContainer
                        )
                        Text(
                            text = "Выберите любой подарок за Токены — без ожидания обновления витрины.",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Кому подарить?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GiftModeChip(
                    label = "Себе в коллекцию",
                    active = selfMode,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selfMode = true
                        receiver = null
                    }
                )
                GiftModeChip(
                    label = "Другу / пользователю",
                    active = !selfMode,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selfMode = false
                        if (receiver == null) receiver = state.giftShopTarget
                    }
                )
            }

            if (!selfMode) {
                Spacer(Modifier.height(10.dp))
                val target = receiver
                if (target != null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = c.secondaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                avatarUrl = target.avatarUrl,
                                name = target.displayName,
                                size = 38.dp,
                                shape = target.shape,
                                spin = target.rotateAvatarShape,
                                avatarFrame = target.avatarFrame,
                                avatarAccessory = target.avatarAccessory
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Получатель: ${target.displayName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "@${target.username}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { receiver = null }) {
                                Text("Сменить")
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(32) },
                        label = { Text("Ник пользователя") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Например, @ghastly",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val q = searchQuery.trim().removePrefix("@").trim()
                                if (q.isEmpty() || searchBusy) {
                                    state.toast("Введите ник пользователя")
                                } else {
                                    searchBusy = true
                                    scope.launch {
                                        try {
                                            val found = if (state.supabase.isConfigured) {
                                                state.supabase.fetchProfilesByUsernames(listOf(q))
                                            } else {
                                                emptyMap()
                                            }
                                            val foundTarget = found.values.firstOrNull {
                                                it.username.equals(q, ignoreCase = true)
                                            } ?: found.values.firstOrNull()
                                            if (foundTarget != null) {
                                                receiver = foundTarget
                                                state.profilesById[foundTarget.id] = foundTarget
                                            } else {
                                                state.toast("Пользователь @$q не найден")
                                            }
                                        } catch (e: Exception) {
                                            state.toast("Не удалось найти пользователя")
                                        } finally {
                                            searchBusy = false
                                        }
                                    }
                                }
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            if (searchBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Найти")
                            }
                        }
                    }

                    if (candidates.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Знакомые пользователи",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            candidates.forEach { candidate ->
                                Surface(
                                    shape = CircleShape,
                                    color = c.surfaceContainerHigh,
                                    modifier = Modifier.springClick {
                                        receiver = candidate
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            start = 4.dp,
                                            end = 10.dp,
                                            top = 4.dp,
                                            bottom = 4.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserAvatar(
                                            avatarUrl = candidate.avatarUrl,
                                            name = candidate.displayName,
                                            size = 28.dp,
                                            shape = candidate.shape,
                                            spin = false,
                                            avatarFrame = candidate.avatarFrame,
                                            avatarAccessory = candidate.avatarAccessory
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "@${candidate.username}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "Все подарки",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(8.dp))
            shopItems.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        GiftShopCard(
                            item = item,
                            selected = selectedGift?.id == item.id,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selectedGift = item
                                message = ""
                            }
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
            }

            val picked = selectedGift
            if (picked == null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Выберите подарок из витрины — здесь появится подпись и кнопка покупки.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.onSurfaceVariant
                )
            } else {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = c.surfaceContainerHigh,
                    border = BorderStroke(1.dp, c.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        giftBackdropBrush(
                                            item = picked,
                                            fallback = c.surfaceContainerHigh
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                GiftArtwork(
                                    art = picked.art,
                                    size = 52.dp,
                                    imageUrl = picked.imageUrl,
                                    drawableResName = picked.drawableResName
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = picked.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${picked.priceTokens} Токенов",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = c.primary
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it.take(160) },
                            label = { Text("Подпись к подарку (необязательно)") },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (state.tokens < picked.priceTokens) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Не хватает ${picked.priceTokens - state.tokens} Токенов",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (!selfMode && receiver == null) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Сначала выберите получателя",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        val canBuy = !state.giftSending &&
                            state.tokens >= picked.priceTokens &&
                            (selfMode || receiver != null)
                        Button(
                            onClick = {
                                val target = if (selfMode) null else receiver
                                val ok = if (target == null) {
                                    state.buyGiftForSelf(picked, message)
                                } else {
                                    state.sendGift(picked, target, message)
                                }
                                if (ok) {
                                    selectedGift = null
                                    message = ""
                                    state.closeGiftShop()
                                }
                            },
                            enabled = canBuy,
                            modifier = Modifier.fillMaxWidth(),
                            shape = PillShape,
                            contentPadding = PaddingValues(vertical = 13.dp)
                        ) {
                            Text(
                                text = when {
                                    state.giftSending -> "Отправляем…"
                                    selfMode -> "Купить себе за ${picked.priceTokens} Токенов"
                                    else -> "Отправить за ${picked.priceTokens} Токенов"
                                },
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GiftModeChip(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.springClick(onClick),
        shape = PillShape,
        color = if (active) c.primary else c.surfaceContainerHigh,
        contentColor = if (active) c.onPrimary else c.onSurfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun GiftShopCard(
    item: GiftCatalogItem,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val hasBackdrop = !item.backdropColorHex.isNullOrBlank()
    val onBackdrop = if (hasBackdrop) Color.White else c.onSurface
    val onBackdropSoft = if (hasBackdrop) Color.White.copy(alpha = 0.82f) else c.onSurfaceVariant
    val showExclusive = item.priceTokens >= 300 || !item.drawableResName.isNullOrBlank()
    Surface(
        modifier = modifier.springClick(onClick),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = when {
                selected && hasBackdrop -> Color.White.copy(alpha = 0.92f)
                selected -> c.primary
                hasBackdrop -> Color.White.copy(alpha = 0.18f)
                else -> c.outlineVariant.copy(alpha = 0.35f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(giftBackdropBrush(item = item, fallback = c.surfaceContainerHigh))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showExclusive) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Surface(
                        shape = PillShape,
                        color = Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White
                    ) {
                        Text(
                            text = "Эксклюзив",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            GiftArtwork(
                art = item.art,
                size = 86.dp,
                imageUrl = item.imageUrl,
                drawableResName = item.drawableResName
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = onBackdrop,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.description,
                style = MaterialTheme.typography.labelSmall,
                color = onBackdropSoft,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = PillShape,
                color = if (hasBackdrop) Color.White.copy(alpha = 0.16f) else c.primary.copy(alpha = 0.14f),
                contentColor = if (hasBackdrop) Color.White else c.primary
            ) {
                Text(
                    text = "${item.priceTokens} Токенов",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/** Фирменный цвет фона подарка из hex-строки вида "#1E4E8C". */
fun giftBackdropColor(hex: String?, fallback: Color): Color {
    val clean = hex?.trim().orEmpty()
    if (clean.isEmpty()) return fallback
    return try {
        val parsed = android.graphics.Color.parseColor(
            if (clean.startsWith("#")) clean else "#$clean"
        )
        Color(parsed)
    } catch (e: Exception) {
        fallback
    }
}

/**
 * Радиальный градиент карточки подарка: светлее в центре за самим
 * подарком и глубже к краям — как коллекционные подарки Telegram.
 */
fun giftBackdropBrush(item: GiftCatalogItem?, fallback: Color): Brush {
    val base = giftBackdropColor(item?.backdropColorHex, fallback)
    val light = lerp(base, Color.White, 0.34f)
    val dark = lerp(base, Color.Black, 0.42f)
    return Brush.radialGradient(
        colors = listOf(light, base, dark),
        center = Offset.Unspecified,
        radius = Float.POSITIVE_INFINITY
    )
}

/**
 * Векторная отрисовка подарка. Приоритет: PNG из res/drawable
 * (drawableResName), затем PNG по imageUrl, затем встроенный вектор.
 * Используется в ларьке, профиле и карточках подарков.
 */
@Composable
fun GiftArtwork(
    art: GiftArt,
    size: Dp,
    modifier: Modifier = Modifier,
    imageUrl: String = "",
    drawableResName: String? = null
) {
    val context = LocalContext.current
    val resName = drawableResName?.trim().orEmpty()
    if (resName.isNotEmpty()) {
        val drawableBitmap = remember(context, resName) {
            val resId = context.resources.getIdentifier(
                resName,
                "drawable",
                context.packageName
            )
            if (resId != 0) {
                try {
                    BitmapFactory.decodeResource(context.resources, resId)
                } catch (e: Exception) {
                    null
                }
            } else {
                null
            }
        }
        if (drawableBitmap != null) {
            Image(
                bitmap = drawableBitmap.asImageBitmap(),
                contentDescription = art.name,
                modifier = modifier.size(size),
                contentScale = ContentScale.Fit
            )
            return
        }
    }
    if (imageUrl.isNotBlank()) {
        val bitmap = rememberCachedImage(imageUrl, 256)
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = art.name,
                modifier = modifier.size(size),
                contentScale = ContentScale.Fit
            )
            return
        }
    }
    Canvas(modifier = modifier.size(size)) {
        val side = kotlin.math.min(this.size.width, this.size.height)
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val s = side / 100f
        when (art) {
            GiftArt.CRYSTAL_HEART -> drawCrystalHeart(cx, cy, s)
            GiftArt.GOLD_CROWN -> drawGoldCrown(cx, cy, s)
            GiftArt.SPACE_GHOST -> drawSpaceGhost(cx, cy, s)
            GiftArt.NEON_CRYSTAL -> drawNeonCrystal(cx, cy, s)
            GiftArt.HOLIDAY_CAKE -> drawHolidayCake(cx, cy, s)
            GiftArt.DIAMOND_CUP -> drawDiamondCup(cx, cy, s)
        }
    }
}

private fun DrawScope.drawCrystalHeart(cx: Float, cy: Float, s: Float) {
    val heart = Path().apply {
        moveTo(cx, cy + 34f * s)
        cubicTo(cx - 52f * s, cy + 4f * s, cx - 42f * s, cy - 34f * s, cx - 18f * s, cy - 28f * s)
        cubicTo(cx - 9f * s, cy - 26f * s, cx - 2f * s, cy - 20f * s, cx, cy - 14f * s)
        cubicTo(cx + 2f * s, cy - 20f * s, cx + 9f * s, cy - 26f * s, cx + 18f * s, cy - 28f * s)
        cubicTo(cx + 42f * s, cy - 34f * s, cx + 52f * s, cy + 4f * s, cx, cy + 34f * s)
        close()
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x66FF9AD5), Color.Transparent),
            center = Offset(cx, cy),
            radius = 50f * s
        ),
        radius = 50f * s,
        center = Offset(cx, cy)
    )
    drawPath(
        path = heart,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFE0F7FF), Color(0xFF8FD3FF), Color(0xFFFFA8D8)),
            start = Offset(cx - 35f * s, cy - 30f * s),
            end = Offset(cx + 35f * s, cy + 35f * s)
        )
    )
    drawPath(
        path = heart,
        color = Color.White.copy(alpha = 0.65f),
        style = Stroke(width = 2.2f * s, join = StrokeJoin.Round)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.8f),
        start = Offset(cx - 26f * s, cy - 12f * s),
        end = Offset(cx - 12f * s, cy - 20f * s),
        strokeWidth = 3f * s,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.5f),
        start = Offset(cx + 5f * s, cy + 2f * s),
        end = Offset(cx + 24f * s, cy - 12f * s),
        strokeWidth = 2f * s,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawGoldCrown(cx: Float, cy: Float, s: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x55FFD54F), Color.Transparent),
            center = Offset(cx, cy),
            radius = 52f * s
        ),
        radius = 52f * s,
        center = Offset(cx, cy)
    )
    val crown = Path().apply {
        moveTo(cx - 36f * s, cy + 24f * s)
        lineTo(cx - 42f * s, cy - 16f * s)
        lineTo(cx - 20f * s, cy + 2f * s)
        lineTo(cx, cy - 32f * s)
        lineTo(cx + 20f * s, cy + 2f * s)
        lineTo(cx + 42f * s, cy - 16f * s)
        lineTo(cx + 36f * s, cy + 24f * s)
        close()
    }
    drawPath(
        path = crown,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFF3B0), Color(0xFFFFC107), Color(0xFFFF9800)),
            start = Offset(cx, cy - 30f * s),
            end = Offset(cx, cy + 28f * s)
        )
    )
    drawPath(
        path = crown,
        color = Color(0xFFFFF8E1).copy(alpha = 0.8f),
        style = Stroke(width = 2f * s, join = StrokeJoin.Round)
    )
    drawRoundRect(
        color = Color(0xFFFFB300),
        topLeft = Offset(cx - 36f * s, cy + 18f * s),
        size = Size(72f * s, 10f * s),
        cornerRadius = CornerRadius(5f * s)
    )
    drawCircle(Color(0xFFE53935), radius = 5f * s, center = Offset(cx, cy + 23f * s))
    drawCircle(Color(0xFF29B6F6), radius = 4f * s, center = Offset(cx - 22f * s, cy + 23f * s))
    drawCircle(Color(0xFF66BB6A), radius = 4f * s, center = Offset(cx + 22f * s, cy + 23f * s))
    drawCircle(Color(0xFFFFF9C4), radius = 4f * s, center = Offset(cx - 42f * s, cy - 16f * s))
    drawCircle(Color(0xFFFFF9C4), radius = 4f * s, center = Offset(cx, cy - 32f * s))
    drawCircle(Color(0xFFFFF9C4), radius = 4f * s, center = Offset(cx + 42f * s, cy - 16f * s))
}

private fun DrawScope.drawSpaceGhost(cx: Float, cy: Float, s: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x667C4DFF), Color.Transparent),
            center = Offset(cx, cy),
            radius = 52f * s
        ),
        radius = 52f * s,
        center = Offset(cx, cy)
    )
    listOf(
        Offset(cx - 35f * s, cy - 30f * s) to 2.4f,
        Offset(cx + 38f * s, cy - 18f * s) to 2f,
        Offset(cx + 30f * s, cy + 34f * s) to 2.6f,
        Offset(cx - 40f * s, cy + 20f * s) to 1.8f
    ).forEach { (point, radius) ->
        drawCircle(Color(0xFFFFF59D), radius = radius * s, center = point)
    }
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFD1C4E9), Color(0xFF7E57C2), Color(0xFF311B92)),
            start = Offset(cx - 32f * s, cy - 32f * s),
            end = Offset(cx + 32f * s, cy + 34f * s)
        ),
        radius = 34f * s,
        center = Offset(cx, cy + 2f * s)
    )
    val ghost = Path().apply {
        moveTo(cx - 18f * s, cy + 12f * s)
        cubicTo(cx - 24f * s, cy - 16f * s, cx - 10f * s, cy - 30f * s, cx, cy - 30f * s)
        cubicTo(cx + 10f * s, cy - 30f * s, cx + 24f * s, cy - 16f * s, cx + 18f * s, cy + 12f * s)
        lineTo(cx + 12f * s, cy + 6f * s)
        lineTo(cx + 6f * s, cy + 13f * s)
        lineTo(cx, cy + 6f * s)
        lineTo(cx - 6f * s, cy + 13f * s)
        lineTo(cx - 12f * s, cy + 6f * s)
        close()
    }
    drawPath(
        path = ghost,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFB3E5FC)),
            startY = cy - 30f * s,
            endY = cy + 14f * s
        )
    )
    drawCircle(Color(0xFF1A237E), radius = 4f * s, center = Offset(cx - 8f * s, cy - 8f * s))
    drawCircle(Color(0xFF1A237E), radius = 4f * s, center = Offset(cx + 8f * s, cy - 8f * s))
    drawCircle(Color.White.copy(alpha = 0.7f), radius = 1.4f * s, center = Offset(cx - 9f * s, cy - 9.5f * s))
    drawCircle(Color.White.copy(alpha = 0.7f), radius = 1.4f * s, center = Offset(cx + 7f * s, cy - 9.5f * s))
    drawArc(
        color = Color.White.copy(alpha = 0.55f),
        startAngle = 200f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(cx - 34f * s, cy - 32f * s),
        size = Size(68f * s, 68f * s),
        style = Stroke(width = 3f * s, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawNeonCrystal(cx: Float, cy: Float, s: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x5500E5FF), Color(0x33FF00E5), Color.Transparent),
            center = Offset(cx, cy),
            radius = 54f * s
        ),
        radius = 54f * s,
        center = Offset(cx, cy)
    )
    val crystal = Path().apply {
        moveTo(cx, cy - 40f * s)
        lineTo(cx + 26f * s, cy - 12f * s)
        lineTo(cx + 18f * s, cy + 34f * s)
        lineTo(cx, cy + 42f * s)
        lineTo(cx - 18f * s, cy + 34f * s)
        lineTo(cx - 26f * s, cy - 12f * s)
        close()
    }
    drawPath(
        path = crystal,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF00E5FF), Color(0xFF7C4DFF), Color(0xFFFF2BD6)),
            start = Offset(cx - 24f * s, cy - 38f * s),
            end = Offset(cx + 24f * s, cy + 40f * s)
        )
    )
    drawPath(
        path = crystal,
        color = Color.White.copy(alpha = 0.8f),
        style = Stroke(width = 2.2f * s, join = StrokeJoin.Round)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.35f),
        start = Offset(cx, cy - 40f * s),
        end = Offset(cx, cy + 42f * s),
        strokeWidth = 1.6f * s
    )
    drawLine(
        color = Color.White.copy(alpha = 0.35f),
        start = Offset(cx - 26f * s, cy - 12f * s),
        end = Offset(cx + 26f * s, cy - 12f * s),
        strokeWidth = 1.6f * s
    )
    drawLine(
        color = Color.White.copy(alpha = 0.25f),
        start = Offset(cx - 18f * s, cy + 34f * s),
        end = Offset(cx + 18f * s, cy + 34f * s),
        strokeWidth = 1.4f * s
    )
    drawCircle(
        Color.White.copy(alpha = 0.85f),
        radius = 3f * s,
        center = Offset(cx - 11f * s, cy - 19f * s)
    )
}

private fun DrawScope.drawHolidayCake(cx: Float, cy: Float, s: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x55FFD1DC), Color.Transparent),
            center = Offset(cx, cy),
            radius = 52f * s
        ),
        radius = 52f * s,
        center = Offset(cx, cy)
    )
    drawRoundRect(
        color = Color(0xFFE0E0E0),
        topLeft = Offset(cx - 40f * s, cy + 30f * s),
        size = Size(80f * s, 7f * s),
        cornerRadius = CornerRadius(4f * s)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFFFCCBC), Color(0xFFFFAB91)),
            startY = cy + 2f * s,
            endY = cy + 32f * s
        ),
        topLeft = Offset(cx - 34f * s, cy + 4f * s),
        size = Size(68f * s, 28f * s),
        cornerRadius = CornerRadius(10f * s)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFFFF1F1), Color(0xFFFFC1CC)),
            startY = cy - 20f * s,
            endY = cy + 10f * s
        ),
        topLeft = Offset(cx - 26f * s, cy - 16f * s),
        size = Size(52f * s, 26f * s),
        cornerRadius = CornerRadius(9f * s)
    )
    val glaze = Path().apply {
        moveTo(cx - 26f * s, cy - 4f * s)
        cubicTo(cx - 16f * s, cy + 4f * s, cx - 10f * s, cy - 12f * s, cx, cy - 4f * s)
        cubicTo(cx + 10f * s, cy + 4f * s, cx + 16f * s, cy - 12f * s, cx + 26f * s, cy - 4f * s)
        lineTo(cx + 26f * s, cy - 8f * s)
        lineTo(cx - 26f * s, cy - 8f * s)
        close()
    }
    drawPath(glaze, color = Color(0xFFFF7A9A))
    listOf(-16f, 0f, 16f).forEachIndexed { index, x ->
        drawCircle(
            color = if (index == 1) Color(0xFFE53935) else Color(0xFFAD1457),
            radius = 3.4f * s,
            center = Offset(cx + x * s, cy - 9f * s)
        )
    }
    drawRoundRect(
        color = Color(0xFF80DEEA),
        topLeft = Offset(cx - 3f * s, cy - 34f * s),
        size = Size(6f * s, 18f * s),
        cornerRadius = CornerRadius(2f * s)
    )
    val flame = Path().apply {
        moveTo(cx, cy - 50f * s)
        cubicTo(cx + 6f * s, cy - 42f * s, cx + 5f * s, cy - 36f * s, cx, cy - 34f * s)
        cubicTo(cx - 5f * s, cy - 36f * s, cx - 6f * s, cy - 42f * s, cx, cy - 50f * s)
        close()
    }
    drawPath(
        path = flame,
        brush = Brush.verticalGradient(
            listOf(Color(0xFFFFF59D), Color(0xFFFF9800)),
            startY = cy - 50f * s,
            endY = cy - 34f * s
        )
    )
}

private fun DrawScope.drawDiamondCup(cx: Float, cy: Float, s: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x5581D4FA), Color.Transparent),
            center = Offset(cx, cy),
            radius = 54f * s
        ),
        radius = 54f * s,
        center = Offset(cx, cy)
    )
    listOf(-1f, 1f).forEach { dir ->
        drawArc(
            color = Color(0xFF64B5F6),
            startAngle = if (dir < 0) 90f else 270f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx + if (dir < 0) -40f * s else 20f * s, cy - 26f * s),
            size = Size(20f * s, 26f * s),
            style = Stroke(width = 5f * s, cap = StrokeCap.Round)
        )
    }
    val cup = Path().apply {
        moveTo(cx - 26f * s, cy - 28f * s)
        lineTo(cx + 26f * s, cy - 28f * s)
        cubicTo(cx + 25f * s, cy + 2f * s, cx + 14f * s, cy + 14f * s, cx, cy + 16f * s)
        cubicTo(cx - 14f * s, cy + 14f * s, cx - 25f * s, cy + 2f * s, cx - 26f * s, cy - 28f * s)
        close()
    }
    drawPath(
        path = cup,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFE1F5FE), Color(0xFF81D4FA), Color(0xFF0288D1)),
            start = Offset(cx - 24f * s, cy - 26f * s),
            end = Offset(cx + 24f * s, cy + 16f * s)
        )
    )
    drawPath(
        path = cup,
        color = Color.White.copy(alpha = 0.8f),
        style = Stroke(width = 2f * s, join = StrokeJoin.Round)
    )
    drawRoundRect(
        color = Color(0xFF4FC3F7),
        topLeft = Offset(cx - 6f * s, cy + 14f * s),
        size = Size(12f * s, 18f * s),
        cornerRadius = CornerRadius(4f * s)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(
            listOf(Color(0xFFB3E5FC), Color(0xFF0288D1), Color(0xFFB3E5FC))
        ),
        topLeft = Offset(cx - 26f * s, cy + 30f * s),
        size = Size(52f * s, 9f * s),
        cornerRadius = CornerRadius(4.5f * s)
    )
    val diamond = Path().apply {
        moveTo(cx, cy - 18f * s)
        lineTo(cx + 10f * s, cy - 6f * s)
        lineTo(cx, cy + 8f * s)
        lineTo(cx - 10f * s, cy - 6f * s)
        close()
    }
    drawPath(diamond, color = Color.White.copy(alpha = 0.72f))
    drawLine(
        color = Color.White.copy(alpha = 0.6f),
        start = Offset(cx - 18f * s, cy - 22f * s),
        end = Offset(cx - 10f * s, cy - 22f * s),
        strokeWidth = 2f * s,
        cap = StrokeCap.Round
    )
    listOf(
        Offset(cx + 34f * s, cy - 30f * s) to 3f,
        Offset(cx - 34f * s, cy - 12f * s) to 2.2f,
        Offset(cx + 28f * s, cy + 20f * s) to 2f
    ).forEach { (point, radius) ->
        drawCircle(Color(0xFFFFF59D), radius = radius * s, center = point)
    }
}
