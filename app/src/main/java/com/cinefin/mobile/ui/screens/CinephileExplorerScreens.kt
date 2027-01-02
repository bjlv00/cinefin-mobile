package com.cinefin.mobile.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinefin.mobile.data.api.JellyfinRepository
import com.cinefin.mobile.data.model.BaseItemDto
import com.cinefin.mobile.data.model.BaseItemPerson
import com.cinefin.mobile.ui.components.CinefinButton
import com.cinefin.mobile.ui.components.EyebrowText
import com.cinefin.mobile.ui.components.LoadingView
import com.cinefin.mobile.ui.components.MobileChip
import com.cinefin.mobile.ui.components.PersonAvatarCard
import com.cinefin.mobile.ui.components.PosterCard
import com.cinefin.mobile.ui.components.SectionHeader
import com.cinefin.mobile.ui.i18n.LocalStrings
import com.cinefin.mobile.ui.theme.CinefinColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.sqrt

private val MOBILE_COUNTRY_COORDS = mapOf(
    "EE. UU." to (39f to -98f), "Canadá" to (56f to -106f), "México" to (23f to -102f),
    "Argentina" to (-38f to -63f), "Brasil" to (-14f to -51f), "Chile" to (-33f to -70f),
    "Colombia" to (4f to -74f), "Cuba" to (21f to -78f), "Perú" to (-9f to -75f),
    "España" to (40f to -3.7f), "Portugal" to (39.5f to -8f), "Francia" to (46.5f to 2.2f),
    "Reino Unido" to (54f to -2f), "Irlanda" to (53f to -8f), "Italia" to (42.8f to 12.8f),
    "Alemania" to (51f to 10f), "RFA" to (50.5f to 8.5f), "RDA" to (52f to 13f),
    "Austria" to (47.5f to 14.5f), "Suiza" to (46.8f to 8.2f), "Bélgica" to (50.8f to 4.5f),
    "Países Bajos" to (52.2f to 5.3f), "Dinamarca" to (56f to 10f), "Suecia" to (62f to 15f),
    "Noruega" to (62f to 10f), "Finlandia" to (64f to 26f), "Islandia" to (65f to -18f),
    "Polonia" to (52f to 19f), "Checoslovaquia" to (49.8f to 15.5f), "Chequia" to (49.8f to 15.5f),
    "Hungría" to (47f to 19.5f), "Rumanía" to (46f to 25f), "Grecia" to (39f to 22f),
    "URSS" to (58f to 52f), "Rusia" to (60f to 88f), "Turquía" to (39f to 35f),
    "Irán" to (32f to 53f), "Israel" to (31.5f to 34.8f), "Egipto" to (26f to 30f),
    "Marruecos" to (32f to -6f), "Sudáfrica" to (-29f to 24f), "India" to (21f to 78f),
    "China" to (35f to 104f), "Hong Kong" to (22.3f to 114.2f), "Taiwán" to (23.7f to 121f),
    "Japón" to (36.2f to 138.2f), "Corea del Sur" to (36f to 128f), "Tailandia" to (15f to 101f),
    "Australia" to (-25f to 134f), "Nueva Zelanda" to (-41f to 174f)
)

@Composable
private fun MobileExplorerTopBar(title: String, eyebrow: String, onBack: () -> Unit, onGoHome: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", tint = CinefinColors.TextPrimary) }
            IconButton(onClick = onGoHome) { Icon(Icons.Rounded.Home, "Inicio", tint = CinefinColors.TextPrimary) }
            Column {
                EyebrowText(eyebrow)
                Text(title, style = MaterialTheme.typography.titleLarge, color = CinefinColors.TextPrimary)
            }
        }
    }
}

@Composable
private fun MobileExplorerErrorView(
    title: String,
    message: String,
    onBack: () -> Unit,
    onGoHome: () -> Unit,
    onRetry: () -> Unit
) {
    val s = LocalStrings.current
    Column(
        modifier = Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding().padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        MobileExplorerTopBar(
            title = title,
            eyebrow = if (s.isEnglish) "LOAD ERROR" else "ERROR AL CARGAR",
            onBack = onBack,
            onGoHome = onGoHome
        )
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .background(CinefinColors.Surface, RoundedCornerShape(12.dp))
                .border(1.dp, CinefinColors.Border, RoundedCornerShape(12.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = CinefinColors.TextSecondary)
            CinefinButton(
                text = if (s.isEnglish) "Retry" else "Reintentar",
                icon = Icons.Rounded.Refresh,
                primary = true,
                onClick = onRetry
            )
        }
    }
}

@Composable
fun MobileSixDegreesScreen(
    repository: JellyfinRepository,
    showRatings: Boolean,
    onBack: () -> Unit,
    onGoHome: () -> Unit,
    onOpenItem: (BaseItemDto) -> Unit,
    onOpenPerson: (String, String) -> Unit
) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableIntStateOf(0) }
    var progressText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var movies by remember { mutableStateOf<List<BaseItemDto>?>(null) }
    var connectedMovies by remember { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var peopleMissing by remember { mutableStateOf(false) }
    var movieA by remember { mutableStateOf<BaseItemDto?>(null) }
    var movieB by remember { mutableStateOf<BaseItemDto?>(null) }
    var path by remember { mutableStateOf<List<String>>(emptyList()) }
    var movieMap by remember { mutableStateOf<Map<String, BaseItemDto>>(emptyMap()) }
    var personMap by remember { mutableStateOf<Map<String, BaseItemPerson>>(emptyMap()) }
    var adj by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }

    fun solve(a: BaseItemDto?, b: BaseItemDto?, graph: Map<String, List<String>>): List<String> {
        if (a == null || b == null) return emptyList()
        if (a.id == b.id) return listOf("m:${a.id}")
        val start = "m:${a.id}"; val goal = "m:${b.id}"
        val prev = HashMap<String, String?>(); prev[start] = null
        val q = ArrayDeque<String>(); q.add(start)
        var vis = 0
        while (q.isNotEmpty() && vis < 40_000) {
            val cur = q.removeFirst(); vis++
            for (nxt in graph[cur].orEmpty()) {
                if (prev.containsKey(nxt)) continue
                prev[nxt] = cur
                if (nxt == goal) {
                    val out = mutableListOf<String>()
                    var n: String? = goal
                    while (n != null) { out.add(n); n = prev[n] }
                    return out.reversed()
                }
                q.add(nxt)
            }
        }
        return emptyList()
    }

    fun pickConnectedPair(pool: List<BaseItemDto>, graph: Map<String, List<String>>): Triple<BaseItemDto, BaseItemDto, List<String>>? {
        if (pool.size < 2) return null
        var bestA = pool.first(); var bestB = pool[1]; var bestPath = emptyList<String>()
        for (attempt in 0 until 30) {
            val a = pool.random()
            val b = pool.filter { it.id != a.id }.random()
            if (attempt == 0) { bestA = a; bestB = b }
            val p = solve(a, b, graph)
            if (p.isNotEmpty()) {
                val deg = (p.size - 1) / 2
                bestA = a; bestB = b; bestPath = p
                if (deg in 2..5) break
            }
        }
        return Triple(bestA, bestB, bestPath)
    }

    LaunchedEffect(reloadKey) {
        errorMsg = null
        movies = null
        progressText = ""
        repository.getLibraryMoviesForInsights { done, total ->
            progressText = "$done${if (total > done) " / $total" else ""}"
        }.onFailure { err ->
            errorMsg = err.message ?: (if (s.isEnglish) "Could not load library." else "No se pudo cargar la biblioteca.")
        }.onSuccess { loaded ->
            peopleMissing = repository.insightsPeopleMissing
            val data = withContext(Dispatchers.Default) {
                val mMap = loaded.associateBy { it.id }
                val pMap = HashMap<String, BaseItemPerson>()
                val g = HashMap<String, MutableList<String>>()
                val withPeople = ArrayList<BaseItemDto>()
                loaded.forEach { m ->
                    val mk = "m:${m.id}"
                    var hasAny = false
                    m.people.take(14).forEach { p ->
                        if (p.id.isNotBlank() && p.name.isNotBlank()) {
                            val pk = "p:${p.id}"
                            pMap.putIfAbsent(p.id, p)
                            g.getOrPut(mk) { mutableListOf() }.add(pk)
                            g.getOrPut(pk) { mutableListOf() }.add(mk)
                            hasAny = true
                        }
                    }
                    if (hasAny) withPeople.add(m)
                }
                listOf(mMap, pMap, g, withPeople)
            }
            @Suppress("UNCHECKED_CAST") val mm = data[0] as Map<String, BaseItemDto>
            @Suppress("UNCHECKED_CAST") val pm = data[1] as Map<String, BaseItemPerson>
            @Suppress("UNCHECKED_CAST") val gr = data[2] as Map<String, List<String>>
            @Suppress("UNCHECKED_CAST") val conn = data[3] as List<BaseItemDto>

            movies = loaded; connectedMovies = conn; movieMap = mm; personMap = pm; adj = gr
            if (conn.size >= 2) {
                val pick = withContext(Dispatchers.Default) { pickConnectedPair(conn, gr) }
                if (pick != null) { movieA = pick.first; movieB = pick.second; path = pick.third }
            }
        }
    }

    val title = if (s.isEnglish) "Six degrees of cinema" else "Seis grados de cine"
    val err = errorMsg
    if (err != null) {
        MobileExplorerErrorView(title, err, onBack, onGoHome) { repository.clearInsightsCache(); reloadKey++ }
        return
    }
    val list = movies
    if (list == null) {
        val base = if (s.isEnglish) "Indexing library…" else "Indexando filmoteca…"
        LoadingView(if (progressText.isNotEmpty()) "$base ($progressText)" else base)
        return
    }
    if (connectedMovies.size < 2) {
        MobileExplorerErrorView(
            title,
            if (peopleMissing) {
                if (s.isEnglish) "Your Jellyfin server could not return cast/director metadata for the full library."
                else "Tu servidor Jellyfin no pudo devolver los datos de reparto y dirección de toda la biblioteca."
            } else {
                if (s.isEnglish) "Not enough movies with cast/director metadata were found to build the graph."
                else "No hay suficientes películas con datos de reparto y dirección para construir el grafo."
            },
            onBack, onGoHome
        ) { repository.clearInsightsCache(); reloadKey++ }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding(),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MobileExplorerTopBar(
                title = title,
                eyebrow = "${connectedMovies.size} ${if (s.isEnglish) "FILMS" else "PELÍCULAS"}",
                onBack = onBack,
                onGoHome = onGoHome
            )
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CinefinButton(
                    text = if (s.isEnglish) "Random pair" else "Probar otra pareja",
                    icon = Icons.Rounded.Casino,
                    primary = true,
                    onClick = {
                        scope.launch {
                            val pick = withContext(Dispatchers.Default) { pickConnectedPair(connectedMovies, adj) }
                            if (pick != null) { movieA = pick.first; movieB = pick.second; path = pick.third }
                        }
                    }
                )
                Text(
                    "${movieA?.name ?: ""}  ⇄  ${movieB?.name ?: ""}",
                    fontSize = 12.sp,
                    color = CinefinColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        item {
            if (path.isNotEmpty()) {
                val deg = (path.size - 1) / 2
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "$deg ${if (deg == 1) (if (s.isEnglish) "DEGREE" else "GRADO") else (if (s.isEnglish) "DEGREES" else "GRADOS")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CinefinColors.AccentFocus,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(path.size) { idx ->
                            val node = path[idx]
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (idx > 0) Text("→", color = CinefinColors.Accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                if (node.startsWith("m:")) {
                                    movieMap[node.removePrefix("m:")]?.let { m ->
                                        PosterCard(m, repository, showRatings = showRatings, onClick = { onOpenItem(m) })
                                    }
                                } else {
                                    personMap[node.removePrefix("p:")]?.let { p ->
                                        PersonAvatarCard(
                                            personId = p.id,
                                            name = p.name,
                                            role = if (p.type.equals("Director", true)) (if (s.isEnglish) "Director" else "Dirección") else (if (s.isEnglish) "Cast" else "Intérprete"),
                                            imageTag = p.primaryImageTag,
                                            repository = repository,
                                            onClick = { onOpenPerson(p.id, p.name) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Text(
                    if (s.isEnglish) "No direct link found. Try another pair!" else "No hay conexión directa. ¡Prueba otra pareja!",
                    color = CinefinColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

private data class MobileAtlasStat(val name: String, val total: Int, val watched: Int, val items: List<BaseItemDto>)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MobileAtlasScreen(
    repository: JellyfinRepository,
    showRatings: Boolean,
    onBack: () -> Unit,
    onGoHome: () -> Unit,
    onOpenItem: (BaseItemDto) -> Unit
) {
    val s = LocalStrings.current
    var reloadKey by remember { mutableIntStateOf(0) }
    var progressText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var countries by remember { mutableStateOf<List<MobileAtlasStat>?>(null) }
    var filterMode by remember { mutableStateOf("all") }
    var selectedCountry by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reloadKey) {
        errorMsg = null
        countries = null
        progressText = ""
        repository.getLibraryMoviesForInsights { done, total ->
            progressText = "$done${if (total > done) " / $total" else ""}"
        }.onFailure { err ->
            errorMsg = err.message ?: (if (s.isEnglish) "Could not load library." else "No se pudo cargar la biblioteca.")
        }.onSuccess { loaded ->
            countries = withContext(Dispatchers.Default) {
                val map = HashMap<String, MutableList<BaseItemDto>>()
                loaded.forEach { m ->
                    m.normalizedCountries.toSet().forEach { c ->
                        if (c.isNotBlank()) map.getOrPut(c) { mutableListOf() }.add(m)
                    }
                }
                map.entries.map { (name, items) ->
                    MobileAtlasStat(name, items.size, items.count { it.isPlayed }, items.sortedByDescending { it.communityRating ?: 0f })
                }.sortedByDescending { it.total }
            }
        }
    }
    val title = if (s.isEnglish) "Cinema Atlas" else "Atlas cinéfilo"
    val err = errorMsg
    if (err != null) {
        MobileExplorerErrorView(title, err, onBack, onGoHome) { repository.clearInsightsCache(); reloadKey++ }
        return
    }
    val all = countries
    if (all == null) {
        val base = if (s.isEnglish) "Drawing atlas…" else "Trazando atlas…"
        LoadingView(if (progressText.isNotEmpty()) "$base ($progressText)" else base)
        return
    }
    val visited = all.count { it.watched > 0 }
    val shown = when (filterMode) {
        "visited" -> all.filter { it.watched > 0 }
        "pending" -> all.filter { it.watched == 0 }
        else -> all
    }
    val chosen = all.firstOrNull { it.name == selectedCountry }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding(),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MobileExplorerTopBar(
                title = title,
                eyebrow = "✦ $visited / ${all.size} ${if (s.isEnglish) "VISITED" else "VISITADOS"}",
                onBack = onBack,
                onGoHome = onGoHome
            )
        }
        item {
            Box(
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(190.dp)
                    .background(Brush.radialGradient(listOf(CinefinColors.Accent.copy(alpha = 0.08f), Color(0xFF060608))), RoundedCornerShape(12.dp))
                    .border(1.dp, CinefinColors.Border, RoundedCornerShape(12.dp)).padding(8.dp)
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    fun px(lat: Float, lon: Float) = Offset(((lon + 180f) / 360f) * size.width, ((90f - lat) / 180f) * size.height)
                    val continents = listOf(
                        listOf(60f to -150f, 70f to -80f, 40f to -70f, 15f to -90f, 20f to -120f),
                        listOf(10f to -80f, 5f to -40f, -20f to -38f, -52f to -68f, -40f to -75f, -5f to -80f),
                        listOf(62f to -10f, 65f to 35f, 38f to 30f, 36f to -10f),
                        listOf(34f to -15f, 32f to 42f, -34f to 32f, -34f to 16f, 10f to -16f),
                        listOf(68f to 40f, 66f to 145f, 22f to 140f, 8f to 96f, 16f to 62f, 34f to 36f),
                        listOf(-15f to 114f, -15f to 154f, -40f to 152f, -38f to 116f)
                    )
                    continents.forEach { pts ->
                        val p = Path()
                        pts.forEachIndexed { i, (la, lo) -> val pt = px(la, lo); if (i == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y) }
                        p.close()
                        drawPath(p, color = Color(0xFF14161D))
                        drawPath(p, color = CinefinColors.Accent.copy(alpha = 0.24f), style = Stroke(width = 1.2f))
                    }
                    all.forEach { c ->
                        val co = MOBILE_COUNTRY_COORDS[c.name] ?: return@forEach
                        val center = px(co.first, co.second)
                        val r = (3.5f + sqrt(c.total.toFloat()) * 1.9f).coerceIn(4f, 16f)
                        val col = if (c.watched > 0) CinefinColors.AccentFocus else CinefinColors.Accent.copy(alpha = 0.36f)
                        drawCircle(color = col.copy(alpha = 0.85f), radius = r, center = center)
                    }
                }
            }
        }
        item {
            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MobileChip("${if (s.isEnglish) "All" else "Todos"} (${all.size})", filterMode == "all") { filterMode = "all" }
                MobileChip("${if (s.isEnglish) "Visited" else "Visitados"} ($visited)", filterMode == "visited") { filterMode = "visited" }
                MobileChip("${if (s.isEnglish) "Pending" else "Sin visitar"} (${all.size - visited})", filterMode == "pending") { filterMode = "pending" }
            }
        }
        item {
            if (shown.isEmpty()) {
                Text(
                    if (all.isEmpty()) {
                        if (s.isEnglish) "No production countries were found in your movie metadata."
                        else "No se encontraron países de producción en los metadatos de tus películas."
                    } else {
                        if (s.isEnglish) "No countries match this filter." else "Ningún país coincide con este filtro."
                    },
                    color = CinefinColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else {
                FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    shown.forEach { c ->
                        MobileChip("${c.name} ${c.watched}/${c.total}", selectedCountry == c.name) {
                            selectedCountry = if (selectedCountry == c.name) null else c.name
                        }
                    }
                }
            }
        }
        if (chosen != null) {
            item {
                SectionHeader(chosen.name, "${chosen.watched}/${chosen.total} ${if (s.isEnglish) "WATCHED" else "VISTAS"}")
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(chosen.items, key = { it.id }) { m ->
                        PosterCard(m, repository, showRatings = showRatings, onClick = { onOpenItem(m) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MobileDnaScreen(
    repository: JellyfinRepository,
    onBack: () -> Unit,
    onGoHome: () -> Unit,
    onOpenSummary: () -> Unit,
    onOpenPerson: (String, String) -> Unit
) {
    val s = LocalStrings.current
    var reloadKey by remember { mutableIntStateOf(0) }
    var progressText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf<List<BaseItemDto>?>(null) }
    var peopleMissing by remember { mutableStateOf(false) }

    LaunchedEffect(reloadKey) {
        errorMsg = null
        loaded = null
        progressText = ""
        repository.getLibraryMoviesForInsights { done, total ->
            progressText = "$done${if (total > done) " / $total" else ""}"
        }.onFailure { err ->
            errorMsg = err.message ?: (if (s.isEnglish) "Could not load library." else "No se pudo cargar la biblioteca.")
        }.onSuccess {
            peopleMissing = repository.insightsPeopleMissing
            loaded = it
        }
    }
    val title = if (s.isEnglish) "Your Cinephile DNA" else "Tu ADN cinéfilo"
    val err = errorMsg
    if (err != null) {
        MobileExplorerErrorView(title, err, onBack, onGoHome) { repository.clearInsightsCache(); reloadKey++ }
        return
    }
    val movies = loaded ?: run {
        val base = if (s.isEnglish) "Analyzing DNA…" else "Analizando ADN…"
        LoadingView(if (progressText.isNotEmpty()) "$base ($progressText)" else base)
        return
    }
    val played = remember(movies) { movies.filter { it.isPlayed } }
    val totalHours = remember(played) { (played.sumOf { it.runTimeTicks ?: 0L } / 36_000_000_000L).toInt() }
    val avgRating = remember(played) {
        val r = played.mapNotNull { it.communityRating }
        if (r.isEmpty()) "—" else String.format("%.2f", r.average())
    }
    val classicPct = remember(played) {
        if (played.isEmpty()) 0 else (played.count { (it.productionYear ?: 9999) <= 1980 } * 100) / played.size
    }
    val decades = remember(played) {
        played.mapNotNull { it.productionYear?.let { y -> "${(y / 10) * 10}s" } }
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(7)
    }
    val maxDec = (decades.maxOfOrNull { it.value } ?: 1).coerceAtLeast(1)
    val topDir = remember(played) { played.flatMap { it.directors }.filter { it.id.isNotBlank() }.groupingBy { it.id to it.name }.eachCount().maxByOrNull { it.value } }
    val topAct = remember(played) { played.flatMap { it.cast }.filter { it.id.isNotBlank() }.groupingBy { it.id to it.name }.eachCount().maxByOrNull { it.value } }
    val blindSpots = remember(movies) {
        val byDir = HashMap<Pair<String, String>, Pair<Int, Int>>()
        movies.forEach { m ->
            m.directors.filter { it.id.isNotBlank() }.forEach { d ->
                val cur = byDir[d.id to d.name] ?: (0 to 0)
                byDir[d.id to d.name] = (cur.first + 1) to (cur.second + if (m.isPlayed) 1 else 0)
            }
        }
        byDir.entries.filter { it.value.first >= 4 && it.value.second == 0 }.sortedByDescending { it.value.first }.take(12)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding(),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MobileExplorerTopBar(
                title = title,
                eyebrow = "${played.size} / ${movies.size} ${if (s.isEnglish) "WATCHED" else "VISTAS"}",
                onBack = onBack,
                onGoHome = onGoHome
            )
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().background(CinefinColors.Surface, RoundedCornerShape(12.dp)).border(1.dp, CinefinColors.Border, RoundedCornerShape(12.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${totalHours}h · ★ $avgRating · ${if (s.isEnglish) "Classics" else "Clásicos"} $classicPct%", style = MaterialTheme.typography.titleMedium, color = CinefinColors.AccentFocus)
                topDir?.let { Text("${if (s.isEnglish) "Top director" else "Director favorito"}: ${it.key.second} (${it.value})", fontSize = 13.sp, color = CinefinColors.TextPrimary) }
                topAct?.let { Text("${if (s.isEnglish) "Top actor" else "Intérprete favorito"}: ${it.key.second} (${it.value})", fontSize = 13.sp, color = CinefinColors.TextSecondary) }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().background(CinefinColors.Surface, RoundedCornerShape(12.dp)).border(1.dp, CinefinColors.Border, RoundedCornerShape(12.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EyebrowText(if (s.isEnglish) "FAVORITE DECADES" else "DÉCADAS FAVORITAS")
                if (decades.isEmpty()) {
                    Text(if (s.isEnglish) "No watched movies yet." else "Aún sin películas vistas.", color = CinefinColors.TextSecondary)
                } else {
                    decades.forEach { (dec, cnt) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(dec, fontSize = 12.sp, modifier = Modifier.width(48.dp))
                            Box(Modifier.weight(1f).height(7.dp).background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(99.dp))) {
                                Box(Modifier.fillMaxWidth((cnt.toFloat() / maxDec).coerceIn(0f, 1f)).height(7.dp).background(CinefinColors.AccentFocus, RoundedCornerShape(99.dp)))
                            }
                            Text("$cnt", fontSize = 12.sp, color = CinefinColors.Accent)
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().background(CinefinColors.Surface, RoundedCornerShape(12.dp)).border(1.dp, CinefinColors.Border, RoundedCornerShape(12.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EyebrowText(if (s.isEnglish) "BLIND SPOTS · 4+ FILMS, 0 WATCHED" else "DEUDAS PENDIENTES · 4+ PELÍCULAS, 0 VISTAS")
                if (peopleMissing) {
                    Text(
                        if (s.isEnglish) "Cast and director metadata were unavailable on this server response."
                        else "Los datos de dirección y reparto no estuvieron disponibles en la respuesta del servidor.",
                        color = CinefinColors.TextSecondary
                    )
                } else if (blindSpots.isEmpty()) {
                    Text(if (s.isEnglish) "No big blind spots yet!" else "¡No tienes grandes directores sin estrenar!", color = CinefinColors.TextSecondary)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        blindSpots.forEach { (dir, counts) ->
                            MobileChip("${dir.second} (${counts.first})", false) { onOpenPerson(dir.first, dir.second) }
                        }
                    }
                }
            }
        }
        item {
            Box(Modifier.padding(horizontal = 16.dp)) {
                CinefinButton(text = if (s.isEnglish) "Year summary" else "Resumen del año", primary = false, onClick = onOpenSummary)
            }
        }
    }
}

private data class MobileEra(val years: String, val min: Int, val max: Int, val title: String, val subtitle: String)

@Composable
fun MobileFilmHistoryScreen(
    repository: JellyfinRepository,
    showRatings: Boolean,
    onBack: () -> Unit,
    onGoHome: () -> Unit,
    onOpenItem: (BaseItemDto) -> Unit
) {
    val s = LocalStrings.current
    var reloadKey by remember { mutableIntStateOf(0) }
    var progressText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf<List<BaseItemDto>?>(null) }

    LaunchedEffect(reloadKey) {
        errorMsg = null
        loaded = null
        progressText = ""
        repository.getLibraryMoviesForInsights { done, total ->
            progressText = "$done${if (total > done) " / $total" else ""}"
        }.onFailure { err ->
            errorMsg = err.message ?: (if (s.isEnglish) "Could not load library." else "No se pudo cargar la biblioteca.")
        }.onSuccess {
            loaded = it
        }
    }
    val title = if (s.isEnglish) "History of cinema" else "Historia del cine"
    val err = errorMsg
    if (err != null) {
        MobileExplorerErrorView(title, err, onBack, onGoHome) { repository.clearInsightsCache(); reloadKey++ }
        return
    }
    val movies = loaded ?: run {
        val base = if (s.isEnglish) "Building timeline…" else "Preparando línea temporal…"
        LoadingView(if (progressText.isNotEmpty()) "$base ($progressText)" else base)
        return
    }
    val eras = remember(s.isEnglish) {
        listOf(
            MobileEra("1895–1929", 1895, 1929, if (s.isEnglish) "Origins & Silent Era" else "Orígenes y Cine Mudo", if (s.isEnglish) "Visual grammar before sound" else "La gramática pura de la imagen"),
            MobileEra("1930–1949", 1930, 1949, if (s.isEnglish) "Golden Age & Classics" else "Época Dorada y Clásico", if (s.isEnglish) "Studios and noir" else "Grandes estudios y cine negro"),
            MobileEra("1950–1959", 1950, 1959, if (s.isEnglish) "Neorealism" else "Neorrealismo y Modernidad", if (s.isEnglish) "Out on the streets" else "La cámara sale a la calle"),
            MobileEra("1960–1969", 1960, 1969, if (s.isEnglish) "Nouvelle Vague" else "Nouvelle Vague y Nuevos Cines", if (s.isEnglish) "Global rupture" else "Ruptura y libertad formal"),
            MobileEra("1970–1979", 1970, 1979, if (s.isEnglish) "New Hollywood" else "Nuevo Hollywood y Autoría", if (s.isEnglish) "Personal masterpieces" else "Obras personales y crudeza"),
            MobileEra("1980–1999", 1980, 1999, if (s.isEnglish) "End of Century" else "Fin de Siglo y Cine Global", if (s.isEnglish) "Indie and Asian boom" else "Cine independiente y asiático"),
            MobileEra("2000–2099", 2000, 2099, if (s.isEnglish) "21st Century" else "Siglo XXI", if (s.isEnglish) "Digital era" else "Era digital y nuevas miradas")
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding(),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            MobileExplorerTopBar(
                title = title,
                eyebrow = "1895 → ${Calendar.getInstance().get(Calendar.YEAR)} · ${movies.size} ${if (s.isEnglish) "FILMS" else "PELÍCULAS"}",
                onBack = onBack,
                onGoHome = onGoHome
            )
        }
        if (movies.isEmpty()) {
            item {
                Text(
                    if (s.isEnglish) "No movies found in your library." else "No se encontraron películas en tu biblioteca.",
                    color = CinefinColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(eras, key = { it.years }) { era ->
                val list = remember(movies, era) { movies.filter { (it.productionYear ?: 0) in era.min..era.max } }
                val watched = list.count { it.isPlayed }
                val top = remember(list) { list.sortedByDescending { it.communityRating ?: 0f }.take(10) }
                val pct = (if (list.isEmpty()) 0f else watched.toFloat() / list.size).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        EyebrowText("${era.years} · $watched/${list.size} (${(pct * 100).toInt()}%)")
                        Text(era.title, style = MaterialTheme.typography.titleMedium, color = CinefinColors.TextPrimary)
                        Text(era.subtitle, fontSize = 12.sp, color = CinefinColors.TextSecondary)
                        Box(Modifier.fillMaxWidth().height(4.dp).background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(99.dp))) {
                            Box(Modifier.fillMaxWidth(pct).height(4.dp).background(CinefinColors.AccentFocus, RoundedCornerShape(99.dp)))
                        }
                    }
                    if (top.isNotEmpty()) {
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(top, key = { "${era.years}_${it.id}" }) { m ->
                                PosterCard(m, repository, showRatings = showRatings, onClick = { onOpenItem(m) })
                            }
                        }
                    }
                }
            }
        }
    }
}
