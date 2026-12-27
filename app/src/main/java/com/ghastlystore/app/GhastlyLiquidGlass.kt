package com.ghastlystore.app

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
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
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlinx.coroutines.launch

/**
 * AGSL-линза: преломление по закону Снеллиуса в узкой приграничной SDF-фазе
 * (фаска 12dp), чистая читаемая середина, мягкий зеркальный блик вдоль
 * верхней и нижней кромки фаски и RGB-дисперсия для пресета «Кристалл».
 */
private const val GHASTLY_LENS_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uRadius;
uniform float uFascia;
uniform float uEta;
uniform float uDispersion;
uniform float uRim;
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
    if (uDispersion > 0.001 && d > 0.0 && d < uFascia) {
        float disp = uDispersion * uFascia * 0.11;
        float2 off = normal * bendAmt * disp;
        half4 cr = content.eval(clamp(samplePos - off, float2(0.0), size - float2(1.0)));
        half4 cg = content.eval(clamp(samplePos, float2(0.0), size - float2(1.0)));
        half4 cb = content.eval(clamp(samplePos + off, float2(0.0), size - float2(1.0)));
        col = half4(cr.r, cg.g, cb.b, cg.a);
    }
    if (d > 0.0 && d < uFascia * 0.95) {
        float t2 = 1.0 - d / (uFascia * 0.95);
        float rim = pow(t2, 2.2) * (0.32 + 0.68 * abs(normal.y)) * uRim;
        col.rgb += half3(rim, rim, rim);
    }
    return col;
}
"""

/** Точная тёмная дымка внешней капсулы: rgba(28, 30, 34, 0.56). */
private val GhastlyDarkSmoke: Color = Color(0xFF1C1E22).copy(alpha = 0.56f)

/** Точная светлая прохладная дымка: rgba(242, 245, 250, 0.62). */
private val GhastlyLightSmoke: Color = Color(0xFFF2F5FA).copy(alpha = 0.62f)

private fun buildLensEffect(
    widthPx: Float,
    heightPx: Float,
    radiusPx: Float,
    fasciaPx: Float,
    eta: Float,
    dispersion: Float,
    rim: Float,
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
        shader.setFloatUniform("uRim", rim)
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

/** Мягкий верхний/нижний блик дымчатого стекла (без 1px обводок). */
internal fun ghastlyGlassHighlightBrush(dark: Boolean): Brush = if (dark) {
    Brush.verticalGradient(
        0.00f to Color.White.copy(alpha = 0.19f),
        0.11f to Color.White.copy(alpha = 0.045f),
        0.48f to Color.Transparent,
        0.87f to Color.White.copy(alpha = 0.025f),
        1.00f to Color.White.copy(alpha = 0.14f)
    )
} else {
    Brush.verticalGradient(
        0.00f to Color.White.copy(alpha = 0.58f),
        0.12f to Color.White.copy(alpha = 0.18f),
        0.50f to Color.Transparent,
        0.88f to Color.White.copy(alpha = 0.06f),
        1.00f to Color.White.copy(alpha = 0.34f)
    )
}

/**
 * Единый дымчатый стеклянный компонент Liquid Glass для всего приложения:
 * чистый центр, преломление в узкой SDF-фазе 12dp (AGSL, API 33+),
 * мягкий блик по верхней и нижней кромке, без плотной заливки и обводок.
 */
@Composable
fun GhastlyGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    cornerRadiusDp: Dp = 24.dp,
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
    val backdrop = LocalGhastlyBackdrop.current
    val density = LocalDensity.current
    val fallbackInteraction = remember { MutableInteractionSource() }
    val interaction = interactionSource ?: fallbackInteraction
    var position by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val widthPx = size.width.toFloat()
    val heightPx = size.height.toFloat()
    val fasciaPx = with(density) { 12.dp.toPx() }
    val radiusPx = if (pill) heightPx / 2f else with(density) { cornerRadiusDp.toPx() }
    val effect = remember(refraction, preset, widthPx, heightPx, radiusPx, fasciaPx) {
        if (!refraction) {
            null
        } else {
            buildLensEffect(
                widthPx = widthPx,
                heightPx = heightPx,
                radiusPx = radiusPx,
                fasciaPx = minOf(fasciaPx, minOf(widthPx, heightPx) * 0.42f),
                eta = preset.n,
                dispersion = if (preset == GhastlyRefractionPreset.CRYSTAL) 0.75f else 0.12f,
                rim = 0.50f,
                magnify = 1f
            )
        }
    }
    val smoke = smokeOverride ?: if (dark) GhastlyDarkSmoke else GhastlyLightSmoke
    val fallbackSmoke = if (dark) {
        Color(0xFF1C1E22).copy(alpha = 0.72f)
    } else {
        Color(0xFFF2F5FA).copy(alpha = 0.78f)
    }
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
            .onGloballyPositioned { position = it.positionInRoot() }
            .onSizeChanged { size = it }
            .clip(shape)
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (effect != null) {
                        Modifier.graphicsLayer {
                            clip = true
                            this.shape = shape
                            renderEffect = effect
                        }
                    } else {
                        Modifier.clip(shape)
                    }
                )
        ) {
            Canvas(Modifier.matchParentSize()) {
                if (backdrop != null) {
                    translate(left = -position.x, top = -position.y) {
                        drawLayer(backdrop)
                    }
                    drawRect(smoke)
                } else {
                    drawRect(fallbackSmoke)
                    // Деликатный кристаллический перелив, чтобы линза в фаске
                    // давала живое оптическое преломление даже на карточках.
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (dark) 0.08f else 0.20f),
                            0.45f to Color.Transparent,
                            1f to Color.Black.copy(alpha = if (dark) 0.10f else 0.035f)
                        )
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .background(ghastlyGlassHighlightBrush(dark))
        )
        Box(
            modifier = Modifier.clip(shape),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Обёртка для существующих карточек/кнопок: рисует дымчатое стекло позади
 * контента, не меняя их собственный layout.
 */
@Composable
fun GhastlyGlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    cornerRadiusDp: Dp = 24.dp,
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
                refraction = refraction
            ) {}
        }
        content()
    }
}

private fun springStep(
    position: Float,
    velocity: Float,
    target: Float,
    stiffness: Float,
    dampingRatio: Float,
    dt: Float
): Pair<Float, Float> {
    val damping = 2f * dampingRatio * sqrt(stiffness)
    val acceleration = -stiffness * (position - target) - damping * velocity
    val nextVelocity = velocity + acceleration * dt
    val nextPosition = position + nextVelocity * dt
    return nextPosition to nextVelocity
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
    val scope = rememberCoroutineScope()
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
            val dropInsetDp = 3.dp
            val dropTopDp = innerPadV + 2.dp
            val fasciaDp = 12.dp

            val innerPadPx = with(density) { innerPadH.toPx() }
            val innerLeft = innerPadPx
            val innerRight = with(density) { capsuleW.toPx() } - innerPadPx
            val capHpx = with(density) { capsuleH.toPx() }
            val dropHPx = with(density) { dropHDp.toPx() }
            val dropBaseW = with(density) { dropWDp.toPx() }
            val dropInsetPx = with(density) { dropInsetDp.toPx() }
            val dropTopPx = with(density) { dropTopDp.toPx() }
            val fasciaPx = with(density) { fasciaDp.toPx() }
            val slotPx = with(density) { slotDp.toPx() }
            val minWidthLimitPx = with(density) { 64.dp.toPx() }

            val outerEffect = remember(preset, capsuleW, capsuleH) {
                buildLensEffect(
                    widthPx = with(density) { capsuleW.toPx() },
                    heightPx = capHpx,
                    radiusPx = capHpx / 2f,
                    fasciaPx = fasciaPx,
                    eta = preset.n,
                    dispersion = if (preset == GhastlyRefractionPreset.CRYSTAL) 1.15f else 0.18f,
                    rim = 0.55f,
                    magnify = 1f
                )
            }
            val dropEffect = remember(preset, dropWDp, dropHDp) {
                buildLensEffect(
                    widthPx = dropBaseW,
                    heightPx = dropHPx,
                    radiusPx = dropHPx / 2f,
                    fasciaPx = minOf(fasciaPx, dropHPx * 0.34f),
                    eta = preset.n * 1.18f,
                    dispersion = if (preset == GhastlyRefractionPreset.CRYSTAL) 2.0f else 0f,
                    rim = 0.72f,
                    magnify = 1.045f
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
                    .coerceIn(innerLeft, innerRight)
            } else {
                fallbackSlotLeft(index) + slotPx
            }
            fun targetLeftAt(index: Int): Float = slotLeftAt(index) + dropInsetPx
            fun targetRightAt(index: Int): Float = slotRightAt(index) - dropInsetPx
            fun slotCenterAt(index: Int): Float = (slotLeftAt(index) + slotRightAt(index)) / 2f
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
            fun indexAtX(x: Float): Int {
                for (i in tabs.indices) {
                    if (x <= slotRightAt(i)) return i
                }
                return tabs.lastIndex
            }

            val initialIndex = remember { state.tab.ordinal.coerceIn(0, tabs.lastIndex) }
            var left by remember { mutableFloatStateOf(targetLeftAt(initialIndex)) }
            var right by remember { mutableFloatStateOf(targetRightAt(initialIndex)) }
            var leftVelocity by remember { mutableFloatStateOf(0f) }
            var rightVelocity by remember { mutableFloatStateOf(0f) }
            var positioned by remember { mutableStateOf(false) }
            var lastCapsuleW by remember { mutableFloatStateOf(-1f) }
            var dragCenter by remember { mutableStateOf<Float?>(null) }
            var dragging by remember { mutableStateOf(false) }
            var dragHover by remember { mutableStateOf<Int?>(null) }
            var physicsTrigger by remember { mutableIntStateOf(0) }

            LaunchedEffect(state.tab.ordinal, layoutReady, capsuleW, physicsTrigger) {
                if (!layoutReady || innerRight <= innerLeft) return@LaunchedEffect
                val index = state.tab.ordinal.coerceIn(0, tabs.lastIndex)
                val targetL = targetLeftAt(index)
                val targetR = targetRightAt(index)
                val targetW = (targetR - targetL).coerceAtLeast(1f)
                val activeSlotWidth = (slotRightAt(index) - slotLeftAt(index)).coerceAtLeast(1f)
                val rawMinWidth = maxOf(minWidthLimitPx, activeSlotWidth * 0.78f)
                // На узких экранах с шестью вкладками целевая ширина овала может
                // быть меньше 64dp: не даём нижней границе увести пузырь от цели.
                val minWidth = minOf(rawMinWidth, targetW)
                val capWidthNow = innerRight - innerLeft + innerPadPx * 2f
                val widthChanged = abs(capWidthNow - lastCapsuleW) > 0.5f

                if (!positioned || widthChanged) {
                    // Пока ширина ещё 0 или layout только появился — без анимации.
                    left = targetL
                    right = targetR
                    leftVelocity = 0f
                    rightVelocity = 0f
                    dragCenter = null
                    positioned = true
                    lastCapsuleW = capWidthNow
                    return@LaunchedEffect
                }

                val pendingDragCenter = dragCenter
                if (pendingDragCenter != null) {
                    var l = (pendingDragCenter - targetW / 2f)
                        .coerceIn(innerLeft, (innerRight - minWidth).coerceAtLeast(innerLeft))
                    var r = (l + targetW).coerceIn(
                        (l + minWidth).coerceAtMost(innerRight),
                        innerRight
                    )
                    if (r - l < minWidth) {
                        l = (r - minWidth).coerceAtLeast(innerLeft)
                        r = (l + minWidth).coerceAtMost(innerRight)
                    }
                    left = l
                    right = r
                    leftVelocity = 0f
                    rightVelocity = 0f
                    dragCenter = null
                }

                if (abs(left - targetL) < 0.5f &&
                    abs(right - targetR) < 0.5f &&
                    abs(leftVelocity) < 8f &&
                    abs(rightVelocity) < 8f
                ) {
                    left = targetL
                    right = targetR
                    leftVelocity = 0f
                    rightVelocity = 0f
                    return@LaunchedEffect
                }

                val movingRight = (targetL + targetR) / 2f >= (left + right) / 2f
                // Две разные демпфированные пружины: ведущий край быстрее,
                // ведомый медленнее — капля вытягивается в полёте.
                val stiffnessL = if (movingRight) 260f else 680f
                val stiffnessR = if (movingRight) 680f else 260f
                val ratioL = if (movingRight) 0.66f else 0.72f
                val ratioR = if (movingRight) 0.72f else 0.66f

                var lastFrame = withFrameNanos { it }
                while (true) {
                    val frame = withFrameNanos { it }
                    val dt = ((frame - lastFrame) / 1_000_000_000f).coerceIn(0.0005f, 0.032f)
                    lastFrame = frame
                    val h = dt / 3f
                    repeat(3) {
                        val nextL = springStep(left, leftVelocity, targetL, stiffnessL, ratioL, h)
                        left = nextL.first
                        leftVelocity = nextL.second
                        val nextR = springStep(right, rightVelocity, targetR, stiffnessR, ratioR, h)
                        right = nextR.first
                        rightVelocity = nextR.second

                        // Жёсткий clamp на каждом тике пружины + обнуление скорости
                        // при касании границы капсулы или минимальной ширины.
                        val maxLeft = (innerRight - minWidth).coerceAtLeast(innerLeft)
                        if (left < innerLeft) {
                            left = innerLeft
                            leftVelocity = 0f
                        } else if (left > maxLeft) {
                            left = maxLeft
                            leftVelocity = 0f
                        }
                        val minRight = (left + minWidth).coerceAtMost(innerRight)
                        if (right < minRight) {
                            right = minRight
                            rightVelocity = 0f
                        } else if (right > innerRight) {
                            right = innerRight
                            rightVelocity = 0f
                        }
                        if (right < left + minWidth) {
                            right = (left + minWidth).coerceAtMost(innerRight)
                            rightVelocity = 0f
                        }
                    }
                    if (abs(left - targetL) < 0.5f &&
                        abs(right - targetR) < 0.5f &&
                        abs(leftVelocity) < 8f &&
                        abs(rightVelocity) < 8f
                    ) {
                        // Фиксируем точные координаты целевой вкладки и стоп.
                        left = targetL
                        right = targetR
                        leftVelocity = 0f
                        rightVelocity = 0f
                        break
                    }
                }
            }

            val dropScale by animateFloatAsState(
                targetValue = if (dragging) 1.08f else 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 440f),
                label = "glassDropScaleY"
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
                    .pointerInput(capsuleW, layoutReady, innerLeft, innerRight, dropBaseW, minWidthLimitPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downX = down.position.x
                            val startLeft = left
                            val startRight = right
                            val startWidth = (startRight - startLeft).coerceAtLeast(1f)
                            val startCenter = (startLeft + startRight) / 2f
                            val dragHalfWidth = startWidth / 2f
                            val minCenter = innerLeft + dragHalfWidth
                            val maxCenter = innerRight - dragHalfWidth
                            var moved = false
                            var lastCenter = startCenter
                            val pointerId = down.id
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) break
                                val dx = change.position.x - down.position.x
                                if (!moved && abs(dx) > viewConfiguration.touchSlop) {
                                    moved = true
                                    dragging = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                if (moved) {
                                    val raw = startCenter + dx
                                    val center = when {
                                        raw < minCenter -> minCenter - (minCenter - raw) * 0.28f
                                        raw > maxCenter -> maxCenter + (raw - maxCenter) * 0.28f
                                        else -> raw
                                    }
                                    lastCenter = center
                                    dragCenter = center
                                    dragHover = nearestIndex(center)
                                    change.consume()
                                }
                            }
                            dragging = false
                            val hover = dragHover
                            dragHover = null
                            if (moved) {
                                val finalCenter = dragCenter ?: lastCenter
                                val nearest = nearestIndex(finalCenter)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (nearest != state.tab.ordinal) {
                                    state.selectTab(tabs[nearest])
                                }
                                physicsTrigger += 1
                            } else if (hover != null || abs(downX) >= 0f) {
                                val idx = indexAtX(downX)
                                if (idx != state.tab.ordinal) {
                                    state.selectTab(tabs[idx])
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    }
            ) {
                // Внешняя дымчатая капсула: AGSL-линза по содержимому ленты.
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
                            drawRect(GhastlyDarkSmoke.takeIf { dark } ?: GhastlyLightSmoke)
                        } else {
                            drawRect(
                                if (dark) {
                                    Color(0xFF1C1E22).copy(alpha = 0.72f)
                                } else {
                                    Color(0xFFF2F5FA).copy(alpha = 0.78f)
                                }
                            )
                        }
                    }
                }
                // Мягкий блик вдоль верхней и нижней дуги капсулы.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(capsuleShape)
                        .background(ghastlyGlassHighlightBrush(dark))
                )

                // Активный пузырик — широкий горизонтальный овал-капсула.
                // width = slotWidth - 6dp, height = innerHeight - 4dp, radius = h/2.
                Box(
                    modifier = Modifier
                        .width(dropWDp)
                        .height(dropHDp)
                        .graphicsLayer {
                            val dc = dragCenter
                            val l = if (dc != null) dc - dropBaseW / 2f else left
                            val r = if (dc != null) dc + dropBaseW / 2f else right
                            val animatedW = (r - l).coerceAtLeast(1f)
                            val center = (l + r) / 2f
                            val widthScale = (animatedW / dropBaseW.coerceAtLeast(1f)).coerceAtLeast(0.35f)
                            translationX = center - dropBaseW / 2f
                            translationY = dropTopPx
                            scaleX = widthScale
                            scaleY = dropScale
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        }
                ) {
                    // Собственная выпуклая линза капли: 1.18 * n + дисперсия Crystal.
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
                                Color.White.copy(alpha = 0.14f)
                            } else {
                                Color.White.copy(alpha = 0.72f)
                            }
                            if (backdrop != null) {
                                val dc = dragCenter
                                val l = if (dc != null) dc - dropBaseW / 2f else left
                                val visualTop = dropTopPx - dropHPx * (dropScale - 1f) / 2f
                                translate(
                                    left = -(capsuleRoot.x + l),
                                    top = -(capsuleRoot.y + visualTop)
                                ) {
                                    drawLayer(backdrop)
                                }
                                drawRect(activeFill)
                            } else {
                                // На API < 33 — аккуратный полупрозрачный фолбэк.
                                drawRect(
                                    if (dark) Color.White.copy(alpha = 0.14f)
                                    else Color.White.copy(alpha = 0.86f)
                                )
                            }
                        }
                    }
                    // Мягкий блик по верхнему/нижнему краю активного овала.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(dropShape)
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color.White.copy(alpha = if (dark) 0.32f else 0.46f),
                                    0.14f to Color.White.copy(alpha = 0.06f),
                                    0.55f to Color.Transparent,
                                    0.88f to Color.White.copy(alpha = 0.03f),
                                    1.00f to Color.White.copy(alpha = if (dark) 0.14f else 0.22f)
                                )
                            )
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
                        val highlighted = if (dragging && dragHover != null) {
                            dragHover == index
                        } else {
                            selected
                        }
                        val iconScale by animateFloatAsState(
                            targetValue = if (highlighted) 1.12f else 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = 440f),
                            label = "glassTabIconScale$index"
                        )
                        val fg = if (highlighted) activeText else inactiveText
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
                                    imageVector = glassTabIcon(tab, highlighted),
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
                                    fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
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
 * Главная кнопка Liquid Glass: полная капсула, плотный трекинг -0.02em,
 * дымчатое стекло с AGSL-линзой и бликом, при удержании растёт на пружине
 * (примерно +10dp с каждого края), белый радиальный блик следует за пальцем,
 * кнопка мягко тянется за рукой и пружинно возвращается, не перехватывая
 * вертикальный скролл списка.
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
    val dark = LocalGhastlyDark.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val currentOnClick by rememberUpdatedState(onClick)
    var widthPx by remember { mutableFloatStateOf(1f) }
    var heightPx by remember { mutableFloatStateOf(1f) }
    val press = remember { Animatable(0f) }
    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    val highlight = remember { Animatable(0f) }
    var touchPos by remember { mutableStateOf(Offset.Zero) }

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
                    touchPos = down.position
                    scope.launch {
                        press.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = 430f)
                        )
                    }
                    scope.launch { highlight.animateTo(1f, animationSpec = tween(90)) }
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
                            touchPos = change.position
                            change.consume()
                        }
                    }
                    scope.launch {
                        press.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.58f, stiffness = 480f)
                        )
                    }
                    scope.launch { highlight.animateTo(0f, animationSpec = tween(220)) }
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
            refraction = true
        ) {}
        Canvas(Modifier.matchParentSize()) {
            val cx = touchPos.x.coerceIn(0f, size.width)
            val cy = touchPos.y.coerceIn(0f, size.height)
            val h = highlight.value
            if (h > 0.01f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f * h),
                            Color.White.copy(alpha = 0.11f * h),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = maxOf(size.width, size.height) * 1.05f
                    )
                )
            }
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = if (dark) 0.12f else 0.18f),
                    0.35f to Color.Transparent,
                    1.00f to Color.White.copy(alpha = 0.04f)
                )
            )
        }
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
