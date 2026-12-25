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
import androidx.compose.material.icons.rounded.CollectionsBookmark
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.cinefin.mobile.ui.screens.HistoryScreen
import com.cinefin.mobile.ui.screens.HomeScreen
import com.cinefin.mobile.ui.screens.LoginScreen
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
    data object Search : MobileRoute
    data object History : MobileRoute
    data object YearSummary : MobileRoute
    data object Settings : MobileRoute
    data class Detail(val itemId: String) : MobileRoute
    data class Person(val id: String, val name: String) : MobileRoute
    data class Player(
        val item: BaseItemDto,
        val mediaSourceId: String? = null,
        val preferSubs: Boolean = false,
        val fromStart: Boolean = false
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
    val backStack = remember { mutableStateListOf<MobileRoute>(MobileRoute.Home) }
    val current = backStack.lastOrNull() ?: MobileRoute.Home

    fun navigate(route: MobileRoute, clearToRoot: Boolean = false) {
        if (clearToRoot) {
            backStack.clear()
            backStack.add(route)
        } else {
            backStack.add(route)
        }
    }

    fun popBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    CompositionLocalProvider(LocalStrings provides strings) {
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
                onExit = ::popBack,
                onPlayNext = { next ->
                    popBack()
                    navigate(MobileRoute.Player(next))
                }
            )
            return@CompositionLocalProvider
        }

        BackHandler(enabled = backStack.size > 1) { popBack() }

        val tabs = listOf(
            NavTab(MobileRoute.Home, Icons.Rounded.Home, strings.navHome),
            NavTab(MobileRoute.Collections, Icons.Rounded.CollectionsBookmark, strings.navCollections),
            NavTab(MobileRoute.Catalog, Icons.Rounded.GridView, strings.navCatalog),
            NavTab(MobileRoute.Search, Icons.Rounded.Search, strings.navSearch),
            NavTab(MobileRoute.History, Icons.Rounded.History, strings.navHistory),
            NavTab(MobileRoute.Settings, Icons.Rounded.Settings, strings.navSettings)
        )

        BoxWithConstraints(Modifier.fillMaxSize().background(CinefinColors.Background)) {
            val useRail = maxWidth >= 600.dp

            val content: @Composable (Modifier) -> Unit = { mod ->
                Box(mod.fillMaxSize().background(CinefinColors.Background)) {
                    when (current) {
                        is MobileRoute.Home -> HomeScreen(
                            repository = repository,
                            showRatings = session.showRatingsOnCards,
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) },
                            onPlayItem = { navigate(MobileRoute.Player(it)) },
                            onOpenCollection = { id, name -> navigate(MobileRoute.CollectionDetail(id, name)) },
                            onOpenCollections = { navigate(MobileRoute.Collections, clearToRoot = true) },
                            onOpenCatalog = { navigate(MobileRoute.Catalog, clearToRoot = true) },
                            onOpenRandomPicker = { showRandomPicker = true }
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
                            onOpenPerson = { id, name -> navigate(MobileRoute.Person(id, name)) }
                        )
                        is MobileRoute.History -> HistoryScreen(
                            repository = repository,
                            showRatings = session.showRatingsOnCards,
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) },
                            onOpenSummary = { navigate(MobileRoute.YearSummary) }
                        )
                        is MobileRoute.YearSummary -> YearSummaryScreen(
                            repository = repository,
                            onBack = ::popBack,
                            onOpenPerson = { id, name -> navigate(MobileRoute.Person(id, name)) }
                        )
                        is MobileRoute.Settings -> SettingsScreen(
                            session = session,
                            preferences = preferences,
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
                            onOpenItem = { navigate(MobileRoute.Detail(it.id)) }
                        )
                        is MobileRoute.Player -> Unit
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
                                    label = { Text(tab.label, fontSize = 9.sp, maxLines = 1) },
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
