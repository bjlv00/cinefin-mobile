package com.cinefin.mobile.ui.screens

import android.app.Activity
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.cinefin.mobile.data.api.ElementumClient
import com.cinefin.mobile.data.api.ElementumConfig
import com.cinefin.mobile.data.api.ElementumFileChoice
import com.cinefin.mobile.data.api.ElementumPlaybackSession
import com.cinefin.mobile.data.api.OpenSubtitleResult
import com.cinefin.mobile.data.api.OpenSubtitlesClient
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
import java.io.File

private enum class MobElPanel { NONE, AUDIO, SUBTITLES, OS_SEARCH }

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun MobileElementumPlayerScreen(
    config: ElementumConfig,
    title: String,
    uri: String,
    type: String,
    tmdbId: Int,
    season: Int?,
    episode: Int?,
    streamName: String?,
    preferredSubLang: String,
    subtitleStyle: String,
    subtitleSizeSp: Float,
    onSubtitleSizeChange: (Float) -> Unit,
    onExit: () -> Unit
) {
    val s = LocalStrings.current
    val ctx = LocalContext.current
    val activity = ctx as? Activity
    val scope = rememberCoroutineScope()

    var session by remember { mutableStateOf<ElementumPlaybackSession?>(null) }
    var files by remember { mutableStateOf<List<ElementumFileChoice>>(emptyList()) }
    var fileIdx by remember { mutableStateOf<Int?>(null) }
    var readyUrl by remember { mutableStateOf<String?>(null) }
    var errMsg by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(false) }
    var posMs by remember { mutableLongStateOf(0L) }
    var durMs by remember { mutableLongStateOf(0L) }
    var hudVis by remember { mutableStateOf(true) }
    var panel by remember { mutableStateOf(MobElPanel.NONE) }
    var trackVer by remember { mutableIntStateOf(0) }
    var stopped by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    var aspectMode by remember { mutableStateOf("fit") }
    var liveSubSize by remember(subtitleSizeSp) { mutableFloatStateOf(subtitleSizeSp.coerceIn(14f, 36f)) }

    var extSubFile by remember { mutableStateOf<File?>(null) }
    var extSubLabel by remember { mutableStateOf<String?>(null) }
    var extOffsetMs by remember { mutableLongStateOf(0L) }
    var pendingSelectExt by remember { mutableStateOf(false) }
    var pendingAudioId by remember { mutableStateOf<String?>(null) }
    var activeSubStatus by remember { mutableStateOf<String?>(null) }
    var osQuery by remember { mutableStateOf(title.replace(Regex("·.*$"), "").trim()) }
    var osLang by remember { mutableStateOf(preferredSubLang.ifBlank { "spa" }) }
    var osResults by remember { mutableStateOf<List<OpenSubtitleResult>>(emptyList()) }
    var osSearching by remember { mutableStateOf(false) }
    var osDownloading by remember { mutableStateOf(false) }
    var autoChecked by remember { mutableStateOf(false) }

    val player = remember {
        val http = DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true)
        val rf = DefaultRenderersFactory(ctx).setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        ExoPlayer.Builder(ctx, rf).setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(ctx, http))).build().apply { playWhenReady = true }
    }

    fun iso(raw: String?): String = when (raw?.lowercase()?.trim()) {
        "spa", "es", "es-es", "es-419" -> "es"; "eng", "en" -> "en"; "fra", "fre", "fr" -> "fr"
        else -> raw?.lowercase()?.take(2) ?: "es"
    }

    fun fmtTrack(f: androidx.media3.common.Format, audio: Boolean, idx: Int): String {
        val lang = when (iso(f.language)) { "es" -> "Español"; "en" -> "Inglés"; "fr" -> "Francés"; "ja" -> "Japonés"; else -> f.language?.uppercase() ?: (if (audio) "Audio ${idx + 1}" else "Sub ${idx + 1}") }
        val origin = if (!audio && f.id == "opensubtitles_ext") "[OpenSubtitles]" else if (!audio) "[Integrado]" else null
        return listOfNotNull(origin, lang, f.sampleMimeType?.substringAfter("/")?.uppercase()?.takeIf { it != "UNKNOWN" }).joinToString(" · ")
    }

    fun attachSub(file: File, label: String, lang: String) {
        val url = readyUrl ?: return
        val resumePos = player.currentPosition.coerceAtLeast(0L)
        val wasPlaying = player.isPlaying
        val mime = if (file.extension.equals("vtt", true)) MimeTypes.TEXT_VTT else MimeTypes.APPLICATION_SUBRIP
        pendingAudioId = player.currentTracks.groups.firstOrNull { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }?.let { g -> (0 until g.length).firstOrNull { g.isTrackSelected(it) }?.let { g.getTrackFormat(it).id } }
        val subCfg = MediaItem.SubtitleConfiguration.Builder(Uri.fromFile(file)).setId("opensubtitles_ext").setMimeType(mime).setLanguage(iso(lang)).setLabel(label).setSelectionFlags(C.SELECTION_FLAG_DEFAULT or C.SELECTION_FLAG_FORCED).build()
        pendingSelectExt = true
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_TEXT).setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).setPreferredTextLanguage(iso(lang)).build()
        player.setMediaItem(MediaItem.Builder().setUri(url).setSubtitleConfigurations(listOf(subCfg)).build(), resumePos)
        player.prepare(); player.playWhenReady = wasPlaying
    }

    fun applySub(sub: OpenSubtitleResult, auto: Boolean = false) {
        osDownloading = true
        scope.launch {
            OpenSubtitlesClient.downloadSubtitle(ctx, sub).onSuccess { f ->
                extSubFile = f; extOffsetMs = 0L; extSubLabel = "OpenSubtitles · ${sub.language.uppercase()}"
                attachSub(f, extSubLabel!!, sub.language)
                Toast.makeText(ctx, if (auto) "Subtítulo exacto descargado" else "Subtítulo cargado", Toast.LENGTH_SHORT).show()
                panel = MobElPanel.NONE
            }.onFailure { Toast.makeText(ctx, "OpenSubtitles: ${it.message}", Toast.LENGTH_SHORT).show() }
            osDownloading = false
        }
    }

    fun stopAndExit() {
        if (stopped) return; stopped = true
        val sid = session?.id
        player.playWhenReady = false; player.pause(); player.stop(); player.clearMediaItems()
        if (!sid.isNullOrBlank()) CoroutineScope(Dispatchers.IO + SupervisorJob()).launch { runCatching { ElementumClient.stopPlayback(config, sid) } }
        onExit()
    }

    BackHandler {
        when {
            panel == MobElPanel.OS_SEARCH -> panel = MobElPanel.SUBTITLES
            panel != MobElPanel.NONE -> panel = MobElPanel.NONE
            hudVis && readyUrl != null -> hudVis = false
            else -> stopAndExit()
        }
    }

    DisposableEffect(Unit) {
        val win = activity?.window
        win?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val insets = win?.let { WindowCompat.getInsetsController(it, it.decorView) }
        insets?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insets?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { win?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); insets?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    val lifecycle = LocalLifecycleOwner.current
    DisposableEffect(lifecycle, player) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) stopAndExit() }
        lifecycle.lifecycle.addObserver(obs)
        onDispose { lifecycle.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(uri, fileIdx) {
        readyUrl = null; errMsg = null; files = emptyList(); autoChecked = false
        val init = ElementumClient.startPlayback(config, uri, type, tmdbId, season, episode, fileIdx).getOrElse { errMsg = it.message; return@LaunchedEffect }
        session = init
        var cur = init
        while (cur.state != "ready" && cur.state != "error" && cur.state != "stopped") {
            if (cur.state == "choosing_file") { files = cur.files; return@LaunchedEffect }
            delay(1000)
            cur = ElementumClient.pollPlayback(config, cur.id).getOrNull() ?: continue
            session = cur
        }
        if (cur.state == "ready" && !cur.streamUrl.isNullOrBlank()) {
            readyUrl = cur.streamUrl
            player.setMediaItem(MediaItem.fromUri(cur.streamUrl))
            player.prepare()
            if (cur.resumeSeconds > 5.0) player.seekTo((cur.resumeSeconds * 1000).toLong())
        } else if (cur.state == "error") errMsg = cur.error ?: "Error"
        else stopAndExit()
    }

    LaunchedEffect(readyUrl) {
        val url = readyUrl ?: return@LaunchedEffect
        if (autoChecked) return@LaunchedEffect; autoChecked = true
        val h = OpenSubtitlesClient.computeStreamHash(url)
        val exactHash = h?.let { OpenSubtitlesClient.searchByHash(it.first, it.second, osLang, streamName).getOrDefault(emptyList()).firstOrNull { r -> r.isExactHashMatch } }
        if (exactHash != null) { applySub(exactHash, true); return@LaunchedEffect }
        if (!streamName.isNullOrBlank()) {
            val exactRel = OpenSubtitlesClient.searchByQuery(title, osLang, season, episode, streamName).getOrDefault(emptyList()).firstOrNull { it.isExactReleaseMatch }
            if (exactRel != null) { applySub(exactRel, true); return@LaunchedEffect }
        }
    }

    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onIsPlayingChanged(p: Boolean) { isPlaying = p }
            override fun onPlaybackStateChanged(st: Int) { buffering = st == Player.STATE_BUFFERING; if (st == Player.STATE_READY && player.duration > 0) durMs = player.duration; if (st == Player.STATE_ENDED) stopAndExit() }
            override fun onPlayerError(e: PlaybackException) { errMsg = e.errorCodeName }
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                trackVer++
                if (pendingSelectExt) {
                    val b = player.trackSelectionParameters.buildUpon()
                    var ok = false
                    tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }.forEach { g ->
                        for (i in 0 until g.length) {
                            val fmt = g.getTrackFormat(i)
                            if (fmt.id == "opensubtitles_ext" || fmt.label?.contains("OpenSubtitles", true) == true) {
                                b.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i))
                                activeSubStatus = fmtTrack(fmt, false, i); ok = true; break
                            }
                        }
                    }
                    pendingAudioId?.let { aid ->
                        tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }.forEach { g ->
                            for (i in 0 until g.length) if (g.getTrackFormat(i).id == aid) { b.setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i)); pendingAudioId = null; break }
                        }
                    }
                    if (ok) { pendingSelectExt = false; player.trackSelectionParameters = b.build() }
                }
            }
        }
        player.addListener(l)
        onDispose { player.removeListener(l); player.release() }
    }

    LaunchedEffect(readyUrl, session?.id) {
        val sid = session?.id ?: return@LaunchedEffect
        var tick = 0
        while (readyUrl != null) {
            delay(1000); posMs = player.currentPosition.coerceAtLeast(0L); if (player.duration > 0) durMs = player.duration
            if (++tick % 10 == 0) ElementumClient.reportPlaybackProgress(config, sid, posMs / 1000.0, durMs / 1000.0, !isPlaying)
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {
        detectTapGestures(
            onTap = { if (panel != MobElPanel.NONE) panel = MobElPanel.NONE else hudVis = !hudVis },
            onDoubleTap = { off -> if (off.x < size.width / 2f) player.seekTo((player.currentPosition - 15_000L).coerceAtLeast(0L)) else player.seekTo((player.currentPosition + 30_000L).coerceAtMost(durMs.coerceAtLeast(0L))) }
        )
    }) {
        if (readyUrl != null) {
            AndroidView(
                factory = { c ->
                    PlayerView(c).apply {
                        useController = false; this.player = player
                        subtitleView?.apply {
                            setApplyEmbeddedStyles(false); setApplyEmbeddedFontSizes(false)
                            setStyle(CaptionStyleCompat(if (subtitleStyle == "yellow") AndroidColor.parseColor("#DEC08F") else AndroidColor.parseColor("#DCD6CB"), if (subtitleStyle == "box") AndroidColor.argb(190, 6, 6, 8) else AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT, CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW, AndroidColor.BLACK, Typeface.DEFAULT_BOLD))
                            setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, liveSubSize)
                        }
                    }
                },
                update = { v ->
                    v.resizeMode = when (aspectMode) { "fill" -> AspectRatioFrameLayout.RESIZE_MODE_FILL; "zoom" -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT }
                    v.subtitleView?.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, liveSubSize)
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        if ((readyUrl == null && files.isEmpty() && errMsg == null) || buffering || osDownloading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CinefinFilmReelLoader(size = 50.dp)
                    if (readyUrl == null) {
                        val cur = session
                        Text(if (cur?.state == "buffering") "Buffer ${"%.0f".format(cur.bufferProgress)}% · S:${cur.seeds} P:${cur.peers}" else if (s.isEnglish) "Resolving…" else "Resolviendo…", color = CinefinColors.AccentFocus, fontSize = 13.sp)
                        CinefinButton(s.exit, ::stopAndExit)
                    }
                }
            }
        }
        errMsg?.let { Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) { Text(it, color = CinefinColors.Danger); CinefinButton(s.exit, ::stopAndExit, primary = true) } } }

        AnimatedVisibility(visible = hudVis && readyUrl != null && panel == MobElPanel.NONE, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize().systemBarsPadding()) {
                Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Black.copy(0.85f), Color.Transparent))).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = ::stopAndExit) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.exit, tint = CinefinColors.TextPrimary) }
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.9f)))).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Slider(value = if (durMs > 0) (posMs.toFloat() / durMs).coerceIn(0f, 1f) else 0f, onValueChange = { f -> if (durMs > 0) { val t = (f * durMs).toLong(); posMs = t; player.seekTo(t) } }, colors = SliderDefaults.colors(thumbColor = CinefinColors.AccentFocus, activeTrackColor = CinefinColors.Accent, inactiveTrackColor = Color.White.copy(0.25f)))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { player.seekTo((player.currentPosition - 15_000L).coerceAtLeast(0L)) }) { Icon(Icons.Rounded.Replay10, "-15s", tint = CinefinColors.TextPrimary) }
                            IconButton(onClick = { if (player.isPlaying) player.pause() else player.play() }, modifier = Modifier.size(42.dp).background(CinefinColors.Accent, CircleShape)) { Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = CinefinColors.TextOnAccent) }
                            IconButton(onClick = { player.seekTo((player.currentPosition + 30_000L).coerceAtMost(durMs.coerceAtLeast(0L))) }) { Icon(Icons.Rounded.Forward30, "+30s", tint = CinefinColors.TextPrimary) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            MobileChip("${speed}x", speed != 1f) { val l = listOf(0.75f, 1f, 1.25f, 1.5f); speed = l[(l.indexOf(speed) + 1) % l.size]; player.setPlaybackSpeed(speed) }
                            MobileChip(when (aspectMode) { "fill" -> "Fill"; "zoom" -> "Zoom"; else -> "Fit" }, aspectMode != "fit") { aspectMode = when (aspectMode) { "fit" -> "fill"; "fill" -> "zoom"; else -> "fit" } }
                            IconButton(onClick = { panel = MobElPanel.AUDIO }) { Icon(Icons.Rounded.GraphicEq, s.audio, tint = CinefinColors.TextPrimary) }
                            IconButton(onClick = { panel = MobElPanel.SUBTITLES }) { Icon(Icons.Rounded.Subtitles, s.subtitles, tint = CinefinColors.TextPrimary) }
                        }
                    }
                }
            }
        }

        if (panel != MobElPanel.NONE) {
            val tracks = remember(trackVer) { player.currentTracks }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(0.75f)).padding(16.dp), contentAlignment = Alignment.Center) {
                Surface(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (panel == MobElPanel.OS_SEARCH) Modifier.fillMaxHeight(0.88f)
                            else Modifier.heightIn(max = 520.dp)
                        ),
                    shape = RoundedCornerShape(14.dp),
                    color = CinefinColors.Surface,
                    border = BorderStroke(1.dp, CinefinColors.Border)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        when (panel) {
                            MobElPanel.AUDIO -> {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(s.audio, style = MaterialTheme.typography.titleLarge)
                                    IconButton(onClick = { panel = MobElPanel.NONE }) { Icon(Icons.Rounded.Close, s.close, tint = CinefinColors.TextPrimary) }
                                }
                                Box(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }.forEach { g ->
                                            for (i in 0 until g.length) MobileChip(fmtTrack(g.getTrackFormat(i), true, i), g.isTrackSelected(i)) {
                                                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i)).build(); panel = MobElPanel.NONE
                                            }
                                        }
                                    }
                                }
                            }
                            MobElPanel.SUBTITLES -> {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(s.subtitles, style = MaterialTheme.typography.titleLarge)
                                    IconButton(onClick = { panel = MobElPanel.NONE }) { Icon(Icons.Rounded.Close, s.close, tint = CinefinColors.TextPrimary) }
                                }
                                activeSubStatus?.let { Text(it, fontSize = 11.sp, color = CinefinColors.AccentFocus) }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (s.isEnglish) "Size:" else "Tamaño:", fontSize = 12.sp, color = CinefinColors.TextSecondary)
                                    CinefinButton("A-", { val n = (liveSubSize - 2f).coerceAtLeast(14f); liveSubSize = n; onSubtitleSizeChange(n) })
                                    Text("${liveSubSize.toInt()} sp", color = CinefinColors.AccentFocus, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    CinefinButton("A+", { val n = (liveSubSize + 2f).coerceAtMost(36f); liveSubSize = n; onSubtitleSizeChange(n) })
                                }
                                val textGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                                val textTrackCount = textGroups.sumOf { it.length }
                                if (textTrackCount > 0) {
                                    Text(
                                        text = if (s.isEnglish) "$textTrackCount tracks (scroll to see all)"
                                        else "$textTrackCount pistas (desliza para ver todas)",
                                        fontSize = 11.sp,
                                        color = CinefinColors.TextMuted
                                    )
                                }
                                Box(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MobileChip(if (s.isEnglish) "Off" else "Desactivados", player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)) {
                                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_TEXT).setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build(); activeSubStatus = "Off"; panel = MobElPanel.NONE
                                        }
                                        textGroups.forEach { g ->
                                            for (i in 0 until g.length) {
                                                val lbl = fmtTrack(g.getTrackFormat(i), false, i)
                                                MobileChip(lbl, g.isTrackSelected(i)) {
                                                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_TEXT).setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i)).build(); activeSubStatus = lbl; panel = MobElPanel.NONE
                                                }
                                            }
                                        }
                                    }
                                }
                                if (extSubFile != null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${"%+.1f".format(extOffsetMs / 1000.0)}s", fontSize = 11.sp, color = CinefinColors.Accent)
                                        listOf(-500L to "-0.5s", 0L to "0s", 500L to "+0.5s").forEach { (d, l) ->
                                            CinefinButton(l, { val no = if (d == 0L) 0L else extOffsetMs + d; scope.launch { OpenSubtitlesClient.writeShiftedSrt(ctx, extSubFile!!, no).onSuccess { sf -> extOffsetMs = no; attachSub(sf, extSubLabel ?: "OpenSubtitles", osLang) } } })
                                        }
                                    }
                                }
                                CinefinButton("OpenSubtitles", {
                                    panel = MobElPanel.OS_SEARCH
                                    if (osResults.isEmpty()) { osSearching = true; scope.launch { OpenSubtitlesClient.searchByQuery(osQuery, osLang, season, episode, streamName).onSuccess { osResults = it }; osSearching = false } }
                                }, icon = Icons.Rounded.Search, primary = true)
                            }
                            MobElPanel.OS_SEARCH -> {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("OpenSubtitles", style = MaterialTheme.typography.titleLarge)
                                    IconButton(onClick = { panel = MobElPanel.SUBTITLES }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.back, tint = CinefinColors.TextPrimary) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(value = osQuery, onValueChange = { osQuery = it }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { osSearching = true; scope.launch { OpenSubtitlesClient.searchByQuery(osQuery, osLang, season, episode, streamName).onSuccess { osResults = it }; osSearching = false } }), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CinefinColors.Accent, unfocusedBorderColor = CinefinColors.Border, focusedTextColor = CinefinColors.TextPrimary, unfocusedTextColor = CinefinColors.TextPrimary))
                                    CinefinButton(if (s.isEnglish) "Go" else "Ir", { osSearching = true; scope.launch { OpenSubtitlesClient.searchByQuery(osQuery, osLang, season, episode, streamName).onSuccess { osResults = it }; osSearching = false } }, primary = true)
                                }
                                if (osSearching) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CinefinFilmReelLoader(size = 38.dp) }
                                else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(osResults, key = { it.id }) { sub ->
                                        Surface(Modifier.fillMaxWidth().clickable { applySub(sub) }, shape = RoundedCornerShape(8.dp), color = CinefinColors.SurfaceElevated, border = BorderStroke(1.dp, if (sub.isExactMatch) CinefinColors.Accent else CinefinColors.Border)) {
                                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(sub.fileName, fontSize = 12.sp, color = CinefinColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("${sub.language.uppercase()} · ${sub.downloads} DL", fontSize = 10.sp, color = CinefinColors.TextMuted)
                                                }
                                                if (sub.isExactMatch) Text("EXACTO", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CinefinColors.AccentFocus)
                                            }
                                        }
                                    }
                                }
                            }
                            MobElPanel.NONE -> Unit
                        }
                    }
                }
            }
        }
    }
}
