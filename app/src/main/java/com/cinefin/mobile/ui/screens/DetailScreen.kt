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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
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
    onOpenPerson: (String, String) -> Unit
) {
    val s = LocalStrings.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var item by remember(itemId) { mutableStateOf<BaseItemDto?>(null) }
    var similar by remember(itemId) { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var moreByDir by remember(itemId) { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var collections by remember(itemId) { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var seasons by remember(itemId) { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var selectedSeasonId by remember(itemId) { mutableStateOf<String?>(null) }
    var episodes by remember(itemId) { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var selectedSourceId by remember(itemId) { mutableStateOf<String?>(null) }
    var filmAffinityRating by remember(itemId) { mutableStateOf<String?>(null) }
    var showTrailer by remember(itemId) { mutableStateOf(false) }
    var error by remember(itemId) { mutableStateOf<String?>(null) }

    LaunchedEffect(itemId) {
        error = null
        val detail = repository.getItemDetail(itemId).getOrElse {
            error = it.message
            return@LaunchedEffect
        }
        item = detail
        selectedSourceId = detail.mediaSources.firstOrNull()?.id

        coroutineScope {
            val simJob = async { repository.getSimilarItems(itemId).getOrDefault(emptyList()) }
            val colJob = async { repository.getCollectionsForItem(itemId).getOrDefault(emptyList()) }
            val dirId = detail.directors.firstOrNull()?.id
            val dirJob = async {
                if (dirId != null) {
                    repository.getItemsByPerson(dirId).getOrDefault(emptyList()).filter { it.id != detail.id }
                } else emptyList()
            }
            val seasonJob = async {
                if (detail.type == "Series") repository.getSeasons(itemId).getOrDefault(emptyList()) else emptyList()
            }
            similar = simJob.await()
            collections = colJob.await()
            moreByDir = dirJob.await()
            seasons = seasonJob.await()
            seasons.firstOrNull()?.let { first ->
                selectedSeasonId = first.id
                episodes = repository.getEpisodes(itemId, first.id).getOrDefault(emptyList())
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
    val rtScore = dto.criticRating?.roundToInt()
    val targetPlayItem = if (dto.type == "Series") (episodes.firstOrNull { it.userData?.played != true } ?: episodes.firstOrNull() ?: dto) else dto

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
                    Box(
                        modifier = Modifier.fillMaxWidth().height(290.dp).background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.5f),
                                0.55f to CinefinColors.Background.copy(alpha = 0.72f),
                                1f to CinefinColors.Background
                            )
                        )
                    )
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back, tint = CinefinColors.TextPrimary)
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

            // Seasons & Episodes (Series)
            if (seasons.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(10.dp))
                    SectionHeader(if (s.isEnglish) "Episodes" else "Episodios", "SERIES")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(seasons, key = { it.id }) { sea ->
                            MobileChip(sea.name, selectedSeasonId == sea.id) {
                                selectedSeasonId = sea.id
                                scope.launch {
                                    episodes = repository.getEpisodes(dto.id, sea.id).getOrDefault(emptyList())
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(episodes, key = { it.id }) { ep ->
                            LandscapeCard(
                                item = ep,
                                repository = repository,
                                subtitle = listOfNotNull("Ep. ${ep.indexNumber ?: 1}", ep.formattedRuntime).joinToString(" · "),
                                onClick = { onPlay(ep, null, false, false) }
                            )
                        }
                    }
                }
            }

            // Cast
            val cast = dto.people.filter { it.type == "Actor" }
            if (cast.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(s.castTitle, "ACTOR")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(cast.take(18), key = { "${it.id}-${it.role}" }) { p ->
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
                    Spacer(Modifier.height(20.dp))
                    SectionHeader(s.similarTitle, s.similarEyebrow)
                    LazyRow(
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
                    Spacer(Modifier.height(20.dp))
                    SectionHeader("${s.moreByDirector} ${mainDir.name}", s.moreByDirectorEyebrow, s.viewFilmography) {
                        onOpenPerson(mainDir.id, mainDir.name)
                    }
                    LazyRow(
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
                    Spacer(Modifier.height(20.dp))
                    SectionHeader(s.inCollectionsTitle, s.collectionsTitle.uppercase())
                    LazyRow(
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
