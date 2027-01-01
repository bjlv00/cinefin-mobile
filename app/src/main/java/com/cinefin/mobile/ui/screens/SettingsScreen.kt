package com.cinefin.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.cinefin.mobile.BuildConfig
import com.cinefin.mobile.data.api.AppReleaseInfo
import com.cinefin.mobile.data.api.ElementumClient
import com.cinefin.mobile.data.api.ElementumConfig
import com.cinefin.mobile.data.api.GitHubUpdater
import com.cinefin.mobile.data.api.JellyfinRepository
import com.cinefin.mobile.data.local.SavedProfile
import com.cinefin.mobile.data.local.SessionPreferences
import com.cinefin.mobile.data.local.SessionState
import com.cinefin.mobile.ui.components.CinefinButton
import com.cinefin.mobile.ui.components.EyebrowText
import com.cinefin.mobile.ui.components.MobileChip
import com.cinefin.mobile.ui.i18n.LocalStrings
import com.cinefin.mobile.ui.theme.CinefinColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalCoilApi::class)
@Composable
fun SettingsScreen(
    session: SessionState,
    preferences: SessionPreferences,
    repository: JellyfinRepository? = null,
    onSwitchProfile: (SavedProfile) -> Unit,
    onAddUser: () -> Unit,
    onLogout: () -> Unit,
    onStartScreensaver: () -> Unit
) {
    val s = LocalStrings.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var cacheMsg by remember { mutableStateOf<String?>(null) }
    var showLicense by remember { mutableStateOf(false) }
    var showSyncPlay by remember { mutableStateOf(false) }

    // Elementum optional config state (collapsed when configured)
    val elIsConfigured = session.elementumEnabled && session.elementumUrl.isNotBlank()
    var elExpanded by remember(elIsConfigured) { mutableStateOf(!elIsConfigured) }
    var elEnabled by remember(session.elementumEnabled) { mutableStateOf(session.elementumEnabled) }
    var elUrl by remember(session.elementumUrl) { mutableStateOf(session.elementumUrl) }
    var elUser by remember(session.elementumUsername) { mutableStateOf(session.elementumUsername) }
    var elPass by remember(session.elementumPassword) { mutableStateOf(session.elementumPassword) }
    var elStatus by remember { mutableStateOf<String?>(null) }
    var elTesting by remember { mutableStateOf(false) }

    // GitHub updater state
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var downloadingUpdate by remember { mutableStateOf(false) }
    var downloadPct by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            EyebrowText(s.settingsEyebrow)
            Text(s.settingsTitle, style = MaterialTheme.typography.headlineLarge, fontSize = 26.sp)
        }

        // Language & Default Search
        item {
            SettingsCard(s.languageSection) {
                Text(s.languageLabel, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MobileChip("Español", session.appLanguage != "en") { preferences.updatePlayerSettings(appLanguage = "es") }
                    MobileChip("English", session.appLanguage == "en") { preferences.updatePlayerSettings(appLanguage = "en") }
                }
                Text(if (s.isEnglish) "Default search source" else "Buscador por defecto", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MobileChip("Jellyfin", session.defaultSearchSource != "elementum" && session.defaultSearchSource != "both") { preferences.updatePlayerSettings(defaultSearchSource = "jellyfin") }
                    MobileChip("Elementum", session.defaultSearchSource == "elementum") { preferences.updatePlayerSettings(defaultSearchSource = "elementum") }
                    MobileChip(if (s.isEnglish) "Both" else "Ambos", session.defaultSearchSource == "both") { preferences.updatePlayerSettings(defaultSearchSource = "both") }
                }
            }
        }

        // Account & Profiles
        item {
            SettingsCard(s.accountSection) {
                Text("${session.username} · ${session.serverName}", style = MaterialTheme.typography.titleMedium)
                Text(session.serverUrl, style = MaterialTheme.typography.bodyMedium, color = CinefinColors.TextMuted)
                if (session.savedProfiles.size > 1) {
                    Text(s.switchProfile, style = MaterialTheme.typography.labelMedium, color = CinefinColors.Accent)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        session.savedProfiles.forEach { prof ->
                            val current = prof.userId == session.userId && prof.serverUrl == session.serverUrl
                            MobileChip(prof.username, current) { if (!current) onSwitchProfile(prof) }
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CinefinButton(text = s.addUser, icon = Icons.Rounded.PersonAdd, onClick = onAddUser)
                    CinefinButton(text = s.signOut, icon = Icons.AutoMirrored.Rounded.Logout, onClick = onLogout)
                }
            }
        }

        // Playback
        item {
            SettingsCard(s.playbackSection) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MobileChip("Direct Play", session.preferDirectPlay) { preferences.updatePlayerSettings(preferDirectPlay = true) }
                    MobileChip("Transcode HLS", !session.preferDirectPlay) { preferences.updatePlayerSettings(preferDirectPlay = false) }
                }
                Text(if (s.isEnglish) "Max bitrate" else "Bitrate máximo", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(8, 15, 25, 40, 80).forEach { mbps ->
                        MobileChip("$mbps Mbps", session.maxBitrateMbps == mbps) {
                            preferences.updatePlayerSettings(maxBitrateMbps = mbps)
                        }
                    }
                }
                Text(if (s.isEnglish) "External player" else "Reproductor externo", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MobileChip(if (s.isEnglish) "Built-in (ExoPlayer)" else "Integrado (ExoPlayer)", !session.useExternalVlc) {
                        preferences.updatePlayerSettings(useExternalVlc = false)
                    }
                    MobileChip("VLC", session.useExternalVlc) {
                        preferences.updatePlayerSettings(useExternalVlc = true)
                    }
                }
                Text(if (s.isEnglish) "Show IMDb rating on cards" else "Mostrar nota IMDb en carátulas", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MobileChip(if (s.isEnglish) "Yes" else "Sí", session.showRatingsOnCards) {
                        preferences.updatePlayerSettings(showRatingsOnCards = true)
                    }
                    MobileChip("No", !session.showRatingsOnCards) {
                        preferences.updatePlayerSettings(showRatingsOnCards = false)
                    }
                }
                Text(if (s.isEnglish) "Dynamic accent color from poster" else "Color de acento según el póster", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MobileChip(if (s.isEnglish) "Gold (default)" else "Dorado", !session.dynamicAccent) {
                        preferences.updatePlayerSettings(dynamicAccent = false)
                    }
                    MobileChip(if (s.isEnglish) "Adaptive" else "Adaptativo", session.dynamicAccent) {
                        preferences.updatePlayerSettings(dynamicAccent = true)
                    }
                }
                Text(if (s.isEnglish) "Interface font size" else "Tamaño de letra de la interfaz", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0.9f to if (s.isEnglish) "Small" else "Pequeño",
                        1.0f to "Normal",
                        1.15f to if (s.isEnglish) "Large" else "Grande",
                        1.3f to if (s.isEnglish) "Extra large" else "Muy grande"
                    ).forEach { (sc, lbl) ->
                        MobileChip(lbl, kotlin.math.abs(session.uiFontScale - sc) < 0.02f) {
                            preferences.updatePlayerSettings(uiFontScale = sc)
                        }
                    }
                }
            }
        }

        // Audio
        item {
            SettingsCard(s.audioSection) {
                Text(if (s.isEnglish) "Preferred language" else "Idioma preferido", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("spa" to "Español", "eng" to "English", "fra" to "Français", "jpn" to "日本語").forEach { (code, lbl) ->
                        MobileChip(lbl, session.preferredAudioLang == code) {
                            preferences.updatePlayerSettings(preferredAudioLang = code)
                        }
                    }
                }
                Text(if (s.isEnglish) "Night dialogue boost" else "Realce nocturno de diálogos", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MobileChip(if (s.isEnglish) "On (+4.5 dB)" else "Activado (+4.5 dB)", session.audioNightMode) {
                        preferences.updatePlayerSettings(audioNightMode = true)
                    }
                    MobileChip("Off", !session.audioNightMode) {
                        preferences.updatePlayerSettings(audioNightMode = false)
                    }
                }
                Text(if (s.isEnglish) "Credits countdown (next episode)" else "Cuenta atrás de créditos (siguiente episodio)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 15 to "15s", 30 to "30s", 45 to "45s", 60 to "60s", 90 to "90s").forEach { (sec, lbl) ->
                        MobileChip(lbl, session.creditsCountdownSeconds == sec) {
                            preferences.updatePlayerSettings(creditsCountdownSeconds = sec)
                        }
                    }
                }
            }
        }

        // Subtitles
        item {
            SettingsCard(s.subtitlesSection) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("smart" to if (s.isEnglish) "Smart" else "Inteligente", "always" to if (s.isEnglish) "Always" else "Siempre", "off" to "Off").forEach { (code, lbl) ->
                        MobileChip(lbl, session.subtitleMode == code) {
                            preferences.updatePlayerSettings(subtitleMode = code)
                        }
                    }
                }
                Text(if (s.isEnglish) "Style" else "Estilo", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MobileChip(if (s.isEnglish) "Shadow" else "Sombra", session.subtitleStyle == "shadow") {
                        preferences.updatePlayerSettings(subtitleStyle = "shadow")
                    }
                    MobileChip(if (s.isEnglish) "Dark box" else "Caja oscura", session.subtitleStyle == "box") {
                        preferences.updatePlayerSettings(subtitleStyle = "box")
                    }
                    MobileChip(if (s.isEnglish) "Amber" else "Ámbar", session.subtitleStyle == "yellow") {
                        preferences.updatePlayerSettings(subtitleStyle = "yellow")
                    }
                }
            }
        }

        // Screensaver & Cache
        item {
            SettingsCard(s.screensaverSection) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 3 to "3 min", 5 to "5 min", 10 to "10 min").forEach { (m, lbl) ->
                        MobileChip(lbl, session.screensaverMinutes == m) {
                            preferences.updatePlayerSettings(screensaverMinutes = m)
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CinefinButton(text = s.activateScreensaverNow, icon = Icons.Rounded.AutoAwesome, onClick = onStartScreensaver)
                    if (repository != null) {
                        CinefinButton(
                            text = if (s.isEnglish) "Watch together (SyncPlay)" else "Ver en grupo (SyncPlay)",
                            icon = Icons.Rounded.Groups,
                            onClick = { showSyncPlay = true }
                        )
                    }
                    CinefinButton(text = s.clearImageCache, icon = Icons.Rounded.DeleteSweep, onClick = {
                        ctx.imageLoader.memoryCache?.clear()
                        ctx.imageLoader.diskCache?.clear()
                        cacheMsg = s.cacheCleared
                    })
                }
                cacheMsg?.let { Text(it, fontSize = 12.sp, color = CinefinColors.Accent) }
            }
        }

        // Updates
        item {
            SettingsCard(if (s.isEnglish) "Updates" else "Actualizaciones") {
                Text(
                    "Cinefin Mobile v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CinefinButton(
                        text = if (checkingUpdate) (if (s.isEnglish) "Checking…" else "Comprobando…") else (if (s.isEnglish) "Check for updates" else "Buscar actualizaciones"),
                        icon = Icons.Rounded.SystemUpdate,
                        enabled = !checkingUpdate && !downloadingUpdate,
                        onClick = {
                            checkingUpdate = true
                            updateStatus = null
                            scope.launch {
                                GitHubUpdater.checkLatestRelease(BuildConfig.VERSION_NAME)
                                    .onSuccess { info ->
                                        updateInfo = info
                                        updateStatus = if (info.isNewer) {
                                            if (s.isEnglish) "New version available: ${info.tagName}" else "Nueva versión disponible: ${info.tagName}"
                                        } else {
                                            if (s.isEnglish) "You are up to date (${info.tagName})" else "Ya tienes la última versión (${info.tagName})"
                                        }
                                    }
                                    .onFailure { err ->
                                        updateStatus = err.message ?: (if (s.isEnglish) "Check failed" else "Error al comprobar")
                                    }
                                checkingUpdate = false
                            }
                        }
                    )
                    val avail = updateInfo
                    if (avail != null && avail.isNewer && !avail.apkUrl.isNullOrBlank()) {
                        CinefinButton(
                            text = if (downloadingUpdate) "${downloadPct}%" else (if (s.isEnglish) "Download & install" else "Descargar e instalar"),
                            icon = Icons.Rounded.Download,
                            primary = true,
                            enabled = !downloadingUpdate,
                            onClick = {
                                downloadingUpdate = true
                                downloadPct = 0
                                scope.launch {
                                    GitHubUpdater.downloadApk(
                                        context = ctx,
                                        apkUrl = avail.apkUrl,
                                        onProgress = { downloadPct = it }
                                    ).onSuccess { file ->
                                        val ok = GitHubUpdater.launchInstaller(ctx, file)
                                        if (!ok) {
                                            updateStatus = if (s.isEnglish) "Allow installs from this source and tap again" else "Permite instalar desde esta fuente y vuelve a pulsar"
                                        }
                                    }.onFailure { err ->
                                        updateStatus = err.message ?: "Error"
                                    }
                                    downloadingUpdate = false
                                }
                            }
                        )
                    }
                }
                if (downloadingUpdate) {
                    LinearProgressIndicator(
                        progress = { (downloadPct / 100f).coerceIn(0f, 1f) },
                        color = CinefinColors.Accent,
                        trackColor = CinefinColors.SurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                updateStatus?.let { Text(it, fontSize = 12.sp, color = CinefinColors.Accent) }
                updateInfo?.takeIf { it.isNewer && it.releaseNotes.isNotBlank() }?.let {
                    Text(it.releaseNotes.take(400), fontSize = 11.sp, color = CinefinColors.TextMuted)
                }
            }
        }

        // License
        item {
            SettingsCard(s.licenseSection) {
                Text(
                    "Cinefin Mobile v${BuildConfig.VERSION_NAME} · GNU GPL v3.0",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    if (s.isEnglish) "Independent open-source Jellyfin client, not affiliated with Jellyfin."
                    else "Cliente Jellyfin independiente de código abierto, no afiliado con Jellyfin.",
                    style = MaterialTheme.typography.bodyMedium
                )
                CinefinButton(text = s.viewLicenseButton, onClick = { showLicense = true })
            }
        }

        // Optional standalone Elementum server (bottom & collapsible when configured)
        item {
            SettingsCard(if (s.isEnglish) "Elementum (optional)" else "Elementum (opcional)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (elIsConfigured && !elExpanded) {
                                if (s.isEnglish) "✓ Configured: ${session.elementumUrl}" else "✓ Configurado: ${session.elementumUrl}"
                            } else {
                                if (s.isEnglish) "External Elementum server" else "Servidor externo Elementum"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (elIsConfigured) CinefinColors.AccentFocus else CinefinColors.TextPrimary
                        )
                        if (!elExpanded) {
                            Text(
                                if (s.isEnglish) "Collapsed to keep settings clean." else "Plegado para no estorbar.",
                                fontSize = 11.sp,
                                color = CinefinColors.TextMuted
                            )
                        }
                    }
                    CinefinButton(
                        text = if (elExpanded) (if (s.isEnglish) "Hide" else "Ocultar") else (if (s.isEnglish) "Configure" else "Configurar"),
                        icon = if (elExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        onClick = { elExpanded = !elExpanded }
                    )
                }

                if (elExpanded) {
                    Text(
                        if (s.isEnglish) "Connect to your own Elementum server (separate from Jellyfin). Disabled by default; no indexers or scrapers are bundled."
                        else "Conéctate a tu propio servidor Elementum (separado de Jellyfin). Desactivado por defecto; no incluye indexadores ni scrapers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CinefinColors.TextMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MobileChip(if (s.isEnglish) "Disabled" else "Desactivado", !elEnabled) {
                            elEnabled = false
                            preferences.updateElementumSettings(enabled = false, url = elUrl, username = elUser, password = elPass)
                            elStatus = if (s.isEnglish) "Elementum disabled" else "Elementum desactivado"
                        }
                        MobileChip(if (s.isEnglish) "Enabled" else "Activado", elEnabled) {
                            elEnabled = true
                            preferences.updateElementumSettings(enabled = true, url = elUrl, username = elUser, password = elPass)
                        }
                    }
                    if (elEnabled) {
                        val tfColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CinefinColors.AccentFocus,
                            unfocusedBorderColor = CinefinColors.Border,
                            focusedTextColor = CinefinColors.TextPrimary,
                            unfocusedTextColor = CinefinColors.TextPrimary,
                            focusedContainerColor = CinefinColors.SurfaceElevated,
                            unfocusedContainerColor = CinefinColors.SurfaceElevated,
                            cursorColor = CinefinColors.AccentFocus
                        )
                        OutlinedTextField(
                            value = elUrl,
                            onValueChange = { elUrl = it },
                            label = { Text(if (s.isEnglish) "Server URL (e.g. http://192.168.1.50:65220)" else "URL del servidor (ej. http://192.168.1.50:65220)") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = elUser,
                            onValueChange = { elUser = it },
                            label = { Text(if (s.isEnglish) "Username (optional)" else "Usuario (opcional)") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = elPass,
                            onValueChange = { elPass = it },
                            label = { Text(if (s.isEnglish) "Password (optional)" else "Contraseña (opcional)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            colors = tfColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CinefinButton(
                                text = if (s.isEnglish) "Save" else "Guardar",
                                primary = true,
                                onClick = {
                                    preferences.updateElementumSettings(enabled = elEnabled && elUrl.isNotBlank(), url = elUrl, username = elUser, password = elPass)
                                    if (elUrl.isNotBlank()) elExpanded = false
                                    elStatus = if (s.isEnglish) "Saved" else "Guardado"
                                }
                            )
                            CinefinButton(
                                text = if (elTesting) (if (s.isEnglish) "Testing…" else "Probando…") else (if (s.isEnglish) "Test connection" else "Probar conexión"),
                                enabled = !elTesting && elUrl.isNotBlank(),
                                onClick = {
                                    preferences.updateElementumSettings(enabled = elEnabled, url = elUrl, username = elUser, password = elPass)
                                    elTesting = true
                                    elStatus = null
                                    scope.launch {
                                        ElementumClient.testConnection(
                                            ElementumConfig(elUrl, elUser, elPass)
                                        ).onSuccess { info ->
                                            elStatus = if (s.isEnglish) "Connected · Elementum v${info.version}" else "Conectado · Elementum v${info.version}"
                                        }.onFailure { err ->
                                            elStatus = err.message ?: (if (s.isEnglish) "Connection error" else "Error de conexión")
                                        }
                                        elTesting = false
                                    }
                                }
                            )
                        }
                    }
                }
                elStatus?.let {
                    Text(it, fontSize = 12.sp, color = CinefinColors.Accent)
                }
            }
        }
    }

    if (showSyncPlay && repository != null) {
        SyncPlayDialog(
            repository = repository,
            onDismiss = { showSyncPlay = false }
        )
    }

    if (showLicense) {
        AlertDialog(
            onDismissRequest = { showLicense = false },
            containerColor = CinefinColors.Surface,
            titleContentColor = CinefinColors.TextPrimary,
            textContentColor = CinefinColors.TextSecondary,
            title = { Text(s.licenseTitle) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Cinefin Mobile is free software licensed under the GNU General Public License v3.0 (GPL-3.0). " +
                            "You may redistribute and/or modify it under the terms of the GPL-3.0 license published by the Free Software Foundation."
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Third-party open-source libraries (Apache License 2.0): Jetpack Compose, AndroidX Media3 / ExoPlayer, Retrofit, OkHttp, kotlinx.serialization, Coil.",
                        fontSize = 12.sp,
                        color = CinefinColors.TextMuted
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicense = false }) { Text(s.close, color = CinefinColors.Accent) }
            }
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CinefinColors.Surface,
        border = BorderStroke(1.dp, CinefinColors.Border)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EyebrowText(title)
            content()
        }
    }
}
