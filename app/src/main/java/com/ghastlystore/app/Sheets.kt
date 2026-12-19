package com.ghastlystore.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishAppSheet(state: StoreState) {
    val allowHide = remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        // Свайп закрывает шторку только с верхней шапки при скролле в самом верху.
        confirmValueChange = { it != SheetValue.Hidden || allowHide.value }
    )
    val context = state.context
    val sheetScroll = rememberScrollState()

    // Закрыли шторку во время долгой загрузки — корутина публикации
    // отменяется сразу, а флаг publishing сбрасывается в false.
    DisposableEffect(Unit) {
        onDispose { if (state.publishing) state.cancelPublishing() }
    }
    val closeSheet: () -> Unit = {
        if (state.publishing) state.cancelPublishing()
        state.showPublishApp = false
    }

    var kind by remember {
        mutableStateOf(if (state.tab == AppTab.GAMES) StoreKind.GAME else StoreKind.APP)
    }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Инструменты") }
    var version by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var iconUrl by remember { mutableStateOf("") }
    var apkUrl by remember { mutableStateOf("") }
    var sizeMb by remember { mutableStateOf("") }
    var ageRating by remember { mutableStateOf("12+") }
    var apkUri by remember { mutableStateOf<Uri?>(null) }
    var apkFileName by remember { mutableStateOf("") }
    var screenshots by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var cardColor by remember { mutableStateOf(CardColor.STANDARD) }
    var winterTheme by remember { mutableStateOf(WinterTheme.NONE) }
    var iconUri by remember { mutableStateOf<Uri?>(null) }
    // Официальный проект !Ghastly (колонка is_official) — только для владельца.
    var official by remember { mutableStateOf(false) }
    // «Сделано не мной»: чужая работа, доступно каждому пользователю.
    var isThirdParty by remember { mutableStateOf(false) }
    // Анонс «Скоро появится»: APK не обязателен.
    var comingSoon by remember { mutableStateOf(false) }
    // Официальный раздел доступен владельцу и аккаунту !Ghastly всегда,
    // независимо от того, обычная это публикация или анонс.
    val isOwner = state.profile?.isOwner == true || state.isCreator

    val pickIcon = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) iconUri = uri
    }

    val pickApk = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            apkUri = uri
            apkFileName = MediaTools.displayName(context, uri) ?: "app.apk"
        }
    }

    val pickScreenshots = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            screenshots = (screenshots + uris).take(8)
        }
    }

    val appCategories = listOf(
        "Инструменты", "Медиа", "Соцсети", "Продуктивность", "Моды", "Фото"
    )
    val gameCategories = listOf(
        "Аркады", "Экшн", "Головоломки", "Стратегии", "Симуляторы", "Гонки"
    )
    val categoriesFor: (StoreKind) -> List<String> = { item ->
        when (item) {
            StoreKind.GAME -> gameCategories
            StoreKind.LAUNCHER -> listOf("Pixel", "Material You", "Минимализм", "One UI")
            StoreKind.WIDGET -> listOf("KWGT", "Часы", "Погода", "Музыка")
            StoreKind.ICON_PACK -> listOf("Material You", "Pixel", "Линейные", "3D")
            StoreKind.WALLPAPER -> listOf("Градиенты", "Пейзажи", "Абстракция", "Material You")
            StoreKind.CUSTOM_APP -> listOf("KWGT", "Персонализация", "Значки", "Виджеты", "Темы")
            else -> appCategories
        }
    }

    // Подписи и mime для кнопки файла: виджеты — .kwgt, обои — фото, остальное — APK.
    val fileLabel = when (kind) {
        StoreKind.WIDGET -> "Выбрать .kwgt файл"
        StoreKind.WALLPAPER -> "Выбрать фото обоев"
        else -> "Выбрать .apk файл"
    }
    val fileMime = when (kind) {
        StoreKind.WIDGET -> "*/*"
        StoreKind.WALLPAPER -> "image/*"
        else -> "application/vnd.android.package-archive"
    }

    ModalBottomSheet(
        onDismissRequest = { closeSheet() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { PixelSheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .blockSheetDrag()
                .verticalScroll(sheetScroll)
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .sheetHeaderSwipeGate(allowHide) { sheetScroll.value == 0 },
                verticalAlignment = Alignment.CenterVertically
            ) {
                PinnedBackBubble(
                    onClick = { closeSheet() }
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Новая публикация",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Появится в каталоге и в вашем профиле",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DevBadge()
            }
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StoreKind.values().forEach { item ->
                    FilterChip(
                        selected = kind == item,
                        onClick = {
                            kind = item
                            category = categoriesFor(item).first()
                        },
                        enabled = !state.publishing,
                        label = { Text(kindTitle(item)) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            FormField(value = name, onValueChange = { name = it }, label = "Название")
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Категория",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categoriesFor(kind).forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        enabled = !state.publishing,
                        label = { Text(item) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Сделано не мной (чужое приложение)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isThirdParty) {
                                "В описании появится синяя плашка «Создано не автором публикации»"
                            } else {
                                "Публикация от вашего имени"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isThirdParty,
                        onCheckedChange = { if (!state.publishing) isThirdParty = it },
                        enabled = !state.publishing
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Скоро появится (Анонс)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (comingSoon) {
                                "Анонс без APK: в каталоге будет статус «В разработке (скачивание пока недоступно)»"
                            } else {
                                "Обычная публикация с готовым файлом"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = comingSoon,
                        onCheckedChange = { if (!state.publishing) comingSoon = it },
                        enabled = !state.publishing
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (isOwner) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Выложить в раздел Ghastly",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (official) {
                                    "Официальный проект !Ghastly · работает и для анонса"
                                } else {
                                    "В общий каталог «Все»"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = official,
                            onCheckedChange = { if (!state.publishing) official = it },
                            enabled = !state.publishing
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(12.dp))
            FormField(value = version, onValueChange = { version = it }, label = "Версия (1.0.0)")
            Spacer(Modifier.height(12.dp))
            FormField(
                value = description,
                onValueChange = { description = it },
                label = "Описание",
                singleLine = false,
                minLines = 3
            )
            Spacer(Modifier.height(12.dp))
            FormField(
                value = sizeMb,
                onValueChange = { value ->
                    sizeMb = value.filter { it.isDigit() || it == '.' || it == ',' }.take(7)
                },
                label = "Размер в МБ (например 48.6)",
                keyboardType = KeyboardType.Decimal
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Возрастной рейтинг",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("3+", "12+", "16+", "18+").forEach { rating ->
                    FilterChip(
                        selected = ageRating == rating,
                        onClick = { ageRating = rating },
                        enabled = !state.publishing,
                        label = { Text(rating) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            FormField(
                value = iconUrl,
                onValueChange = { iconUrl = it },
                label = "Ссылка на иконку (https://…)",
                keyboardType = KeyboardType.Uri
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { pickIcon.launch("image/*") },
                enabled = !state.publishing,
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
            ) {
                if (iconUri != null) {
                    AsyncImage(
                        model = iconUri,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (iconUri == null) "Выбрать иконку с телефона" else "Иконка выбрана",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            if (iconUri != null) {
                TextButton(onClick = { if (!state.publishing) iconUri = null }) {
                    Text("Убрать иконку")
                }
            }
            Spacer(Modifier.height(12.dp))
            FormField(
                value = apkUrl,
                onValueChange = { apkUrl = it },
                label = when {
                    comingSoon -> "Ссылка на APK (необязательно для анонса)"
                    kind == StoreKind.WALLPAPER -> "Ссылка на фото (https://…)"
                    else -> "Ссылка на файл (https://…)"
                },
                isError = !comingSoon && apkUrl.isBlank() && apkUri == null,
                keyboardType = KeyboardType.Uri
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { pickApk.launch(fileMime) },
                enabled = !state.publishing,
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = when (kind) {
                        StoreKind.WALLPAPER -> Icons.Rounded.Image
                        StoreKind.WIDGET -> Icons.Rounded.Widgets
                        else -> Icons.Rounded.Add
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (apkUri == null) fileLabel else "Выбран: $apkFileName",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (apkUri != null) {
                TextButton(onClick = { if (!state.publishing) { apkUri = null; apkFileName = "" } }) {
                    Text("Убрать файл")
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Скриншоты (до 8)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = { pickScreenshots.launch("image/*") },
                enabled = !state.publishing,
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (screenshots.isEmpty()) {
                        "Добавить скриншоты"
                    } else {
                        "Добавлено: ${screenshots.size}"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
            if (screenshots.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(screenshots.size, key = { screenshots[it] }) { index ->
                        val uri = screenshots[index]
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Скриншот ${index + 1}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .size(22.dp)
                                    .springClick {
                                        if (!state.publishing) {
                                            screenshots = screenshots.filterIndexed { i, _ -> i != index }
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Убрать скриншот",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            CardColorPicker(
                selected = cardColor,
                enabled = !state.publishing,
                onSelect = { cardColor = it }
            )
            Spacer(Modifier.height(16.dp))
            WinterThemePicker(
                selected = winterTheme,
                enabled = !state.publishing,
                onSelect = { winterTheme = it }
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    state.publishApp(
                        PublishRequest(
                            name = name.trim(),
                            kind = kind,
                            category = category,
                            version = version.ifBlank { "1.0.0" }.trim(),
                            description = description.ifBlank { "Описание пока не добавлено" }.trim(),
                            iconUrl = iconUrl.trim(),
                            apkUrl = apkUrl.trim(),
                            apkUri = apkUri,
                            apkFileName = apkFileName.ifBlank {
                                when (kind) {
                                    StoreKind.WIDGET -> "widget.kwgt"
                                    StoreKind.WALLPAPER -> "wallpaper.jpg"
                                    StoreKind.ICON_PACK -> "icons.apk"
                                    else -> "app.apk"
                                }
                            },
                            sizeMb = sizeMb.replace(',', '.').toFloatOrNull() ?: 0f,
                            ageRating = ageRating,
                            screenshots = screenshots,
                            cardColor = cardColor,
                            winterTheme = winterTheme,
                            iconUri = iconUri,
                            // Тумблер «Опубликовать в раздел Ghastly» виден только владельцу.
                            official = isOwner && official,
                            isThirdParty = isThirdParty,
                            comingSoon = comingSoon
                        )
                    )
                },
                enabled = name.isNotBlank() && (comingSoon || apkUrl.isNotBlank() || apkUri != null) && !state.publishing,
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                if (state.publishing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (apkUri != null && state.publishAppProgress in 1..99) {
                            "Загрузка файла ${state.publishAppProgress}%"
                        } else {
                            "Публикация…"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Опубликовать", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardColorPicker(
    selected: CardColor,
    enabled: Boolean = true,
    onSelect: (CardColor) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Цвет карточки",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CardColor.values().forEach { color ->
                val isSelected = color == selected
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (color.pastel) {
                                Color(color.base)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        )
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            shape = CircleShape
                        )
                        .then(
                            if (enabled) {
                                Modifier.springClick { onSelect(color) }
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isSelected -> Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = color.label,
                            tint = if (color.pastel) PastelTitleColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                        color == CardColor.STANDARD -> Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = color.label,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = selected.label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Выбор новогодней темы оформления карточки приложения в каталоге. */
@Composable
fun WinterThemePicker(
    selected: WinterTheme,
    enabled: Boolean = true,
    onSelect: (WinterTheme) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Новогодняя тема карточки",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Векторный зимний декор на карточке в каталоге",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WinterTheme.values().forEach { theme ->
                val isSelected = theme == selected
                Column(
                    modifier = Modifier.width(132.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(66.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                },
                                shape = RoundedCornerShape(16.dp)
                            )
                            .then(
                                if (enabled) {
                                    Modifier.springClick { onSelect(theme) }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        WinterCardDecor(
                            theme = theme,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (theme == WinterTheme.NONE) {
                            Text(
                                text = "Без декора",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = theme.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = selected.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Редактирование своей публикации: обновление APK, иконки и данных. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditAppSheet(state: StoreState) {
    val app = state.editingApp ?: return
    val allowHide = remember(app.id) { mutableStateOf(false) }
    val context = state.context
    val sheetScroll = rememberScrollState()
    val scope = rememberCoroutineScope()

    // Если редактор закрыт во время сохранения — загрузка отменяется,
    // индикаторы сбрасываются, вкладки не зависают.
    DisposableEffect(app.id) {
        onDispose { if (state.editingSaving) state.cancelEditing() }
    }

    var name by remember(app.id) { mutableStateOf(app.name) }
    var description by remember(app.id) {
        mutableStateOf(app.description)
    }
    var version by remember(app.id) { mutableStateOf(app.version) }
    var sizeMb by remember(app.id) {
        mutableStateOf(if (app.sizeMb > 0f) app.sizeMb.toString() else "")
    }
    var iconUrl by remember(app.id) { mutableStateOf(app.iconUrl) }
    var cardColor by remember(app.id) { mutableStateOf(app.cardColor) }
    var winterTheme by remember(app.id) { mutableStateOf(app.winterTheme) }
    var iconUri by remember(app.id) { mutableStateOf<Uri?>(null) }
    var apkUri by remember(app.id) { mutableStateOf<Uri?>(null) }
    var apkFileName by remember(app.id) { mutableStateOf("") }
    var whatsNew by remember(app.id) { mutableStateOf(app.whatsNew) }
    var confirmDelete by remember(app.id) { mutableStateOf(false) }
    // Тип публикации редактируется и у уже опубликованных постов:
    // так работу можно одним кликом перенести в нужный раздел каталога.
    var kind by remember(app.id) { mutableStateOf(app.kind) }
    var isThirdParty by remember(app.id) { mutableStateOf(app.isThirdParty) }
    var comingSoon by remember(app.id) { mutableStateOf(app.comingSoon) }
    var official by remember(app.id) { mutableStateOf(app.official) }
    var showResetDialog by remember(app.id) { mutableStateOf(false) }

    // Есть ли несохранённые правки: при закрытии спрашиваем подтверждение.
    val initialSize = if (app.sizeMb > 0f) app.sizeMb.toString() else ""
    val dirty = name != app.name ||
        description != app.description ||
        version != app.version ||
        sizeMb != initialSize ||
        iconUrl != app.iconUrl ||
        cardColor != app.cardColor ||
        winterTheme != app.winterTheme ||
        whatsNew != app.whatsNew ||
        kind != app.kind ||
        isThirdParty != app.isThirdParty ||
        comingSoon != app.comingSoon ||
        official != app.official ||
        iconUri != null ||
        apkUri != null

    // Шторку нельзя «молча» увести вниз, пока в форме есть правки:
    // иначе редактор исчезает, а нижняя панель остаётся скрытой.
    // Вместо этого показываем вопрос о сбросе, а шторка остаётся на месте.
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            when {
                target != SheetValue.Hidden -> true
                !allowHide.value -> false
                dirty && !state.editingSaving -> {
                    showResetDialog = true
                    false
                }
                else -> true
            }
        }
    )

    // «Нет» в диалоге: закрывается только сам диалог, редактор и форма остаются.
    val keepEditing: () -> Unit = {
        showResetDialog = false
        allowHide.value = false
        scope.launch { if (!sheetState.isVisible) sheetState.show() }
    }

    // «Да»: форма сбрасывается к сохранённым значениям и редактор закрывается,
    // главный экран снова показывает нижнюю панель.
    val resetAndClose: () -> Unit = {
        showResetDialog = false
        allowHide.value = false
        name = app.name
        description = app.description
        version = app.version
        sizeMb = initialSize
        iconUrl = app.iconUrl
        cardColor = app.cardColor
        winterTheme = app.winterTheme
        iconUri = null
        apkUri = null
        apkFileName = ""
        whatsNew = app.whatsNew
        kind = app.kind
        isThirdParty = app.isThirdParty
        comingSoon = app.comingSoon
        official = app.official
        state.closeEditApp()
    }

    val requestClose: () -> Unit = {
        when {
            state.editingSaving -> state.closeEditApp()
            dirty -> showResetDialog = true
            else -> state.closeEditApp()
        }
    }

    val pickIcon = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) iconUri = uri
    }
    val pickApk = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            apkUri = uri
            apkFileName = MediaTools.displayName(context, uri) ?: "update.apk"
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            // Если шторку всё-таки увели вниз с несохранёнными правками —
            // возвращаем её на место и спрашиваем про сброс.
            if (dirty && !state.editingSaving) {
                showResetDialog = true
                allowHide.value = false
                scope.launch { if (!sheetState.isVisible) sheetState.show() }
            } else {
                requestClose()
            }
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { PixelSheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .blockSheetDrag()
                .verticalScroll(sheetScroll)
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .sheetHeaderSwipeGate(allowHide) { sheetScroll.value == 0 },
                verticalAlignment = Alignment.CenterVertically
            ) {
                PinnedBackBubble(onClick = requestClose)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Редактирование",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                if (state.canModerate) DevBadge()
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = app.name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))

            Text(
                text = "Тип публикации",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StoreKind.values().forEach { item ->
                    FilterChip(
                        selected = kind == item,
                        onClick = { kind = item },
                        enabled = !state.editingSaving,
                        label = { Text(kindTitle(item)) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Сделано не мной (чужое приложение)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isThirdParty) {
                                "Показывается синяя плашка «Создано не автором публикации»"
                            } else {
                                "Обычное описание приложения"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isThirdParty,
                        onCheckedChange = { if (!state.editingSaving) isThirdParty = it },
                        enabled = !state.editingSaving
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Скоро появится (Анонс)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (comingSoon) {
                                "Анонс без APK: в каталоге будет статус «В разработке (скачивание пока недоступно)»"
                            } else {
                                "Обычная публикация с файлом"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = comingSoon,
                        onCheckedChange = { if (!state.editingSaving) comingSoon = it },
                        enabled = !state.editingSaving
                    )
                }
            }
            if (state.isCreator) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Выложить в раздел Ghastly",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (official) {
                                    "Официальный проект !Ghastly · доступно и для анонса"
                                } else {
                                    "В общий каталог «Все»"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = official,
                            onCheckedChange = { if (!state.editingSaving) official = it },
                            enabled = !state.editingSaving
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                StoreAppIcon(app = app, size = 64.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Иконка приложения",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { pickIcon.launch("image/*") },
                            enabled = !state.editingSaving,
                            shape = SmallShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (iconUri == null) "Новая" else "Выбрана",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (iconUri != null) {
                            TextButton(
                                onClick = { iconUri = null },
                                enabled = !state.editingSaving
                            ) {
                                Text("Убрать", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            FormField(value = name, onValueChange = { name = it }, label = "Название")
            Spacer(Modifier.height(12.dp))
            FormField(
                value = description,
                onValueChange = { description = it },
                label = "Описание",
                singleLine = false,
                minLines = 3
            )
            Spacer(Modifier.height(12.dp))
            FormField(value = version, onValueChange = { version = it }, label = "Версия")
            Spacer(Modifier.height(12.dp))
            FormField(
                value = sizeMb,
                onValueChange = { value ->
                    sizeMb = value.filter { it.isDigit() || it == '.' || it == ',' }.take(7)
                },
                label = "Размер в МБ",
                keyboardType = KeyboardType.Decimal
            )
            Spacer(Modifier.height(12.dp))
            FormField(
                value = iconUrl,
                onValueChange = { iconUrl = it },
                label = "Ссылка на иконку (https://…)",
                keyboardType = KeyboardType.Uri
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { pickApk.launch("application/vnd.android.package-archive") },
                enabled = !state.editingSaving,
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (apkUri == null) "Загрузить новый APK" else "Выбран: $apkFileName",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (apkUri != null) {
                TextButton(
                    onClick = { apkUri = null; apkFileName = "" },
                    enabled = !state.editingSaving
                ) {
                    Text("Убрать файл")
                }
            }
            Spacer(Modifier.height(14.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                WhatsNewHeader()
                Spacer(Modifier.height(8.dp))
                FormField(
                    value = whatsNew,
                    onValueChange = { whatsNew = it },
                    label = "Что нового",
                    singleLine = false,
                    minLines = 4,
                    isError = apkUri != null && whatsNew.isBlank(),
                    enabled = !state.editingSaving
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (apkUri != null && whatsNew.isBlank()) {
                        "Для нового APK обязательно опишите изменения"
                    } else {
                        "Опишите, что изменилось в новой версии приложения"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (apkUri != null && whatsNew.isBlank()) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
            CardColorPicker(
                selected = cardColor,
                enabled = !state.editingSaving,
                onSelect = { cardColor = it }
            )
            Spacer(Modifier.height(16.dp))
            WinterThemePicker(
                selected = winterTheme,
                enabled = !state.editingSaving,
                onSelect = { winterTheme = it }
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    state.saveEditedApp(
                        app = app,
                        name = name.trim().ifBlank { app.name },
                        description = description.trim(),
                        version = version.trim().ifBlank { app.version },
                        sizeMb = sizeMb.replace(',', '.').toFloatOrNull() ?: app.sizeMb,
                        iconUrl = iconUrl.trim(),
                        cardColor = cardColor,
                        winterTheme = winterTheme,
                        apkUri = apkUri,
                        apkFileName = apkFileName,
                        iconUri = iconUri,
                        whatsNew = whatsNew,
                        kind = kind,
                        // Зелёная галочка остаётся только у аккаунта !Ghastly.
                        authorBadge = if (app.isGhastlyAuthor) "green" else "",
                        isThirdParty = isThirdParty,
                        comingSoon = comingSoon,
                        official = official
                    )
                },
                enabled = name.isNotBlank() && !state.editingSaving &&
                    (apkUri == null || whatsNew.isNotBlank()),
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                if (state.editingSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.editingProgress in 1..99) {
                            "Загрузка ${state.editingProgress}%"
                        } else {
                            "Сохраняем…"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Сохранить изменения", fontWeight = FontWeight.SemiBold)
                }
            }
            if (state.canEditApp(app)) {
                // Визуально отделяем опасное действие от «Сохранить изменения».
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Опасная зона",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { confirmDelete = true },
                    enabled = !state.editingSaving && !state.deletingApp,
                    modifier = Modifier.fillMaxWidth(),
                    shape = SmallShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    if (state.deletingApp) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onError
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Удаляем…", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Удалить приложение", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showResetDialog) {
        AlertDialog(
            // Тап мимо диалога и системный «назад» — это тоже «Нет»:
            // редактор должен остаться открытым вместе с введёнными данными.
            onDismissRequest = keepEditing,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = CardShape,
            title = { Text("Сбросить прогресс?") },
            text = { Text("Вы правда хотите сбросить ваш прогресс редактирования?") },
            confirmButton = {
                TextButton(
                    enabled = !state.editingSaving,
                    onClick = resetAndClose
                ) {
                    Text(
                        text = "Да",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = keepEditing) {
                    Text("Нет")
                }
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { if (!state.deletingApp) confirmDelete = false },
            icon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = CardShape,
            title = { Text("Удалить приложение?") },
            text = {
                Text("Вы правда хотите удалить своё приложение?")
            },
            confirmButton = {
                TextButton(
                    enabled = !state.deletingApp,
                    onClick = {
                        confirmDelete = false
                        state.deleteApp(app)
                    }
                ) {
                    Text(
                        text = "Да",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.deletingApp,
                    onClick = { confirmDelete = false }
                ) {
                    Text("Нет")
                }
            }
        )
    }
}

/** Ящик сообщений: список уведомлений из Supabase. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(state: StoreState) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )

    ModalBottomSheet(
        onDismissRequest = { state.notificationsOpen = false },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { PixelSheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Сообщения",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (state.unreadNotifications > 0) {
                            "Непрочитанных: ${state.unreadNotifications}"
                        } else {
                            "Все уведомления прочитаны"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.unreadNotifications > 0) {
                    TextButton(onClick = { state.markAllNotificationsRead() }) {
                        Text("Прочитать все")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            if (state.notificationsLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (state.notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Пока нет уведомлений",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.blockSheetDrag(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.notifications, key = { it.id }) { note ->
                        NotificationRow(state = state, note = note)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(state: StoreState, note: AppNotification) {
    val accent = when (note.kind) {
        "approved", NotificationKinds.DEV_APPROVED,
        NotificationKinds.DEV_APPLY_APPROVED -> Color(0xFF2E7D32)

        "rejected", NotificationKinds.DEV_REJECTED,
        NotificationKinds.DEV_APPLY_REJECTED -> MaterialTheme.colorScheme.error

        "warning" -> Color(0xFFB26A00)
        NotificationKinds.DEV_APPLY -> Color(0xFF3F5BD8)
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (note.isRead) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        modifier = Modifier
            .fillMaxWidth()
            .springClick { state.openNotification(note) }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (note.kind) {
                        "approved", NotificationKinds.DEV_APPROVED,
                        NotificationKinds.DEV_APPLY_APPROVED -> Icons.Rounded.Check

                        "rejected", "warning", NotificationKinds.DEV_REJECTED,
                        NotificationKinds.DEV_APPLY_REJECTED -> Icons.Rounded.Close

                        NotificationKinds.DEV_APPLY -> Icons.Rounded.Code
                        else -> Icons.Rounded.Notifications
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (note.isRead) FontWeight.SemiBold else FontWeight.ExtraBold
                )
                if (note.body.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = note.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        // Заявку в списке показываем кратко: полный текст —
                        // в развёрнутом письме.
                        maxLines = if (note.devApplicationPending) 2 else Int.MAX_VALUE,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (note.isDevApplication) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "Заявитель: @" + note.applicantName.ifBlank { "неизвестный" },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                } else if (note.appName.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "Приложение: ${note.appName}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = note.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (note.isDevApplication) {
                    Spacer(Modifier.height(6.dp))
                    if (note.devApplicationPending) {
                        TextButton(
                            onClick = { state.openDevLetter(note) },
                            shape = PillShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Развернуть письмо",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            text = if (note.kind == NotificationKinds.DEV_APPLY_APPROVED) {
                                "Заявка одобрена"
                            } else {
                                "Заявка отклонена"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
            }
            if (!note.isRead) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishNewsSheet(state: StoreState) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    val context = state.context

    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf("") }
    var isVideo by remember { mutableStateOf(false) }
    var mediaUri by remember { mutableStateOf<Uri?>(null) }
    var mediaName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(NewsCategories.DEFAULT) }

    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            mediaUri = uri
            mediaName = MediaTools.displayName(context, uri) ?: if (isVideo) "video.mp4" else "photo.jpg"
            val mime = MediaTools.mimeOf(context, uri, "")
            if (mime.startsWith("video/")) isVideo = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!state.publishing) state.showPublishNews = false },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { PixelSheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .blockSheetDrag()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Новая новость",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (state.profile?.isOwner == true) {
                    Spacer(Modifier.width(5.dp))
                    VerifiedBadge(size = 17.dp)
                }
                Spacer(Modifier.weight(1f))
                DevBadge()
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Официальная лента · пост увидит весь магазин",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            FormField(value = title, onValueChange = { title = it }, label = "Заголовок")
            Spacer(Modifier.height(12.dp))
            FormField(
                value = content,
                onValueChange = { content = it },
                label = "Текст новости",
                singleLine = false,
                minLines = 4
            )
            Spacer(Modifier.height(14.dp))

            Text(
                text = "Категория",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NewsCategories.all.forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        enabled = !state.publishing,
                        label = { Text(item) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isVideo,
                    onClick = { isVideo = false },
                    enabled = !state.publishing,
                    label = { Text("Фото") },
                    leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = isVideo,
                    onClick = { isVideo = true },
                    enabled = !state.publishing,
                    label = { Text("Видео") },
                    leadingIcon = { Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            Spacer(Modifier.height(12.dp))

            FormField(
                value = mediaUrl,
                onValueChange = { mediaUrl = it },
                label = "Ссылка на медиа (https://…)",
                keyboardType = KeyboardType.Uri
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { pickMedia.launch(if (isVideo) "video/*" else "image/*") },
                enabled = !state.publishing,
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        mediaUri == null -> "Выбрать ${if (isVideo) "видео" else "фото"} с телефона"
                        else -> "Выбран: $mediaName"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (mediaUri != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { if (!state.publishing) { mediaUri = null; mediaName = "" } }) {
                        Text("Убрать файл")
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    state.publishNews(
                        title = title.trim(),
                        content = content.trim(),
                        mediaUrl = mediaUrl.trim(),
                        mediaType = if (isVideo) "video" else "image",
                        category = category,
                        uri = mediaUri,
                        fileName = mediaName
                    )
                },
                enabled = title.isNotBlank() && !state.publishing &&
                    (mediaUrl.isNotBlank() || mediaUri != null || content.isNotBlank()),
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                if (state.publishing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (mediaUri != null && state.publishNewsProgress in 1..99) {
                            "Загрузка ${state.publishNewsProgress}%"
                        } else {
                            "Публикация…"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Опубликовать", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

/** Создание и редактирование поста: текст + фото или видео из галереи. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostComposerSheet(state: StoreState) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    val context = state.context
    val editing = state.editingPost

    var text by remember(editing?.id) { mutableStateOf(editing?.content ?: "") }
    var mediaUri by remember(editing?.id) { mutableStateOf<Uri?>(null) }
    var mediaName by remember(editing?.id) { mutableStateOf("") }
    var isVideo by remember(editing?.id) { mutableStateOf(editing?.isVideo == true) }
    var keepMedia by remember(editing?.id) { mutableStateOf(editing?.hasMedia == true) }

    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            mediaUri = uri
            mediaName = MediaTools.displayName(
                context,
                uri
            ) ?: if (isVideo) "video.mp4" else "photo.jpg"
            val mime = MediaTools.mimeOf(context, uri, "")
            if (mime.startsWith("video/")) isVideo = true
            keepMedia = false
        }
    }

    val closeSheet: () -> Unit = {
        if (!state.postSaving) {
            state.postComposerOpen = false
            state.editingPost = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = closeSheet,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { PixelSheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .blockSheetDrag()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (editing == null) "Новый пост" else "Редактировать пост",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                if (state.profile?.isOwner == true) {
                    VerifiedBadge(size = 18.dp)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Пост появится в ленте сообщества и в вашем профиле",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 1200) text = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Что нового?") },
                minLines = 4,
                maxLines = 10,
                shape = SmallShape,
                enabled = !state.postSaving
            )
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isVideo,
                    onClick = { isVideo = false },
                    enabled = !state.postSaving,
                    label = { Text("Фото") },
                    leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = isVideo,
                    onClick = { isVideo = true },
                    enabled = !state.postSaving,
                    label = { Text("Видео") },
                    leadingIcon = { Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            Spacer(Modifier.height(10.dp))

            OutlinedButton(
                onClick = { pickMedia.launch(if (isVideo) "video/*" else "image/*") },
                enabled = !state.postSaving,
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        mediaUri != null -> "Выбран: $mediaName"
                        keepMedia -> "Заменить медиа"
                        else -> "Выбрать ${if (isVideo) "видео" else "фото"} из галереи"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (mediaUri != null || keepMedia) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = {
                            if (!state.postSaving) {
                                mediaUri = null
                                mediaName = ""
                                keepMedia = false
                            }
                        }
                    ) { Text("Убрать медиа") }
                    Spacer(Modifier.weight(1f))
                }
            }

            val previewUri = mediaUri
            if (previewUri != null) {
                Spacer(Modifier.height(4.dp))
                if (isVideo) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(SmallShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                } else {
                    AsyncImage(
                        model = previewUri,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(SmallShape),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                }
            } else if (keepMedia && editing != null && editing.hasMedia) {
                Spacer(Modifier.height(4.dp))
                PostMedia(
                    url = editing.mediaUrl,
                    isVideo = editing.isVideo,
                    height = 160.dp,
                    onClick = { openUrl(state.context, editing.mediaUrl) }
                )
            }

            if (state.postSaving) {
                Spacer(Modifier.height(12.dp))
                if (state.postProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { state.postProgress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Загрузка ${state.postProgress}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    state.savePost(
                        content = text,
                        uri = mediaUri,
                        fileName = mediaName,
                        mediaType = if (isVideo) "video" else "image"
                    )
                },
                enabled = (text.isNotBlank() || mediaUri != null || keepMedia) && !state.postSaving,
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                if (state.postSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Сохраняем…", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (editing == null) "Опубликовать" else "Сохранить",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

/** Управление своим репостом: подпись или удаление. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepostSheet(state: StoreState) {
    val target = state.repostTarget ?: return
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    var note by remember(target.kind, target.targetId) { mutableStateOf(target.note) }

    ModalBottomSheet(
        onDismissRequest = { state.repostTarget = null },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { PixelSheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .blockSheetDrag()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Text(
                text = "Ваш репост",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (target.kind == RepostKind.REVIEW) {
                    "Отзыв · ${target.appName.ifBlank { "приложение" }}"
                } else {
                    "Пост · ${target.post?.username ?: "пользователь"}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            Surface(
                shape = SmallShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(Modifier.padding(12.dp)) {
                    val review = target.review
                    val post = target.post
                    when {
                        review != null -> {
                            Stars(rating = review.stars.toFloat(), starSize = 13.dp)
                            Spacer(Modifier.height(4.dp))
                            Text(review.text, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "— ${review.author}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        post != null -> {
                            Text(
                                text = post.content.ifBlank { "Пост с медиа" },
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "— ${post.username}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 140) note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Подпись к репосту") },
                placeholder = { Text("Например: «о это я ахахах»") },
                minLines = 2,
                maxLines = 4,
                shape = SmallShape
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { state.saveRepostNote(target, note) },
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Text(
                    text = if (note.isBlank()) "Убрать подпись" else "Сохранить подпись",
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { state.removeRepost(target) },
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Удалить репост", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Пружинное окно про владельца: открывается по зелёной галочке. */
@Composable
fun OwnerBadgeDialog(onDismiss: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.55f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "ownerBadgeScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(160),
        label = "ownerBadgeAlpha"
    )
    val green = Color(0xFF1E9E55)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                },
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(50))
                        .background(green.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = green,
                        modifier = Modifier.size(48.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = OWNER_USERNAME,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(5.dp))
                    VerifiedBadge(size = 20.dp)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Владелец и создатель GhastlyStore",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Официальные новости, обновления и модерация магазина.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = SmallShape,
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text("Круто", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}


/** Компактная мини-карточка пользователя: аватар, счётчики и подписка/дружба. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorProfileSheet(state: StoreState, username: String) {
    // Короткая мини-карточка без прокрутки: спокойно закрывается свайпом вниз.
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    var profile by remember(username) { mutableStateOf<Profile?>(null) }
    var loading by remember(username) { mutableStateOf(state.supabase.isConfigured) }

    LaunchedEffect(username) {
        // Локальный кэш показываем сразу, чтобы шторка не мигала.
        state.profileForName(username)?.let { profile = it }
        if (!state.supabase.isConfigured) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        try {
            val remote = state.supabase.fetchProfileByUsername(username)
            if (remote != null) {
                profile = remote
                state.loadSocial(remote.id)
            }
        } catch (e: Exception) {
            // Остаётся локальная заглушка, ошибку не показываем.
        } finally {
            loading = false
        }
    }

    val peer = profile
    val stats = if (peer != null && state.socialStatsId == peer.id) {
        state.socialStats
    } else {
        SocialStats()
    }
    val isMe = peer != null && (
        peer.id == state.userId ||
            peer.username.equals(state.profile?.username, ignoreCase = true)
        )

    ModalBottomSheet(
        onDismissRequest = { state.authorTarget = null },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { PixelSheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 22.dp, end = 22.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            UserAvatar(
                avatarUrl = peer?.avatarUrl ?: "",
                name = peer?.displayName ?: username,
                size = 76.dp,
                shape = peer?.shape ?: AvatarShapeKind.COOKIE,
                spin = peer?.rotateAvatarShape == true,
                avatarFrame = peer?.avatarFrame ?: "",
                avatarAccessory = peer?.avatarAccessory ?: ""
            )
            Spacer(Modifier.height(10.dp))
            // Все бейджи профиля — над ником, как и в полноэкранных профилях.
            val allBadges = peer?.let { p ->
                BadgeKind.values().filter { p.badges.contains(it) }
            } ?: emptyList()
            if (allBadges.isNotEmpty()) {
                BadgesRow(
                    badges = allBadges,
                    size = 21.dp,
                    max = Int.MAX_VALUE,
                    onBadgeClick = { state.openBadge(it) }
                )
                Spacer(Modifier.height(8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = peer?.displayName ?: username,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isOwnerName(peer?.username ?: username)) {
                    Spacer(Modifier.width(5.dp))
                    VerifiedBadge(size = 19.dp, onClick = { state.showOwnerBadge = true })
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = peer?.bio?.takeIf { it.isNotBlank() } ?: "Без описания",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (loading && peer == null) {
                Spacer(Modifier.height(10.dp))
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SocialCounter("Друзья", stats.friends, Modifier.weight(1f))
                SocialCounter("Подписчики", stats.followers, Modifier.weight(1f))
                SocialCounter("Подписки", stats.following, Modifier.weight(1f))
            }

            if (!isMe && peer != null) {
                Spacer(Modifier.height(16.dp))
                if (state.socialBusy) {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = CircleShape
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                } else if (stats.mutual) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { state.openChatByName(peer.username) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Написать", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { state.toggleFollow(peer) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Text("В друзьях", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                } else if (stats.iFollow) {
                    OutlinedButton(
                        onClick = { state.toggleFollow(peer) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = CircleShape
                    ) {
                        Text("Вы подписаны", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Button(
                        onClick = { state.toggleFollow(peer) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = CircleShape
                    ) {
                        Text("Подписаться", fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { state.openFullProfile(peer) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape
                ) {
                    Text("Перейти в профиль", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SocialCounter(label: String, count: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Фирменная короткая пилюля-ручка нижних шторок в стиле Google Pixel. */
@Composable
private fun PixelSheetHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(32.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
        )
    }
}

/** Человекочитаемое название типа публикации для чипов выбора раздела. */
private fun kindTitle(kind: StoreKind): String = when (kind) {
    StoreKind.WIDGET -> "Виджет .kwgt"
    StoreKind.ICON_PACK -> "Иконки"
    StoreKind.WALLPAPER -> "Обои"
    else -> kind.label
}
