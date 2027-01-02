package com.cinefin.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cinefin.mobile.data.api.HomeFeedData
import com.cinefin.mobile.data.api.JellyfinRepository
import com.cinefin.mobile.data.model.BaseItemDto
import com.cinefin.mobile.ui.components.CinefinBrandLogo
import com.cinefin.mobile.ui.components.CinefinButton
import com.cinefin.mobile.ui.components.ErrorView
import com.cinefin.mobile.ui.components.EyebrowText
import com.cinefin.mobile.ui.components.LandscapeCard
import com.cinefin.mobile.ui.components.LoadingView
import com.cinefin.mobile.ui.components.PosterCard
import com.cinefin.mobile.ui.components.RatingPill
import com.cinefin.mobile.ui.components.SectionHeader
import com.cinefin.mobile.ui.i18n.LocalStrings
import com.cinefin.mobile.ui.theme.CinefinColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    repository: JellyfinRepository,
    showRatings: Boolean,
    onOpenItem: (BaseItemDto) -> Unit,
    onPlayItem: (BaseItemDto) -> Unit,
    onOpenCollection: (String, String) -> Unit,
    onOpenCollections: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenRandomPicker: () -> Unit,
    onToggleWatchlist: (String) -> Unit = {},
    onOpenExplorer: (String) -> Unit = {}
) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var feed by remember { mutableStateOf<HomeFeedData?>(repository.loadCachedHomeFeed()) }
    var error by remember { mutableStateOf<String?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }

    fun load(refresh: Boolean = false) {
        if (refresh) isRefreshing = true
        error = null
        scope.launch {
            repository.getHomeFeed()
                .onSuccess { feed = it }
                .onFailure { if (feed == null) error = it.message }
            isRefreshing = false
        }
    }

    LaunchedEffect(refreshKey) { load(false) }

    val data = feed
    if (data == null && error == null) {
        LoadingView(s.homeLoading)
        return
    }
    if (data == null && error != null) {
        ErrorView(error ?: "Error", s.retry) { refreshKey++ }
        return
    }
    val home = data ?: return

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { load(true) },
        modifier = Modifier.fillMaxSize().background(CinefinColors.Background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            if (home.heroItems.isNotEmpty()) {
                item {
                    MobileHeroCarousel(
                        items = home.heroItems,
                        repository = repository,
                        onPlay = onPlayItem,
                        onDetails = onOpenItem,
                        onRandom = onOpenRandomPicker
                    )
                }
            } else {
                item {
                    Box(Modifier.statusBarsPadding().padding(16.dp)) { CinefinBrandLogo() }
                }
            }

            if (home.watchlistItems.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(s.watchlistTitle, "${home.watchlistItems.size} ${if (s.isEnglish) "TITLES" else "TÍTULOS"}")
                    PosterRow(
                        items = home.watchlistItems,
                        repository = repository,
                        showRatings = showRatings,
                        onClick = onOpenItem,
                        onRemove = { item ->
                            onToggleWatchlist(item.id)
                            feed = home.copy(watchlistItems = home.watchlistItems.filterNot { it.id == item.id })
                        },
                        removeContentDescription = if (s.isEnglish) "Remove from Watchlist" else "Quitar de Ver más tarde"
                    )
                }
            }

            if (home.resumeItems.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(s.resumeTitle, s.resumeEyebrow)
                    LandscapeRow(
                        items = home.resumeItems,
                        repository = repository,
                        onClick = onPlayItem,
                        onRemove = { item ->
                            scope.launch {
                                repository.removeFromResume(item.id)
                                feed = home.copy(resumeItems = home.resumeItems.filterNot { it.id == item.id })
                            }
                        }
                    )
                }
            }

            if (home.nextUpItems.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(s.nextUpTitle, "SERIES")
                    LandscapeRow(home.nextUpItems, repository, onOpenItem)
                }
            }

            if (home.recommendedItems.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(
                        if (s.isEnglish) "Recommended for you today" else "Recomendado para ti hoy",
                        if (s.isEnglish) "FOR YOU · DAILY PICKS" else "PARA TI · HOY"
                    )
                    PosterRow(home.recommendedItems, repository, showRatings, onOpenItem)
                }
            }

            if (home.hiddenGems.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(s.hiddenGemsTitle, s.hiddenGemsEyebrow)
                    PosterRow(home.hiddenGems, repository, showRatings, onOpenItem)
                }
            }

            if (home.anniversaryItems.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(s.onThisDayTitle, s.onThisDayEyebrow)
                    PosterRow(home.anniversaryItems, repository, showRatings, onOpenItem)
                }
            }

            if (home.seasonalItems.isNotEmpty() && !home.seasonalTitle.isNullOrBlank()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(home.seasonalTitle, if (s.isEnglish) "SEASONAL" else "TEMPORADA")
                    PosterRow(home.seasonalItems, repository, showRatings, onOpenItem)
                }
            }

            if (home.awardsItems.isNotEmpty() && !home.awardsTitle.isNullOrBlank()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(home.awardsTitle, home.awardsEyebrow)
                    PosterRow(home.awardsItems, repository, showRatings, onOpenItem)
                }
            }

            if (home.festivalItems.isNotEmpty() && !home.festivalTitle.isNullOrBlank()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(home.festivalTitle, home.festivalSubtitle)
                    PosterRow(home.festivalItems, repository, showRatings, onOpenItem)
                }
            }

            if (home.featuredCollections.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(s.collectionsTitle, if (s.isEnglish) "SELECTION" else "SELECCIÓN", s.seeAll) { onOpenCollections() }
                    PosterRow(home.featuredCollections, repository, false, onClick = { onOpenCollection(it.id, it.name) })
                }
            }

            if (home.latestMovies.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(s.latestMoviesTitle, s.latestMoviesEyebrow, s.exploreCatalog) { onOpenCatalog() }
                    PosterRow(home.latestMovies, repository, showRatings, onOpenItem)
                }
            }

            items(home.collectionRows, key = { it.first.id }) { (col, colItems) ->
                Spacer(Modifier.height(18.dp))
                SectionHeader(col.name, s.featuredCollectionEyebrow, s.viewCollection) {
                    onOpenCollection(col.id, col.name)
                }
                PosterRow(colItems, repository, showRatings, onOpenItem)
            }

            item {
                Spacer(Modifier.height(18.dp))
                SectionHeader(
                    if (s.isEnglish) "Discover your library" else "Descubre tu filmoteca",
                    if (s.isEnglish) "CINEPHILE EXPLORER" else "EXPLORADOR CINÉFILO"
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { CinefinButton(text = if (s.isEnglish) "Six degrees" else "Seis grados", onClick = { onOpenExplorer("sixdegrees") }) }
                    item { CinefinButton(text = if (s.isEnglish) "Cinema Atlas" else "Atlas cinéfilo", onClick = { onOpenExplorer("atlas") }) }
                    item { CinefinButton(text = if (s.isEnglish) "Cinephile DNA" else "ADN cinéfilo", onClick = { onOpenExplorer("dna") }) }
                    item { CinefinButton(text = if (s.isEnglish) "Film History" else "Historia del cine", onClick = { onOpenExplorer("historytimeline") }) }
                }
            }

            if (home.latestSeries.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(s.latestSeriesTitle, "SERIES")
                    PosterRow(home.latestSeries, repository, showRatings, onOpenItem)
                }
            }
        }
    }
}

@Composable
private fun MobileHeroCarousel(
    items: List<BaseItemDto>,
    repository: JellyfinRepository,
    onPlay: (BaseItemDto) -> Unit,
    onDetails: (BaseItemDto) -> Unit,
    onRandom: () -> Unit
) {
    val s = LocalStrings.current
    val ctx = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { items.size })

    LaunchedEffect(items.size) {
        if (items.size <= 1) return@LaunchedEffect
        while (true) {
            delay(8500)
            val next = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(next)
        }
    }

    Box(modifier = Modifier.fillMaxWidth().height(420.dp)) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val item = items[page]
            val bg = repository.backdropImageUrl(item, maxWidth = 1280)
            val logo = repository.logoImageUrl(item, maxWidth = 480)
            Box(modifier = Modifier.fillMaxSize().clickable { onDetails(item) }) {
                if (bg != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(ctx).data(bg).crossfade(true).build(),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.55f),
                            0.45f to Color.Black.copy(alpha = 0.2f),
                            0.78f to CinefinColors.Background.copy(alpha = 0.92f),
                            1f to CinefinColors.Background
                        )
                    )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EyebrowText(
                        s.topRecentEyebrow + (item.communityRating?.let { " · IMDb ${"%.1f".format(it)}" } ?: "")
                    )
                    if (logo != null) {
                        AsyncImage(
                            model = logo,
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            modifier = Modifier.height(54.dp).fillMaxWidth(0.72f)
                        )
                    } else {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.headlineLarge,
                            fontSize = 28.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val meta = listOfNotNull(
                        item.directors.firstOrNull()?.name,
                        item.productionYear?.toString(),
                        item.normalizedCountries.firstOrNull(),
                        item.formattedRuntime
                    ).joinToString(" · ")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (meta.isNotBlank()) {
                            Text(
                                meta,
                                fontSize = 12.sp,
                                color = CinefinColors.TextPrimary.copy(alpha = 0.86f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        item.communityRating?.let {
                            RatingPill(value = "%.1f".format(it), showStar = true)
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        CinefinButton(text = s.play, onClick = { onPlay(item) }, icon = Icons.Rounded.PlayArrow, primary = true)
                        CinefinButton(text = s.details, onClick = { onDetails(item) }, icon = Icons.Rounded.Info)
                        CinefinButton(text = "", onClick = onRandom, icon = Icons.Rounded.Casino)
                    }
                }
            }
        }

        // Top logo bar
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            CinefinBrandLogo()
        }

        // Pager dots
        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items.indices.forEach { i ->
                    val active = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(if (active) 20.dp else 7.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (active) CinefinColors.Accent else Color.White.copy(alpha = 0.3f))
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterRow(
    items: List<BaseItemDto>,
    repository: JellyfinRepository,
    showRatings: Boolean,
    onClick: (BaseItemDto) -> Unit,
    onRemove: ((BaseItemDto) -> Unit)? = null,
    removeContentDescription: String = ""
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items, key = { it.id }) { item ->
            Box {
                PosterCard(item = item, repository = repository, showRatings = showRatings, onClick = { onClick(item) })
                if (onRemove != null) {
                    IconButton(
                        onClick = { onRemove(item) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(26.dp)
                            .background(Color.Black.copy(alpha = 0.72f), CircleShape)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = removeContentDescription,
                            tint = CinefinColors.TextPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeRow(
    items: List<BaseItemDto>,
    repository: JellyfinRepository,
    onClick: (BaseItemDto) -> Unit,
    onRemove: ((BaseItemDto) -> Unit)? = null
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items, key = { it.id }) { item ->
            Box {
                LandscapeCard(item = item, repository = repository, onClick = { onClick(item) })
                if (onRemove != null) {
                    IconButton(
                        onClick = { onRemove(item) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(26.dp)
                            .background(Color.Black.copy(alpha = 0.72f), CircleShape)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Quitar de Seguir viendo",
                            tint = CinefinColors.TextPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
