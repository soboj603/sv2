package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.character.CharacterAnimationState
import com.example.character.MayaCharacterViewport
import com.example.data.local.AssistantLanguage
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MayaSettingsState
import com.example.ui.AiChatUiState
import com.example.ui.components.MayaCircleIconButton
import com.example.ui.components.MayaGlassCard
import com.example.ui.theme.LocalMayaColors
import com.example.ui.theme.RoseError

@Composable
fun ChatScreen(
    messages: List<ChatMessageEntity>,
    chatUiState: AiChatUiState,
    settings: MayaSettingsState,
    characterState: CharacterAnimationState,
    speechEnergy: Float,
    isListening: Boolean,
    isSpeaking: Boolean,
    onSendMessage: (String) -> Unit,
    onStartVoiceInput: () -> Unit,
    onStopVoiceInput: () -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onCycleLanguage: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaColors = LocalMayaColors.current
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartVoiceInput()
    }

    LaunchedEffect(messages.size, chatUiState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 14.dp)
        ) {
            // Top Conversation Header with live synced 3D Maya avatar
            MayaGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF061332))
                                .border(1.5.dp, mayaColors.cyanGlow, CircleShape)
                        ) {
                            MayaCharacterViewport(
                                characterId = settings.activeCharacterId,
                                state = characterState,
                                speechEnergy = speechEnergy,
                                renderConfig = settings.renderConfig,
                                interactiveTilt = false,
                                compactMode = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Maya Chat",
                                style = MaterialTheme.typography.titleLarge,
                                color = mayaColors.textPrimary
                            )
                            Text(
                                text = when (characterState) {
                                    CharacterAnimationState.SPEAKING -> "Speaking..."
                                    CharacterAnimationState.LISTENING -> "Listening..."
                                    CharacterAnimationState.THINKING -> "Thinking..."
                                    else -> settings.language.displayName
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = mayaColors.cyanGlow
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Language pill toggle (BN -> EN -> AUTO)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(mayaColors.cyanGlow.copy(alpha = 0.16f))
                                .border(1.dp, mayaColors.cyanGlow.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .clickable(onClick = onCycleLanguage)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("chat_language_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = settings.language.code.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = mayaColors.cyanGlow
                            )
                        }

                        MayaCircleIconButton(
                            icon = if (isSpeaking) Icons.Filled.Stop
                            else if (settings.autoSpeakReplies) Icons.AutoMirrored.Filled.VolumeUp
                            else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Toggle voice response",
                            size = 42.dp,
                            onClick = {
                                if (isSpeaking) onStopSpeaking()
                                else onToggleAutoSpeak(!settings.autoSpeakReplies)
                            },
                            testTag = "chat_tts_toggle"
                        )

                        MayaCircleIconButton(
                            icon = Icons.Filled.DeleteSweep,
                            contentDescription = "Clear conversation history",
                            size = 42.dp,
                            onClick = onClearChat,
                            testTag = "chat_clear_button"
                        )
                    }
                }
            }

            // Message Thread
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        EmptyChatStarter(
                            language = settings.language,
                            onPickPrompt = { onSendMessage(it) }
                        )
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        text = msg.text,
                        isUser = msg.role == "user",
                        langCode = msg.languageCode,
                        onSpeak = {
                            if (msg.role == "model") {
                                onToggleAutoSpeak(true)
                            }
                        }
                    )
                }

                if (chatUiState is AiChatUiState.Thinking) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = mayaColors.cyanGlow
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Maya is thinking...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mayaColors.cyanGlow
                            )
                        }
                    }
                } else if (chatUiState is AiChatUiState.Streaming) {
                    item {
                        ChatBubble(
                            text = chatUiState.partialReply,
                            isUser = false,
                            langCode = settings.language.code,
                            onSpeak = {}
                        )
                    }
                } else if (chatUiState is AiChatUiState.Error) {
                    item {
                        MayaGlassCard(
                            borderColor = RoseError.copy(alpha = 0.7f),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Text(
                                text = chatUiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoseError
                            )
                        }
                    }
                }
            }

            // Bottom Input Composer (Text + Voice Mic + Send)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = if (settings.language == AssistantLanguage.BENGALI) {
                                "মায়াকে বাংলায় বা ইংরেজিতে লিখুন..."
                            } else {
                                "Ask Maya in English or বাংলা..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = mayaColors.textMuted
                        )
                    },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank()) {
                                onSendMessage(inputText)
                                inputText = ""
                            }
                        }
                    ),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = mayaColors.cyanGlow,
                        unfocusedBorderColor = mayaColors.glassBorder,
                        focusedContainerColor = mayaColors.glassFill,
                        unfocusedContainerColor = mayaColors.glassSoft,
                        focusedTextColor = mayaColors.textPrimary,
                        unfocusedTextColor = mayaColors.textPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_text_input")
                )

                MayaCircleIconButton(
                    icon = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = "Voice input",
                    tint = if (isListening) RoseError else mayaColors.cyanGlow,
                    onClick = {
                        if (isListening) {
                            onStopVoiceInput()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartVoiceInput()
                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    testTag = "chat_mic_button"
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(mayaColors.cyanGlow, mayaColors.cobaltAccent)
                            )
                        )
                        .clickable {
                            if (inputText.isNotBlank()) {
                                onSendMessage(inputText)
                                inputText = ""
                            }
                        }
                        .testTag("chat_send_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = Color(0xFF03102B),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    text: String,
    isUser: Boolean,
    langCode: String,
    onSpeak: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isUser) 20.dp else 6.dp,
                        bottomEnd = if (isUser) 6.dp else 20.dp
                    )
                )
                .background(
                    brush = if (isUser) {
                        Brush.linearGradient(
                            colors = listOf(mayaColors.cobaltAccent, mayaColors.electricBlue)
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(mayaColors.glassFill, mayaColors.glassSoft)
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (isUser) mayaColors.cyanGlow.copy(alpha = 0.5f) else mayaColors.glassBorder,
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isUser) 20.dp else 6.dp,
                        bottomEnd = if (isUser) 6.dp else 20.dp
                    )
                )
                .clickable(enabled = !isUser, onClick = onSpeak)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = mayaColors.textPrimary
                )
                if (!isUser) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Maya • ${langCode.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = mayaColors.cyanGlow
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyChatStarter(
    language: AssistantLanguage,
    onPickPrompt: (String) -> Unit
) {
    val mayaColors = LocalMayaColors.current
    val suggestions = listOf(
        "হ্যালো মায়া, আজ আমার জন্য একটি কাজের পরিকল্পনা বানিয়ে দাও।",
        "আমার নাম এবং পছন্দগুলো মনে রাখো",
        "Explain quantum computing in simple Bengali",
        "Help me write a professional email"
    )
    MayaGlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column {
            Text(
                text = "নমস্কার! আমি মায়া (Maya)",
                style = MaterialTheme.typography.titleLarge,
                color = mayaColors.cyanGlow
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Ask me anything in Bengali or English. Active mode: ${language.displayName}.",
                style = MaterialTheme.typography.bodyMedium,
                color = mayaColors.textSecondary
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                suggestions.forEach { prompt ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(mayaColors.cyanGlow.copy(alpha = 0.14f))
                            .border(1.dp, mayaColors.cyanGlow.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .clickable { onPickPrompt(prompt) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = mayaColors.textPrimary,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
