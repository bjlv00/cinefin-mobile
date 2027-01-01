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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import coil.compose.AsyncImage
import com.cinefin.mobile.data.api.ElementumClient
import com.cinefin.mobile.data.api.ElementumConfig
import com.cinefin.mobile.data.api.ElementumMediaItem
import com.cinefin.mobile.data.api.JellyfinRepository
import com.cinefin.mobile.data.api.SearchResults
import com.cinefin.mobile.data.api.YearSummaryData
import com.cinefin.mobile.data.model.BaseItemDto
import com.cinefin.mobile.ui.components.CinefinButton
import com.cinefin.mobile.ui.components.ErrorView
import com.cinefin.mobile.ui.components.EyebrowText
import com.cinefin.mobile.ui.components.LoadingView
import com.cinefin.mobile.ui.components.MobileChip
import com.cinefin.mobile.ui.components.PersonAvatarCard
import com.cinefin.mobile.ui.components.PosterCard
import com.cinefin.mobile.ui.components.SectionHeader
import com.cinefin.mobile.ui.i18n.LocalStrings
import com.cinefin.mobile.ui.theme.CinefinColors
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CollectionsScreen(
    repository: JellyfinRepository,
    onOpenCollection: (String, String) -> Unit
) {
    val s = LocalStrings.current
    var items by remember { mutableStateOf<List<BaseItemDto>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        repository.getAllCollections(limit = 120)
            .onSuccess { items = it }
            .onFailure { error = it.message }
    }

    val list = items
    if (list == null && error == null) { LoadingView(s.homeLoading); return }
    if (list == null && error != null) { ErrorView(error ?: "Error", s.retry) { error = null; items = null }; return }

    Column(Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            EyebrowText("${list?.size ?: 0} ${s.collectionsTitle.uppercase()}")
            Text(s.collectionsTitle, style = MaterialTheme.typography.headlineLarge, fontSize = 26.sp)
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(118.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(list ?: emptyList(), key = { it.id }) { col ->
                PosterCard(col, repository, width = Dp.Unspecified, showRatings = false) {
                    onOpenCollection(col.id, col.name)
                }
            }
        }
    }
}

@Composable
fun CollectionDetailScreen(
    collectionId: String,
    collectionName: String,
    repository: JellyfinRepository,
    showRatings: Boolean,
    onBack: () -> Unit,
    onOpenItem: (BaseItemDto) -> Unit,
    onGoHome: () -> Unit = {}
) {
    val s = LocalStrings.current
    var items by remember(collectionId) { mutableStateOf<List<BaseItemDto>?>(null) }

    LaunchedEffect(collectionId) {
        items = repository.getCollectionItems(collectionId).getOrDefault(emptyList())
    }

    Column(Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.back, tint = CinefinColors.TextPrimary)
            }
            IconButton(onClick = onGoHome) {
                Icon(Icons.Rounded.Home, if (s.isEnglish) "Home" else "Inicio", tint = CinefinColors.TextPrimary)
            }
            Column(Modifier.weight(1f)) {
                EyebrowText(s.featuredCollectionEyebrow)
                Text(collectionName, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (items == null) { LoadingView(s.homeLoading); return }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(118.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp, top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(items ?: emptyList(), key = { it.id }) { item ->
                PosterCard(item, repository, width = Dp.Unspecified, showRatings = showRatings) { onOpenItem(item) }
            }
        }
    }
}

internal object MobileCatalogCache {
    var filterKey: String = ""
    var rawItems: List<BaseItemDto> = emptyList()
    var canLoadMore: Boolean = true
    var selectedLibId: String? = null
    var onlyFavorites: Boolean = false
    var showFilters: Boolean = false
    var sortBy: String = "DateCreated,SortName"
    var sortOrder: String = "Descending"
    var selectedDecade: Int? = null
    var selectedDuration: String? = null
    var selectedGenre: String? = null
    var selectedCountry: String? = null
    var selectedOrigLang: String? = null
    var awardsOnly: Boolean = false
    var timelineMode: Boolean = false

    fun clear() {
        filterKey = ""
        rawItems = emptyList()
        canLoadMore = true
        selectedLibId = null
        onlyFavorites = false
        showFilters = false
        sortBy = "DateCreated,SortName"
        sortOrder = "Descending"
        selectedDecade = null
        selectedDuration = null
        selectedGenre = null
        selectedCountry = null
        selectedOrigLang = null
        awardsOnly = false
        timelineMode = false
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogScreen(
    repository: JellyfinRepository,
    showRatings: Boolean,
    onOpenItem: (BaseItemDto) -> Unit,
    onOpenRandomPicker: () -> Unit
) {
    val s = LocalStrings.current
    var libraries by remember { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var selectedLibId by remember { mutableStateOf(MobileCatalogCache.selectedLibId) }
    var onlyFavorites by remember { mutableStateOf(MobileCatalogCache.onlyFavorites) }
    var showFilters by remember { mutableStateOf(MobileCatalogCache.showFilters) }
    var sortBy by remember { mutableStateOf(MobileCatalogCache.sortBy) }
    var sortOrder by remember { mutableStateOf(MobileCatalogCache.sortOrder) }
    var selectedDecade by remember { mutableStateOf(MobileCatalogCache.selectedDecade) }
    var selectedDuration by remember { mutableStateOf(MobileCatalogCache.selectedDuration) } // "90", "90-120", "120+"
    var selectedGenre by remember { mutableStateOf(MobileCatalogCache.selectedGenre) }
    var selectedCountry by remember { mutableStateOf(MobileCatalogCache.selectedCountry) }
    var selectedOrigLang by remember { mutableStateOf(MobileCatalogCache.selectedOrigLang) }
    var awardsOnly by remember { mutableStateOf(MobileCatalogCache.awardsOnly) }
    var timelineMode by remember { mutableStateOf(MobileCatalogCache.timelineMode) }
    var genres by remember { mutableStateOf<List<String>>(emptyList()) }
    var rawItems by remember { mutableStateOf(MobileCatalogCache.rawItems) }
    var isLoadingFirst by remember { mutableStateOf(MobileCatalogCache.rawItems.isEmpty()) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var canLoadMore by remember { mutableStateOf(MobileCatalogCache.canLoadMore) }
    var loadGen by remember { mutableStateOf(0) }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    val hasLocalFilter = selectedCountry != null || selectedOrigLang != null || awardsOnly || selectedDuration != null
    val pageSize = if (hasLocalFilter) 200 else 60

    val commonCountries = listOf("España", "Francia", "Italia", "EE. UU.", "Reino Unido", "Japón", "Alemania", "Corea del Sur", "URSS", "Rusia", "Suecia", "Irán", "México", "Argentina")
    val commonLangs = listOf("Español" to listOf("spa", "es"), "Inglés" to listOf("eng", "en"), "Francés" to listOf("fra", "fre", "fr"), "Italiano" to listOf("ita", "it"), "Japonés" to listOf("jpn", "ja"), "Alemán" to listOf("deu", "ger", "de"), "Coreano" to listOf("kor", "ko"), "Ruso" to listOf("rus", "ru"), "Portugués" to listOf("por", "pt"))
    val langHints = mapOf("Español" to setOf("España", "México", "Argentina"), "Inglés" to setOf("EE. UU.", "Reino Unido", "Canadá", "Australia"), "Francés" to setOf("Francia", "Bélgica"), "Italiano" to setOf("Italia"), "Japonés" to setOf("Japón"), "Alemán" to setOf("Alemania", "Austria"), "Coreano" to setOf("Corea del Sur"), "Ruso" to setOf("URSS", "Rusia"), "Portugués" to setOf("Portugal", "Brasil"))
    val awardRx = remember { Regex("palma de oro|palme d'or|le[oó]n de oro|golden lion|oso de oro|golden bear|concha de oro|golden shell|premio oscar|premios oscar|óscar|academy award|premio goya|premios goya|globo de oro|golden globe|bafta|premio c[eé]sar|festival de cannes|cannes|venecia|venice film festival|san sebasti[aá]n|donostia|berlinale|sundance") }

    LaunchedEffect(Unit) {
        libraries = repository.getLibraries().getOrDefault(emptyList())
        genres = repository.getLibraryFilters(parentId = selectedLibId).getOrNull()?.genres ?: emptyList()
    }

    LaunchedEffect(selectedLibId) {
        genres = repository.getLibraryFilters(parentId = selectedLibId).getOrNull()?.genres ?: emptyList()
    }

    fun applyLocalFilters(src: List<BaseItemDto>): List<BaseItemDto> = src.filter { item ->
        val mins = ((item.runTimeTicks ?: 0L) / 600_000_000L).toInt()
        val durOk = when (selectedDuration) {
            "90" -> mins in 1..95
            "90-120" -> mins in 90..125
            "120+" -> mins > 120
            else -> true
        }
        val ctyOk = selectedCountry == null || item.normalizedCountries.any { it.equals(selectedCountry, true) }
        val langOk = selectedOrigLang == null || run {
            val codes = commonLangs.firstOrNull { it.first == selectedOrigLang }?.second.orEmpty()
            val audio = item.mediaSources.firstOrNull()?.mediaStreams.orEmpty().filter { it.type.equals("Audio", true) }
            if (audio.isNotEmpty()) audio.any { st -> codes.any { c -> st.language?.lowercase()?.startsWith(c) == true } }
            else item.normalizedCountries.any { it in langHints[selectedOrigLang].orEmpty() }
        }
        val awOk = !awardsOnly || awardRx.containsMatchIn("${item.tags.joinToString(" ")} ${item.taglines.joinToString(" ")} ${item.overview.orEmpty()}".lowercase())
        durOk && ctyOk && langOk && awOk
    }

    val items: List<BaseItemDto>? = if (isLoadingFirst) null else remember(rawItems, selectedCountry, selectedOrigLang, awardsOnly, selectedDuration) {
        applyLocalFilters(rawItems)
    }

    fun loadMorePage() {
        if (isLoadingFirst || isLoadingMore || !canLoadMore) return
        val gen = loadGen
        isLoadingMore = true
        scope.launch {
            val next = repository.getLibraryItems(
                parentId = selectedLibId,
                includeItemTypes = "Movie,Series",
                sortBy = sortBy,
                sortOrder = sortOrder,
                isFavorite = if (onlyFavorites) true else null,
                genres = selectedGenre,
                years = selectedDecade?.let { (it..it + 9).joinToString(",") },
                startIndex = rawItems.size,
                limit = pageSize
            ).getOrDefault(emptyList())
            if (gen == loadGen) {
                rawItems = (rawItems + next).distinctBy { it.id }
                canLoadMore = next.size >= pageSize
                isLoadingMore = false
            }
        }
    }

    LaunchedEffect(selectedLibId, onlyFavorites, sortBy, sortOrder, selectedDecade, selectedDuration, selectedGenre, selectedCountry, selectedOrigLang, awardsOnly, timelineMode, showFilters) {
        MobileCatalogCache.selectedLibId = selectedLibId
        MobileCatalogCache.onlyFavorites = onlyFavorites
        MobileCatalogCache.showFilters = showFilters
        MobileCatalogCache.sortBy = sortBy
        MobileCatalogCache.sortOrder = sortOrder
        MobileCatalogCache.selectedDecade = selectedDecade
        MobileCatalogCache.selectedDuration = selectedDuration
        MobileCatalogCache.selectedGenre = selectedGenre
        MobileCatalogCache.selectedCountry = selectedCountry
        MobileCatalogCache.selectedOrigLang = selectedOrigLang
        MobileCatalogCache.awardsOnly = awardsOnly
        MobileCatalogCache.timelineMode = timelineMode
        val key = "$selectedLibId|$onlyFavorites|$sortBy|$sortOrder|$selectedDecade|$selectedDuration|$selectedGenre|$selectedCountry|$selectedOrigLang|$awardsOnly"
        if (key == MobileCatalogCache.filterKey && MobileCatalogCache.rawItems.isNotEmpty()) {
            rawItems = MobileCatalogCache.rawItems
            canLoadMore = MobileCatalogCache.canLoadMore
            isLoadingFirst = false
            return@LaunchedEffect
        }
        MobileCatalogCache.filterKey = key
        val gen = ++loadGen
        isLoadingFirst = true
        isLoadingMore = false
        canLoadMore = true
        rawItems = emptyList()
        val first = repository.getLibraryItems(
            parentId = selectedLibId,
            includeItemTypes = "Movie,Series",
            sortBy = sortBy,
            sortOrder = sortOrder,
            isFavorite = if (onlyFavorites) true else null,
            genres = selectedGenre,
            years = selectedDecade?.let { (it..it + 9).joinToString(",") },
            startIndex = 0,
            limit = pageSize
        ).getOrDefault(emptyList())
        if (gen == loadGen) {
            rawItems = first
            canLoadMore = first.size >= pageSize
            isLoadingFirst = false
        }
    }

    LaunchedEffect(rawItems, canLoadMore) {
        MobileCatalogCache.rawItems = rawItems
        MobileCatalogCache.canLoadMore = canLoadMore
    }

    LaunchedEffect(gridState, canLoadMore, isLoadingMore, isLoadingFirst, rawItems.size) {
        androidx.compose.runtime.snapshotFlow {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val total = gridState.layoutInfo.totalItemsCount
            total > 0 && last >= total - 10
        }.collect { nearEnd ->
            if (nearEnd && canLoadMore && !isLoadingMore && !isLoadingFirst) {
                loadMorePage()
            }
        }
    }

    LaunchedEffect(items?.size, rawItems.size, canLoadMore, isLoadingMore, isLoadingFirst) {
        if (!isLoadingFirst && !isLoadingMore && canLoadMore && (items?.size ?: 0) < 18 && rawItems.size < 2500) {
            loadMorePage()
        }
    }

    val decades = listOf(2020, 2010, 2000, 1990, 1980, 1970, 1960, 1950)

    Column(Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                EyebrowText("${items?.size ?: 0} ${if (s.isEnglish) "TITLES" else "TÍTULOS"}")
                Text(s.catalogAll, style = MaterialTheme.typography.headlineLarge, fontSize = 24.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { timelineMode = !timelineMode }) {
                    Icon(if (timelineMode) Icons.Rounded.GridView else Icons.Rounded.Timeline, "Cronología", tint = if (timelineMode) CinefinColors.AccentFocus else CinefinColors.TextPrimary)
                }
                IconButton(onClick = onOpenRandomPicker) {
                    Icon(Icons.Rounded.Casino, s.random, tint = CinefinColors.Accent)
                }
                IconButton(onClick = { showFilters = !showFilters }) {
                    Icon(Icons.Rounded.FilterList, s.filters, tint = if (showFilters) CinefinColors.AccentFocus else CinefinColors.TextPrimary)
                }
            }
        }

        // Library tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { MobileChip(if (s.isEnglish) "All" else "Todo", selectedLibId == null && !onlyFavorites) { selectedLibId = null; onlyFavorites = false } }
            items(libraries, key = { it.id }) { lib ->
                MobileChip(lib.name, selectedLibId == lib.id && !onlyFavorites) { selectedLibId = lib.id; onlyFavorites = false }
            }
            item { MobileChip(s.favorite, onlyFavorites) { onlyFavorites = !onlyFavorites } }
            item { MobileChip(if (s.isEnglish) "Award / festival" else "Con premio", awardsOnly) { awardsOnly = !awardsOnly } }
        }

        if (showFilters) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                color = CinefinColors.Surface,
                border = BorderStroke(1.dp, CinefinColors.Border)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MobileChip(if (s.isEnglish) "Recent" else "Recientes", sortBy.startsWith("DateCreated")) { sortBy = "DateCreated,SortName"; sortOrder = "Descending" }
                        MobileChip("IMDb", sortBy.startsWith("CommunityRating")) { sortBy = "CommunityRating,SortName"; sortOrder = "Descending" }
                        MobileChip(if (s.isEnglish) "Year" else "Año", sortBy.startsWith("ProductionYear")) { sortBy = "ProductionYear,SortName"; sortOrder = "Descending" }
                        MobileChip("A–Z", sortBy == "SortName") { sortBy = "SortName"; sortOrder = "Ascending" }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MobileChip(if (s.isEnglish) "Any length" else "Cualquier duración", selectedDuration == null) { selectedDuration = null }
                        MobileChip(if (s.isEnglish) "I have 90 min" else "Tengo 90 min", selectedDuration == "90") { selectedDuration = "90" }
                        MobileChip("90–120 min", selectedDuration == "90-120") { selectedDuration = "90-120" }
                        MobileChip("> 120 min", selectedDuration == "120+") { selectedDuration = "120+" }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { MobileChip(if (s.isEnglish) "All" else "Todas", selectedDecade == null) { selectedDecade = null } }
                        items(decades) { d -> MobileChip("${d}s", selectedDecade == d) { selectedDecade = d } }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { MobileChip(if (s.isEnglish) "Any country" else "Cualquier país", selectedCountry == null) { selectedCountry = null } }
                        items(commonCountries) { c -> MobileChip(c, selectedCountry == c) { selectedCountry = if (selectedCountry == c) null else c } }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { MobileChip(if (s.isEnglish) "Any language" else "Cualquier idioma", selectedOrigLang == null) { selectedOrigLang = null } }
                        items(commonLangs.map { it.first }) { l -> MobileChip(l, selectedOrigLang == l) { selectedOrigLang = if (selectedOrigLang == l) null else l } }
                    }
                    if (genres.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { MobileChip(if (s.isEnglish) "Any genre" else "Cualquier género", selectedGenre == null) { selectedGenre = null } }
                            items(genres) { g -> MobileChip(g, selectedGenre == g) { selectedGenre = g } }
                        }
                    }
                }
            }
        }

        val list = items
        if (list == null) {
            LoadingView(s.homeLoading)
        } else if (timelineMode) {
            val byYear = remember(list) { list.groupBy { it.productionYear ?: 0 }.entries.sortedByDescending { it.key } }
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(byYear, key = { it.key }) { (year, group) ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (year > 0) "$year" else "S/F", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = CinefinColors.AccentFocus)
                            Text("${group.size}", fontSize = 11.sp, color = CinefinColors.TextMuted)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(group, key = { it.id }) { PosterCard(it, repository, showRatings = showRatings) { onOpenItem(it) } }
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(116.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(list, key = { it.id }) { item ->
                    PosterCard(item, repository, width = Dp.Unspecified, showRatings = showRatings) { onOpenItem(item) }
                }
                if (isLoadingMore) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CinefinColors.Accent)
                        }
                    }
                } else if (canLoadMore) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                            CinefinButton(
                                text = if (s.isEnglish) "Load more" else "Cargar más",
                                onClick = { loadMorePage() }
                            )
                        }
                    }
                }
            }
        }
    }
}

internal object MobileSearchCache {
    var query: String = ""
    var source: String? = null
    var lastExecKey: String = ""
    var results: SearchResults? = null
    var elMovies: List<ElementumMediaItem> = emptyList()
    var elShows: List<ElementumMediaItem> = emptyList()

    fun clear() {
        query = ""
        source = null
        lastExecKey = ""
        results = null
        elMovies = emptyList()
        elShows = emptyList()
    }
}

@Composable
fun SearchScreen(
    repository: JellyfinRepository,
    showRatings: Boolean,
    onOpenItem: (BaseItemDto) -> Unit,
    onOpenCollection: (String, String) -> Unit,
    onOpenPerson: (String, String) -> Unit,
    onOpenElementumItem: (ElementumMediaItem) -> Unit = {}
) {
    val s = LocalStrings.current
    val session by repository.sessionFlow.collectAsState()
    val hasElementum = session.elementumEnabled && session.elementumUrl.isNotBlank()
    var searchSource by remember(hasElementum, session.defaultSearchSource) {
        mutableStateOf(
            when {
                !hasElementum -> "jellyfin"
                MobileSearchCache.source != null -> MobileSearchCache.source!!
                session.defaultSearchSource == "elementum" -> "elementum"
                session.defaultSearchSource == "both" -> "both"
                else -> "jellyfin"
            }
        )
    }
    var query by remember { mutableStateOf(MobileSearchCache.query) }
    var results by remember { mutableStateOf(MobileSearchCache.results) }
    var elMovies by remember { mutableStateOf(MobileSearchCache.elMovies) }
    var elShows by remember { mutableStateOf(MobileSearchCache.elShows) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(query, searchSource) {
        val q = query.trim()
        MobileSearchCache.query = query
        MobileSearchCache.source = searchSource
        if (q.length < 2) {
            results = null
            elMovies = emptyList()
            elShows = emptyList()
            MobileSearchCache.lastExecKey = ""
            MobileSearchCache.results = null
            MobileSearchCache.elMovies = emptyList()
            MobileSearchCache.elShows = emptyList()
            loading = false
            return@LaunchedEffect
        }
        val execKey = "$searchSource|$q"
        if (execKey == MobileSearchCache.lastExecKey) {
            results = MobileSearchCache.results
            elMovies = MobileSearchCache.elMovies
            elShows = MobileSearchCache.elShows
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(320)
        when {
            searchSource == "elementum" && hasElementum -> {
                val cfg = ElementumConfig(session.elementumUrl, session.elementumUsername, session.elementumPassword)
                val lang = if (s.isEnglish) "en" else "es"
                results = null
                coroutineScope {
                    val mDef = async { ElementumClient.search(cfg, q, "movie", lang).getOrDefault(emptyList()) }
                    val sDef = async { ElementumClient.search(cfg, q, "show", lang).getOrDefault(emptyList()) }
                    elMovies = mDef.await()
                    elShows = sDef.await()
                }
            }
            searchSource == "both" && hasElementum -> {
                val cfg = ElementumConfig(session.elementumUrl, session.elementumUsername, session.elementumPassword)
                val lang = if (s.isEnglish) "en" else "es"
                coroutineScope {
                    val jfDef = async { repository.searchAll(q).getOrNull() }
                    val mDef = async { ElementumClient.search(cfg, q, "movie", lang).getOrDefault(emptyList()) }
                    val sDef = async { ElementumClient.search(cfg, q, "show", lang).getOrDefault(emptyList()) }
                    results = jfDef.await()
                    elMovies = mDef.await()
                    elShows = sDef.await()
                }
            }
            else -> {
                elMovies = emptyList()
                elShows = emptyList()
                results = repository.searchAll(q).getOrNull()
            }
        }
        MobileSearchCache.lastExecKey = execKey
        MobileSearchCache.results = results
        MobileSearchCache.elMovies = elMovies
        MobileSearchCache.elShows = elShows
        loading = false
    }

    Column(Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(s.searchTitle, style = MaterialTheme.typography.headlineLarge, fontSize = 26.sp)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(s.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = CinefinColors.Accent) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, s.clear) }
                    }
                },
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
            if (hasElementum) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MobileChip("Jellyfin", searchSource == "jellyfin") { searchSource = "jellyfin" }
                    MobileChip("Elementum", searchSource == "elementum") { searchSource = "elementum" }
                    MobileChip(if (s.isEnglish) "Both" else "Ambos", searchSource == "both") { searchSource = "both" }
                }
            }
        }

        if (loading) { LoadingView(s.homeLoading); return }
        val r = results ?: SearchResults()
        val showEl = (searchSource == "elementum" || searchSource == "both") && hasElementum
        val showJf = searchSource != "elementum" || !hasElementum
        if ((!showEl || (elMovies.isEmpty() && elShows.isEmpty())) &&
            (!showJf || (r.people.isEmpty() && r.movies.isEmpty() && r.series.isEmpty() && r.collections.isEmpty()))
        ) return

        LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
            if (showEl && elMovies.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = if (s.isEnglish) "Movies (Elementum)" else "Películas (Elementum)",
                        eyebrow = "${elMovies.size}"
                    )
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(elMovies, key = { "elm_${it.tmdbId}" }) { item ->
                            MobileSearchElementumCard(item) { onOpenElementumItem(item) }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
            if (showEl && elShows.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = if (s.isEnglish) "Series (Elementum)" else "Series (Elementum)",
                        eyebrow = "${elShows.size}"
                    )
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(elShows, key = { "els_${it.tmdbId}" }) { item ->
                            MobileSearchElementumCard(item) { onOpenElementumItem(item) }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
            if (showJf && r.people.isNotEmpty()) {
                item {
                    val rowState = rememberLazyListState()
                    val scope = rememberCoroutineScope()
                    SectionHeader(
                        title = if (s.isEnglish) "Directors & cast (open profile)" else "Directores e intérpretes (ver filmografía)",
                        eyebrow = "${r.people.size} ${if (s.isEnglish) "PROFILES" else "PERFILES"}",
                        onScrollLeft = { scope.launch { rowState.animateScrollBy(-420f) } },
                        onScrollRight = { scope.launch { rowState.animateScrollBy(420f) } }
                    )
                    LazyRow(state = rowState, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(r.people, key = { it.id }) { p ->
                            PersonAvatarCard(p.id, p.name, if (s.isEnglish) "View profile ›" else "Ver ficha ›", p.imageTags["Primary"], repository) { onOpenPerson(p.id, p.name) }
                        }
                    }
                }
            }
            if (showJf && r.movies.isNotEmpty()) {
                item {
                    val rowState = rememberLazyListState()
                    val scope = rememberCoroutineScope()
                    Spacer(Modifier.height(16.dp))
                    SectionHeader(
                        title = if (s.isEnglish) "Movies" else "Películas",
                        eyebrow = "${r.movies.size}",
                        onScrollLeft = { scope.launch { rowState.animateScrollBy(-420f) } },
                        onScrollRight = { scope.launch { rowState.animateScrollBy(420f) } }
                    )
                    LazyRow(state = rowState, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(r.movies, key = { it.id }) { PosterCard(it, repository, showRatings = showRatings) { onOpenItem(it) } }
                    }
                }
            }
            if (showJf && r.series.isNotEmpty()) {
                item {
                    val rowState = rememberLazyListState()
                    val scope = rememberCoroutineScope()
                    Spacer(Modifier.height(16.dp))
                    SectionHeader(
                        title = "Series",
                        eyebrow = "${r.series.size}",
                        onScrollLeft = { scope.launch { rowState.animateScrollBy(-420f) } },
                        onScrollRight = { scope.launch { rowState.animateScrollBy(420f) } }
                    )
                    LazyRow(state = rowState, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(r.series, key = { it.id }) { PosterCard(it, repository, showRatings = showRatings) { onOpenItem(it) } }
                    }
                }
            }
            if (showJf && r.collections.isNotEmpty()) {
                item {
                    val rowState = rememberLazyListState()
                    val scope = rememberCoroutineScope()
                    Spacer(Modifier.height(16.dp))
                    SectionHeader(
                        title = s.collectionsTitle,
                        eyebrow = "${r.collections.size}",
                        onScrollLeft = { scope.launch { rowState.animateScrollBy(-420f) } },
                        onScrollRight = { scope.launch { rowState.animateScrollBy(420f) } }
                    )
                    LazyRow(state = rowState, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(r.collections, key = { it.id }) { PosterCard(it, repository, showRatings = false) { onOpenCollection(it.id, it.name) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileSearchElementumCard(
    item: ElementumMediaItem,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier.width(118.dp).clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(CinefinColors.SurfaceElevated)
        ) {
            if (!item.posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            listOfNotNull(item.year?.toString(), item.rating?.takeIf { it > 0f }?.let { "★ %.1f".format(it) }).joinToString(" · "),
            fontSize = 11.sp,
            color = CinefinColors.TextMuted,
            maxLines = 1
        )
    }
}

@Composable
fun PersonScreen(
    personId: String,
    personName: String,
    repository: JellyfinRepository,
    showRatings: Boolean,
    onBack: () -> Unit,
    onOpenItem: (BaseItemDto) -> Unit,
    onOpenPerson: (String, String) -> Unit = { _, _ -> },
    onGoHome: () -> Unit = {}
) {
    val s = LocalStrings.current
    var all by remember(personId) { mutableStateOf<List<BaseItemDto>?>(null) }
    var personDetail by remember(personId) { mutableStateOf<BaseItemDto?>(null) }
    var relatedDirectors by remember(personId) { mutableStateOf<List<Triple<String, String, Pair<String?, String>>>>(emptyList()) }
    var bioExpanded by remember(personId) { mutableStateOf(false) }
    var filter by remember { mutableStateOf("ALL") }
    var timelineMode by remember { mutableStateOf(false) }

    LaunchedEffect(personId) {
        coroutineScope {
            val itemsDef = async { repository.getItemsByPerson(personId).getOrDefault(emptyList()) }
            val detailDef = async { repository.getPersonDetail(personId).getOrNull() }
            val list = itemsDef.await()
            all = list
            personDetail = detailDef.await()
            val directed = list.filter { it.people.any { p -> p.id == personId && p.type.equals("Director", true) } }
            if (directed.isNotEmpty()) {
                relatedDirectors = repository.getRelatedDirectors(personId, directed)
            }
        }
    }

    val list = all
    val filtered = remember(list, filter) {
        val base = list ?: emptyList()
        when (filter) {
            "DIR" -> base.filter { it.people.any { p -> p.id == personId && p.type == "Director" } }
            "WRI" -> base.filter { it.people.any { p -> p.id == personId && p.type == "Writer" } }
            "ACT" -> base.filter { it.people.any { p -> p.id == personId && p.type == "Actor" } }
            else -> base
        }
    }

    Column(Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.back, tint = CinefinColors.TextPrimary) }
            IconButton(onClick = onGoHome) { Icon(Icons.Rounded.Home, if (s.isEnglish) "Home" else "Inicio", tint = CinefinColors.TextPrimary) }
            Column(Modifier.weight(1f)) {
                EyebrowText("${filtered.size} ${if (s.isEnglish) "TITLES" else "TÍTULOS"}")
                Text(personName, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = { timelineMode = !timelineMode }) {
                Icon(if (timelineMode) Icons.Rounded.GridView else Icons.Rounded.Timeline, "Cronología", tint = if (timelineMode) CinefinColors.AccentFocus else CinefinColors.TextPrimary)
            }
        }
        // Person bio header (photo, birth/death, age, country, biography)
        personDetail?.let { p ->
            val birth = p.premiereDate?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val death = p.endDate?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val fmt = remember(s.isEnglish) {
                DateTimeFormatter.ofPattern("d MMM yyyy", if (s.isEnglish) Locale.ENGLISH else Locale("es", "ES"))
            }
            val metaParts = buildList {
                if (birth != null) {
                    val age = Period.between(birth, death ?: LocalDate.now()).years.takeIf { it in 0..130 }
                    val bStr = birth.format(fmt)
                    if (death != null) {
                        val suffix = age?.let { " ($it ${if (s.isEnglish) "yrs" else "años"})" } ?: ""
                        add("$bStr – ${death.format(fmt)}$suffix")
                    } else {
                        val suffix = age?.let { " ($it ${if (s.isEnglish) "yrs" else "años"})" } ?: ""
                        add("${if (s.isEnglish) "Born" else "Nació el"} $bStr$suffix")
                    }
                }
                p.productionLocations.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            val bio = p.overview?.trim()?.takeIf { it.isNotBlank() }
            val photoUrl = repository.personImageUrl(personId, p.imageTags["Primary"])
            if (metaParts.isNotEmpty() || bio != null || !photoUrl.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = CinefinColors.Surface,
                    border = BorderStroke(1.dp, CinefinColors.Border)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = personName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.width(68.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)).background(CinefinColors.SurfaceElevated)
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (metaParts.isNotEmpty()) {
                                Text(metaParts.joinToString(" · "), fontSize = 12.sp, color = CinefinColors.AccentFocus)
                            }
                            if (bio != null) {
                                Text(
                                    bio,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = CinefinColors.TextSecondary,
                                    maxLines = if (bioExpanded) 20 else 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (bio.length > 180) {
                                    Text(
                                        if (bioExpanded) (if (s.isEnglish) "Show less" else "Ver menos") else (if (s.isEnglish) "Read more" else "Leer más"),
                                        fontSize = 12.sp,
                                        color = CinefinColors.Accent,
                                        modifier = Modifier.clickable { bioExpanded = !bioExpanded }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (list == null) { LoadingView(s.homeLoading); return }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { MobileChip(if (s.isEnglish) "All" else "Todo", filter == "ALL") { filter = "ALL" } }
            item { MobileChip(if (s.isEnglish) "Director" else "Director", filter == "DIR") { filter = "DIR" } }
            item { MobileChip(if (s.isEnglish) "Writer" else "Guionista", filter == "WRI") { filter = "WRI" } }
            item { MobileChip(if (s.isEnglish) "Cast" else "Intérprete", filter == "ACT") { filter = "ACT" } }
        }
        if (relatedDirectors.isNotEmpty() && filter != "ACT") {
            Spacer(Modifier.height(8.dp))
            SectionHeader(
                title = if (s.isEnglish) "Related directors" else "Directores relacionados",
                eyebrow = if (s.isEnglish) "SIMILAR CINEMA" else "AFINIDAD DE GÉNERO, PAÍS Y ÉPOCA"
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(relatedDirectors, key = { it.first }) { (dId, dName, meta) ->
                    PersonAvatarCard(dId, dName, meta.second.ifBlank { "Director" }, meta.first, repository) {
                        onOpenPerson(dId, dName)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (timelineMode) {
            val byYear = remember(filtered) { filtered.groupBy { it.productionYear ?: 0 }.entries.sortedByDescending { it.key } }
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                items(byYear, key = { it.key }) { (year, group) ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (year > 0) "$year" else "S/F", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = CinefinColors.AccentFocus)
                            Text("${group.size}", fontSize = 11.sp, color = CinefinColors.TextMuted)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(group, key = { it.id }) { PosterCard(it, repository, showRatings = showRatings) { onOpenItem(it) } }
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(116.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(filtered, key = { it.id }) { PosterCard(it, repository, width = Dp.Unspecified, showRatings = showRatings) { onOpenItem(it) } }
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    repository: JellyfinRepository,
    showRatings: Boolean,
    onOpenItem: (BaseItemDto) -> Unit
) {
    val s = LocalStrings.current
    var items by remember { mutableStateOf<List<BaseItemDto>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        repository.getFavorites(limit = 200)
            .onSuccess { items = it }
            .onFailure { error = it.message }
    }

    val list = items
    when {
        list == null && error == null -> LoadingView(if (s.isEnglish) "Loading favorites…" else "Cargando favoritos…")
        list == null && error != null -> ErrorView(error ?: "Error", s.retry) { items = null }
        else -> Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CinefinColors.Background)
                .statusBarsPadding()
        ) {
            SectionHeader(
                title = if (s.isEnglish) "Favorites" else "Favoritos",
                eyebrow = "${list?.size ?: 0} ${if (s.isEnglish) "TITLES" else "TÍTULOS"}"
            )
            if (list.isNullOrEmpty()) {
                Text(
                    text = if (s.isEnglish) "You have no favorite titles yet." else "Aún no tienes títulos marcados como favoritos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CinefinColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(list, key = { it.id }) { dto ->
                        PosterCard(dto, repository, showRatings = showRatings, onClick = { onOpenItem(dto) })
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    repository: JellyfinRepository,
    showRatings: Boolean,
    onOpenItem: (BaseItemDto) -> Unit,
    onOpenSummary: () -> Unit
) {
    val s = LocalStrings.current
    var items by remember { mutableStateOf<List<BaseItemDto>?>(null) }

    LaunchedEffect(Unit) {
        items = repository.getWatchHistory(limit = 160).getOrDefault(emptyList())
    }

    Column(Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                EyebrowText("${items?.size ?: 0}")
                Text(s.historyTitle, style = MaterialTheme.typography.headlineLarge, fontSize = 26.sp)
            }
            CinefinButton(text = s.yearSummary, icon = Icons.Rounded.BarChart, onClick = onOpenSummary, primary = true)
        }
        val list = items
        if (list == null) { LoadingView(s.homeLoading); return }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(116.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(list, key = { it.id }) { PosterCard(it, repository, width = Dp.Unspecified, showRatings = showRatings) { onOpenItem(it) } }
        }
    }
}

@Composable
fun YearSummaryScreen(
    repository: JellyfinRepository,
    onBack: () -> Unit,
    onOpenPerson: (String, String) -> Unit,
    onGoHome: () -> Unit = {}
) {
    val s = LocalStrings.current
    var summary by remember { mutableStateOf<YearSummaryData?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        repository.getYearSummary().onSuccess { summary = it }.onFailure { error = it.message }
    }

    Column(Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.back, tint = CinefinColors.TextPrimary) }
            IconButton(onClick = onGoHome) { Icon(Icons.Rounded.Home, if (s.isEnglish) "Home" else "Inicio", tint = CinefinColors.TextPrimary) }
            Text(s.yearSummary, style = MaterialTheme.typography.titleLarge)
        }
        val data = summary
        if (data == null && error == null) { LoadingView(s.homeLoading); return }
        if (data == null) { ErrorView(error ?: "Error", s.retry) { onBack() }; return }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Text("${data.year}", style = MaterialTheme.typography.displayLarge, color = CinefinColors.AccentFocus)
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox(if (s.isEnglish) "MOVIES" else "PELÍCULAS", "${data.totalMovies}", Modifier.weight(1f))
                    StatBox(if (s.isEnglish) "HOURS" else "HORAS", "${data.totalHours} h", Modifier.weight(1f))
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox(if (s.isEnglish) "AVG RATING" else "NOTA MEDIA", data.averageRating?.let { "%.1f".format(it) } ?: "—", Modifier.weight(1f))
                    StatBox(if (s.isEnglish) "COUNTRIES" else "PAÍSES", "${data.distinctCountries}", Modifier.weight(1f))
                }
            }
            if (data.topDirectors.isNotEmpty()) {
                item {
                    BarPanel(if (s.isEnglish) "TOP DIRECTORS" else "DIRECTORES MÁS VISTOS", data.topDirectors.map { it.second to it.third }) { idx ->
                        val d = data.topDirectors[idx]
                        if (d.first.isNotBlank()) onOpenPerson(d.first, d.second)
                    }
                }
            }
            if (data.topDecades.isNotEmpty()) {
                item { BarPanel(if (s.isEnglish) "FAVORITE DECADES" else "DÉCADAS FAVORITAS", data.topDecades) }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CinefinColors.Surface,
        border = BorderStroke(1.dp, CinefinColors.Border)
    ) {
        Column(Modifier.padding(16.dp)) {
            EyebrowText(label)
            Spacer(Modifier.height(6.dp))
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = CinefinColors.AccentFocus)
        }
    }
}

@Composable
private fun BarPanel(title: String, rows: List<Pair<String, Int>>, onRowClick: ((Int) -> Unit)? = null) {
    val max = (rows.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CinefinColors.Surface,
        border = BorderStroke(1.dp, CinefinColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EyebrowText(title)
            rows.forEachIndexed { idx, (label, count) ->
                Column(
                    modifier = Modifier.fillMaxWidth().let {
                        if (onRowClick != null) it.clickable { onRowClick(idx) } else it
                    },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, fontSize = 13.sp, color = CinefinColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("$count", fontSize = 13.sp, color = CinefinColors.Accent, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(CinefinColors.SurfaceHighlight)) {
                        Box(Modifier.fillMaxWidth(count.toFloat() / max).height(5.dp).background(CinefinColors.Accent))
                    }
                }
            }
        }
    }
}
