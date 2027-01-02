package com.cinefin.mobile.ui.screens

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.util.TypedValue
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.ViewList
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.onPreviewKeyEvent
import android.view.KeyEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.cinefin.mobile.data.api.JellyfinRepository
import com.cinefin.mobile.data.api.PlaybackPlan
import com.cinefin.mobile.data.local.SessionState
import com.cinefin.mobile.data.model.BaseItemDto
import com.cinefin.mobile.data.model.MediaSegmentDto
import com.cinefin.mobile.ui.components.CinefinButton
import com.cinefin.mobile.ui.components.CinefinFilmReelLoader
import com.cinefin.mobile.ui.components.EyebrowText
import com.cinefin.mobile.ui.components.MobileChip
import com.cinefin.mobile.ui.i18n.LocalStrings
import com.cinefin.mobile.ui.theme.CinefinColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun MobilePlayerScreen(
    item: BaseItemDto,
    repository: JellyfinRepository,
    session: SessionState,
    mediaSourceId: String?,
    preferSubtitles: Boolean,
    fromStart: Boolean,
    onSubtitleSizeChange: (Float) -> Unit = {},
    onAspectModeChange: (String) -> Unit = {},
    onExit: () -> Unit,
    onOpenSeries: (String) -> Unit = {},
    onOpenPerson: (String, String) -> Unit = { _, _ -> },
    onPlayNext: (BaseItemDto) -> Unit
) {
    val s = LocalStrings.current
    val ctx = LocalContext.current
    val activity = ctx as? Activity
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var plan by remember { mutableStateOf<PlaybackPlan?>(null) }
    var loading by remember { mutableStateOf(true) }
    var buffering by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var forceTranscode by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var posMs by remember { mutableLongStateOf(0L) }
    var durMs by remember { mutableLongStateOf((item.runTimeTicks ?: 0L) / 10_000L) }
    var hudVisible by remember { mutableStateOf(true) }
    var showDiag by remember { mutableStateOf(false) }
    var openPanel by remember { mutableStateOf<String?>(null) } // audio | subs | chapters | sleep
    var speed by remember { mutableFloatStateOf(1f) }
    var subtitleSizeSp by remember(session.subtitleSizeSp) { mutableFloatStateOf(session.subtitleSizeSp.coerceIn(14f, 36f)) }
    var subtitlePosition by remember(session.subtitlePosition) { mutableStateOf(session.subtitlePosition) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPosMs by remember { mutableLongStateOf(0L) }
    var remoteSubResults by remember { mutableStateOf<List<com.cinefin.mobile.data.model.RemoteSubtitleInfo>>(emptyList()) }
    var remoteSubStatus by remember { mutableStateOf<String?>(null) }
    var isSearchingRemoteSubs by remember { mutableStateOf(false) }
    var detailMeta by remember(item.id) { mutableStateOf(item) }
    LaunchedEffect(item.id) {
        repository.getItemDetail(item.id).getOrNull()?.let { detailMeta = it }
    }
    var aspectMode by remember(session.aspectMode) { mutableStateOf(session.aspectMode) }
    var hasStopped by remember { mutableStateOf(false) }
    var appliedInitialSub by remember { mutableStateOf(false) }
    var sleepLabel by remember { mutableStateOf("Off") }
    var sleepEndAtMs by remember { mutableLongStateOf(0L) }
    var sleepOnEnd by remember { mutableStateOf(false) }
    var segments by remember { mutableStateOf<List<MediaSegmentDto>>(emptyList()) }
    var nextEpisode by remember { mutableStateOf<BaseItemDto?>(null) }
    var showNextCountdown by remember { mutableStateOf(false) }
    var countdownSec by remember { mutableIntStateOf(10) }
    var seekFeedback by remember { mutableStateOf<String?>(null) }
    var gestureFeedback by remember { mutableStateOf<String?>(null) }
    var gestureIsBrightness by remember { mutableStateOf(false) }
    var nextCountdownDismissed by remember { mutableStateOf(false) }
    var trackVersion by remember { mutableIntStateOf(0) }
    var isLandscape by remember { mutableStateOf(true) }

    val startTicks = if (fromStart) 0L else (item.userData?.playbackPositionTicks ?: 0L)

    // Keep screen on + immersive fullscreen + landscape default for video
    DisposableEffect(Unit) {
        val win = activity?.window
        win?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val insets = win?.let { WindowCompat.getInsetsController(it, it.decorView) }
        insets?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insets?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            win?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = prevOrientation
            insets?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    val player = remember {
        val httpFactory = DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true)
        val dataSourceFactory = DefaultDataSource.Factory(ctx, httpFactory)
        val renderersFactory = DefaultRenderersFactory(ctx)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
        ExoPlayer.Builder(ctx, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
            .apply { playWhenReady = true }
    }

    // Stop playback completely when leaving app (OS Home / app switcher)
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !hasStopped) {
                hasStopped = true
                val posTicks = player.currentPosition.coerceAtLeast(0L) * 10_000L
                player.playWhenReady = false
                player.pause()
                player.stop()
                player.clearMediaItems()
                plan?.let { p ->
                    CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                        runCatching { repository.reportPlaybackStopped(p, item.id, posTicks) }
                    }
                }
                onExit()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Optional night dialogue boost
    DisposableEffect(player, session.audioNightMode) {
        var enhancer: LoudnessEnhancer? = null
        val attach = {
            if (session.audioNightMode && player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                runCatching {
                    enhancer?.release()
                    enhancer = LoudnessEnhancer(player.audioSessionId).apply {
                        setTargetGain(450)
                        enabled = true
                    }
                }
            }
        }
        attach()
        val listener = object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) = attach()
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            runCatching { enhancer?.release() }
        }
    }

    // Unified Back handler: close panel -> diagnostics -> next countdown -> HUD -> exit
    fun handleBack() {
        when {
            openPanel != null -> openPanel = null
            showDiag -> showDiag = false
            showNextCountdown -> showNextCountdown = false
            hudVisible -> hudVisible = false
            else -> onExit()
        }
    }
    BackHandler { handleBack() }

    // Fetch playback plan & optional VLC launch
    LaunchedEffect(item.id, mediaSourceId, forceTranscode) {
        loading = true
        errorMsg = null
        val res = repository.buildPlaybackPlan(
            itemId = item.id,
            startPositionTicks = startTicks,
            forceTranscode = forceTranscode,
            preferredMediaSourceId = mediaSourceId
        )
        res.onSuccess { p ->
            plan = p
            if (session.useExternalVlc) {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(p.streamUrl), "video/*")
                    setPackage("org.videolan.vlc")
                    putExtra("title", item.name)
                }
                val launched = runCatching { ctx.startActivity(intent) }.isSuccess
                if (launched) {
                    onExit()
                    return@onSuccess
                } else {
                    Toast.makeText(ctx, if (s.isEnglish) "VLC not installed, using built-in player" else "VLC no instalado, usando reproductor integrado", Toast.LENGTH_SHORT).show()
                }
            }

            val subs = p.externalSubtitles.map { ext ->
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(ext.url))
                    .setMimeType(ext.mimeType)
                    .setLanguage(ext.language)
                    .setLabel(ext.label)
                    .build()
            }
            val mediaItem = MediaItem.Builder()
                .setUri(p.streamUrl)
                .setSubtitleConfigurations(subs)
                .build()

            val httpFactory = DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true)
            val dataSourceFactory = DefaultDataSource.Factory(ctx, httpFactory)
            if (p.isHls) {
                player.setMediaSource(HlsMediaSource.Factory(dataSourceFactory).createMediaSource(mediaItem))
            } else {
                player.setMediaItem(mediaItem)
            }
            player.prepare()
            if (!p.isHls && startTicks > 50_000_000L) {
                player.seekTo(startTicks / 10_000L)
            }
            repository.reportPlaybackStart(p, item.id, startTicks)
            loading = false
        }.onFailure {
            errorMsg = it.message ?: "Error de reproducción"
            loading = false
        }
    }

    // Segments & Next Episode
    LaunchedEffect(item.id) {
        segments = repository.getMediaSegments(item.id)
        if (item.type == "Episode" && !item.seriesId.isNullOrBlank()) {
            nextEpisode = repository.getNextEpisode(item.seriesId, item.id)
        }
    }

    // Player listener & disposal (+ SyncPlay bidirectional sync)
    DisposableEffect(player) {
        var applyingRemoteSync = false
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        if (MobileSyncPlayState.activeGroup.value != null) {
            val ses = repository.session
            MobileSyncPlayState.connectSocket(ses.serverUrl, ses.accessToken, ses.deviceId)
        }
        MobileSyncPlayState.remoteCommandHandler = { cmd, ticks ->
            mainHandler.post {
                applyingRemoteSync = true
                when (cmd) {
                    "Pause" -> player.pause()
                    "Unpause", "Play" -> player.play()
                    "Seek" -> if (ticks != null) player.seekTo(ticks / 10_000L)
                    "Stop" -> onExit()
                }
                mainHandler.postDelayed({ applyingRemoteSync = false }, 250L)
            }
        }
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) hudVisible = true
                if (!applyingRemoteSync && MobileSyncPlayState.activeGroup.value != null) {
                    scope.launch {
                        if (playing) repository.syncPlayUnpause() else repository.syncPlayPause()
                    }
                }
            }
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK &&
                    !applyingRemoteSync &&
                    MobileSyncPlayState.activeGroup.value != null
                ) {
                    val ticks = newPosition.positionMs.coerceAtLeast(0L) * 10_000L
                    scope.launch { repository.syncPlaySeek(ticks) }
                }
            }
            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY && player.duration > 0) durMs = player.duration
                if (state == Player.STATE_ENDED) {
                    if (sleepOnEnd) onExit()
                    else if (nextEpisode != null) { showNextCountdown = true; countdownSec = 10 }
                    else onExit()
                }
            }
            override fun onTracksChanged(tracks: Tracks) {
                trackVersion++
                // Default subtitle behavior when playWithSubs clicked: always prefer COMPLETE (non-forced) tracks
                if (preferSubtitles && !appliedInitialSub) {
                    val candidates = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                        .flatMap { g -> (0 until g.length).map { i -> g to i } }
                    if (candidates.isNotEmpty()) {
                        appliedInitialSub = true
                        val pref = session.preferredSubtitleLang.lowercase().take(2)
                        val isForced: (androidx.media3.common.Format) -> Boolean = { f ->
                            val lbl = (f.label ?: "").lowercase()
                            (f.selectionFlags and C.SELECTION_FLAG_FORCED) != 0 ||
                                lbl.contains("forced") || lbl.contains("forzad") || lbl.contains("signs") || lbl.contains("songs") ||
                                lbl.contains("carteles") || lbl.contains("letreros")
                        }
                        val matchesLang: (androidx.media3.common.Format, String) -> Boolean = { f, code ->
                            val fl = (f.language ?: "").lowercase()
                            val lbl = (f.label ?: "").lowercase()
                            when (code) {
                                "es", "sp" -> fl.startsWith("es") || fl.startsWith("sp") || lbl.contains("español") || lbl.contains("spanish") || lbl.contains("castellano") || lbl.contains("latino")
                                else -> fl.startsWith(code)
                            }
                        }
                        val full = candidates.filterNot { (g, i) -> isForced(g.getTrackFormat(i)) }
                        val chosen = full.firstOrNull { (g, i) -> matchesLang(g.getTrackFormat(i), pref) }
                            ?: full.firstOrNull { (g, i) -> matchesLang(g.getTrackFormat(i), "es") }
                            ?: full.firstOrNull()
                            ?: candidates.firstOrNull { (g, i) -> matchesLang(g.getTrackFormat(i), pref) }
                            ?: candidates.firstOrNull()
                        if (chosen != null) {
                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                .setOverrideForType(TrackSelectionOverride(chosen.first.mediaTrackGroup, chosen.second))
                                .build()
                        }
                    }
                } else if (!preferSubtitles && !fromStart && !appliedInitialSub) {
                    val savedPref = repository.prefs.getJellyfinTrackPref(item.id, item.seriesId)
                    if (savedPref != null) {
                        val aGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                        val tGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                        if (aGroups.isNotEmpty() || tGroups.isNotEmpty()) {
                            appliedInitialSub = true
                            val builder = player.trackSelectionParameters.buildUpon()
                            val aCand = aGroups.flatMap { g -> (0 until g.length).map { i -> g to i } }
                            val savedAudio = aCand.firstOrNull { (g, i) ->
                                val f = g.getTrackFormat(i)
                                val lbl = listOfNotNull(f.language?.uppercase(), f.label).joinToString(" · ").ifBlank { "Track ${i + 1}" }
                                savedPref.audioLabel != null && lbl == savedPref.audioLabel
                            } ?: aCand.firstOrNull { (g, i) ->
                                savedPref.audioLang != null && g.getTrackFormat(i).language?.lowercase()?.startsWith(savedPref.audioLang.lowercase().take(2)) == true
                            }
                            if (savedAudio != null) {
                                builder.setOverrideForType(TrackSelectionOverride(savedAudio.first.mediaTrackGroup, savedAudio.second))
                            }
                            if (savedPref.subDisabled) {
                                builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            } else {
                                val tCand = tGroups.flatMap { g -> (0 until g.length).map { i -> g to i } }
                                val savedSub = tCand.firstOrNull { (g, i) ->
                                    val f = g.getTrackFormat(i)
                                    val lbl = listOfNotNull(f.language?.uppercase(), f.label).joinToString(" · ").ifBlank { "Sub ${i + 1}" }
                                    savedPref.subLabel != null && lbl == savedPref.subLabel
                                } ?: tCand.firstOrNull { (g, i) ->
                                    savedPref.subLang != null && g.getTrackFormat(i).language?.lowercase()?.startsWith(savedPref.subLang.lowercase().take(2)) == true
                                }
                                if (savedSub != null) {
                                    builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                    builder.setOverrideForType(TrackSelectionOverride(savedSub.first.mediaTrackGroup, savedSub.second))
                                }
                            }
                            player.trackSelectionParameters = builder.build()
                        }
                    }
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                if (!forceTranscode) {
                    forceTranscode = true
                } else {
                    errorMsg = error.localizedMessage ?: "Error"
                }
            }
        }
        player.addListener(listener)
        onDispose {
            MobileSyncPlayState.remoteCommandHandler = null
            if (!hasStopped) {
                hasStopped = true
                val posTicks = player.currentPosition * 10_000L
                plan?.let { p ->
                    CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                        runCatching { repository.reportPlaybackStopped(p, item.id, posTicks) }
                    }
                }
            }
            player.removeListener(listener)
            player.release()
        }
    }

    // Progress polling & sleep timer
    LaunchedEffect(player, plan) {
        var tick = 0
        while (true) {
            delay(500)
            posMs = player.currentPosition.coerceAtLeast(0L)
            if (player.duration > 0) durMs = player.duration
            tick++
            if (tick % 30 == 0 && plan != null) {
                repository.reportPlaybackProgress(plan!!, item.id, posMs * 10_000L, !isPlaying)
            }
            if (sleepEndAtMs > 0 && System.currentTimeMillis() >= sleepEndAtMs) {
                sleepEndAtMs = 0L
                sleepLabel = "Off"
                player.pause()
            }
        }
    }

    // Auto-hide HUD
    LaunchedEffect(hudVisible, isPlaying, openPanel, showDiag) {
        if (hudVisible && isPlaying && openPanel == null && !showDiag) {
            delay(4500)
            hudVisible = false
        }
    }

    // Clear double-tap seek & gesture indicators
    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            delay(750)
            seekFeedback = null
        }
    }
    LaunchedEffect(gestureFeedback) {
        if (gestureFeedback != null) {
            delay(900)
            gestureFeedback = null
        }
    }

    // #7 Customizable credits countdown trigger
    val creditsLeadMs = session.creditsCountdownSeconds.coerceAtLeast(0) * 1000L
    LaunchedEffect(posMs, durMs, nextEpisode, nextCountdownDismissed, creditsLeadMs) {
        if (creditsLeadMs > 0L && nextEpisode != null && !nextCountdownDismissed && !showNextCountdown && durMs > 60_000L && durMs - posMs in 1_000L..creditsLeadMs) {
            countdownSec = 10
            showNextCountdown = true
        }
    }

    // Next episode countdown
    LaunchedEffect(showNextCountdown) {
        if (!showNextCountdown) return@LaunchedEffect
        while (countdownSec > 0 && showNextCountdown) {
            delay(1000)
            countdownSec--
        }
        if (showNextCountdown) nextEpisode?.let(onPlayNext)
    }

    val activeSegment = segments.firstOrNull {
        val start = it.startTicks / 10_000L
        val end = it.endTicks / 10_000L
        posMs in start..end && it.type in setOf("Intro", "Recap", "Outro")
    }

    val rootFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { rootFocus.requestFocus() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.nativeKeyEvent.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                when (ev.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND -> {
                        val jump = if (ev.nativeKeyEvent.repeatCount >= 6) 60_000L else 15_000L
                        val target = (player.currentPosition - jump).coerceAtLeast(0L)
                        player.seekTo(target)
                        posMs = target
                        seekFeedback = "-${jump / 1000}s"
                        hudVisible = true
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                        val jump = if (ev.nativeKeyEvent.repeatCount >= 6) 60_000L else 30_000L
                        val target = (player.currentPosition + jump).coerceAtMost(durMs.coerceAtLeast(0L))
                        player.seekTo(target)
                        posMs = target
                        seekFeedback = "+${jump / 1000}s"
                        hudVisible = true
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_SPACE -> {
                        if (!hudVisible) {
                            if (player.isPlaying) player.pause() else player.play()
                            hudVisible = true
                            true
                        } else false
                    }
                    else -> false
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        if (openPanel != null) openPanel = null
                        else hudVisible = !hudVisible
                    },
                    onDoubleTap = { offset ->
                        if (offset.x < size.width / 2f) {
                            player.seekTo((player.currentPosition - 15_000L).coerceAtLeast(0L))
                            seekFeedback = "-15s"
                        } else {
                            player.seekTo((player.currentPosition + 30_000L).coerceAtMost(durMs.coerceAtLeast(0L)))
                            seekFeedback = "+30s"
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                val audioManager = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                var startX = 0f
                var accum = 0f
                detectVerticalDragGestures(
                    onDragStart = { start -> startX = start.x; accum = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        accum -= dragAmount
                        if (kotlin.math.abs(accum) < 18f) return@detectVerticalDragGestures
                        val deltaFrac = accum / size.height.toFloat().coerceAtLeast(1f) * 1.4f
                        accum = 0f
                        if (startX < size.width / 2f) {
                            // Brightness
                            val win = activity?.window ?: return@detectVerticalDragGestures
                            val lp = win.attributes
                            val cur = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                            val next = (cur + deltaFrac).coerceIn(0.05f, 1f)
                            lp.screenBrightness = next
                            win.attributes = lp
                            gestureIsBrightness = true
                            gestureFeedback = "${(next * 100).toInt()}%"
                        } else {
                            // Volume
                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            val step = if (deltaFrac > 0f) 1 else -1
                            val nextVol = (curVol + step).coerceIn(0, maxVol)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                            gestureIsBrightness = false
                            gestureFeedback = "${((nextVol.toFloat() / maxVol) * 100).toInt()}%"
                        }
                    }
                )
            }
    ) {
        AndroidView(
            factory = { c ->
                PlayerView(c).apply {
                    useController = false
                    this.player = player
                }
            },
            update = { pv ->
                pv.resizeMode = when (aspectMode) {
                    "fill" -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    "zoom" -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
                pv.subtitleView?.apply {
                    setApplyEmbeddedStyles(false)
                    setApplyEmbeddedFontSizes(false)
                    val textColor = if (session.subtitleStyle == "yellow") AndroidColor.parseColor("#DEC08F") else AndroidColor.parseColor("#DCD6CB")
                    val bgColor = if (session.subtitleStyle == "box") AndroidColor.argb(185, 6, 6, 8) else AndroidColor.TRANSPARENT
                    setStyle(
                        CaptionStyleCompat(
                            textColor,
                            bgColor,
                            AndroidColor.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                            AndroidColor.BLACK,
                            Typeface.DEFAULT_BOLD
                        )
                    )
                    setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitleSizeSp)
                    val padFrac = when (subtitlePosition) {
                        "mid" -> 0.14f
                        "high" -> 0.22f
                        else -> 0.08f
                    }
                    setBottomPaddingFraction(padFrac)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (loading || buffering) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CinefinFilmReelLoader(size = 56.dp)
            }
        }

        seekFeedback?.let { label ->
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, CinefinColors.Accent.copy(alpha = 0.6f))
            ) {
                Text(label, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CinefinColors.AccentFocus)
            }
        }

        errorMsg?.let { msg ->
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(msg, color = CinefinColors.Danger)
                    CinefinButton(s.exit, onExit, primary = true)
                }
            }
        }

        // Skip Intro / Recap / Credits
        activeSegment?.let { seg ->
            val label = when (seg.type) {
                "Intro" -> s.skipIntro
                "Recap" -> s.skipRecap
                else -> s.skipCredits
            }
            CinefinButton(
                text = label,
                primary = true,
                onClick = { player.seekTo(seg.endTicks / 10_000L) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 110.dp)
            )
        }

        // #6 Brightness / Volume gesture OSD
        gestureFeedback?.let { msg ->
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xDD0D0E12),
                border = BorderStroke(1.dp, CinefinColors.Accent)
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(if (gestureIsBrightness) Icons.Rounded.Brightness6 else Icons.Rounded.VolumeUp, null, tint = CinefinColors.AccentFocus, modifier = Modifier.size(16.dp))
                    Text(msg, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CinefinColors.AccentFocus)
                }
            }
        }

        // Pause info card
        AnimatedVisibility(
            visible = !isPlaying && hudVisible && !loading && openPanel == null && !showDiag,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp, end = 24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xCC060608),
                border = BorderStroke(1.dp, CinefinColors.Border),
                modifier = Modifier.fillMaxWidth(0.58f)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EyebrowText(s.pausedLabel)
                    Text(item.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val remMin = ((durMs - posMs).coerceAtLeast(0L) / 60_000L).toInt()
                    val endStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(System.currentTimeMillis() + remMin * 60_000L))
                    Text(
                        listOfNotNull(
                            item.directors.firstOrNull()?.name,
                            item.productionYear?.toString(),
                            if (remMin > 0) "$remMin min rest. · ${s.endsAt} $endStr" else null
                        ).joinToString(" · "),
                        fontSize = 11.sp,
                        color = CinefinColors.AccentFocus
                    )
                    // #12 Clickable director & cast chips on pause + #6 "Seen in" hint
                    val pausePeople = remember(item.id) {
                        (item.directors.take(1) + item.people.filter { it.type == "Actor" }.take(4))
                    }
                    var seenByPerson by remember(item.id) { mutableStateOf<Map<String, BaseItemDto>>(emptyMap()) }
                    LaunchedEffect(item.id) {
                        if (pausePeople.isNotEmpty()) {
                            val ids = pausePeople.mapNotNull { it.id.takeIf { id -> id.isNotBlank() } }.toSet()
                            val lib = repository.getLibraryMoviesForInsights().getOrDefault(emptyList())
                            val map = HashMap<String, BaseItemDto>()
                            lib.forEach { m ->
                                if (!m.isPlayed || m.id == item.id) return@forEach
                                m.people.forEach { p ->
                                    if (p.id in ids && !map.containsKey(p.id)) map[p.id] = m
                                }
                            }
                            seenByPerson = map
                        }
                    }
                    if (pausePeople.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            pausePeople.forEach { p ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    MobileChip(p.name, false) { onOpenPerson(p.id, p.name) }
                                    seenByPerson[p.id]?.let { seen ->
                                        Text(
                                            text = "${if (s.isEnglish) "Also:" else "También:"} ${seen.name}${seen.productionYear?.let { " ($it)" } ?: ""}",
                                            fontSize = 9.sp,
                                            color = CinefinColors.AccentFocus,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // HUD Controls
        AnimatedVisibility(visible = hudVisible, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize().systemBarsPadding()) {
                // Top bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onExit) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.exit, tint = CinefinColors.TextPrimary)
                    }
                    Text(
                        item.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    val syncGroup by MobileSyncPlayState.activeGroup.collectAsState()
                    syncGroup?.let { group ->
                        Surface(
                            color = CinefinColors.Accent.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(1.dp, CinefinColors.Accent.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "👥 ${group.second}",
                                color = CinefinColors.AccentFocus,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .widthIn(max = 120.dp)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (!item.seriesId.isNullOrBlank()) {
                        IconButton(onClick = { onOpenSeries(item.seriesId) }) {
                            Icon(Icons.Rounded.Tv, if (s.isEnglish) "Full series" else "Ver serie", tint = CinefinColors.Accent)
                        }
                    }
                    IconButton(onClick = {
                        val url = plan?.streamUrl
                        if (!url.isNullOrBlank()) {
                            val sendIntent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(Uri.parse(url), "video/*")
                                putExtra("title", item.name)
                            }
                            runCatching {
                                ctx.startActivity(Intent.createChooser(sendIntent, if (s.isEnglish) "Cast / Open with…" else "Emitir / Abrir con…"))
                            }.onFailure {
                                Toast.makeText(ctx, if (s.isEnglish) "No Cast app installed" else "No hay app de emisión instalada", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }) {
                        Icon(Icons.Rounded.Cast, "Chromecast / Emitir", tint = CinefinColors.TextPrimary)
                    }
                    IconButton(onClick = {
                        isLandscape = !isLandscape
                        activity?.requestedOrientation = if (isLandscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    }) {
                        Icon(Icons.Rounded.ScreenRotation, "Orientación", tint = CinefinColors.TextPrimary)
                    }
                    IconButton(onClick = { showDiag = !showDiag }) {
                        Icon(Icons.Rounded.Info, s.info, tint = if (showDiag) CinefinColors.AccentFocus else CinefinColors.TextPrimary)
                    }
                }

                // Bottom bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f))))
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isScrubbing && durMs > 0L) {
                        val tpMap = detailMeta.trickplay
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (tpMap.isNotEmpty()) {
                                val msKey = plan?.mediaSource?.id?.takeIf { tpMap.containsKey(it) } ?: tpMap.keys.first()
                                val byWidth = tpMap[msKey]
                                val widthEntry = byWidth?.entries
                                    ?.sortedBy { it.key.toIntOrNull() ?: Int.MAX_VALUE }
                                    ?.firstOrNull { (it.key.toIntOrNull() ?: 0) >= 240 }
                                    ?: byWidth?.entries?.lastOrNull()
                                if (widthEntry != null && widthEntry.value.interval > 0L) {
                                    val info = widthEntry.value
                                    val tw = info.tileWidth.coerceAtLeast(1)
                                    val th = info.tileHeight.coerceAtLeast(1)
                                    val frameIdx = (scrubPosMs / info.interval).toInt().coerceAtLeast(0)
                                    val perSheet = tw * th
                                    val sheetIdx = frameIdx / perSheet
                                    val inSheet = frameIdx % perSheet
                                    val col = inSheet % tw
                                    val row = inSheet / tw
                                    val sheetUrl = repository.trickplayTileUrl(item.id, widthEntry.key.toIntOrNull() ?: info.width, sheetIdx, msKey)
                                    var tileBmp by remember(sheetUrl, col, row) { mutableStateOf<android.graphics.Bitmap?>(null) }
                                    LaunchedEffect(sheetUrl, col, row) {
                                        tileBmp = withContext(Dispatchers.IO) {
                                            runCatching {
                                                val loader = coil.ImageLoader(ctx)
                                                val req = coil.request.ImageRequest.Builder(ctx).data(sheetUrl).allowHardware(false).build()
                                                val full = (loader.execute(req).drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                                                    ?: return@runCatching null
                                                val cw = (full.width / tw).coerceAtLeast(1)
                                                val ch = (full.height / th).coerceAtLeast(1)
                                                val sx = (col * cw).coerceIn(0, (full.width - cw).coerceAtLeast(0))
                                                val sy = (row * ch).coerceIn(0, (full.height - ch).coerceAtLeast(0))
                                                android.graphics.Bitmap.createBitmap(full, sx, sy, cw, ch)
                                            }.getOrNull()
                                        }
                                    }
                                    tileBmp?.let { bmp ->
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, CinefinColors.Accent.copy(alpha = 0.65f)),
                                            color = Color.Black
                                        ) {
                                            androidx.compose.foundation.Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = null,
                                                modifier = Modifier.size(width = 160.dp, height = 90.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = formatMs(scrubPosMs),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = CinefinColors.AccentFocus
                            )
                        }
                    }
                    Slider(
                        value = if (durMs > 0) ((if (isScrubbing) scrubPosMs else posMs).toFloat() / durMs).coerceIn(0f, 1f) else 0f,
                        onValueChange = { frac ->
                            if (durMs > 0) {
                                isScrubbing = true
                                scrubPosMs = (frac * durMs).toLong()
                            }
                        },
                        onValueChangeFinished = {
                            if (durMs > 0 && isScrubbing) {
                                posMs = scrubPosMs
                                player.seekTo(scrubPosMs)
                            }
                            isScrubbing = false
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = CinefinColors.AccentFocus,
                            activeTrackColor = CinefinColors.Accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                        )
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatMs(posMs), fontSize = 11.sp, color = CinefinColors.TextSecondary)
                        val remMs = (durMs - posMs).coerceAtLeast(0L)
                        val endStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(System.currentTimeMillis() + remMs))
                        Text("-${formatMs(remMs)} · ${s.endsAt} $endStr", fontSize = 11.sp, color = CinefinColors.TextSecondary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { player.seekTo((player.currentPosition - 15_000L).coerceAtLeast(0L)) }) {
                                Icon(Icons.Rounded.Replay10, "-15s", tint = CinefinColors.TextPrimary)
                            }
                            IconButton(
                                onClick = { if (player.isPlaying) player.pause() else player.play() },
                                modifier = Modifier.size(44.dp).background(CinefinColors.Accent, CircleShape)
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    s.pause,
                                    tint = CinefinColors.TextOnAccent
                                )
                            }
                            IconButton(onClick = { player.seekTo((player.currentPosition + 30_000L).coerceAtMost(durMs.coerceAtLeast(0L))) }) {
                                Icon(Icons.Rounded.Forward30, "+30s", tint = CinefinColors.TextPrimary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { openPanel = if (openPanel == "audio") null else "audio" }) {
                                Icon(Icons.Rounded.GraphicEq, s.audio, tint = CinefinColors.TextPrimary)
                            }
                            IconButton(onClick = { openPanel = if (openPanel == "subs") null else "subs" }) {
                                Icon(Icons.Rounded.Subtitles, s.subtitles, tint = CinefinColors.TextPrimary)
                            }
                            if (item.chapters.isNotEmpty()) {
                                IconButton(onClick = { openPanel = if (openPanel == "chapters") null else "chapters" }) {
                                    Icon(Icons.Rounded.ViewList, s.chapters, tint = CinefinColors.TextPrimary)
                                }
                            }
                            IconButton(onClick = { openPanel = if (openPanel == "sleep") null else "sleep" }) {
                                Icon(Icons.Rounded.Bedtime, s.sleepTimer, tint = if (sleepLabel != "Off") CinefinColors.AccentFocus else CinefinColors.TextPrimary)
                            }
                            MobileChip(
                                when (aspectMode) {
                                    "fill" -> if (s.isEnglish) "Fill" else "Rellenar"
                                    "zoom" -> "Zoom"
                                    else -> if (s.isEnglish) "Fit" else "Ajustar"
                                },
                                aspectMode != "fit"
                            ) {
                                val next = when (aspectMode) {
                                    "fit" -> "fill"
                                    "fill" -> "zoom"
                                    else -> "fit"
                                }
                                aspectMode = next
                                onAspectModeChange(next)
                            }
                            MobileChip("${speed}x", speed != 1f) {
                                val list = listOf(0.75f, 1f, 1.25f, 1.5f)
                                speed = list[(list.indexOf(speed) + 1) % list.size]
                                player.setPlaybackSpeed(speed)
                            }
                        }
                    }
                }
            }
        }

        // Diagnostics panel
        if (showDiag && plan != null) {
            val p = plan!!
            Surface(
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 60.dp, end = 16.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xEE0D0E12),
                border = BorderStroke(1.dp, CinefinColors.Border)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EyebrowText("DIAGNÓSTICO")
                    Text("Modo: ${p.playMethod}", fontSize = 12.sp, color = CinefinColors.TextPrimary)
                    Text("Contenedor: ${p.mediaSource.container?.uppercase() ?: "—"}", fontSize = 12.sp, color = CinefinColors.TextSecondary)
                    Text("Bitrate: ${p.mediaSource.bitrate?.let { "%.1f Mbps".format(it / 1_000_000.0) } ?: "—"}", fontSize = 12.sp, color = CinefinColors.TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    MobileChip(if (forceTranscode) "Usar Direct Play" else "Forzar HLS", forceTranscode) {
                        forceTranscode = !forceTranscode
                    }
                }
            }
        }

        // Track / Chapters / Sleep Panel
        if (openPanel != null) {
            val tracks = remember(trackVersion) { player.currentTracks }
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(start = 16.dp, top = 56.dp, end = 16.dp, bottom = 96.dp)
                    .widthIn(max = 380.dp)
                    .heightIn(max = 260.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xF00D0E12),
                border = BorderStroke(1.dp, CinefinColors.Border)
            ) {
                Column(
                    Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (openPanel) {
                        "audio" -> {
                            EyebrowText(s.audio)
                            val groups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                groups.forEach { g ->
                                    for (i in 0 until g.length) {
                                        val f = g.getTrackFormat(i)
                                        val lbl = listOfNotNull(f.language?.uppercase(), f.label).joinToString(" · ").ifBlank { "Track ${i + 1}" }
                                        MobileChip(lbl, g.isTrackSelected(i)) {
                                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                                .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i))
                                                .build()
                                            repository.prefs.saveJellyfinTrackPref(item.id, item.seriesId, audioLang = f.language, audioLabel = lbl)
                                            openPanel = null
                                        }
                                    }
                                }
                            }
                        }
                        "subs" -> {
                            EyebrowText(s.subtitles)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (s.isEnglish) "Size" else "Tamaño",
                                    fontSize = 12.sp,
                                    color = CinefinColors.TextSecondary
                                )
                                MobileChip("A-", false) {
                                    val next = (subtitleSizeSp - 2f).coerceIn(14f, 36f)
                                    subtitleSizeSp = next
                                    onSubtitleSizeChange(next)
                                }
                                Text(
                                    "${subtitleSizeSp.toInt()}sp",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CinefinColors.AccentFocus
                                )
                                MobileChip("A+", false) {
                                    val next = (subtitleSizeSp + 2f).coerceIn(14f, 36f)
                                    subtitleSizeSp = next
                                    onSubtitleSizeChange(next)
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("low" to if (s.isEnglish) "Low" else "Baja", "mid" to if (s.isEnglish) "Mid" else "Media", "high" to if (s.isEnglish) "High" else "Alta").forEach { (pos, lbl) ->
                                    MobileChip(lbl, subtitlePosition == pos) {
                                        subtitlePosition = pos
                                        repository.prefs.updatePlayerSettings(subtitlePosition = pos)
                                    }
                                }
                                MobileChip(if (s.isEnglish) "Search remote" else "Buscar remotos", false) {
                                    openPanel = "rsubs"
                                    remoteSubStatus = null
                                    isSearchingRemoteSubs = true
                                    scope.launch {
                                        repository.searchRemoteSubtitles(item.id, session.preferredSubtitleLang)
                                            .onSuccess { list ->
                                                remoteSubResults = list.take(15)
                                                if (list.isEmpty()) remoteSubStatus = if (s.isEnglish) "No remote subtitles found." else "Sin subtítulos remotos (revisa OpenSubtitles en Jellyfin)."
                                            }
                                            .onFailure {
                                                remoteSubResults = emptyList()
                                                remoteSubStatus = if (s.isEnglish) "Could not search remote subtitles." else "Error al buscar subtítulos remotos."
                                            }
                                        isSearchingRemoteSubs = false
                                    }
                                }
                            }
                            MobileChip("Off", false) {
                                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    .build()
                                repository.prefs.saveJellyfinTrackPref(item.id, item.seriesId, subDisabled = true)
                                openPanel = null
                            }
                            val groups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                groups.forEach { g ->
                                    for (i in 0 until g.length) {
                                        val f = g.getTrackFormat(i)
                                        val lbl = listOfNotNull(f.language?.uppercase(), f.label).joinToString(" · ").ifBlank { "Sub ${i + 1}" }
                                        MobileChip(lbl, g.isTrackSelected(i)) {
                                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i))
                                                .build()
                                            repository.prefs.saveJellyfinTrackPref(item.id, item.seriesId, subLang = f.language, subLabel = lbl, subDisabled = false)
                                            openPanel = null
                                        }
                                    }
                                }
                            }
                        }
                        "chapters" -> {
                            EyebrowText(s.chapters)
                            item.chapters.forEach { ch ->
                                val ms = ch.startPositionTicks / 10_000L
                                MobileChip("${ch.name ?: "Cap."} · ${formatMs(ms)}", false) {
                                    player.seekTo(ms)
                                    openPanel = null
                                }
                            }
                        }
                        "rsubs" -> {
                            EyebrowText(if (s.isEnglish) "REMOTE SUBTITLES" else "SUBTÍTULOS REMOTOS")
                            if (isSearchingRemoteSubs) {
                                Text(if (s.isEnglish) "Searching…" else "Buscando en Jellyfin…", fontSize = 12.sp, color = CinefinColors.TextSecondary)
                            }
                            remoteSubStatus?.let { msg ->
                                Text(msg, fontSize = 12.sp, color = CinefinColors.TextSecondary)
                            }
                            remoteSubResults.forEach { rs ->
                                MobileChip(rs.name ?: rs.format ?: "Subtitle", false) {
                                    scope.launch {
                                        repository.downloadRemoteSubtitle(item.id, rs.id)
                                            .onSuccess {
                                                Toast.makeText(ctx, if (s.isEnglish) "Subtitle downloaded" else "Subtítulo descargado", Toast.LENGTH_SHORT).show()
                                                openPanel = null
                                            }
                                            .onFailure {
                                                Toast.makeText(ctx, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                }
                            }
                        }
                        "sleep" -> {
                            EyebrowText(s.sleepTimer)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0 to "Off", 30 to "30 min", 60 to "60 min", 90 to "90 min", -1 to if (s.isEnglish) "End" else "Al terminar").forEach { (m, lbl) ->
                                    MobileChip(lbl, sleepLabel == lbl) {
                                        sleepLabel = lbl
                                        sleepOnEnd = m == -1
                                        sleepEndAtMs = if (m > 0) System.currentTimeMillis() + m * 60_000L else 0L
                                        openPanel = null
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Next episode countdown
        if (showNextCountdown && nextEpisode != null) {
            val next = nextEpisode!!
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xEE0D0E12),
                border = BorderStroke(1.dp, CinefinColors.Accent)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EyebrowText("SIGUIENTE EN ${countdownSec}s")
                    Text(next.name, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CinefinButton(s.play, { onPlayNext(next) }, primary = true)
                        CinefinButton(s.close, { nextCountdownDismissed = true; showNextCountdown = false })
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
