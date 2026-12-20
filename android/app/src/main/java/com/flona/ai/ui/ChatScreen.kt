package com.flona.ai.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.flona.ai.ui.theme.NeonBlue
import com.flona.ai.ui.theme.NeonPurple
import com.flona.ai.voice.SpeechInput
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(chat: ChatViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val messages by chat.messages.collectAsState()
    val typing by chat.typing.collectAsState()
    var input by remember { mutableStateOf("") }
    var image by remember { mutableStateOf<Pair<String, String>?>(null) }
    var listening by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val speech = remember { SpeechInput(ctx) }
    DisposableEffect(Unit) { onDispose { speech.stop() } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        image = uri?.let { encodeImage(ctx, it) }
    }

    LaunchedEffect(messages.size, typing) {
        val last = (messages.size + if (typing) 1 else 0) - 1
        if (last >= 0) listState.animateScrollToItem(last)
    }

    fun send() {
        if (input.isBlank() && image == null) return
        chat.submit(input, image?.first, image?.second)
        input = ""
        image = null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FLONA Chat", color = NeonBlue) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { chat.clearHistory() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear chat")
                    }
                }
            )
        },
        bottomBar = {
            Column(Modifier.padding(12.dp)) {
                image?.let {
                    AssistChip(onClick = { image = null }, label = { Text("📷 Image attached (tap to remove)") })
                    Spacer(Modifier.height(6.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Icon(Icons.Default.AttachFile, contentDescription = "Attach image") }

                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("Hinglish, Hindi ya English me likho…") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4
                    )

                    IconButton(onClick = {
                        if (listening) { speech.stop(); listening = false; return@IconButton }
                        listening = true
                        speech.listen(
                            lang = "en-IN",
                            onPartial = { input = it },
                            onResult = { text -> listening = false; input = ""; chat.submit(text, speak = true) },
                            onFail = { listening = false }
                        )
                    }) {
                        Icon(Icons.Default.Mic, contentDescription = "Speak", tint = if (listening) NeonPurple else Color.Unspecified)
                    }

                    FilledIconButton(onClick = { send() }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                    }
                }
            }
        }
    ) { pad ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { Bubble(it) }
            if (typing) item { TypingDots() }
        }
    }
}

@Composable
private fun Bubble(m: ChatMessage) {
    val mine = m.role == "user"
    val bg = when {
        mine -> Brush.linearGradient(listOf(NeonPurple, NeonBlue))
        m.isError -> Brush.linearGradient(listOf(Color(0x55FF5C7A), Color(0x55FF5C7A)))
        else -> Brush.linearGradient(listOf(Color(0x33FFFFFF), Color(0x33FFFFFF)))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Box(
            Modifier
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(bg)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column {
                if (m.imageBase64 != null) Text("📷 Image", color = Color.White.copy(alpha = 0.9f))
                if (m.text.isNotBlank()) Text(m.text, color = Color.White)
            }
        }
    }
}

@Composable
private fun TypingDots() {
    val t = rememberInfiniteTransition(label = "typing")
    Row(Modifier.padding(start = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { i ->
            val a by t.animateFloat(
                0.2f, 1f,
                infiniteRepeatable(tween(600, delayMillis = i * 150), RepeatMode.Reverse), label = "dot$i"
            )
            Box(Modifier.size(8.dp).alpha(a).clip(CircleShape).background(NeonBlue))
        }
    }
}

/** Downscales a picked image and returns (base64 JPEG, mime). Keeps payloads small for the backend. */
private fun encodeImage(ctx: Context, uri: Uri): Pair<String, String>? {
    val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
    val scale = minOf(1f, 1024f / maxOf(bmp.width, bmp.height).toFloat())
    val scaled = Bitmap.createScaledBitmap(
        bmp, (bmp.width * scale).toInt().coerceAtLeast(1), (bmp.height * scale).toInt().coerceAtLeast(1), true
    )
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP) to "image/jpeg"
}
