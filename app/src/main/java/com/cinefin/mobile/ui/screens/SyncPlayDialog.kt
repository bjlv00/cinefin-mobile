package com.cinefin.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cinefin.mobile.data.api.JellyfinRepository
import com.cinefin.mobile.ui.components.CinefinButton
import com.cinefin.mobile.ui.components.CinefinFilmReelLoader
import com.cinefin.mobile.ui.components.EyebrowText
import com.cinefin.mobile.ui.i18n.LocalStrings
import com.cinefin.mobile.ui.theme.CinefinColors
import kotlinx.coroutines.launch

@Composable
fun SyncPlayDialog(
    repository: JellyfinRepository,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var groups by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf<String?>(null) }
    var newName by remember { mutableStateOf("Cinefin") }

    fun refresh() {
        loading = true
        scope.launch {
            groups = repository.listSyncPlayGroups()
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        EyebrowText("JELLYFIN SYNCPLAY")
                        Text(
                            if (s.isEnglish) "Watch together" else "Ver en grupo",
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    Row {
                        IconButton(onClick = { refresh() }) {
                            Icon(Icons.Rounded.Refresh, "Actualizar", tint = CinefinColors.TextPrimary)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, s.close, tint = CinefinColors.TextPrimary)
                        }
                    }
                }

                Text(
                    if (s.isEnglish) "Create or join a SyncPlay group on your Jellyfin server to watch in sync."
                    else "Crea o únete a un grupo SyncPlay en tu servidor Jellyfin para ver en sincronía.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CinefinColors.TextSecondary
                )

                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text(if (s.isEnglish) "Group name" else "Nombre del grupo") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinefinColors.AccentFocus,
                        unfocusedBorderColor = CinefinColors.Border,
                        focusedTextColor = CinefinColors.TextPrimary,
                        unfocusedTextColor = CinefinColors.TextPrimary,
                        cursorColor = CinefinColors.AccentFocus,
                        focusedContainerColor = CinefinColors.SurfaceElevated,
                        unfocusedContainerColor = CinefinColors.SurfaceElevated
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CinefinButton(
                        text = if (s.isEnglish) "Create group" else "Crear grupo",
                        icon = Icons.Rounded.Add,
                        primary = true,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val name = newName.trim().ifBlank { "Cinefin" }
                            scope.launch {
                                repository.createSyncPlayGroup(name)
                                    .onSuccess {
                                        status = if (s.isEnglish) "Group «$name» created." else "Grupo «$name» creado."
                                        refresh()
                                    }
                                    .onFailure { status = "Error: ${it.message ?: ""}" }
                            }
                        }
                    )
                    CinefinButton(
                        text = if (s.isEnglish) "Leave" else "Salir",
                        icon = Icons.Rounded.Logout,
                        onClick = {
                            scope.launch {
                                repository.leaveSyncPlayGroup()
                                    .onSuccess {
                                        status = if (s.isEnglish) "Left group." else "Has salido del grupo."
                                        refresh()
                                    }
                                    .onFailure { status = "Error: ${it.message ?: ""}" }
                            }
                        }
                    )
                }

                status?.let { Text(it, fontSize = 12.sp, color = CinefinColors.AccentFocus) }

                EyebrowText(if (s.isEnglish) "ACTIVE GROUPS" else "GRUPOS ACTIVOS")
                when {
                    loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CinefinFilmReelLoader(size = 24.dp)
                        Text(if (s.isEnglish) "Loading…" else "Cargando…", style = MaterialTheme.typography.bodyMedium)
                    }
                    groups.isEmpty() -> Text(
                        if (s.isEnglish) "No active SyncPlay groups." else "No hay grupos SyncPlay activos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CinefinColors.TextMuted
                    )
                    else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        groups.forEach { (id, name) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CinefinColors.SurfaceElevated, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(name, style = MaterialTheme.typography.titleMedium)
                                    Text(id.take(12), fontSize = 11.sp, color = CinefinColors.TextMuted)
                                }
                                CinefinButton(
                                    text = if (s.isEnglish) "Join" else "Unirse",
                                    icon = Icons.Rounded.Groups,
                                    primary = true,
                                    onClick = {
                                        scope.launch {
                                            repository.joinSyncPlayGroup(id)
                                                .onSuccess { status = if (s.isEnglish) "Joined «$name»." else "Te has unido a «$name»." }
                                                .onFailure { status = "Error: ${it.message ?: ""}" }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
