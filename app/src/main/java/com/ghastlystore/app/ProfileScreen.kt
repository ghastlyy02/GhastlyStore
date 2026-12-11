package com.ghastlystore.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun ProfileScreen(state: StoreState, contentPadding: PaddingValues) {
    val profile = state.profile
    var username by remember(profile?.id, profile?.username) {
        mutableStateOf(profile?.username ?: "")
    }
    var bio by remember(profile?.id, profile?.bio) {
        mutableStateOf(profile?.bio ?: "")
    }
    var shape by remember(profile?.id, profile?.shape) {
        mutableStateOf(profile?.shape ?: AvatarShapeKind.COOKIE)
    }

    val pickAvatar = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) state.uploadAvatar(uri)
    }

    LaunchedEffect(state.profileTab) {
        if (state.supabase.isConfigured) state.loadMyProfile()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    CookieAvatar(
                        imageUrl = profile?.avatarUrl ?: "",
                        name = username.ifBlank { "?" },
                        size = 128.dp,
                        shape = shape,
                        spin = true,
                        modifier = Modifier.springClick {
                            if (!state.avatarUploading) pickAvatar.launch("image/*")
                        }
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(38.dp)
                            .springClick {
                                if (!state.avatarUploading) pickAvatar.launch("image/*")
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Выбрать аватарку",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (state.avatarUploading) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            progress = { state.avatarProgress / 100f },
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Сжимаем и загружаем ${state.avatarProgress}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile?.displayName ?: "Без имени",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (profile?.isOwner == true) {
                        Spacer(Modifier.width(4.dp))
                        VerifiedBadge(
                            size = 20.dp,
                            onClick = { state.showOwnerBadge = true }
                        )
                    }
                }
                if (!profile?.bio.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = profile?.bio ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(16.dp)
            ) {
                Text(
                    text = "Форма аватарки",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Вращается только фигурная маска — фото остаётся ровным",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AvatarShapeKind.values().forEach { kind ->
                        val selected = kind == shape
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(SmallShape)
                                .springClick { shape = kind }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ShapePreview(
                                kind = kind,
                                selected = selected,
                                size = 38.dp
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = kind.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        item { SectionTitle("Настройки профиля") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FormField(
                    value = username,
                    onValueChange = { if (it.length <= 24) username = it },
                    label = "Никнейм"
                )
                FormField(
                    value = bio,
                    onValueChange = { if (it.length <= 160) bio = it },
                    label = "Описание (до 160 символов)",
                    singleLine = false,
                    minLines = 3
                )
            }
        }

        item {
            Button(
                onClick = { state.saveProfile(username, bio, shape) },
                enabled = username.isNotBlank() && !state.profileSaving,
                modifier = Modifier.fillMaxWidth(),
                shape = SmallShape,
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                if (state.profileSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Сохраняем…", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Сохранить профиль", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item {
            ProfileTabs(
                current = state.profileTab,
                onSelect = { state.profileTab = it }
            )
        }

        when (state.profileTab) {
            ProfileTab.POSTS -> {
                item {
                    Button(
                        onClick = { state.openPostComposer() },
                        enabled = !state.postSaving,
                        modifier = Modifier.fillMaxWidth(),
                        shape = SmallShape,
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Добавить пост", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (state.myPosts.isEmpty()) {
                    item {
                        EmptyHint(
                            icon = Icons.Rounded.Article,
                            title = "Постов пока нет",
                            subtitle = "Нажмите «Добавить пост», чтобы поделиться текстом, фото или видео"
                        )
                    }
                } else {
                    items(state.myPosts, key = { it.id }) { post ->
                        PostCard(
                            state = state,
                            post = post,
                            showAuthor = false
                        )
                    }
                }
            }

            ProfileTab.REPOSTS -> {
                if (state.myReposts.isEmpty()) {
                    item {
                        EmptyHint(
                            icon = Icons.Rounded.Repeat,
                            title = "Репостов нет",
                            subtitle = "Репостните пост или отзыв — он появится здесь с вашей подписью"
                        )
                    }
                } else {
                    items(state.myReposts, key = { it.repostId }) { repost ->
                        RepostTile(
                            state = state,
                            repost = repost,
                            reposterName = profile?.displayName ?: "Вы",
                            reposterAvatar = profile?.avatarUrl ?: "",
                            reposterShape = profile?.shape ?: AvatarShapeKind.COOKIE,
                            onClick = {
                                state.repostTarget = RepostTarget(
                                    kind = repost.kind,
                                    targetId = repost.targetId,
                                    note = repost.note,
                                    review = repost.review,
                                    post = repost.post,
                                    appName = repost.appName
                                )
                            }
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "ID устройства: ${state.deviceId}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (state.supabase.isConfigured) {
                    "Профиль, посты и репосты синхронизируются с Supabase."
                } else {
                    "Supabase не настроен — данные хранятся на телефоне."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProfileTabs(current: ProfileTab, onSelect: (ProfileTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PillShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ProfileTab.values().forEach { tab ->
            val selected = tab == current
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(PillShape)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            Color.Transparent
                        }
                    )
                    .springClick { onSelect(tab) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}
