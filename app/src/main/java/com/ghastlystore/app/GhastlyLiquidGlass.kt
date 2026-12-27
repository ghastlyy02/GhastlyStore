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
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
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

/** Рисует тонкую дугу-блик по контуру shape с горизонтальным затуханием к краям. */
private fun DrawScope.drawGlintArc(
    shape: Shape,
    strokePx: Float,
    topAlpha: Float,
    bottomAlpha: Float,
    layoutDirection: LayoutDirection
) {
    if (size.width <= 1f || size.height <= 1f) return
    if (topAlpha <= 0.001f && bottomAlpha <= 0.001f) return
    val insetW = (size.width - strokePx).coerceAtLeast(1f)
    val insetH = (size.height - strokePx).coerceAtLeast(1f)
    val outline = shape.createOutline(Size(insetW, insetH), layoutDirection, this)
    val strokeStyle = Stroke(width = strokePx)
    val half = size.height * 0.5f
    if (topAlpha > 0.001f) {
        val topBrush = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.5f to Color.White.copy(alpha = topAlpha),
            1f to Color.Transparent
        )
        clipRect(left = 0f, top = 0f, right = size.width, bottom = half) {
            translate(left = strokePx * 0.5f, top = strokePx * 0.5f) {
                drawGlintOutline(outline, topBrush, strokeStyle)
            }
        }
    }
    if (bottomAlpha > 0.001f) {
        val bottomBrush = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.5f to Color.White.copy(alpha = bottomAlpha),
            1f to Color.Transparent
        )
        clipRect(left = 0f, top = half, right = size.width, bottom = size.height) {
            translate(left = strokePx * 0.5f, top = strokePx * 0.5f) {
                drawGlintOutline(outline, bottomBrush, strokeStyle)
            }
        }
    }
}

private fun DrawScope.drawGlintOutline(outline: Outline, brush: Brush, style: Stroke) {
    when (outline) {
        is Outline.Rounded -> {
            val rr = outline.roundRect
            val radius = rr.topLeftCornerRadius
            drawRoundRect(
                brush = brush,
                topLeft = Offset(rr.left, rr.top),
                size = Size(rr.width, rr.height),
                cornerRadius = radius,
                style = style
            )
        }
        is Outline.Rectangle -> {
            val rect = outline.rect
            drawRect(
                brush = brush,
                topLeft = rect.topLeft,
                size = rect.size,
                style = style
            )
        }
        is Outline.Generic -> {
            drawPath(
                path = outline.path,
                brush = brush,
                style = style
            )
        }
    }
}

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
        drawGlintArc(
            shape = shape,
            strokePx = 0.5.dp.toPx(),
            topAlpha = centerAlpha,
            bottomAlpha = 0f,
            layoutDirection = layoutDirection
        )
    }
}

/**
 * Тонкий блик плавающей капсулы Liquid Glass: 0.5dp строго по верхней и
 * нижней дуге, alpha 0.16 сверху и 0.08 снизу в центре, по бокам строго 0.0.
 */
internal fun Modifier.ghastlyCapsuleGlint(
    shape: Shape,
    topAlpha: Float = 0.16f,
    bottomAlpha: Float = 0.08f
): Modifier = this.drawWithContent {
    drawContent()
    drawGlintArc(
        shape = shape,
        strokePx = 0.5.dp.toPx(),
        topAlpha = topAlpha,
        bottomAlpha = bottomAlpha,
        layoutDirection = layoutDirection
    )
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
 * AGSL-линза: чистое преломление по закону Снеллиуса в узкой приграничной
 * SDF-фазе (фаска 8–10px) и микроскопический RGB-сдвиг ТОЛЬКО на самой
 * кромке фаски. Внутри пилюли RGB-сдвиг строго 0.0, выборка всегда
 * зажата в [1, size - 1], поэтому цветных пятен и радужного глитча нет.
 * Аддитивных бликов, rim/edge glow и белых ореолов нет.
 */
private const val GHASTLY_LENS_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uRadius;
uniform float uBevel;
uniform float uEta;
uniform float uDispersion;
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
    float dist = sdRoundBox(pp, halfSize, r);
    float bevel = max(uBevel, 1.0);
    float2 samplePos = c + (fragCoord - c) / max(uMagnify, 0.05);
    float2 normal = float2(0.0, -1.0);
    // Маска фаски: 1 на самой кромке (dist = 0), плавно гаснет к 0 на
    // глубине bevel внутри пилюли; снаружи (dist > 0) строго 0.
    float edgeMask = (1.0 - smoothstep(0.0, bevel, abs(dist))) * step(dist, 0.0);
    if (edgeMask > 0.0) {
        float e = 1.5;
        float2 grad = float2(
            sdRoundBox(pp + float2(e, 0.0), halfSize, r) - sdRoundBox(pp - float2(e, 0.0), halfSize, r),
            sdRoundBox(pp + float2(0.0, e), halfSize, r) - sdRoundBox(pp - float2(0.0, e), halfSize, r)
        );
        float gl = length(grad);
        if (gl > 0.0001) {
            normal = grad / gl;
        }
        float sinI = clamp(edgeMask * 0.95, 0.0, 0.98);
        float sinT = sinI / max(uEta, 1.01);
        float deviation = sinI - sinT;
        float profile = edgeMask * (1.0 - edgeMask * 0.25);
        float bendAmt = deviation * bevel * profile * 2.1;
        samplePos = fragCoord + normal * bendAmt;
    }
    float2 lo = float2(1.0);
    float2 hi = max(lo, size - float2(1.0));
    float2 clamped = clamp(samplePos, lo, hi);
    half4 col = content.eval(clamped);
    if (uDispersion > 0.001 && edgeMask > 0.0) {
        // Микроскопический сдвиг каналов: 0.4 / 0.7 / 1.1 px максимум и
        // только в пределах фаски; глубже edgeMask == 0 -> сдвиг 0.0.
        float shift = min(uDispersion, 1.1) * edgeMask;
        float2 off = normal * shift;
        half4 cr = content.eval(clamp(samplePos - off, lo, hi));
        half4 cg = content.eval(clamped);
        half4 cb = content.eval(clamp(samplePos + off, lo, hi));
        col = half4(cr.r, cg.g, cb.b, cg.a);
    }
    return col;
}
"""

/** Точная тёмная дымка внешней капсулы: rgba(18, 20, 25, 0.58). */
private val GhastlyDarkSmoke: Color = Color(0xFF121419).copy(alpha = 0.58f)

/** Точная светлая прохладная дымка: rgba(244, 246, 250, 0.66). */
private val GhastlyLightSmoke: Color = Color(0xFFF4F6FA).copy(alpha = 0.66f)

/** Дымка одиночных/сгруппированных пузырьков шапки. */
private val GhastlyDarkBubbleSmoke: Color = Color(0xFF222428).copy(alpha = 0.72f)
private val GhastlyLightBubbleSmoke: Color = Color(0xFFF2F5FA).copy(alpha = 0.76f)

/** Ширина фаски линзы в пикселях шейдера (9px по спецификации). */
private const val GHASTLY_LENS_BEVEL_PX = 9f

/** Один раз созданный AGSL-шейдер; на API < 33 вернёт null. */
private fun newLensShader(): Any? {
    if (Build.VERSION.SDK_INT < 33) return null
    return try {
        RuntimeShader(GHASTLY_LENS_AGSL)
    } catch (_: Throwable) {
        null
    }
}

/** Обновляет uniform-ы уже созданного шейдера без рекомпозиции и пересоздания. */
private fun updateLensUniforms(shader: Any?, magnify: Float, dispersionPx: Float) {
    if (Build.VERSION.SDK_INT < 33 || shader == null) return
    try {
        val runtime = shader as? RuntimeShader ?: return
        runtime.setFloatUniform("uMagnify", magnify)
        runtime.setFloatUniform("uDispersion", dispersionPx)
    } catch (_: Throwable) {
        // На устройствах без AGSL остаётся fallback без линзы.
    }
}

/**
 * Собирает RenderEffect фаски поверх мягкого размытия фона (5dp).
 * Сам RuntimeShader создаётся один раз через remember, здесь лишь
 * обновляются uniform-ы и строится цепочка shader(blur(content)).
 */
private fun buildLensEffect(
    shader: Any?,
    widthPx: Float,
    heightPx: Float,
    radiusPx: Float,
    bevelPx: Float,
    eta: Float,
    dispersionPx: Float,
    magnify: Float,
    blurRadiusPx: Float
): RenderEffect? {
    if (Build.VERSION.SDK_INT < 33 || shader == null) return null
    if (widthPx <= 1f || heightPx <= 1f) return null
    return try {
        val runtime = shader as? RuntimeShader ?: return null
        runtime.setFloatUniform("uSize", widthPx, heightPx)
        runtime.setFloatUniform("uRadius", radiusPx)
        runtime.setFloatUniform("uBevel", bevelPx)
        runtime.setFloatUniform("uEta", eta)
        runtime.setFloatUniform("uDispersion", dispersionPx)
        runtime.setFloatUniform("uMagnify", magnify)
        val shaderEffect = android.graphics.RenderEffect
            .createRuntimeShaderEffect(runtime, "content")
        val effect = if (blurRadiusPx > 0.01f) {
            val blur = android.graphics.RenderEffect.createBlurEffect(
                blurRadiusPx,
                blurRadiusPx,
                android.graphics.Shader.TileMode.CLAMP
            )
            android.graphics.RenderEffect.createChainEffect(shaderEffect, blur)
        } else {
            shaderEffect
        }
        effect.asComposeRenderEffect()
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
    val scope = rememberCoroutineScope()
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
            val capsuleH = 64.dp
            val innerPadH = 6.dp
            val innerPadV = 5.dp
            val innerHeight = capsuleH - innerPadV * 2
            val dropHDp = innerHeight - 2.dp
            val capsuleW = minOf(maxWidth - 16.dp, 420.dp).coerceAtLeast(260.dp)
            val slotDp = (capsuleW - innerPadH * 2) / tabs.size
            val dropWDp = slotDp - 4.dp
            val capsuleShape = RoundedCornerShape(capsuleH / 2)
            val dropShape = RoundedCornerShape(dropHDp / 2)
            val dropTopDp = innerPadV + 1.dp

            val innerPadPx = with(density) { innerPadH.toPx() }
            val innerLeft = innerPadPx
            val innerRight = with(density) { capsuleW.toPx() } - innerPadPx
            val capHpx = with(density) { capsuleH.toPx() }
            val dropHPx = with(density) { dropHDp.toPx() }
            val dropBaseW = with(density) { dropWDp.toPx() }
            val dropTopPx = with(density) { dropTopDp.toPx() }
            val slotPx = with(density) { slotDp.toPx() }
            val blurRadiusPx = with(density) { 5.dp.toPx() }
            val motionScaleX = 1.05f
            val motionScaleY = 1.15f
            val motionHalfPx = dropBaseW * motionScaleX / 2f
            val restHalfPx = dropBaseW / 2f
            val restMagnify = 1f
            val holdMagnify = 1.10f
            val dropDispersionPx = when (preset) {
                GhastlyRefractionPreset.WATER -> 0.4f
                GhastlyRefractionPreset.GLASS -> 0.7f
                GhastlyRefractionPreset.CRYSTAL -> 1.1f
            }

            // RuntimeShader создаётся один раз за жизнь панели, а не на каждый кадр.
            val outerShader = remember { newLensShader() }
            val dropShader = remember { newLensShader() }

            val outerEffect = remember(outerShader, preset, capsuleW, capsuleH, density) {
                buildLensEffect(
                    shader = outerShader,
                    widthPx = with(density) { capsuleW.toPx() },
                    heightPx = capHpx,
                    radiusPx = capHpx / 2f,
                    bevelPx = GHASTLY_LENS_BEVEL_PX,
                    eta = preset.n,
                    dispersionPx = 0f,
                    magnify = 1f,
                    blurRadiusPx = blurRadiusPx
                )
            }
            val dropEffect = remember(dropShader, preset, dropWDp, dropHDp, density) {
                buildLensEffect(
                    shader = dropShader,
                    widthPx = dropBaseW,
                    heightPx = dropHPx,
                    radiusPx = dropHPx / 2f,
                    bevelPx = GHASTLY_LENS_BEVEL_PX,
                    eta = preset.n,
                    // В покое дисперсии нет; в удержании плавно проявляется
                    // максимум 0.4 / 0.7 / 1.1 px только на кромке фаски.
                    dispersionPx = 0f,
                    magnify = restMagnify,
                    blurRadiusPx = blurRadiusPx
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

            val lensSpring = remember { spring<Float>(dampingRatio = 0.78f, stiffness = 520f) }
            // Масштаб линзы — Animatable, читается только в graphicsLayer/draw фазе.
            val lensScaleX = remember { Animatable(1f) }
            val lensScaleY = remember { Animatable(1f) }

            LaunchedEffect(state.tab.ordinal, layoutReady, capsuleW) {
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
                lensCenter.animateTo(
                    targetValue = slotTarget,
                    animationSpec = lensSpring
                )
            }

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
                            scope.launch { lensScaleX.animateTo(motionScaleX, lensSpring) }
                            scope.launch { lensScaleY.animateTo(motionScaleY, lensSpring) }
                            // Синхронное следование линзы за пальцем со сглаживанием
                            // 0.55 за кадр и жёстким clamp внутри [innerLeft, innerRight].
                            val follow = scope.launch {
                                while (true) {
                                    withFrameNanos { }
                                    val target = clampCenter(fingerCenter, motionHalfPx)
                                    val next = lensCenter.value +
                                        (target - lensCenter.value) * 0.55f
                                    lensCenter.snapTo(clampCenter(next, motionHalfPx))
                                }
                            }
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
                                follow.cancel()
                                if (finished) {
                                    val nearest = nearestIndex(lastCenter)
                                    if (moved) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    } else if (nearest != state.tab.ordinal) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    if (nearest != state.tab.ordinal) {
                                        // Маршрут меняется только на отпускании;
                                        // LaunchedEffect пружинно доведёт линзу.
                                        state.selectTab(tabs[nearest])
                                    } else {
                                        val target = clampCenter(slotCenterAt(nearest), restHalfPx)
                                        scope.launch { lensCenter.animateTo(target, lensSpring) }
                                    }
                                } else {
                                    val current = state.tab.ordinal.coerceIn(0, tabs.lastIndex)
                                    val target = clampCenter(slotCenterAt(current), restHalfPx)
                                    scope.launch { lensCenter.animateTo(target, lensSpring) }
                                }
                                scope.launch { lensScaleX.animateTo(1f, lensSpring) }
                                scope.launch { lensScaleY.animateTo(1f, lensSpring) }
                            }
                        }
                    }
            ) {
                // Внешняя дымчатая капсула: сначала мягкое размытие фона 5dp,
                // затем преломление в фаске; поверх — дымка и тонкие дуги-блики
                // 0.5dp (0.16 сверху / 0.08 снизу, по бокам 0.0).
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
                        if (backdrop != null) {
                            translate(left = -capsuleRoot.x, top = -capsuleRoot.y) {
                                drawLayer(backdrop)
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(capsuleShape)
                        .background(if (dark) GhastlyDarkSmoke else GhastlyLightSmoke)
                        .ghastlyCapsuleGlint(capsuleShape)
                )

                // Активный пузырик — широкий горизонтальный овал-капсула,
                // а при удержании/перетаскивании — единая выпуклая AGSL-линза.
                // Позиция, масштаб и uniform-ы читаются только в graphicsLayer/draw.
                Box(
                    modifier = Modifier
                        .width(dropWDp)
                        .height(dropHDp)
                        .graphicsLayer {
                            val sx = lensScaleX.value
                            val sy = lensScaleY.value
                            val hold = ((sy - 1f) / (motionScaleY - 1f)).coerceIn(0f, 1f)
                            updateLensUniforms(
                                shader = dropShader,
                                magnify = restMagnify + (holdMagnify - restMagnify) * hold,
                                dispersionPx = dropDispersionPx * hold
                            )
                            val half = dropBaseW * sx / 2f
                            val minCenter = innerLeft + half
                            val maxCenter = innerRight - half
                            val center = if (maxCenter < minCenter) {
                                (innerLeft + innerRight) / 2f
                            } else {
                                lensCenter.value.coerceIn(minCenter, maxCenter)
                            }
                            translationX = center - dropBaseW / 2f
                            translationY = dropTopPx
                            scaleX = sx
                            scaleY = sy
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
                            val half = dropBaseW * lensScaleX.value / 2f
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
                            } else if (backdrop != null) {
                                // API < 33: аккуратное увеличение содержимого
                                // внутри clipPath без RuntimeShader.
                                val centerLocal = Offset(size.width / 2f, size.height / 2f)
                                val mag = holdMagnify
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
                            } else {
                                drawRect(if (dark) GhastlyDarkSmoke else GhastlyLightSmoke)
                            }
                        }
                    }
                    // Заливка овала: в покое rgba(255,255,255,0.13 / 0.84),
                    // в удержании — прозрачное стекло rgba(255,255,255,0.04)
                    // и тонкие дуги-рефлексы 0.6dp (0.24 сверху / 0.16 снизу).
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(dropShape)
                    ) {
                        val hold = ((lensScaleY.value - 1f) / (motionScaleY - 1f))
                            .coerceIn(0f, 1f)
                        val restFill = if (dark) {
                            Color.White.copy(alpha = 0.13f)
                        } else {
                            Color.White.copy(alpha = 0.84f)
                        }
                        val holdFill = Color.White.copy(alpha = 0.04f)
                        drawRect(lerp(restFill, holdFill, hold))
                        if (hold > 0.001f) {
                            drawGlintArc(
                                shape = dropShape,
                                strokePx = 0.6.dp.toPx(),
                                topAlpha = 0.24f * hold,
                                bottomAlpha = 0.16f * hold,
                                layoutDirection = layoutDirection
                            )
                        }
                    }
                }

                // Существующие вкладки GhastlyStore: иконки, подписи и маршруты.
                // Активный слой (залитая иконка + синий акцент) — отдельный
                // overlay, чьи alpha/scale читают линзу только в graphicsLayer.
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = innerPadH),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { index, tab ->
                        fun currentAccent(): Float {
                            val overlap = if (layoutReady) {
                                val lensHalf = dropBaseW * lensScaleX.value / 2f
                                val lensWidth = (lensHalf * 2f).coerceAtLeast(1f)
                                val slotWidth =
                                    (slotRightAt(index) - slotLeftAt(index)).coerceAtLeast(1f)
                                val span = minOf(lensWidth, slotWidth).coerceAtLeast(1f)
                                ((lensHalf + slotWidth / 2f) -
                                    abs(lensCenter.value - slotCenterAt(index)))
                                    .coerceIn(0f, span) / span
                            } else {
                                if (tab == state.tab) 1f else 0f
                            }
                            return overlap * overlap * (3f - 2f * overlap)
                        }
                        val labelSize = if (tab.shortLabel.length > 8) 7.5.sp else 8.5.sp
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
                                    imageVector = glassTabIcon(tab, false),
                                    contentDescription = tab.label,
                                    tint = inactiveText,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tab.shortLabel,
                                    color = inactiveText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = labelSize,
                                    lineHeight = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = (-0.02f).em,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Visible
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clearAndSetSemantics { }
                                    .graphicsLayer {
                                        alpha = currentAccent()
                                    }
                            ) {
                                Icon(
                                    imageVector = glassTabIcon(tab, true),
                                    contentDescription = null,
                                    tint = activeText,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .graphicsLayer {
                                            val s = 1f + currentAccent() * 0.12f
                                            scaleX = s
                                            scaleY = s
                                        }
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tab.shortLabel,
                                    color = activeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = labelSize,
                                    lineHeight = 10.sp,
                                    fontWeight = FontWeight.Bold,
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
