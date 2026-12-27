package com.ghastlystore.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun NewsScreen(state: StoreState, contentPadding: PaddingValues) {
    val selected = state.selectedNewsCategories
    val visible by remember {
        derivedStateOf {
            val query = state.newsQuery.trim()
            val selected = state.selectedNewsCategories
            state.news.filter { item ->
                val byQuery = query.isBlank() ||
                    item.title.contains(query, ignoreCase = true) ||
                    item.content.contains(query, ignoreCase = true)
                val byCategory = selected.isEmpty() || item.category in selected
                byQuery && byCategory
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(state.tabScrollReset) {
        listState.scrollToItem(0)
    }
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val dark = LocalGhastlyDark.current
    val searchShape = if (glass) RoundedCornerShape(22.dp) else RoundedCornerShape(50)

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .then(if (glass) Modifier.ghastlyRootSurface() else Modifier),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Новости",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.width(5.dp))
                        VerifiedBadge(
                            size = 17.dp,
                            onClick = { state.showOwnerBadge = true }
                        )
                        val ownerBadges = state.profileForName(OWNER_USERNAME)?.visibleBadges
                            ?: emptyList()
                        if (ownerBadges.isNotEmpty()) {
                            Spacer(Modifier.width(5.dp))
                            BadgesRow(
                                badges = ownerBadges,
                                size = 17.dp,
                                onBadgeClick = { state.openBadge(it) }
                            )
                        }
                    }
                    Text(
                        text = "Официальная лента · пишет только ${OWNER_USERNAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (glass) {
                    GhastlyHeaderBubbleGroup(
                        actions = listOf(
                            GhastlyHeaderBubbleAction(
                                icon = Icons.Rounded.Refresh,
                                contentDescription = "Обновить",
                                onClick = { state.refreshNews() }
                            ),
                            GhastlyHeaderBubbleAction(
                                icon = Icons.Rounded.Search,
                                contentDescription = "Поиск по новостям",
                                onClick = { state.newsSearchOpen = !state.newsSearchOpen }
                            ),
                            GhastlyHeaderBubbleAction(
                                icon = Icons.Rounded.Menu,
                                contentDescription = "Фильтр категорий",
                                onClick = { state.newsFilterOpen = true }
                            )
                        )
                    )
                } else {
                    IconButton(onClick = { state.refreshNews() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Обновить")
                    }
                    IconButton(onClick = { state.newsSearchOpen = !state.newsSearchOpen }) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Поиск по новостям",
                            tint = if (state.newsSearchOpen) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(onClick = { state.newsFilterOpen = true }) {
                        Icon(
                            Icons.Rounded.Menu,
                            contentDescription = "Фильтр категорий",
                            tint = if (selected.size < NewsCategories.all.size) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
            if (glass) {
                Spacer(Modifier.height(8.dp))
                GhastlyCompactToggle(
                    options = listOf(AppTab.FEED.shortLabel, AppTab.NEWS.shortLabel),
                    selected = if (state.tab == AppTab.NEWS) 1 else 0,
                    onSelect = { index ->
                        val next = if (index == 1) AppTab.NEWS else AppTab.FEED
                        if (state.tab != next) state.selectTab(next)
                    }
                )
            }
            }
        }

        if (state.newsSearchOpen) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (glass) Modifier.ghastlyTopGlint(searchShape, dark) else Modifier)
                ) {
                    OutlinedTextField(
                        value = state.newsQuery,
                        onValueChange = { state.newsQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = if (glass) searchShape else PillShape,
                        placeholder = { Text("Поиск по заголовку и тексту") },
                        colors = if (glass) {
                            OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ghastlyGlassCardColor(dark),
                                unfocusedContainerColor = ghastlyGlassCardColor(dark),
                                disabledContainerColor = ghastlyGlassCardColor(dark),
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                disabledBorderColor = Color.Transparent
                            )
                        } else {
                            OutlinedTextFieldDefaults.colors()
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                        },
                        trailingIcon = {
                            if (state.newsQuery.isNotBlank()) {
                                IconButton(onClick = { state.newsQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Очистить")
                                }
                            }
                        }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selected.size < NewsCategories.all.size) {
                    selected.forEach { category ->
                        LabelChip(
                            text = category,
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            content = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    TextButton(onClick = { state.selectedNewsCategories = NewsCategories.all.toSet() }) {
                        Text("Сбросить", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (state.newsLoading) {
            item { LoadingRow("Обновляем ленту…") }
        }

        if (!state.newsLoading && visible.isEmpty()) {
            item {
                EmptyHint(
                    icon = Icons.Rounded.Newspaper,
                    title = if (state.news.isEmpty()) "Новостей пока нет" else "Ничего не найдено",
                    subtitle = if (state.news.isEmpty()) {
                        "Официальные новости публикует владелец ${OWNER_USERNAME}"
                    } else {
                        "Измените запрос или включите другие категории в фильтре"
                    }
                )
            }
        }

        items(visible, key = { it.id }) { item ->
            ShatterPiece(seed = item.id.hashCode()) {
                NewsCard(state, item)
            }
        }
    }

    if (state.newsFilterOpen) {
        NewsFilterSheet(state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewsFilterSheet(state: StoreState) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    ModalBottomSheet(
        onDismissRequest = { state.newsFilterOpen = false },
        sheetState = sheetState,
        containerColor = ghastlySheetContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { PixelSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (glass) Modifier.ghastlyRootSurface() else Modifier)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Интересы",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Лента обновится под выбранные категории",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { state.selectedNewsCategories = NewsCategories.all.toSet() }
                ) { Text("Все") }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(4.dp))

            NewsCategories.all.forEach { category ->
                val checked = state.selectedNewsCategories.contains(category)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SmallShape)
                        .springClick {
                            state.selectedNewsCategories = if (checked) {
                                state.selectedNewsCategories - category
                            } else {
                                state.selectedNewsCategories + category
                            }
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = null)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = category,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            if (state.selectedNewsCategories.isEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Ни одна категория не выбрана — лента пустая. Нажмите «Все».",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun NewsCard(state: StoreState, item: NewsItem) {
    var menuOpen by remember(item.id) { mutableStateOf(false) }
    var confirmDelete by remember(item.id) { mutableStateOf(false) }
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val dark = LocalGhastlyDark.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .then(if (glass) Modifier.ghastlyTopGlint(CardShape, dark) else Modifier),
        shape = CardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (glass) {
                ghastlyGlassCardColor(dark)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = if (glass) {
            null
        } else {
            BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
        },
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            if (item.hasMedia) {
                if (item.isVideo) {
                    InlineVideoPlayer(
                        url = item.mediaUrl,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    )
                } else {
                    AsyncImage(
                        model = item.mediaUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .springClick { openUrl(state.context, item.mediaUrl) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LabelChip(
                        text = item.category.uppercase(),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.width(6.dp))
                    LabelChip(
                        text = if (item.isVideo) "ВИДЕО" else "НОВОСТЬ",
                        container = MaterialTheme.colorScheme.surfaceVariant,
                        content = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = item.date,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.canModerate) {
                        Box {
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Действия с новостью",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Удалить новость") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        confirmDelete = true
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (item.content.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = item.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.hasMedia && !item.isVideo) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .springClick { openUrl(state.context, item.mediaUrl) }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Открыть фото",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
            title = { Text("Удалить новость?") },
            text = { Text("Новость исчезнет из раздела «Новости» у всех пользователей.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        state.deleteNews(item)
                    }
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            }
        )
    }
}
