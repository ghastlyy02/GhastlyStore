package com.ghastlystore.app

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.tanh
import kotlinx.coroutines.launch

/** Точные корневые и карточные цвета Liquid Glass. */
internal val GhastlyGlassRootDark = Color(0xFF0B0D12)
internal val GhastlyGlassRootLight = Color(0xFFF2F4F8)
internal val GhastlyGlassCardDark = Color(0xFF151820)
internal val GhastlyGlassCardLight = Color(0xFFFFFFFF)

internal fun ghastlyGlassRootColor(dark: Boolean): Color =
    if (dark) GhastlyGlassRootDark else GhastlyGlassRootLight

internal fun ghastlyGlassCardColor(dark: Boolean): Color =
    if (dark) GhastlyGlassCardDark else GhastlyGlassCardLight

/**
 * Единственный допустимый блик Liquid Glass: тонкая 0.5dp верхняя дуга
 * с горизонтальным затуханием к краям. Боковые и нижняя стороны прозрачны —
 * никаких ореолов, радиальных подсветок и полных рамок.
 */
@Composable
internal fun Modifier.ghastlyTopGlint(
    shape: Shape = RoundedCornerShape(22.dp),
    dark: Boolean = LocalGhastlyDark.current,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    val centerAlpha = if (dark) 0.14f else 0.42f
    return this.drawWithContent {
        drawContent()
        if (size.width <= 1f || size.height <= 1f) return@drawWithContent
        val stroke = 0.5.dp.toPx()
        val insetW = (size.width - stroke).coerceAtLeast(1f)
        val insetH = (size.height - stroke).coerceAtLeast(1f)
        val outline = shape.createOutline(Size(insetW, insetH), layoutDirection, this)
        val brush = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.5f to Color.White.copy(alpha = centerAlpha),
            1f to Color.Transparent
        )
        clipRect(left = 0f, top = 0f, right = size.width, bottom = size.height * 0.5f) {
            translate(left = stroke * 0.5f, top = stroke * 0.5f) {
                val strokeStyle = Stroke(width = stroke)
                when (outline) {
                    is Outline.Rounded -> {
                        val rr = outline.roundRect
                        val radius = rr.topLeftCornerRadius
                        drawRoundRect(
                            brush = brush,
                            topLeft = Offset(rr.left, rr.top),
                            size = Size(rr.width, rr.height),
                            cornerRadius = radius,
                            style = strokeStyle
                        )
                    }
                    is Outline.Rectangle -> {
                        val rect = outline.rect
                        drawRect(
                            brush = brush,
                            topLeft = rect.topLeft,
                            size = rect.size,
                            style = strokeStyle
                        )
                    }
                    is Outline.Generic -> {
                        drawPath(
                            path = outline.path,
                            brush = brush,
                            style = strokeStyle
                        )
                    }
                }
            }
        }
    }
}

/**
 * Корневая непрозрачная поверхность Liquid Glass: экраны, вкладки и
 * вложенные оверлеи больше не просвечивают друг сквозь друга.
 */
@Composable
fun Modifier.ghastlyRootSurface(shape: Shape = RoundedCornerShape(0.dp)): Modifier {
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    if (!glass) return this
    val dark = LocalGhastlyDark.current
    val interaction = remember { MutableInteractionSource() }
    return this
        .background(ghastlyGlassRootColor(dark), shape)
        .clickable(
            interactionSource = interaction,
            indication = null,
            onClick = {}
        )
        .focusable()
}

/** Корневой цвет шторок Liquid Glass; MD3 сохраняет собственную палитру. */
@Composable
internal fun ghastlySheetContainerColor(default: Color): Color {
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    return if (glass) ghastlyGlassRootColor(LocalGhastlyDark.current) else default
}

/** Скругление обычных карточек: 22dp в Liquid Glass, исходное в MD3. */
@Composable
internal fun ghastlyCardShape(default: Dp = 24.dp): Shape {
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    return RoundedCornerShape(if (glass) 22.dp else default)
}

/**
 * AGSL-линза: только чистое преломление по закону Снеллиуса в узкой
 * приграничной SDF-фазе и RGB-дисперсия. Никаких аддитивных бликов,
 * rim/edge glow и белых ореолов — фаска лишь преломляет фон.
 */
private const val GHASTLY_LENS_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uRadius;
uniform float uFascia;
uniform float uEta;
uniform float uDispersion;
uniform float uChroma;
uniform float uMagnify;

float sdRoundBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 size = uSize;
    float2 c = size * 0.5;
    float2 halfSize = c;
    float r = min(uRadius, min(halfSize.x, halfSize.y));
    float2 pp = fragCoord - c;
    float d = -sdRoundBox(pp, halfSize, r);
    float2 samplePos = c + (fragCoord - c) / max(uMagnify, 0.05);
    float bendAmt = 0.0;
    float2 normal = float2(0.0, -1.0);
    if (d > 0.0 && d < uFascia) {
        float t = 1.0 - d / uFascia;
        float e = 1.5;
        float2 grad = float2(
            sdRoundBox(pp + float2(e, 0.0), halfSize, r) - sdRoundBox(pp - float2(e, 0.0), halfSize, r),
            sdRoundBox(pp + float2(0.0, e), halfSize, r) - sdRoundBox(pp - float2(0.0, e), halfSize, r)
        );
        float gl = length(grad);
        if (gl > 0.0001) {
            normal = grad / gl;
        }
        float sinI = clamp(t * 0.95, 0.0, 0.98);
        float sinT = sinI / max(uEta, 1.01);
        float deviation = sinI - sinT;
        float profile = t * (1.0 - t * 0.22);
        bendAmt = deviation * uFascia * profile * 1.45;
        samplePos = fragCoord + normal * bendAmt;
    }
    float2 clamped = clamp(samplePos, float2(0.0), size - float2(1.0));
    half4 col = content.eval(clamped);
    if (d > 0.0 && d < uFascia) {
        if (uDispersion > 0.001) {
            float disp = uDispersion * uFascia * 0.11;
            float2 off = normal * bendAmt * disp;
            half4 cr = content.eval(clamp(samplePos - off, float2(0.0), size - float2(1.0)));
            half4 cg = content.eval(clamp(samplePos, float2(0.0), size - float2(1.0)));
            half4 cb = content.eval(clamp(samplePos + off, float2(0.0), size - float2(1.0)));
            col = half4(cr.r, cg.g, cb.b, cg.a);
        }
        if (uChroma > 0.001) {
            float tc = 1.0 - d / uFascia;
            float edge = smoothstep(0.50, 1.0, tc) * uChroma;
            // Мягкий сине-призматический холодный оттенок только умножением:
            // без добавления яркости и без белой обводки.
            half3 tint = half3(
                mix(1.0, 0.80, edge),
                mix(1.0, 0.92, edge),
                1.0
            );
            col.rgb *= tint;
        }
    }
    return col;
}
"""

/** Точная тёмная дымка внешней капсулы: rgba(22, 24, 29, 0.64). */
private val GhastlyDarkSmoke: Color = Color(0xFF16181D).copy(alpha = 0.64f)

/** Точная светлая прохладная дымка: rgba(242, 245, 250, 0.70). */
private val GhastlyLightSmoke: Color = Color(0xFFF2F5FA).copy(alpha = 0.70f)

/** Дымка одиночных/сгруппированных пузырьков шапки. */
private val GhastlyDarkBubbleSmoke: Color = Color(0xFF222428).copy(alpha = 0.72f)
private val GhastlyLightBubbleSmoke: Color = Color(0xFFF2F5FA).copy(alpha = 0.76f)

private fun buildLensEffect(
    widthPx: Float,
    heightPx: Float,
    radiusPx: Float,
    fasciaPx: Float,
    eta: Float,
    dispersion: Float,
    chroma: Float,
    magnify: Float
): RenderEffect? {
    if (Build.VERSION.SDK_INT < 33) return null
    if (widthPx <= 1f || heightPx <= 1f) return null
    return try {
        val shader = RuntimeShader(GHASTLY_LENS_AGSL)
        shader.setFloatUniform("uSize", widthPx, heightPx)
        shader.setFloatUniform("uRadius", radiusPx)
        shader.setFloatUniform("uFascia", fasciaPx)
        shader.setFloatUniform("uEta", eta)
        shader.setFloatUniform("uDispersion", dispersion)
        shader.setFloatUniform("uChroma", chroma)
        shader.setFloatUniform("uMagnify", magnify)
        android.graphics.RenderEffect
            .createRuntimeShaderEffect(shader, "content")
            .asComposeRenderEffect()
    } catch (_: Throwable) {
        null
    }
}

private fun glassTabIcon(tab: AppTab, filled: Boolean): ImageVector = when (tab) {
    AppTab.APPS -> if (filled) Icons.Rounded.Apps else Icons.Outlined.Apps
    AppTab.GAMES -> if (filled) Icons.Rounded.Extension else Icons.Outlined.Extension
    AppTab.FEED -> if (filled) Icons.Rounded.Forum else Icons.Outlined.Forum
    AppTab.CHATS -> if (filled) Icons.Rounded.Chat else Icons.Outlined.Chat
    AppTab.NEWS -> if (filled) Icons.Rounded.Newspaper else Icons.Outlined.Newspaper
    AppTab.PROFILE -> if (filled) Icons.Rounded.Person else Icons.Outlined.Person
}

/**
 * Спокойная непрозрачная поверхность Liquid Glass для карточек, полей,
 * кнопок и вложенных элементов: #151820 / #FFFFFF, радиус 22dp,
 * единственное украшение — верхний блик 0.5dp. Без линзы, свечения и рамок.
 */
@Composable
fun GhastlyGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    cornerRadiusDp: Dp = 22.dp,
    pill: Boolean = false,
    dark: Boolean = LocalGhastlyDark.current,
    preset: GhastlyRefractionPreset = LocalGhastlyRefraction.current,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    refraction: Boolean = true,
    smokeOverride: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val fallbackInteraction = remember { MutableInteractionSource() }
    val interaction = interactionSource ?: fallbackInteraction
    val background = smokeOverride ?: ghastlyGlassCardColor(dark)
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .then(clickModifier)
            .ghastlyTopGlint(shape, dark),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Обёртка для существующих карточек/кнопок: рисует спокойную непрозрачную
 * поверхность позади контента, не меняя их собственный layout.
 */
@Composable
fun GhastlyGlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    cornerRadiusDp: Dp = 22.dp,
    pill: Boolean = false,
    glass: Boolean = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current,
    refraction: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        if (glass) {
            GhastlyGlassSurface(
                modifier = Modifier.matchParentSize(),
                shape = shape,
                cornerRadiusDp = cornerRadiusDp,
                pill = pill,
                refraction = false
            ) {}
        }
        content()
    }
}

/**
 * Одиночная круглая кнопка-пузырёк Liquid Glass: 44dp, тёмная/светлая
 * дымка, только верхний блик 0.5dp, иконка 22dp. Нажатие показывает
 * локальный круглый блик и пружинно сжимает иконку до 0.94f.
 */
@Composable
fun GhastlyHeaderBubbleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = LocalGhastlyDark.current
    val shape = CircleShape
    val smoke = if (dark) GhastlyDarkBubbleSmoke else GhastlyLightBubbleSmoke
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(shape)
            .background(smoke)
            .ghastlyTopGlint(shape, dark)
    ) {
        GhastlyHeaderBubbleSlot(
            action = GhastlyHeaderBubbleAction(icon, contentDescription, onClick),
            modifier = Modifier.matchParentSize()
        )
    }
}

/** Описание одного действия в группе пузырьков шапки. */
data class GhastlyHeaderBubbleAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
    val badge: (@Composable BoxScope.() -> Unit)? = null
)

@Composable
private fun GhastlyHeaderBubbleSlot(
    action: GhastlyHeaderBubbleAction,
    modifier: Modifier = Modifier
) {
    val dark = LocalGhastlyDark.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "glassHeaderBubbleScale"
    )
    val highlight = if (dark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.Black.copy(alpha = 0.06f)
    }
    val tint = if (dark) Color(0xFFF5F7FA) else Color(0xFF11161E)
    Box(
        modifier = modifier.clickable(
            interactionSource = interaction,
            indication = null,
            onClick = action.onClick
        ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (pressed) highlight else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = action.contentDescription,
                tint = tint,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
            )
        }
        action.badge?.invoke(this)
    }
}

/**
 * Группа соседних действий шапки Liquid Glass: одна общая горизонтальная
 * капсула высотой 44dp, радиус 22dp, внутренние поля 6dp, центры иконок
 * строго через 42dp, без внутренних разделителей.
 */
@Composable
fun GhastlyHeaderBubbleGroup(
    actions: List<GhastlyHeaderBubbleAction>,
    modifier: Modifier = Modifier
) {
    if (actions.isEmpty()) return
    val dark = LocalGhastlyDark.current
    val smoke = if (dark) GhastlyDarkBubbleSmoke else GhastlyLightBubbleSmoke
    if (actions.size == 1) {
        val shape = CircleShape
        Box(
            modifier = modifier
                .size(44.dp)
                .clip(shape)
                .background(smoke)
                .ghastlyTopGlint(shape, dark)
        ) {
            GhastlyHeaderBubbleSlot(
                action = actions[0],
                modifier = Modifier.matchParentSize()
            )
        }
        return
    }
    val shape = RoundedCornerShape(22.dp)
    val totalWidth = 6.dp * 2 + 42.dp * actions.size
    Box(
        modifier = modifier
            .width(totalWidth)
            .height(44.dp)
            .clip(shape)
            .background(smoke)
            .ghastlyTopGlint(shape, dark)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            actions.forEach { action ->
                GhastlyHeaderBubbleSlot(
                    action = action,
                    modifier = Modifier
                        .width(42.dp)
                        .fillMaxHeight()
                )
            }
        }
    }
}

/**
 * Нижняя плавающая капсула Liquid Glass строго по центру снизу:
 * высота 62dp, внутренние поля 5dp по вертикали и 6dp по горизонтали,
 * радиус 31dp, отступ снизу navigationBars + 14dp. Вкладки — строго
 * существующие разделы GhastlyStore, без лишних кнопок и аватарок.
 */
@Composable
fun GhastlyLiquidGlassNavBar(state: StoreState, modifier: Modifier = Modifier) {
    val backdrop = LocalGhastlyBackdrop.current
    val preset = LocalGhastlyRefraction.current
    val dark = LocalGhastlyDark.current
    val tabs = remember { AppTab.values().toList() }
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val schemePrimary = MaterialTheme.colorScheme.primary
    val activeText = schemePrimary
    val inactiveText = if (dark) {
        Color.White.copy(alpha = 0.90f)
    } else {
        Color(0xFF171A1E).copy(alpha = 0.78f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 14.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            val capsuleH = 62.dp
            val innerPadH = 6.dp
            val innerPadV = 5.dp
            val innerHeight = capsuleH - innerPadV * 2
            val dropHDp = innerHeight - 4.dp
            val capsuleW = minOf(maxWidth - 16.dp, 420.dp).coerceAtLeast(260.dp)
            val slotDp = (capsuleW - innerPadH * 2) / tabs.size
            val dropWDp = slotDp - 6.dp
            val capsuleShape = RoundedCornerShape(31.dp)
            val dropShape = RoundedCornerShape(50)
            val dropTopDp = innerPadV + 2.dp
            val fasciaDp = 12.dp

            val innerPadPx = with(density) { innerPadH.toPx() }
            val innerLeft = innerPadPx
            val innerRight = with(density) { capsuleW.toPx() } - innerPadPx
            val capHpx = with(density) { capsuleH.toPx() }
            val dropHPx = with(density) { dropHDp.toPx() }
            val dropBaseW = with(density) { dropWDp.toPx() }
            val dropTopPx = with(density) { dropTopDp.toPx() }
            val fasciaPx = with(density) { fasciaDp.toPx() }
            val slotPx = with(density) { slotDp.toPx() }
            val motionScaleX = 1.08f
            val motionScaleY = 1.24f
            val motionHalfPx = dropBaseW * motionScaleX / 2f
            val restHalfPx = dropBaseW / 2f

            var moving by remember { mutableStateOf(false) }
            val activeMagnify = if (moving) 1.16f * 1.3f else 1.16f

            val outerEffect = remember(preset, capsuleW, capsuleH, density) {
                buildLensEffect(
                    widthPx = with(density) { capsuleW.toPx() },
                    heightPx = capHpx,
                    radiusPx = capHpx / 2f,
                    fasciaPx = fasciaPx,
                    eta = preset.n,
                    dispersion = if (preset == GhastlyRefractionPreset.CRYSTAL) 1.0f else 0.16f,
                    chroma = 0f,
                    magnify = 1f
                )
            }
            val dropEffect = remember(preset, dropWDp, dropHDp, moving, activeMagnify, density) {
                buildLensEffect(
                    widthPx = dropBaseW,
                    heightPx = dropHPx,
                    radiusPx = dropHPx / 2f,
                    fasciaPx = minOf(fasciaPx, dropHPx * 0.34f),
                    eta = preset.n,
                    dispersion = when (preset) {
                        GhastlyRefractionPreset.WATER -> 0.55f
                        GhastlyRefractionPreset.GLASS -> 0.85f
                        GhastlyRefractionPreset.CRYSTAL -> 1.6f
                    } * if (moving) 1.3f else 1f,
                    chroma = if (moving) 1f else 0.25f,
                    magnify = activeMagnify
                )
            }

            // Фактические координаты дочерних вкладок из layout (positionInRoot).
            val slotRootLeft = remember {
                mutableStateListOf<Float>().also { list ->
                    repeat(tabs.size) { list.add(Float.NaN) }
                }
            }
            val slotWidthState = remember {
                mutableStateListOf<Float>().also { list ->
                    repeat(tabs.size) { list.add(0f) }
                }
            }
            var capsuleRoot by remember { mutableStateOf(Offset.Zero) }
            var capsulePositioned by remember { mutableStateOf(false) }
            val layoutReady = capsulePositioned &&
                slotWidthState.all { it > 1f } &&
                slotRootLeft.all { it.isFinite() }

            fun fallbackSlotLeft(index: Int): Float = innerLeft + index * slotPx
            fun slotLeftAt(index: Int): Float = if (layoutReady) {
                (slotRootLeft[index] - capsuleRoot.x).coerceIn(innerLeft, innerRight)
            } else {
                fallbackSlotLeft(index)
            }
            fun slotRightAt(index: Int): Float = if (layoutReady) {
                (slotRootLeft[index] - capsuleRoot.x + slotWidthState[index])
                    .coerceIn(slotLeftAt(index), innerRight)
            } else {
                (fallbackSlotLeft(index) + slotPx).coerceAtMost(innerRight)
            }
            fun slotCenterAt(index: Int): Float = (slotLeftAt(index) + slotRightAt(index)) / 2f
            fun clampCenter(center: Float, halfWidth: Float): Float {
                val minCenter = innerLeft + halfWidth
                val maxCenter = innerRight - halfWidth
                return if (maxCenter < minCenter) {
                    (innerLeft + innerRight) / 2f
                } else {
                    center.coerceIn(minCenter, maxCenter)
                }
            }
            fun nearestIndex(center: Float): Int {
                var best = 0
                var bestDistance = Float.MAX_VALUE
                for (i in tabs.indices) {
                    val distance = abs(center - slotCenterAt(i))
                    if (distance < bestDistance) {
                        bestDistance = distance
                        best = i
                    }
                }
                return best
            }

            val initialIndex = remember { state.tab.ordinal.coerceIn(0, tabs.lastIndex) }
            val initialCenter = clampCenter(slotCenterAt(initialIndex), restHalfPx)
            val lensCenter = remember { Animatable(initialCenter) }
            var fingerCenter by remember { mutableFloatStateOf(initialCenter) }
            var positioned by remember { mutableStateOf(false) }
            var lastCapsuleW by remember { mutableFloatStateOf(-1f) }
            var releaseTrigger by remember { mutableIntStateOf(0) }

            LaunchedEffect(state.tab.ordinal, layoutReady, capsuleW, moving, releaseTrigger) {
                if (!layoutReady || innerRight <= innerLeft) return@LaunchedEffect
                val capWidthNow = innerRight - innerLeft + innerPadPx * 2f
                val selectedIndex = state.tab.ordinal.coerceIn(0, tabs.lastIndex)
                val slotTarget = clampCenter(slotCenterAt(selectedIndex), restHalfPx)
                if (!positioned || abs(capWidthNow - lastCapsuleW) > 0.5f) {
                    lensCenter.snapTo(slotTarget)
                    positioned = true
                    lastCapsuleW = capWidthNow
                    return@LaunchedEffect
                }
                if (moving) {
                    // Синхронное следование за пальцем со сглаживанием 0.55 за кадр
                    // и жёстким ограничением внутри [innerLeft, innerRight].
                    while (true) {
                        withFrameNanos { }
                        val target = clampCenter(fingerCenter, motionHalfPx)
                        val next = lensCenter.value + (target - lensCenter.value) * 0.55f
                        lensCenter.snapTo(clampCenter(next, motionHalfPx))
                    }
                } else {
                    val target = clampCenter(slotCenterAt(selectedIndex), motionHalfPx)
                    lensCenter.animateTo(
                        targetValue = target,
                        animationSpec = spring(dampingRatio = 0.80f, stiffness = 520f)
                    )
                }
            }

            val lensScaleSpec = spring<Float>(dampingRatio = 0.80f, stiffness = 520f)
            val lensScaleX by animateFloatAsState(
                targetValue = if (moving) motionScaleX else 1f,
                animationSpec = lensScaleSpec,
                label = "glassLensScaleX"
            )
            val lensScaleY by animateFloatAsState(
                targetValue = if (moving) motionScaleY else 1f,
                animationSpec = lensScaleSpec,
                label = "glassLensScaleY"
            )

            Box(
                modifier = Modifier
                    .width(capsuleW)
                    .height(capsuleH)
                    .onGloballyPositioned { coords ->
                        val root = coords.positionInRoot()
                        if (!capsulePositioned || abs(capsuleRoot.x - root.x) > 0.01f ||
                            abs(capsuleRoot.y - root.y) > 0.01f
                        ) {
                            capsuleRoot = root
                        }
                        if (!capsulePositioned) capsulePositioned = true
                    }
                    .pointerInput(capsuleW, layoutReady, innerLeft, innerRight, dropBaseW) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downCenter = clampCenter(down.position.x, motionHalfPx)
                            fingerCenter = downCenter
                            moving = true
                            var moved = false
                            var lastCenter = downCenter
                            var finished = false
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    val dx = change.position.x - down.position.x
                                    if (!moved && abs(dx) > viewConfiguration.touchSlop) {
                                        moved = true
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    lastCenter = clampCenter(change.position.x, motionHalfPx)
                                    fingerCenter = lastCenter
                                    if (moved) change.consume()
                                }
                                finished = true
                            } finally {
                                moving = false
                                if (finished) {
                                    val nearest = nearestIndex(lastCenter)
                                    if (moved) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    } else if (nearest != state.tab.ordinal) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    if (nearest != state.tab.ordinal) {
                                        state.selectTab(tabs[nearest])
                                    }
                                    releaseTrigger += 1
                                }
                            }
                        }
                    }
            ) {
                // Внешняя дымчатая капсула: только преломление в фаске + верхний блик.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (outerEffect != null) {
                                Modifier.graphicsLayer {
                                    shape = capsuleShape
                                    clip = true
                                    renderEffect = outerEffect
                                }
                            } else {
                                Modifier.clip(capsuleShape)
                            }
                        )
                ) {
                    Canvas(Modifier.matchParentSize()) {
                        val smoke = if (dark) GhastlyDarkSmoke else GhastlyLightSmoke
                        if (backdrop != null) {
                            translate(left = -capsuleRoot.x, top = -capsuleRoot.y) {
                                drawLayer(backdrop)
                            }
                            drawRect(smoke)
                        } else {
                            drawRect(smoke)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(capsuleShape)
                        .ghastlyTopGlint(capsuleShape, dark)
                )

                // Активный пузырик — широкий горизонтальный овал-капсула,
                // а при удержании/перетаскивании — единая выпуклая AGSL-линза.
                Box(
                    modifier = Modifier
                        .width(dropWDp)
                        .height(dropHDp)
                        .graphicsLayer {
                            val half = dropBaseW * lensScaleX / 2f
                            val minCenter = innerLeft + half
                            val maxCenter = innerRight - half
                            val center = if (maxCenter < minCenter) {
                                (innerLeft + innerRight) / 2f
                            } else {
                                lensCenter.value.coerceIn(minCenter, maxCenter)
                            }
                            translationX = center - dropBaseW / 2f
                            translationY = dropTopPx
                            scaleX = lensScaleX
                            scaleY = lensScaleY
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .then(
                                if (dropEffect != null) {
                                    Modifier.graphicsLayer {
                                        shape = dropShape
                                        clip = true
                                        renderEffect = dropEffect
                                    }
                                } else {
                                    Modifier.clip(dropShape)
                                }
                            )
                    ) {
                        Canvas(Modifier.matchParentSize()) {
                            val activeFill = if (dark) {
                                Color.White.copy(alpha = 0.12f)
                            } else {
                                Color.White.copy(alpha = 0.78f)
                            }
                            val half = dropBaseW * lensScaleX / 2f
                            val minCenter = innerLeft + half
                            val maxCenter = innerRight - half
                            val center = if (maxCenter < minCenter) {
                                (innerLeft + innerRight) / 2f
                            } else {
                                lensCenter.value.coerceIn(minCenter, maxCenter)
                            }
                            val pillLeft = center - dropBaseW / 2f
                            if (backdrop != null && dropEffect != null) {
                                translate(
                                    left = -(capsuleRoot.x + pillLeft),
                                    top = -(capsuleRoot.y + dropTopPx)
                                ) {
                                    drawLayer(backdrop)
                                }
                                drawRect(activeFill)
                            } else if (backdrop != null) {
                                // API < 33: аккуратное увеличение содержимого
                                // внутри clipPath без RuntimeShader.
                                val centerLocal = Offset(size.width / 2f, size.height / 2f)
                                val mag = activeMagnify
                                val tx = centerLocal.x -
                                    mag * (capsuleRoot.x + pillLeft + centerLocal.x)
                                val ty = centerLocal.y -
                                    mag * (capsuleRoot.y + dropTopPx + centerLocal.y)
                                translate(left = tx, top = ty) {
                                    scale(
                                        scaleX = mag,
                                        scaleY = mag,
                                        pivot = Offset.Zero
                                    ) {
                                        drawLayer(backdrop)
                                    }
                                }
                                drawRect(activeFill)
                            } else {
                                drawRect(if (dark) GhastlyDarkSmoke else GhastlyLightSmoke)
                                drawRect(activeFill)
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(dropShape)
                            .ghastlyTopGlint(dropShape, dark)
                    )
                }

                // Существующие вкладки GhastlyStore: иконки, подписи и маршруты.
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = innerPadH),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = tab == state.tab
                        val overlap = if (layoutReady) {
                            val lensHalf = dropBaseW * lensScaleX / 2f
                            val lensWidth = (lensHalf * 2f).coerceAtLeast(1f)
                            val slotWidth = (slotRightAt(index) - slotLeftAt(index)).coerceAtLeast(1f)
                            val span = minOf(lensWidth, slotWidth).coerceAtLeast(1f)
                            ((lensHalf + slotWidth / 2f) -
                                abs(lensCenter.value - slotCenterAt(index)))
                                .coerceIn(0f, span) / span
                        } else {
                            if (selected) 1f else 0f
                        }
                        val accent = overlap * overlap * (3f - 2f * overlap)
                        val iconScale = 1f + accent * 0.12f
                        val fg = lerp(inactiveText, activeText, accent)
                        val filled = accent > 0.5f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .onGloballyPositioned { coords ->
                                    val root = coords.positionInRoot()
                                    val widthPx = coords.size.width.toFloat()
                                    if (!slotRootLeft[index].isFinite() ||
                                        abs(slotRootLeft[index] - root.x) > 0.01f
                                    ) {
                                        slotRootLeft[index] = root.x
                                    }
                                    if (abs(slotWidthState[index] - widthPx) > 0.01f) {
                                        slotWidthState[index] = widthPx
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = glassTabIcon(tab, filled),
                                    contentDescription = tab.label,
                                    tint = fg,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tab.shortLabel,
                                    color = fg,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = if (tab.shortLabel.length > 8) 7.5.sp else 8.5.sp,
                                    lineHeight = 10.sp,
                                    fontWeight = if (accent > 0.5f) FontWeight.Bold else FontWeight.Medium,
                                    letterSpacing = (-0.02f).em,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Visible
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Главная кнопка Liquid Glass: спокойная непрозрачная капсула с верхним
 * бликом 0.5dp, без белого свечения. При удержании пружинно растёт,
 * мягко тянется за пальцем и возвращается, не перехватывая вертикальный скролл.
 */
@Composable
fun GhastlyGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    active: Boolean = false,
    primary: Boolean = true,
    height: Dp = 54.dp
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val currentOnClick by rememberUpdatedState(onClick)
    var widthPx by remember { mutableFloatStateOf(1f) }
    var heightPx by remember { mutableFloatStateOf(1f) }
    val press = remember { Animatable(0f) }
    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }

    val fg = when {
        !enabled -> scheme.onSurface.copy(alpha = 0.45f)
        primary -> scheme.primary
        else -> scheme.onSurface
    }
    val corner = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .height(height)
            .onSizeChanged { size ->
                widthPx = size.width.toFloat().coerceAtLeast(1f)
                heightPx = size.height.toFloat().coerceAtLeast(1f)
            }
            .graphicsLayer {
                val grow = 1f + press.value * with(density) { 20.dp.toPx() } / widthPx
                val elongation = abs(dragX.value) / widthPx * 0.45f
                translationX = dragX.value
                translationY = dragY.value
                scaleX = grow * (1f + elongation)
                scaleY = grow * (1f - elongation * 0.22f + abs(dragY.value) / heightPx * 0.18f)
            }
            .clip(corner)
            .pointerInput(enabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!enabled) return@awaitEachGesture
                    scope.launch {
                        press.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = 430f)
                        )
                    }
                    var dragging = false
                    var cancelled = false
                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break
                        val total = change.position - down.position
                        if (!dragging) {
                            if (abs(total.y) > viewConfiguration.touchSlop &&
                                abs(total.y) > abs(total.x)
                            ) {
                                cancelled = true
                                break
                            }
                            if (abs(total.x) > viewConfiguration.touchSlop) {
                                dragging = true
                            }
                        }
                        if (dragging) {
                            val maxShift = with(density) { 8.dp.toPx() }
                            val ref = with(density) { 90.dp.toPx() }
                            val targetX = maxShift * tanh(total.x / ref)
                            val targetY = maxShift * tanh(total.y / ref) * 0.35f
                            scope.launch {
                                dragX.animateTo(
                                    targetValue = targetX,
                                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f)
                                )
                            }
                            scope.launch {
                                dragY.animateTo(
                                    targetValue = targetY,
                                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f)
                                )
                            }
                            change.consume()
                        }
                    }
                    scope.launch {
                        press.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.58f, stiffness = 480f)
                        )
                    }
                    scope.launch {
                        dragX.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.5f, stiffness = 380f)
                        )
                    }
                    scope.launch {
                        dragY.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.5f, stiffness = 380f)
                        )
                    }
                    if (!cancelled && !dragging && enabled) {
                        currentOnClick()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        GhastlyGlassSurface(
            modifier = Modifier.matchParentSize(),
            shape = corner,
            pill = true,
            refraction = false
        ) {}
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(letterSpacing = (-0.02f).em),
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
