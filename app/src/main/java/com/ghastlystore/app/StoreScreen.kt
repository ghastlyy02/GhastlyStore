package com.ghastlystore.app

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.util.Locale

/**
 * Каталог в стиле Google Play: поиск, карточка создателя и
 * аккуратные строки с иконкой 56.dp и статистикой.
 */
@Composable
fun AppsScreen(state: StoreState, kind: StoreKind, contentPadding: PaddingValues) {
    val list = state.regularAppsFor(kind)
    val official = state.officialApp()
    val creators = state.creatorApps(kind)
    val creatorRows = buildList {
        if (kind == StoreKind.APP && official != null) add(official)
        addAll(creators)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = state.search,
                onValueChange = { state.search = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        when (kind) {
                            StoreKind.APP -> "Поиск в приложениях"
                            StoreKind.GAME -> "Поиск в играх"
                        }
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    disabledBorderColor = Color.Transparent
                )
            )
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                GooglePattern(modifier = Modifier.matchParentSize(), alpha = 0.06f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (kind == StoreKind.GAME) "Игры" else "Приложения",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (kind == StoreKind.GAME) {
                                "Игры сообщества в одном месте"
                            } else {
                                "Приложения сообщества в одном месте"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (state.canPublishApps) {
                        TextButton(onClick = { state.showPublishApp = true }) {
                            Text("Опубликовать")
                        }
                    }
                }
            }
        }

        if (state.catalogLoading) {
            item { LoadingRow("Загружаем каталог…") }
        }

        if (creatorRows.isNotEmpty()) {
            item {
                Text(
                    text = "От создателя",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)
                )
            }
            items(creatorRows, key = { it.id }) { creatorApp ->
                StoreRow(state = state, app = creatorApp)
            }
            item {
                Spacer(Modifier.height(10.dp))
                if (list.isNotEmpty()) {
                    Text(
                        text = "От разработчиков",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
                    )
                }
            }
        }

        if (!state.catalogLoading && list.isEmpty()) {
            item {
                EmptyHint(
                    icon = if (kind == StoreKind.GAME) Icons.Rounded.Extension else Icons.Rounded.Apps,
                    title = if (state.search.isBlank()) "Пока пусто" else "Ничего не нашлось",
                    subtitle = if (state.search.isBlank()) {
                        if (state.canPublishApps) {
                            "Нажмите «Опубликовать», чтобы добавить ${if (kind == StoreKind.GAME) "первую игру" else "первое приложение"}"
                        } else {
                            "Здесь появятся публикации разработчиков"
                        }
                    } else {
                        "Попробуйте другой запрос"
                    }
                )
            }
        }

        items(list, key = { it.id }) { app ->
            // Карточки каталога участвуют в глобальном рассыпании.
            ShatterPiece(seed = app.id.hashCode(), modifier = Modifier.fillMaxWidth()) {
                StoreRow(state = state, app = app)
            }
        }
    }
}

/** Строка каталога как в Google Play. */
@Composable
fun StoreRow(state: StoreState, app: StoreApp) {
    val pastel = app.cardColor.pastel
    val container = if (pastel) {
        Color(app.cardColor.base)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val titleColor = if (pastel) PastelTitleColor else MaterialTheme.colorScheme.onSurface
    val bodyColor = if (pastel) PastelBodyColor else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(container)
            .springClick { state.openDetail(app) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        StoreAppIcon(app = app, size = 56.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (app.fromCreator) {
                    Spacer(Modifier.width(5.dp))
                    VerifiedBadge(size = 15.dp)
                }
                if (state.canEditApp(app)) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.07f))
                            .springClick { state.openEditApp(app) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Редактировать ${app.name}",
                            tint = titleColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = app.displayDeveloper,
                style = MaterialTheme.typography.bodySmall,
                color = bodyColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (app.pending || app.rejected) {
                Spacer(Modifier.height(5.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (app.pending) Color(0xFFFFE8C7) else Color(0xFFFFDAD6),
                    contentColor = if (app.pending) Color(0xFF5D4200) else Color(0xFF410002)
                ) {
                    Text(
                        text = app.moderationStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = StarAmber,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = app.ratingLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor
                )
                Dot()
                Text(
                    text = app.displaySize,
                    style = MaterialTheme.typography.labelMedium,
                    color = bodyColor,
                    maxLines = 1
                )
                Dot()
                Text(
                    text = app.displayDownloads,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (pastel) {
                        PastelBodyColor
                    } else if (app.inDevelopment) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun Dot() {
    Text(
        text = "·",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.outline,
        modifier = Modifier.padding(horizontal = 5.dp)
    )
}

/** Иконка приложения 56.dp со скруглением 14.dp и мягким градиентом. */
@Composable
fun StoreAppIcon(app: StoreApp, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(if (size >= 72.dp) 20.dp else 14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.40f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = app.name.trim().take(1).uppercase(Locale.getDefault()),
            style = if (size >= 72.dp) {
                MaterialTheme.typography.headlineMedium
            } else {
                MaterialTheme.typography.headlineSmall
            },
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (app.iconUrl.isNotBlank()) {
            AsyncImage(
                model = app.iconUrl,
                contentDescription = "Иконка ${app.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

internal fun openUrl(context: android.content.Context, rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return false
    val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "https://$trimmed"
    }
    return try {
        context.startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(normalized))
        )
        true
    } catch (e: Exception) {
        false
    }
}
