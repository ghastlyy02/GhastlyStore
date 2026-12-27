package com.ghastlystore.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Экран приветствия и входа.
 *
 * Фон плавно переливается, иконка морфится между кругом, квадратом,
 * печенькой и клевером, а внизу — подпись «by !ghastly». Кнопки
 * «Логин» и «Регистрация» раскрывают аккуратную форму в стиле Material You.
 */
@Composable
fun AuthScreen(state: StoreState) {
    var formOpen by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf(state.authPrefillUser) }
    var atUsername by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // После успешной регистрации State переключает режим на вход и подставляет ник.
    LaunchedEffect(state.authPrefillUser) {
        if (state.authPrefillUser.isNotBlank()) username = state.authPrefillUser
    }
    LaunchedEffect(state.authMode) {
        if (state.authMode == AuthMode.LOGIN && state.authPrefillUser.isNotBlank()) {
            formOpen = true
        }
    }

    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val dark = LocalGhastlyDark.current
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val background = if (glass) ghastlyGlassRootColor(dark) else MaterialTheme.colorScheme.background
    val wave = 0f
    val start = lerp(
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
        wave
    )
    val end = lerp(
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        wave
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .ghastlyRootSurface()
    ) {
        if (!glass) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(start, background, end)))
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.1f, size.height * 0.12f),
                        radius = size.width * 0.8f
                    ),
                    radius = size.width * 0.8f,
                    center = Offset(size.width * 0.1f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tertiary.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.95f, size.height * 0.85f),
                        radius = size.width * 0.9f
                    ),
                    radius = size.width * 0.9f,
                    center = Offset(size.width * 0.95f, size.height * 0.85f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(26.dp))

            MorphingAppIcon()

            Spacer(Modifier.height(18.dp))
            Text(
                text = "GhastlyStore",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (formOpen) {
                    if (state.authMode == AuthMode.LOGIN) {
                        "С возвращением! Введите ник и пароль"
                    } else {
                        "Придумайте уникальный ник и пароль"
                    }
                } else {
                    "Магазин приложений, игр и сообщества"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(28.dp))

            AnimatedVisibility(
                visible = !formOpen,
                enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 6 },
                exit = fadeOut(tween(140)) + slideOutVertically(tween(180)) { -it / 8 }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = {
                            state.authMode = AuthMode.LOGIN
                            state.authError = null
                            formOpen = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    ) {
                        Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Логин",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            state.authMode = AuthMode.REGISTER
                            state.authError = null
                            formOpen = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Регистрация",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Surface(
                        shape = SmallShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = "Аккаунт принадлежит только вам: сессия сохраняется " +
                                "на телефоне, а профиль — в защищённой базе.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = formOpen,
                enter = fadeIn(tween(220)) + slideInVertically(tween(280)) { it / 5 },
                exit = fadeOut(tween(140)) + slideOutVertically(tween(200)) { it / 6 }
            ) {
                AuthForm(
                    state = state,
                    username = username,
                    onUsernameChange = { username = it },
                    atUsername = atUsername,
                    onAtUsernameChange = { atUsername = it },
                    password = password,
                    onPasswordChange = { password = it },
                    passwordVisible = passwordVisible,
                    onTogglePassword = { passwordVisible = !passwordVisible },
                    onBack = {
                        formOpen = false
                        state.authError = null
                        password = ""
                    }
                )
            }

            Spacer(Modifier.height(28.dp))
            Spacer(Modifier.height(18.dp))
            Text(
                text = "by !ghastly",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
    }
}

@Composable
private fun AuthForm(
    state: StoreState,
    username: String,
    onUsernameChange: (String) -> Unit,
    atUsername: String,
    onAtUsernameChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePassword: () -> Unit,
    onBack: () -> Unit
) {
    val isRegister = state.authMode == AuthMode.REGISTER
    val fieldColors = authFieldColors()
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val dark = LocalGhastlyDark.current
    val passwordShape = if (glass) RoundedCornerShape(22.dp) else SmallShape
    val glassFieldContainer = if (dark) Color(0xFF151820) else Color(0xFF20232C)
    val glassFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        disabledTextColor = Color.White.copy(alpha = 0.55f),
        cursorColor = Color.White,
        errorCursorColor = Color.White,
        focusedContainerColor = glassFieldContainer,
        unfocusedContainerColor = glassFieldContainer,
        disabledContainerColor = glassFieldContainer,
        errorContainerColor = glassFieldContainer,
        focusedBorderColor = Color.Transparent,
        unfocusedBorderColor = Color.Transparent,
        disabledBorderColor = Color.Transparent,
        errorBorderColor = Color.Transparent,
        focusedLabelColor = Color.White,
        unfocusedLabelColor = Color.White.copy(alpha = 0.65f),
        disabledLabelColor = Color.White.copy(alpha = 0.4f),
        focusedLeadingIconColor = Color.White,
        unfocusedLeadingIconColor = Color.White.copy(alpha = 0.6f),
        focusedTrailingIconColor = Color.White,
        unfocusedTrailingIconColor = Color.White.copy(alpha = 0.7f)
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (glass) Modifier.ghastlyTopGlint(CardShape, dark) else Modifier),
        shape = CardShape,
        color = if (glass) Color(0xFF17161D) else Color(0xFF17161D).copy(alpha = 0.96f),
        contentColor = Color.White,
        tonalElevation = if (glass) 0.dp else 4.dp,
        shadowElevation = if (glass) 0.dp else 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color.White.copy(alpha = 0.12f), CircleShape)
                ) {
                    Icon(
                        Icons.Rounded.ArrowBack,
                        contentDescription = "Назад",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (isRegister) "Новый аккаунт" else "Вход в аккаунт",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
            Spacer(Modifier.height(16.dp))

            FormField(
                value = username,
                onValueChange = {
                    if (it.length <= 24 && it.none { ch -> ch.isWhitespace() }) onUsernameChange(it)
                },
                label = "Никнейм",
                enabled = !state.authLoading,
                colors = fieldColors
            )
            Spacer(Modifier.height(12.dp))

            if (isRegister) {
                FormField(
                    value = atUsername,
                    onValueChange = { input ->
                        onAtUsernameChange(
                            input.trim().removePrefix("@")
                                .filter { ch ->
                                    (ch in 'a'..'z') || (ch in 'A'..'Z') ||
                                        (ch in '0'..'9') || ch == '_'
                                }
                                .take(24)
                        )
                    },
                    label = "Юзернейм (@username)",
                    enabled = !state.authLoading,
                    keyboardType = KeyboardType.Ascii,
                    colors = fieldColors
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Необязательно — можно указать позже в профиле",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.65f)
                )
                Spacer(Modifier.height(12.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (glass) Modifier.ghastlyTopGlint(passwordShape, dark) else Modifier)
            ) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { if (it.length <= 64) onPasswordChange(it) },
                    label = { Text("Пароль") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !state.authLoading,
                    shape = passwordShape,
                    colors = if (glass) glassFieldColors else fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = onTogglePassword) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (passwordVisible) {
                                    "Скрыть пароль"
                                } else {
                                    "Показать пароль"
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                )
            }

            if (isRegister) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Ник — от 3 до 24 символов без пробелов, пароль — от 6 символов. " +
                        "Никнейм должен быть уникальным.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }

            state.authError?.let { message ->
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = SmallShape,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    if (isRegister) {
                        state.register(username, password, atUsername)
                    } else {
                        state.login(username, password)
                    }
                },
                enabled = !state.authLoading && username.isNotBlank() && password.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = CircleShape
            ) {
                if (state.authLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(if (isRegister) "Создаём…" else "Входим…", fontWeight = FontWeight.SemiBold)
                } else {
                    Text(
                        text = if (isRegister) "Зарегистрироваться" else "Войти",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = {
                    state.authMode = if (isRegister) AuthMode.LOGIN else AuthMode.REGISTER
                    state.authError = null
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.authLoading
            ) {
                Text(
                    text = if (isRegister) {
                        "Уже есть аккаунт? Войти"
                    } else {
                        "Нет аккаунта? Зарегистрироваться"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}

/** Поля на тёмной карточке входа: белый текст и светлые подписи. */
@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    disabledTextColor = Color.White.copy(alpha = 0.55f),
    cursorColor = Color.White,
    focusedBorderColor = Color.White.copy(alpha = 0.85f),
    unfocusedBorderColor = Color.White.copy(alpha = 0.30f),
    disabledBorderColor = Color.White.copy(alpha = 0.15f),
    focusedLabelColor = Color.White,
    unfocusedLabelColor = Color.White.copy(alpha = 0.65f),
    disabledLabelColor = Color.White.copy(alpha = 0.4f),
    focusedLeadingIconColor = Color.White,
    unfocusedLeadingIconColor = Color.White.copy(alpha = 0.6f),
    focusedTrailingIconColor = Color.White,
    unfocusedTrailingIconColor = Color.White.copy(alpha = 0.7f)
)

/**
 * Живая иконка в стиле Google Pixel: одна геометрическая фигура, контур
 * которой упруго перетекает из круга в сквиркл, затем в 12-лучевую печеньку
 * и 4-лепестковый клевер. Никакого наложения двух фигур — радиус контура
 * считается в полярных координатах через cos-гармонику и плавно
 * интерполируется между формами, а на каждой смене срабатывает пружинка.
 */
@Composable
private fun MorphingAppIcon() {
    val transition = rememberInfiniteTransition(label = "iconMorph")
    val cycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing)
        ),
        label = "iconCycle"
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26000, easing = LinearEasing)
        ),
        label = "iconSpin"
    )

    // Упругий «толчок» на каждой смене формы.
    val pulse = remember { Animatable(1f) }
    val step = cycle.toInt()
    LaunchedEffect(step) {
        pulse.snapTo(0.93f)
        pulse.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val secondary = MaterialTheme.colorScheme.secondary
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current

    Canvas(
        modifier = Modifier
            .size(190.dp)
            .scale(pulse.value)
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        if (!glass) {
            val glow = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.26f), Color.Transparent),
                center = center,
                radius = size.minDimension * 0.7f
            )
            drawCircle(brush = glow, radius = size.minDimension * 0.7f, center = center)
        }

        val path = morphShapePath(size, cycle, spin * PI.toFloat() / 180f)
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(primary, secondary, tertiary),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        )
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.30f),
            style = Stroke(width = 2.4.dp.toPx())
        )
    }
}

/** Параметры одной формы: число лепестков и глубина гармоники. */
private data class PetalShape(val lobes: Float, val amplitude: Float)

private val morphShapes = listOf(
    PetalShape(4f, 0.0f),      // круг
    PetalShape(4f, 0.10f),     // сквиркл
    PetalShape(12f, 0.085f),   // 12-лучевая печенька
    PetalShape(4f, 0.15f)      // 4-лепестковый клевер
)

/**
 * Один непрерывный контур: радиус точки = base * (1 - amp + amp * cos(lobes * θ)).
 * При переходе между формами интерполируются и число лепестков, и амплитуда,
 * поэтому фигура именно перетекает, а не подменяется другой.
 */
private fun morphShapePath(size: Size, cycle: Float, rotation: Float): Path {
    val path = Path()
    val cx = size.width / 2f
    val cy = size.height / 2f
    val base = size.minDimension / 2f
    if (base <= 0f) return path

    val wrapped = ((cycle % 4f) + 4f) % 4f
    val index = wrapped.toInt().coerceIn(0, 3)
    val next = (index + 1) % 4
    val raw = wrapped - index
    val t = elasticStep(raw)
    val from = morphShapes[index]
    val to = morphShapes[next]

    val steps = 220
    val start = -PI / 2.0 + rotation
    for (i in 0..steps) {
        val angle = start + (i.toDouble() / steps) * PI * 2.0
        // Радиус каждой формы периодичен (у неё целое число лепестков),
        // поэтому шов контура всегда совпадает. Раньше число лепестков
        // интерполировалось дробно — из-за этого на стыке оставался
        // «отрезанный ножницами» кусок.
        val fromWave = cos(from.lobes.toDouble() * angle).toFloat()
        val toWave = cos(to.lobes.toDouble() * angle).toFloat()
        val radiusFrom = base * (1f - from.amplitude + from.amplitude * fromWave)
        val radiusTo = base * (1f - to.amplitude + to.amplitude * toWave)
        val radius = radiusFrom + (radiusTo - radiusFrom) * t
        val x = cx + radius * cos(angle).toFloat()
        val y = cy + radius * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/** Пружинная кривая: форма чуть выбегает вперёд и мягко возвращается. */
private fun elasticStep(t: Float): Float {
    val clamped = t.coerceIn(0f, 1f)
    val wobble = sin(clamped * PI.toFloat() * 2.2f) * 0.16f * (1f - clamped)
    return (clamped + wobble).coerceIn(0f, 1.06f)
}
