package com.ghastlystore.app

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.tanh
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * AGSL-линза: преломление по закону Снеллиуса в узкой приграничной SDF-фазе
 * (фаска ~13dp), чистая читаемая середина, мягкий зеркальный блик вдоль
 * верхней и нижней кромок и RGB-дисперсия для пресета «Кристалл».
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

/**
 * Нижняя плавающая капсула Liquid Glass строго по центру снизу:
 * 6 вкладок, поля 6dp, высота 60dp, радиус 30dp, отступ снизу
 * navigationBars + 14dp. Не прилипает к краям и не прячется при скролле.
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
    val glassTint = if (dark) Color(0xFF0B1C2C) else Color(0xFFF4FAFF)
    val activeText = if (dark) Color.White else Color(0xFF062740)
    val inactiveText = if (dark) Color(0xFFE3F1FF).copy(alpha = 0.86f) else Color(0xFF0E2C44).copy(alpha = 0.80f)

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
            val slotDp = minOf(54.dp, ((maxWidth - 32.dp) / 6).coerceAtLeast(40.dp))
            val capsuleW = slotDp * 6 + 12.dp
            val capsuleH = 60.dp
            val dropWDp = slotDp - 4.dp
            val dropHDp = 52.dp
            val slotPx = with(density) { slotDp.toPx() }
            val dropW = with(density) { dropWDp.toPx() }
            val dropH = with(density) { dropHDp.toPx() }
            val padPx = with(density) { 6.dp.toPx() }
            val capWpx = with(density) { capsuleW.toPx() }
            val capHpx = with(density) { capsuleH.toPx() }
            val dropTopPx = with(density) { 4.dp.toPx() }
            val fasciaPx = with(density) { 13.dp.toPx() }

            val outerEffect = remember(preset, capWpx, capHpx) {
                buildLensEffect(
                    widthPx = capWpx,
                    heightPx = capHpx,
                    radiusPx = capHpx / 2f,
                    fasciaPx = fasciaPx,
                    eta = preset.n,
                    dispersion = if (preset == GhastlyRefractionPreset.CRYSTAL) 1.15f else 0.22f,
                    rim = 0.55f,
                    magnify = 1.0f
                )
            }
            val dropEffect = remember(preset, dropW, dropH) {
                buildLensEffect(
                    widthPx = dropW,
                    heightPx = dropH,
                    radiusPx = dropH / 2f,
                    fasciaPx = minOf(fasciaPx, dropH * 0.34f),
                    eta = preset.n * 1.18f,
                    dispersion = if (preset == GhastlyRefractionPreset.CRYSTAL) 2.0f else 0f,
                    rim = 0.70f,
                    magnify = 1.045f
                )
            }

            val initialIndex = state.tab.ordinal.coerceIn(0, tabs.lastIndex)
            fun targetLeft(index: Int): Float = padPx + index * slotPx + (slotPx - dropW) / 2f
            val leftEdge = remember { Animatable(targetLeft(initialIndex)) }
            val rightEdge = remember { Animatable(targetLeft(initialIndex) + dropW) }
            var animIndex by remember { mutableIntStateOf(initialIndex) }
            var dragging by remember { mutableStateOf(false) }
            var dragCenter by remember { mutableStateOf<Float?>(null) }
            var capsulePos by remember { mutableStateOf(Offset.Zero) }

            suspend fun animateEdgesTo(index: Int) {
                val targetL = targetLeft(index)
                val targetR = targetL + dropW
                val movingRight = (targetL + targetR) / 2f >= (leftEdge.value + rightEdge.value) / 2f
                val lead = if (movingRight) rightEdge else leftEdge
                val trail = if (movingRight) leftEdge else rightEdge
                val leadTarget = if (movingRight) targetR else targetL
                val trailTarget = if (movingRight) targetL else targetR
                coroutineScope {
                    launch {
                        lead.animateTo(
                            targetValue = leadTarget,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 680f)
                        )
                    }
                    launch {
                        trail.animateTo(
                            targetValue = trailTarget,
                            animationSpec = spring(dampingRatio = 0.66f, stiffness = 260f)
                        )
                    }
                }
            }

            LaunchedEffect(state.tab.ordinal) {
                val target = state.tab.ordinal
                if (target != animIndex) {
                    val dc = dragCenter
                    if (dc != null) {
                        leftEdge.snapTo(dc - dropW / 2f)
                        rightEdge.snapTo(dc + dropW / 2f)
                        dragCenter = null
                    }
                    animateEdgesTo(target)
                    animIndex = target
                }
            }

            val dropScale by animateFloatAsState(
                targetValue = if (dragging) 1.08f else 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 440f),
                label = "glassDropScaleY"
            )

            Box(
                modifier = Modifier
                    .size(capsuleW, capsuleH)
                    .onGloballyPositioned { coords ->
                        capsulePos = coords.positionInRoot()
                    }
                    .pointerInput(slotPx, dropW, capWpx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startLeft = leftEdge.value
                            val startRight = rightEdge.value
                            val startCenter = (startLeft + startRight) / 2f
                            val minCenter = padPx + dropW / 2f
                            val maxCenter = capWpx - padPx - dropW / 2f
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
                                    change.consume()
                                }
                            }
                            dragging = false
                            if (moved) {
                                val finalCenter = dragCenter ?: lastCenter
                                val nearest = (((finalCenter - padPx - slotPx / 2f) / slotPx).roundToInt())
                                    .coerceIn(0, tabs.lastIndex)
                                if (nearest != state.tab.ordinal) {
                                    state.selectTab(tabs[nearest])
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else {
                                    val dc = dragCenter ?: lastCenter
                                    scope.launch {
                                        leftEdge.snapTo(dc - dropW / 2f)
                                        rightEdge.snapTo(dc + dropW / 2f)
                                        dragCenter = null
                                        animateEdgesTo(nearest)
                                    }
                                }
                            } else {
                                val idx = (((down.position.x - padPx) / slotPx).toInt())
                                    .coerceIn(0, tabs.lastIndex)
                                if (idx != state.tab.ordinal) {
                                    state.selectTab(tabs[idx])
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    }
            ) {
                // Внешняя капсула: преломление содержимого ленты под ней.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (outerEffect != null) {
                                Modifier.graphicsLayer {
                                    shape = RoundedCornerShape(30.dp)
                                    clip = true
                                    renderEffect = outerEffect
                                }
                            } else {
                                Modifier.clip(RoundedCornerShape(30.dp))
                            }
                        )
                ) {
                    Canvas(Modifier.matchParentSize()) {
                        if (backdrop != null) {
                            translate(left = -capsulePos.x, top = -capsulePos.y) {
                                drawLayer(backdrop)
                            }
                            drawRect(glassTint.copy(alpha = if (dark) 0.34f else 0.26f))
                        } else {
                            drawRect(glassTint.copy(alpha = if (dark) 0.72f else 0.76f))
                        }
                    }
                }
                // Мягкий тональный слой и зеркальный блик вдоль кромок.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(30.dp))
                        .background(
                            Brush.verticalGradient(
                                0.00f to Color.White.copy(alpha = if (dark) 0.22f else 0.38f),
                                0.12f to Color.White.copy(alpha = 0.04f),
                                0.50f to Color.Transparent,
                                0.86f to Color.White.copy(alpha = 0.03f),
                                1.00f to Color.White.copy(alpha = if (dark) 0.16f else 0.26f)
                            )
                        )
                )

                // Активная капля — собственная выпуклая линза с более сильным
                // преломлением по краю (1.18 * n) и лёгкой дисперсией у кристалла.
                Box(
                    modifier = Modifier
                        .width(dropWDp)
                        .height(dropHDp)
                        .graphicsLayer {
                            val dc = dragCenter
                            val l = if (dc != null) dc - dropW / 2f else leftEdge.value
                            val rr = if (dc != null) dc + dropW / 2f else rightEdge.value
                            val center = (l + rr) / 2f
                            val widthScale = ((rr - l) / dropW).coerceAtLeast(0.35f)
                            translationX = center - dropW / 2f
                            translationY = dropTopPx
                            scaleX = widthScale
                            scaleY = dropScale
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .then(
                                if (dropEffect != null) {
                                    Modifier.graphicsLayer {
                                        shape = RoundedCornerShape(26.dp)
                                        clip = true
                                        renderEffect = dropEffect
                                    }
                                } else {
                                    Modifier.clip(RoundedCornerShape(26.dp))
                                }
                            )
                    ) {
                        Canvas(Modifier.matchParentSize()) {
                            if (backdrop != null) {
                                translate(left = -capsulePos.x, top = -capsulePos.y) {
                                    drawLayer(backdrop)
                                }
                                drawRect(
                                    if (dark) {
                                        Color(0xFF9FD8FF).copy(alpha = 0.20f)
                                    } else {
                                        Color.White.copy(alpha = 0.24f)
                                    }
                                )
                            } else {
                                drawRect(Color.White.copy(alpha = if (dark) 0.16f else 0.38f))
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color.White.copy(alpha = 0.34f),
                                    0.22f to Color.White.copy(alpha = 0.08f),
                                    0.65f to Color.Transparent,
                                    1.00f to Color.White.copy(alpha = 0.14f)
                                )
                            )
                    )
                }

                // Иконки и подписи вкладок поверх активной капли.
                Row(
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .height(capsuleH),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = tab == state.tab
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = 440f),
                            label = "glassTabIconScale$index"
                        )
                        val fg = if (selected) activeText else inactiveText
                        Box(
                            modifier = Modifier
                                .width(slotDp)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = glassTabIcon(tab, selected),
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
                                    fontSize = 9.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    letterSpacing = (-0.02f).em,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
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
 * при удержании растёт на пружине (примерно +10dp с каждого края),
 * радиальный белый блик следует за пальцем, кнопка мягко тянется за рукой
 * и пружинно возвращается, не перехватывая вертикальный скролл списка.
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
    height: androidx.compose.ui.unit.Dp = 54.dp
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

    val accent = scheme.primary
    val onAccent = scheme.onPrimary
    val containerBrush = if (primary) {
        Brush.verticalGradient(
            listOf(
                accent.copy(alpha = if (enabled) 0.95f else 0.55f),
                accent.copy(alpha = if (enabled) 0.82f else 0.45f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (dark) 0.16f else 0.46f),
                Color.White.copy(alpha = if (dark) 0.08f else 0.30f)
            )
        )
    }
    val fg = when {
        !enabled -> scheme.onSurface.copy(alpha = 0.5f)
        primary -> onAccent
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
            .background(containerBrush)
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
            // Мягкий верхний глянец внутри капсулы (без обычной обводки).
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = 0.16f),
                    0.35f to Color.Transparent,
                    1.00f to Color.White.copy(alpha = 0.05f)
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
