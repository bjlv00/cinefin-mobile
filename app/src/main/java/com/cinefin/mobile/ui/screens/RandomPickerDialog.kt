package com.cinefin.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.cinefin.mobile.data.api.JellyfinRepository
import com.cinefin.mobile.data.model.BaseItemDto
import com.cinefin.mobile.ui.components.CinefinButton
import com.cinefin.mobile.ui.components.CinefinFilmReelLoader
import com.cinefin.mobile.ui.components.EyebrowText
import com.cinefin.mobile.ui.components.MobileChip
import com.cinefin.mobile.ui.i18n.LocalStrings
import com.cinefin.mobile.ui.theme.CinefinColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RandomPickerDialog(
    repository: JellyfinRepository,
    onDismiss: () -> Unit,
    onOpenDetail: (BaseItemDto) -> Unit,
    onPlay: (BaseItemDto) -> Unit
) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()

    var unwatchedOnly by remember { mutableStateOf(true) }
    var maxMinutes by remember { mutableStateOf<Int?>(null) }
    var minRating by remember { mutableStateOf<Float?>(null) }
    var decade by remember { mutableStateOf<Int?>(null) }
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var selectedCountry by remember { mutableStateOf<String?>(null) }
    var genres by remember { mutableStateOf<List<String>>(emptyList()) }
    var picked by remember { mutableStateOf<BaseItemDto?>(null) }
    var loading by remember { mutableStateOf(false) }
    var emptyMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val serverGenres = repository.getLibraryFilters(parentId = null).getOrNull()?.genres ?: emptyList()
        genres = serverGenres.ifEmpty {
            listOf("Drama", "Comedia", "Thriller", "Ciencia ficción", "Terror", "Documental", "Animación")
        }
    }

    fun pick() {
        loading = true
        emptyMsg = null
        scope.launch {
            val pool = repository.getRandomMoviePool(
                onlyUnwatched = unwatchedOnly,
                decadeRange = decade?.let { it..it + 9 },
                genre = selectedGenre
            ).getOrDefault(emptyList()).filter { m ->
                val mins = ((m.runTimeTicks ?: 0L) / 600_000_000L).toInt()
                val okLen = maxMinutes == null || (mins in 1..maxMinutes!!)
                val okRating = minRating == null || (m.communityRating ?: 0f) >= minRating!!
                val okCountry = selectedCountry == null || m.normalizedCountries.any { it.equals(selectedCountry, ignoreCase = true) }
                okLen && okRating && okCountry
            }

            picked = pool.randomOrNull()
            if (picked == null) {
                emptyMsg = if (s.isEnglish) "No movies match those filters." else "No hay películas que cumplan esos filtros."
            }
            loading = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = CinefinColors.Surface,
            border = BorderStroke(1.dp, CinefinColors.Border)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        EyebrowText(if (s.isEnglish) "MOVIE ROULETTE" else "RULETA DE CINE")
                        Text(if (s.isEnglish) "What to watch tonight?" else "¿Qué veo esta noche?", style = MaterialTheme.typography.headlineMedium)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, s.close, tint = CinefinColors.TextPrimary) }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MobileChip(if (s.isEnglish) "Unwatched only" else "Solo no vistas", unwatchedOnly) { unwatchedOnly = true }
                    MobileChip(if (s.isEnglish) "Include watched" else "Incluir vistas", !unwatchedOnly) { unwatchedOnly = false }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(null to if (s.isEnglish) "Any length" else "Sin límite", 90 to "≤ 90 min", 105 to "≤ 105 min", 120 to "≤ 120 min").forEach { (m, lbl) ->
                        MobileChip(lbl, maxMinutes == m) { maxMinutes = m }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(null to if (s.isEnglish) "Any rating" else "Cualquier nota", 6.5f to "≥ 6.5", 7.0f to "≥ 7.0", 7.5f to "≥ 7.5", 8.0f to "≥ 8.0").forEach { (r, lbl) ->
                        MobileChip(lbl, minRating == r) { minRating = r }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MobileChip(if (s.isEnglish) "All" else "Todas", decade == null) { decade = null }
                    listOf(2020, 2010, 2000, 1990, 1980, 1970, 1960).forEach { d ->
                        MobileChip("${d}s", decade == d) { decade = d }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MobileChip(if (s.isEnglish) "Any country" else "Cualquier país", selectedCountry == null) { selectedCountry = null }
                    listOf("España", "Francia", "Italia", "Japón", "EE. UU.", "Reino Unido", "Corea del Sur").forEach { c ->
                        MobileChip(c, selectedCountry == c) { selectedCountry = c }
                    }
                }

                if (genres.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MobileChip(if (s.isEnglish) "Any genre" else "Cualquier género", selectedGenre == null) { selectedGenre = null }
                        genres.take(16).forEach { g ->
                            MobileChip(g, selectedGenre == g) { selectedGenre = g }
                        }
                    }
                }

                CinefinButton(
                    text = when {
                        loading -> if (s.isEnglish) "Searching movies…" else "Buscando película…"
                        picked == null -> if (s.isEnglish) "Pick a movie" else "Elegir película"
                        else -> if (s.isEnglish) "Try another" else "Probar otra"
                    },
                    icon = Icons.Rounded.Casino,
                    primary = true,
                    enabled = !loading,
                    onClick = ::pick,
                    modifier = Modifier.fillMaxWidth()
                )

                if (loading) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CinefinFilmReelLoader(size = 32.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (s.isEnglish) "Searching your library…" else "Buscando en tu biblioteca…",
                            color = CinefinColors.AccentFocus,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                emptyMsg?.let { Text(it, color = CinefinColors.TextSecondary, style = MaterialTheme.typography.bodyMedium) }

                picked?.let { movie ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CinefinColors.SurfaceElevated,
                        border = BorderStroke(1.dp, CinefinColors.Accent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                repository.primaryImageUrl(movie, 280)?.let { url ->
                                    AsyncImage(
                                        model = url,
                                        contentDescription = movie.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.width(80.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(6.dp)).background(CinefinColors.Surface)
                                    )
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(movie.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        listOfNotNull(
                                            movie.directors.firstOrNull()?.name,
                                            movie.productionYear?.toString(),
                                            movie.normalizedCountries.firstOrNull(),
                                            movie.formattedRuntime
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    movie.communityRating?.let {
                                        Text("★ ${"%.1f".format(it)}", color = CinefinColors.Gold, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CinefinButton(s.play, { onPlay(movie) }, icon = Icons.Rounded.PlayArrow, primary = true, modifier = Modifier.weight(1f))
                                CinefinButton(s.details, { onOpenDetail(movie) }, icon = Icons.Rounded.Info, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
