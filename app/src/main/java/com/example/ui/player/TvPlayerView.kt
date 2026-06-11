package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.util.Base64
import android.util.Log
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

@UnstableApi
@Composable
fun TvPlayerView(
    streamUrl: String,
    streamType: String,
    title: String,
    description: String?,
    logoUrl: String,
    drmKeyId: String?,
    drmKey: String?,
    isLive: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    // Full screen / landscape configuration
    LaunchedEffect(Unit) {
        activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        // Keep screen active
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            // Restore system bars
            activity?.window?.let { window ->
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Capture system Back Tap to exit full screen properly
    BackHandler {
        onBack()
    }

    // Media3 ExoPlayer Instance
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf("") }
    var reconnectAttempts by remember { mutableStateOf(0) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    // Media Metrics
    var currentPosition by remember { mutableLongStateOf(0L) }
    var totalDuration by remember { mutableLongStateOf(0L) }
    var bufferedPosition by remember { mutableLongStateOf(0L) }

    // Audio & Subtitle Tracks parsing
    var tracksInfo by remember { mutableStateOf<Tracks?>(null) }
    var selectedAudioTrack by remember { mutableStateOf("Default") }
    var selectedSubtitleTrack by remember { mutableStateOf("Off") }

    // Seek tracking
    var isSeeking by remember { mutableStateOf(false) }

    // Configure Media Source
    LaunchedEffect(streamUrl) {
        isLoading = true
        playerError = ""

        val mime = getMimeType(streamType, streamUrl)
        val mediaItemBuilder = MediaItem.Builder()
            .setUri(streamUrl)
            .setMimeType(mime)

        // Clearkey DRM support
        if (!drmKeyId.isNullOrEmpty() && !drmKey.isNullOrEmpty()) {
            try {
                // Key and ID need to be formatted nicely as string JSON
                // Clearkey UUID: e12b3e9e-64d6-4441-94cb-55da7a31d9cc
                val clearkeyScheme = UUID.fromString("e12b3e9e-64d6-4441-94cb-55da7a31d9cc")
                val clearKeyJson = "{\"keys\":[{\"kty\":\"oct\",\"k\":\"${encodeUrlSafe64(drmKey)}\",\"kid\":\"${encodeUrlSafe64(drmKeyId)}\"}]}"
                
                val drmConfig = MediaItem.DrmConfiguration.Builder(clearkeyScheme)
                    .setLicenseUri("data:text/plain;base64," + Base64.encodeToString(clearKeyJson.toByteArray(), Base64.NO_WRAP))
                    .build()
                mediaItemBuilder.setDrmConfiguration(drmConfig)
            } catch (e: Exception) {
                Log.e("TvPlayerView", "Error binding Clearkey configurations: ${e.message}")
            }
        }

        exoPlayer.setMediaItem(mediaItemBuilder.build())
        exoPlayer.prepare()
        exoPlayer.play()
    }

    // Monitor positioning
    LaunchedEffect(exoPlayer) {
        while (true) {
            if (exoPlayer.isPlaying && !isSeeking) {
                currentPosition = exoPlayer.currentPosition
                totalDuration = exoPlayer.duration.coerceAtLeast(0L)
                bufferedPosition = exoPlayer.bufferedPosition
            }
            delay(500)
        }
    }

    // Event Listeners
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                isLoading = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    playerError = ""
                    reconnectAttempts = 0
                    totalDuration = exoPlayer.duration.coerceAtLeast(0L)
                    tracksInfo = exoPlayer.currentTracks
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                Log.e("TvPlayerView", "ExoPlayer Error: ${error.message}")
                playerError = "Connection lost. Reconnecting..."
                
                // Live Stream Autoreconnect loop
                if (isLive && reconnectAttempts < 5) {
                    scope.launch {
                        delay(3000)
                        reconnectAttempts++
                        exoPlayer.prepare()
                        exoPlayer.play()
                    }
                } else {
                    playerError = "An error occurred. Tap refresh to replay."
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                tracksInfo = tracks
            }
        }

        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Overlay Control HUD Autohide States
    var controlsVisible by remember { mutableStateOf(true) }
    LaunchedEffect(controlsVisible) {
        activity?.window?.let { window ->
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (controlsVisible) {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            } else {
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
            }
        }

        if (controlsVisible) {
            delay(5000) // hide after 5 seconds of inactivity
            controlsVisible = false
        }
    }

    // Gestures Tracking
    var showBrightnessIndicator by remember { mutableStateOf(false) }
    var brightnessLevel by remember { mutableFloatStateOf(0.5f) }
    var showVolumeIndicator by remember { mutableStateOf(false) }
    var volumeLevel by remember { mutableFloatStateOf(0.5f) }

    // Init brightness on start
    LaunchedEffect(Unit) {
        activity?.let {
            val lp = it.window.attributes
            brightnessLevel = if (lp.screenBrightness < 0) 0.5f else lp.screenBrightness
        }
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat()
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
        volumeLevel = if (maxVol > 0) curVol / maxVol else 0f
    }

    // Subtitle Control Dropdown state
    var showAudioMenu by remember { mutableStateOf(false) }
    var showSubtitleMenu by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("video_player_container")
            .background(Color.Black),
        color = Color.Black
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            
            // Native Video renderer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                showBrightnessIndicator = false
                                showVolumeIndicator = false
                            },
                            onDragCancel = {
                                showBrightnessIndicator = false
                                showVolumeIndicator = false
                            }
                        ) { pointer, dragAmount ->
                            controlsVisible = true
                            val leftSide = pointer.position.x < (size.width / 2)
                            if (leftSide) {
                                // Adjust Brightness
                                showBrightnessIndicator = true
                                var newBrightness = brightnessLevel - (dragAmount / 800f)
                                newBrightness = newBrightness.coerceIn(0.01f, 1.0f)
                                brightnessLevel = newBrightness
                                activity?.let {
                                    val lp = it.window.attributes
                                    lp.screenBrightness = newBrightness
                                    it.window.attributes = lp
                                }
                            } else {
                                // Adjust Volume
                                showVolumeIndicator = true
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                var currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val delta = if (dragAmount > 0) -1 else 1
                                currentVol = (currentVol + delta).coerceIn(0, maxVol)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, currentVol, 0)
                                volumeLevel = currentVol.toFloat() / maxVol.toFloat()
                            }
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        controlsVisible = !controlsVisible
                    }
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false // Use custom controls for native UI look
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Volume Slide Indicator
            AnimatedVisibility(
                visible = showVolumeIndicator,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 40.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = if (volumeLevel > 0.5) Icons.Default.VolumeUp else Icons.Default.VolumeDown,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${(volumeLevel * 10).toInt()}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Brightness Slide Indicator
            AnimatedVisibility(
                visible = showBrightnessIndicator,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 40.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WbSunny,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${(brightnessLevel * 100).toInt()}%",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Circular Spinner
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.White
                )
            }

            // Error Message Box
            if (playerError.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFBA1A1A).copy(alpha = 0.85f)),
                    modifier = Modifier.align(Alignment.Center).padding(16.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = playerError, color = Color.White, fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        IconButton(
                            onClick = {
                                playerError = ""
                                exoPlayer.prepare()
                                exoPlayer.play()
                            },
                            modifier = Modifier.background(Color.White.copy(alpha = 0.2f), CircleShape)
                        ) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Retry", tint = Color.White)
                        }
                    }
                }
            }

            // ------------------- CUSTOM OVERLAY HUD INTERFACE -------------------
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                // Dim Overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.7f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.8f)
                                )
                            )
                        )
                ) {
                    // 1. Top Bar Controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp)
                            .align(Alignment.TopCenter),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.background(Color.White.copy(alpha = 0.15f), CircleShape)
                        ) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Spacer(modifier = Modifier.width(16.dp))

                        AsyncImage(
                            model = logoUrl,
                            contentDescription = "Logo",
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!description.isNullOrEmpty()) {
                                Text(
                                    text = description,
                                    color = Color.LightGray,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Options Grouping: Audio, Subtitle, Speed Selection
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Video speed selector
                            Box {
                                IconButton(onClick = { showSpeedMenu = !showSpeedMenu }) {
                                    Icon(imageVector = Icons.Default.SlowMotionVideo, contentDescription = "Speed", tint = Color.White)
                                }
                                DropdownMenu(
                                    expanded = showSpeedMenu,
                                    onDismissRequest = { showSpeedMenu = false },
                                    modifier = Modifier.background(Color.Black.copy(alpha = 0.9f))
                                ) {
                                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                        DropdownMenuItem(
                                            text = { Text("${spd}x", color = if (playbackSpeed == spd) Color(0xFFD3E4FF) else Color.White) },
                                            onClick = {
                                                playbackSpeed = spd
                                                exoPlayer.setPlaybackSpeed(spd)
                                                showSpeedMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Audio Language Select
                            Box {
                                IconButton(onClick = { showAudioMenu = !showAudioMenu }) {
                                    Icon(imageVector = Icons.Default.AudioFile, contentDescription = "Audio track", tint = Color.White)
                                }
                                DropdownMenu(
                                    expanded = showAudioMenu,
                                    onDismissRequest = { showAudioMenu = false },
                                    modifier = Modifier.background(Color.Black.copy(alpha = 0.9f))
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Default Track", color = Color.White) },
                                        onClick = {
                                            selectedAudioTrack = "Default"
                                            showAudioMenu = false
                                        }
                                    )
                                    // Parse ExoPlayer streams overrides
                                    tracksInfo?.let { trks ->
                                        for (i in 0 until trks.groups.size) {
                                            val group = trks.groups[i]
                                            if (group.type == C.TRACK_TYPE_AUDIO) {
                                                for (j in 0 until group.length) {
                                                    val format = group.getTrackFormat(j)
                                                    val lang = format.language ?: "Audio ${j+1}"
                                                    DropdownMenuItem(
                                                        text = { Text(lang, color = Color.White) },
                                                        onClick = {
                                                            selectedAudioTrack = lang
                                                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                                .buildUpon()
                                                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, j))
                                                                .build()
                                                            showAudioMenu = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Subtitles Select
                            Box {
                                IconButton(onClick = { showSubtitleMenu = !showSubtitleMenu }) {
                                    Icon(imageVector = Icons.Default.ClosedCaption, contentDescription = "Subtitles", tint = Color.White)
                                }
                                DropdownMenu(
                                    expanded = showSubtitleMenu,
                                    onDismissRequest = { showSubtitleMenu = false },
                                    modifier = Modifier.background(Color.Black.copy(alpha = 0.9f))
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Off", color = if (selectedSubtitleTrack == "Off") Color(0xFFD3E4FF) else Color.White) },
                                        onClick = {
                                            selectedSubtitleTrack = "Off"
                                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                .buildUpon()
                                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                                .build()
                                            showSubtitleMenu = false
                                        }
                                    )
                                    tracksInfo?.let { trks ->
                                        for (i in 0 until trks.groups.size) {
                                            val group = trks.groups[i]
                                            if (group.type == C.TRACK_TYPE_TEXT) {
                                                for (j in 0 until group.length) {
                                                    val format = group.getTrackFormat(j)
                                                    val lang = format.language ?: "Subtitle ${j+1}"
                                                    DropdownMenuItem(
                                                        text = { Text(lang, color = if (selectedSubtitleTrack == lang) Color(0xFFD3E4FF) else Color.White) },
                                                        onClick = {
                                                            selectedSubtitleTrack = lang
                                                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                                .buildUpon()
                                                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, j))
                                                                .build()
                                                            showSubtitleMenu = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Center Stream control toggles
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        // Rewind (Only for VOD)
                        if (!isLive) {
                            IconButton(
                                onClick = {
                                    exoPlayer.seekTo((exoPlayer.currentPosition - 10000).coerceAtLeast(0L))
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(Color.White.copy(alpha = 0.15f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FastRewind,
                                    contentDescription = "Rewind",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(36.dp))
                        }

                        // Central Play/Pause button
                        IconButton(
                            onClick = {
                                if (isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    exoPlayer.play()
                                }
                            },
                            modifier = Modifier
                                        .size(72.dp)
                                        .background(Color.Red, CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play Control",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        // Fast Forward (Only for VOD)
                        if (!isLive) {
                            Spacer(modifier = Modifier.width(36.dp))
                            IconButton(
                                onClick = {
                                    exoPlayer.seekTo((exoPlayer.currentPosition + 10000).coerceAtMost(totalDuration))
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(Color.White.copy(alpha = 0.15f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FastForward,
                                    contentDescription = "Forward Tracking",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    // 3. Bottom Overlay Controls (Seekbar or Live Badge)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 24.dp, vertical = 24.dp)
                    ) {
                        if (isLive) {
                            // Live TV Status Row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(Color(0xFFBA1A1A), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "LIVE",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = "HLS Live Stream",
                                    color = Color.LightGray,
                                    fontSize = 11.sp
                                )
                            }
                        } else {
                            // VOD SeekBar Controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatTime(currentPosition),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.width(12.dp))

                                Slider(
                                    value = currentPosition.toFloat(),
                                    valueRange = 0f..totalDuration.toFloat().coerceAtLeast(1f),
                                    onValueChange = {
                                        isSeeking = true
                                        currentPosition = it.toLong()
                                    },
                                    onValueChangeFinished = {
                                        isSeeking = false
                                        exoPlayer.seekTo(currentPosition)
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color(0xFFD3E4FF),
                                        activeTrackColor = Color(0xFF004A77),
                                        inactiveTrackColor = Color.Gray.copy(alpha = 0.5f)
                                    )
                                )

                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = formatTime(totalDuration),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Format Media Time long MS to readable string
private fun formatTime(timeMs: Long): String {
    val totalSeconds = timeMs / 1000
    val seconds = totalSeconds % 60
    val minutes = (totalSeconds / 60) % 60
    val hours = totalSeconds / 3600
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

// MIME determination helper
private fun getMimeType(streamType: String, url: String): String {
    return when {
        streamType.equals("HLS", ignoreCase = true) || url.contains(".m3u8") -> MimeTypes.APPLICATION_M3U8
        streamType.equals("DASH", ignoreCase = true) || streamType.equals("DASH_DRM", ignoreCase = true) || url.contains(".mpd") -> MimeTypes.APPLICATION_MPD
        streamType.equals("MPEG-TS", ignoreCase = true) || url.contains(".ts") -> MimeTypes.VIDEO_MP2T
        streamType.equals("MP4", ignoreCase = true) || url.contains(".mp4") -> MimeTypes.VIDEO_MP4
        streamType.equals("MKV", ignoreCase = true) || url.contains(".mkv") -> "video/x-matroska"
        else -> MimeTypes.APPLICATION_M3U8 // default
    }
}

private fun encodeUrlSafe64(hexString: String): String {
    try {
        val clean = hexString.replace(":", "").replace(" ", "")
        val bytes = ByteArray(clean.length / 2)
        for (i in bytes.indices) {
            val index = i * 2
            val v = clean.substring(index, index + 2).toInt(16)
            bytes[i] = v.toByte()
        }
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    } catch (e: Exception) {
        return hexString
    }
}
