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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cinefin.mobile.data.api.ElementumClient
import com.cinefin.mobile.data.api.ElementumConfig
import com.cinefin.mobile.data.api.ElementumEpisode
import com.cinefin.mobile.data.api.ElementumMediaItem
import com.cinefin.mobile.data.api.ElementumStream
import com.cinefin.mobile.data.api.ElementumTorrent
import com.cinefin.mobile.ui.components.CinefinButton
import com.cinefin.mobile.ui.components.CinefinFilmReelLoader
import com.cinefin.mobile.ui.components.ErrorView
import com.cinefin.mobile.ui.components.EyebrowText
import com.cinefin.mobile.ui.components.LoadingView
import com.cinefin.mobile.ui.components.MobileChip
import com.cinefin.mobile.ui.i18n.LocalStrings
import com.cinefin.mobile.ui.theme.CinefinColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private enum class MobileElTab { DISCOVER, SEARCH, FAVORITES, QUEUE }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ElementumScreen(
    config: ElementumConfig,
    favorites: List<ElementumMediaItem>,
    initialItem: ElementumMediaItem? = null,
    onConsumeInitialItem: () -> Unit = {},
    onToggleFavorite: (ElementumMediaItem) -> Unit,
    onPlayStream: (title: String, uri: String, type: String, tmdbId: Int, season: Int?, episode: Int?, streamName: String?) -> Unit
) {
    val s = LocalStrings.current
    val lang = if (s.isEnglish) "en" else "es"
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf(MobileElTab.DISCOVER) }
    var selected by remember { mutableStateOf<ElementumMediaItem?>(null) }

    LaunchedEffect(initialItem) {
        if (initialItem != null) {
            selected = initialItem
            onConsumeInitialItem()
        }
    }

    var filter by remember { mutableStateOf("movies_popular") }
    var discoverItems by remember { mutableStateOf<List<ElementumMediaItem>>(emptyList()) }
    var discoverLoading by remember { mutableStateOf(false) }
    var discoverLoadingMore by remember { mutableStateOf(false) }
    var discoverPage by remember { mutableIntStateOf(1) }
    var discoverTotalPages by remember { mutableIntStateOf(0) }
    var discoverHasMore by remember { mutableStateOf(false) }
    var discoverGen by remember { mutableIntStateOf(0) }
    var discoverErr by remember { mutableStateOf<String?>(null) }
    val discoverGridState = rememberLazyGridState()

    var query by remember { mutableStateOf("") }
    var searchType by remember { mutableStateOf("movie") }
    var searchItems by remember { mutableStateOf<List<ElementumMediaItem>>(emptyList()) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchLoadingMore by remember { mutableStateOf(false) }
    var searchPage by remember { mutableIntStateOf(1) }
    var searchTotalPages by remember { mutableIntStateOf(0) }
    var searchHasMore by remember { mutableStateOf(false) }
    var searchGen by remember { mutableIntStateOf(0) }
    var searchErr by remember { mutableStateOf<String?>(null) }
    var hasSearched by remember { mutableStateOf(false) }
    val searchGridState = rememberLazyGridState()

    var torrents by remember { mutableStateOf<List<ElementumTorrent>>(emptyList()) }
    var queueLoading by remember { mutableStateOf(false) }
    var queueErr by remember { mutableStateOf<String?>(null) }
    var queueTick by remember { mutableIntStateOf(0) }

    fun loadDiscover(reset: Boolean = true) {
        if (!reset && (discoverLoading || discoverLoadingMore || !discoverHasMore)) return
        val targetPage = if (reset) 1 else discoverPage + 1
        val gen = if (reset) ++discoverGen else discoverGen
        if (reset) {
            discoverLoading = true; discoverErr = null
            discoverHasMore = false; discoverTotalPages = 0; discoverPage = 1; discoverItems = emptyList()
        } else {
            discoverLoadingMore = true
        }
        val (media, list, genre) = when (filter) {
            "movies_trending" -> Triple("movies", "trending", null)
            "movies_top" -> Triple("movies", "top_rated", null)
            "movies_docs" -> Triple("movies", "by_genre", 99)
            "shows_popular" -> Triple("shows", "popular", null)
            "shows_on_air" -> Triple("shows", "on_the_air", null)
            "shows_docs" -> Triple("shows", "by_genre", 99)
            else -> Triple("movies", "popular", null)
        }
        scope.launch {
            if (reset) runCatching { discoverGridState.scrollToItem(0) }
            ElementumClient.getListPage(config, media, list, lang = lang, page = targetPage, genre = genre)
                .onSuccess { pageRes ->
                    if (gen != discoverGen) return@onSuccess
                    val existing = if (reset) HashSet<String>() else discoverItems.mapTo(HashSet()) { "${it.type}-${it.tmdbId}" }
                    val added = pageRes.items.filter { existing.add("${it.type}-${it.tmdbId}") }
                    discoverItems = if (reset) pageRes.items else discoverItems + added
                    discoverPage = pageRes.page
                    discoverTotalPages = pageRes.totalPages
                    discoverHasMore = pageRes.hasMore && (reset || added.isNotEmpty())
                }
                .onFailure {
                    if (gen != discoverGen) return@onFailure
                    if (reset) discoverErr = it.message ?: "Error" else discoverHasMore = false
                }
            if (gen == discoverGen) {
                discoverLoading = false; discoverLoadingMore = false
            }
        }
    }

    fun runSearch(reset: Boolean = true) {
        val q = query.trim()
        if (q.length < 2) return
        if (!reset && (searchLoading || searchLoadingMore || !searchHasMore)) return
        val targetPage = if (reset) 1 else searchPage + 1
        val gen = if (reset) ++searchGen else searchGen
        if (reset) {
            searchLoading = true; searchErr = null; hasSearched = true
            searchHasMore = false; searchTotalPages = 0; searchPage = 1; searchItems = emptyList()
        } else {
            searchLoadingMore = true
        }
        scope.launch {
            if (reset) runCatching { searchGridState.scrollToItem(0) }
            ElementumClient.searchPage(config, q, searchType, lang = lang, page = targetPage)
                .onSuccess { pageRes ->
                    if (gen != searchGen) return@onSuccess
                    val existing = if (reset) HashSet<String>() else searchItems.mapTo(HashSet()) { "${it.type}-${it.tmdbId}" }
                    val added = pageRes.items.filter { existing.add("${it.type}-${it.tmdbId}") }
                    searchItems = if (reset) pageRes.items else searchItems + added
                    searchPage = pageRes.page
                    searchTotalPages = pageRes.totalPages
                    searchHasMore = pageRes.hasMore && (reset || added.isNotEmpty())
                }
                .onFailure {
                    if (gen != searchGen) return@onFailure
                    if (reset) searchErr = it.message ?: "Error" else searchHasMore = false
                }
            if (gen == searchGen) {
                searchLoading = false; searchLoadingMore = false
            }
        }
    }

    fun loadQueue() {
        queueLoading = true; queueErr = null
        scope.launch {
            ElementumClient.getTorrents(config)
                .onSuccess { torrents = it }
                .onFailure { queueErr = it.message ?: "Error" }
            queueLoading = false
        }
    }

    LaunchedEffect(filter, config.normalizedBase) { if (config.isConfigured && tab == MobileElTab.DISCOVER) loadDiscover() }
    LaunchedEffect(query, searchType, tab) {
        if (tab != MobileElTab.SEARCH) return@LaunchedEffect
        if (query.trim().length < 2) return@LaunchedEffect
        delay(420)
        runSearch()
    }
    LaunchedEffect(tab, queueTick) {
        if (config.isConfigured && tab == MobileElTab.QUEUE) {
            loadQueue()
            while (tab == MobileElTab.QUEUE) {
                delay(4000)
                ElementumClient.getTorrents(config).onSuccess { torrents = it }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                EyebrowText(if (s.isEnglish) "EXTERNAL SERVER" else "SERVIDOR EXTERNO")
                Text("Elementum", style = MaterialTheme.typography.headlineLarge, fontSize = 26.sp)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { MobileChip(if (s.isEnglish) "Discover" else "Descubrir", tab == MobileElTab.DISCOVER) { tab = MobileElTab.DISCOVER; if (discoverItems.isEmpty()) loadDiscover() } }
                item { MobileChip(if (s.isEnglish) "Search" else "Buscar", tab == MobileElTab.SEARCH) { tab = MobileElTab.SEARCH } }
                item { MobileChip(if (s.isEnglish) "Favorites" else "Favoritos", tab == MobileElTab.FAVORITES) { tab = MobileElTab.FAVORITES } }
                item { MobileChip(if (s.isEnglish) "Queue" else "Cola", tab == MobileElTab.QUEUE) { tab = MobileElTab.QUEUE } }
            }
        }

        when (tab) {
            MobileElTab.DISCOVER -> {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { MobileChip(if (s.isEnglish) "Popular movies" else "Películas populares", filter == "movies_popular") { filter = "movies_popular" } }
                    item { MobileChip(if (s.isEnglish) "Trending" else "Tendencias", filter == "movies_trending") { filter = "movies_trending" } }
                    item { MobileChip(if (s.isEnglish) "Top rated" else "Mejor valoradas", filter == "movies_top") { filter = "movies_top" } }
                    item { MobileChip(if (s.isEnglish) "Documentaries" else "Documentales", filter == "movies_docs") { filter = "movies_docs" } }
                    item { MobileChip(if (s.isEnglish) "Popular series" else "Series populares", filter == "shows_popular") { filter = "shows_popular" } }
                    item { MobileChip(if (s.isEnglish) "On air" else "En emisión", filter == "shows_on_air") { filter = "shows_on_air" } }
                    item { MobileChip(if (s.isEnglish) "Docuseries" else "Docuseries", filter == "shows_docs") { filter = "shows_docs" } }
                }
                when {
                    discoverLoading && discoverItems.isEmpty() -> LoadingView(if (s.isEnglish) "Connecting…" else "Conectando…")
                    discoverErr != null && discoverItems.isEmpty() -> ErrorView(discoverErr ?: "Error", s.retry) { loadDiscover(reset = true) }
                    else -> MobileElementumGrid(
                        items = discoverItems,
                        gridState = discoverGridState,
                        loadingMore = discoverLoadingMore,
                        hasMore = discoverHasMore,
                        currentPage = discoverPage,
                        totalPages = discoverTotalPages,
                        onLoadMore = { loadDiscover(reset = false) },
                        onSelect = { selected = it }
                    )
                }
            }

            MobileElTab.SEARCH -> {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text(if (s.isEnglish) "Search in Elementum…" else "Buscar en Elementum…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = CinefinColors.Accent) },
                        trailingIcon = {
                            if (searchLoading) CinefinFilmReelLoader(size = 18.dp)
                            else if (query.isNotEmpty()) IconButton(onClick = { query = ""; searchItems = emptyList(); hasSearched = false }) { Icon(Icons.Rounded.Close, s.clear) }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CinefinColors.Accent,
                            unfocusedBorderColor = CinefinColors.Border,
                            focusedTextColor = CinefinColors.TextPrimary,
                            unfocusedTextColor = CinefinColors.TextPrimary,
                            cursorColor = CinefinColors.Accent,
                            focusedContainerColor = CinefinColors.Surface,
                            unfocusedContainerColor = CinefinColors.Surface
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        MobileChip(if (s.isEnglish) "Movies" else "Películas", searchType == "movie") { searchType = "movie" }
                        MobileChip("Series", searchType == "show") { searchType = "show" }
                        Spacer(Modifier.weight(1f))
                        CinefinButton(if (s.isEnglish) "Search" else "Buscar", ::runSearch, icon = Icons.Rounded.Search, primary = true)
                    }
                }
                Spacer(Modifier.height(6.dp))
                when {
                    searchLoading && searchItems.isEmpty() -> LoadingView(if (s.isEnglish) "Searching…" else "Buscando…")
                    searchErr != null && searchItems.isEmpty() -> ErrorView(searchErr ?: "Error", s.retry) { runSearch(reset = true) }
                    hasSearched && searchItems.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(if (s.isEnglish) "No results." else "Sin resultados.", color = CinefinColors.TextSecondary) }
                    else -> MobileElementumGrid(
                        items = searchItems,
                        gridState = searchGridState,
                        loadingMore = searchLoadingMore,
                        hasMore = searchHasMore,
                        currentPage = searchPage,
                        totalPages = searchTotalPages,
                        onLoadMore = { runSearch(reset = false) },
                        onSelect = { selected = it }
                    )
                }
            }

            MobileElTab.FAVORITES -> {
                if (favorites.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (s.isEnglish) "No Elementum favorites yet. Open a title and tap Favorite." else "Aún no tienes favoritos en Elementum. Abre una ficha y pulsa Favorito.",
                            color = CinefinColors.TextSecondary
                        )
                    }
                } else {
                    MobileElementumGrid(favorites) { selected = it }
                }
            }

            MobileElTab.QUEUE -> {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CinefinButton(if (s.isEnglish) "Refresh" else "Actualizar", { queueTick++ }, icon = Icons.Rounded.Refresh)
                    Text("${torrents.size}", color = CinefinColors.TextMuted, fontSize = 13.sp)
                }
                when {
                    queueLoading && torrents.isEmpty() -> LoadingView(if (s.isEnglish) "Loading queue…" else "Cargando cola…")
                    queueErr != null && torrents.isEmpty() -> ErrorView(queueErr ?: "Error", s.retry) { loadQueue() }
                    torrents.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(if (s.isEnglish) "Empty queue." else "Cola vacía.", color = CinefinColors.TextSecondary) }
                    else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(torrents, key = { idx, t -> "${t.infoHash}-$idx" }) { _, tor ->
                            val isPaused = tor.status.contains("pause", true)
                            Surface(shape = RoundedCornerShape(12.dp), color = CinefinColors.Surface, border = BorderStroke(1.dp, CinefinColors.Border), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(tor.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Text("${"%.1f".format(tor.progress)}%", color = CinefinColors.AccentFocus, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                    Box(Modifier.fillMaxWidth().height(5.dp).background(CinefinColors.SurfaceHighlight, RoundedCornerShape(3.dp))) {
                                        Box(Modifier.fillMaxWidth((tor.progress / 100f).coerceIn(0f, 1f)).height(5.dp).background(CinefinColors.Accent, RoundedCornerShape(3.dp)))
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("S:${tor.seeds} P:${tor.peers} · ${formatBytesMobile(tor.downloadRate)}/s", fontSize = 11.sp, color = CinefinColors.TextMuted)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            IconButton(onClick = { scope.launch { if (isPaused) ElementumClient.resumeTorrent(config, tor.infoHash) else ElementumClient.pauseTorrent(config, tor.infoHash); loadQueue() } }) {
                                                Icon(if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null, tint = CinefinColors.AccentFocus)
                                            }
                                            IconButton(onClick = { scope.launch { ElementumClient.deleteTorrent(config, tor.infoHash); loadQueue() } }) {
                                                Icon(Icons.Rounded.Delete, null, tint = CinefinColors.Danger)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selected?.let { item ->
        val isFav = favorites.any { it.type == item.type && it.tmdbId == item.tmdbId }
        MobileElementumStreamDialog(
            item = item,
            config = config,
            lang = lang,
            isFavorite = isFav,
            onToggleFavorite = { onToggleFavorite(item) },
            onDismiss = { selected = null },
            onSelectStream = { st, sn, ep ->
                selected = null
                val t = if (sn != null && ep != null) "${item.title} · T${sn}E${ep}" else item.title
                onPlayStream(t, st.uri, if (item.type == "show") "episode" else "movie", item.tmdbId, sn, ep, st.name)
            }
        )
    }
}

@Composable
private fun MobileElementumGrid(
    items: List<ElementumMediaItem>,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState = rememberLazyGridState(),
    loadingMore: Boolean = false,
    hasMore: Boolean = false,
    currentPage: Int = 1,
    totalPages: Int = 0,
    onLoadMore: (() -> Unit)? = null,
    onSelect: (ElementumMediaItem) -> Unit
) {
    val ctx = LocalContext.current
    val s = LocalStrings.current

    if (onLoadMore != null) {
        LaunchedEffect(gridState, hasMore, loadingMore, items.size) {
            snapshotFlow {
                val info = gridState.layoutInfo
                val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
                last to info.totalItemsCount
            }
                .distinctUntilChanged()
                .collect { (last, total) ->
                    if (hasMore && !loadingMore && total > 0 && last >= total - 8) {
                        onLoadMore()
                    }
                }
        }
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(112.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        itemsIndexed(items, key = { idx, it -> "${it.type}-${it.tmdbId}-$idx" }) { _, item ->
            Column(Modifier.clickable { onSelect(item) }) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp))
                        .background(CinefinColors.SurfaceElevated)
                ) {
                    if (item.posterUrl != null) {
                        val req = remember(item.posterUrl) { ImageRequest.Builder(ctx).data(item.posterUrl).size(342, 513).crossfade(false).build() }
                        AsyncImage(model = req, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.BottomStart) {
                            Text(item.title, fontSize = 12.sp, maxLines = 3, color = CinefinColors.TextPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(item.title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = CinefinColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.year?.let { Text("$it", fontSize = 10.sp, color = CinefinColors.TextMuted) }
                    item.rating?.let { Text("★ ${"%.1f".format(it)}", fontSize = 10.sp, color = CinefinColors.Gold) }
                }
            }
        }
        if (loadingMore || (!hasMore && items.isNotEmpty() && totalPages > 1)) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (loadingMore) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CinefinFilmReelLoader(size = 22.dp)
                            Text(
                                text = if (s.isEnglish) "Loading page ${currentPage + 1}…" else "Cargando página ${currentPage + 1}…",
                                fontSize = 12.sp,
                                color = CinefinColors.TextSecondary
                            )
                        }
                    } else {
                        Text(
                            text = if (s.isEnglish) "Page $currentPage of $totalPages · ${items.size} titles"
                            else "Página $currentPage de $totalPages · ${items.size} títulos",
                            fontSize = 12.sp,
                            color = CinefinColors.TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileElementumStreamDialog(
    item: ElementumMediaItem,
    config: ElementumConfig,
    lang: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onSelectStream: (ElementumStream, Int?, Int?) -> Unit
) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var seasons by remember { mutableStateOf<List<Int>>(emptyList()) }
    var selectedSeason by remember { mutableStateOf<Int?>(null) }
    var episodes by remember { mutableStateOf<List<ElementumEpisode>>(emptyList()) }
    var selectedEpisode by remember { mutableStateOf<Int?>(null) }
    var streams by remember { mutableStateOf<List<ElementumStream>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf<String?>(null) }

    fun loadStreams(sn: Int? = null, ep: Int? = null) {
        loading = true; err = null; streams = emptyList()
        scope.launch {
            val res = if (item.type == "show" && sn != null && ep != null) {
                ElementumClient.getEpisodeStreams(config, item.tmdbId, sn, ep)
            } else {
                ElementumClient.getMovieStreams(config, item.tmdbId)
            }
            res.onSuccess { streams = it }.onFailure { err = it.message ?: "Error" }
            loading = false
        }
    }

    LaunchedEffect(item.tmdbId, item.type) {
        if (item.type == "movie") loadStreams()
        else {
            val list = ElementumClient.getShowSeasons(config, item.tmdbId, lang).getOrDefault(listOf(1))
            seasons = list
            val first = list.firstOrNull() ?: 1
            selectedSeason = first
            val eps = ElementumClient.getSeasonEpisodes(config, item.tmdbId, first, lang).getOrDefault(emptyList())
            episodes = eps
            val firstEp = eps.firstOrNull()?.episode
            if (firstEp != null) { selectedEpisode = firstEp; loadStreams(first, firstEp) }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            shape = RoundedCornerShape(16.dp),
            color = CinefinColors.Surface,
            border = BorderStroke(1.dp, CinefinColors.Border)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    item.posterUrl?.let { url ->
                        AsyncImage(model = url, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.width(68.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(6.dp)))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            item.year?.let { Text("$it", fontSize = 12.sp, color = CinefinColors.TextSecondary) }
                            item.rating?.let {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Star, null, tint = CinefinColors.Gold, modifier = Modifier.size(13.dp))
                                    Text("%.1f".format(it), fontSize = 12.sp, color = CinefinColors.TextPrimary)
                                }
                            }
                        }
                        item.overview?.let { Text(it, fontSize = 12.sp, color = CinefinColors.TextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis) }
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, s.close, tint = CinefinColors.TextPrimary) }
                }

                CinefinButton(
                    text = if (isFavorite) s.inFavorites else s.favorite,
                    icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    primary = isFavorite,
                    onClick = onToggleFavorite
                )

                if (seasons.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(seasons) { sn ->
                            MobileChip("T$sn", selectedSeason == sn) {
                                selectedSeason = sn
                                scope.launch {
                                    val eps = ElementumClient.getSeasonEpisodes(config, item.tmdbId, sn, lang).getOrDefault(emptyList())
                                    episodes = eps
                                    val firstEp = eps.firstOrNull()?.episode
                                    selectedEpisode = firstEp
                                    if (firstEp != null) loadStreams(sn, firstEp)
                                }
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(episodes, key = { idx, e -> "${e.season}-${e.episode}-$idx" }) { _, ep ->
                            MobileChip("E${ep.episode} · ${ep.title.take(14)}", selectedEpisode == ep.episode) {
                                selectedEpisode = ep.episode
                                loadStreams(selectedSeason, ep.episode)
                            }
                        }
                    }
                }

                EyebrowText(if (s.isEnglish) "AVAILABLE STREAMS" else "FUENTES DISPONIBLES")
                when {
                    loading -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { CinefinFilmReelLoader(size = 38.dp) }
                    err != null -> Text(err ?: "Error", color = CinefinColors.Danger, fontSize = 13.sp)
                    streams.isEmpty() -> Text(if (s.isEnglish) "No streams found." else "Sin fuentes disponibles.", color = CinefinColors.TextSecondary, fontSize = 13.sp)
                    else -> LazyColumn(Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(streams) { st ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable { onSelectStream(st, selectedSeason, selectedEpisode) },
                                shape = RoundedCornerShape(8.dp),
                                color = CinefinColors.SurfaceElevated,
                                border = BorderStroke(1.dp, CinefinColors.Border)
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = CinefinColors.AccentFocus)
                                    Column(Modifier.weight(1f)) {
                                        Text(st.name, fontSize = 13.sp, color = CinefinColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(listOfNotNull(st.resolution, st.codec, st.language, st.provider).joinToString(" · "), fontSize = 11.sp, color = CinefinColors.Accent)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        if (st.sizeBytes > 0) Text(formatBytesMobile(st.sizeBytes), fontSize = 11.sp, color = CinefinColors.TextPrimary)
                                        Text("S:${st.seeds} P:${st.peers}", fontSize = 10.sp, color = CinefinColors.TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun formatBytesMobile(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val mb = bytes / (1024.0 * 1024.0)
    val gb = mb / 1024.0
    return if (gb >= 1.0) "%.2f GB".format(gb) else "%.1f MB".format(mb)
}
