package com.ghastlystore.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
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

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val background = MaterialTheme.colorScheme.background
    val transition = rememberInfiniteTransition(label = "authBackdrop")
    val wave by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing)
        ),
        label = "authWave"
    )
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
    ) {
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
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePassword: () -> Unit,
    onBack: () -> Unit
) {
    val isRegister = state.authMode == AuthMode.REGISTER

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        tonalElevation = 4.dp,
        shadowElevation = 10.dp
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
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            CircleShape
                        )
                ) {
                    Icon(
                        Icons.Rounded.ArrowBack,
                        contentDescription = "Назад",
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (isRegister) "Новый аккаунт" else "Вход в аккаунт",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.height(16.dp))

            FormField(
                value = username,
                onValueChange = {
                    if (it.length <= 24 && it.none { ch -> ch.isWhitespace() }) onUsernameChange(it)
                },
                label = "Никнейм",
                enabled = !state.authLoading
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { if (it.length <= 64) onPasswordChange(it) },
                label = { Text("Пароль") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !state.authLoading,
                shape = SmallShape,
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

            if (isRegister) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Ник — от 3 до 24 символов без пробелов, пароль — от 6 символов. " +
                        "Никнейм должен быть уникальным.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        state.register(username, password)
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
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/**
 * Анимированная иконка: круг → квадрат → печенька → клевер.
 * Формы плавно сменяют друг друга и медленно вращаются.
 */
@Composable
private fun MorphingAppIcon() {
    val transition = rememberInfiniteTransition(label = "iconMorph")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing)
        ),
        label = "iconPhase"
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing)
        ),
        label = "iconSpin"
    )
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val secondary = MaterialTheme.colorScheme.secondary

    Canvas(modifier = Modifier.size(190.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val glow = Brush.radialGradient(
            colors = listOf(primary.copy(alpha = 0.28f), Color.Transparent),
            center = center,
            radius = size.minDimension * 0.7f
        )
        drawCircle(
            brush = glow,
            radius = size.minDimension * 0.7f,
            center = center
        )

        for (index in 0 until 4) {
            val distance = abs(phase - index)
            val wrapped = minOf(distance, 4f - distance)
            val alpha = (1f - wrapped).coerceIn(0f, 1f)
            if (alpha <= 0.01f) continue
            val path = morphPath(index, size, spin * PI.toFloat() / 180f)
            val brush = Brush.linearGradient(
                colors = listOf(
                    primary.copy(alpha = 0.95f * alpha),
                    secondary.copy(alpha = 0.9f * alpha),
                    tertiary.copy(alpha = 0.85f * alpha)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            drawPath(path, brush)
            drawPath(
                path = path,
                color = Color.White.copy(alpha = 0.30f * alpha),
                style = Stroke(width = 2.4.dp.toPx())
            )
        }
    }
}

private fun morphPath(index: Int, size: Size, rotation: Float): Path {
    return when (index) {
        0 -> avatarShapePath(size, AvatarShapeKind.CIRCLE)
        1 -> {
            val inset = size.minDimension * 0.08f
            val radius = size.minDimension * 0.22f
            Path().apply {
                addRoundRect(
                    RoundRect(
                        inset,
                        inset,
                        size.width - inset,
                        size.height - inset,
                        radius,
                        radius
                    )
                )
            }
        }
        2 -> avatarShapePath(size, AvatarShapeKind.COOKIE, rotation)
        else -> avatarShapePath(size, AvatarShapeKind.CLOVER, rotation)
    }
}
