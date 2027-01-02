package com.cinefin.mobile.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinefin.mobile.data.api.ElementumConfig
import com.cinefin.mobile.data.api.JellyfinRepository
import com.cinefin.mobile.data.local.SessionPreferences
import com.cinefin.mobile.data.model.BaseItemDto
import com.cinefin.mobile.ui.i18n.EnglishStrings
import com.cinefin.mobile.ui.i18n.LocalStrings
import com.cinefin.mobile.ui.i18n.SpanishStrings
import com.cinefin.mobile.ui.screens.CatalogScreen
import com.cinefin.mobile.ui.screens.CollectionDetailScreen
import com.cinefin.mobile.ui.screens.CollectionsScreen
import com.cinefin.mobile.ui.screens.DetailScreen
import com.cinefin.mobile.ui.screens.ElementumScreen
import com.cinefin.mobile.ui.screens.HistoryScreen
import com.cinefin.mobile.ui.screens.HomeScreen
import com.cinefin.mobile.ui.screens.LoginScreen
import com.cinefin.mobile.ui.screens.MobileElementumPlayerScreen
import com.cinefin.mobile.ui.screens.MobilePlayerScreen
import com.cinefin.mobile.ui.screens.PersonScreen
import com.cinefin.mobile.ui.screens.RandomPickerDialog
import com.cinefin.mobile.ui.screens.ScreensaverOverlay
import com.cinefin.mobile.ui.screens.SearchScreen
import com.cinefin.mobile.ui.screens.SettingsScreen
import com.cinefin.mobile.ui.screens.YearSummaryScreen
import com.cinefin.mobile.ui.theme.CinefinColors

private sealed interface MobileRoute {
    data object Home : MobileRoute
    data object Collections : MobileRoute
    data class CollectionDetail(val id: String, val name: String) : MobileRoute
    data object Catalog : MobileRoute
    data object Favorites : MobileRoute
    data object Search : MobileRoute
    data object History : MobileRoute
    data object YearSummary : MobileRoute
    data object SixDegrees : MobileRoute
    data object CinemaAtlas : MobileRoute
    data object CinephileDna : MobileRoute
    data object FilmHistory : MobileRoute
    data object Settings : MobileRoute
    data class Detail(val itemId: String) : MobileRoute
    data class Person(val id: String, val name: String) : MobileRoute
    data class Player(
        val item: BaseItemDto,
        val mediaSourceId: String? = null,
        val preferSubs: Boolean = false,
        val fromStart: Boolean = false
    ) : MobileRoute
    data object Elementum : MobileRoute
    data class ElementumPlayer(
        val title: String,
        val uri: String,
        val type: String,
        val tmdbId: Int,
        val season: Int? = null,
        val episode: Int? = null,
        val streamName: String? = null
    ) : MobileRoute
}

private data class NavTab(val route: MobileRoute, val icon: ImageVector, val label: String)

@Composable
fun CinefinMobileRoot(
    repository: JellyfinRepository,
    preferences: SessionPreferences
) {
    val session by preferences.state.collectAsState()
    val strings = if (session.appLanguage == "en") EnglishStrings else SpanishStrings
    var showLogin by remember { mutableStateOf(!session.isAuthenticated) }
    var showRandomPicker by remember { mutableStateOf(false) }
    var showScreensaver by remember { mutableStateOf(false) }
    var pendingElementumItem by remember { mutableStateOf<com.cinefin.mobile.data.api.ElementumMediaItem?>(null) }
    val accountKey = "${session.serverUrl}|${session.userId}"
    val prevAccountKey = remember { mutableStateOf(accountKey) }
    LaunchedEffect(accountKey) {
        if (prevAccountKey.value != accountKey) {
            prevAccountKey.value = accountKey
            com.cinefin.mobile.ui.screens.MobileCatalogCache.clear()
            com.cinefin.mobile.ui.screens.MobileSearchCache.clear()
            repository.clearInsightsCache()
            com.cinefin.mobile.ui.screens.MobileSyncPlayState.activeGroup.value = null
            com.cinefin.mobile.ui.screens.MobileSyncPlayState.disconnectSocket()
        }
    }
    val backStack = remember { mutableStateListOf<MobileRoute>(MobileRoute.Home) }
    val current = backStack.lastOrNull() ?: MobileRoute.Home

    fun navigate(route: MobileRoute, clearToRoot: Boolean = false) {
        if (clearToRoot) {
            backStack.clear()
            backStack.add(route)
        } else {
            // Ensure pressing Back during playback returns to the title's detail screen,
            // or keeps the parent Series detail screen when playing an episode from it.
            if (route is MobileRoute.Player) {
                val cur = backStack.lastOrNull()
                val onParentSeries = route.item.type.equals("Episode", ignoreCase = true) &&
                    !route.item.seriesId.isNullOrBlank() &&
                    cur is MobileRoute.Detail && cur.itemId == route.item.seriesId
                if (!onParentSeries && (cur !is MobileRoute.Detail || cur.itemId != route.item.id)) {
                    backStack.add(MobileRoute.Detail(route.item.id))
                }
            }
            backStack.add(route)
        }
    }

    fun popBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    val scaledDensity = remember(baseDensity, session.uiFontScale) {
        androidx.compose.ui.unit.Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * session.uiFontScale.coerceIn(0.85f, 1.4f)
        )
    }
    CompositionLocalProvider(
        LocalStrings provides strings,
        androidx.compose.ui.platform.LocalDensity provides scaledDensity
    ) {
        if (!session.isAuthenticated || showLogin) {
            LoginScreen(
                repository = repository,
                savedProfiles = session.savedProfiles,
                initialServerUrl = session.serverUrl,
                onLanguageChange = { preferences.updatePlayerSettings(appLanguage = it) },
                onAuthenticated = {
                    showLogin = false
                    navigate(MobileRoute.Home, clearToRoot = true)
                }
            )
            return@CompositionLocalProvider
        }

        // Fullscreen Player without nav chrome
        if (current is MobileRoute.Player) {
            MobilePlayerScreen(
                item = current.item,
                repository = repository,
                session = session,
                mediaSourceId = current.mediaSourceId,
                preferSubtitles = current.preferSubs,
                fromStart = current.fromStart,
                onSubtitleSizeChange = { preferences.updatePlayerSettings(subtitleSizeSp = it) },
                onAspectModeChange = { preferences.updatePlayerSettings(aspectMode = it) },
                onExit = ::popBack,
                onOpenSeries = { sid ->
                    popBack()
                    navigate(MobileRoute.Detail(sid))
                },
                onOpenPerson = { pid, pname ->
                    popBack()
                    navigate(MobileRoute.Person(pid, pname))
                },
                onPlayNext = { next ->
                    popBack()
                    navigate(MobileRoute.Player(next))
                }
            )
            return@CompositionLocalProvider
        }

        if (current is MobileRoute.ElementumPlayer) {
            MobileElementumPlayerScreen(
                config = ElementumConfig(
                    baseUrl = session.elementumUrl,
                    username = session.elementumUsername,
                    password = session.elementumPassword
                ),
                title = current.title,
                uri = current.uri,
                type = current.type,
                tmdbId = current.tmdbId,
                season = current.season,
                episode = current.episode,
                streamName = current.streamName,
                preferredSubLang = session.preferredSubtitleLang,
                subtitleStyle = session.subtitleStyle,
                subtitleSizeSp = session.subtitleSizeSp,
                onSubtitleSizeChange = { preferences.updatePlayerSettings(subtitleSizeSp = it) },
                onExit = ::popBack
            )
            return@CompositionLocalProvider
        }

        BackHandler(enabled = backStack.size > 1) { popBack() }

        val showElementum = session.elementumEnabled && session.elementumUrl.isNotBlank()
        val tabs = buildList {
            add(NavTab(MobileRoute.Home, Icons.Rounded.Home, strings.navHome))
            add(NavTab(MobileRoute.Collections, Icons.Rounded.CollectionsBookmark, strings.navCollections))
            add(NavTab(MobileRoute.Catalog, Icons.Rounded.GridView, strings.navCatalog))
            add(NavTab(MobileRoute.Favorites, Icons.Rounded.Favorite, if (strings.isEnglish) "Favorites" else "Favoritos"))
            add(NavTab(MobileRoute.Search, Icons.Rounded.Search, strings.navSearch))
            if (showElementum) {
                add(NavTab(MobileRoute.Elementum, Icons.Rounded.CloudQueue, "Elementum"))
            }
            add(NavTab(MobileRoute.History, Icons.Rounded.History, strings.navHistory))
            add(NavTab(MobileRoute.Settings, Icons.Rounded.Settings, strings.navSettings))
        }

        BoxWithConstraints(Modifier.fillMaxSize().background(CinefinColors.Background)) {
            val useRail = maxWidth >= 600.dp

            val saveableHolder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
            val content: @Composable (Modifier) -> Unit = { mod ->
                Box(mod.fillMaxSize().background(CinefinColors.Background)) {
                    val screenKey = remember(current) {
                        when (current) {
                            is MobileRoute.Home -> "home"
                            is MobileRoute.Collections -> "collections"
                            is MobileRoute.CollectionDetail -> "col_${current.id}"
                            is MobileRoute.Catalog -> "catalog"
                            is MobileRoute.Favorites -> "favorites"
                            is MobileRoute.Search -> "search"
                            is MobileRoute.History -> "history"
                            is MobileRoute.YearSummary -> "year_summary"
                            is MobileRoute.SixDegrees -> "six_degrees"
                            is MobileRoute.CinemaAtlas -> "cinema_atlas"
                            is MobileRoute.CinephileDna -> "cinephile_dna"
                            is MobileRoute.FilmHistory -> "film_history"
                            is MobileRoute.Settings -> "settings"
                            is MobileRoute.Detail -> "detail_${current.itemId}"
                            is MobileRoute.Person -> "person_${current.id}"
                            is MobileRoute.Elementum -> "elementum"
                            is MobileRoute.Player -> "player_${current.item.id}"
                            is MobileRoute.ElementumPlayer -> "elplayer_${current.tmdbId}"
                        }
                    }
                    val prevScreenKey = remember { mutableStateOf(screenKey) }
                    LaunchedEffect(screenKey) {
                        val prev = prevScreenKey.value
                        if (prev != screenKey &&
                            (prev.startsWith("detail_") || prev.startsWith("col_") || prev.startsWith("person_") ||
                                prev.startsWith("player_") || prev.startsWith("elplayer_") || prev == "year_summary" ||
                                prev == "six_degrees" || prev == "cinema_atlas" || prev == "cinephile_dna" || prev == "film_history")
                        ) {
                            val stillInStack = backStack.any { r ->
                                val k = when (r) {
                                    is MobileRoute.Home -> "home"
                                    is MobileRoute.Collections -> "collections"
                                    is MobileRoute.CollectionDetail -> "col_${r.id}"
                                    is MobileRoute.Catalog -> "catalog"
                                    is MobileRoute.Favorites -> "favorites"
                                    is MobileRoute.Search -> "search"
                                    is MobileRoute.History -> "history"
                                    is MobileRoute.YearSummary -> "year_summary"
                                    is MobileRoute.SixDegrees -> "six_degrees"
                                    is MobileRoute.CinemaAtlas -> "cinema_atlas"
                                    is MobileRoute.CinephileDna -> "cinephile_dna"
                                    is MobileRoute.FilmHistory -> "film_history"
                                    is MobileRoute.Settings -> "settings"
                                    is MobileRoute.Detail -> "detail_${r.itemId}"
                                    is MobileRoute.Person -> "person_${r.id}"
                                    is MobileRoute.Elementum -> "elementum"
                                    is MobileRoute.Player -> "player_${r.item.id}"
                                    is MobileRoute.ElementumPlayer -> "elplayer_${r.tmdbId}"
                                }
                                k == prev
                            }
                            if (!stillInStack) saveableHolder.removeState(prev)
                        }
                        prevScreenKey.value = screenKey
                    }
                    saveableHolder.SaveableStateProvider(screenKey) {
                    when (current) {
                        is MobileRoute.Home -> HomeScreen(
                            repository = repository,
                            showRatings = session.showRatingsOnCards,
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) },
                            onPlayItem = { navigate(MobileRoute.Player(it)) },
                            onOpenCollection = { id, name -> navigate(MobileRoute.CollectionDetail(id, name)) },
                            onOpenCollections = { navigate(MobileRoute.Collections, clearToRoot = true) },
                            onOpenCatalog = { navigate(MobileRoute.Catalog, clearToRoot = true) },
                            onOpenRandomPicker = { showRandomPicker = true },
                            onToggleWatchlist = { preferences.toggleWatchlist(it) },
                            onOpenExplorer = { dest ->
                                when (dest) {
                                    "sixdegrees" -> navigate(MobileRoute.SixDegrees)
                                    "atlas" -> navigate(MobileRoute.CinemaAtlas)
                                    "dna" -> navigate(MobileRoute.CinephileDna)
                                    "historytimeline" -> navigate(MobileRoute.FilmHistory)
                                }
                            }
                        )
                        is MobileRoute.Collections -> CollectionsScreen(
                            repository = repository,
                            onOpenCollection = { id, name -> navigate(MobileRoute.CollectionDetail(id, name)) }
                        )
                        is MobileRoute.CollectionDetail -> CollectionDetailScreen(
                            collectionId = current.id,
                            collectionName = current.name,
                            repository = repository,
                            showRatings = session.showRatingsOnCards,
                            onBack = ::popBack,
                            onGoHome = { navigate(MobileRoute.Home, clearToRoot = true) },
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) }
                        )
                        is MobileRoute.Catalog -> CatalogScreen(
                            repository = repository,
                            showRatings = session.showRatingsOnCards,
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) },
                            onOpenRandomPicker = { showRandomPicker = true }
                        )
                        is MobileRoute.Search -> SearchScreen(
                            repository = repository,
                            showRatings = session.showRatingsOnCards,
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) },
                            onOpenCollection = { id, name -> navigate(MobileRoute.CollectionDetail(id, name)) },
                            onOpenPerson = { id, name -> navigate(MobileRoute.Person(id, name)) },
                            onOpenElementumItem = { elItem ->
                                pendingElementumItem = elItem
                                navigate(MobileRoute.Elementum, clearToRoot = true)
                            }
                        )
                        is MobileRoute.History -> HistoryScreen(
                            repository = repository,
                            showRatings = session.showRatingsOnCards,
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) },
                            onOpenSummary = { navigate(MobileRoute.YearSummary) }
                        )
                        is MobileRoute.Favorites -> com.cinefin.mobile.ui.screens.FavoritesScreen(
                            repository = repository,
                            showRatings = session.showRatingsOnCards,
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) }
                        )
                        is MobileRoute.YearSummary -> YearSummaryScreen(
                            repository = repository,
                            onBack = ::popBack,
                            onGoHome = { navigate(MobileRoute.Home, clearToRoot = true) },
                            onOpenPerson = { id, name -> navigate(MobileRoute.Person(id, name)) }
                        )
                        is MobileRoute.SixDegrees -> com.cinefin.mobile.ui.screens.MobileSixDegreesScreen(
                            repository = repository,
                            showRatings = session.showRatingsOnCards,
                            onBack = ::popBack,
                            onGoHome = { navigate(MobileRoute.Home, clearToRoot = true) },
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) },
                            onOpenPerson = { id, name -> navigate(MobileRoute.Person(id, name)) }
                        )
                        is MobileRoute.CinemaAtlas -> com.cinefin.mobile.ui.screens.MobileAtlasScreen(
                            repository = repository,
                            showRatings = session.showRatingsOnCards,
                            onBack = ::popBack,
                            onGoHome = { navigate(MobileRoute.Home, clearToRoot = true) },
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) }
                        )
                        is MobileRoute.CinephileDna -> com.cinefin.mobile.ui.screens.MobileDnaScreen(
                            repository = repository,
                            onBack = ::popBack,
                            onGoHome = { navigate(MobileRoute.Home, clearToRoot = true) },
                            onOpenSummary = { navigate(MobileRoute.YearSummary) },
                            onOpenPerson = { id, name -> navigate(MobileRoute.Person(id, name)) }
                        )
                        is MobileRoute.FilmHistory -> com.cinefin.mobile.ui.screens.MobileFilmHistoryScreen(
                            repository = repository,
                            showRatings = session.showRatingsOnCards,
                            onBack = ::popBack,
                            onGoHome = { navigate(MobileRoute.Home, clearToRoot = true) },
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) }
                        )
                        is MobileRoute.Settings -> SettingsScreen(
                            session = session,
                            preferences = preferences,
                            repository = repository,
                            onSwitchProfile = {
                                repository.switchProfile(it)
                                navigate(MobileRoute.Home, clearToRoot = true)
                            },
                            onAddUser = { showLogin = true },
                            onLogout = {
                                repository.logout(keepServerUrl = true, removeFromSaved = false)
                                showLogin = true
                            },
                            onStartScreensaver = { showScreensaver = true }
                        )
                        is MobileRoute.Detail -> DetailScreen(
                            itemId = current.itemId,
                            repository = repository,
                            watchlistIds = session.watchlistIds,
                            showRatings = session.showRatingsOnCards,
                            onToggleWatchlist = { preferences.toggleWatchlist(it) },
                            onBack = ::popBack,
                            onGoHome = { navigate(MobileRoute.Home, clearToRoot = true) },
                            onPlay = { item, srcId, subs, fromStart ->
                                navigate(MobileRoute.Player(item, srcId, subs, fromStart))
                            },
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) },
                            onOpenCollection = { id, name -> navigate(MobileRoute.CollectionDetail(id, name)) },
                            onOpenPerson = { id, name -> navigate(MobileRoute.Person(id, name)) }
                        )
                        is MobileRoute.Person -> PersonScreen(
                            personId = current.id,
                            personName = current.name,
                            repository = repository,
                            showRatings = session.showRatingsOnCards,
                            onBack = ::popBack,
                            onGoHome = { navigate(MobileRoute.Home, clearToRoot = true) },
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) },
                            onOpenPerson = { id, name -> navigate(MobileRoute.Person(id, name)) }
                        )
                        is MobileRoute.Elementum -> ElementumScreen(
                            config = ElementumConfig(
                                baseUrl = session.elementumUrl,
                                username = session.elementumUsername,
                                password = session.elementumPassword
                            ),
                            favorites = remember(session.elementumFavoritesJson) { preferences.getElementumFavorites() },
                            initialItem = pendingElementumItem,
                            onConsumeInitialItem = { pendingElementumItem = null },
                            onToggleFavorite = { preferences.toggleElementumFavorite(it) },
                            onPlayStream = { title, uri, type, tmdbId, season, episode, streamName ->
                                navigate(
                                    MobileRoute.ElementumPlayer(
                                        title = title,
                                        uri = uri,
                                        type = type,
                                        tmdbId = tmdbId,
                                        season = season,
                                        episode = episode,
                                        streamName = streamName
                                    )
                                )
                            }
                        )
                        is MobileRoute.Player, is MobileRoute.ElementumPlayer -> Unit
                    }
                    }
                }
            }

            if (useRail) {
                Row(Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = CinefinColors.Surface,
                        contentColor = CinefinColors.TextSecondary,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.weight(1f))
                        tabs.forEach { tab ->
                            val selected = current::class == tab.route::class
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigate(tab.route, clearToRoot = true) },
                                icon = { Icon(tab.icon, tab.label) },
                                label = { Text(tab.label, fontSize = 10.sp) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CinefinColors.AccentFocus,
                                    selectedTextColor = CinefinColors.AccentFocus,
                                    indicatorColor = CinefinColors.AccentSoft,
                                    unselectedIconColor = CinefinColors.TextMuted,
                                    unselectedTextColor = CinefinColors.TextMuted
                                )
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    content(Modifier.weight(1f))
                }
            } else {
                Scaffold(
                    containerColor = CinefinColors.Background,
                    bottomBar = {
                        NavigationBar(containerColor = CinefinColors.Surface) {
                            tabs.forEach { tab ->
                                val selected = current::class == tab.route::class
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigate(tab.route, clearToRoot = true) },
                                    icon = { Icon(tab.icon, tab.label) },
                                    label = { Text(tab.label, fontSize = 8.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CinefinColors.AccentFocus,
                                        selectedTextColor = CinefinColors.AccentFocus,
                                        indicatorColor = CinefinColors.AccentSoft,
                                        unselectedIconColor = CinefinColors.TextMuted,
                                        unselectedTextColor = CinefinColors.TextMuted
                                    )
                                )
                            }
                        }
                    }
                ) { padding ->
                    content(Modifier.padding(padding))
                }
            }
        }

        if (showRandomPicker) {
            RandomPickerDialog(
                repository = repository,
                onDismiss = { showRandomPicker = false },
                onOpenDetail = {
                    showRandomPicker = false
                    navigate(MobileRoute.Detail(it.id))
                },
                onPlay = {
                    showRandomPicker = false
                    navigate(MobileRoute.Player(it))
                }
            )
        }

        if (showScreensaver) {
            ScreensaverOverlay(
                repository = repository,
                onDismiss = { showScreensaver = false },
                onOpenItem = {
                    showScreensaver = false
                    navigate(MobileRoute.Detail(it.id))
                }
            )
        }
    }
}
