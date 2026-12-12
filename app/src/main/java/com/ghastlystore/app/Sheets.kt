package com.ghastlystore.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

/** Вход в Dev-режим: принимает любой текст, без фильтров и ограничений. */
@Composable
fun PinDialog(onDismiss: () -> Unit, onSuccess: () -> Unit) {
    var value by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        title = { Text("Секретный вход") },
        text = {
            Column {
                Text(
                    text = "Введите пароль разработчика, чтобы включить Dev-режим: публикацию приложений и новостей.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = {
                        value = it
                        error = false
                    },
                    label = { Text("Пароль") },
                    singleLine = true,
                    isError = error,
                    modifier = Modifier.fillMaxWidth(),
                    shape = SmallShape
                )
                if (error) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Неверный пароль",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (value.trim() == SECRET_PIN) {
                        onSuccess()
                    } else {
                        error = true
                    }
                }
            ) { Text("Войти") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishAppSheet(state: StoreState) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = state.context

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

    ModalBottomSheet(
        onDismissRequest = { if (!state.publishing) state.showPublishApp = false },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Новая публикация",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                DevBadge()
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Публикация появится в каталоге и в вашем профиле",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StoreKind.values().forEach { item ->
                    FilterChip(
                        selected = kind == item,
                        onClick = {
                            kind = item
                            category = if (item == StoreKind.GAME) gameCategories.first() else appCategories.first()
                        },
                        enabled = !state.publishing,
                        label = { Text(item.label) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (item == StoreKind.GAME) {
                                    Icons.Rounded.Extension
                                } else {
                                    Icons.Rounded.Add
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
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
                (if (kind == StoreKind.GAME) gameCategories else appCategories).forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        enabled = !state.publishing,
                        label = { Text(item) }
                    )
                }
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
            Spacer(Modifier.height(12.dp))
            FormField(
                value = apkUrl,
                onValueChange = { apkUrl = it },
                label = "Ссылка на APK (https://…)",
                isError = apkUrl.isBlank() && apkUri == null,
                keyboardType = KeyboardType.Uri
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { pickApk.launch("application/vnd.android.package-archive") },
                enabled = !state.publishing,
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (apkUri == null) "Выбрать APK с телефона" else "Выбран: $apkFileName",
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
                    items(screenshots.size) { index ->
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
                            apkFileName = apkFileName.ifBlank { "app.apk" },
                            sizeMb = sizeMb.replace(',', '.').toFloatOrNull() ?: 0f,
                            ageRating = ageRating,
                            screenshots = screenshots
                        )
                    )
                },
                enabled = name.isNotBlank() && (apkUrl.isNotBlank() || apkUri != null) && !state.publishing,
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
                            "Загрузка APK ${state.publishAppProgress}%"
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
fun PublishNewsSheet(state: StoreState) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                Spacer(Modifier.width(6.dp))
                VerifiedBadge(size = 17.dp)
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var note by remember(target.kind, target.targetId) { mutableStateOf(target.note) }

    ModalBottomSheet(
        onDismissRequest = { state.repostTarget = null },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                    Spacer(Modifier.width(4.dp))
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

/** Профиль другого человека: посты и репосты во вкладках-секциях. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorProfileSheet(state: StoreState, username: String) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var profile by remember(username) { mutableStateOf<Profile?>(null) }
    var posts by remember(username) { mutableStateOf<List<Post>>(emptyList()) }
    var reposts by remember(username) { mutableStateOf<List<RepostItem>>(emptyList()) }
    var appsByAuthor by remember(username) { mutableStateOf<List<StoreApp>>(emptyList()) }
    var loading by remember(username) { mutableStateOf(state.supabase.isConfigured) }

    LaunchedEffect(username) {
        state.refreshFriends()
        if (!state.supabase.isConfigured) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        try {
            val remote = state.supabase.fetchProfileByUsername(username)
            profile = remote
            if (remote != null) {
                posts = state.supabase.fetchPostsByUser(remote.id)
                reposts = state.supabase.fetchReposts(remote.id)
                appsByAuthor = state.supabase.fetchAppsByDeveloper(remote.id)
            }
        } catch (e: Exception) {
            // остаётся заглушка
        } finally {
            loading = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = { state.authorTarget = null },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(
                        avatarUrl = profile?.avatarUrl ?: "",
                        name = profile?.displayName ?: username,
                        size = 84.dp,
                        shape = profile?.shape ?: AvatarShapeKind.COOKIE,
                        spin = profile?.spinShape ?: true,
                        ghostFrame = profile?.ghostFrame == true &&
                            profile?.badges?.contains(BadgeKind.CREATOR) == true &&
                            isOwnerName(profile?.username ?: username)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = profile?.displayName ?: username,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isOwnerName(profile?.username ?: username)) {
                                Spacer(Modifier.width(4.dp))
                                VerifiedBadge(
                                    size = 18.dp,
                                    onClick = { state.showOwnerBadge = true }
                                )
                            }
                        }
                        val badges = profile?.visibleBadges ?: emptyList()
                        if (badges.isNotEmpty()) {
                            Spacer(Modifier.height(5.dp))
                            BadgesRow(
                                badges = badges,
                                size = 21.dp,
                                onBadgeClick = { state.openBadge(it) }
                            )
                        }
                        Text(
                            text = profile?.bio?.takeIf { it.isNotBlank() } ?: "Без описания",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val isMe = (profile?.id ?: "") == state.userId ||
                    (profile?.username ?: username).equals(state.profile?.username, ignoreCase = true)
                if (!isMe) {
                    Spacer(Modifier.height(12.dp))
                    val peerProfile = profile
                    val peerId = peerProfile?.id.orEmpty()
                    val friend = state.isFriend(peerId)
                    val busy = peerId.isNotBlank() && state.friendBusyId == peerId
                    val write = {
                        state.openChatByName(peerProfile?.username ?: username)
                    }
                    if (busy) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }
                    } else if (peerProfile != null && friend) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = write,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Chat,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Написать",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { state.removeFriend(peerProfile) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Удалить",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else if (peerProfile != null) {
                        Button(
                            onClick = { state.addFriend(peerProfile) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "Добавить в друзья",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Button(
                            onClick = write,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Chat,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Написать", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item {
                HorizontalDivider()
                Spacer(Modifier.height(4.dp))
                SectionTitle("Игры и приложения · ${appsByAuthor.size}")
            }

            if (!loading && appsByAuthor.isEmpty()) {
                item {
                    Text(
                        text = "Пользователь пока не публиковал приложения.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(appsByAuthor, key = { it.id }) { app ->
                    StoreRow(state = state, app = app)
                }
            }

            item {
                HorizontalDivider()
                Spacer(Modifier.height(4.dp))
                SectionTitle("Посты · ${posts.size}") {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    }
                }
            }

            if (!loading && posts.isEmpty()) {
                item {
                    Text(
                        text = "Пользователь пока не публиковал посты.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(posts, key = { it.id }) { post ->
                    PostCard(state = state, post = post, showAuthor = false)
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                SectionTitle("Репосты · ${reposts.size}")
            }

            if (!loading && reposts.isEmpty()) {
                item {
                    Text(
                        text = "Пользователь пока ничего не репостил.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(reposts, key = { it.repostId }) { repost ->
                    RepostTile(
                        state = state,
                        repost = repost,
                        reposterName = profile?.displayName ?: username,
                        reposterAvatar = profile?.avatarUrl ?: "",
                        reposterShape = profile?.shape ?: AvatarShapeKind.COOKIE
                    )
                }
            }
        }
    }
}
