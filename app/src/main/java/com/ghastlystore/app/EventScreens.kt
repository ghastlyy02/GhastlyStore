package com.ghastlystore.app

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// ---------------------------------------------------------------- серии

/** Экран серий-«огоньков»: сколько дней подряд человек заходит в приложение. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreakSheet(state: StoreState) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { state.streakOpen = false },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 30.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.error,
                                    MaterialTheme.colorScheme.tertiary
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = "Серии",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Огоньки за ежедневные заходы",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "${state.streakDays}",
                fontSize = 56.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (state.streakDays == 1) "день подряд" else "дней подряд",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(18.dp))
            WeekStrip(days = state.streakDays)
            Spacer(Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    StreakHint("Заходите каждый день — огонёк растёт.")
                    StreakHint("Пропустили день — серия начнётся заново.")
                    StreakHint("Скоро серии будут давать сезонные бонусы.")
                }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { state.streakOpen = false },
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Text("Понятно", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun WeekStrip(days: Int) {
    val lit = (days % 8).let { if (it == 0 && days > 0) 7 else it }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (index in 0 until 7) {
            val active = index >= 7 - lit
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                color = if (active) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (active) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakHint(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.LocalFireDepartment,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ------------------------------------------------------- новогодний ивент

private val WinterInk = Color(0xFFF2F6FF)
private val WinterBlue = Color(0xFF16264A)
private val WinterIndigo = Color(0xFF3B1E63)
private val WinterTeal = Color(0xFF0E5F6B)

/** Яркая плитка-тизер зимнего обновления со снегопадом и обратным отсчётом. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NyEventSheet(state: StoreState) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { state.nyEventOpen = false },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 30.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(WinterBlue, WinterIndigo, WinterTeal)
                        )
                    )
            ) {
                Snowfall(
                    modifier = Modifier.fillMaxSize(),
                    color = WinterInk
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = PillShape,
                        color = WinterInk.copy(alpha = 0.16f),
                        contentColor = WinterInk
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.AcUnit,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Скоро появится ❄️",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Зимний ивент",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black,
                            color = WinterInk
                        )
                        Text(
                            text = winterCountdown(),
                            style = MaterialTheme.typography.labelLarge,
                            color = WinterInk.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "Готовим зимнее обновление GhastlyStore",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Снежные узоры для панельки за аватаркой, лимитированные бейджи " +
                    "и новогодние сюрпризы в ленте. Точную дату объявим в Telegram-канале.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))
            SnowFeature(Icons.Rounded.AcUnit, "Снежные подложки и узоры")
            SnowFeature(Icons.Rounded.EmojiEvents, "Лимитированные зимние бейджи")
            SnowFeature(Icons.Rounded.Star, "Праздничные сюрпризы в ленте")

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { state.nyEventOpen = false },
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Text("Ждём праздник!", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    state.nyEventOpen = false
                    openUrl(state.context, "https://t.me/ghastlystore")
                },
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape
            ) {
                Text("Следить в Telegram", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SnowFeature(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Падающий снег: 44 детерминированные снежинки, без тяжёлых эффектов. */
@Composable
private fun Snowfall(modifier: Modifier = Modifier, color: Color) {
    val transition = rememberInfiniteTransition(label = "nySnow")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "nySnowPhase"
    )
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        for (index in 0 until 44) {
            val seed = index * 37
            val x = ((seed % 100) / 100f) * size.width
            val speed = 0.45f + ((index * 13) % 55) / 100f
            val progress = (phase * speed + index / 44f) % 1f
            val y = progress * size.height
            val radius = 1.4f + ((index * 7) % 5) * 0.55f
            val alpha = 0.25f + ((index * 11) % 60) / 100f
            drawCircle(
                color = color.copy(alpha = alpha.coerceAtMost(0.8f)),
                radius = radius.dp.toPx() / 2f + radius,
                center = Offset(x, y)
            )
        }
    }
}

private fun winterCountdown(): String = try {
    val today = LocalDate.now()
    var target = LocalDate.of(today.year, 12, 25)
    if (today.isAfter(target)) target = LocalDate.of(today.year + 1, 12, 25)
    val days = ChronoUnit.DAYS.between(today, target)
    when {
        days <= 0L -> "Уже совсем скоро"
        days == 1L -> "Завтра · 25 декабря"
        else -> "До 25 декабря · $days дн."
    }
} catch (e: Exception) {
    "Совсем скоро"
}

// ------------------------------------------------------------ смешнявки

private val compliments = listOf(
    "У тебя отличный вкус — ты же открыл GhastlyStore.",
    "Сегодня ты выглядишь как удачный релиз без багов.",
    "Твой вайб стабильнее, чем CI на зелёном билде.",
    "Печенька одобряет твой выбор аватарки.",
    "Ты — тот самый редкий пользователь, который читает правила.",
    "Пусть каждый твой апдейт проходит с первого раза.",
    "Ты светишься ярче, чем новогодняя гирлянда на главной.",
    "Хорошего человека видно по бейджам — и по добрым комментариям."
)

private val funFacts = listOf(
    "Печенька — самая популярная форма аватарки в сообществе.",
    "Первый бейдж проекта назывался просто «Создатель».",
    "Секретные промокоды прячутся в описаниях обновлений.",
    "Огоньки серий когда-нибудь превратятся в сезонные награды.",
    "Лучшие баг-репорты попадают в список благодарностей."
)

/** Экран пасхалок и фан-функций: тумблеры, комплименты, печенька и рассыпание. */
@Composable
fun FunZoneScreen(state: StoreState) {
    val profile = state.profile
    var chosenShape by remember { mutableStateOf(profile?.shape ?: AvatarShapeKind.COOKIE) }
    var complimentIndex by remember { mutableStateOf(LocalDate.now().dayOfYear % compliments.size) }
    var factIndex by remember { mutableStateOf(LocalDate.now().dayOfYear % funFacts.size) }
    var hugPulse by remember { mutableStateOf(0) }
    // Рассыпание живёт только пока экран открыт: закрыли и открыли — всё на месте.
    var scattered by remember { mutableStateOf(false) }
    val hugScale by animateFloatAsState(
        targetValue = if (hugPulse % 2 == 0) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "hugScale"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 16.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { state.funZoneOpen = false }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Смешнявки",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Пасхалки и фан-функции",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp)
            ) {
                Spacer(Modifier.height(6.dp))

                // ---------------- тумблеры фич ----------------
                ScatterItem(scattered = scattered, index = 0) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            FunToggle(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "Коната Изуми внизу экрана",
                                subtitle = "Ходит по волне. Можно схватить и бросить",
                                checked = state.konataEnabled,
                                onCheckedChange = { state.toggleKonata(it) }
                            )
                            FunToggle(
                                icon = Icons.Rounded.Palette,
                                title = "Материал Слоп",
                                subtitle = "Комично-уродливая палитра и кривые углы",
                                checked = state.materialSlop,
                                onCheckedChange = { state.toggleMaterialSlop(it) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ---------------- печенька дня ----------------
                ScatterItem(scattered = scattered, index = 1) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                avatarUrl = profile?.avatarUrl ?: "",
                                name = profile?.displayName ?: "Печенька",
                                shape = chosenShape,
                                size = 84.dp,
                                spin = true
                            )
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Печенька дня",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = compliments[complimentIndex.coerceIn(compliments.indices)],
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ---------------- комплимент и объятие ----------------
                ScatterItem(scattered = scattered, index = 2) {
                    Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    complimentIndex = (complimentIndex + 1) % compliments.size
                                },
                                modifier = Modifier.weight(1f),
                                shape = SmallShape,
                                contentPadding = PaddingValues(vertical = 11.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Комплимент", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { hugPulse += 1 },
                                modifier = Modifier.weight(1f),
                                shape = SmallShape,
                                contentPadding = PaddingValues(vertical = 11.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(17.dp)
                                        .graphicsLayer {
                                            scaleX = hugScale
                                            scaleY = hugScale
                                        }
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Обнять", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (hugPulse > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Печенька обнята и очень довольна 🤗",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // ---------------- примерка фигур ----------------
                ScatterItem(scattered = scattered, index = 3) {
                    Column {
                        Text(
                            text = "Примерь фигуру",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Пять форм аватарки — выбери настроение дня.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AvatarShapeKind.values().forEach { kind ->
                                ShapePreview(
                                    kind = kind,
                                    selected = kind == chosenShape,
                                    size = 44.dp,
                                    modifier = Modifier.springClick { chosenShape = kind }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                val current = state.profile
                                if (current == null) {
                                    state.toast("Сначала войдите в аккаунт")
                                } else {
                                    state.persistProfile(current.copy(shape = chosenShape))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = SmallShape
                        ) {
                            Text("Оставить эту форму в профиле", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // ---------------- фан-факт ----------------
                ScatterItem(scattered = scattered, index = 4) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Science,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Фан-факт",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = funFacts[factIndex.coerceIn(funFacts.indices)],
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(10.dp))
                            TextButton(
                                onClick = { factIndex = (factIndex + 1) % funFacts.size },
                                shape = PillShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Ещё факт", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // ---------------- рассыпать интерфейс ----------------
                ScatterItem(scattered = scattered, index = 5) {
                    Column {
                        Button(
                            onClick = { scattered = true },
                            enabled = !scattered,
                            modifier = Modifier.fillMaxWidth(),
                            shape = SmallShape,
                            contentPadding = PaddingValues(vertical = 13.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Science,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (scattered) "Уже рассыпано" else "Рассыпать интерфейс",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Решается перезаходом.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                ScatterItem(scattered = scattered, index = 6) {
                    Text(
                        text = "Пасхалки живут здесь: Коната, «Материал Слоп» и " +
                            "рассыпающийся интерфейс. Секретов больше, чем кажется.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/** Строка-тумблер в стиле MargyT: иконка, подписи и Switch. */
@Composable
private fun FunToggle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Ускорение без плавного старта: скорость растёт линейно, как при свободном
 * падении (t²), поэтому элементы «падают», а не «выезжают».
 */
private val GravityEasing = object : Easing {
    override fun transform(fraction: Float): Float = fraction * fraction
}

/**
 * Блок «Смешнявок», который умеет рассыпаться: при scattered = true
 * падает вниз с ускорением (гравитация), своим наклоном и сносом.
 * Скорость и задержка зависят от index — элементы падают не синхронно.
 * graphicsLayer не трогает раскладку, поэтому скролл остаётся рабочим.
 */
@Composable
private fun ScatterItem(
    scattered: Boolean,
    index: Int,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val fall = with(density) { 1250.dp.toPx() }
    val drift = with(density) { (((index % 3) - 1) * 46).dp.toPx() }
    val spin = if (index % 2 == 0) 13f + index * 3.5f else -11f - index * 3f
    val progress by animateFloatAsState(
        targetValue = if (scattered) 1f else 0f,
        animationSpec = tween(
            durationMillis = 820 + (index % 4) * 140,
            delayMillis = (index % 6) * 55,
            easing = GravityEasing
        ),
        label = "scatter$index"
    )
    Box(
        modifier = Modifier.graphicsLayer {
            translationY = progress * fall
            translationX = progress * drift
            rotationZ = progress * spin
            alpha = 1f - progress * 0.62f
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) { content() }
    }
}
