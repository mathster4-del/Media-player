package com.universal.player

import android.app.PictureInPictureParams
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.ui.theme.OmniPlayTheme
import com.google.common.util.concurrent.ListenableFuture
import com.universal.player.data.LocalMediaScanner
import com.universal.player.data.RecentMediaRepository
import com.universal.player.data.extractExtension
import com.universal.player.data.inferFormatBadge
import kotlinx.coroutines.launch
import java.util.Locale

class PlayerActivity : ComponentActivity() {

    companion object {
        private const val EXTRA_MEDIA_URI = "extra_media_uri"
        private const val EXTRA_MEDIA_TITLE = "extra_media_title"
        private const val EXTRA_MEDIA_MIME = "extra_media_mime"
        private const val EXTRA_IS_AUDIO = "extra_is_audio"

        fun createLaunchIntent(
            context: Context,
            mediaUri: Uri,
            title: String,
            mimeType: String = "",
            isAudio: Boolean = false
        ): Intent {
            return Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_MEDIA_URI, mediaUri.toString())
                putExtra(EXTRA_MEDIA_TITLE, title)
                putExtra(EXTRA_MEDIA_MIME, mimeType)
                putExtra(EXTRA_IS_AUDIO, isAudio)
            }
        }
    }

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController by mutableStateOf<MediaController?>(null)
    private var currentUri by mutableStateOf<Uri?>(null)
    private var currentTitle by mutableStateOf("OmniPlay")
    private var currentMime by mutableStateOf("")
    private var currentFormatBadge by mutableStateOf("MEDIA")
    private var isAudioOnly by mutableStateOf(false)
    private var isInPip by mutableStateOf(false)
    private var videoWidth = 16
    private var videoHeight = 9

    private lateinit var repository: RecentMediaRepository
    private lateinit var scanner: LocalMediaScanner

    private val subtitlePickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { subtitleUri: Uri? ->
        if (subtitleUri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    subtitleUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            attachExternalSubtitle(subtitleUri)
        }
    }

    private val videoSizeListener = object : Player.Listener {
        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                videoWidth = videoSize.width
                videoHeight = videoSize.height
                updatePipAutoEnterParams()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveSystemBars()

        repository = RecentMediaRepository(applicationContext)
        scanner = LocalMediaScanner(applicationContext)

        parseIncomingIntent(intent)
        connectPlaybackService()

        setContent {
            OmniPlayTheme {
                val bgAudioMode by PlaybackService.backgroundAudioEnabled.collectAsStateWithLifecycle()

                PlayerScreen(
                    player = mediaController,
                    mediaTitle = currentTitle,
                    formatBadge = currentFormatBadge,
                    isAudioOnly = isAudioOnly,
                    isInPipMode = isInPip,
                    backgroundAudioMode = bgAudioMode,
                    onToggleBackgroundAudio = {
                        val next = !bgAudioMode
                        PlaybackService.setBackgroundAudioEnabled(next)
                        updatePipAutoEnterParams()
                    },
                    onEnterPip = { enterPipIfSupported() },
                    onToggleOrientation = { toggleScreenOrientation() },
                    onPickExternalSubtitle = {
                        subtitlePickerLauncher.launch(
                            arrayOf(
                                "application/x-subrip",
                                "text/vtt",
                                "text/x-ssa",
                                "text/plain",
                                "*/*"
                            )
                        )
                    },
                    onBack = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIncomingIntent(intent)
        mediaController?.let { loadCurrentMediaIntoController(it) }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val controller = mediaController
        val shouldPip = controller != null &&
            controller.isPlaying &&
            !isAudioOnly &&
            !PlaybackService.backgroundAudioEnabled.value
        if (shouldPip && Build.VERSION.SDK_INT in Build.VERSION_CODES.O until Build.VERSION_CODES.S) {
            enterPipIfSupported()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPip = isInPictureInPictureMode
        if (!isInPictureInPictureMode) {
            configureImmersiveSystemBars()
        }
    }

    override fun onPause() {
        super.onPause()
        saveCurrentPlaybackPosition()
    }

    override fun onStop() {
        super.onStop()
        saveCurrentPlaybackPosition()
        val keepPlayingInBackground = isInPip || isAudioOnly || PlaybackService.backgroundAudioEnabled.value
        if (!keepPlayingInBackground) {
            mediaController?.pause()
        }
    }

    override fun onDestroy() {
        mediaController?.removeListener(videoSizeListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        super.onDestroy()
    }

    private fun parseIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val uri: Uri? = when {
            intent.action == Intent.ACTION_VIEW && intent.data != null -> intent.data
            intent.hasExtra(EXTRA_MEDIA_URI) -> intent.getStringExtra(EXTRA_MEDIA_URI)?.let(Uri::parse)
            else -> null
        }

        if (uri != null) {
            val explicitTitle = intent.getStringExtra(EXTRA_MEDIA_TITLE)
            val explicitMime = intent.getStringExtra(EXTRA_MEDIA_MIME) ?: intent.type
            val resolved = scanner.resolveUriMetadata(uri, explicitTitle, explicitMime)

            currentUri = uri
            currentTitle = resolved.title
            currentMime = resolved.mimeType
            isAudioOnly = intent.getBooleanExtra(EXTRA_IS_AUDIO, resolved.isAudio)
            currentFormatBadge = inferFormatBadge(
                uri = resolved.uri,
                title = resolved.title,
                mimeType = resolved.mimeType,
                isStream = resolved.isStream
            )

            // Automatically enable background audio mode for pure audio files
            if (isAudioOnly) {
                PlaybackService.setBackgroundAudioEnabled(true)
            }

            lifecycleScope.launch {
                repository.recordPlayback(resolved)
            }
        }
    }

    private fun connectPlaybackService() {
        val sessionToken = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(videoSizeListener)
                    if (currentUri != null) {
                        loadCurrentMediaIntoController(controller)
                    } else if (controller.currentMediaItem != null) {
                        val existing = controller.currentMediaItem
                        currentUri = existing?.localConfiguration?.uri
                        currentTitle = existing?.mediaMetadata?.title?.toString() ?: "Now Playing"
                        currentFormatBadge = inferFormatBadge(
                            uri = currentUri?.toString().orEmpty(),
                            title = currentTitle,
                            mimeType = existing?.localConfiguration?.mimeType.orEmpty(),
                            isStream = currentUri?.scheme?.startsWith("http") == true
                        )
                    }
                    updatePipAutoEnterParams()
                }
            },
            ContextCompat.getMainExecutor(this)
        )
    }

    private fun loadCurrentMediaIntoController(controller: MediaController) {
        val uri = currentUri ?: return
        val currentlyPlayingUri = controller.currentMediaItem?.localConfiguration?.uri
        if (currentlyPlayingUri == uri && controller.playbackState != Player.STATE_IDLE) {
            if (!controller.isPlaying) controller.play()
            return
        }

        lifecycleScope.launch {
            val resumePos = repository.getSavedPosition(uri.toString())
            val mediaItem = buildMediaItem(uri = uri, title = currentTitle, mime = currentMime)
            controller.setMediaItem(mediaItem, resumePos)
            controller.prepare()
            controller.play()
        }
    }

    private fun buildMediaItem(
        uri: Uri,
        title: String,
        mime: String,
        subtitleConfigs: List<MediaItem.SubtitleConfiguration> = emptyList()
    ): MediaItem {
        val builder = MediaItem.Builder()
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist("OmniPlay")
                    .build()
            )

        val lowerUri = uri.toString().lowercase(Locale.US)
        val effectiveMime = when {
            lowerUri.contains(".m3u8") -> MimeTypes.APPLICATION_M3U8
            lowerUri.contains(".mpd") -> MimeTypes.APPLICATION_MPD
            lowerUri.startsWith("rtsp://") || lowerUri.startsWith("rtsps://") -> MimeTypes.APPLICATION_RTSP
            mime.isNotBlank() && mime != "*/*" && mime != "application/octet-stream" -> mime
            else -> null
        }
        if (effectiveMime != null) {
            builder.setMimeType(effectiveMime)
        }
        if (subtitleConfigs.isNotEmpty()) {
            builder.setSubtitleConfigurations(subtitleConfigs)
        }
        return builder.build()
    }

    private fun attachExternalSubtitle(subtitleUri: Uri) {
        val controller = mediaController ?: return
        val uri = currentUri ?: return
        val resumePos = controller.currentPosition.coerceAtLeast(0L)
        val wasPlaying = controller.isPlaying

        val subMeta = scanner.resolveUriMetadata(subtitleUri)
        val ext = extractExtension(subMeta.title).lowercase(Locale.US)
        val subMime = when (ext) {
            "vtt" -> MimeTypes.TEXT_VTT
            "ass", "ssa" -> MimeTypes.TEXT_SSA
            "ttml", "xml" -> MimeTypes.APPLICATION_TTML
            else -> MimeTypes.APPLICATION_SUBRIP
        }

        val subConfig = MediaItem.SubtitleConfiguration.Builder(subtitleUri)
            .setMimeType(subMime)
            .setLabel(subMeta.title)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()

        val updatedItem = buildMediaItem(
            uri = uri,
            title = currentTitle,
            mime = currentMime,
            subtitleConfigs = listOf(subConfig)
        )

        controller.trackSelectionParameters = controller.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .build()
        controller.setMediaItem(updatedItem, resumePos)
        controller.prepare()
        if (wasPlaying) controller.play()
    }

    private fun saveCurrentPlaybackPosition() {
        val controller = mediaController ?: return
        val uriString = currentUri?.toString() ?: return
        val pos = controller.currentPosition.coerceAtLeast(0L)
        val dur = controller.duration.coerceAtLeast(0L)
        lifecycleScope.launch {
            repository.updatePosition(uriString, pos, dur)
        }
    }

    private fun buildPipParams(): PictureInPictureParams? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val ratio = computeSafeAspectRatio(videoWidth, videoHeight)
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(ratio)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val autoEnter = !isAudioOnly && !PlaybackService.backgroundAudioEnabled.value
            builder.setAutoEnterEnabled(autoEnter)
            builder.setSeamlessResizeEnabled(true)
        }
        return builder.build()
    }

    private fun updatePipAutoEnterParams() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            buildPipParams()?.let { params ->
                runCatching { setPictureInPictureParams(params) }
            }
        }
    }

    private fun enterPipIfSupported() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            buildPipParams()?.let { params ->
                runCatching { enterPictureInPictureMode(params) }
            }
        }
    }

    private fun computeSafeAspectRatio(width: Int, height: Int): Rational {
        if (width <= 0 || height <= 0) return Rational(16, 9)
        val raw = width.toFloat() / height.toFloat()
        // Android PiP enforces aspect ratios between 1:2.39 and 2.39:1
        return when {
            raw < 0.45f -> Rational(9, 20)
            raw > 2.35f -> Rational(235, 100)
            else -> Rational(width, height)
        }
    }

    private fun toggleScreenOrientation() {
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        requestedOrientation = if (isLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    private fun configureImmersiveSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
    }
}
