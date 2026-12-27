package com.ghastlystore.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
    // По умолчанию всегда открыта вкладка «Ghastly» — и в Приложениях, и в Играх.
    var ghastlyOnly by rememberSaveable { mutableStateOf(true) }
    // Пустой id — весь каталог текущей вкладки.
    var sectionId by rememberSaveable { mutableStateOf("") }
    var sectionsOpen by remember { mutableStateOf(false) }

    val section = StoreKind.values().firstOrNull { it.id == sectionId }

    // Жёсткое разделение каталогов: игры живут только во вкладке «Игры».
    val baseKinds = if (kind == StoreKind.GAME) {
        listOf(StoreKind.GAME)
    } else {
        StoreKind.sections().filterNot { it == StoreKind.GAME }
    }
    val kinds = section?.takeIf { baseKinds.contains(it) }?.let { listOf(it) } ?: baseKinds

    // Единый список: без деления на «От создателя» и «От разработчиков».
    // Фильтрация обёрнута в derivedStateOf: пересчёт идёт только при смене
    // каталога/вкладки/поиска, а не на каждую рекомпозицию экрана.
    val rows by remember(kind, sectionId, ghastlyOnly) {
        derivedStateOf {
            val baseKindsNow = if (kind == StoreKind.GAME) {
                listOf(StoreKind.GAME)
            } else {
                StoreKind.sections().filterNot { it == StoreKind.GAME }
            }
            val sectionNow = StoreKind.values().firstOrNull { it.id == sectionId }
            val kindsNow = sectionNow?.takeIf { baseKindsNow.contains(it) }
                ?.let { listOf(it) }
                ?: baseKindsNow
            kindsNow
                .flatMap { state.appsFor(it) }
                // Во вкладке «Ghastly» — всё, что опубликовано !Ghastly:
                // официальные проекты, creator-приложения и старые посты по нику.
                .filter {
                    !ghastlyOnly ||
                        it.official ||
                        it.fromCreator ||
                        it.developerName.trim().equals("!Ghastly", ignoreCase = true)
                }
                .distinctBy { it.id }
                // Работы самого Ghastly — сверху, остальное в прежнем порядке.
                .sortedByDescending { it.isGhastlyAuthor }
        }
    }

    val stand by remember(kind, sectionId) {
        derivedStateOf {
            state.officialApp()?.takeIf {
                kind == StoreKind.APP && (section == null || section == StoreKind.APP)
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(state.tabScrollReset) {
        listState.scrollToItem(0)
    }
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val dark = LocalGhastlyDark.current
    val searchShape = RoundedCornerShape(if (glass) 22.dp else 24.dp)

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .then(if (glass) Modifier.ghastlyRootSurface() else Modifier),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (glass) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Каталог",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (kind == StoreKind.GAME) {
                                "Игры сообщества"
                            } else {
                                "Приложения и утилиты"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    GhastlyCompactToggle(
                        options = listOf(AppTab.APPS.shortLabel, AppTab.GAMES.shortLabel),
                        selected = if (kind == StoreKind.GAME) 1 else 0,
                        onSelect = { index ->
                            val next = if (index == 1) AppTab.GAMES else AppTab.APPS
                            if (state.tab != next) state.selectTab(next)
                        }
                    )
                }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (glass) Modifier.ghastlyTopGlint(searchShape, dark) else Modifier)
            ) {
                OutlinedTextField(
                    value = state.search,
                    onValueChange = { state.search = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            if (section != null) {
                                "Поиск: ${section.section.lowercase(Locale.US)}"
                            } else {
                                "Поиск по каталогу"
                            }
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = searchShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        disabledBorderColor = Color.Transparent
                    )
                )
            }
        }

        item {
            CatalogPills(ghastlyOnly = ghastlyOnly) { ghastlyOnly = it }
        }

        item {
            SectionFilterChip(
                section = section,
                available = baseKinds,
                expanded = sectionsOpen,
                onExpandedChange = { sectionsOpen = it },
                onSelect = { sectionId = it?.id ?: "" }
            )
        }

        item {
            val bannerShape = RoundedCornerShape(if (glass) 22.dp else 26.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .clip(bannerShape)
                    .background(
                        if (glass) {
                            ghastlyGlassCardColor(dark)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    )
                    .then(if (glass) Modifier.ghastlyTopGlint(bannerShape, dark) else Modifier)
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
                            text = if (ghastlyOnly) "Ghastly" else section?.section ?: "Каталог",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (ghastlyOnly) {
                                "Официальные проекты сообщества"
                            } else {
                                "Приложения, игры и кастомизация в одном месте"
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

        // Скелетон/индикатор показываем только при первой загрузке,
        // когда кэш пуст. При фоновом обновлении уже загруженный список
        // остаётся на экране без мигания пустотой.
        if (state.catalogLoading && rows.isEmpty() && stand == null) {
            item { LoadingRow("Загружаем каталог…") }
        }

        // Карточка-визитка !Ghastly — над общим списком, без заголовков-секций.
        val standApp = stand
        if (standApp != null) {
            item(key = "stand_${standApp.id}") {
                ShatterPiece(seed = standApp.id.hashCode(), modifier = Modifier.fillMaxWidth()) {
                    StoreRow(state = state, app = standApp)
                }
            }
        }

        if (!state.catalogLoading && rows.isEmpty() && stand == null) {
            item {
                EmptyHint(
                    icon = if (ghastlyOnly) Icons.Rounded.Star else Icons.Rounded.Apps,
                    title = if (state.search.isBlank()) "Пока пусто" else "Ничего не нашлось",
                    subtitle = if (state.search.isBlank()) {
                        if (state.canPublishApps) {
                            "Нажмите «Опубликовать», чтобы добавить первый проект"
                        } else {
                            "Здесь появятся публикации сообщества"
                        }
                    } else {
                        "Попробуйте другой запрос или раздел"
                    }
                )
            }
        }

        items(rows, key = { it.id }) { app ->
            // Карточки каталога участвуют в глобальном рассыпании.
            ShatterPiece(seed = app.id.hashCode(), modifier = Modifier.fillMaxWidth()) {
                StoreRow(state = state, app = app)
            }
        }
    }
}

/** Поиск по названию, разработчику и тегам — одинаково для всех разделов. */
private fun StoreApp.matchesSearch(query: String): Boolean =
    query.isBlank() ||
        name.contains(query, ignoreCase = true) ||
        displayDeveloper.contains(query, ignoreCase = true) ||
        tags.any { it.contains(query, ignoreCase = true) }

/** Две вкладки-пилюли «Ghastly / Все» в стиле Material You. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun CatalogPills(ghastlyOnly: Boolean, onChange: (Boolean) -> Unit) {
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    GhastlyGlassBox(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        glass = glass
    ) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = if (glass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(modifier = Modifier.padding(4.dp)) {
            listOf(true to "Ghastly", false to "Все").forEach { (official, label) ->
                val selected = official == ghastlyOnly
                Surface(
                    onClick = { onChange(official) },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    color = if (selected) {
                        if (glass) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    } else {
                        Color.Transparent
                    },
                    contentColor = if (selected) {
                        if (glass) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
    }
}

/** Чип «Раздел: Все ▾» с выпадающим списком разделов каталога. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SectionFilterChip(
    section: StoreKind?,
    available: List<StoreKind>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (StoreKind?) -> Unit
) {
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    Box {
        GhastlyGlassBox(
            shape = RoundedCornerShape(50),
            glass = glass
        ) {
        Surface(
            onClick = { onExpandedChange(true) },
            shape = RoundedCornerShape(50),
            color = if (glass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Раздел: ${section?.section ?: "Все"}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            DropdownMenuItem(
                text = { Text("Все") },
                onClick = {
                    onSelect(null)
                    onExpandedChange(false)
                }
            )
            available.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.section) },
                    onClick = {
                        onSelect(item)
                        onExpandedChange(false)
                    }
                )
            }
        }
    }
}

/** Строка каталога как в Google Play. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun StoreRow(state: StoreState, app: StoreApp) {
    val pastel = app.cardColor.pastel
    val md3Style = LocalGhastlyUiStyle.current == GhastlyUiStyle.MD3 && !LocalSlopStyle.current
    val glassStyle = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val darkPalette = LocalGhastlyDark.current
    val tonalSeed = remember(app.name, app.cardColor, darkPalette) { ghastlySeedForApp(app) }
    val tonal = remember(tonalSeed, darkPalette) { ghastlyTonalPalette(tonalSeed, darkPalette) }
    val container = if (pastel) {
        if (glassStyle) Color.Transparent else Color(app.cardColor.base)
    } else if (md3Style) {
        tonal.background
    } else if (glassStyle) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val titleColor = when {
        pastel && !glassStyle -> PastelTitleColor
        md3Style -> tonal.title
        else -> MaterialTheme.colorScheme.onSurface
    }
    val bodyColor = when {
        pastel && !glassStyle -> PastelBodyColor
        md3Style -> tonal.body
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val rowShape = RoundedCornerShape(if (md3Style || glassStyle) 22.dp else 24.dp)
    GhastlyGlassBox(
        modifier = Modifier.fillMaxWidth(),
        shape = rowShape,
        glass = glassStyle
    ) {
    Surface(
        onClick = { state.openDetail(app) },
        modifier = Modifier.fillMaxWidth(),
        shape = rowShape,
        color = container
    ) {
    Box(modifier = Modifier.fillMaxWidth()) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (app.isFileDrop) {
            StorePreview(app = app, width = 56.dp, height = 74.dp)
        } else {
            StoreAppIcon(app = app, size = 56.dp)
        }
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
                if (app.isGhastlyAuthor) {
                    Spacer(Modifier.width(5.dp))
                    VerifiedBadge(size = 15.dp, onClick = { state.showOwnerBadge = true })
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
                    color = if (app.pending) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    contentColor = if (app.pending) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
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
                if (app.comingSoon) {
                    Surface(
                        shape = CircleShape,
                        color = if (pastel) {
                            titleColor.copy(alpha = 0.08f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = if (pastel) {
                            titleColor
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    ) {
                        Text(
                            text = "В разработке (скачивание пока недоступно)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            maxLines = 2
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                FormatChip(text = app.formatBadge)
                if (!app.isFileDrop) {
                    Spacer(Modifier.width(6.dp))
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
                        text = "v${app.version}",
                        style = MaterialTheme.typography.labelMedium,
                        color = bodyColor,
                        maxLines = 1
                    )
                    Dot()
                    Text(
                        text = app.displaySize,
                        style = MaterialTheme.typography.labelMedium,
                        color = bodyColor,
                        maxLines = 1
                    )
                }
                if (app.downloads > 0) {
                    Dot()
                    Text(
                        text = app.displayDownloads,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (pastel && !glassStyle) {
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
    // Векторный новогодний декор выбранной темы поверх карточки.
    WinterCardDecor(
        theme = app.winterTheme,
        modifier = Modifier.matchParentSize()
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

/** Маленькая плашка формата: APK, .KWGT, Фото, Иконки. */
@Composable
private fun FormatChip(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

/** Превью обоев и виджетов: вертикальная картинка вместо квадратной иконки. */
@Composable
private fun StorePreview(app: StoreApp, width: Dp, height: Dp) {
    val url = app.iconUrl.ifBlank { app.screenshots.firstOrNull().orEmpty() }
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(14.dp))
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
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (url.isNotBlank()) {
            AsyncImage(
                model = url,
                contentDescription = "Превью ${app.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** Иконка приложения 56.dp со скруглением 14.dp и мягким градиентом. */
@Composable
fun StoreAppIcon(app: StoreApp, size: Dp) {
    // Иконка грузится через постоянный кэш filesDir/img_cache:
    // переживает перезапуск и не сбрасывается в букву при медленной сети/VPN.
    val iconBitmap = rememberCachedImage(app.iconUrl, 256)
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
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = "Иконка ${app.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (app.iconUrl.isNotBlank()) {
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
