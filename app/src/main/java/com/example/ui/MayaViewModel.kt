package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.character.CharacterAnimationState
import com.example.character.CharacterRenderConfig
import com.example.core.security.ApiServiceProvider
import com.example.data.local.AssistantLanguage
import com.example.data.local.AssistantMood
import com.example.data.local.ChatMessageEntity
import com.example.data.local.LearnedTaskEntity
import com.example.data.local.MayaRuleEntity
import com.example.data.local.MayaSettingsState
import com.example.data.local.MemoryEntity
import com.example.data.local.NotificationItemEntity
import com.example.data.local.ScanHistoryEntity
import com.example.data.local.TaskHistoryEntity
import com.example.data.local.VoiceGender
import com.example.data.weather.WeatherState
import com.example.di.AppContainer
import com.example.ui.theme.MayaThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.example.automation.AutomationProposal
import com.example.automation.MayaAutomationEngine
import com.example.data.ai.ScanMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.onEach

sealed interface AiChatUiState {
    data object Idle : AiChatUiState
    data object Thinking : AiChatUiState
    data class Streaming(val partialReply: String) : AiChatUiState
    data class Error(val message: String, val canRetry: Boolean = false) : AiChatUiState
}

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Analyzing : ScanUiState
    data class Success(
        val scan: ScanHistoryEntity,
        val insights: List<String>,
        val barcodeValue: String = ""
    ) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

enum class MicVoiceUiState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING
}

class MayaViewModel(private val container: AppContainer) : ViewModel() {

    companion object {
        private const val TAG = "MayaViewModel"
    }

    private val repo = container.mayaRepository
    private val prefs = container.preferencesRepository
    private val ai = container.aiService
    val voiceController = container.voiceController
    val credentialStore = container.credentialStore

    val settings: StateFlow<MayaSettingsState> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MayaSettingsState())

    private val _weatherState = MutableStateFlow<WeatherState>(WeatherState.Loading)
    val weatherState: StateFlow<WeatherState> = _weatherState.asStateFlow()

    private val _chatUiState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    val chatUiState: StateFlow<AiChatUiState> = _chatUiState.asStateFlow()

    private val _scanUiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanUiState: StateFlow<ScanUiState> = _scanUiState.asStateFlow()

    private val _isVoiceProcessing = MutableStateFlow(false)
    private val _inPlaceVoiceError = MutableStateFlow<String?>(null)
    val inPlaceVoiceError: StateFlow<String?> = _inPlaceVoiceError.asStateFlow()

    private val _pendingAutomation = MutableStateFlow<AutomationProposal?>(null)
    val pendingAutomation: StateFlow<AutomationProposal?> = _pendingAutomation.asStateFlow()

    private val _pendingNavigationRoute = MutableStateFlow<String?>(null)
    val pendingNavigationRoute: StateFlow<String?> = _pendingNavigationRoute.asStateFlow()

    private var activeChatJob: Job? = null
    private var lastSubmittedPrompt: String? = null
    private var lastSubmittedFromVoice: Boolean = false

    private val _memoryQuery = MutableStateFlow("")
    val memoryQuery: StateFlow<String> = _memoryQuery.asStateFlow()

    private val _taskExecutionOutput = MutableStateFlow<String?>(null)
    val taskExecutionOutput: StateFlow<String?> = _taskExecutionOutput.asStateFlow()

    private val _isTaskRunning = MutableStateFlow(false)
    val isTaskRunning: StateFlow<Boolean> = _isTaskRunning.asStateFlow()

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repo.observeChatMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val memories: StateFlow<List<MemoryEntity>> = _memoryQuery
        .flatMapLatest { q -> repo.observeMemories(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val learnedTasks: StateFlow<List<LearnedTaskEntity>> = repo.observeLearnedTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val taskHistory: StateFlow<List<TaskHistoryEntity>> = repo.observeTaskHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scanHistory: StateFlow<List<ScanHistoryEntity>> = repo.observeScans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mayaRules: StateFlow<List<MayaRuleEntity>> = repo.observeRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationItemEntity>> = repo.observeNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationCount: StateFlow<Int> = repo.observeUnreadNotificationCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val micVoiceUiState: StateFlow<MicVoiceUiState> = combine(
        voiceController.isListening,
        _isVoiceProcessing,
        voiceController.isSpeaking
    ) { listening, processing, speaking ->
        when {
            listening -> MicVoiceUiState.LISTENING
            processing -> MicVoiceUiState.PROCESSING
            speaking -> MicVoiceUiState.SPEAKING
            else -> MicVoiceUiState.IDLE
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MicVoiceUiState.IDLE)

    val characterState: StateFlow<CharacterAnimationState> = combine(
        voiceController.isListening,
        voiceController.isSpeaking,
        _chatUiState,
        _isVoiceProcessing,
        settings
    ) { listening, speaking, chatState, voiceProcessing, cfg ->
        when {
            listening -> CharacterAnimationState.LISTENING
            speaking -> CharacterAnimationState.SPEAKING
            chatState is AiChatUiState.Thinking || voiceProcessing -> CharacterAnimationState.THINKING
            cfg.currentMood == AssistantMood.HAPPY -> CharacterAnimationState.HAPPY
            else -> CharacterAnimationState.IDLE
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CharacterAnimationState.IDLE)

    init {
        viewModelScope.launch {
            repo.seedInitialDataIfEmpty()
            refreshWeather()
        }
        viewModelScope.launch {
            settings.collect { cfg ->
                voiceController.updateVadSensitivity(cfg.vadSensitivity)
            }
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            _weatherState.value = WeatherState.Loading
            _weatherState.value = container.weatherRepository.fetchLiveWeather()
        }
    }

    fun cycleMood() {
        viewModelScope.launch {
            val all = AssistantMood.entries
            val nextIdx = (all.indexOf(settings.value.currentMood) + 1) % all.size
            prefs.setMood(all[nextIdx])
        }
    }

    /**
     * In-place voice toggle for the central microphone button.
     * Never navigates away from Home or opens a full-screen overlay.
     */
    fun onCentralMicClicked() {
        _inPlaceVoiceError.value = null
        voiceController.clearError()
        when (micVoiceUiState.value) {
            MicVoiceUiState.IDLE -> startInPlaceVoiceListening()
            MicVoiceUiState.LISTENING -> voiceController.stopListening()
            MicVoiceUiState.PROCESSING -> cancelActiveProcessing()
            MicVoiceUiState.SPEAKING -> voiceController.stopSpeaking()
        }
    }

    fun cancelActiveProcessing() {
        activeChatJob?.cancel()
        activeChatJob = null
        _isVoiceProcessing.value = false
        if (_chatUiState.value is AiChatUiState.Thinking || _chatUiState.value is AiChatUiState.Streaming) {
            _chatUiState.value = AiChatUiState.Idle
        }
    }

    fun startInPlaceVoiceListening() {
        _inPlaceVoiceError.value = null
        val currentLang = settings.value.language
        voiceController.startListening(currentLang) { spokenText ->
            _isVoiceProcessing.value = true
            sendMessageInternal(spokenText, fromVoice = true, appendUserMessage = true)
        }
    }

    fun clearVoiceError() {
        _inPlaceVoiceError.value = null
        voiceController.clearError()
        if (_chatUiState.value is AiChatUiState.Error) {
            _chatUiState.value = AiChatUiState.Idle
        }
    }

    fun sendChatMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        sendMessageInternal(trimmed, fromVoice = false, appendUserMessage = true)
    }

    fun retryLastMessage() {
        val prompt = lastSubmittedPrompt ?: return
        sendMessageInternal(prompt, fromVoice = lastSubmittedFromVoice, appendUserMessage = false)
    }

    fun speakMessage(text: String) {
        val cfg = settings.value
        voiceController.speak(text, cfg.language, cfg.voiceGender, cfg.voicePitch, cfg.voiceSpeed)
    }

    fun proposeAutomation(proposal: AutomationProposal) {
        if (!proposal.requiresConfirmation && proposal is AutomationProposal.NavigateRoute) {
            _pendingNavigationRoute.value = proposal.route
        } else {
            _pendingAutomation.value = proposal
        }
    }

    fun dismissAutomationProposal() {
        _pendingAutomation.value = null
    }

    fun consumePendingNavigationRoute() {
        _pendingNavigationRoute.value = null
    }

    fun confirmAutomationProposal(context: android.content.Context) {
        val proposal = _pendingAutomation.value ?: return
        _pendingAutomation.value = null
        when (proposal) {
            is AutomationProposal.NavigateRoute -> {
                _pendingNavigationRoute.value = proposal.route
            }
            is AutomationProposal.ExecuteWorkflow -> {
                runLearnedTask(proposal.task)
            }
            is AutomationProposal.OpenExternalIntent -> {
                val res = MayaAutomationEngine.executeExternalIntent(context, proposal)
                res.onFailure { err ->
                    _inPlaceVoiceError.value = err.localizedMessage ?: "Unable to launch app."
                }
            }
        }
    }

    fun attachAndAnalyzeImageFromHome(bitmap: Bitmap, label: String) {
        viewModelScope.launch {
            _isVoiceProcessing.value = true
            _chatUiState.value = AiChatUiState.Thinking
            try {
                repo.addChatMessage(
                    ChatMessageEntity(role = "user", text = "[Attached image: $label]", languageCode = settings.value.language.code)
                )
                val analysis = ai.analyzeScannedImage(bitmap, null)
                val reply = buildString {
                    append("${analysis.detectedType} (${analysis.language}): ${analysis.summary}")
                    if (analysis.extractedText.isNotBlank()) {
                        append("\n\nExtracted text:\n${analysis.extractedText}")
                    }
                }
                repo.addChatMessage(
                    ChatMessageEntity(
                        role = "model",
                        text = reply,
                        languageCode = ai.detectLanguageCode(reply, settings.value.language)
                    )
                )
                repo.saveScan(
                    ScanHistoryEntity(
                        imageUri = label,
                        detectedType = analysis.detectedType,
                        language = analysis.language,
                        extractedText = analysis.extractedText,
                        aiSummary = analysis.summary
                    )
                )
                _chatUiState.value = AiChatUiState.Idle
                if (settings.value.autoSpeakReplies) {
                    val cfg = settings.value
                    voiceController.speak(analysis.summary, cfg.language, cfg.voiceGender, cfg.voicePitch, cfg.voiceSpeed)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Home image attachment failed", e)
                val err = e.localizedMessage ?: "Failed to analyze attached image."
                _chatUiState.value = AiChatUiState.Error(err)
                _inPlaceVoiceError.value = err
            } finally {
                _isVoiceProcessing.value = false
            }
        }
    }

    private fun sendMessageInternal(
        userText: String,
        fromVoice: Boolean,
        appendUserMessage: Boolean = true
    ) {
        val cfg = settings.value
        lastSubmittedPrompt = userText
        lastSubmittedFromVoice = fromVoice

        activeChatJob?.cancel()
        activeChatJob = viewModelScope.launch {
            val detectedLang = if (cfg.autoLanguageSwitch) {
                ai.detectLanguageCode(userText, cfg.language)
            } else {
                cfg.language.code
            }
            if (appendUserMessage) {
                repo.addChatMessage(
                    ChatMessageEntity(role = "user", text = userText, languageCode = detectedLang)
                )
            }

            if (cfg.automationAutoRun) {
                val proposal = MayaAutomationEngine.detectAutomationProposal(userText, learnedTasks.value)
                if (proposal != null) {
                    if (proposal is AutomationProposal.NavigateRoute && !proposal.requiresConfirmation) {
                        _pendingNavigationRoute.value = proposal.route
                    } else {
                        _pendingAutomation.value = proposal
                    }
                }
            }

            _chatUiState.value = AiChatUiState.Thinking

            try {
                val history = repo.getRecentChatHistory(limit = 14)
                val memoriesList = repo.getRecentMemories(limit = 16)
                val rulesList = repo.getActiveRules()

                val replyBuilder = StringBuilder()
                ai.streamConversationReply(
                    primaryModelName = cfg.primaryModelName,
                    preferLowLatency = cfg.thinkingLowLatency,
                    language = cfg.language,
                    history = history.dropLast(1),
                    userMessage = userText,
                    memories = memoriesList,
                    rules = rulesList
                ).collect { accumulated ->
                    replyBuilder.clear()
                    replyBuilder.append(accumulated)
                    _chatUiState.value = AiChatUiState.Streaming(accumulated)
                }

                val finalReply = replyBuilder.toString().trim()
                if (finalReply.isBlank()) {
                    throw IllegalStateException("Maya received an empty AI response.")
                }

                repo.addChatMessage(
                    ChatMessageEntity(
                        role = "model",
                        text = finalReply,
                        languageCode = ai.detectLanguageCode(finalReply, cfg.language)
                    )
                )
                _chatUiState.value = AiChatUiState.Idle
                _isVoiceProcessing.value = false

                if (fromVoice || cfg.autoSpeakReplies) {
                    voiceController.speak(
                        text = finalReply,
                        language = cfg.language,
                        gender = cfg.voiceGender,
                        pitch = cfg.voicePitch,
                        speed = cfg.voiceSpeed
                    )
                }

                if (cfg.autoMemoryEnabled && !cfg.privacyRedactPii) {
                    val candidate = ai.extractMemoryCandidate(userText, finalReply)
                    if (candidate != null && candidate.shouldSave) {
                        repo.saveMemory(
                            MemoryEntity(
                                category = candidate.category,
                                title = candidate.title,
                                content = candidate.content,
                                tags = candidate.tags,
                                source = "auto_chat"
                            )
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                val err = "Response timed out. Please check your connection and try again."
                _chatUiState.value = AiChatUiState.Error(err, canRetry = true)
                _isVoiceProcessing.value = false
                if (fromVoice) _inPlaceVoiceError.value = err
            } catch (e: CancellationException) {
                _isVoiceProcessing.value = false
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat inference failed", e)
                val err = e.localizedMessage ?: "AI service error."
                _chatUiState.value = AiChatUiState.Error(err, canRetry = true)
                _isVoiceProcessing.value = false
                if (fromVoice) _inPlaceVoiceError.value = err
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repo.clearChat()
            _chatUiState.value = AiChatUiState.Idle
        }
    }

    // Yaadein Memory Controls
    fun updateMemorySearch(query: String) {
        _memoryQuery.value = query
    }

    fun saveMemory(category: String, title: String, content: String, tags: String, editId: Long? = null) {
        viewModelScope.launch {
            if (editId == null) {
                repo.saveMemory(
                    MemoryEntity(category = category, title = title.trim(), content = content.trim(), tags = tags.trim())
                )
            } else {
                repo.updateMemory(
                    MemoryEntity(
                        id = editId,
                        category = category,
                        title = title.trim(),
                        content = content.trim(),
                        tags = tags.trim(),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun toggleMemoryPin(memory: MemoryEntity) {
        viewModelScope.launch {
            repo.updateMemory(memory.copy(isPinned = !memory.isPinned, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch { repo.deleteMemory(id) }
    }

    fun addLearnedTask(title: String, description: String, triggerPhrase: String, workflowPrompt: String, category: String) {
        viewModelScope.launch {
            repo.saveLearnedTask(
                LearnedTaskEntity(
                    title = title.trim(),
                    description = description.trim(),
                    triggerPhrase = triggerPhrase.trim(),
                    workflowPrompt = workflowPrompt.trim(),
                    category = category.trim().ifEmpty { "Custom" }
                )
            )
        }
    }

    fun deleteLearnedTask(id: Long) {
        viewModelScope.launch { repo.deleteLearnedTask(id) }
    }

    fun runLearnedTask(task: LearnedTaskEntity) {
        val cfg = settings.value
        viewModelScope.launch {
            _isTaskRunning.value = true
            _taskExecutionOutput.value = null
            try {
                val memories = repo.getRecentMemories(12)
                val rules = repo.getActiveRules()
                val sysCtx = buildString {
                    append("You are Maya executing a saved Yaadein workflow: ${task.title}. ")
                    append("Preferred language: ${cfg.language.displayName}. ")
                    if (memories.isNotEmpty()) {
                        append("Memories: " + memories.joinToString("; ") { "${it.title}=${it.content}" })
                    }
                    if (rules.isNotEmpty()) {
                        append(" Rules: " + rules.joinToString("; ") { it.ruleText })
                    }
                }
                val output = ai.generateSingleResponse(
                    primaryModelName = cfg.primaryModelName,
                    preferLowLatency = cfg.thinkingLowLatency,
                    systemContext = sysCtx,
                    prompt = task.workflowPrompt
                )
                val safeOutput = output.ifBlank { "Workflow completed with empty output." }
                _taskExecutionOutput.value = safeOutput
                repo.updateLearnedTask(
                    task.copy(runCount = task.runCount + 1, lastRunAt = System.currentTimeMillis())
                )
                repo.logTaskExecution(
                    TaskHistoryEntity(
                        taskId = task.id,
                        taskTitle = task.title,
                        inputSummary = task.triggerPhrase,
                        outputSummary = safeOutput.take(280),
                        status = "SUCCESS"
                    )
                )
                if (cfg.autoSpeakReplies) {
                    voiceController.speak(safeOutput, cfg.language, cfg.voiceGender, cfg.voicePitch, cfg.voiceSpeed)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Learned task failed", e)
                val msg = e.localizedMessage ?: "Task execution failed."
                _taskExecutionOutput.value = "Error: $msg"
                repo.logTaskExecution(
                    TaskHistoryEntity(
                        taskId = task.id,
                        taskTitle = task.title,
                        inputSummary = task.triggerPhrase,
                        outputSummary = msg,
                        status = "ERROR"
                    )
                )
            } finally {
                _isTaskRunning.value = false
            }
        }
    }

    fun dismissTaskOutput() {
        _taskExecutionOutput.value = null
    }

    fun clearTaskHistory() {
        viewModelScope.launch { repo.clearTaskHistory() }
    }

    // Scan & OCR / Barcode Analysis
    fun analyzeBitmap(
        bitmap: Bitmap,
        imageUriLabel: String,
        question: String?,
        scanMode: ScanMode = ScanMode.SMART_VISION
    ) {
        viewModelScope.launch {
            _scanUiState.value = ScanUiState.Analyzing
            try {
                val res = ai.analyzeScannedImage(bitmap, question, scanMode)
                val entity = ScanHistoryEntity(
                    imageUri = imageUriLabel,
                    detectedType = res.detectedType,
                    language = res.language,
                    extractedText = res.extractedText,
                    aiSummary = res.summary
                )
                repo.saveScan(entity)
                _scanUiState.value = ScanUiState.Success(entity, res.keyInsights, res.barcodeValue)
            } catch (e: TimeoutCancellationException) {
                _scanUiState.value = ScanUiState.Error("Image analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scan analysis failed", e)
                _scanUiState.value = ScanUiState.Error(e.localizedMessage ?: "Scan analysis failed.")
            }
        }
    }

    fun deleteScan(id: Long) {
        viewModelScope.launch { repo.deleteScan(id) }
    }

    fun resetScanState() {
        _scanUiState.value = ScanUiState.Idle
    }

    // Maya Rules & Notifications
    fun addRule(title: String, ruleText: String) {
        viewModelScope.launch {
            repo.saveRule(MayaRuleEntity(title = title.trim(), ruleText = ruleText.trim()))
        }
    }

    fun toggleRule(rule: MayaRuleEntity) {
        viewModelScope.launch { repo.updateRule(rule.copy(isEnabled = !rule.isEnabled)) }
    }

    fun deleteRule(id: Long) {
        viewModelScope.launch { repo.deleteRule(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repo.markAllNotificationsRead() }
    }

    fun clearNotifications() {
        viewModelScope.launch { repo.clearNotifications() }
    }

    // Settings updates
    fun setLanguage(lang: AssistantLanguage) = viewModelScope.launch { prefs.setLanguage(lang) }
    fun setVoice(gender: VoiceGender, pitch: Float, speed: Float, autoSpeak: Boolean) =
        viewModelScope.launch { prefs.setVoiceConfig(gender, pitch, speed, autoSpeak) }
    fun setTheme(mode: MayaThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setAccessibility(highContrast: Boolean, reducedMotion: Boolean, largeText: Boolean) =
        viewModelScope.launch { prefs.setAccessibility(highContrast, reducedMotion, largeText) }
    fun setNotificationsConfig(enabled: Boolean, soundAlerts: Boolean) =
        viewModelScope.launch { prefs.setNotifications(enabled, soundAlerts) }
    fun setMemoryConfig(autoMemory: Boolean, redactPii: Boolean) =
        viewModelScope.launch { prefs.setMemoryConfig(autoMemory, redactPii) }
    fun setAiModelConfig(modelName: String, lowLatency: Boolean) =
        viewModelScope.launch { prefs.setAiModelConfig(modelName, lowLatency) }
    fun setRenderConfig(config: CharacterRenderConfig) =
        viewModelScope.launch { prefs.setRenderConfig(config) }
    fun setDeveloperAndAutomation(devOverlay: Boolean, autoRun: Boolean) =
        viewModelScope.launch { prefs.setDeveloperAndAutomation(devOverlay, autoRun) }
    fun setSpeechProcessing(
        noiseSuppression: Boolean,
        echoCancellation: Boolean,
        vadSensitivity: Float,
        autoLanguageSwitch: Boolean
    ) = viewModelScope.launch {
        prefs.setSpeechProcessingConfig(noiseSuppression, echoCancellation, vadSensitivity, autoLanguageSwitch)
    }

    fun testVoicePreview() {
        val cfg = settings.value
        voiceController.testVoicePreview(cfg.language, cfg.voiceGender, cfg.voicePitch, cfg.voiceSpeed)
    }

    suspend fun activateLicense(code: String): Boolean = prefs.activateLicense(code)

    fun resetLicenseToFree() = viewModelScope.launch { prefs.resetFreeAllowance() }

    fun saveApiCredential(provider: ApiServiceProvider, secret: String): Boolean =
        credentialStore.saveCredential(provider, secret)

    override fun onCleared() {
        voiceController.release()
        super.onCleared()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MayaViewModel(container) as T
        }
    }
}
