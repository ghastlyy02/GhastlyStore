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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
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
    var cookie by remember(profile?.id, profile?.cookieShape) {
        mutableStateOf(profile?.cookieShape ?: false)
    }

    val pickAvatar = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) state.uploadAvatar(uri)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CardShape),
                shape = CardShape,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        CookieAvatar(
                            imageUrl = profile?.avatarUrl ?: "",
                            name = username.ifBlank { "?" },
                            size = 132.dp,
                            cookie = cookie,
                            spin = cookie,
                            modifier = Modifier
                                .graphicsLayer { scaleX = 1f; scaleY = 1f }
                                .springClick {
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

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = profile?.displayName ?: "Без имени",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!profile?.bio.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = profile?.bio ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        StatPill(label = "репостов", value = state.myReposts.size.toString())
                        Spacer(Modifier.width(10.dp))
                        StatPill(
                            label = "аватарка",
                            value = if (!profile?.avatarUrl.isNullOrBlank()) "512×512" else "нет"
                        )
                    }
                }
            }
        }

        item {
            SectionTitle("Настройки профиля")
        }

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SmallShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Форма печеньки",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Волнистая рамка в стиле Material You, плавно вращается",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(checked = cookie, onCheckedChange = { cookie = it })
            }
        }

        item {
            Button(
                onClick = { state.saveProfile(username, bio, cookie) },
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
            SectionTitle("Репосты") {
                Text(
                    text = state.myReposts.size.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (state.myReposts.isEmpty()) {
            item {
                Text(
                    text = "Пока нет репостов. Откройте отзывы под приложением и нажмите «Репостнуть».",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(state.myReposts, key = { it.repostId }) { repost ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SmallShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LabelChip(
                            text = repost.appName.take(18).uppercase(),
                            container = MaterialTheme.colorScheme.primaryContainer,
                            content = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = repost.review.date,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Stars(rating = repost.review.stars.toFloat(), starSize = 14.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = repost.review.text,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "— ${repost.review.author}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "ID устройства: ${state.deviceId}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (state.supabase.isConfigured) {
                    "Профиль синхронизируется с Supabase по этому ID."
                } else {
                    "Supabase не настроен — профиль хранится на телефоне."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Карточка отзыва: аватарка-печенька автора, звёзды, текст и кнопка репоста. */
@Composable
fun ReviewTile(
    review: Review,
    avatarUrl: String?,
    onAuthorClick: (() -> Unit)?,
    onRepost: (() -> Unit)?,
    reposted: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SmallShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CookieAvatar(
                imageUrl = avatarUrl ?: "",
                name = review.author,
                size = 34.dp,
                cookie = true,
                spin = false
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = review.author,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (onAuthorClick != null) {
                        Modifier.springClick(onAuthorClick)
                    } else {
                        Modifier
                    }
                )
                Stars(rating = review.stars.toFloat(), starSize = 12.dp)
            }
            Text(
                text = review.date,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(text = review.text, style = MaterialTheme.typography.bodySmall)
        if (onRepost != null) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onRepost, shape = RoundedCornerShape(50)) {
                    Icon(
                        imageVector = if (reposted) Icons.Rounded.Check else Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (reposted) "В профиле" else "Репостнуть",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
