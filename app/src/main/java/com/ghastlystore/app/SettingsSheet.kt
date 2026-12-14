package com.ghastlystore.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/**
 * Настройки приложения в эстетике MargyT: бенто-сетка из пастельных плиток,
 * шапка с версией и Telegram-каналом, блок оформления с палитрами и
 * переключателем стиля интерфейса (MD3 / Glass / Expressive).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSettingsSheet(state: StoreState) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var promo by remember { mutableStateOf("") }
    var promoResult by remember { mutableStateOf<String?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = { state.appSettingsOpen = false },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 34.dp)
        ) {
            SettingsHero(state)
            Spacer(Modifier.height(18.dp))
            AppearanceBento(state)
            Spacer(Modifier.height(22.dp))
            SectionLabel(
                title = "Разделы",
                subtitle = "Всё важное — в одной сетке"
            )
            Spacer(Modifier.height(12.dp))
            SectionsBento(
                state = state,
                onAbout = { aboutOpen = true }
            )

            Spacer(Modifier.height(22.dp))
            SectionLabel(
                title = "Промокоды",
                subtitle = "Секретные коды открывают бейджи, фоны панельки и эффекты"
            )
            Spacer(Modifier.height(12.dp))
            FormField(
                value = promo,
                onValueChange = { if (it.length <= 32) promo = it.uppercase(Locale.US) },
                label = "Введите промокод"
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    promoResult = state.redeemPromo(promo)
                    promo = ""
                },
                enabled = promo.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Text("Активировать", fontWeight = FontWeight.SemiBold)
            }
            if (promoResult != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = promoResult ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(22.dp))
            SectionLabel(title = "Аккаунт", subtitle = "Сессия на этом телефоне")
            Spacer(Modifier.height(10.dp))
            AccountCard(state)
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { confirmLogout = true },
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Icon(
                    Icons.Rounded.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Выйти из аккаунта",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Выход стирает сессию на этом телефоне. Аккаунт и все посты " +
                    "остаются в Supabase — можно войти снова.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            icon = {
                Icon(
                    Icons.Rounded.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Выйти из аккаунта?", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    text = "Вы вернётесь на экран приветствия. Чтобы снова попасть " +
                        "в профиль, понадобится ник и пароль.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmLogout = false
                        state.logout()
                    }
                ) {
                    Text("Выйти", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text("Отмена") }
            }
        )
    }

    if (aboutOpen) {
        AlertDialog(
            onDismissRequest = { aboutOpen = false },
            icon = { Icon(Icons.Rounded.Apps, contentDescription = null) },
            title = { Text("GhastlyStore", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    Text(
                        text = "Магазин приложений и игр сообщества: публикации, " +
                            "отзывы, лента, репосты и личные чаты.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Версия ${BuildConfig.VERSION_NAME} · сборка " +
                            "${BuildConfig.VERSION_CODE}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Спасибо сообществу, тестерам и всем, кто присылает " +
                            "идеи, баг-репорты и просто поддерживает проект.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isOwnerName(state.profile?.username.orEmpty())) {
                        Spacer(Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = {
                                aboutOpen = false
                                state.appSettingsOpen = false
                                state.promoTrailerOpen = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = SmallShape
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Промо-трейлер", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { aboutOpen = false }) { Text("Закрыть") }
            }
        )
    }
}

// ------------------------------------------------------------- шапка

@Composable
private fun SettingsHero(state: StoreState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(17.dp))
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
            Text(
                text = "G",
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "GhastlyStore",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (state.canPublishApps) {
                    Spacer(Modifier.width(6.dp))
                    DevBadge()
                }
            }
            Text(
                text = "v${BuildConfig.VERSION_NAME} · сборка ${BuildConfig.VERSION_CODE}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        TelegramPill { openUrl(state.context, "https://t.me/ghastlystore") }
    }

    Spacer(Modifier.height(12.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickLink(
            icon = Icons.Rounded.Person,
            label = "Профиль",
            onClick = {
                state.appSettingsOpen = false
                state.tab = AppTab.PROFILE
            }
        )
        QuickLink(
            icon = Icons.Rounded.AutoAwesome,
            label = "Лента",
            onClick = {
                state.appSettingsOpen = false
                state.tab = AppTab.FEED
            }
        )
        QuickLink(
            icon = Icons.Rounded.Notifications,
            label = "Уведомления",
            onClick = {
                state.appSettingsOpen = false
                state.openNotifications()
            }
        )
        QuickLink(
            icon = Icons.Rounded.LocalFireDepartment,
            label = "Серия · ${state.streakDays}",
            onClick = { state.openStreak() }
        )
    }
}

@Composable
private fun TelegramPill(onClick: () -> Unit) {
    Surface(
        modifier = Modifier.springClick(onClick),
        shape = PillShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Send,
                contentDescription = null,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "@ghastlystore",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun QuickLink(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.springClick(onClick),
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

// --------------------------------------------------------- оформление

@Composable
private fun AppearanceBento(state: StoreState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AaMonogram(style = state.uiStyle)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Оформление",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Палитра и стиль интерфейса",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UiTheme.values().forEach { theme ->
                            PaletteDot(
                                theme = theme,
                                selected = state.theme == theme,
                                onClick = { state.selectTheme(theme) }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UiStyle.values().forEach { style ->
                    StylePill(
                        style = style,
                        selected = state.uiStyle == style,
                        onClick = { state.selectUiStyle(style) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = when (state.uiStyle) {
                    UiStyle.MD3 -> "Спокойные карточки и классические скругления."
                    UiStyle.GLASS -> "Полупрозрачные поверхности с тонкой обводкой."
                    UiStyle.EXPRESSIVE -> "Крупные живые формы и мягкие градиенты."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AaMonogram(style: UiStyle) {
    val tilt = when (style) {
        UiStyle.MD3 -> 0f
        UiStyle.GLASS -> -3f
        UiStyle.EXPRESSIVE -> -7f
    }
    val radius = when (style) {
        UiStyle.MD3 -> 24.dp
        UiStyle.GLASS -> 20.dp
        UiStyle.EXPRESSIVE -> 30.dp
    }
    val alpha = if (style == UiStyle.GLASS) 0.72f else 1f
    Box(
        modifier = Modifier
            .size(92.dp)
            .rotate(tilt)
            .clip(RoundedCornerShape(radius))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = alpha),
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = alpha),
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = alpha)
                    )
                )
            )
            .border(
                width = if (style == UiStyle.GLASS) 1.dp else 0.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(radius)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Aa",
            fontSize = 34.sp,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Icon(
            Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.35f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .size(18.dp)
        )
    }
}

@Composable
private fun PaletteDot(theme: UiTheme, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "paletteScale"
    )
    Box(
        modifier = Modifier
            .size(38.dp)
            .springClick(onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size((34 * scale).dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(paletteColors(theme)))
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = theme.label,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

private fun paletteColors(theme: UiTheme): List<Color> = when (theme) {
    UiTheme.OCEAN -> listOf(Color(0xFF006A60), Color(0xFF3D6473), Color(0xFF9FF2E4))
    UiTheme.LAVENDER -> listOf(Color(0xFF6750A4), Color(0xFF7D5260), Color(0xFFEADDFF))
    UiTheme.MATCHA -> listOf(Color(0xFF53622F), Color(0xFF7E5636), Color(0xFFD7E8AE))
}

@Composable
private fun StylePill(
    style: UiStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val background by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        label = "stylePillBackground"
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "stylePillContent"
    )
    Surface(
        modifier = modifier.springClick(onClick),
        shape = PillShape,
        color = background,
        contentColor = foreground
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = style.label,
                color = foreground,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

// ------------------------------------------------------------- сетка

@Composable
private fun SectionsBento(state: StoreState, onAbout: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BentoTile(
                title = "Профиль",
                subtitle = "Аватарка, бейджи, подложка",
                icon = Icons.Rounded.Person,
                container = c.primaryContainer,
                contentColor = c.onPrimaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                onClick = {
                    state.appSettingsOpen = false
                    state.tab = AppTab.PROFILE
                }
            )
            BentoTile(
                title = "Уведомления",
                subtitle = "Ящик сообщений",
                icon = Icons.Rounded.Notifications,
                container = c.tertiaryContainer,
                contentColor = c.onTertiaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
                iconSize = 78.dp,
                onClick = {
                    state.appSettingsOpen = false
                    state.openNotifications()
                }
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BentoTile(
                title = "Лента и визуал",
                subtitle = "Посты, репосты, комментарии",
                icon = Icons.Rounded.AutoAwesome,
                container = c.secondaryContainer,
                contentColor = c.onSecondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
                iconSize = 78.dp,
                onClick = {
                    state.appSettingsOpen = false
                    state.tab = AppTab.FEED
                }
            )
            BentoTile(
                title = "Серии",
                subtitle = if (state.streakDays > 1) {
                    "${state.streakDays} дней подряд"
                } else {
                    "Огоньки активности"
                },
                icon = Icons.Rounded.LocalFireDepartment,
                container = c.errorContainer,
                contentColor = c.onErrorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                onClick = {
                    state.appSettingsOpen = false
                    state.openStreak()
                }
            )
        }
    }

    Spacer(Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BentoTile(
            title = "Смешнявки",
            subtitle = "Пасхалки и фан",
            icon = Icons.Rounded.Science,
            container = c.surfaceContainerHigh,
            contentColor = c.onSurface,
            modifier = Modifier
                .weight(1f)
                .height(118.dp),
            iconSize = 72.dp,
            onClick = {
                state.appSettingsOpen = false
                state.openFunZone()
            }
        )
        BentoTile(
            title = "О приложении",
            subtitle = "Версия и спасибо",
            icon = Icons.Rounded.Apps,
            container = c.surfaceContainerHigh,
            contentColor = c.onSurface,
            modifier = Modifier
                .weight(1f)
                .height(118.dp),
            iconSize = 72.dp,
            onClick = onAbout
        )
    }

    Spacer(Modifier.height(10.dp))
    BentoTile(
        title = "Новогодний ивент",
        subtitle = "Зимнее обновление уже на подходе",
        icon = Icons.Rounded.AcUnit,
        container = Color(0xFF25395F),
        contentColor = Color(0xFFECF3FF),
        modifier = Modifier
            .fillMaxWidth()
            .height(134.dp),
        iconSize = 108.dp,
        badge = "Скоро появится ❄️",
        onClick = {
            state.appSettingsOpen = false
            state.openNyEvent()
        }
    )
}

@Composable
private fun BentoTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    container: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 96.dp,
    badge: String? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(container, container.copy(alpha = 0.82f))
                )
            )
            .springClick(onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor.copy(alpha = 0.16f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = 14.dp)
                .size(iconSize)
        )
        Column(modifier = Modifier.padding(15.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.78f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (badge != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = PillShape,
                    color = contentColor.copy(alpha = 0.14f),
                    contentColor = contentColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------ аккаунт

@Composable
private fun SectionLabel(title: String, subtitle: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold
    )
    Spacer(Modifier.height(2.dp))
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun AccountCard(state: StoreState) {
    val profile = state.profile
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                avatarUrl = profile?.avatarUrl ?: "",
                name = profile?.displayName ?: "?",
                size = 52.dp,
                shape = profile?.shape ?: AvatarShapeKind.COOKIE,
                spin = profile?.rotateAvatarShape == true,
                ghostFrame = state.ghostFrameEnabled
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile?.displayName ?: "Аккаунт",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (profile?.isOwner == true) {
                        Spacer(Modifier.width(4.dp))
                        VerifiedBadge(size = 16.dp)
                    }
                }
                Text(
                    text = "Вы вошли в аккаунт · сессия сохранена",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.avatarUploading) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            progress = { state.avatarProgress / 100f },
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Загружаем аватарку ${state.avatarProgress}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
