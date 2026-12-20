package com.flona.ai.data

import com.flona.ai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ChatTurn(
    val role: String,
    val text: String,
    val imageBase64: String? = null,
    val mime: String? = null
)

/** Talks to FLONA's own backend, which forwards requests to Gemini. The app never calls Gemini directly. */
class FlonaApi(private val keys: SecureKeyStore) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun chat(turns: List<ChatTurn>, model: String, language: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val msgs = JSONArray()
                turns.forEach { t ->
                    msgs.put(JSONObject().apply {
                        put("role", t.role)
                        put("text", t.text)
                        t.imageBase64?.let {
                            put("imageBase64", it)
                            put("mime", t.mime ?: "image/jpeg")
                        }
                    })
                }
                val body = JSONObject()
                    .put("model", model)
                    .put("language", language)
                    .put("messages", msgs)
                post("v1/chat", body).getString("text")
            }
        }

    suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        runCatching { post("v1/test", JSONObject()).optString("message", "Connected") }
    }

    private fun post(path: String, body: JSONObject): JSONObject {
        val request = Request.Builder()
            .url(BuildConfig.BACKEND_URL + path)
            .header("x-user-gemini-key", keys.get(SecureKeyStore.GEMINI).orEmpty())
            .post(body.toString().toRequestBody(jsonType))
            .build()
        client.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            val parsed = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
            if (!resp.isSuccessful) {
                throw IllegalStateException(parsed.optString("error", "Server error ${resp.code}"))
            }
            return parsed
        }
    }
}
