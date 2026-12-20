package com.flona.ai.ui

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Battery5Bar
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flona.ai.automation.EmergencyStop
import com.flona.ai.data.AppSettings
import com.flona.ai.data.SettingsStore
import com.flona.ai.ui.theme.NeonBlue
import com.flona.ai.ui.theme.NeonPurple
import com.flona.ai.ui.theme.glass
import com.flona.ai.voice.SpeechInput
import com.flona.ai.voice.VoiceManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    chat: ChatViewModel,
    wakeTrigger: Int,
    onChat: () -> Unit,
    onSettings: () -> Unit
) {
    val ctx = LocalContext.current
    val speaking by VoiceManager.speaking.collectAsState()
    val emergency by EmergencyStop.active.collectAsState()
    val settings by remember { SettingsStore(ctx).settings }.collectAsState(AppSettings())
    val speech = remember { SpeechInput(ctx) }
    var listening by remember { mutableStateOf(false) }
    var partial by remember { mutableStateOf("") }

    fun startListening() {
        if (EmergencyStop.active.value) return
        listening = true
        partial = ""
        speech.listen(
            lang = if (settings.language == "hi") "hi-IN" else "en-IN",
            onPartial = { partial = it },
            onResult = { text ->
                listening = false
                partial = ""
                chat.submit(text, speak = true)
            },
            onFail = { msg ->
                listening = false
                partial = msg
            }
        )
    }

    LaunchedEffect(wakeTrigger) { if (wakeTrigger > 0) startListening() }
    LaunchedEffect(emergency) { if (emergency) { speech.stop(); listening = false } }
    DisposableEffect(Unit) { onDispose { speech.stop() } }

    val battery = remember {
        ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let { i ->
            val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level >= 0 && scale > 0) level * 100 / scale else -1
        } ?: -1
    }
    val pulse = ListeningPulse()
    val date = remember { SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date()) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header: logo + date + battery
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "FLONA AI",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        brush = Brush.horizontalGradient(listOf(NeonPurple, NeonBlue))
                    )
                )
                Text(date, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Battery5Bar, contentDescription = null, tint = NeonBlue)
                Text(if (battery >= 0) " $battery%" else " --", color = Color.White)
            }
        }

        // Avatar: tap to talk
        Box(Modifier.size(280.dp).clickable { if (listening) speech.stop() else startListening() }, contentAlignment = Alignment.Center) {
            FlonaAvatar(speaking = speaking, listening = listening)
        }

        Text(
            text = when {
                emergency -> "Stopped 🛑 Resume karke phir bolo"
                listening && partial.isNotBlank() -> partial
                listening -> "Sun rahi hoon… 🎧"
                partial.isNotBlank() -> partial
                else -> "Hi! Main FLONA hoon 💜 Mujhse kuch bhi bolo."
            },
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().alpha(if (listening) 0.6f + 0.4f * pulse else 1f)
        )

        // Voice + chat controls
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledIconButton(
                onClick = { if (listening) speech.stop() else startListening() },
                modifier = Modifier.size(72.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = NeonPurple)
            ) { Icon(Icons.Default.Mic, contentDescription = "Voice", tint = Color.Black) }

            FilledTonalIconButton(onClick = onChat, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Default.Chat, contentDescription = "Chat")
            }

            OutlinedButton(
                onClick = { if (emergency) EmergencyStop.reset() else EmergencyStop.trigger(ctx) },
                shape = CircleShape,
                modifier = Modifier.size(56.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Default.Stop, contentDescription = if (emergency) "Resume" else "Emergency stop", tint = Color(0xFFFF5C7A))
            }
        }

        // Quick shortcuts
        Section("Quick shortcuts") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("YouTube" to "open youtube", "WhatsApp" to "open whatsapp", "Camera" to "open camera", "Browser" to "open browser")
                    .forEach { (label, cmd) ->
                        AssistChip(onClick = { chat.submit(cmd, speak = true) }, label = { Text(label) })
                    }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onSettings) {
                Icon(Icons.Default.Settings, contentDescription = null)
                Text("  Settings")
            }
            Text("Powered by Gemini", color = Color.White.copy(alpha = 0.5f), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ListeningPulse(): Float {
    val t = rememberInfiniteTransition(label = "listen")
    val v by t.animateFloat(0f, 1f, infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse), label = "pulse")
    return v
}
