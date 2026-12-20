package com.flona.ai.ui
import androidx.compose.ui.Alignment

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.flona.ai.automation.EmergencyStop
import com.flona.ai.data.AppSettings
import com.flona.ai.data.FlonaApi
import com.flona.ai.data.SecureKeyStore
import com.flona.ai.data.SettingsStore
import com.flona.ai.voice.VoiceManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(chat: ChatViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val keys = remember { SecureKeyStore(ctx) }
    val store = remember { SettingsStore(ctx) }
    val api = remember { FlonaApi(keys) }
    val s by store.settings.collectAsState(AppSettings())
    val emergency by EmergencyStop.active.collectAsState()

    var apiKey by remember { mutableStateOf(keys.get(SecureKeyStore.GEMINI).orEmpty()) }
    var picoKey by remember { mutableStateOf(keys.get(SecureKeyStore.PICOVOICE).orEmpty()) }
    var status by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    val voices = remember { VoiceManager.voiceNames().take(8) }
    val models = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash")
    val languages = listOf("hinglish" to "Hinglish", "hi" to "हिन्दी", "en" to "English")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Section("Gemini AI") {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Gemini API key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        keys.set(SecureKeyStore.GEMINI, apiKey)
                        status = "Key securely saved 🔐"
                    }) { Text("Save key") }
                    OutlinedButton(
                        enabled = !testing,
                        onClick = {
                            keys.set(SecureKeyStore.GEMINI, apiKey)
                            testing = true
                            scope.launch {
                                status = api.testConnection().fold(
                                    onSuccess = { it },
                                    onFailure = { "Failed: ${it.message}" }
                                )
                                testing = false
                            }
                        }
                    ) { Text(if (testing) "Testing…" else "Test connection") }
                }
                Text("Model", style = MaterialTheme.typography.labelLarge)
                models.forEach { m ->
                    FilterChip(
                        selected = s.model == m,
                        onClick = { scope.launch { store.put(SettingsStore.MODEL, m) } },
                        label = { Text(m) }
                    )
                }
                if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
            }

            Section("Language & voice") {
                Text("Language", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    languages.forEach { (code, label) ->
                        FilterChip(
                            selected = s.language == code,
                            onClick = { scope.launch { store.put(SettingsStore.LANGUAGE, code) } },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Voice speed: ${"%.2f".format(s.speechRate)}x")
                Slider(
                    value = s.speechRate,
                    onValueChange = { v -> scope.launch { store.put(SettingsStore.SPEECH_RATE, v) } },
                    valueRange = 0.6f..1.5f
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Speak replies aloud", Modifier.weight(1f))
                    Switch(checked = s.speakReplies, onCheckedChange = { v -> scope.launch { store.put(SettingsStore.SPEAK_REPLIES, v) } })
                }
                Text("Voice (pick the one you like)", style = MaterialTheme.typography.labelLarge)
                if (voices.isEmpty()) Text("Install a Google TTS voice pack to see more voices.", style = MaterialTheme.typography.bodySmall)
                voices.forEach { name ->
                    FilterChip(
                        selected = s.voiceName == name,
                        onClick = {
                            VoiceManager.setVoice(name)
                            scope.launch { store.put(SettingsStore.VOICE_NAME, name) }
                        },
                        label = { Text(name.takeLast(22)) }
                    )
                }
            }

            Section("Wake word: \"Hey Flona\"") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable wake word", Modifier.weight(1f))
                    Switch(checked = s.wakeWord, onCheckedChange = { v -> scope.launch { store.put(SettingsStore.WAKE_WORD, v) } })
                }
                OutlinedTextField(
                    value = picoKey,
                    onValueChange = { picoKey = it },
                    label = { Text("Picovoice AccessKey") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = {
                    keys.set(SecureKeyStore.PICOVOICE, picoKey)
                    status = "Picovoice key saved 🔐"
                }) { Text("Save Picovoice key") }
            }

            Section("Theme") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = s.theme == "neon", onClick = { scope.launch { store.put(SettingsStore.THEME, "neon") } }, label = { Text("Neon dark") })
                    FilterChip(selected = s.theme == "light", onClick = { scope.launch { store.put(SettingsStore.THEME, "light") } }, label = { Text("Soft light") })
                }
            }

            Section("Permissions") {
                OutlinedButton(onClick = { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }) {
                    Text("Enable screen control (Accessibility)")
                }
                OutlinedButton(onClick = {
                    ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }) { Text("Notification settings") }
                OutlinedButton(onClick = {
                    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .setData(android.net.Uri.fromParts("package", ctx.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }) { Text("All app permissions") }
            }

            Section("Privacy & data") {
                OutlinedButton(onClick = { chat.clearHistory(); status = "Chat history cleared 🧹" }) { Text("Clear chat history") }
                OutlinedButton(onClick = {
                    keys.set(SecureKeyStore.GEMINI, null)
                    keys.set(SecureKeyStore.PICOVOICE, null)
                    apiKey = ""; picoKey = ""
                    status = "API keys removed 🔐"
                }) { Text("Remove saved API keys") }
                Button(
                    onClick = { if (emergency) EmergencyStop.reset() else EmergencyStop.trigger(ctx) },
                    colors = ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFFFF5C7A))
                ) { Text(if (emergency) "Resume FLONA" else "Emergency stop 🛑") }
            }

            Section("About FLONA AI") {
                Text("FLONA AI v1.0.0 · Your friendly voice companion.")
                Text("Powered by Google Gemini. Sensitive actions always need your confirmation.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
