package com.vidtube.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.vidtube.app.R
import com.vidtube.app.data.model.VideoItem
import com.vidtube.app.ui.components.CompactVideoRow
import com.vidtube.app.ui.theme.YouTubeRed
import com.vidtube.app.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    viewModel: MainViewModel,
    isInPictureInPicture: Boolean,
    onEnterPip: () -> Unit
) {
    val controller = viewModel.playerController
    val currentVideo by controller.currentVideo.collectAsStateWithLifecycle()
    val queue by controller.queue.collectAsStateWithLifecycle()
    val isPlaying by controller.isPlaying.collectAsStateWithLifecycle()
    val positionMs by controller.positionMs.collectAsStateWithLifecycle()
    val durationMs by controller.durationMs.collectAsStateWithLifecycle()
    val playbackSpeed by controller.playbackSpeed.collectAsStateWithLifecycle()
    val isLooping by controller.isLooping.collectAsStateWithLifecycle()
    val metaMap by viewModel.metaMap.collectAsStateWithLifecycle()
    val autoplayNext by viewModel.userPreferences.autoplayNext.collectAsStateWithLifecycle()

    val video = currentVideo ?: return
    val meta = metaMap[video.id]
    val context = LocalContext.current
    val activity = context as? Activity

    var isFullscreen by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var seekFeedback by remember { mutableStateOf<String?>(null) }
    var gestureFeedback by remember { mutableStateOf<String?>(null) }

    var isDraggingSeek by remember { mutableStateOf(false) }
    var sliderPos by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(positionMs, isDraggingSeek) {
        if (!isDraggingSeek) {
            sliderPos = positionMs.toFloat()
        }
    }

    LaunchedEffect(showControls, isPlaying, isLocked) {
        if (showControls && isPlaying && !isLocked) {
            delay(3500L)
            showControls = false
        }
    }

    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            delay(800L)
            seekFeedback = null
        }
    }

    LaunchedEffect(gestureFeedback) {
        if (gestureFeedback != null) {
            delay(900L)
            gestureFeedback = null
        }
    }

    LaunchedEffect(isFullscreen) {
        activity?.let { act ->
            val insetsController = WindowCompat.getInsetsController(act.window, act.window.decorView)
            if (isFullscreen) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
                insetsController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(act.window, act.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            controller.minimizePlayer()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!isFullscreen && !isInPictureInPicture) Modifier.statusBarsPadding() else Modifier)
        ) {
            // Video Player Surface Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isFullscreen || isInPictureInPicture) Modifier.fillMaxSize()
                        else Modifier.aspectRatio(16f / 9f)
                    )
                    .background(Color.Black)
                    .pointerInput(isLocked) {
                        detectTapGestures(
                            onTap = { showControls = !showControls },
                            onDoubleTap = { offset ->
                                if (isLocked) return@detectTapGestures
                                if (offset.x < size.width / 2f) {
                                    controller.seekBy(-10_000L)
                                    seekFeedback = "-10s"
                                } else {
                                    controller.seekBy(10_000L)
                                    seekFeedback = "+10s"
                                }
                            }
                        )
                    }
                    .pointerInput(isLocked) {
                        if (isLocked) return@pointerInput
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val deltaY = -dragAmount.y / size.height.toFloat().coerceAtLeast(1f)
                            if (change.position.x < size.width / 2f) {
                                // Brightness
                                activity?.window?.let { win ->
                                    val lp = win.attributes
                                    val currentB = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                                    val nextB = (currentB + deltaY).coerceIn(0.05f, 1.0f)
                                    lp.screenBrightness = nextB
                                    win.attributes = lp
                                    gestureFeedback = "Brightness ${(nextB * 100).toInt()}%"
                                }
                            } else {
                                // Volume
                                val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                                val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                val curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                                if (deltaY > 0.04f) {
                                    val next = (curVol + 1).coerceAtMost(maxVol)
                                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                                    gestureFeedback = "Volume ${(next * 100 / maxVol.coerceAtLeast(1))}%"
                                } else if (deltaY < -0.04f) {
                                    val next = (curVol - 1).coerceAtLeast(0)
                                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                                    gestureFeedback = "Volume ${(next * 100 / maxVol.coerceAtLeast(1))}%"
                                }
                            }
                        }
                    }
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { pv ->
                        pv.player = controller.exoPlayer
                        pv.resizeMode = resizeMode
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Double-tap / Gesture indicator
                val badge = seekFeedback ?: gestureFeedback
                if (badge != null && !isInPictureInPicture) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = badge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                // Controls Overlay
                if (showControls && !isInPictureInPicture) {
                    if (isLocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.25f))
                                .padding(12.dp)
                        ) {
                            AssistChip(
                                onClick = { isLocked = false },
                                label = { Text(stringResource(R.string.unlock_screen), color = Color.White) },
                                leadingIcon = {
                                    Icon(Icons.Default.LockOpen, contentDescription = null, tint = Color.White)
                                },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            // Top bar controls
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = {
                                        if (isFullscreen) isFullscreen = false else controller.minimizePlayer()
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = Color.White
                                        )
                                    }
                                    if (isFullscreen) {
                                        Text(
                                            text = video.title,
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.width(220.dp)
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box {
                                        IconButton(onClick = { showSpeedMenu = true }) {
                                            Icon(Icons.Default.Speed, contentDescription = stringResource(R.string.speed), tint = Color.White)
                                        }
                                        DropdownMenu(
                                            expanded = showSpeedMenu,
                                            onDismissRequest = { showSpeedMenu = false }
                                        ) {
                                            listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            "${spd}x",
                                                            fontWeight = if (playbackSpeed == spd) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                    },
                                                    onClick = {
                                                        controller.setPlaybackSpeed(spd)
                                                        showSpeedMenu = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    IconButton(onClick = {
                                        resizeMode = when (resizeMode) {
                                            AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        }
                                    }) {
                                        Icon(Icons.Default.AspectRatio, contentDescription = null, tint = Color.White)
                                    }
                                    IconButton(onClick = { isLocked = true }) {
                                        Icon(Icons.Default.Lock, contentDescription = stringResource(R.string.lock_screen), tint = Color.White)
                                    }
                                }
                            }

                            // Center transport buttons
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(28.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { controller.playPrevious() },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                ) {
                                    Icon(Icons.Default.SkipPrevious, contentDescription = null, tint = Color.White)
                                }
                                IconButton(
                                    onClick = { controller.togglePlayPause() },
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.6f))
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { controller.playNext() },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                ) {
                                    Icon(Icons.Default.SkipNext, contentDescription = null, tint = Color.White)
                                }
                            }

                            // Bottom seek bar + fullscreen
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${VideoItem.formatDuration(sliderPos.toLong())} / ${VideoItem.formatDuration(durationMs)}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    IconButton(onClick = { isFullscreen = !isFullscreen }) {
                                        Icon(
                                            imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                            contentDescription = null,
                                            tint = Color.White
                                        )
                                    }
                                }
                                Slider(
                                    value = sliderPos.coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
                                    onValueChange = {
                                        isDraggingSeek = true
                                        sliderPos = it
                                    },
                                    onValueChangeFinished = {
                                        controller.seekTo(sliderPos.toLong())
                                        isDraggingSeek = false
                                    },
                                    valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = YouTubeRed,
                                        activeTrackColor = YouTubeRed,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(26.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Portrait details + action chips + Up Next feed
            if (!isFullscreen && !isInPictureInPicture) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val details = buildList {
                                add(video.folderName)
                                if (video.resolution.isNotBlank()) add(video.resolution)
                                add(video.formattedSize)
                                if (video.formattedDate.isNotBlank()) add(video.formattedDate)
                            }.joinToString(" • ")
                            Text(
                                text = details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // YouTube-style Action Chips Row
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                val liked = meta?.isFavorite == true
                                AssistChip(
                                    onClick = { viewModel.toggleFavorite(video.id) },
                                    label = { Text(if (liked) stringResource(R.string.liked) else stringResource(R.string.like)) },
                                    leadingIcon = {
                                        Icon(
                                            if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = null,
                                            tint = if (liked) YouTubeRed else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                )
                            }
                            item {
                                val saved = meta?.isWatchLater == true
                                AssistChip(
                                    onClick = { viewModel.toggleWatchLater(video.id) },
                                    label = { Text(if (saved) stringResource(R.string.saved_watch_later) else stringResource(R.string.watch_later)) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.WatchLater,
                                            contentDescription = null,
                                            tint = if (saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                )
                            }
                            item {
                                AssistChip(
                                    onClick = { controller.toggleLoop() },
                                    label = { Text(stringResource(R.string.loop)) },
                                    leadingIcon = {
                                        Icon(
                                            if (isLooping) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                            contentDescription = null,
                                            tint = if (isLooping) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                )
                            }
                            item {
                                AssistChip(
                                    onClick = onEnterPip,
                                    label = { Text(stringResource(R.string.pip_mode)) },
                                    leadingIcon = {
                                        Icon(Icons.Default.PictureInPictureAlt, contentDescription = null)
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                )
                            }
                            item {
                                AssistChip(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "video/*"
                                            putExtra(Intent.EXTRA_STREAM, video.uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, video.title))
                                    },
                                    label = { Text(stringResource(R.string.share)) },
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.up_next),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.autoplay),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = autoplayNext,
                                    onCheckedChange = { viewModel.setAutoplayNext(it) }
                                )
                            }
                        }
                    }

                    items(items = queue, key = { "q_${it.id}" }) { item ->
                        CompactVideoRow(
                            video = item,
                            meta = metaMap[item.id],
                            isCurrent = item.id == video.id,
                            onClick = { controller.playVideo(item, queue) }
                        )
                    }
                }
            }
        }
    }
}
