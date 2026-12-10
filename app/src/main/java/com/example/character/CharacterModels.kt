package com.example.character

enum class CharacterAnimationState(val label: String) {
    IDLE("Idle"),
    LISTENING("Listening"),
    THINKING("Thinking"),
    SPEAKING("Speaking"),
    HAPPY("Happy")
}

enum class RenderQualityTier(val label: String, val targetFps: Int) {
    HIGH("High (60 FPS)", 60),
    BALANCED("Balanced (45 FPS)", 45),
    BATTERY_SAVER("Battery Saver (30 FPS)", 30)
}

data class CharacterRenderConfig(
    val qualityTier: RenderQualityTier = RenderQualityTier.HIGH,
    val showBackgroundAura: Boolean = true,
    val particleDensity: Float = 0.85f,
    val headSwayIntensity: Float = 0.8f,
    val blinkRateMultiplier: Float = 1.0f,
    val lipSyncSensitivity: Float = 1.0f,
    val showCompanionOrb: Boolean = true
)

/**
 * Modular descriptor for any 3D AI character plugged into Maya's Character Engine.
 * Release v1.0 ships with one fully implemented character ("maya_v1").
 */
data class CharacterDescriptor(
    val id: String,
    val name: String,
    val subtitle: String,
    val gender: String,
    val version: String,
    val voicePreset: String,
    val animationRigVersion: String,
    val isBuiltIn: Boolean,
    val isEnabled: Boolean,
    val isDefault: Boolean,
    val supportedExpressions: List<CharacterAnimationState>
)

/**
 * Modular registry holding installed character engines.
 * Future updates can register additional 3D character renderers without changing UI screens.
 */
object CharacterRegistry {
    const val MAYA_CHARACTER_ID = "maya_v1"

    val defaultCharacter = CharacterDescriptor(
        id = MAYA_CHARACTER_ID,
        name = "Maya",
        subtitle = "3D Neural Companion • Female Cyber-Assistant",
        gender = "Female",
        version = "1.0.0",
        voicePreset = "Bengali & English Neural Adaptive",
        animationRigVersion = "Rig-3D v1.0 (Blink, Gaze, Lip-Sync, Touch Tilt)",
        isBuiltIn = true,
        isEnabled = true,
        isDefault = true,
        supportedExpressions = CharacterAnimationState.entries
    )

    fun getInstalledCharacters(): List<CharacterDescriptor> = listOf(defaultCharacter)
}
