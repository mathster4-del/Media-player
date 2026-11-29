package com.universal.player

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.universal.player.data.AspectRatioMode
import com.universal.player.data.TrackOption
import com.universal.player.data.formatDuration
import com.universal.player.ui.PlayerIcons
import com.universal.player.ui.rememberIsTvDevice
import com.universal.player.ui.tvFocusableSurface
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class GestureOverlayKind { NONE, BRIGHTNESS, VOLUME, SEEK, TOAST }

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    player: Player?,
    mediaTitle: String,
    formatBadge: String,
    isAudioOnly: Boolean,
    isInPipMode: Boolean,
    backgroundAudioMode: Boolean,
    onToggleBackgroundAudio: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleOrientation: () -> Unit,
    onPickExternalSubtitle: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val isTv = rememberIsTvDevice()
    val rootFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    var controlsVisible by remember { mutableStateOf(true) }
    var controlsLocked by remember { mutableStateOf(false) }
    var interactionNonce by remember { mutableIntStateOf(0) }

    var aspectRatioMode by remember { mutableStateOf(AspectRatioMode.FIT) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showAspectDialog by remember { mutableStateOf(false) }

    var audioTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subtitlesDisabled by remember { mutableStateOf(false) }

    // Gesture HUD state
    var overlayKind by remember { mutableStateOf(GestureOverlayKind.NONE) }
    var overlayFraction by remember { mutableFloatStateOf(0f) }
    var overlayLabel by remember { mutableStateOf("") }
    var isScrubbingSlider by remember { mutableStateOf(false) }
    var sliderPreviewMs by remember { mutableLongStateOf(0L) }

    // Brightness state (0f..1f)
    var brightnessLevel by remember {
        val current = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (current in 0f..1f) current else 0.55f)
    }

    // Listen to Media3 Player state & track updates
    DisposableEffect(player) {
        if (player == null) return@DisposableEffect onDispose {}

        fun syncTracks() {
            val currentTracks = player.currentTracks
            audioTracks = extractTracks(currentTracks, C.TRACK_TYPE_AUDIO)
            subtitleTracks = extractTracks(currentTracks, C.TRACK_TYPE_TEXT)
            subtitlesDisabled = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT) ||
                subtitleTracks.none { it.isSelected }
        }

        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    durationMs = player.duration.coerceAtLeast(0L)
                    playbackError = null
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                syncTracks()
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackError = error.localizedMessage ?: "Playback failed (${error.errorCodeName})"
                isBuffering = false
            }
        }

        isPlaying = player.isPlaying
        isBuffering = player.playbackState == Player.STATE_BUFFERING
        durationMs = player.duration.coerceAtLeast(0L)
        currentPositionMs = player.currentPosition.coerceAtLeast(0L)
        playbackSpeed = player.playbackParameters.speed
        syncTracks()
        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
        }
    }

    // Poll timeline smoothly
    LaunchedEffect(player) {
        while (true) {
            if (player != null && !isScrubbingSlider) {
                currentPositionMs = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration
                if (dur > 0L) durationMs = dur
            }
            delay(350L)
        }
    }

    // Auto-hide controls after 3.5 seconds while playing video
    LaunchedEffect(controlsVisible, isPlaying, interactionNonce, isAudioOnly, backgroundAudioMode) {
        if (controlsVisible && isPlaying && !isAudioOnly && !backgroundAudioMode) {
            delay(3500L)
            controlsVisible = false
        }
    }

    // Auto-clear transient toast / seek feedback
    LaunchedEffect(overlayKind, overlayLabel) {
        if (overlayKind == GestureOverlayKind.TOAST) {
            delay(1100L)
            overlayKind = GestureOverlayKind.NONE
        }
    }

    fun showToastOverlay(text: String) {
        overlayLabel = text
        overlayKind = GestureOverlayKind.TOAST
    }

    fun applyAspectRatio(mode: AspectRatioMode) {
        aspectRatioMode = mode
        showToastOverlay("Aspect: ${mode.label}")
    }

    // Track & Settings Dialogs
    if (showAudioDialog && player != null) {
        AudioTrackDialog(
            tracks = audioTracks,
            onSelectTrack = { option ->
                val group = player.currentTracks.groups.getOrNull(option.groupIndex)
                if (group != null) {
                    player.trackSelectionParameters = player.trackSelectionParameters
                        .buildUpon()
                        .setOverrideForType(
                            TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex))
                        )
                        .build()
                }
            },
            onDismiss = { showAudioDialog = false }
        )
    }

    if (showSubtitleDialog && player != null) {
        SubtitleTrackDialog(
            tracks = subtitleTracks,
            subtitlesDisabled = subtitlesDisabled,
            onDisableSubtitles = {
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
                subtitlesDisabled = true
            },
            onSelectTrack = { option ->
                val group = player.currentTracks.groups.getOrNull(option.groupIndex)
                if (group != null) {
                    player.trackSelectionParameters = player.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setOverrideForType(
                            TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex))
                        )
                        .build()
                    subtitlesDisabled = false
                }
            },
            onLoadExternalSubtitle = onPickExternalSubtitle,
            onDismiss = { showSubtitleDialog = false }
        )
    }

    if (showSpeedDialog && player != null) {
        PlaybackSpeedDialog(
            currentSpeed = playbackSpeed,
            onSelectSpeed = { speed ->
                playbackSpeed = speed
                player.setPlaybackSpeed(speed)
            },
            onDismiss = { showSpeedDialog = false }
        )
    }

    if (showAspectDialog) {
        AspectRatioDialog(
            currentMode = aspectRatioMode,
            onSelectMode = { applyAspectRatio(it) },
            onDismiss = { showAspectDialog = false }
        )
    }

    // On Android TV, pressing Back hides controls first before exiting the player
    BackHandler(enabled = isTv && controlsVisible && !controlsLocked && !isInPipMode) {
        controlsVisible = false
        runCatching { rootFocusRequester.requestFocus() }
    }

    // Move D-pad focus cleanly to Play/Pause when TV HUD opens, or back to root when HUD hides
    LaunchedEffect(isTv, controlsVisible, controlsLocked) {
        if (isTv && !isInPipMode) {
            if (controlsVisible && !controlsLocked) {
                delay(80L)
                runCatching { playPauseFocusRequester.requestFocus() }
            } else if (!controlsVisible) {
                runCatching { rootFocusRequester.requestFocus() }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown || isInPipMode) {
                    return@onPreviewKeyEvent false
                }
                when (keyEvent.key) {
                    Key.MediaPlayPause -> {
                        if (player != null) {
                            if (player.isPlaying) player.pause() else player.play()
                            showToastOverlay(if (player.isPlaying) "Playing" else "Paused")
                        }
                        interactionNonce++
                        true
                    }

                    Key.MediaPlay -> {
                        player?.play()
                        showToastOverlay("Playing")
                        interactionNonce++
                        true
                    }

                    Key.MediaPause -> {
                        player?.pause()
                        showToastOverlay("Paused")
                        interactionNonce++
                        true
                    }

                    Key.MediaRewind -> {
                        player?.let { p ->
                            val target = (p.currentPosition - 10_000L).coerceAtLeast(0L)
                            p.seekTo(target)
                            currentPositionMs = target
                            showToastOverlay("-10s")
                        }
                        interactionNonce++
                        true
                    }

                    Key.MediaFastForward -> {
                        player?.let { p ->
                            val maxDur = p.duration.coerceAtLeast(0L)
                            val target = (p.currentPosition + 10_000L)
                                .coerceIn(0L, if (maxDur > 0L) maxDur else Long.MAX_VALUE)
                            p.seekTo(target)
                            currentPositionMs = target
                            showToastOverlay("+10s")
                        }
                        interactionNonce++
                        true
                    }

                    Key.Captions -> {
                        showSubtitleDialog = true
                        controlsVisible = true
                        interactionNonce++
                        true
                    }

                    Key.Menu -> {
                        showAudioDialog = true
                        controlsVisible = true
                        interactionNonce++
                        true
                    }

                    Key.DirectionLeft -> {
                        if (!controlsVisible && !controlsLocked && player != null) {
                            val target = (player.currentPosition - 10_000L).coerceAtLeast(0L)
                            player.seekTo(target)
                            currentPositionMs = target
                            showToastOverlay("-10s")
                            true
                        } else {
                            interactionNonce++
                            false
                        }
                    }

                    Key.DirectionRight -> {
                        if (!controlsVisible && !controlsLocked && player != null) {
                            val maxDur = player.duration.coerceAtLeast(0L)
                            val target = (player.currentPosition + 10_000L)
                                .coerceIn(0L, if (maxDur > 0L) maxDur else Long.MAX_VALUE)
                            player.seekTo(target)
                            currentPositionMs = target
                            showToastOverlay("+10s")
                            true
                        } else {
                            interactionNonce++
                            false
                        }
                    }

                    Key.DirectionCenter, Key.Enter -> {
                        if (!controlsVisible) {
                            controlsVisible = true
                            interactionNonce++
                            true
                        } else {
                            interactionNonce++
                            false
                        }
                    }

                    Key.DirectionUp, Key.DirectionDown -> {
                        if (!controlsVisible) {
                            controlsVisible = true
                            interactionNonce++
                            true
                        } else {
                            interactionNonce++
                            false
                        }
                    }

                    else -> false
                }
            }
    ) {
        // Video Surface (Media3 PlayerView with native SubtitleView + ResizeMode)
        val surfaceModifier = when (aspectRatioMode) {
            AspectRatioMode.RATIO_16_9 -> Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
            AspectRatioMode.RATIO_4_3 -> Modifier
                .align(Alignment.Center)
                .fillMaxHeight()
                .aspectRatio(4f / 3f)
            else -> Modifier.fillMaxSize()
        }

        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    keepScreenOn = true
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    this.player = player
                }
            },
            update = { view ->
                if (view.player !== player) {
                    view.player = player
                }
                view.keepScreenOn = isPlaying && !backgroundAudioMode
                view.resizeMode = when (aspectRatioMode) {
                    AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectRatioMode.RATIO_16_9,
                    AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
            },
            modifier = surfaceModifier
        )

        // Audio-Only or Background-Audio Cinema Stage
        if (isAudioOnly || backgroundAudioMode) {
            AudioCinemaStage(
                title = mediaTitle,
                formatBadge = formatBadge,
                backgroundMode = backgroundAudioMode,
                isPlaying = isPlaying
            )
        }

        // Gesture Detection Layer (disabled cleanly during PiP or when Controls Locked)
        if (!isInPipMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(controlsLocked, player, durationMs) {
                        detectTapGestures(
                            onTap = {
                                if (controlsLocked) {
                                    controlsVisible = !controlsVisible
                                } else {
                                    controlsVisible = !controlsVisible
                                    interactionNonce++
                                }
                            },
                            onDoubleTap = { offset ->
                                if (controlsLocked || player == null) return@detectTapGestures
                                val isLeft = offset.x < size.width / 2f
                                val deltaMs = if (isLeft) -10_000L else 10_000L
                                val maxDur = player.duration.coerceAtLeast(0L)
                                val target = (player.currentPosition + deltaMs)
                                    .coerceIn(0L, if (maxDur > 0L) maxDur else Long.MAX_VALUE)
                                player.seekTo(target)
                                currentPositionMs = target
                                showToastOverlay(if (isLeft) "-10s" else "+10s")
                            }
                        )
                    }
                    .pointerInput(controlsLocked, player, aspectRatioMode) {
                        if (controlsLocked) return@pointerInput
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            val startPos = firstDown.position
                            val isLeftHalf = startPos.x < size.width / 2f

                            var mode = 0 // 0=undecided, 1=vertical, 2=horizontal, 3=pinch
                            var startBrightness = brightnessLevel
                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val startVolumeFloat = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) / maxVol.toFloat()
                            var currentVolFloat = startVolumeFloat
                            val startPlaybackMs = player?.currentPosition ?: 0L
                            var pendingSeekMs = startPlaybackMs
                            var cumulativeZoom = 1f

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) {
                                    if (mode == 2 && player != null) {
                                        player.seekTo(pendingSeekMs)
                                        currentPositionMs = pendingSeekMs
                                    }
                                    if (mode == 1 || mode == 2) {
                                        overlayKind = GestureOverlayKind.NONE
                                    }
                                    break
                                }

                                // Pinch-to-zoom with 2+ fingers
                                if (pressed.size >= 2) {
                                    mode = 3
                                    val zoomChange = event.calculateZoom()
                                    cumulativeZoom *= zoomChange
                                    if (cumulativeZoom > 1.15f && aspectRatioMode != AspectRatioMode.ZOOM) {
                                        applyAspectRatio(AspectRatioMode.ZOOM)
                                        cumulativeZoom = 1f
                                    } else if (cumulativeZoom < 0.85f && aspectRatioMode != AspectRatioMode.FIT) {
                                        applyAspectRatio(AspectRatioMode.FIT)
                                        cumulativeZoom = 1f
                                    }
                                    pressed.forEach { it.consume() }
                                    continue
                                }

                                val change = pressed.first()
                                val totalDx = change.position.x - startPos.x
                                val totalDy = change.position.y - startPos.y

                                if (mode == 0 && (abs(totalDx) > 22f || abs(totalDy) > 22f)) {
                                    mode = if (abs(totalDx) > abs(totalDy)) 2 else 1
                                }

                                when (mode) {
                                    1 -> {
                                        val deltaRatio = -totalDy / (size.height * 0.65f)
                                        if (isLeftHalf) {
                                            val next = (startBrightness + deltaRatio).coerceIn(0.02f, 1f)
                                            brightnessLevel = next
                                            activity?.window?.let { win ->
                                                val lp = win.attributes
                                                lp.screenBrightness = next
                                                win.attributes = lp
                                            }
                                            overlayKind = GestureOverlayKind.BRIGHTNESS
                                            overlayFraction = next
                                            overlayLabel = "${(next * 100).roundToInt()}%"
                                        } else {
                                            currentVolFloat = (startVolumeFloat + deltaRatio).coerceIn(0f, 1f)
                                            val targetVol = (currentVolFloat * maxVol).roundToInt().coerceIn(0, maxVol)
                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                            overlayKind = GestureOverlayKind.VOLUME
                                            overlayFraction = currentVolFloat
                                            overlayLabel = "${(currentVolFloat * 100).roundToInt()}%"
                                        }
                                        change.consume()
                                    }

                                    2 -> {
                                        if (player != null) {
                                            val totalDur = player.duration.coerceAtLeast(0L)
                                            // Full screen width swipe = +/- 90 seconds
                                            val seekDeltaMs = ((totalDx / size.width.coerceAtLeast(1)) * 90_000f).toLong()
                                            pendingSeekMs = (startPlaybackMs + seekDeltaMs)
                                                .coerceIn(0L, if (totalDur > 0L) totalDur else Long.MAX_VALUE)
                                            val sign = if (seekDeltaMs >= 0L) "+" else "-"
                                            overlayKind = GestureOverlayKind.SEEK
                                            overlayLabel = "${formatDuration(pendingSeekMs)} ($sign${formatDuration(abs(seekDeltaMs))})"
                                        }
                                        change.consume()
                                    }
                                }
                            }
                        }
                    }
            )
        }

        // Buffering Indicator
        if (isBuffering && playbackError == null && !isInPipMode) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Playback Error Recovery Overlay
        if (playbackError != null && !isInPipMode) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "Unable to Play Media",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = playbackError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = {
                            playbackError = null
                            player?.prepare()
                            player?.play()
                        }) {
                            Text("Retry")
                        }
                        Button(onClick = onBack) {
                            Text(stringResource(R.string.player_back))
                        }
                    }
                }
            }
        }

        // Gesture Feedback HUD (Brightness / Volume / Seek / Toast)
        if (!isInPipMode && overlayKind != GestureOverlayKind.NONE) {
            GestureFeedbackHud(
                kind = overlayKind,
                fraction = overlayFraction,
                label = overlayLabel,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Full Cinema Controls HUD (hidden in PiP)
        if (!isInPipMode) {
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                if (controlsLocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(20.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    controlsLocked = false
                                    interactionNonce++
                                }
                                .testTag("unlock_controls_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = PlayerIcons.Lock,
                                    contentDescription = "Unlock controls",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Unlock",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                } else {
                    PlayerControlsOverlay(
                        title = mediaTitle,
                        formatBadge = formatBadge,
                        isPlaying = isPlaying,
                        currentPositionMs = if (isScrubbingSlider) sliderPreviewMs else currentPositionMs,
                        durationMs = durationMs,
                        playbackSpeed = playbackSpeed,
                        aspectRatioMode = aspectRatioMode,
                        backgroundAudioMode = backgroundAudioMode,
                        onBack = onBack,
                        onTogglePlayPause = {
                            if (player != null) {
                                if (player.isPlaying) player.pause() else player.play()
                            }
                            interactionNonce++
                        },
                        onRewind10 = {
                            player?.let { p ->
                                val target = (p.currentPosition - 10_000L).coerceAtLeast(0L)
                                p.seekTo(target)
                                currentPositionMs = target
                            }
                            interactionNonce++
                        },
                        onForward10 = {
                            player?.let { p ->
                                val maxDur = p.duration.coerceAtLeast(0L)
                                val target = (p.currentPosition + 10_000L)
                                    .coerceIn(0L, if (maxDur > 0L) maxDur else Long.MAX_VALUE)
                                p.seekTo(target)
                                currentPositionMs = target
                            }
                            interactionNonce++
                        },
                        onScrubStart = { pos ->
                            isScrubbingSlider = true
                            sliderPreviewMs = pos
                            interactionNonce++
                        },
                        onScrubEnd = { pos ->
                            isScrubbingSlider = false
                            player?.seekTo(pos)
                            currentPositionMs = pos
                            interactionNonce++
                        },
                        onLockControls = { controlsLocked = true },
                        onToggleBackgroundAudio = {
                            onToggleBackgroundAudio()
                            interactionNonce++
                        },
                        onEnterPip = onEnterPip,
                        onToggleOrientation = {
                            onToggleOrientation()
                            interactionNonce++
                        },
                        onOpenAudioTracks = {
                            showAudioDialog = true
                            interactionNonce++
                        },
                        onOpenSubtitles = {
                            showSubtitleDialog = true
                            interactionNonce++
                        },
                        onOpenSpeed = {
                            showSpeedDialog = true
                            interactionNonce++
                        },
                        onCycleAspectRatio = {
                            showAspectDialog = true
                            interactionNonce++
                        },
                        playPauseFocusRequester = playPauseFocusRequester
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioCinemaStage(
    title: String,
    formatBadge: String,
    backgroundMode: Boolean,
    isPlaying: Boolean
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1F170B),
                        Color(0xFF0A0D16),
                        Color(0xFF050608)
                    )
                )
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (isPlaying) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = if (backgroundMode) PlayerIcons.Headphones else PlayerIcons.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
            }

            Text(
                text = if (backgroundMode) "BACKGROUND AUDIO ACTIVE" else "UNIVERSAL AUDIO ENGINE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "$formatBadge • Media3 + FFmpeg Audio Decoder",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GestureFeedbackHud(
    kind: GestureOverlayKind,
    fraction: Float,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Black.copy(alpha = 0.76f),
        modifier = modifier.border(
            1.dp,
            Color.White.copy(alpha = 0.16f),
            RoundedCornerShape(18.dp)
        )
    ) {
        when (kind) {
            GestureOverlayKind.BRIGHTNESS, GestureOverlayKind.VOLUME -> {
                val icon = when {
                    kind == GestureOverlayKind.BRIGHTNESS -> PlayerIcons.Brightness
                    fraction <= 0.01f -> PlayerIcons.VolumeOff
                    else -> PlayerIcons.VolumeUp
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (kind == GestureOverlayKind.BRIGHTNESS) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        },
                        modifier = Modifier.size(24.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(
                                    if (kind == GestureOverlayKind.BRIGHTNESS) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    }
                                )
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }

            GestureOverlayKind.SEEK, GestureOverlayKind.TOAST -> {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }

            GestureOverlayKind.NONE -> Unit
        }
    }
}

@Composable
private fun PlayerControlsOverlay(
    title: String,
    formatBadge: String,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    aspectRatioMode: AspectRatioMode,
    backgroundAudioMode: Boolean,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onRewind10: () -> Unit,
    onForward10: () -> Unit,
    onScrubStart: (Long) -> Unit,
    onScrubEnd: (Long) -> Unit,
    onLockControls: () -> Unit,
    onToggleBackgroundAudio: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleOrientation: () -> Unit,
    onOpenAudioTracks: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenSpeed: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    playPauseFocusRequester: FocusRequester
) {
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.78f),
                        Color.Transparent,
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.85f)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // Top HUD Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("player_back_button")
            ) {
                Icon(
                    imageVector = PlayerIcons.ArrowBack,
                    contentDescription = stringResource(R.string.player_back),
                    tint = Color.White
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$formatBadge • ${stringResource(R.string.player_ffmpeg_badge)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            IconButton(
                onClick = onToggleBackgroundAudio,
                modifier = Modifier.testTag("player_bg_audio_button")
            ) {
                Icon(
                    imageVector = PlayerIcons.Headphones,
                    contentDescription = stringResource(R.string.player_background_audio),
                    tint = if (backgroundAudioMode) MaterialTheme.colorScheme.primary else Color.White
                )
            }

            IconButton(
                onClick = onEnterPip,
                modifier = Modifier.testTag("player_pip_button")
            ) {
                Icon(
                    imageVector = PlayerIcons.PictureInPicture,
                    contentDescription = stringResource(R.string.player_pip),
                    tint = Color.White
                )
            }

            IconButton(
                onClick = onToggleOrientation,
                modifier = Modifier.testTag("player_rotate_button")
            ) {
                Icon(
                    imageVector = PlayerIcons.RotateScreen,
                    contentDescription = stringResource(R.string.player_rotate),
                    tint = Color.White
                )
            }
        }

        // Center Transport Row
        Box(modifier = Modifier.fillMaxWidth()) {
            IconButton(
                onClick = onLockControls,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .testTag("player_lock_button")
            ) {
                Icon(
                    imageVector = PlayerIcons.Unlock,
                    contentDescription = "Lock controls",
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(26.dp),
                modifier = Modifier.align(Alignment.Center)
            ) {
                IconButton(
                    onClick = onRewind10,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .testTag("player_rewind_button")
                ) {
                    Icon(
                        imageVector = PlayerIcons.Rewind10,
                        contentDescription = stringResource(R.string.player_rewind_10),
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(70.dp)
                        .focusRequester(playPauseFocusRequester)
                        .tvFocusableSurface(
                            shape = CircleShape,
                            focusedScale = 1.08f
                        )
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("player_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) PlayerIcons.Pause else PlayerIcons.Play,
                        contentDescription = stringResource(R.string.player_play_pause),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                IconButton(
                    onClick = onForward10,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .testTag("player_forward_button")
                ) {
                    Icon(
                        imageVector = PlayerIcons.Forward10,
                        contentDescription = stringResource(R.string.player_forward_10),
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        // Bottom Timeline & Track/Speed/Aspect Bar
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = formatDuration(currentPositionMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )

                val sliderMax = durationMs.coerceAtLeast(1L).toFloat()
                Slider(
                    value = currentPositionMs.toFloat().coerceIn(0f, sliderMax),
                    onValueChange = { value -> onScrubStart(value.toLong()) },
                    onValueChangeFinished = { onScrubEnd(currentPositionMs) },
                    valueRange = 0f..sliderMax,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .testTag("player_seek_slider")
                )

                Text(
                    text = if (durationMs > 0L) formatDuration(durationMs) else "LIVE",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (durationMs > 0L) Color.White else MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                PlayerActionChip(
                    icon = PlayerIcons.AudioTrack,
                    label = "Audio",
                    onClick = onOpenAudioTracks,
                    modifier = Modifier.testTag("player_audio_tracks_button")
                )
                PlayerActionChip(
                    icon = PlayerIcons.Subtitles,
                    label = "Subtitles",
                    onClick = onOpenSubtitles,
                    modifier = Modifier.testTag("player_subtitles_button")
                )
                PlayerActionChip(
                    icon = PlayerIcons.Speed,
                    label = String.format(Locale.US, "%.2gx", playbackSpeed),
                    onClick = onOpenSpeed,
                    modifier = Modifier.testTag("player_speed_button")
                )
                PlayerActionChip(
                    icon = PlayerIcons.AspectRatio,
                    label = aspectRatioMode.label,
                    onClick = onCycleAspectRatio,
                    modifier = Modifier.testTag("player_aspect_ratio_button")
                )
            }
        }
    }
}

@Composable
private fun PlayerActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .tvFocusableSurface(
                shape = RoundedCornerShape(12.dp),
                focusedScale = 1.06f,
                onClick = onClick
            )
            .background(Color.White.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White
        )
    }
}

@OptIn(UnstableApi::class)
private fun extractTracks(tracks: Tracks, trackType: Int): List<TrackOption> {
    val options = mutableListOf<TrackOption>()
    var counter = 1
    tracks.groups.forEachIndexed { groupIdx, group ->
        if (group.type == trackType) {
            for (trackIdx in 0 until group.length) {
                val format = group.getTrackFormat(trackIdx)
                val lang = format.language?.takeIf { it.isNotBlank() && it != "und" }
                    ?.let { Locale(it).displayLanguage }
                val rawLabel = format.label?.takeIf { it.isNotBlank() }
                val title = rawLabel ?: lang ?: "Track $counter"
                val codec = format.sampleMimeType
                    ?.substringAfter('/')
                    ?.uppercase(Locale.US)
                    .orEmpty()
                val channels = when (format.channelCount) {
                    1 -> "Mono"
                    2 -> "Stereo"
                    6 -> "5.1"
                    8 -> "7.1"
                    in 3..16 -> "${format.channelCount}ch"
                    else -> ""
                }
                val subtitle = listOfNotNull(
                    codec.takeIf { it.isNotBlank() },
                    channels.takeIf { it.isNotBlank() },
                    if (format.sampleRate > 0) "${format.sampleRate / 1000} kHz" else null
                ).joinToString(" • ")

                options.add(
                    TrackOption(
                        groupIndex = groupIdx,
                        trackIndex = trackIdx,
                        label = title,
                        subtitle = subtitle,
                        isSelected = group.isTrackSelected(trackIdx)
                    )
                )
                counter++
            }
        }
    }
    return options
}
