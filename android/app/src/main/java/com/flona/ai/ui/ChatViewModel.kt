package com.flona.ai.ui

import android.app.Application
import android.content.ActivityNotFoundException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.flona.ai.automation.Command
import com.flona.ai.automation.Confirmations
import com.flona.ai.automation.EmergencyStop
import com.flona.ai.automation.FlonaAccessibilityService
import com.flona.ai.automation.IntentRouter
import com.flona.ai.automation.ScreenAction
import com.flona.ai.data.ChatTurn
import com.flona.ai.data.FlonaApi
import com.flona.ai.data.SecureKeyStore
import com.flona.ai.data.SettingsStore
import com.flona.ai.voice.VoiceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ChatMessage(
    val role: String,               // "user" or "model"
    val text: String,
    val imageBase64: String? = null,
    val mime: String? = null,
    val isError: Boolean = false,
    val id: Long = System.nanoTime()
)

/** Holds chat state, routes voice/text input to device actions or Gemini, and persists history. */
class ChatViewModel(app: Application) : AndroidViewModel(app) {
    private val api = FlonaApi(SecureKeyStore(app))
    private val settingsStore = SettingsStore(app)
    private val historyFile = File(app.filesDir, "chat_history.json")

    private val _messages = MutableStateFlow(loadHistory())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _typing = MutableStateFlow(false)
    val typing: StateFlow<Boolean> = _typing.asStateFlow()

    fun submit(text: String, imageBase64: String? = null, mime: String? = null, speak: Boolean = false) {
        val clean = text.trim()
        if (clean.isEmpty() && imageBase64 == null) return

        if (EmergencyStop.active.value) {
            append(ChatMessage("model", "Emergency stop active hai 🛑. Resume karke phir bolo.", isError = true))
            return
        }

        append(ChatMessage("user", clean, imageBase64, mime))

        when (val cmd = IntentRouter.route(getApplication(), clean)) {
            is Command.None -> askGemini(speak)
            is Command.Open -> {
                append(ChatMessage("model", "Theek hai, ${cmd.label} khol rahi hoon 💜"))
                try {
                    getApplication<Application>().startActivity(cmd.intent)
                } catch (e: ActivityNotFoundException) {
                    append(ChatMessage("model", "Ye app is phone par nahi mila 😔", isError = true))
                }
            }
            is Command.Confirm -> {
                append(ChatMessage("model", "${cmd.summary}\nConfirm karoge? ✅"))
                Confirmations.request(cmd)
            }
            is Command.Screen -> append(ChatMessage("model", runScreen(cmd.action)))
        }
    }

    fun clearHistory() {
        _messages.value = emptyList()
        persist()
    }

    private fun askGemini(speak: Boolean) {
        viewModelScope.launch {
            val s = settingsStore.settings.first()
            _typing.value = true
            val history = _messages.value
                .filter { !it.isError }
                .takeLast(24)
                .map { ChatTurn(it.role, it.text, it.imageBase64, it.mime) }

            api.chat(history, s.model, s.language)
                .onSuccess { reply ->
                    append(ChatMessage("model", reply))
                    if (speak && s.speakReplies) VoiceManager.speak(reply, s.speechRate)
                }
                .onFailure { e ->
                    append(ChatMessage("model", "Maaf karna, abhi connect nahi ho paa rahi 😔 ${e.message ?: "Network issue"}", isError = true))
                }
            _typing.value = false
        }
    }

    private fun runScreen(action: ScreenAction): String {
        val svc = FlonaAccessibilityService.instance
            ?: return "Screen control ke liye Settings > Accessibility mein FLONA AI on karo 🙏"
        return if (svc.perform(action)) "Done ✅" else "Ye action abhi nahi ho paya."
    }

    private fun append(msg: ChatMessage) {
        _messages.update { it + msg }
        persist()
    }

    /** Images are not persisted, to keep storage small. */
    private fun persist() {
        val snapshot = _messages.value.filter { !it.isError }
        viewModelScope.launch(Dispatchers.IO) {
            val arr = JSONArray()
            snapshot.forEach {
                arr.put(JSONObject().put("role", it.role).put("text", it.text).put("id", it.id))
            }
            historyFile.writeText(arr.toString())
        }
    }

    private fun loadHistory(): List<ChatMessage> = runCatching {
        if (!historyFile.exists()) return@runCatching emptyList<ChatMessage>()
        val arr = JSONArray(historyFile.readText())
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ChatMessage(o.getString("role"), o.getString("text"), id = o.optLong("id", System.nanoTime()))
        }
    }.getOrDefault(emptyList())
}
