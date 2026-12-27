package com.ghastlystore.app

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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.temporal.ChronoUnit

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
        containerColor = ghastlySheetContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { PixelSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .ghastlyRootSurface()
                .statusBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(top = 8.dp, bottom = 30.dp)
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

            // Живой маскот Гастли в колпаке: тап — подпрыгивает и поздравляет.
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd
            ) {
                NewYearGhastlyMascot(
                    size = 92.dp,
                    bubbleOffsetY = (-46).dp,
                    modifier = Modifier.padding(top = 8.dp, end = 6.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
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
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        for (index in 0 until 44) {
            val seed = index * 37
            val x = ((seed % 100) / 100f) * size.width
            val progress = index / 44f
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

/** Экран пасхалок и фан-функций: тумблеры и рассыпание интерфейса. */
@Composable
fun FunZoneScreen(state: StoreState) {
    // Рассыпание теперь глобальное: контроллер общий для всех экранов.
    val shatter = LocalShatter.current
    val scattered = shatter.active

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .ghastlyRootSurface()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 16.dp, top = 8.dp),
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
                ShatterPiece(controller = shatter, seed = 0) {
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
                                onCheckedChange = { state.toggleKonata(it) },
                                shape = segmentedCardShape(0, 2)
                            )
                            Spacer(Modifier.height(2.dp))
                            FunToggle(
                                icon = Icons.Rounded.Palette,
                                title = "Материал Слоп",
                                subtitle = "Комично-уродливая палитра и кривые углы",
                                checked = state.materialSlop,
                                onCheckedChange = { state.toggleMaterialSlop(it) },
                                shape = segmentedCardShape(1, 2)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ---------------- рассыпать интерфейс ----------------
                ShatterPiece(controller = shatter, seed = 5) {
                    Column {
                        Button(
                            onClick = { shatter.enable() },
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
                                text = if (scattered) {
                                    "Интерфейс рассыпан"
                                } else {
                                    "Рассыпать интерфейс"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Работает на всех экранах. Наклоняйте телефон — " +
                                "элементы падают вниз и в сторону наклона, упираются " +
                                "в края и остаются кликабельными. Вернуть всё можно " +
                                "только полным перезаходом в приложение.",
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
}

/** Строка-тумблер в стиле MargyT: пружинная печенька и Pixel-тумблер. */
@Composable
private fun FunToggle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(24.dp)
) {
    ExpressiveToggleRow(
        checked = checked,
        onCheckedChange = onCheckedChange,
        icon = icon,
        title = title,
        subtitle = subtitle,
        shape = shape
    )
}
