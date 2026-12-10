package com.example.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class ApiServiceProvider(
    val key: String,
    val displayName: String,
    val category: String,
    val description: String,
    val isBuiltInDefault: Boolean = false
) {
    GEMINI_AI_LOGIC(
        key = "gemini_ai_logic",
        displayName = "Firebase AI Logic (Gemini)",
        category = "AI Text & Vision",
        description = "Active via Firebase App Check (no manual API key needed).",
        isBuiltInDefault = true
    ),
    CUSTOM_AI_ENDPOINT(
        key = "custom_ai_key",
        displayName = "Custom LLM Override Key",
        category = "AI Text Models",
        description = "Optional custom model provider credential stored in Android Keystore."
    ),
    SPEECH_RECOGNITION(
        key = "stt_service_key",
        displayName = "Cloud Speech-to-Text Key",
        category = "Speech Recognition",
        description = "Optional cloud STT key (Android on-device SpeechRecognizer active by default)."
    ),
    TEXT_TO_SPEECH(
        key = "tts_service_key",
        displayName = "Neural Voice / TTS Key",
        category = "Text-to-Speech",
        description = "Optional neural TTS key (Android Bengali & English TTS active by default)."
    ),
    IMAGE_UNDERSTANDING(
        key = "vision_service_key",
        displayName = "Custom Vision Endpoint Key",
        category = "Image Understanding",
        description = "Optional external OCR/Vision key (Gemini Multimodal Vision active by default)."
    ),
    WEATHER_OPENWEATHER(
        key = "weather_owm_key",
        displayName = "OpenWeatherMap API Key",
        category = "Weather",
        description = "Optional key for OpenWeatherMap (Open-Meteo live weather works keyless)."
    ),
    AUTOMATION_WEBHOOK(
        key = "automation_webhook_token",
        displayName = "PC / Automation Bearer Token",
        category = "Other Services",
        description = "Optional bearer token for PC ↔ Phone and automation webhooks."
    )
}

/**
 * Encrypts and persists owner-configured API secrets using an AES-256-GCM key
 * backed by the hardware/system AndroidKeyStore. Secret values are never logged.
 */
class SecureCredentialStore(context: Context) {

    companion object {
        private const val TAG = "SecureCredentialStore"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "maya_api_secrets_aes_key_v1"
        private const val PREFS_NAME = "maya_encrypted_api_creds"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val IV_SEPARATOR = ":"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_PROVIDER
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun saveCredential(provider: ApiServiceProvider, secretValue: String): Boolean {
        return try {
            val trimmed = secretValue.trim()
            if (trimmed.isEmpty()) {
                prefs.edit().remove(provider.key).apply()
                return true
            }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val encrypted = Base64.encodeToString(
                cipher.doFinal(trimmed.toByteArray(StandardCharsets.UTF_8)),
                Base64.NO_WRAP
            )
            prefs.edit().putString(provider.key, "$iv$IV_SEPARATOR$encrypted").apply()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encrypt credential for ${provider.key}", e)
            false
        }
    }

    fun getCredential(provider: ApiServiceProvider): String? {
        return try {
            val stored = prefs.getString(provider.key, null) ?: return null
            val parts = stored.split(IV_SEPARATOR, limit = 2)
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decrypt credential for ${provider.key}", e)
            null
        }
    }

    fun hasCredential(provider: ApiServiceProvider): Boolean {
        return !prefs.getString(provider.key, null).isNullOrBlank()
    }

    fun getMaskedCredential(provider: ApiServiceProvider): String {
        val raw = getCredential(provider) ?: return ""
        if (raw.length <= 6) return "••••••"
        return "${raw.take(3)}••••••••${raw.takeLast(3)}"
    }

    fun clearCredential(provider: ApiServiceProvider) {
        prefs.edit().remove(provider.key).apply()
    }
}
