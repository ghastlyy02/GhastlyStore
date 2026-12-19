package com.ghastlystore.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

/**
 * Встроенный видеоплеер для постов и новостей.
 *
 * VideoView/PlayerView живёт прямо в Compose-карточке: видео не уходит
 * во внешний браузер. Внизу — стандартные Play/Pause, перемотка и звук,
 * справа сверху — кнопка полноэкранного режима в диалоге.
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun InlineVideoPlayer(
    url: String,
    modifier: Modifier = Modifier,
    autoPlay: Boolean = false
) {
    if (url.isBlank()) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Видео недоступно",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val context = LocalContext.current
    // Настройки «Медиа и видео»: автозапуск, звук и экономия трафика.
    val dataSaver = LocalPrefs.videoDataSaver(context)
    val autoplay = !dataSaver && (autoPlay || LocalPrefs.videoAutoplay(context))
    val soundEnabled = LocalPrefs.videoSound(context)
    var fullscreen by remember(url) { mutableStateOf(false) }
    val player = remember(context, url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            prepare()
            playWhenReady = autoplay
            volume = if (soundEnabled) 1f else 0f
        }
    }

    LaunchedEffect(player, autoplay) {
        player.playWhenReady = autoplay
    }
    LaunchedEffect(player, soundEnabled) {
        player.volume = if (soundEnabled) 1f else 0f
    }

    DisposableEffect(player) {
        onDispose {
            player.pause()
            player.release()
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black)
    ) {
        if (!fullscreen) {
            PlayerSurface(
                player = player,
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = {
                    fullscreen = true
                    if (!player.isPlaying) player.play()
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = "На весь экран",
                    tint = Color.White
                )
            }
        }
    }

    if (fullscreen) {
        Dialog(
            onDismissRequest = {
                fullscreen = false
                player.pause()
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                PlayerSurface(
                    player = player,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = {
                        fullscreen = false
                        player.pause()
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть полноэкранное видео",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun PlayerSurface(
    player: ExoPlayer,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            PlayerView(context).apply {
                this.player = player
                useController = true
                controllerAutoShow = true
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setBackgroundColor(android.graphics.Color.BLACK)
            }
        },
        update = { view ->
            view.player = player
        }
    )
}
