package com.ghastlystore.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AppCategory.MODS) }
    var version by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var iconUrl by remember { mutableStateOf("") }
    var apkUrl by remember { mutableStateOf("") }
    var discordUrl by remember { mutableStateOf("") }
    var apkUri by remember { mutableStateOf<Uri?>(null) }
    var apkFileName by remember { mutableStateOf("") }

    val pickApk = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            apkUri = uri
            apkFileName = MediaTools.displayName(context, uri) ?: "app.apk"
        }
    }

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
                    text = "Новое приложение",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                DevBadge()
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Публикация в таблицу apps и bucket apks",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            FormField(value = name, onValueChange = { name = it }, label = "Название")
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppCategory.values().forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        enabled = !state.publishing,
                        label = { Text(item.label) }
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
            Spacer(Modifier.height(8.dp))
            FormField(
                value = discordUrl,
                onValueChange = { discordUrl = it },
                label = "Discord авторов (https://…)",
                keyboardType = KeyboardType.Uri
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    state.publishApp(
                        PublishRequest(
                            name = name.trim(),
                            category = category,
                            version = version.ifBlank { "1.0.0" }.trim(),
                            description = description.ifBlank { "Описание пока не добавлено" }.trim(),
                            iconUrl = iconUrl.trim(),
                            apkUrl = apkUrl.trim(),
                            discordUrl = discordUrl.trim(),
                            apkUri = apkUri,
                            apkFileName = apkFileName.ifBlank { "app.apk" }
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
                Spacer(Modifier.weight(1f))
                DevBadge()
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Публикация в таблицу news · фото сжимается, видео грузится как есть",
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewsSheet(state: StoreState) {
    val app = state.reviewsTarget ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var stars by remember(app.id) { mutableIntStateOf(5) }
    var text by remember(app.id) { mutableStateOf("") }
    var loading by remember(app.id) { mutableStateOf(state.supabase.isConfigured) }
    var loadError by remember(app.id) { mutableStateOf<String?>(null) }
    var submitting by remember(app.id) { mutableStateOf(false) }

    LaunchedEffect(app.id) {
        if (!state.supabase.isConfigured) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        loadError = null
        try {
            val remote = state.supabase.fetchReviews(app.id)
            app.reviews.clear()
            app.reviews.addAll(remote)
        } catch (e: Exception) {
            loadError = e.message ?: "Не удалось загрузить отзывы"
        } finally {
            loading = false
        }
    }

    val submit: () -> Unit = {
        if (text.isNotBlank() && !submitting) {
            val author = state.profile?.username?.takeIf { it.isNotBlank() } ?: "Гость"
            val reviewText = text.trim()
            val reviewStars = stars
            if (!state.supabase.isConfigured) {
                app.reviews.add(
                    0,
                    Review(
                        id = "local-${System.currentTimeMillis()}",
                        appId = app.id,
                        author = author,
                        stars = reviewStars,
                        text = reviewText,
                        date = todayLabel()
                    )
                )
                text = ""
                stars = 5
            } else {
                submitting = true
                scope.launch {
                    try {
                        val created = state.supabase.postReview(app.id, author, reviewStars, reviewText)
                        app.reviews.add(0, created)
                        text = ""
                        stars = 5
                        loadError = null
                        state.toast("Спасибо за отзыв!")
                    } catch (e: Exception) {
                        loadError = e.message ?: "Не удалось отправить отзыв"
                    } finally {
                        submitting = false
                    }
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { state.reviewsTarget = null },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (app.reviews.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${formatRating(app.averageRating)} · ${app.reviews.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider()

            when {
                loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                }
                app.reviews.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = loadError ?: "Пока нет отзывов. Будьте первым!",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (loadError != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(app.reviews, key = { it.id }) { review ->
                            ReviewTile(
                                review = review,
                                avatarUrl = state.authorProfile(review.author)?.avatarUrl,
                                onAuthorClick = { state.authorTarget = review.author },
                                onRepost = { state.toggleRepost(review) },
                                reposted = state.repostIds.contains(review.id)
                            )
                        }
                    }
                }
            }

            HorizontalDivider()
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Оставить отзыв",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Stars(rating = stars.toFloat(), starSize = 28.dp, onSelect = { stars = it })
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Ваш отзыв") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
                shape = SmallShape
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = submit,
                enabled = text.isNotBlank() && !submitting,
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Отправка…", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Отправить", fontWeight = FontWeight.SemiBold)
                }
            }
            if (state.profile?.username.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Подсказка: заполните никнейм в профиле, чтобы отзыв подписался вашим именем.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorProfileSheet(state: StoreState, username: String) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var profile by remember(username) { mutableStateOf<Profile?>(null) }
    var reposts by remember(username) { mutableStateOf<List<RepostItem>>(emptyList()) }
    var loading by remember(username) { mutableStateOf(state.supabase.isConfigured) }

    LaunchedEffect(username) {
        if (!state.supabase.isConfigured) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        try {
            val remote = state.supabase.fetchProfileByUsername(username)
            profile = remote
            if (remote != null) {
                reposts = state.supabase.fetchReposts(remote.id)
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CookieAvatar(
                    imageUrl = profile?.avatarUrl ?: "",
                    name = username,
                    size = 84.dp,
                    cookie = profile?.cookieShape ?: true,
                    spin = profile?.cookieShape ?: true
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = profile?.displayName ?: username,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = profile?.bio?.takeIf { it.isNotBlank() } ?: "Без описания",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Репосты · ${reposts.size}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                }
            }

            Spacer(Modifier.height(10.dp))
            if (!loading && reposts.isEmpty()) {
                Text(
                    text = "Пользователь пока ничего не репостил.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            reposts.take(20).forEach { repost ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(SmallShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                        .padding(12.dp)
                ) {
                    LabelChip(
                        text = repost.appName.take(20).uppercase(),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(6.dp))
                    Stars(rating = repost.review.stars.toFloat(), starSize = 13.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(text = repost.review.text, style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
