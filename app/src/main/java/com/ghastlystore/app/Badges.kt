package com.ghastlystore.app

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val CreatorGold = Color(0xFFFFC94D)

/**
 * Палитра бейджа в стиле Material 3 Expressive: мягкий верх, насыщенная
 * середина и глубокий низ — капсула выглядит как маленький стеклянный чип.
 */
private data class BadgePalette(
    val top: Color,
    val middle: Color,
    val bottom: Color,
    val content: Color
)

private fun badgePalette(kind: BadgeKind): BadgePalette = when (kind) {
    BadgeKind.CREATOR -> BadgePalette(
        top = Color(0xFFFFE9A8),
        middle = Color(0xFFFFC94D),
        bottom = Color(0xFFE09A12),
        content = Color(0xFF3A2400)
    )
    BadgeKind.MODERATOR -> BadgePalette(
        top = Color(0xFFFFB4A6),
        middle = Color(0xFFF4716B),
        bottom = Color(0xFFC6362E),
        content = Color.White
    )
    BadgeKind.DEVELOPER -> BadgePalette(
        top = Color(0xFFB3C6FF),
        middle = Color(0xFF6D8BF5),
        bottom = Color(0xFF3F52C4),
        content = Color.White
    )
    BadgeKind.TESTER -> BadgePalette(
        top = Color(0xFFB0F5DD),
        middle = Color(0xFF4FD0A4),
        bottom = Color(0xFF167F5C),
        content = Color.White
    )
    BadgeKind.BRO -> BadgePalette(
        top = Color(0xFFFFD9B0),
        middle = Color(0xFFFF9A55),
        bottom = Color(0xFFD9561B),
        content = Color.White
    )
}

/**
 * Бейдж профиля: премиальная капсула с градиентом, тонкой полупрозрачной
 * обводкой 1.dp и мягким бликом сверху. Нажатие открывает описание бейджа.
 */
@Composable
fun BadgeChip(
    kind: BadgeKind,
    size: Dp = 22.dp,
    onClick: (() -> Unit)? = null
) {
    val palette = badgePalette(kind)
    val clickModifier = if (onClick != null) Modifier.springClick(onClick) else Modifier

    Box(
        modifier = Modifier
            .size(size)
            .then(clickModifier)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(palette.top, palette.middle, palette.bottom)
                )
            )
            // Тонкая светлая обводка — «стеклянный» край капсулы.
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.36f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        // Блик сверху и мягкая тень снизу: объём без тяжёлых эффектов.
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            val shine = Offset(w * 0.33f, h * 0.24f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.40f), Color.Transparent),
                    center = shine,
                    radius = w * 0.56f
                ),
                radius = w * 0.56f,
                center = shine
            )
            val base = Offset(w * 0.62f, h * 1.05f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.20f), Color.Transparent),
                    center = base,
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = base
            )
        }

        when (kind) {
            BadgeKind.BRO -> {
                val textSize = with(LocalDensity.current) { (size * 0.30f).toSp() }
                Text(
                    text = "BRO",
                    color = palette.content,
                    fontSize = textSize,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.2.sp
                )
            }

            BadgeKind.CREATOR -> Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = kind.label,
                tint = palette.content,
                modifier = Modifier.size(size * 0.60f)
            )

            BadgeKind.DEVELOPER -> Icon(
                imageVector = Icons.Rounded.Code,
                contentDescription = kind.label,
                tint = palette.content,
                modifier = Modifier.size(size * 0.58f)
            )

            BadgeKind.TESTER -> Icon(
                imageVector = Icons.Rounded.Science,
                contentDescription = kind.label,
                tint = palette.content,
                modifier = Modifier.size(size * 0.58f)
            )

            BadgeKind.MODERATOR -> Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = kind.label,
                tint = palette.content,
                modifier = Modifier.size(size * 0.58f)
            )
        }
    }
}

/** Ряд бейджей рядом с ником: по умолчанию максимум два. */
@Composable
fun BadgesRow(
    badges: List<BadgeKind>,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    max: Int = 2,
    onBadgeClick: (BadgeKind) -> Unit = {}
) {
    // Жёлтый бейдж «Создатель» не дублируем: у !Ghastly уже есть
    // эксклюзивная сине-зелёная галочка создателя рядом с ником.
    val visible = badges.filter { it != BadgeKind.CREATOR }
    if (visible.isEmpty()) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        visible.take(max.coerceAtLeast(1)).forEach { kind ->
            BadgeChip(kind = kind, size = size, onClick = { onBadgeClick(kind) })
        }
    }
}

/**
 * Крупный просмотр бейджа: фон приложения размывается снаружи,
 * бейдж пружинно вырастает в центр, ниже — название и за что выдан,
 * внизу круглая кнопка ✕.
 */
@Composable
fun BadgeZoomOverlay(kind: BadgeKind, onDismiss: () -> Unit) {
    var shown by remember(kind) { mutableStateOf(false) }
    LaunchedEffect(kind) { shown = true }

    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.2f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "badgeZoomScale"
    )
    val scrim by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(200),
        label = "badgeZoomScrim"
    )
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f * scrim))
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 26.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = scale.coerceIn(0f, 1f)
                }
        ) {
            BadgeChip(kind = kind, size = 168.dp)
            Spacer(Modifier.height(24.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CardShape,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = kind.label,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "ЗА ЧТО ВЫДАН",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = kind.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(26.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size(60.dp)
                    .springClick(onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

/**
 * Панелька за аватаркой и ником: цвет + 4 эксклюзивных узора.
 * PLAIN рисует мягкий тематический градиент.
 */
@Composable
fun BannerBox(
    style: BannerStyle,
    bannerColor: Long,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val base = if (bannerColor != 0L) Color(bannerColor) else MaterialTheme.colorScheme.primary
    val accentA = MaterialTheme.colorScheme.tertiary
    val accentB = MaterialTheme.colorScheme.secondary
    val plainBrush = if (bannerColor != 0L) {
        Brush.linearGradient(
            listOf(base.copy(alpha = 0.95f), base.copy(alpha = 0.62f))
        )
    } else {
        softGradient()
    }

    Box(modifier = modifier.background(plainBrush)) {
        when (style) {
            BannerStyle.PLAIN -> Unit

            BannerStyle.AURORA -> Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(base.copy(alpha = 0.75f), Color.Transparent),
                        center = Offset(w * 0.18f, h * 0.15f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.18f, h * 0.15f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentA.copy(alpha = 0.62f), Color.Transparent),
                        center = Offset(w * 0.92f, h * 0.35f),
                        radius = w * 0.7f
                    ),
                    radius = w * 0.7f,
                    center = Offset(w * 0.92f, h * 0.35f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentB.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(w * 0.55f, h * 1.05f),
                        radius = w * 0.8f
                    ),
                    radius = w * 0.8f,
                    center = Offset(w * 0.55f, h * 1.05f)
                )
            }

            BannerStyle.GRID -> Canvas(modifier = Modifier.matchParentSize()) {
                val step = 18.dp.toPx()
                val line = Color.White.copy(alpha = 0.16f)
                val stroke = 1.dp.toPx()
                var x = 0f
                while (x <= size.width) {
                    drawLine(line, Offset(x, 0f), Offset(x, size.height), stroke)
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(line, Offset(0f, y), Offset(size.width, y), stroke)
                    y += step
                }
            }

            BannerStyle.WAVES -> Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val waves = listOf(
                    Color.White.copy(alpha = 0.22f) to 0.0f,
                    accentA.copy(alpha = 0.30f) to 0.18f,
                    accentB.copy(alpha = 0.24f) to 0.36f
                )
                waves.forEach { (color, offset) ->
                    val path = Path()
                    val amplitude = h * 0.10f
                    val baseline = h * (0.55f + offset)
                    path.moveTo(0f, baseline)
                    var px = 0f
                    while (px <= w) {
                        val py = baseline + sin((px / w) * 4f * PI.toFloat()) * amplitude
                        path.lineTo(px, py)
                        px += w / 64f
                    }
                    path.lineTo(w, h)
                    path.lineTo(0f, h)
                    path.close()
                    drawPath(path, color)
                }
            }

            BannerStyle.CONFETTI -> Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val palette = listOf(
                    Color.White.copy(alpha = 0.38f),
                    accentA.copy(alpha = 0.5f),
                    accentB.copy(alpha = 0.45f),
                    CreatorGold.copy(alpha = 0.55f)
                )
                for (i in 0 until 44) {
                    val fx = ((i * 37) % 100) / 100f
                    val fy = ((i * 53) % 100) / 100f
                    val radius = (1.4f + (i % 4) * 0.7f).dp.toPx()
                    drawCircle(
                        color = palette[i % palette.size],
                        radius = radius,
                        center = Offset(w * fx, h * fy)
                    )
                }
            }
        }
        // matchParentSize вместо fillMaxSize: панелька часто лежит в
        // LazyColumn, где высота не ограничена. fillMaxSize в таком случае
        // получал высоту 0, и узоры просто не рисовались.
        MaterialYouMotif(modifier = Modifier.matchParentSize())
        content()
    }
}

/** Обводка вокруг превью-кружка в настройках. */
@Composable
fun BannerSwatch(
    style: BannerStyle,
    color: Long,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val outline = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = modifier
            .size(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Transparent)
    ) {
        BannerBox(
            style = style,
            bannerColor = color,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(0.dp)
            )
        }
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = outline,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()),
                style = Stroke(width = (if (selected) 2.6f else 1.2f).dp.toPx())
            )
        }
    }
}
