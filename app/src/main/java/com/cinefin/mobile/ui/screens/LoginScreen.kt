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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinefin.mobile.data.api.JellyfinRepository
import com.cinefin.mobile.data.local.SavedProfile
import com.cinefin.mobile.data.model.QuickConnectResult
import com.cinefin.mobile.ui.components.CinefinBrandLogo
import com.cinefin.mobile.ui.components.CinefinButton
import com.cinefin.mobile.ui.components.CinefinFilmReelLoader
import com.cinefin.mobile.ui.components.EyebrowText
import com.cinefin.mobile.ui.components.MobileChip
import com.cinefin.mobile.ui.i18n.LocalStrings
import com.cinefin.mobile.ui.theme.CinefinColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(
    repository: JellyfinRepository,
    savedProfiles: List<SavedProfile>,
    initialServerUrl: String,
    onLanguageChange: (String) -> Unit,
    onAuthenticated: () -> Unit
) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf("server") } // server | creds | qc
    var serverUrl by remember { mutableStateOf(initialServerUrl.ifBlank { "http://192.168.1." }) }
    var serverName by remember { mutableStateOf("Jellyfin") }
    var quickConnectEnabled by remember { mutableStateOf(false) }
    var qcResult by remember { mutableStateOf<QuickConnectResult?>(null) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CinefinColors.Accent,
        unfocusedBorderColor = CinefinColors.Border,
        focusedTextColor = CinefinColors.TextPrimary,
        unfocusedTextColor = CinefinColors.TextPrimary,
        cursorColor = CinefinColors.Accent,
        focusedContainerColor = CinefinColors.Background,
        unfocusedContainerColor = CinefinColors.Background
    )

    fun connectServer() {
        if (serverUrl.isBlank()) return
        loading = true
        error = null
        scope.launch {
            val res = repository.testServer(serverUrl)
            res.onSuccess { info ->
                serverUrl = repository.normalizeServerUrl(serverUrl)
                serverName = info.serverName?.takeIf { it.isNotBlank() } ?: "Jellyfin"
                quickConnectEnabled = repository.isQuickConnectEnabled(serverUrl)
                step = "creds"
            }.onFailure {
                error = (if (s.isEnglish) "Could not connect: " else "No se pudo conectar: ") + (it.message ?: "")
            }
            loading = false
        }
    }

    fun doLogin() {
        if (username.isBlank()) return
        loading = true
        error = null
        scope.launch {
            repository.login(serverUrl, username.trim(), password)
                .onSuccess { onAuthenticated() }
                .onFailure {
                    error = (if (s.isEnglish) "Sign-in error: " else "Error de acceso: ") + (it.message ?: "")
                }
            loading = false
        }
    }

    LaunchedEffect(step, qcResult?.secret) {
        val secret = qcResult?.secret ?: return@LaunchedEffect
        if (step != "qc") return@LaunchedEffect
        while (step == "qc") {
            delay(2500)
            val status = repository.checkQuickConnect(serverUrl, secret).getOrNull()
            if (status?.authenticated == true) {
                repository.completeQuickConnectLogin(serverUrl, secret, serverName)
                    .onSuccess { onAuthenticated() }
                    .onFailure { error = it.message; step = "creds" }
                break
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CinefinColors.Background)
            .systemBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CinefinBrandLogo()
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MobileChip("ES", !s.isEnglish) { onLanguageChange("es") }
                    MobileChip("EN", s.isEnglish) { onLanguageChange("en") }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (s.isEnglish) "Your auteur film library, in your pocket." else "Tu videoteca de autor, en cualquier lugar.",
                    style = MaterialTheme.typography.headlineLarge,
                    fontSize = 28.sp
                )
                Text(
                    text = if (s.isEnglish) "Connect your Jellyfin server for a nocturnal experience focused on collections and directors."
                    else "Conecta tu servidor Jellyfin y disfruta de una experiencia nocturna centrada en tus colecciones y directores.",
                    style = MaterialTheme.typography.bodyMedium
                )
                EyebrowText("DIRECT PLAY · HLS · COLECCIONES")
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CinefinColors.Surface,
                border = BorderStroke(1.dp, CinefinColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (step) {
                        "server" -> {
                            EyebrowText(if (s.isEnglish) "CONNECT SERVER" else "CONECTAR SERVIDOR")
                            Text(
                                if (s.isEnglish) "Jellyfin address" else "Dirección de Jellyfin",
                                style = MaterialTheme.typography.titleLarge
                            )
                            OutlinedTextField(
                                value = serverUrl,
                                onValueChange = { serverUrl = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text(if (s.isEnglish) "Server URL" else "URL del servidor") },
                                placeholder = { Text("http://192.168.1.50:8096") },
                                colors = fieldColors,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(onGo = { connectServer() })
                            )
                            if (savedProfiles.isNotEmpty()) {
                                Text(
                                    if (s.isEnglish) "Saved profiles" else "Perfiles guardados",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CinefinColors.TextMuted
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    savedProfiles.forEach { prof ->
                                        MobileChip(prof.username, false) {
                                            repository.switchProfile(prof)
                                            onAuthenticated()
                                        }
                                    }
                                }
                            }
                            error?.let { Text(it, color = CinefinColors.Danger, fontSize = 13.sp) }
                            if (loading) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CinefinFilmReelLoader(size = 32.dp) }
                            } else {
                                CinefinButton(
                                    text = if (s.isEnglish) "Continue" else "Continuar",
                                    onClick = ::connectServer,
                                    primary = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        "qc" -> {
                            EyebrowText("QUICK CONNECT")
                            Text(
                                if (s.isEnglish) "Authorize this code in Jellyfin" else "Autoriza este código en Jellyfin",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = CinefinColors.Background,
                                border = BorderStroke(1.5.dp, CinefinColors.Accent)
                            ) {
                                Text(
                                    text = qcResult?.code ?: "------",
                                    modifier = Modifier.padding(vertical = 20.dp),
                                    textAlign = TextAlign.Center,
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 8.sp,
                                    color = CinefinColors.Accent
                                )
                            }
                            Text(
                                if (s.isEnglish) "Settings → Quick Connect → Authorize" else "Ajustes → Quick Connect → Autorizar",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                            CinefinButton(
                                text = if (s.isEnglish) "Use username and password" else "Usar usuario y contraseña",
                                onClick = { step = "creds" },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        else -> {
                            EyebrowText(serverName)
                            Text(if (s.isEnglish) "Sign in" else "Iniciar sesión", style = MaterialTheme.typography.titleLarge)
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text(if (s.isEnglish) "Username" else "Usuario") },
                                colors = fieldColors,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text(if (s.isEnglish) "Password" else "Contraseña") },
                                visualTransformation = PasswordVisualTransformation(),
                                colors = fieldColors,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { doLogin() })
                            )
                            error?.let { Text(it, color = CinefinColors.Danger, fontSize = 13.sp) }
                            if (loading) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CinefinFilmReelLoader(size = 32.dp) }
                            } else {
                                CinefinButton(
                                    text = if (s.isEnglish) "Sign in" else "Entrar",
                                    onClick = ::doLogin,
                                    primary = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (quickConnectEnabled) {
                                    CinefinButton(
                                        text = if (s.isEnglish) "Sign in with Quick Connect" else "Acceder con Quick Connect",
                                        onClick = {
                                            loading = true
                                            error = null
                                            scope.launch {
                                                repository.initiateQuickConnect(serverUrl)
                                                    .onSuccess { qcResult = it; step = "qc" }
                                                    .onFailure { error = it.message }
                                                loading = false
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                CinefinButton(
                                    text = if (s.isEnglish) "Change server" else "Cambiar servidor",
                                    onClick = { step = "server"; error = null },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
