package com.flona.ai.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Stores secrets (Gemini key, Picovoice key) encrypted with an Android Keystore-backed key. */
class SecureKeyStore(context: Context) {
    companion object {
        const val GEMINI = "gemini_key"
        const val PICOVOICE = "picovoice_key"
    }

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "flona_secure_prefs",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun get(name: String): String? = prefs.getString(name, null)

    fun set(name: String, value: String?) {
        prefs.edit().apply {
            if (value.isNullOrBlank()) remove(name) else putString(name, value.trim())
        }.apply()
    }
}
