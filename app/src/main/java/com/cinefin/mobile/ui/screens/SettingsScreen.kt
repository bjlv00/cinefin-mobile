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
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.cinefin.mobile.data.local.SavedProfile
import com.cinefin.mobile.data.local.SessionPreferences
import com.cinefin.mobile.data.local.SessionState
import com.cinefin.mobile.ui.components.CinefinButton
import com.cinefin.mobile.ui.components.EyebrowText
import com.cinefin.mobile.ui.components.MobileChip
import com.cinefin.mobile.ui.i18n.LocalStrings
import com.cinefin.mobile.ui.theme.CinefinColors

@OptIn(ExperimentalLayoutApi::class, ExperimentalCoilApi::class)
@Composable
fun SettingsScreen(
    session: SessionState,
    preferences: SessionPreferences,
    onSwitchProfile: (SavedProfile) -> Unit,
    onAddUser: () -> Unit,
    onLogout: () -> Unit,
    onStartScreensaver: () -> Unit
) {
    val s = LocalStrings.current
    val ctx = LocalContext.current
    var cacheMsg by remember { mutableStateOf<String?>(null) }
    var showLicense by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(CinefinColors.Background).statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            EyebrowText(s.settingsEyebrow)
            Text(s.settingsTitle, style = MaterialTheme.typography.headlineLarge, fontSize = 26.sp)
        }

        // Language
        item {
            SettingsCard(s.languageSection) {
                Text(s.languageLabel, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MobileChip("Español", session.appLanguage != "en") { preferences.updatePlayerSettings(appLanguage = "es") }
                    MobileChip("English", session.appLanguage == "en") { preferences.updatePlayerSettings(appLanguage = "en") }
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
                    CinefinButton(text = s.clearImageCache, icon = Icons.Rounded.DeleteSweep, onClick = {
                        ctx.imageLoader.memoryCache?.clear()
                        ctx.imageLoader.diskCache?.clear()
                        cacheMsg = s.cacheCleared
                    })
                }
                cacheMsg?.let { Text(it, fontSize = 12.sp, color = CinefinColors.Accent) }
            }
        }

        // License
        item {
            SettingsCard(s.licenseSection) {
                Text(
                    "Cinefin Mobile · GNU GPL v3.0",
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
