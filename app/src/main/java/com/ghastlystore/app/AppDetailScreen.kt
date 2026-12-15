package com.ghastlystore.app

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import java.util.Locale

/** Карточка приложения 1-в-1 как в Google Play. */
@Composable
fun AppDetailScreen(state: StoreState, app: StoreApp) {
    var descriptionExpanded by remember(app.id) { mutableStateOf(false) }
    var selectedStars by remember(app.id) { mutableIntStateOf(0) }
    var reviewText by remember(app.id) { mutableStateOf("") }
    var previewUrl by remember { mutableStateOf<String?>(null) }
    var rejectDialog by remember(app.id) { mutableStateOf(false) }
    var rejectReason by remember(app.id) { mutableStateOf("") }

    val isDownloading = state.downloadingId == app.id
    val ownApp = state.isAppOwner(app)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { state.closeDetail() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (state.canEditApp(app)) {
                        IconButton(onClick = { state.openEditApp(app) }) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Редактировать приложение"
                            )
                        }
                    }
                    if (app.fromCreator) {
                        LabelChip("Официально")
                    }
                }
            }

            // ---------- Шапка ----------
            item {
              ShatterPiece(seed = 11) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StoreAppIcon(app = app, size = 84.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = app.name,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (app.fromCreator) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "Официально",
                                    tint = Color(0xFF1E9E55),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = app.displayDeveloper,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .springClick {
                                        if (app.displayDeveloper.isNotBlank()) {
                                            state.authorTarget = app.displayDeveloper
                                        }
                                    }
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (app.official) "Скоро выйдет" else app.kind.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        LikeButton(
                            liked = app.liked,
                            count = app.likes,
                            onClick = { state.toggleLike(app) },
                            compact = true
                        )
                    }
                }
              }
            }

            // ---------- Модерация ----------
            if (app.pending || app.rejected) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = if (app.pending) Color(0xFFFFF3D6) else Color(0xFFFFE4E1),
                        contentColor = Color(0xFF3A2A00)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                text = if (app.pending) "Ждёт проверки модерации"
                                else "Публикация отклонена",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (app.pending) {
                                    "Приложение появится в каталоге после одобрения модератором."
                                } else {
                                    "Исправьте замечания и сохраните изменения — мы отправим его на повторную проверку."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            if (state.canModerate && app.pending) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Панель модерации",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { state.approveApp(app) },
                            enabled = state.moderationBusyId == null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = CircleShape
                        ) {
                            Text("Одобрить и опубликовать", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { rejectDialog = true },
                            enabled = state.moderationBusyId == null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("Отклонить", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (state.canModerate && app.apkUrl.isNotBlank()) {
                item {
                    OutlinedButton(
                        onClick = { state.downloadApkToFiles(app) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .height(50.dp),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Скачать APK в файлы", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // ---------- Статистика ----------
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatColumn(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = app.ratingLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = StarAmber,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = if (app.reviews.isEmpty()) "нет оценок" else "${app.reviews.size} отзывов",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatDivider()
                    StatColumn(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = app.ageRating.removeSuffix("+"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "возраст",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatDivider()
                    StatColumn(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.displaySize,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = app.displayDownloads,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // ---------- Что нового ----------
            if (app.whatsNew.isNotBlank()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        WhatsNewBlock(text = app.whatsNew)
                    }
                }
            }

            // ---------- Кнопка ----------
            item {
              ShatterPiece(seed = 12) {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    if (app.inDevelopment) {
                        Button(
                            onClick = { state.toast("Приложение ещё в разработке") },
                            enabled = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text(
                                text = "В разработке (скачивание пока недоступно)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                if (isDownloading) {
                                    state.toast("Загрузка ${state.downloadProgress}%")
                                } else {
                                    state.requestDownload(app)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isDownloading) {
                                    "Загрузка ${state.downloadProgress}%"
                                } else {
                                    "Установить"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
              }
            }

            // ---------- Скриншоты ----------
            if (app.screenshots.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(app.screenshots) { _, url ->
                            Box(
                                modifier = Modifier
                                    .width(210.dp)
                                    .aspectRatio(9f / 16f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .springClick { previewUrl = url }
                            ) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = "Скриншот",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }

            // ---------- Описание ----------
            item {
              ShatterPiece(seed = 13) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .springClick { descriptionExpanded = !descriptionExpanded },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Описание",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.weight(1f))
                        Icon(
                            imageVector = if (descriptionExpanded) {
                                Icons.Rounded.ExpandMore
                            } else {
                                Icons.Rounded.ChevronRight
                            },
                            contentDescription = "Развернуть описание",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = app.description.ifBlank { "Описание пока не добавлено." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (descriptionExpanded) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (app.description.length > 180) {
                        TextButton(
                            onClick = { descriptionExpanded = !descriptionExpanded },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
                        ) {
                            Text(if (descriptionExpanded) "Свернуть" else "Читать далее")
                        }
                    }
                    if (app.tags.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(app.tags) { tag ->
                                AssistChip(
                                    onClick = {},
                                    label = { Text(tag) },
                                    shape = RoundedCornerShape(50)
                                )
                            }
                        }
                    }
                }
              }
            }

            // ---------- Оцените приложение ----------
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Оцените приложение",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (ownApp) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Text(
                                text = "Вы не можете оценивать собственное приложение",
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (index in 1..5) {
                            RatingStar(
                                index = index,
                                selected = selectedStars >= index,
                                onClick = { selectedStars = index }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when (selectedStars) {
                            0 -> "Нажмите на звезду, чтобы поставить оценку"
                            1 -> "Ужасно"
                            2 -> "Плохо"
                            3 -> "Нормально"
                            4 -> "Хорошо"
                            else -> "Отлично"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (selectedStars > 0) {
                        Spacer(Modifier.height(12.dp))
                        FormField(
                            value = reviewText,
                            onValueChange = { reviewText = it },
                            label = "Ваш отзыв",
                            singleLine = false,
                            minLines = 3
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                state.submitReview(app, selectedStars, reviewText)
                                reviewText = ""
                                selectedStars = 0
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = CircleShape
                        ) {
                            Text("Опубликовать отзыв", fontWeight = FontWeight.Bold)
                        }
                    }
                    }

                    Spacer(Modifier.height(16.dp))
                    if (app.reviews.isEmpty()) {
                        Text(
                            text = "Отзывов пока нет — будьте первым.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        app.reviews.take(20).forEach { review ->
                            ReviewRow(state = state, review = review, app = app)
                        }
                    }
                }
            }

            // ---------- Комментарии ----------
            item {
                CommentSection(
                    state = state,
                    targetType = "app",
                    targetId = app.id,
                    ownerId = state.appOwnerId(app),
                    targetTitle = app.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        if (rejectDialog) {
            AlertDialog(
                onDismissRequest = { rejectDialog = false },
                title = { Text("Причина отклонения") },
                text = {
                    Column {
                        Text(
                            text = "Автор получит уведомление с этой причиной.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        FormField(
                            value = rejectReason,
                            onValueChange = { rejectReason = it },
                            label = "Причина",
                            singleLine = false,
                            minLines = 3
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            state.rejectApp(app, rejectReason)
                            rejectDialog = false
                            rejectReason = ""
                        },
                        enabled = rejectReason.isNotBlank()
                    ) {
                        Text("Отклонить")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { rejectDialog = false }) {
                        Text("Отмена")
                    }
                }
            )
        }

        previewUrl?.let { url ->
            Dialog(
                onDismissRequest = { previewUrl = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .springClick { previewUrl = null },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = url,
                        contentDescription = "Скриншот",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        content()
    }
}

@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(34.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    )
}

/** Звезда с пружинной анимацией при выборе. */
@Composable
private fun RatingStar(index: Int, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.16f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ratingStar$index"
    )
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(
            imageVector = if (selected) Icons.Rounded.Star else Icons.Outlined.StarOutline,
            contentDescription = "$index звёзд",
            tint = if (selected) StarAmber else MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )
    }
}

@Composable
private fun ReviewRow(state: StoreState, review: Review, app: StoreApp) {
    val author = state.profileForName(review.author)
    val mineReview = review.author.equals(state.profile?.username, ignoreCase = true)
    val canDelete = state.canModerate || mineReview
    var menuOpen by remember { mutableStateOf(false) }
    var warnOpen by remember { mutableStateOf(false) }
    var warnText by remember { mutableStateOf("") }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        UserAvatar(
            avatarUrl = author?.avatarUrl ?: "",
            name = review.author,
            size = 36.dp,
            shape = author?.shape ?: AvatarShapeKind.COOKIE,
            spin = author?.rotateAvatarShape == true,
            onClick = { state.openUserProfile(review.author) }
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = review.author,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .springClick { state.openUserProfile(review.author) }
                )
                if (isOwnerName(review.author)) {
                    Spacer(Modifier.width(5.dp))
                    VerifiedBadge(size = 13.dp, onClick = { state.showOwnerBadge = true })
                }
                val badges = author?.visibleBadges ?: emptyList()
                if (badges.isNotEmpty()) {
                    Spacer(Modifier.width(5.dp))
                    BadgesRow(
                        badges = badges,
                        size = 13.dp,
                        onBadgeClick = { state.openBadge(it) }
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = review.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (canDelete || (state.canModerate && !mineReview)) {
                    Box {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Действия с отзывом",
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            if (canDelete) {
                                DropdownMenuItem(
                                    text = { Text("Удалить отзыв") },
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
                                        state.deleteReview(app, review)
                                    }
                                )
                            }
                            if (state.canModerate && !mineReview) {
                                DropdownMenuItem(
                                    text = { Text("Предупредить автора") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        warnOpen = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Stars(rating = review.stars.toFloat(), starSize = 13.dp)
            if (review.text.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = review.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            LikeButton(
                liked = review.liked,
                count = review.likes,
                onClick = { state.toggleLikeReview(review) },
                compact = true
            )
            if (review.likedByAuthor) {
                Spacer(Modifier.height(4.dp))
                AuthorLikedBadge()
            }
        }
    }

    if (warnOpen) {
        AlertDialog(
            onDismissRequest = { warnOpen = false },
            title = { Text("Предупреждение автору") },
            text = {
                Column {
                    Text(
                        text = "Пользователь ${review.author} получит уведомление.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(10.dp))
                    FormField(
                        value = warnText,
                        onValueChange = { warnText = it },
                        label = "Текст предупреждения",
                        singleLine = false,
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.warnAuthor(author?.id ?: "", review.author, warnText)
                        warnOpen = false
                        warnText = ""
                    },
                    enabled = warnText.isNotBlank()
                ) {
                    Text("Отправить")
                }
            },
            dismissButton = {
                TextButton(onClick = { warnOpen = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}
