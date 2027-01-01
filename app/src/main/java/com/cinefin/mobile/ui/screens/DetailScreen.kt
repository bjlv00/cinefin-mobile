package com.cinefin.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cinefin.mobile.data.api.ExternalRatings
import com.cinefin.mobile.data.api.JellyfinRepository
import com.cinefin.mobile.data.model.BaseItemDto
import com.cinefin.mobile.ui.components.CinefinButton
import com.cinefin.mobile.ui.components.ErrorView
import com.cinefin.mobile.ui.components.EyebrowText
import com.cinefin.mobile.ui.components.LandscapeCard
import com.cinefin.mobile.ui.components.LoadingView
import com.cinefin.mobile.ui.components.MobileChip
import com.cinefin.mobile.ui.components.PersonAvatarCard
import com.cinefin.mobile.ui.components.PosterCard
import com.cinefin.mobile.ui.components.RatingPill
import com.cinefin.mobile.ui.components.SectionHeader
import com.cinefin.mobile.ui.i18n.LocalStrings
import com.cinefin.mobile.ui.theme.CinefinColors
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    itemId: String,
    repository: JellyfinRepository,
    watchlistIds: Set<String>,
    showRatings: Boolean,
    onToggleWatchlist: (String) -> Boolean,
    onBack: () -> Unit,
    onPlay: (BaseItemDto, String?, Boolean, Boolean) -> Unit, // item, mediaSourceId, preferSubs, fromStart
    onOpenItem: (BaseItemDto) -> Unit,
    onOpenCollection: (String, String) -> Unit,
    onOpenPerson: (String, String) -> Unit,
    onGoHome: () -> Unit = {}
) {
    val s = LocalStrings.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var item by remember(itemId) { mutableStateOf<BaseItemDto?>(null) }
    var similar by remember(itemId) { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var specialFeatures by remember(itemId) { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var dynamicAccentColor by remember(itemId) { mutableStateOf<Color?>(null) }
    var moreByDir by remember(itemId) { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var collections by remember(itemId) { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var seasons by remember(itemId) { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var allEpisodes by remember(itemId) { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var selectedSeasonKey by remember(itemId) { mutableStateOf<String?>(null) }
    var isLoadingSeries by remember(itemId) { mutableStateOf(false) }
    var selectedSourceId by remember(itemId) { mutableStateOf<String?>(null) }
    var filmAffinityRating by remember(itemId) { mutableStateOf<String?>(null) }
    var showTrailer by remember(itemId) { mutableStateOf(false) }
    var showSyncPlay by remember(itemId) { mutableStateOf(false) }
    var error by remember(itemId) { mutableStateOf<String?>(null) }

    fun seasonKeyForEp(ep: BaseItemDto, sList: List<BaseItemDto>): String {
        val byId = ep.seasonId?.takeIf { sid -> sList.any { it.id == sid } }
        if (byId != null) return byId
        val num = ep.parentIndexNumber ?: 1
        return sList.firstOrNull { (it.indexNumber ?: 1) == num }?.id ?: "S$num"
    }

    val effectiveSeasons = remember(seasons, allEpisodes) {
        if (seasons.isNotEmpty()) seasons.map { it.id to it.name }
        else allEpisodes.mapNotNull { it.parentIndexNumber }.distinct().sorted()
            .map { n -> "S$n" to if (n == 0) "Especiales" else "Temporada $n" }
    }

    val episodesBySeason = remember(effectiveSeasons, allEpisodes, seasons) {
        val map = LinkedHashMap<String, List<BaseItemDto>>()
        effectiveSeasons.forEach { (k, _) -> map[k] = emptyList() }
        allEpisodes.groupBy { seasonKeyForEp(it, seasons) }.forEach { (k, eps) ->
            map[k] = eps.sortedWith(compareBy<BaseItemDto> { it.parentIndexNumber ?: 0 }.thenBy { it.indexNumber ?: 0 })
        }
        map
    }

    val visibleEpisodes = remember(selectedSeasonKey, episodesBySeason, allEpisodes) {
        when (selectedSeasonKey) {
            "ALL" -> allEpisodes.sortedWith(compareBy<BaseItemDto> { it.parentIndexNumber ?: 0 }.thenBy { it.indexNumber ?: 0 })
            null -> emptyList()
            else -> episodesBySeason[selectedSeasonKey].orEmpty()
        }
    }

    LaunchedEffect(itemId) {
        error = null
        val detail = repository.getItemDetail(itemId).getOrElse {
            error = it.message
            return@LaunchedEffect
        }
        item = detail
        selectedSourceId = detail.mediaSources.firstOrNull()?.id

        // Load series seasons + ALL episodes in parallel in one single batch call (0ms tab switch!)
        if (detail.type == "Series") {
            isLoadingSeries = true
            launch {
                coroutineScope {
                    val sDef = async { repository.getSeasons(itemId).getOrDefault(emptyList()) }
                    val epDef = async { repository.getEpisodes(itemId, seasonId = null).getOrDefault(emptyList()) }
                    val sList = sDef.await()
                    val epList = epDef.await().sortedWith(
                        compareBy<BaseItemDto> { it.parentIndexNumber ?: 0 }.thenBy { it.indexNumber ?: 0 }
                    )
                    seasons = sList
                    allEpisodes = epList
                    val nextEp = epList.firstOrNull { it.userData?.played != true } ?: epList.firstOrNull()
                    selectedSeasonKey = when {
                        nextEp != null -> seasonKeyForEp(nextEp, sList)
                        sList.isNotEmpty() -> sList.first().id
                        epList.isNotEmpty() -> "S${epList.first().parentIndexNumber ?: 1}"
                        else -> null
                    }
                    isLoadingSeries = false
                }
            }
        }

        // Load secondary rows asynchronously without blocking header/episodes
        launch { similar = repository.getSimilarItems(itemId).getOrDefault(emptyList()) }
        launch { specialFeatures = repository.getSpecialFeatures(itemId).getOrDefault(emptyList()) }
        launch { collections = repository.getCollectionsForItem(itemId).getOrDefault(emptyList()) }
        val dirId = detail.directors.firstOrNull()?.id
        if (dirId != null) {
            launch {
                moreByDir = repository.getItemsByPerson(dirId).getOrDefault(emptyList()).filter { it.id != detail.id }
            }
        }
    }

    LaunchedEffect(item?.id) {
        val cur = item ?: return@LaunchedEffect
        val imdbId = cur.providerIds["Imdb"] ?: cur.providerIds["imdb"]
        if (!imdbId.isNullOrBlank()) {
            filmAffinityRating = ExternalRatings.getFilmAffinityRating(imdbId)
        }
    }

    val current = item
    if (current == null && error == null) {
        LoadingView(s.homeLoading)
        return
    }
    if (current == null && error != null) {
        ErrorView(error ?: "Error", s.retry) { onBack() }
        return
    }
    val dto = current ?: return

    val isFav = dto.userData?.isFavorite == true
    val isPlayed = dto.userData?.played == true
    val inWatchlist = watchlistIds.contains(dto.id)
    val resumable = (dto.userData?.playbackPositionTicks ?: 0L) > 600_000_000L
    val mins = ((dto.runTimeTicks ?: 0L) / 600_000_000L).toInt()
    val endsAt = remember(mins) {
        if (mins > 0) SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(System.currentTimeMillis() + mins * 60_000L))
        else null
    }
    val bg = repository.backdropImageUrl(dto, maxWidth = 1280)
    val poster = repository.primaryImageUrl(dto, maxWidth = 420)
    val sessionState by repository.prefs.state.collectAsState()
    LaunchedEffect(poster, bg, sessionState.dynamicAccent) {
        if (!sessionState.dynamicAccent) { dynamicAccentColor = null; return@LaunchedEffect }
        val srcUrl = poster ?: bg ?: return@LaunchedEffect
        val sampled = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val loader = coil.ImageLoader(ctx)
                val req = ImageRequest.Builder(ctx).data(srcUrl).size(48, 48).allowHardware(false).build()
                val bmp = (loader.execute(req).drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                    ?: return@runCatching null
                var rSum = 0.0; var gSum = 0.0; var bSum = 0.0; var wSum = 0.0
                for (y in 0 until bmp.height step 2) {
                    for (x in 0 until bmp.width step 2) {
                        val px = bmp.getPixel(x, y)
                        val r = android.graphics.Color.red(px)
                        val g = android.graphics.Color.green(px)
                        val b = android.graphics.Color.blue(px)
                        val mx = maxOf(r, g, b); val mn = minOf(r, g, b)
                        val sat = if (mx > 0) (mx - mn).toDouble() / mx else 0.0
                        val lum = (r + g + b) / 3.0
                        val w = if (lum in 28.0..235.0) (0.4 + sat * 2.5) else 0.05
                        rSum += r * w; gSum += g * w; bSum += b * w; wSum += w
                    }
                }
                if (wSum > 0) Color((rSum / wSum).toInt().coerceIn(0, 255), (gSum / wSum).toInt().coerceIn(0, 255), (bSum / wSum).toInt().coerceIn(0, 255))
                else null
            }.getOrNull()
        }
        dynamicAccentColor = sampled
    }
    val rtScore = dto.criticRating?.roundToInt()
    val targetPlayItem = if (dto.type == "Series") (allEpisodes.firstOrNull { it.userData?.played != true } ?: allEpisodes.firstOrNull() ?: dto) else dto

    Box(modifier = Modifier.fillMaxSize().background(CinefinColors.Background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Backdrop + Header
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (bg != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(ctx).data(bg).crossfade(true).build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(290.dp)
                        )
                    } else {
                        Spacer(Modifier.fillMaxWidth().height(120.dp))
                    }
                    dynamicAccentColor?.let { tint ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(tint.copy(alpha = 0.30f), Color.Transparent),
                                        radius = 600f
                                    )
                                )
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth().height(290.dp).background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.5f),
                                0.55f to CinefinColors.Background.copy(alpha = 0.72f),
                                1f to CinefinColors.Background
                            )
                        )
                    )
                    Row(
                        modifier = Modifier.statusBarsPadding().padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back, tint = CinefinColors.TextPrimary)
                        }
                        IconButton(
                            onClick = onGoHome,
                            modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = if (s.isEnglish) "Home" else "Inicio", tint = CinefinColors.TextPrimary)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 155.dp, start = 16.dp, end = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (poster != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(ctx).data(poster).crossfade(true).build(),
                                contentDescription = dto.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(106.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CinefinColors.SurfaceElevated)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (dto.genres.isNotEmpty()) {
                                Text(
                                    dto.genres.take(3).joinToString(" · ").uppercase(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CinefinColors.Accent,
                                    letterSpacing = 1.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                dto.name,
                                style = MaterialTheme.typography.headlineMedium,
                                fontSize = 23.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!dto.originalTitle.isNullOrBlank() && dto.originalTitle != dto.name) {
                                Text(
                                    dto.originalTitle,
                                    fontSize = 12.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = CinefinColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Metadata, Ratings, Actions
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val infoLine = listOfNotNull(
                        dto.productionYear?.toString(),
                        dto.normalizedCountries.firstOrNull(),
                        dto.formattedRuntime,
                        dto.officialRating
                    ).joinToString(" · ")
                    if (infoLine.isNotBlank()) {
                        Text(infoLine, fontSize = 13.sp, color = CinefinColors.TextSecondary)
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        endsAt?.let { RatingPill(value = "${s.endsAt} $it") }
                        dto.communityRating?.let {
                            RatingPill(label = "IMDb", value = "%.1f".format(it), showStar = true)
                        }
                        rtScore?.let {
                            RatingPill(label = "RT", value = "$it%", accentColor = CinefinColors.Danger)
                        }
                        filmAffinityRating?.let {
                            RatingPill(label = "FA", value = it, accentColor = CinefinColors.Accent)
                        }
                    }

                    val awardBadges = remember(dto.id, dto.tags, dto.overview, dto.taglines) {
                        extractAwardBadgesMobile(dto)
                    }
                    if (awardBadges.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            awardBadges.forEach { badge ->
                                RatingPill(value = badge, accentColor = CinefinColors.Gold, showStar = true)
                            }
                        }
                    }

                    if (dto.directors.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                s.directedBy,
                                fontSize = 13.sp,
                                color = CinefinColors.TextMuted,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            dto.directors.forEach { dir ->
                                MobileChip(dir.name, false) { onOpenPerson(dir.id, dir.name) }
                            }
                        }
                    }

                    if (dto.mediaSources.size > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            EyebrowText(s.versionLabel)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                dto.mediaSources.forEach { src ->
                                    val sizeGb = src.size?.let { "%.1f GB".format(it / 1_073_741_824.0) }
                                    val label = listOfNotNull(
                                        src.container?.uppercase(),
                                        sizeGb,
                                        src.name?.take(18)
                                    ).joinToString(" · ")
                                    MobileChip(label, selectedSourceId == src.id) { selectedSourceId = src.id }
                                }
                            }
                        }
                    }

                    if (dto.isEpisode && !dto.seriesId.isNullOrBlank()) {
                        CinefinButton(
                            text = if (s.isEnglish) {
                                dto.seriesName?.let { "Full series: $it" } ?: "Go to full series"
                            } else {
                                dto.seriesName?.let { "Ver serie completa: $it" } ?: "Ver toda la serie"
                            },
                            icon = Icons.Rounded.Tv,
                            onClick = {
                                onOpenItem(
                                    BaseItemDto(
                                        id = dto.seriesId,
                                        name = dto.seriesName ?: "Serie",
                                        type = "Series"
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Primary Play buttons (Spanish + Subtitles)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CinefinButton(
                            text = s.playSpanish,
                            onClick = { onPlay(targetPlayItem, selectedSourceId, false, false) },
                            icon = Icons.Rounded.PlayArrow,
                            primary = true,
                            modifier = Modifier.weight(1f)
                        )
                        CinefinButton(
                            text = s.playWithSubs,
                            onClick = { onPlay(targetPlayItem, selectedSourceId, true, false) },
                            icon = Icons.Rounded.Subtitles,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Secondary actions
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (resumable) {
                            CinefinButton(
                                text = s.fromStart,
                                icon = Icons.Rounded.Replay,
                                onClick = { onPlay(targetPlayItem, selectedSourceId, false, true) }
                            )
                        }
                        CinefinButton(
                            text = s.trailer,
                            icon = Icons.Rounded.VideoLibrary,
                            onClick = { showTrailer = true }
                        )
                        CinefinButton(
                            text = if (s.isEnglish) "Watch together" else "Ver en grupo",
                            icon = Icons.Rounded.Groups,
                            onClick = { showSyncPlay = true }
                        )
                        if (dto.type != "Series") {
                            CinefinButton(
                                text = if (s.isEnglish) "Download" else "Descargar",
                                icon = Icons.Rounded.Download,
                                onClick = {
                                    val base = repository.session.serverUrl.trimEnd('/')
                                    val tok = Uri.encode(repository.session.accessToken)
                                    val srcId = selectedSourceId ?: dto.mediaSources.firstOrNull()?.id
                                    val msParam = if (!srcId.isNullOrBlank()) "&MediaSourceId=${Uri.encode(srcId)}" else ""
                                    val ext = dto.mediaSources.firstOrNull { it.id == srcId }?.container?.takeIf { it.isNotBlank() } ?: "mkv"
                                    val safeName = dto.name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
                                    val fileName = "$safeName${dto.productionYear?.let { " ($it)" } ?: ""}.$ext"
                                    val url = "$base/Videos/${dto.id}/stream?static=true$msParam&api_key=$tok"
                                    runCatching {
                                        val req = DownloadManager.Request(Uri.parse(url))
                                            .setTitle(dto.name)
                                            .setDescription("Cinefin · $fileName")
                                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                            .setDestinationInExternalFilesDir(ctx, Environment.DIRECTORY_MOVIES, "Cinefin/$fileName")
                                        val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                        dm.enqueue(req)
                                        Toast.makeText(ctx, if (s.isEnglish) "Downloading $fileName…" else "Descargando $fileName…", Toast.LENGTH_SHORT).show()
                                    }.onFailure { err ->
                                        Toast.makeText(ctx, "Error: ${err.message}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                        CinefinButton(
                            text = if (inWatchlist) s.inWatchlist else s.watchLater,
                            icon = if (inWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            onClick = { onToggleWatchlist(dto.id) }
                        )
                        CinefinButton(
                            text = if (isFav) s.inFavorites else s.favorite,
                            icon = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            onClick = {
                                scope.launch {
                                    repository.toggleFavorite(dto.id, isFav).onSuccess { newFav ->
                                        item = dto.copy(userData = (dto.userData ?: com.cinefin.mobile.data.model.UserItemDataDto()).copy(isFavorite = newFav))
                                    }
                                }
                            }
                        )
                        CinefinButton(
                            text = if (isPlayed) s.watched else s.markWatched,
                            icon = Icons.Rounded.Check,
                            onClick = {
                                scope.launch {
                                    repository.togglePlayed(dto.id, isPlayed).onSuccess { newPlayed ->
                                        item = dto.copy(userData = (dto.userData ?: com.cinefin.mobile.data.model.UserItemDataDto()).copy(played = newPlayed))
                                    }
                                }
                            }
                        )
                    }

                    if (!dto.overview.isNullOrBlank()) {
                        Text(dto.overview, style = MaterialTheme.typography.bodyLarge, lineHeight = 22.sp)
                    }
                }
            }

            // #1 Suggested Double Feature (Movies)
            if (dto.type == "Movie") {
                val doubleFeature = similar.firstOrNull { it.type == "Movie" && it.userData?.played != true }
                    ?: moreByDir.firstOrNull { it.type == "Movie" && it.userData?.played != true }
                    ?: similar.firstOrNull { it.type == "Movie" }
                if (doubleFeature != null) {
                    item {
                        val dfMins = ((doubleFeature.runTimeTicks ?: 0L) / 600_000_000L).toInt()
                        val totalMins = mins + dfMins
                        val endsBoth = remember(totalMins) {
                            if (totalMins > 0) SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(System.currentTimeMillis() + totalMins * 60_000L)) else null
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clickable { onOpenItem(doubleFeature) },
                            shape = RoundedCornerShape(12.dp),
                            color = CinefinColors.Surface,
                            border = BorderStroke(1.dp, CinefinColors.Accent.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val dfImg = repository.primaryImageUrl(doubleFeature, maxWidth = 200)
                                if (dfImg != null) {
                                    AsyncImage(
                                        model = dfImg,
                                        contentDescription = doubleFeature.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.width(54.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(6.dp))
                                    )
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    EyebrowText(if (s.isEnglish) "DOUBLE FEATURE" else "DOBLE SESIÓN SUGERIDA")
                                    Text("${dto.name} + ${doubleFeature.name}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CinefinColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    endsBoth?.let {
                                        Text("${totalMins / 60}h ${totalMins % 60}m · ${if (s.isEnglish) "Both end at" else "Acaban juntas"} $it", fontSize = 11.sp, color = CinefinColors.AccentFocus)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Seasons & Episodes (Series) — single fast batch load, instant 0ms tab switching, all seasons & episodes
            if (dto.type == "Series") {
                item {
                    val epRowState = rememberLazyListState()
                    val totalWatched = remember(allEpisodes) { allEpisodes.count { it.isPlayed } }
                    val nextEpBanner = remember(allEpisodes) { allEpisodes.firstOrNull { it.userData?.played != true } ?: allEpisodes.firstOrNull() }
                    Spacer(Modifier.height(10.dp))
                    if (nextEpBanner != null && !isLoadingSeries) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clickable { onPlay(nextEpBanner, null, false, false) },
                            shape = RoundedCornerShape(12.dp),
                            color = CinefinColors.Surface,
                            border = BorderStroke(1.dp, CinefinColors.Accent.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    EyebrowText(if (s.isEnglish) "NEXT EPISODE" else "PRÓXIMO EPISODIO")
                                    Text("T${nextEpBanner.parentIndexNumber ?: 1}·E${nextEpBanner.indexNumber ?: 1} — ${nextEpBanner.name}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CinefinColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Rounded.PlayArrow, null, tint = CinefinColors.AccentFocus)
                            }
                        }
                    }
                    SectionHeader(
                        title = if (s.isEnglish) "Seasons & episodes" else "Temporadas y episodios",
                        eyebrow = when {
                            isLoadingSeries -> if (s.isEnglish) "LOADING…" else "CARGANDO…"
                            effectiveSeasons.isNotEmpty() -> "${effectiveSeasons.size} ${if (s.isEnglish) "SEASONS" else "TEMP."} · ${allEpisodes.size} EP. · $totalWatched ${if (s.isEnglish) "WATCHED" else "VISTOS"}"
                            else -> "SERIES"
                        },
                        actionLabel = if (selectedSeasonKey != null && selectedSeasonKey != "ALL" && visibleEpisodes.isNotEmpty()) {
                            val allPlayed = visibleEpisodes.all { it.isPlayed }
                            if (allPlayed) (if (s.isEnglish) "Unwatch" else "No vista") else (if (s.isEnglish) "Mark all" else "Temp. vista")
                        } else null,
                        onScrollLeft = if (visibleEpisodes.isNotEmpty()) ({ scope.launch { epRowState.animateScrollBy(-460f) } }) else null,
                        onScrollRight = if (visibleEpisodes.isNotEmpty()) ({ scope.launch { epRowState.animateScrollBy(460f) } }) else null,
                        onAction = if (selectedSeasonKey != null && selectedSeasonKey != "ALL" && visibleEpisodes.isNotEmpty()) ({
                            val targets = visibleEpisodes
                            val allPlayed = targets.all { it.isPlayed }
                            scope.launch {
                                coroutineScope {
                                    targets.map { ep -> async { repository.togglePlayed(ep.id, allPlayed) } }.forEach { it.await() }
                                }
                                val ids = targets.map { it.id }.toSet()
                                allEpisodes = allEpisodes.map { ep ->
                                    if (ep.id in ids) ep.copy(userData = (ep.userData ?: com.cinefin.mobile.data.model.UserItemDataDto()).copy(played = !allPlayed))
                                    else ep
                                }
                            }
                        }) else null
                    )
                    if (isLoadingSeries && allEpisodes.isEmpty()) {
                        Text(
                            if (s.isEnglish) "Loading all seasons and episodes…" else "Cargando todas las temporadas y capítulos…",
                            color = CinefinColors.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    } else if (effectiveSeasons.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(effectiveSeasons, key = { it.first }) { (sKey, sName) ->
                                val sEps = episodesBySeason[sKey].orEmpty()
                                val sWatched = sEps.count { it.isPlayed }
                                val countTag = if (sEps.isNotEmpty()) " ($sWatched/${sEps.size})" else ""
                                MobileChip("$sName$countTag", selectedSeasonKey == sKey) {
                                    selectedSeasonKey = sKey
                                }
                            }
                            if (effectiveSeasons.size > 1 && allEpisodes.isNotEmpty()) {
                                item(key = "ALL") {
                                    MobileChip(if (s.isEnglish) "All (${allEpisodes.size})" else "Todas (${allEpisodes.size})", selectedSeasonKey == "ALL") {
                                        selectedSeasonKey = "ALL"
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyRow(
                            state = epRowState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(visibleEpisodes, key = { it.id }) { ep ->
                                val code = if (selectedSeasonKey == "ALL") {
                                    "T${ep.parentIndexNumber ?: 1}·E${ep.indexNumber ?: 1}"
                                } else "Ep. ${ep.indexNumber ?: 1}"
                                LandscapeCard(
                                    item = ep,
                                    repository = repository,
                                    subtitle = listOfNotNull(code, ep.name.takeIf { it.isNotBlank() }, ep.formattedRuntime).joinToString(" · "),
                                    onClick = { onPlay(ep, null, false, false) }
                                )
                            }
                        }
                    }
                }
            }

            // Extras & SpecialFeatures (Criterion-style bonus content)
            if (specialFeatures.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(
                        title = if (s.isEnglish) "Extras & special features" else "Extras y contenido adicional",
                        eyebrow = "${specialFeatures.size} EXTRAS"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(specialFeatures, key = { "sf_${it.id}" }) { extra ->
                            LandscapeCard(
                                item = extra,
                                repository = repository,
                                subtitle = extra.formattedRuntime ?: "Extra",
                                onClick = { onPlay(extra, null, false, false) }
                            )
                        }
                    }
                }
            }

            // Cast (ALL cast members + horizontal scroll buttons)
            val cast = dto.people.filter { it.type == "Actor" }
            if (cast.isNotEmpty()) {
                item {
                    val castRowState = rememberLazyListState()
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(
                        title = s.castTitle,
                        eyebrow = "${cast.size} ${if (s.isEnglish) "ACTORS" else "INTÉRPRETES"}",
                        onScrollLeft = { scope.launch { castRowState.animateScrollBy(-420f) } },
                        onScrollRight = { scope.launch { castRowState.animateScrollBy(420f) } }
                    )
                    LazyRow(
                        state = castRowState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(cast, key = { "${it.id}-${it.role}-${it.name}" }) { p ->
                            PersonAvatarCard(p.id, p.name, p.role, p.primaryImageTag, repository) {
                                onOpenPerson(p.id, p.name)
                            }
                        }
                    }
                }
            }

            // Ordered bottom strips: 1. Afines -> 2. Más del director -> 3. En colecciones
            if (similar.isNotEmpty()) {
                item {
                    val simRowState = rememberLazyListState()
                    Spacer(Modifier.height(20.dp))
                    SectionHeader(
                        title = s.similarTitle,
                        eyebrow = s.similarEyebrow,
                        onScrollLeft = { scope.launch { simRowState.animateScrollBy(-420f) } },
                        onScrollRight = { scope.launch { simRowState.animateScrollBy(420f) } }
                    )
                    LazyRow(
                        state = simRowState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(similar, key = { it.id }) { sim ->
                            PosterCard(sim, repository, showRatings = showRatings, onClick = { onOpenItem(sim) })
                        }
                    }
                }
            }

            val mainDir = dto.directors.firstOrNull()
            if (moreByDir.isNotEmpty() && mainDir != null) {
                item {
                    val dirRowState = rememberLazyListState()
                    Spacer(Modifier.height(20.dp))
                    SectionHeader(
                        title = "${s.moreByDirector} ${mainDir.name}",
                        eyebrow = s.moreByDirectorEyebrow,
                        actionLabel = s.viewFilmography,
                        onScrollLeft = { scope.launch { dirRowState.animateScrollBy(-420f) } },
                        onScrollRight = { scope.launch { dirRowState.animateScrollBy(420f) } }
                    ) {
                        onOpenPerson(mainDir.id, mainDir.name)
                    }
                    LazyRow(
                        state = dirRowState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(moreByDir, key = { it.id }) { m ->
                            PosterCard(m, repository, showRatings = showRatings, onClick = { onOpenItem(m) })
                        }
                    }
                }
            }

            if (collections.isNotEmpty()) {
                item {
                    val colRowState = rememberLazyListState()
                    Spacer(Modifier.height(20.dp))
                    SectionHeader(
                        title = s.inCollectionsTitle,
                        eyebrow = s.collectionsTitle.uppercase(),
                        onScrollLeft = { scope.launch { colRowState.animateScrollBy(-420f) } },
                        onScrollRight = { scope.launch { colRowState.animateScrollBy(420f) } }
                    )
                    LazyRow(
                        state = colRowState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(collections, key = { it.id }) { col ->
                            PosterCard(col, repository, showRatings = false, onClick = { onOpenCollection(col.id, col.name) })
                        }
                    }
                }
            }
        }

        if (showTrailer) {
            TrailerPlayerOverlay(
                title = dto.name,
                year = dto.productionYear,
                director = dto.directors.firstOrNull()?.name,
                remoteTrailerUrls = dto.remoteTrailers.mapNotNull { it.url }.filter { it.isNotBlank() },
                onDismiss = { showTrailer = false }
            )
        }

        if (showSyncPlay) {
            SyncPlayDialog(
                repository = repository,
                onDismiss = { showSyncPlay = false }
            )
        }
    }
}

private fun extractAwardBadgesMobile(dto: BaseItemDto): List<String> {
    val haystack = buildString {
        append(dto.tags.joinToString(" "))
        append(" ")
        append(dto.taglines.joinToString(" "))
        append(" ")
        append(dto.overview.orEmpty())
    }.lowercase()
    if (haystack.isBlank()) return emptyList()
    val rules = listOf(
        "Palma de Oro" to listOf("palma de oro", "palme d'or", "palme dor"),
        "León de Oro" to listOf("león de oro", "leon de oro", "golden lion"),
        "Oso de Oro" to listOf("oso de oro", "golden bear"),
        "Concha de Oro" to listOf("concha de oro", "golden shell"),
        "Oscar" to listOf("premio oscar", "premios oscar", "óscar", "academy award", "ganadora del oscar", "ganador del oscar", "oscar a la mejor", "oscar al mejor"),
        "Goya" to listOf("premio goya", "premios goya", "ganadora del goya", "ganador del goya", "goya a la mejor", "goya al mejor"),
        "Globo de Oro" to listOf("globo de oro", "globos de oro", "golden globe"),
        "BAFTA" to listOf("bafta"),
        "César" to listOf("premio césar", "premios césar", "cesar award"),
        "Cannes" to listOf("festival de cannes", "cannes"),
        "Venecia" to listOf("festival de venecia", "mostra de venecia", "venice film festival"),
        "San Sebastián" to listOf("festival de san sebastián", "san sebastian", "donostia")
    )
    val matched = mutableListOf<String>()
    for ((label, patterns) in rules) {
        if (patterns.any { haystack.contains(it) }) {
            if (label == "Cannes" && matched.contains("Palma de Oro")) continue
            if (label == "Venecia" && matched.contains("León de Oro")) continue
            if (label == "San Sebastián" && matched.contains("Concha de Oro")) continue
            matched.add(label)
            if (matched.size >= 4) break
        }
    }
    return matched
}
