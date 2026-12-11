package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.MayaRuleEntity
import com.example.data.local.MayaSettingsState
import com.example.data.local.MemoryEntity
import com.example.data.local.NotificationItemEntity
import com.example.ui.components.MayaCircleIconButton
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.MayaNeonPillButton
import com.example.ui.components.MayaSubscreenHeader
import com.example.ui.theme.LocalMayaColors
import com.example.ui.theme.MintGlow
import com.example.ui.theme.RoseError
import kotlinx.coroutines.launch

@Composable
fun MayaRulesScreen(
    rules: List<MayaRuleEntity>,
    onAddRule: (String, String) -> Unit,
    onToggleRule: (MayaRuleEntity) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        MayaSubscreenHeader(
            title = "Maya Rules",
            subtitle = "Custom behavioral rules injected into Maya AI",
            onBack = onBack,
            trailingAction = {
                MayaCircleIconButton(
                    icon = Icons.Filled.Add,
                    contentDescription = "Add Maya rule",
                    onClick = { showAdd = true }
                )
            }
        )

        LazyColumn(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (rules.isEmpty()) {
                item {
                    MayaGlassCard {
                        Text(
                            "No custom rules added yet. Tap + to set rules like \"Always reply concisely\" or \"Address me as Boss\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mayaColors.textSecondary
                        )
                    }
                }
            } else {
                items(rules, key = { it.id }) { rule ->
                    MayaGlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.title, style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                                Text(rule.ruleText, style = MaterialTheme.typography.bodySmall, color = mayaColors.textPrimary)
                            }
                            Switch(
                                checked = rule.isEnabled,
                                onCheckedChange = { onToggleRule(rule) },
                                colors = SwitchDefaults.colors(checkedThumbColor = mayaColors.onAccent, checkedTrackColor = mayaColors.cyanGlow)
                            )
                            IconButton(onClick = { onDeleteRule(rule.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete rule", tint = mayaColors.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Maya Rule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Rule Name") })
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Instruction") }, minLines = 2)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.isNotBlank() && body.isNotBlank(),
                    onClick = {
                        onAddRule(title, body)
                        showAdd = false
                    }
                ) { Text("Save Rule") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<NotificationItemEntity>,
    onMarkAllRead: () -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        MayaSubscreenHeader(
            title = "Notifications",
            subtitle = "System & Assistant Activity",
            onBack = onBack,
            trailingAction = {
                MayaCircleIconButton(
                    icon = Icons.Filled.DoneAll,
                    contentDescription = "Mark all read",
                    onClick = onMarkAllRead
                )
            }
        )

        LazyColumn(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (notifications.isEmpty()) {
                item {
                    MayaGlassCard {
                        Text("All caught up! No notifications.", style = MaterialTheme.typography.bodyMedium, color = mayaColors.textSecondary)
                    }
                }
            } else {
                items(notifications, key = { it.id }) { item ->
                    MayaGlassCard(
                        borderColor = if (!item.isRead) mayaColors.cyanGlow else mayaColors.glassBorder
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = mayaColors.cyanGlow)
                            Text(item.body, style = MaterialTheme.typography.bodyMedium, color = mayaColors.textPrimary)
                        }
                    }
                }
                item {
                    MayaNeonPillButton(text = "Clear All", onClick = onClearAll)
                }
            }
        }
    }
}

@Composable
fun UpgradeLicenseScreen(
    settings: MayaSettingsState,
    onActivateLicense: suspend (String) -> Boolean,
    onResetToFree: () -> Unit,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    val scope = rememberCoroutineScope()
    var keyInput by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        MayaSubscreenHeader(
            title = "Maya Pro License",
            subtitle = "Unlock unlimited AI & voice duration",
            onBack = onBack
        )

        Column(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MayaGlassCard(borderColor = mayaColors.cyanGlow.copy(alpha = 0.6f)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = mayaColors.cyanGlow)
                        Text(
                            text = if (settings.isProLicensed) "Active License: ${settings.licenseCode}" else "Free Mode Active",
                            style = MaterialTheme.typography.titleMedium,
                            color = mayaColors.textPrimary
                        )
                    }
                    Text(
                        text = if (settings.isProLicensed) {
                            "All tools, unlimited voice sessions, and priority workflows are unlocked."
                        } else {
                            "Enter a valid Maya Pro key (e.g. MAYA-PRO-2026) to remove the daily Free Mode timer."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = mayaColors.textSecondary
                    )
                }
            }

            if (!settings.isProLicensed) {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = keyInput,
                            onValueChange = { keyInput = it },
                            label = { Text("License Key (e.g. MAYA-PRO-2026)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        MayaNeonPillButton(
                            text = "Activate License",
                            onClick = {
                                scope.launch {
                                    val ok = onActivateLicense(keyInput)
                                    isError = !ok
                                    statusMessage = if (ok) "License activated successfully!" else "Invalid key format. Keys start with MAYA- (9+ chars)."
                                }
                            }
                        )
                        if (statusMessage != null) {
                            Text(
                                text = statusMessage!!,
                                color = if (isError) RoseError else MintGlow,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            } else {
                MayaNeonPillButton(text = "Switch Back to Free Mode", onClick = onResetToFree)
            }
        }
    }
}

@Composable
fun PcPhoneSyncScreen(
    memories: List<MemoryEntity>,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        MayaSubscreenHeader(
            title = "PC ↔ Phone Sync",
            subtitle = "Share Yaadein memory & context across devices",
            onBack = onBack
        )

        Column(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MayaGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Export Yaadein Context", style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                    Text(
                        "Export your ${memories.size} verified Yaadein memories cleanly via Android Share to your desktop, email, or clipboard.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mayaColors.textSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    MayaNeonPillButton(
                        text = "Share Memory Bundle",
                        icon = Icons.Filled.Share,
                        onClick = {
                            val exportPayload = buildString {
                                appendLine("=== Maya Yaadein Export ===")
                                memories.forEach { m ->
                                    appendLine("[${m.category}] ${m.title}: ${m.content}")
                                }
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Maya Yaadein Memory Export")
                                putExtra(Intent.EXTRA_TEXT, exportPayload)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Send to PC / Device"))
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AccessibilityScreen(
    settings: MayaSettingsState,
    onUpdateAccessibility: (Boolean, Boolean, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        MayaSubscreenHeader(title = "Accessibility", subtitle = "Visual contrast, motion & text", onBack = onBack)
        Column(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MayaGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("High-Contrast Cyan Borders", color = mayaColors.textPrimary, style = MaterialTheme.typography.titleSmall)
                            Text("Sharper glass card outlines", color = mayaColors.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = settings.highContrastGlow,
                            onCheckedChange = { onUpdateAccessibility(it, settings.reducedMotion, settings.largeTypography) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reduced 3D Motion", color = mayaColors.textPrimary, style = MaterialTheme.typography.titleSmall)
                            Text("Lower particle density & gentle sway", color = mayaColors.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = settings.reducedMotion,
                            onCheckedChange = { onUpdateAccessibility(settings.highContrastGlow, it, settings.largeTypography) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    val mayaColors = LocalMayaColors.current
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        MayaSubscreenHeader(title = "Privacy Policy", subtitle = "Data control & local encryption", onBack = onBack)
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize().padding(16.dp)) {
            MayaGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Your Data Stays Under Your Control", style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                    Text(
                        "• Yaadein Memories, Rules, Chat History, Documents, and Scan History are persisted locally on your device using Room SQLite.\n" +
                            "• Optional third-party API credentials are encrypted using hardware-backed AES-256-GCM via Android Keystore.\n" +
                            "• Permissions (Camera, Microphone, Coarse Location) are requested strictly on demand when you invoke those features.\n" +
                            "• AI chat and image understanding requests are processed securely via Firebase AI Logic with App Check attestation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mayaColors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun AboutMayaScreen(onBack: () -> Unit) {
    val mayaColors = LocalMayaColors.current
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        MayaSubscreenHeader(title = "About Maya", subtitle = "Version 1.0.0", onBack = onBack)
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize().padding(16.dp)) {
            MayaGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Maya 3D AI Assistant", style = MaterialTheme.typography.titleLarge, color = mayaColors.cyanGlow)
                    Text(
                        "Native Android Jetpack Compose application featuring a real-time 3D-rigged female AI companion, bilingual Bengali & English voice interaction, Yaadein memory & workflow engine, CameraX + Gemini Vision OCR, and modular architecture.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mayaColors.textPrimary
                    )
                    Text(
                        "Character Rig: Maya v1.0 (Modular Registry Ready)\nStorage: Room + DataStore + Android Keystore",
                        style = MaterialTheme.typography.bodySmall,
                        color = mayaColors.textSecondary
                    )
                }
            }
        }
    }
}
