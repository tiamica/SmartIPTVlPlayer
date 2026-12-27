package com.example.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.local.EpgProgramEntity
import com.example.data.local.PlayerPreferences
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianCard
import com.example.ui.tv.LocalIsTvDevice
import com.example.ui.viewmodel.AspectResizeOption
import com.example.ui.viewmodel.PlaybackItem
import com.example.ui.viewmodel.TrackOption
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import java.util.Locale

@OptIn(UnstableApi::class)
@Composable
fun IptvPlayerScreen(
    playbackItem: PlaybackItem,
    channelQueue: List<PlaybackItem>,
    epgPrograms: List<EpgProgramEntity>,
    preferences: PlayerPreferences,
    httpClient: OkHttpClient,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onZapChannel: (Int) -> Unit,
    onSelectChannel: (PlaybackItem) -> Unit,
    onSaveProgress: (PlaybackItem, Long, Long) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val isTv = LocalIsTvDevice.current
    val playerFocusRequester = remember { FocusRequester() }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var showChannelDrawer by remember { mutableStateOf(false) }
    var showTrackSheet by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var usingFallbackUrl by remember(playbackItem.compositeId) { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var videoResolutionLabel by remember { mutableStateOf("") }
    var resizeMode by remember { mutableStateOf(AspectResizeOption.FIT) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var sleepTimerMinutes by remember { mutableStateOf<Int?>(null) }

    var videoTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var audioTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }

    var hudIndicator by remember { mutableStateOf<Pair<String, Float>?>(null) }
    var interactionNonce by remember { mutableIntStateOf(0) }

    // Build ExoPlayer once per screen entry
    val exoPlayer = remember(preferences.preferHardwareDecoder) {
        val dataSourceFactory = OkHttpDataSource.Factory(httpClient)
            .setUserAgent(preferences.defaultUserAgent)
        val mediaSourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(dataSourceFactory)
        val renderersFactory = DefaultRenderersFactory(context).apply {
            setExtensionRendererMode(
                if (preferences.preferHardwareDecoder) {
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
                } else {
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                }
            )
            setEnableDecoderFallback(true)
        }
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 50_000, 2_000, 4_000)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .build()
    }

    // Prepare media item when playbackItem or fallback changes
    LaunchedEffect(playbackItem.compositeId, playbackItem.streamUrl, usingFallbackUrl) {
        errorMessage = null
        isBuffering = true
        videoResolutionLabel = ""
        val targetUrl = if (usingFallbackUrl && playbackItem.fallbackStreamUrl.isNotBlank()) {
            playbackItem.fallbackStreamUrl
        } else {
            playbackItem.streamUrl
        }

        val headers = buildMap {
            val ua = playbackItem.customUserAgent.ifBlank { preferences.defaultUserAgent }
            put("User-Agent", ua)
            if (playbackItem.customReferrer.isNotBlank()) {
                put("Referer", playbackItem.customReferrer)
            }
        }
        val requestFactory = OkHttpDataSource.Factory(httpClient)
            .setUserAgent(headers["User-Agent"])
            .setDefaultRequestProperties(headers)
        val sourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(requestFactory)

        val mediaItem = MediaItem.fromUri(targetUrl)
        val mediaSource = sourceFactory.createMediaSource(mediaItem)
        exoPlayer.setMediaSource(mediaSource)
        exoPlayer.prepare()
        if (!playbackItem.isLive && playbackItem.startPositionMs > 3_000L) {
            exoPlayer.seekTo(playbackItem.startPositionMs)
        }
        exoPlayer.playWhenReady = true
    }

    // Player listener for state, tracks, resolution, and automatic HLS/TS fallback
    DisposableEffect(exoPlayer, playbackItem.compositeId, usingFallbackUrl) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    errorMessage = null
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoResolutionLabel = when {
                        videoSize.height >= 2160 -> "4K UHD"
                        videoSize.height >= 1080 -> "1080p HD"
                        videoSize.height >= 720 -> "720p HD"
                        else -> "${videoSize.height}p SD"
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val vList = mutableListOf<TrackOption>()
                val aList = mutableListOf<TrackOption>()
                val sList = mutableListOf<TrackOption>()
                tracks.groups.forEachIndexed { gIdx, group ->
                    for (tIdx in 0 until group.length) {
                        if (!group.isTrackSupported(tIdx)) continue
                        val format = group.getTrackFormat(tIdx)
                        val selected = group.isTrackSelected(tIdx)
                        when (group.type) {
                            C.TRACK_TYPE_VIDEO -> {
                                val res = if (format.height > 0) "${format.height}p" else "Video ${tIdx + 1}"
                                val bitrate = if (format.bitrate > 0) {
                                    String.format(Locale.US, "%.1f Mbps", format.bitrate / 1_000_000f)
                                } else ""
                                val fps = if (format.frameRate > 0f) "${format.frameRate.toInt()}fps" else ""
                                val detail = listOf(bitrate, fps).filter { it.isNotEmpty() }.joinToString(" • ")
                                vList.add(TrackOption(gIdx, tIdx, res, detail, selected))
                            }

                            C.TRACK_TYPE_AUDIO -> {
                                val lang = format.language?.let { Locale(it).displayLanguage }
                                    ?.takeIf { it.isNotBlank() } ?: "Audio ${aList.size + 1}"
                                val channels = if (format.channelCount > 0) "${format.channelCount}ch" else ""
                                val codec = format.codecs.orEmpty()
                                val detail = listOf(channels, codec).filter { it.isNotEmpty() }.joinToString(" • ")
                                aList.add(TrackOption(gIdx, tIdx, lang, detail, selected))
                            }

                            C.TRACK_TYPE_TEXT -> {
                                val lang = format.language?.let { Locale(it).displayLanguage }
                                    ?.takeIf { it.isNotBlank() } ?: format.label ?: "Subtitle ${sList.size + 1}"
                                sList.add(TrackOption(gIdx, tIdx, lang, format.sampleMimeType.orEmpty(), selected))
                            }
                        }
                    }
                }
                videoTracks = vList.sortedByDescending { it.label.filter(Char::isDigit).toIntOrNull() ?: 0 }
                audioTracks = aList
                subtitleTracks = sList
            }

            override fun onPlayerError(error: PlaybackException) {
                if (preferences.autoFallbackFormat &&
                    !usingFallbackUrl &&
                    playbackItem.fallbackStreamUrl.isNotBlank()
                ) {
                    usingFallbackUrl = true
                } else {
                    isBuffering = false
                    errorMessage = error.localizedMessage
                        ?: "Stream playback failed (${error.errorCodeName})."
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    // Periodic position ticker & history saver
    LaunchedEffect(exoPlayer, playbackItem.compositeId) {
        while (true) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            delay(1000L)
        }
    }

    // Auto-hide controls overlay after 4s
    LaunchedEffect(controlsVisible, interactionNonce, isPlaying, isLocked) {
        if (controlsVisible && isPlaying && !isLocked && !showChannelDrawer) {
            delay(4000L)
            controlsVisible = false
        }
    }

    // Sleep timer countdown
    LaunchedEffect(sleepTimerMinutes) {
        val mins = sleepTimerMinutes ?: return@LaunchedEffect
        if (mins <= 0) {
            exoPlayer.pause()
            sleepTimerMinutes = null
            return@LaunchedEffect
        }
        delay(60_000L)
        sleepTimerMinutes = (mins - 1).takeIf { it > 0 } ?: run {
            exoPlayer.pause()
            null
        }
    }

    // HUD fade out
    LaunchedEffect(hudIndicator) {
        if (hudIndicator != null) {
            delay(1200L)
            hudIndicator = null
        }
    }

    // Lifecycle pause/resume & keep screen on + immersive system bars
    DisposableEffect(lifecycleOwner, activity, exoPlayer) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val insetsController = activity?.window?.let {
            WindowCompat.getInsetsController(it, it.decorView)
        }
        insetsController?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && activity?.isInPictureInPictureMode != true) {
                onSaveProgress(playbackItem, exoPlayer.currentPosition, exoPlayer.duration)
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            onSaveProgress(playbackItem, exoPlayer.currentPosition, exoPlayer.duration)
            lifecycleOwner.lifecycle.removeObserver(observer)
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            exoPlayer.release()
        }
    }

    BackHandler {
        when {
            showChannelDrawer -> showChannelDrawer = false
            isLocked -> isLocked = false
            else -> onBack()
        }
    }

    val currentEpg = remember(epgPrograms) {
        val now = System.currentTimeMillis()
        epgPrograms.firstOrNull { now in it.startTimeMs..it.endTimeMs } ?: epgPrograms.firstOrNull()
    }

    LaunchedEffect(showChannelDrawer, showTrackSheet, showSleepDialog, showSpeedDialog) {
        if (!showChannelDrawer && !showTrackSheet && !showSleepDialog && !showSpeedDialog) {
            runCatching { playerFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(playerFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (showChannelDrawer || showTrackSheet || showSleepDialog || showSpeedDialog) {
                    return@onPreviewKeyEvent false
                }
                when (keyEvent.key) {
                    Key.MediaPlayPause -> {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        controlsVisible = true
                        interactionNonce++
                        true
                    }

                    Key.MediaPlay -> {
                        exoPlayer.play()
                        controlsVisible = true
                        interactionNonce++
                        true
                    }

                    Key.MediaPause -> {
                        exoPlayer.pause()
                        controlsVisible = true
                        interactionNonce++
                        true
                    }

                    Key.ChannelUp -> {
                        if (playbackItem.isLive && channelQueue.size > 1) {
                            onZapChannel(1)
                            controlsVisible = true
                            interactionNonce++
                            true
                        } else false
                    }

                    Key.ChannelDown -> {
                        if (playbackItem.isLive && channelQueue.size > 1) {
                            onZapChannel(-1)
                            controlsVisible = true
                            interactionNonce++
                            true
                        } else false
                    }

                    Key.Menu, Key.Guide, Key.Info -> {
                        if (playbackItem.isLive && channelQueue.isNotEmpty()) {
                            showChannelDrawer = !showChannelDrawer
                        } else {
                            controlsVisible = !controlsVisible
                            interactionNonce++
                        }
                        true
                    }

                    Key.MediaRewind -> {
                        if (!playbackItem.isLive) {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                            controlsVisible = true
                            interactionNonce++
                            true
                        } else false
                    }

                    Key.MediaFastForward -> {
                        if (!playbackItem.isLive) {
                            val target = (exoPlayer.currentPosition + 10_000L)
                                .coerceAtMost(durationMs.coerceAtLeast(0L))
                            exoPlayer.seekTo(target)
                            controlsVisible = true
                            interactionNonce++
                            true
                        } else false
                    }

                    Key.DirectionCenter, Key.Enter -> {
                        if (!controlsVisible) {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            controlsVisible = true
                            interactionNonce++
                            true
                        } else false
                    }

                    Key.DirectionUp -> {
                        if (!controlsVisible) {
                            if (playbackItem.isLive && channelQueue.size > 1) {
                                onZapChannel(1)
                            }
                            controlsVisible = true
                            interactionNonce++
                            true
                        } else false
                    }

                    Key.DirectionDown -> {
                        if (!controlsVisible) {
                            if (playbackItem.isLive && channelQueue.size > 1) {
                                onZapChannel(-1)
                            }
                            controlsVisible = true
                            interactionNonce++
                            true
                        } else false
                    }

                    Key.DirectionLeft -> {
                        if (!controlsVisible) {
                            if (playbackItem.isLive && channelQueue.isNotEmpty()) {
                                showChannelDrawer = true
                            } else if (!playbackItem.isLive) {
                                exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                controlsVisible = true
                                interactionNonce++
                            }
                            true
                        } else false
                    }

                    Key.DirectionRight -> {
                        if (!controlsVisible) {
                            if (!playbackItem.isLive) {
                                val target = (exoPlayer.currentPosition + 10_000L)
                                    .coerceAtMost(durationMs.coerceAtLeast(0L))
                                exoPlayer.seekTo(target)
                            }
                            controlsVisible = true
                            interactionNonce++
                            true
                        } else false
                    }

                    else -> false
                }
            }
            .testTag("iptv_player_screen")
    ) {
        // Video Surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    player = exoPlayer
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = when (resizeMode) {
                    AspectResizeOption.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectResizeOption.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    AspectResizeOption.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectResizeOption.FIXED_WIDTH -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Touch Gesture Layer (Tap to toggle controls, left drag = brightness, right drag = volume)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked) {
                    detectTapGestures(
                        onTap = {
                            controlsVisible = !controlsVisible
                            interactionNonce++
                        }
                    )
                }
                .pointerInput(isLocked) {
                    if (isLocked) return@pointerInput
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        val isLeftSide = change.position.x < size.width / 2f
                        val delta = -dragAmount / size.height.coerceAtLeast(1)
                        if (isLeftSide && activity != null) {
                            val lp = activity.window.attributes
                            val currentB = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                            val updated = (currentB + delta * 1.4f).coerceIn(0.05f, 1.0f)
                            lp.screenBrightness = updated
                            activity.window.attributes = lp
                            hudIndicator = "Brightness" to updated
                        } else {
                            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                            if (am != null) {
                                val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val nextRatio = ((curVol.toFloat() / maxVol) + delta * 1.4f).coerceIn(0f, 1f)
                                am.setStreamVolume(
                                    AudioManager.STREAM_MUSIC,
                                    (nextRatio * maxVol).toInt(),
                                    0
                                )
                                hudIndicator = "Volume" to nextRatio
                            }
                        }
                    }
                }
        )

        // Brightness / Volume HUD
        hudIndicator?.let { (label, ratio) ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.78f),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (label == "Brightness") {
                            Icons.Filled.Brightness6
                        } else {
                            Icons.AutoMirrored.Filled.VolumeUp
                        },
                        contentDescription = null,
                        tint = ElectricCyan
                    )
                    Text(
                        text = "$label ${(ratio * 100).toInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
        }

        // Buffering Indicator
        if (isBuffering && errorMessage == null) {
            CircularProgressIndicator(
                color = ElectricCyan,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
            )
        }

        // Error State Overlay
        errorMessage?.let { err ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianCard.copy(alpha = 0.94f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Playback Interrupted",
                        style = MaterialTheme.typography.titleLarge,
                        color = BroadcastCrimson
                    )
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                errorMessage = null
                                isBuffering = true
                                exoPlayer.prepare()
                                exoPlayer.playWhenReady = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_retry))
                        }
                        if (playbackItem.fallbackStreamUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    errorMessage = null
                                    usingFallbackUrl = !usingFallbackUrl
                                }
                            ) {
                                Text(stringResource(R.string.action_switch_format))
                            }
                        }
                    }
                }
            }
        }

        // Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(20.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.7f),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        IconButton(
                            onClick = { isLocked = false },
                            modifier = Modifier.testTag("player_unlock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = stringResource(R.string.cd_unlock_screen),
                                tint = ElectricCyan
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.80f),
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.88f)
                                )
                            )
                        )
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    // Top Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = playbackItem.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (playbackItem.isLive) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = BroadcastCrimson
                                    ) {
                                        Text(
                                            text = stringResource(R.string.badge_live),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (videoResolutionLabel.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = ElectricCyan.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = videoResolutionLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricCyan,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            val subtitleText = currentEpg?.title ?: playbackItem.subtitle
                            if (subtitleText.isNotBlank()) {
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (playbackItem.providerId > 0L) {
                            IconButton(
                                onClick = {
                                    onToggleFavorite()
                                    interactionNonce++
                                },
                                modifier = Modifier.testTag("player_favorite_button")
                            ) {
                                Icon(
                                    imageVector = if (playbackItem.isFavorite) {
                                        Icons.Filled.Star
                                    } else {
                                        Icons.Outlined.StarBorder
                                    },
                                    contentDescription = stringResource(R.string.cd_favorite),
                                    tint = if (playbackItem.isFavorite) AmberGold else Color.White
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                showSleepDialog = true
                                interactionNonce++
                            },
                            modifier = Modifier.testTag("player_sleep_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = stringResource(R.string.cd_sleep_timer),
                                tint = if (sleepTimerMinutes != null) ElectricCyan else Color.White
                            )
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                            IconButton(
                                onClick = {
                                    val params = PictureInPictureParams.Builder()
                                        .setAspectRatio(Rational(16, 9))
                                        .build()
                                    runCatching { activity.enterPictureInPictureMode(params) }
                                },
                                modifier = Modifier.testTag("player_pip_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureInPictureAlt,
                                    contentDescription = stringResource(R.string.cd_pip),
                                    tint = Color.White
                                )
                            }
                        }

                        IconButton(
                            onClick = { isLocked = true },
                            modifier = Modifier.testTag("player_lock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LockOpen,
                                contentDescription = stringResource(R.string.cd_lock_screen),
                                tint = Color.White
                            )
                        }
                    }

                    // Center Transport Controls
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        if (playbackItem.isLive && channelQueue.size > 1) {
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                                IconButton(
                                    onClick = {
                                        onZapChannel(-1)
                                        interactionNonce++
                                    },
                                    modifier = Modifier.testTag("player_prev_channel")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipPrevious,
                                        contentDescription = stringResource(R.string.cd_prev_channel),
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        } else if (!playbackItem.isLive) {
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                                IconButton(
                                    onClick = {
                                        exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                        interactionNonce++
                                    },
                                    modifier = Modifier.testTag("player_rewind_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Replay10,
                                        contentDescription = stringResource(R.string.cd_rewind),
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = ElectricCyan.copy(alpha = 0.24f),
                            modifier = Modifier.size(68.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    interactionNonce++
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("player_play_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = stringResource(
                                        if (isPlaying) R.string.cd_pause else R.string.cd_play
                                    ),
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        if (playbackItem.isLive && channelQueue.size > 1) {
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                                IconButton(
                                    onClick = {
                                        onZapChannel(1)
                                        interactionNonce++
                                    },
                                    modifier = Modifier.testTag("player_next_channel")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipNext,
                                        contentDescription = stringResource(R.string.cd_next_channel),
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        } else if (!playbackItem.isLive) {
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                                IconButton(
                                    onClick = {
                                        val target = (exoPlayer.currentPosition + 10_000L)
                                            .coerceAtMost(durationMs.coerceAtLeast(0L))
                                        exoPlayer.seekTo(target)
                                        interactionNonce++
                                    },
                                    modifier = Modifier.testTag("player_forward_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Forward10,
                                        contentDescription = stringResource(R.string.cd_forward),
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Bar (Scrubber or EPG + Pro Controls Strip)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        if (!playbackItem.isLive && durationMs > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatDurationMs(currentPosMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                                Slider(
                                    value = (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
                                    onValueChange = { fraction ->
                                        val target = (fraction * durationMs).toLong()
                                        currentPosMs = target
                                        exoPlayer.seekTo(target)
                                        interactionNonce++
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = ElectricCyan,
                                        activeTrackColor = ElectricCyan,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                )
                                Text(
                                    text = formatDurationMs(durationMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        } else if (playbackItem.isLive && currentEpg != null) {
                            val totalSpan = (currentEpg.endTimeMs - currentEpg.startTimeMs).coerceAtLeast(1L)
                            val elapsed = (System.currentTimeMillis() - currentEpg.startTimeMs)
                                .coerceIn(0L, totalSpan)
                            val progress = elapsed.toFloat() / totalSpan.toFloat()
                            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                                Text(
                                    text = "NOW: ${currentEpg.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.25f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(progress)
                                            .height(4.dp)
                                            .background(ElectricCyan)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (playbackItem.isLive && channelQueue.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            showChannelDrawer = true
                                            interactionNonce++
                                        },
                                        modifier = Modifier.testTag("player_channel_drawer_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.List,
                                            contentDescription = stringResource(R.string.cd_channel_guide),
                                            tint = Color.White
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        showTrackSheet = true
                                        interactionNonce++
                                    },
                                    modifier = Modifier.testTag("player_tracks_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = stringResource(R.string.cd_tracks),
                                        tint = Color.White
                                    )
                                }
                                if (!playbackItem.isLive) {
                                    IconButton(
                                        onClick = {
                                            showSpeedDialog = true
                                            interactionNonce++
                                        },
                                        modifier = Modifier.testTag("player_speed_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Speed,
                                            contentDescription = "Playback speed",
                                            tint = if (playbackSpeed != 1.0f) ElectricCyan else Color.White
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = resizeMode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val all = AspectResizeOption.entries
                                        resizeMode = all[(all.indexOf(resizeMode) + 1) % all.size]
                                        interactionNonce++
                                    },
                                    modifier = Modifier.testTag("player_aspect_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AspectRatio,
                                        contentDescription = stringResource(R.string.cd_aspect_ratio),
                                        tint = Color.White
                                    )
                                }
                                if (!isTv) {
                                    IconButton(
                                        onClick = {
                                            isLandscape = !isLandscape
                                            activity?.requestedOrientation = if (isLandscape) {
                                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                            } else {
                                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                            }
                                            interactionNonce++
                                        },
                                        modifier = Modifier.testTag("player_rotate_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ScreenRotation,
                                            contentDescription = stringResource(R.string.cd_fullscreen),
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                        if (isTv) {
                            Text(
                                text = if (playbackItem.isLive) {
                                    "Remote: ▲▼ Zap Channel  •  ◀ Channel Guide  •  OK Play/Pause  •  ≡ Menu"
                                } else {
                                    "Remote: ◀▶ Seek 10s  •  OK Play/Pause  •  BACK Exit"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Slide-out Channel Guide Drawer
        AnimatedVisibility(
            visible = showChannelDrawer,
            enter = slideInHorizontally(initialOffsetX = { -it }),
            exit = slideOutHorizontally(targetOffsetX = { -it }),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            InPlayerChannelDrawer(
                channels = channelQueue,
                currentCompositeId = playbackItem.compositeId,
                onSelectChannel = onSelectChannel,
                onClose = { showChannelDrawer = false }
            )
        }
    }

    if (showTrackSheet) {
        TrackSelectorSheet(
            videoTracks = videoTracks,
            audioTracks = audioTracks,
            subtitleTracks = subtitleTracks,
            onSelectVideo = { option ->
                val builder = exoPlayer.trackSelectionParameters.buildUpon()
                if (option == null) {
                    builder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                } else {
                    val group = exoPlayer.currentTracks.groups.getOrNull(option.groupIndex)
                    if (group != null) {
                        builder.setOverrideForType(
                            TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex)
                        )
                    }
                }
                exoPlayer.trackSelectionParameters = builder.build()
            },
            onSelectAudio = { option ->
                val group = exoPlayer.currentTracks.groups.getOrNull(option.groupIndex)
                if (group != null) {
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
                        .build()
                }
            },
            onSelectSubtitle = { option ->
                val builder = exoPlayer.trackSelectionParameters.buildUpon()
                if (option == null) {
                    builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                } else {
                    val group = exoPlayer.currentTracks.groups.getOrNull(option.groupIndex)
                    if (group != null) {
                        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        builder.setOverrideForType(
                            TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex)
                        )
                    }
                }
                exoPlayer.trackSelectionParameters = builder.build()
            },
            onDismiss = { showTrackSheet = false }
        )
    }

    if (showSleepDialog) {
        SleepTimerDialog(
            activeMinutesRemaining = sleepTimerMinutes,
            onSelectMinutes = { sleepTimerMinutes = it },
            onDismiss = { showSleepDialog = false }
        )
    }

    if (showSpeedDialog) {
        PlaybackSpeedDialog(
            currentSpeed = playbackSpeed,
            onSelectSpeed = { speed ->
                playbackSpeed = speed
                exoPlayer.setPlaybackSpeed(speed)
            },
            onDismiss = { showSpeedDialog = false }
        )
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
