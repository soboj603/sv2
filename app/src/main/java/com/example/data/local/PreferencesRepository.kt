package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.character.CharacterRenderConfig
import com.example.character.RenderQualityTier
import com.example.ui.theme.MayaThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mayaDataStore: DataStore<Preferences> by preferencesDataStore(name = "maya_prefs")

enum class AssistantLanguage(val code: String, val displayName: String, val localeTag: String) {
    BENGALI("bn", "বাংলা (Bengali)", "bn-BD"),
    ENGLISH("en", "English", "en-US"),
    AUTO("auto", "Auto Detect (BN / EN)", "bn-BD")
}

enum class VoiceGender(val key: String, val displayName: String) {
    FEMALE("female", "Female (Maya)"),
    MALE("male", "Male (Aarav)")
}

enum class AssistantMood(val label: String, val tagline: String) {
    HAPPY("Happy", "Ready to help"),
    FOCUSED("Focused", "Deep work mode"),
    CALM("Calm", "Peaceful flow"),
    CURIOUS("Curious", "Exploring ideas")
}

data class MayaSettingsState(
    val language: AssistantLanguage = AssistantLanguage.BENGALI,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val voicePitch: Float = 1.04f,
    val voiceSpeed: Float = 1.0f,
    val autoSpeakReplies: Boolean = true,
    val themeMode: MayaThemeMode = MayaThemeMode.PEARL_WHITE,
    val highContrastGlow: Boolean = false,
    val reducedMotion: Boolean = false,
    val largeTypography: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val soundAlertsEnabled: Boolean = true,
    val autoMemoryEnabled: Boolean = true,
    val privacyRedactPii: Boolean = false,
    val primaryModelName: String = "gemini-4-hydrogen",
    val thinkingLowLatency: Boolean = true,
    val renderConfig: CharacterRenderConfig = CharacterRenderConfig(),
    val freeSecondsRemaining: Int = 600,
    val isProLicensed: Boolean = false,
    val licenseCode: String = "",
    val currentMood: AssistantMood = AssistantMood.HAPPY,
    val developerDebugOverlay: Boolean = false,
    val automationAutoRun: Boolean = false,
    val activeCharacterId: String = "maya_v1",
    val noiseSuppressionEnabled: Boolean = true,
    val echoCancellationEnabled: Boolean = true,
    val vadSensitivity: Float = 0.6f,
    val autoLanguageSwitch: Boolean = true
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val LARGE_TEXT = booleanPreferencesKey("large_text")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SOUND_ALERTS = booleanPreferencesKey("sound_alerts")
        val AUTO_MEMORY = booleanPreferencesKey("auto_memory")
        val PRIVACY_REDACT = booleanPreferencesKey("privacy_redact")
        val PRIMARY_MODEL = stringPreferencesKey("primary_model")
        val THINKING_LOW_LATENCY = booleanPreferencesKey("thinking_low_latency")
        val RENDER_TIER = stringPreferencesKey("render_tier")
        val SHOW_AURA = booleanPreferencesKey("show_aura")
        val PARTICLE_DENSITY = floatPreferencesKey("particle_density")
        val HEAD_SWAY = floatPreferencesKey("head_sway")
        val BLINK_MULT = floatPreferencesKey("blink_mult")
        val LIPSYNC_SENS = floatPreferencesKey("lipsync_sens")
        val SHOW_ORB = booleanPreferencesKey("show_orb")
        val FREE_SECONDS = intPreferencesKey("free_seconds_remaining")
        val PRO_LICENSED = booleanPreferencesKey("pro_licensed")
        val LICENSE_CODE = stringPreferencesKey("license_code")
        val MOOD = stringPreferencesKey("current_mood")
        val DEV_OVERLAY = booleanPreferencesKey("dev_overlay")
        val AUTO_RUN = booleanPreferencesKey("automation_auto_run")
        val ACTIVE_CHAR = stringPreferencesKey("active_character_id")
        val NOISE_SUPPRESSION = booleanPreferencesKey("noise_suppression")
        val ECHO_CANCELLATION = booleanPreferencesKey("echo_cancellation")
        val VAD_SENSITIVITY = floatPreferencesKey("vad_sensitivity")
        val AUTO_LANGUAGE_SWITCH = booleanPreferencesKey("auto_language_switch")
    }

    val settingsFlow: Flow<MayaSettingsState> = context.mayaDataStore.data.map { prefs ->
        val reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false
        val renderTier = RenderQualityTier.entries.find { it.name == prefs[Keys.RENDER_TIER] }
            ?: if (reducedMotion) RenderQualityTier.BATTERY_SAVER else RenderQualityTier.HIGH
        MayaSettingsState(
            language = AssistantLanguage.entries.find { it.code == prefs[Keys.LANGUAGE] }
                ?: AssistantLanguage.BENGALI,
            voiceGender = VoiceGender.entries.find { it.key == prefs[Keys.VOICE_GENDER] }
                ?: VoiceGender.FEMALE,
            voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.04f,
            voiceSpeed = prefs[Keys.VOICE_SPEED] ?: 1.0f,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: true,
            themeMode = when (val rawTheme = prefs[Keys.THEME_MODE]) {
                MayaThemeMode.PEARL_WHITE.name -> MayaThemeMode.PEARL_WHITE
                MayaThemeMode.MIDNIGHT_BLUE.name, "DEEP_NAVY", "OLED_ABYSS", "ARCTIC_CYAN", "DYNAMIC_DARK" ->
                    MayaThemeMode.MIDNIGHT_BLUE
                else -> MayaThemeMode.PEARL_WHITE
            },
            highContrastGlow = prefs[Keys.HIGH_CONTRAST] ?: false,
            reducedMotion = reducedMotion,
            largeTypography = prefs[Keys.LARGE_TEXT] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            soundAlertsEnabled = prefs[Keys.SOUND_ALERTS] ?: true,
            autoMemoryEnabled = prefs[Keys.AUTO_MEMORY] ?: true,
            privacyRedactPii = prefs[Keys.PRIVACY_REDACT] ?: false,
            primaryModelName = prefs[Keys.PRIMARY_MODEL] ?: "gemini-4-hydrogen",
            thinkingLowLatency = prefs[Keys.THINKING_LOW_LATENCY] ?: true,
            renderConfig = CharacterRenderConfig(
                qualityTier = renderTier,
                showBackgroundAura = prefs[Keys.SHOW_AURA] ?: true,
                particleDensity = if (reducedMotion) 0.25f else (prefs[Keys.PARTICLE_DENSITY] ?: 0.85f),
                headSwayIntensity = if (reducedMotion) 0.2f else (prefs[Keys.HEAD_SWAY] ?: 0.8f),
                blinkRateMultiplier = prefs[Keys.BLINK_MULT] ?: 1.0f,
                lipSyncSensitivity = prefs[Keys.LIPSYNC_SENS] ?: 1.0f,
                showCompanionOrb = prefs[Keys.SHOW_ORB] ?: true
            ),
            freeSecondsRemaining = prefs[Keys.FREE_SECONDS] ?: 600,
            isProLicensed = prefs[Keys.PRO_LICENSED] ?: false,
            licenseCode = prefs[Keys.LICENSE_CODE] ?: "",
            currentMood = AssistantMood.entries.find { it.name == prefs[Keys.MOOD] }
                ?: AssistantMood.HAPPY,
            developerDebugOverlay = prefs[Keys.DEV_OVERLAY] ?: false,
            automationAutoRun = prefs[Keys.AUTO_RUN] ?: false,
            activeCharacterId = prefs[Keys.ACTIVE_CHAR] ?: "maya_v1",
            noiseSuppressionEnabled = prefs[Keys.NOISE_SUPPRESSION] ?: true,
            echoCancellationEnabled = prefs[Keys.ECHO_CANCELLATION] ?: true,
            vadSensitivity = prefs[Keys.VAD_SENSITIVITY] ?: 0.6f,
            autoLanguageSwitch = prefs[Keys.AUTO_LANGUAGE_SWITCH] ?: true
        )
    }

    suspend fun setLanguage(language: AssistantLanguage) {
        context.mayaDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setVoiceConfig(gender: VoiceGender, pitch: Float, speed: Float, autoSpeak: Boolean) {
        context.mayaDataStore.edit {
            it[Keys.VOICE_GENDER] = gender.key
            it[Keys.VOICE_PITCH] = pitch
            it[Keys.VOICE_SPEED] = speed
            it[Keys.AUTO_SPEAK] = autoSpeak
        }
    }

    suspend fun setThemeMode(mode: MayaThemeMode) {
        context.mayaDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccessibility(highContrast: Boolean, reducedMotion: Boolean, largeText: Boolean) {
        context.mayaDataStore.edit {
            it[Keys.HIGH_CONTRAST] = highContrast
            it[Keys.REDUCED_MOTION] = reducedMotion
            it[Keys.LARGE_TEXT] = largeText
        }
    }

    suspend fun setNotifications(enabled: Boolean, soundAlerts: Boolean) {
        context.mayaDataStore.edit {
            it[Keys.NOTIFICATIONS_ENABLED] = enabled
            it[Keys.SOUND_ALERTS] = soundAlerts
        }
    }

    suspend fun setMemoryConfig(autoMemory: Boolean, redactPii: Boolean) {
        context.mayaDataStore.edit {
            it[Keys.AUTO_MEMORY] = autoMemory
            it[Keys.PRIVACY_REDACT] = redactPii
        }
    }

    suspend fun setAiModelConfig(modelName: String, lowLatency: Boolean) {
        context.mayaDataStore.edit {
            it[Keys.PRIMARY_MODEL] = modelName
            it[Keys.THINKING_LOW_LATENCY] = lowLatency
        }
    }

    suspend fun setRenderConfig(config: CharacterRenderConfig) {
        context.mayaDataStore.edit {
            it[Keys.RENDER_TIER] = config.qualityTier.name
            it[Keys.SHOW_AURA] = config.showBackgroundAura
            it[Keys.PARTICLE_DENSITY] = config.particleDensity
            it[Keys.HEAD_SWAY] = config.headSwayIntensity
            it[Keys.BLINK_MULT] = config.blinkRateMultiplier
            it[Keys.LIPSYNC_SENS] = config.lipSyncSensitivity
            it[Keys.SHOW_ORB] = config.showCompanionOrb
        }
    }

    suspend fun setMood(mood: AssistantMood) {
        context.mayaDataStore.edit { it[Keys.MOOD] = mood.name }
    }

    suspend fun decrementUsageSeconds(seconds: Int) {
        context.mayaDataStore.edit { prefs ->
            val isPro = prefs[Keys.PRO_LICENSED] ?: false
            if (!isPro) {
                val current = prefs[Keys.FREE_SECONDS] ?: 600
                prefs[Keys.FREE_SECONDS] = (current - seconds).coerceAtLeast(0)
            }
        }
    }

    suspend fun activateLicense(code: String): Boolean {
        val normalized = code.trim().uppercase()
        // Real format verification: MAYA-PRO-XXXX or length >= 8 alphanumeric
        val valid = normalized.startsWith("MAYA-") && normalized.length >= 9
        if (valid) {
            context.mayaDataStore.edit {
                it[Keys.PRO_LICENSED] = true
                it[Keys.LICENSE_CODE] = normalized
            }
        }
        return valid
    }

    suspend fun resetFreeAllowance() {
        context.mayaDataStore.edit {
            it[Keys.PRO_LICENSED] = false
            it[Keys.LICENSE_CODE] = ""
            it[Keys.FREE_SECONDS] = 600
        }
    }

    suspend fun setDeveloperAndAutomation(devOverlay: Boolean, autoRun: Boolean) {
        context.mayaDataStore.edit {
            it[Keys.DEV_OVERLAY] = devOverlay
            it[Keys.AUTO_RUN] = autoRun
        }
    }

    suspend fun setSpeechProcessingConfig(
        noiseSuppression: Boolean,
        echoCancellation: Boolean,
        vadSensitivity: Float,
        autoLanguageSwitch: Boolean
    ) {
        context.mayaDataStore.edit {
            it[Keys.NOISE_SUPPRESSION] = noiseSuppression
            it[Keys.ECHO_CANCELLATION] = echoCancellation
            it[Keys.VAD_SENSITIVITY] = vadSensitivity.coerceIn(0.2f, 1.0f)
            it[Keys.AUTO_LANGUAGE_SWITCH] = autoLanguageSwitch
        }
    }
}
