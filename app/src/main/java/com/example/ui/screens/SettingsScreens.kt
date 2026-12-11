package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.character.CharacterAnimationState
import com.example.character.CharacterRegistry
import com.example.character.CharacterRenderConfig
import com.example.character.MayaCharacterViewport
import com.example.character.RenderQualityTier
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import com.example.core.security.ApiServiceProvider
import com.example.core.security.SecureCredentialStore
import com.example.data.ai.VoiceEngineCapabilities
import com.example.data.local.AssistantLanguage
import com.example.data.local.MayaSettingsState
import com.example.data.local.VoiceGender
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.MayaNeonPillButton
import com.example.ui.components.MayaSubscreenHeader
import com.example.ui.theme.LocalMayaColors
import com.example.ui.theme.MayaThemeMode
import com.example.ui.theme.MintGlow

@Composable
fun MainSettingsScreen(
    settings: MayaSettingsState,
    onBack: () -> Unit,
    onLanguageChange: (AssistantLanguage) -> Unit,
    onVoiceChange: (VoiceGender, Float, Float, Boolean) -> Unit,
    onThemeChange: (MayaThemeMode) -> Unit,
    onNotificationsChange: (Boolean, Boolean) -> Unit,
    onMemoryConfigChange: (Boolean, Boolean) -> Unit,
    onOpenApiManagement: () -> Unit,
    onOpenAdvancedSettings: () -> Unit
) {
    val mayaColors = LocalMayaColors.current

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MayaSubscreenHeader(
            title = "Settings",
            subtitle = "General, Language, Voice, Theme & AI",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Language Configuration (Bengali Default + English + Auto)
            item {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Language", style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                        Text(
                            "Default assistant language is Bengali (বাংলা) with automatic English switching.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mayaColors.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistantLanguage.entries.forEach { lang ->
                                val selected = settings.language == lang
                                ChoiceChip(
                                    label = lang.code.uppercase(),
                                    selected = selected,
                                    onClick = { onLanguageChange(lang) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Voice Settings (Female / Male + Pitch + Speed + Auto-Speak)
            item {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Voice Settings", style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VoiceGender.entries.forEach { gender ->
                                ChoiceChip(
                                    label = gender.displayName,
                                    selected = settings.voiceGender == gender,
                                    onClick = {
                                        onVoiceChange(gender, settings.voicePitch, settings.voiceSpeed, settings.autoSpeakReplies)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        SettingSwitchRow(
                            title = "Auto-Speak Replies",
                            subtitle = "Synchronize Maya TTS with 3D lip-sync",
                            checked = settings.autoSpeakReplies,
                            onCheckedChange = {
                                onVoiceChange(settings.voiceGender, settings.voicePitch, settings.voiceSpeed, it)
                            }
                        )
                        Text(
                            "Voice Pitch: ${String.format("%.2f", settings.voicePitch)}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = mayaColors.textSecondary
                        )
                        Slider(
                            value = settings.voicePitch,
                            onValueChange = {
                                onVoiceChange(settings.voiceGender, it, settings.voiceSpeed, settings.autoSpeakReplies)
                            },
                            valueRange = 0.75f..1.30f,
                            colors = SliderDefaults.colors(thumbColor = mayaColors.cyanGlow, activeTrackColor = mayaColors.cyanGlow)
                        )
                        Text(
                            "Speech Speed: ${String.format("%.2f", settings.voiceSpeed)}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = mayaColors.textSecondary
                        )
                        Slider(
                            value = settings.voiceSpeed,
                            onValueChange = {
                                onVoiceChange(settings.voiceGender, settings.voicePitch, it, settings.autoSpeakReplies)
                            },
                            valueRange = 0.75f..1.35f,
                            colors = SliderDefaults.colors(thumbColor = mayaColors.cyanGlow, activeTrackColor = mayaColors.cyanGlow)
                        )
                    }
                }
            }

            // Appearance & Theme (Exactly 2 built-in themes: Pearl White Default & Midnight Blue)
            item {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Appearance • Theme", style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                        MayaThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) mayaColors.cyanGlow.copy(alpha = 0.14f)
                                        else mayaColors.subtleSurface.copy(alpha = if (mayaColors.isLight) 0.7f else 0.25f)
                                    )
                                    .border(
                                        width = if (selected) 1.dp else 0.5.dp,
                                        color = if (selected) mayaColors.cyanGlow.copy(alpha = 0.55f) else mayaColors.glassBorder,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onThemeChange(mode) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("theme_option_${mode.name.lowercase()}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = mayaColors.textPrimary
                                    )
                                    Text(
                                        text = mode.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mayaColors.textSecondary
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = "Selected theme", tint = mayaColors.cyanGlow, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Notifications, Privacy & Memory
            item {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Notifications, Privacy & Memory", style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                        SettingSwitchRow(
                            title = "Assistant Notifications",
                            subtitle = "Alerts for completed workflows & reminders",
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { onNotificationsChange(it, settings.soundAlertsEnabled) }
                        )
                        SettingSwitchRow(
                            title = "Yaadein Auto-Memory",
                            subtitle = "Automatically store user facts & preferences",
                            checked = settings.autoMemoryEnabled,
                            onCheckedChange = { onMemoryConfigChange(it, settings.privacyRedactPii) }
                        )
                        SettingSwitchRow(
                            title = "Privacy Shield (Strict Mode)",
                            subtitle = "Pause automatic memory extraction",
                            checked = settings.privacyRedactPii,
                            onCheckedChange = { onMemoryConfigChange(settings.autoMemoryEnabled, it) }
                        )
                    }
                }
            }

            // API Management Link
            item {
                SettingsNavCard(
                    title = "API Management",
                    subtitle = "AI models, Speech, TTS, Vision & Weather keys (Keystore encrypted)",
                    icon = Icons.Filled.Api,
                    onClick = onOpenApiManagement,
                    testTag = "settings_api_management_button"
                )
            }

            // Advanced Settings Link
            item {
                SettingsNavCard(
                    title = "Advanced Settings",
                    subtitle = "Character Management, 3D Rendering, Animations, AI Model & Dev Options",
                    icon = Icons.Filled.Tune,
                    onClick = onOpenAdvancedSettings,
                    testTag = "settings_advanced_button"
                )
            }
        }
    }
}

@Composable
fun AdvancedSettingsScreen(
    settings: MayaSettingsState,
    voiceCapabilities: VoiceEngineCapabilities,
    onBack: () -> Unit,
    onOpenCharacterManagement: () -> Unit,
    onOpenApiManagement: () -> Unit,
    onUpdateRenderConfig: (CharacterRenderConfig) -> Unit,
    onUpdateAiModel: (String, Boolean) -> Unit,
    onUpdateSpeechProcessing: (Boolean, Boolean, Float, Boolean) -> Unit,
    onTestVoicePreview: () -> Unit,
    onUpdateDevAndAuto: (Boolean, Boolean) -> Unit
) {
    val mayaColors = LocalMayaColors.current

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MayaSubscreenHeader(
            title = "Advanced Settings",
            subtitle = "3D Engine, Characters, AI Models & Developer",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SettingsNavCard(
                    title = "Character Management",
                    subtitle = "Active: Maya v1.0 • Modular multi-character engine ready",
                    icon = Icons.Filled.Face,
                    onClick = onOpenCharacterManagement,
                    testTag = "adv_character_management_button"
                )
            }

            // 3D Rendering Configuration
            item {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("3D Rendering Configuration", style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RenderQualityTier.entries.forEach { tier ->
                                ChoiceChip(
                                    label = "${tier.targetFps} FPS",
                                    selected = settings.renderConfig.qualityTier == tier,
                                    onClick = { onUpdateRenderConfig(settings.renderConfig.copy(qualityTier = tier)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        SettingSwitchRow(
                            title = "Animated Holographic Aura",
                            subtitle = "Orbital rings & glow behind Maya",
                            checked = settings.renderConfig.showBackgroundAura,
                            onCheckedChange = { onUpdateRenderConfig(settings.renderConfig.copy(showBackgroundAura = it)) }
                        )
                        SettingSwitchRow(
                            title = "Companion Bot Orb",
                            subtitle = "Floating holographic orb above Maya's hand",
                            checked = settings.renderConfig.showCompanionOrb,
                            onCheckedChange = { onUpdateRenderConfig(settings.renderConfig.copy(showCompanionOrb = it)) }
                        )
                        Text(
                            "Particle Density: ${(settings.renderConfig.particleDensity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = mayaColors.textSecondary
                        )
                        Slider(
                            value = settings.renderConfig.particleDensity,
                            onValueChange = { onUpdateRenderConfig(settings.renderConfig.copy(particleDensity = it)) },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = mayaColors.cyanGlow, activeTrackColor = mayaColors.cyanGlow)
                        )
                    }
                }
            }

            // Animation Configuration
            item {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Animation Configuration", style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                        Text(
                            "Head & Breathing Sway: ${(settings.renderConfig.headSwayIntensity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = mayaColors.textSecondary
                        )
                        Slider(
                            value = settings.renderConfig.headSwayIntensity,
                            onValueChange = { onUpdateRenderConfig(settings.renderConfig.copy(headSwayIntensity = it)) },
                            valueRange = 0f..1.3f,
                            colors = SliderDefaults.colors(thumbColor = mayaColors.cyanGlow, activeTrackColor = mayaColors.cyanGlow)
                        )
                        Text(
                            "Lip-Sync Sensitivity: ${(settings.renderConfig.lipSyncSensitivity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = mayaColors.textSecondary
                        )
                        Slider(
                            value = settings.renderConfig.lipSyncSensitivity,
                            onValueChange = { onUpdateRenderConfig(settings.renderConfig.copy(lipSyncSensitivity = it)) },
                            valueRange = 0.5f..1.5f,
                            colors = SliderDefaults.colors(thumbColor = mayaColors.cyanGlow, activeTrackColor = mayaColors.cyanGlow)
                        )
                    }
                }
            }

            // AI Model Configuration
            item {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AI Model Configuration", style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                        listOf(
                            "gemini-4-hydrogen" to "Gemini 4 Hydrogen (Default Flagship)",
                            "gemini-3.5-flash-lite" to "Gemini 3.5 Flash-Lite (Ultra Fast)",
                            "gemini-3.8-flash" to "Gemini 3.8 Flash (Balanced)"
                        ).forEach { (modelId, label) ->
                            val selected = settings.primaryModelName == modelId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) mayaColors.cyanGlow.copy(alpha = 0.16f) else Color.Transparent)
                                    .clickable { onUpdateAiModel(modelId, settings.thinkingLowLatency) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, color = mayaColors.textPrimary)
                                if (selected) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = mayaColors.cyanGlow, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        SettingSwitchRow(
                            title = "Low-Latency Thinking",
                            subtitle = "Use LOW/MINIMAL thinking budget for fast replies",
                            checked = settings.thinkingLowLatency,
                            onCheckedChange = { onUpdateAiModel(settings.primaryModelName, it) }
                        )
                    }
                }
            }

            // Voice Engine Diagnostics & Preview
            item {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Voice Engine", style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                        Text(
                            text = buildString {
                                append("TTS Engine: ${if (voiceCapabilities.ttsReady) "Ready" else "Initializing"}")
                                append(" • STT: ${if (voiceCapabilities.sttAvailable) "Available" else "Unavailable"}\n")
                                append("Bengali TTS: ${if (voiceCapabilities.bengaliTtsAvailable) "Installed" else "Fallback"}")
                                append(" • English TTS: ${if (voiceCapabilities.englishTtsAvailable) "Installed" else "Fallback"}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = mayaColors.textSecondary
                        )
                        MayaNeonPillButton(
                            text = "Test Voice Output",
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            onClick = onTestVoicePreview
                        )
                    }
                }
            }

            // Speech Processing Configuration
            item {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Speech Processing", style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                        SettingSwitchRow(
                            title = "Noise Suppression",
                            subtitle = if (voiceCapabilities.hardwareNoiseSuppressorAvailable) {
                                "Hardware NoiseSuppressor supported"
                            } else {
                                "System recognizer filtering"
                            },
                            checked = settings.noiseSuppressionEnabled,
                            onCheckedChange = {
                                onUpdateSpeechProcessing(
                                    it,
                                    settings.echoCancellationEnabled,
                                    settings.vadSensitivity,
                                    settings.autoLanguageSwitch
                                )
                            }
                        )
                        SettingSwitchRow(
                            title = "Acoustic Echo Cancellation",
                            subtitle = if (voiceCapabilities.hardwareEchoCancelerAvailable) {
                                "Hardware AEC supported"
                            } else {
                                "Software ducking & focus control"
                            },
                            checked = settings.echoCancellationEnabled,
                            onCheckedChange = {
                                onUpdateSpeechProcessing(
                                    settings.noiseSuppressionEnabled,
                                    it,
                                    settings.vadSensitivity,
                                    settings.autoLanguageSwitch
                                )
                            }
                        )
                        SettingSwitchRow(
                            title = "Auto-Detect Bengali / English",
                            subtitle = "Dynamically match script & spoken language",
                            checked = settings.autoLanguageSwitch,
                            onCheckedChange = {
                                onUpdateSpeechProcessing(
                                    settings.noiseSuppressionEnabled,
                                    settings.echoCancellationEnabled,
                                    settings.vadSensitivity,
                                    it
                                )
                            }
                        )
                        Text(
                            "VAD Mic Sensitivity: ${(settings.vadSensitivity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = mayaColors.textSecondary
                        )
                        Slider(
                            value = settings.vadSensitivity,
                            onValueChange = {
                                onUpdateSpeechProcessing(
                                    settings.noiseSuppressionEnabled,
                                    settings.echoCancellationEnabled,
                                    it,
                                    settings.autoLanguageSwitch
                                )
                            },
                            valueRange = 0.2f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = mayaColors.cyanGlow, activeTrackColor = mayaColors.cyanGlow)
                        )
                    }
                }
            }

            // API Management, Developer & Automation
            item {
                SettingsNavCard(
                    title = "API Management",
                    subtitle = "Configure modular service credentials securely",
                    icon = Icons.Filled.Api,
                    onClick = onOpenApiManagement
                )
            }

            item {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Developer & Automation", style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                        SettingSwitchRow(
                            title = "Developer Telemetry Overlay",
                            subtitle = "Show live AI model, render tier & storage diagnostics",
                            checked = settings.developerDebugOverlay,
                            onCheckedChange = { onUpdateDevAndAuto(it, settings.automationAutoRun) }
                        )
                        SettingSwitchRow(
                            title = "Automated Workflow Chaining",
                            subtitle = "Detect Yaadein triggers & app actions in chat/voice",
                            checked = settings.automationAutoRun,
                            onCheckedChange = { onUpdateDevAndAuto(settings.developerDebugOverlay, it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CharacterManagementScreen(
    settings: MayaSettingsState,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    val characters = remember { CharacterRegistry.getInstalledCharacters() }
    var previewState by remember { mutableStateOf(CharacterAnimationState.HAPPY) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MayaSubscreenHeader(
            title = "Character Management",
            subtitle = "Modular 3D Character Engine",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(characters, key = { it.id }) { character ->
                MayaGlassCard(borderColor = mayaColors.cyanGlow.copy(alpha = 0.6f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(mayaColors.subtleSurface)
                                    .border(1.dp, mayaColors.cyanGlow, RoundedCornerShape(18.dp))
                            ) {
                                MayaCharacterViewport(
                                    characterId = character.id,
                                    state = previewState,
                                    speechEnergy = if (previewState == CharacterAnimationState.SPEAKING) 0.72f else 0f,
                                    listeningEnergy = if (previewState == CharacterAnimationState.LISTENING) 0.72f else 0f,
                                    renderConfig = settings.renderConfig,
                                    interactiveTilt = true,
                                    compactMode = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${character.name} (Default • Active)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = mayaColors.cyanGlow
                                )
                                Text(
                                    text = character.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mayaColors.textPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Voice: ${character.voicePreset}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mayaColors.textSecondary
                                )
                                Text(
                                    text = "Rig: ${character.animationRigVersion}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mayaColors.textMuted
                                )
                            }
                        }

                        Text(
                            text = "Preview Expression & Animation State",
                            style = MaterialTheme.typography.labelMedium,
                            color = mayaColors.cyanGlow
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            character.supportedExpressions.forEach { exp ->
                                ChoiceChip(
                                    label = exp.label,
                                    selected = previewState == exp,
                                    onClick = { previewState = exp }
                                )
                            }
                        }
                    }
                }
            }

            item {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Multi-Character Expansion Architecture",
                            style = MaterialTheme.typography.titleMedium,
                            color = mayaColors.textPrimary
                        )
                        Text(
                            text = "Release v1.0 ships exclusively with Maya (3D Female AI Assistant). The CharacterRegistry & MayaCharacterViewport interfaces are modularly structured for future updates supporting character asset imports, per-character voices, custom animations, and switching.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mayaColors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ApiManagementScreen(
    credentialStore: SecureCredentialStore,
    onSaveCredential: (ApiServiceProvider, String) -> Boolean,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    var editingProvider by remember { mutableStateOf<ApiServiceProvider?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MayaSubscreenHeader(
            title = "API Management",
            subtitle = "Encrypted via Android Keystore (AES-256-GCM)",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(ApiServiceProvider.entries, key = { "${it.key}_$refreshTrigger" }) { provider ->
                val hasCustom = remember(refreshTrigger, provider) {
                    credentialStore.hasCredential(provider)
                }
                val masked = remember(refreshTrigger, provider) {
                    credentialStore.getMaskedCredential(provider)
                }

                MayaGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = provider.category.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mayaColors.cyanGlow
                                )
                                Text(
                                    text = provider.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = mayaColors.textPrimary
                                )
                            }
                            if (provider.isBuiltInDefault) {
                                Text(
                                    text = "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MintGlow
                                )
                            } else if (hasCustom) {
                                IconButton(
                                    onClick = {
                                        credentialStore.clearCredential(provider)
                                        refreshTrigger++
                                    }
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Clear key", tint = mayaColors.textMuted)
                                }
                            }
                        }

                        Text(
                            text = provider.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = mayaColors.textSecondary
                        )

                        if (!provider.isBuiltInDefault) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (hasCustom) "Keystore: $masked" else "No custom key configured",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hasCustom) MintGlow else mayaColors.textMuted
                                )
                                MayaNeonPillButton(
                                    text = if (hasCustom) "Update" else "Configure",
                                    icon = Icons.Filled.Key,
                                    onClick = { editingProvider = provider }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingProvider?.let { provider ->
        var secretInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { editingProvider = null },
            title = { Text("Configure ${provider.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Stored locally using hardware-backed AES-256-GCM encryption. Never logged.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = secretInput,
                        onValueChange = { secretInput = it },
                        label = { Text("API Key / Token") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveCredential(provider, secretInput)
                        refreshTrigger++
                        editingProvider = null
                    }
                ) {
                    Text("Encrypt & Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingProvider = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsNavCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val mayaColors = LocalMayaColors.current
    MayaGlassCard(
        onClick = onClick,
        modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(mayaColors.cyanGlow.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = mayaColors.cyanGlow, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = mayaColors.textPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = mayaColors.textSecondary)
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = mayaColors.cyanGlow)
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val mayaColors = LocalMayaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = mayaColors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = mayaColors.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = mayaColors.onAccent,
                checkedTrackColor = mayaColors.cyanGlow
            )
        )
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaColors = LocalMayaColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) mayaColors.cyanGlow else mayaColors.glassSoft)
            .border(1.dp, if (selected) mayaColors.cyanGlow else mayaColors.glassBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selected) mayaColors.onAccent else mayaColors.textPrimary,
            maxLines = 1
        )
    }
}
