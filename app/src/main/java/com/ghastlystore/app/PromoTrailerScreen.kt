package com.ghastlystore.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Полноэкранный промо-трейлер GhastlyStore для записи в TikTok.
 *
 * Вертикальный кадр 9:16, автоматический таймлайн ~21 секунда,
 * пять сцен и постоянная плашка «Подробнее в ТГК: @ghastlystore».
 * Всё оформление — Google Pixel / Material You: динамическая палитра,
 * мягкие фоновые формы (клевер, зубчатый круг, капсулы, волны) и
 * пружинные появления spring(dampingRatio = 0.75f, stiffness = StiffnessLow).
 *
 * Управление: двойной тап в конце — выход, двойной тап в середине —
 * повтор с начала. Крестик в углу закрывает трейлер сразу.
 */
@Composable
fun PromoTrailerScreen(state: StoreState) {
    BackHandler { state.promoTrailerOpen = false }
    HideSystemBarsForTrailer()

    var runId by remember { mutableIntStateOf(0) }
    var elapsedMs by remember { mutableLongStateOf(0L) }

    // Плавные часы трейлера: идут по кадрам, чтобы фон «дышал» без рывков.
    LaunchedEffect(runId) {
        elapsedMs = 0L
        var startedAt = 0L
        while (true) {
            withFrameNanos { now ->
                if (startedAt == 0L) startedAt = now
                elapsedMs = ((now - startedAt) / 1_000_000L).coerceAtMost(TRAILER_TOTAL_MS)
            }
            if (elapsedMs >= TRAILER_TOTAL_MS) break
        }
    }

    val scene = when {
        elapsedMs < SCENE_1_END -> 0
        elapsedMs < SCENE_2_END -> 1
        elapsedMs < SCENE_3_END -> 2
        elapsedMs < SCENE_4_END -> 3
        else -> 4
    }
    val phase = elapsedMs / 1000f
    val latestElapsed by rememberUpdatedState(elapsedMs)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.30f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Гарантируем вертикальный кадр 9:16: на вытянутых экранах сверху
        // и снизу остаются мягкие поля, как у настоящего TikTok-видео.
        val frameHeight = min(maxHeight.value, maxWidth.value * 16f / 9f).dp
        val frameWidth = frameHeight * 9f / 16f

        Box(
            modifier = Modifier
                .width(frameWidth)
                .height(frameHeight)
                .clip(RoundedCornerShape(34.dp))
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (latestElapsed >= TRAILER_TOTAL_MS - 500L) {
                                state.promoTrailerOpen = false
                            } else {
                                runId += 1
                            }
                        }
                    )
                }
        ) {
            PixelBackdrop(phase = phase)

            AnimatedContent(
                targetState = scene,
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    sceneSpringEnter() togetherWith sceneSpringExit()
                },
                label = "promoScene"
            ) { index ->
                when (index) {
                    0 -> SceneIntro()
                    1 -> SceneAvatars(phase = phase)
                    2 -> SceneStore(phase = phase)
                    3 -> SceneCommunity(phase = phase)
                    else -> SceneFinale(phase = phase)
                }
            }

            // Плашка внизу кадра — видна на протяжении всего трейлера,
            // кроме финала: там есть своя крупная Material You-плашка.
            if (scene != 4) {
                PromoTelegramPlate(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 18.dp)
                )
            }

            // Подсказка про управление: не мешает кадру, появляется через 1,5 сек.
            TrailerHint(
                elapsedMs = elapsedMs,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp)
            )

            CloseTrailerButton(
                onClick = { state.promoTrailerOpen = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 16.dp, end = 16.dp)
            )
        }
    }
}

// --------------------------------------------------------------- таймлайн

private const val TRAILER_TOTAL_MS = 21_000L
private const val SCENE_1_END = 3_500L
private const val SCENE_2_END = 8_500L
private const val SCENE_3_END = 13_000L
private const val SCENE_4_END = 17_500L

/** Внутри сцены 1: вопрос держится 1,65 сек, дальше — логотип и название. */
private const val INTRO_QUESTION_MS = 1_650L

/** Пружина из брифа: мягкая, с лёгким перелётом, но без «резинки». */
private fun <T> promoSpring(): FiniteAnimationSpec<T> = spring(
    dampingRatio = 0.75f,
    stiffness = Spring.StiffnessLow
)

private fun sceneSpringEnter() =
    fadeIn(animationSpec = promoSpring()) +
        slideInVertically(animationSpec = promoSpring()) { it / 7 }

private fun sceneSpringExit() =
    fadeOut(animationSpec = promoSpring()) +
        slideOutVertically(animationSpec = promoSpring()) { -it / 9 }

/**
 * Появление элемента на пружине. delayMs позволяет выстраивать
 * очередь: логотип, заголовок, подпись, карточки.
 */
@Composable
private fun rememberSpringIn(delayMs: Long = 0L): Float {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMs > 0L) delay(delayMs)
        started = true
    }
    val value by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = promoSpring(),
        label = "promoSpringIn"
    )
    return value
}

// --------------------------------------------------------------- сцена 1

/**
 * Сцена 1 (0–3,5 сек): крупный вопрос по центру кадра, затем пружинный
 * переход к логотипу и тексту «Встречай GhastlyStore!».
 */
@Composable
private fun SceneIntro() {
    var brandRevealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(INTRO_QUESTION_MS)
        brandRevealed = true
    }

    AnimatedContent(
        targetState = brandRevealed,
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
        transitionSpec = { sceneSpringEnter() togetherWith sceneSpringExit() },
        label = "promoIntroSwap"
    ) { revealed ->
        if (revealed) IntroBrand() else IntroQuestion()
    }
}

/** Первый кадр: вопрос, который цепляет зрителя в первые секунды TikTok. */
@Composable
private fun IntroQuestion() {
    val question = rememberSpringIn(40)
    val chip = rememberSpringIn(430)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 90.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Устал искать крутые моды, виджеты и иконки без вирусов?",
            fontSize = 33.sp,
            lineHeight = 41.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.9).sp,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                alpha = question.coerceIn(0f, 1f)
                translationY = (1f - question) * 48f
                val scale = 0.88f + 0.12f * question
                scaleX = scale
                scaleY = scale
            }
        )
        Spacer(Modifier.height(20.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.graphicsLayer {
                alpha = chip.coerceIn(0f, 1f)
                translationY = (1f - chip) * 26f
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = Color(0xFF1E9E55),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Проверено сообществом",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/** Второй кадр сцены 1: логотип и «Встречай GhastlyStore!». */
@Composable
private fun IntroBrand() {
    val logo = rememberSpringIn(0)
    val title = rememberSpringIn(150)
    val subtitle = rememberSpringIn(330)
    val chip = rememberSpringIn(520)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(148.dp)
                .graphicsLayer {
                    val scale = 0.35f + 0.65f * logo
                    scaleX = scale
                    scaleY = scale
                    alpha = logo.coerceIn(0f, 1f)
                    rotationZ = (1f - logo) * -18f
                },
            contentAlignment = Alignment.Center
        ) {
            PromoLogo(Modifier.fillMaxSize())
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = buildAnnotatedString {
                append("Встречай\n")
                withStyle(
                    SpanStyle(
                        brush = Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary
                            )
                        )
                    )
                ) {
                    append("GhastlyStore")
                }
                append("!")
            },
            fontSize = 36.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.2).sp,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                alpha = title.coerceIn(0f, 1f)
                translationY = (1f - title) * 46f
            }
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Твой Pixel-магазин\nприложений и модов",
            fontSize = 17.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                alpha = subtitle.coerceIn(0f, 1f)
                translationY = (1f - subtitle) * 30f
            }
        )
        Spacer(Modifier.height(22.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.graphicsLayer {
                alpha = chip.coerceIn(0f, 1f)
                translationY = (1f - chip) * 22f
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = Color(0xFF1E9E55),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Material You · Google Pixel",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/** Логотип-«цветок» в стиле Pixel: восемь мягких лепестков и свечение. */
@Composable
private fun PromoLogo(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.42f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.34f), Color.Transparent),
                center = center,
                radius = radius * 1.55f
            ),
            radius = radius * 1.55f,
            center = center
        )
        val path = pixelFlowerPath(center, radius, lobes = 8, depth = 0.17f, rotation = -0.2f)
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(primary, tertiary),
                start = Offset(center.x - radius, center.y - radius),
                end = Offset(center.x + radius, center.y + radius)
            )
        )
        drawPath(
            path = pixelFlowerPath(
                center, radius * 0.99f, lobes = 8, depth = 0.17f, rotation = -0.2f
            ),
            color = Color.White.copy(alpha = 0.28f),
            style = Stroke(width = radius * 0.045f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.22f),
            radius = radius * 0.30f,
            center = Offset(center.x - radius * 0.22f, center.y - radius * 0.26f)
        )
    }
}

// --------------------------------------------------------------- сцена 2

private data class PromoAvatar(
    val shape: AvatarShapeKind,
    val imageRes: Int,
    val label: String
)

private val promoAvatars = listOf(
    PromoAvatar(AvatarShapeKind.FLOWER, R.drawable.promo_avatar_1, "Цветок"),
    PromoAvatar(AvatarShapeKind.CIRCLE, R.drawable.promo_avatar_2, "Круг"),
    PromoAvatar(AvatarShapeKind.SQUIRKLE, R.drawable.promo_avatar_3, "Сквиркл"),
    PromoAvatar(AvatarShapeKind.CLOVER, R.drawable.promo_avatar_1, "Волнистый")
)

@Composable
private fun SceneAvatars(phase: Float) {
    val title = rememberSpringIn(0)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 20.dp, end = 20.dp, top = 64.dp, bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PromoHeadline(
            title = "Уникальные формы аватарок",
            subtitle = "и кастомизация профиля",
            progress = title
        )
        Spacer(Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                promoAvatars.take(2).forEachIndexed { index, avatar ->
                    AvatarCard(avatar = avatar, index = index, phase = phase)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                promoAvatars.drop(2).forEachIndexed { index, avatar ->
                    AvatarCard(avatar = avatar, index = index + 2, phase = phase)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Пять форм · фото внутри остаётся ровным",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer { alpha = title.coerceIn(0f, 1f) }
        )
    }
}

@Composable
private fun AvatarCard(avatar: PromoAvatar, index: Int, phase: Float) {
    val enter = rememberSpringIn(140L + index * 95L)
    val bob = sin(phase * 1.35f + index * 1.7f) * 5f
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.82f),
        tonalElevation = 2.dp,
        shadowElevation = 4.dp,
        modifier = Modifier
            .size(width = 142.dp, height = 152.dp)
            .graphicsLayer {
                val scale = 0.72f + 0.28f * enter
                scaleX = scale
                scaleY = scale
                alpha = enter.coerceIn(0f, 1f)
                translationY = (1f - enter) * 60f + bob
            }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CookieAvatar(
                imageUrl = "",
                imageRes = avatar.imageRes,
                name = "G",
                size = 96.dp,
                shape = avatar.shape,
                spin = true
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = avatar.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// --------------------------------------------------------------- сцена 3

private data class PromoAppCard(
    val name: String,
    val subtitle: String,
    val color: Long,
    val letter: String,
    val rating: String,
    val creator: Boolean
)

private val promoApps = listOf(
    PromoAppCard(
        name = "Pixel Icon Pack",
        subtitle = "Моды · 240 иконок",
        color = 0xFFF2E7FA,
        letter = "P",
        rating = "4.9",
        creator = true
    ),
    PromoAppCard(
        name = "Ghastly Launcher",
        subtitle = "Лаунчер · Pixel 9",
        color = 0xFFDDF3E2,
        letter = "G",
        rating = "5.0",
        creator = true
    ),
    PromoAppCard(
        name = "Focus Flow",
        subtitle = "Приложение · Таймер",
        color = 0xFFDDECFC,
        letter = "F",
        rating = "4.8",
        creator = false
    )
)

@Composable
private fun SceneStore(phase: Float) {
    val title = rememberSpringIn(0)
    val label = rememberSpringIn(220)
    val button = rememberSpringIn(640)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 20.dp, end = 20.dp, top = 58.dp, bottom = 100.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PromoHeadline(
            title = "Выкладывай свои приложения",
            subtitle = "и качай лучшие моды",
            progress = title
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = label.coerceIn(0f, 1f) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = Color(0xFF1E9E55),
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "От создателя",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            promoApps.forEachIndexed { index, card ->
                PromoAppRow(card = card, index = index, phase = phase)
            }
        }
        Spacer(Modifier.height(18.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = button.coerceIn(0f, 1f)
                    translationY = (1f - button) * 34f
                }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Опубликовать свой мод / приложение",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun PromoAppRow(card: PromoAppCard, index: Int, phase: Float) {
    val enter = rememberSpringIn(120L + index * 120L)
    val bob = sin(phase * 0.9f + index) * 2.5f
    val container = Color(card.color)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enter.coerceIn(0f, 1f)
                translationX = (1f - enter) * 120f
                translationY = bob
                val scale = 0.92f + 0.08f * enter
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(24.dp))
            .background(container)
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            PastelTitleColor.copy(alpha = 0.16f),
                            PastelTitleColor.copy(alpha = 0.05f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = card.letter,
                fontSize = 21.sp,
                fontWeight = FontWeight.Black,
                color = PastelTitleColor
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = card.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = PastelTitleColor,
                    maxLines = 1
                )
                if (card.creator) {
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = Color(0xFF1E9E55),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = card.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = PastelBodyColor
            )
        }
        Spacer(Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = StarAmber,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = card.rating,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = PastelTitleColor
            )
        }
    }
}

// --------------------------------------------------------------- сцена 4

@Composable
private fun SceneCommunity(phase: Float) {
    val title = rememberSpringIn(0)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 20.dp, end = 20.dp, top = 58.dp, bottom = 100.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PromoHeadline(
            title = "Лента, чаты с огоньками",
            subtitle = "и комьюнити внутри",
            progress = title
        )
        Spacer(Modifier.height(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            CommunityPostCard(phase = phase)
            CommunityCommentCard(phase = phase)
            CommunityChatCard(phase = phase)
        }
    }
}

@Composable
private fun CommunityPostCard(phase: Float) {
    val enter = rememberSpringIn(120L)
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enter.coerceIn(0f, 1f)
                translationY = (1f - enter) * 52f + sin(phase * 1.1f) * 2f
                val scale = 0.9f + 0.1f * enter
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            CookieAvatar(
                imageUrl = "",
                imageRes = R.drawable.promo_avatar_3,
                name = "A",
                size = 38.dp,
                shape = AvatarShapeKind.COOKIE,
                spin = true
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "ghost_mods",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = Color(0xFF1E9E55),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "только что",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Собрал новый иконочный пак в стиле Pixel — уже в магазине.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "128",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(14.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChatBubble,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "24",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CommunityCommentCard(phase: Float) {
    val enter = rememberSpringIn(250L)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.82f),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enter.coerceIn(0f, 1f)
                translationY = (1f - enter) * 48f + sin(phase * 1.4f) * 2f
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CookieAvatar(
                imageUrl = "",
                imageRes = R.drawable.promo_avatar_1,
                name = "M",
                size = 32.dp,
                shape = AvatarShapeKind.FLOWER,
                spin = true
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = "Форма цветка — просто огонь",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            FlameChip(count = 12)
        }
    }
}

@Composable
private fun CommunityChatCard(phase: Float) {
    val enter = rememberSpringIn(380L)
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enter.coerceIn(0f, 1f)
                translationY = (1f - enter) * 54f + sin(phase * 1.2f) * 2f
            }
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CookieAvatar(
                imageUrl = "",
                imageRes = R.drawable.promo_avatar_2,
                name = "P",
                size = 38.dp,
                shape = AvatarShapeKind.CIRCLE,
                spin = true
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Pixel Community",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(5.dp))
                    FlameChip(count = 7, compact = true)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Новый мод уже в магазине 🔥",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Send,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun FlameChip(count: Int, compact: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xFFFFE0B2),
        contentColor = Color(0xFF8A4B00)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 2.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = Color(0xFFE8710A),
                modifier = Modifier.size(if (compact) 12.dp else 15.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// --------------------------------------------------------------- сцена 5

@Composable
private fun SceneFinale(phase: Float) {
    val icon = rememberSpringIn(0)
    val name = rememberSpringIn(240)
    val badge = rememberSpringIn(420)
    val glow = 0.86f + 0.14f * sin(phase * 1.6f)
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(302.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension * 0.405f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.34f * glow),
                            tertiary.copy(alpha = 0.16f * glow),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius * 1.55f
                    ),
                    radius = radius * 1.55f,
                    center = center
                )
                // Вращающаяся Pixel-форма позади иконки.
                rotate(degrees = phase * 18f, pivot = center) {
                    drawPath(
                        path = pixelFlowerPath(
                            center = center,
                            radius = radius,
                            lobes = 12,
                            depth = 0.10f,
                            rotation = 0f
                        ),
                        color = primary.copy(alpha = 0.16f),
                        style = Stroke(width = radius * 0.11f)
                    )
                }
                rotate(degrees = -phase * 12f, pivot = center) {
                    drawCircle(
                        color = tertiary.copy(alpha = 0.20f),
                        radius = radius * 0.93f,
                        center = center,
                        style = Stroke(width = radius * 0.02f)
                    )
                }
            }

            Image(
                painter = painterResource(R.drawable.ic_launcher),
                contentDescription = "GhastlyStore",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(172.dp)
                    .graphicsLayer {
                        val scale = 0.45f + 0.55f * icon
                        scaleX = scale
                        scaleY = scale
                        alpha = icon.coerceIn(0f, 1f)
                        translationY = (1f - icon) * 52f
                    }
                    .shadow(
                        elevation = 30.dp,
                        shape = RoundedCornerShape(42.dp),
                        ambientColor = MaterialTheme.colorScheme.primary,
                        spotColor = MaterialTheme.colorScheme.tertiary
                    )
                    .clip(RoundedCornerShape(42.dp))
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "GhastlyStore",
            fontSize = 31.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.8).sp,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.graphicsLayer {
                alpha = name.coerceIn(0f, 1f)
                translationY = (1f - name) * 32f
            }
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Твой Pixel-магазин приложений и модов",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer { alpha = name.coerceIn(0f, 1f) }
        )
        Spacer(Modifier.height(18.dp))
        TelegramBadge(
            modifier = Modifier.graphicsLayer {
                alpha = badge.coerceIn(0f, 1f)
                translationY = (1f - badge) * 26f
                val scale = 0.9f + 0.1f * badge
                scaleX = scale
                scaleY = scale
            }
        )
    }
}

/** Плашка финала в стиле Material You: «Подробнее в ТГК: @ghastlystore». */
@Composable
private fun TelegramBadge(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        tonalElevation = 3.dp,
        shadowElevation = 10.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TelegramDot(size = 28.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                text = buildAnnotatedString {
                    append("Подробнее в ТГК: ")
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        append("@ghastlystore")
                    }
                },
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center
            )
        }
    }
}

// --------------------------------------------------------------- общие части

@Composable
private fun PromoHeadline(title: String, subtitle: String, progress: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            fontSize = 25.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.4).sp,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                alpha = progress.coerceIn(0f, 1f)
                translationY = (1f - progress) * 36f
            }
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = subtitle,
            fontSize = 23.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                alpha = progress.coerceIn(0f, 1f)
                translationY = (1f - progress) * 30f
            }
        )
    }
}

@Composable
private fun PromoTelegramPlate(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.78f),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        shadowElevation = 10.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TelegramDot(size = 26.dp)
            Spacer(Modifier.width(9.dp))
            Text(
                text = "Подробнее в ТГК: ",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "@ghastlystore",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun TelegramDot(size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.tertiary
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Send,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

@Composable
private fun TrailerHint(elapsedMs: Long, modifier: Modifier = Modifier) {
    val alpha = when {
        elapsedMs < 1_500L -> 0f
        elapsedMs > 4_000L -> 0f
        else -> 1f
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f * alpha),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f * alpha),
        modifier = modifier
    ) {
        Text(
            text = "двойной тап — повтор / выход",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun CloseTrailerButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.42f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
        modifier = modifier
            .size(38.dp)
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Закрыть трейлер",
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// --------------------------------------------------------------- фон Pixel

@Composable
private fun PixelBackdrop(phase: Float) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val secondary = MaterialTheme.colorScheme.secondary
    val background = MaterialTheme.colorScheme.background

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val t = phase * 0.55f

        // Мягкая база: палитра «дышит» вместе со сценой.
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    background,
                    primary.copy(alpha = 0.07f),
                    tertiary.copy(alpha = 0.09f),
                    background
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // Большие расфокусированные пятна света.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.17f), Color.Transparent),
                center = Offset(w * 0.14f, h * 0.20f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.14f, h * 0.20f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiary.copy(alpha = 0.15f), Color.Transparent),
                center = Offset(w * 0.88f, h * 0.72f),
                radius = w * 0.80f
            ),
            radius = w * 0.80f,
            center = Offset(w * 0.88f, h * 0.72f)
        )

        // Клевер (слева сверху) — медленно вращается и пульсирует.
        rotate(degrees = sin(t * 0.7f) * 22f, pivot = Offset(w * 0.13f, h * 0.13f)) {
            drawPath(
                path = cloverPath(
                    center = Offset(w * 0.13f, h * 0.13f),
                    radius = w * 0.115f * (1f + 0.08f * sin(t * 1.3f))
                ),
                color = primary.copy(alpha = 0.10f)
            )
        }

        // Зубчатый круг (справа сверху) — как шестерёнка Pixel.
        rotate(degrees = t * 9f, pivot = Offset(w * 0.88f, h * 0.20f)) {
            drawPath(
                path = toothedCirclePath(
                    center = Offset(w * 0.88f, h * 0.20f),
                    radius = w * 0.085f,
                    teeth = 14
                ),
                color = tertiary.copy(alpha = 0.11f)
            )
        }

        // Капсулы — плавают по диагонали.
        drawCapsule(
            center = Offset(w * 0.78f, h * 0.46f + sin(t) * h * 0.01f),
            length = w * 0.30f,
            thickness = w * 0.075f,
            angle = -28f + sin(t * 0.8f) * 8f,
            color = secondary.copy(alpha = 0.09f)
        )
        drawCapsule(
            center = Offset(w * 0.18f, h * 0.63f + cos(t * 0.9f) * h * 0.012f),
            length = w * 0.22f,
            thickness = w * 0.058f,
            angle = 24f - sin(t * 0.6f) * 7f,
            color = primary.copy(alpha = 0.08f)
        )
        drawCapsule(
            center = Offset(w * 0.62f, h * 0.87f),
            length = w * 0.17f,
            thickness = w * 0.045f,
            angle = -8f,
            color = tertiary.copy(alpha = 0.08f)
        )

        // Волны внизу — три мягких слоя.
        drawWave(
            baseY = h * 0.80f,
            amplitude = h * 0.012f,
            wavelength = w * 0.95f,
            phase = t * 1.5f,
            color = primary.copy(alpha = 0.07f),
            strokeWidth = w * 0.012f
        )
        drawWave(
            baseY = h * 0.86f,
            amplitude = h * 0.016f,
            wavelength = w * 1.25f,
            phase = t * 1.1f + 1.4f,
            color = tertiary.copy(alpha = 0.07f),
            strokeWidth = w * 0.010f
        )
        drawWave(
            baseY = h * 0.92f,
            amplitude = h * 0.010f,
            wavelength = w * 0.8f,
            phase = t * 1.8f + 3.1f,
            color = secondary.copy(alpha = 0.06f),
            strokeWidth = w * 0.008f
        )

        // Мелкие «пиксельные» точки.
        val dots = listOf(
            Offset(w * 0.32f, h * 0.30f),
            Offset(w * 0.58f, h * 0.23f),
            Offset(w * 0.24f, h * 0.48f),
            Offset(w * 0.90f, h * 0.58f),
            Offset(w * 0.70f, h * 0.68f)
        )
        dots.forEachIndexed { index, dot ->
            drawCircle(
                color = primary.copy(alpha = 0.10f + 0.05f * sin(t * 2f + index)),
                radius = w * (0.008f + 0.002f * (index % 3)),
                center = dot
            )
        }
    }
}

/** Мягкий клевер из четырёх окружностей — мотив Pixel. */
private fun cloverPath(center: Offset, radius: Float): Path {
    val path = Path()
    val petal = radius * 0.52f
    for (i in 0 until 4) {
        val angle = -PI.toFloat() / 2f + i * (PI.toFloat() / 2f)
        val cx = center.x + cos(angle) * radius * 0.44f
        val cy = center.y + sin(angle) * radius * 0.44f
        path.addOval(
            androidx.compose.ui.geometry.Rect(
                left = cx - petal,
                top = cy - petal,
                right = cx + petal,
                bottom = cy + petal
            )
        )
    }
    path.addOval(
        androidx.compose.ui.geometry.Rect(
            left = center.x - radius * 0.34f,
            top = center.y - radius * 0.34f,
            right = center.x + radius * 0.34f,
            bottom = center.y + radius * 0.34f
        )
    )
    return path
}

/** Зубчатый круг: чередование внешнего и внутреннего радиуса. */
private fun toothedCirclePath(center: Offset, radius: Float, teeth: Int): Path {
    val path = Path()
    val steps = teeth * 2
    for (i in 0..steps) {
        val angle = -PI / 2.0 + i * (2.0 * PI / steps)
        val r = if (i % 2 == 0) radius else radius * 0.78f
        val x = center.x + cos(angle).toFloat() * r
        val y = center.y + sin(angle).toFloat() * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.drawCapsule(
    center: Offset,
    length: Float,
    thickness: Float,
    angle: Float,
    color: Color
) {
    rotate(degrees = angle, pivot = center) {
        drawRoundRect(
            color = color,
            topLeft = Offset(center.x - length / 2f, center.y - thickness / 2f),
            size = Size(length, thickness),
            cornerRadius = CornerRadius(thickness / 2f, thickness / 2f)
        )
    }
}

private fun DrawScope.drawWave(
    baseY: Float,
    amplitude: Float,
    wavelength: Float,
    phase: Float,
    color: Color,
    strokeWidth: Float
) {
    val path = Path()
    val steps = 80
    for (i in 0..steps) {
        val x = size.width * i / steps
        val y = baseY + sin((x / wavelength) * 2f * PI.toFloat() + phase) * amplitude
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path = path, color = color, style = Stroke(width = strokeWidth))
}

/** Контур «цветка»: та же полярная формула, что у аватарок. */
private fun pixelFlowerPath(
    center: Offset,
    radius: Float,
    lobes: Int,
    depth: Float,
    rotation: Float
): Path {
    val path = Path()
    val steps = 240
    for (i in 0..steps) {
        val angle = -PI / 2.0 + rotation + (i.toDouble() / steps) * PI * 2.0
        val wave = cos(lobes * angle).toFloat()
        val r = radius * (1f - depth + depth * wave)
        val x = center.x + cos(angle).toFloat() * r
        val y = center.y + sin(angle).toFloat() * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

// --------------------------------------------------------------- системные бары

/**
 * Прячем статус-бар и панель навигации на время трейлера — кадр
 * остаётся чистым, как в настоящем промо-видео. При выходе бары
 * возвращаются автоматически.
 */
@Composable
private fun HideSystemBarsForTrailer() {
    val view = LocalView.current
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        }
        view.keepScreenOn = true

        onDispose {
            view.keepScreenOn = false
            controller?.show(WindowInsetsCompat.Type.systemBars())
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, true)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
