package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DocumentNoteEntity
import com.example.di.AppContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TerminalEntry(
    val command: String,
    val output: String,
    val isError: Boolean = false
)

class WorkspaceViewModel(private val container: AppContainer) : ViewModel() {

    private val ai = container.aiService
    private val repo = container.mayaRepository
    private val prefs = container.preferencesRepository

    val documents: StateFlow<List<DocumentNoteEntity>> = repo.observeDocuments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _toolOutput = MutableStateFlow<String?>(null)
    val toolOutput: StateFlow<String?> = _toolOutput.asStateFlow()

    private val _isToolLoading = MutableStateFlow(false)
    val isToolLoading: StateFlow<Boolean> = _isToolLoading.asStateFlow()

    private val _toolError = MutableStateFlow<String?>(null)
    val toolError: StateFlow<String?> = _toolError.asStateFlow()

    private val _terminalLogs = MutableStateFlow(
        listOf(
            TerminalEntry(
                command = "maya --status",
                output = "Maya Core v1.0 | AI Logic Ready | Type /help for local & AI commands."
            )
        )
    )
    val terminalLogs: StateFlow<List<TerminalEntry>> = _terminalLogs.asStateFlow()

    fun runAiTool(toolName: String, prompt: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _isToolLoading.value = true
            _toolError.value = null
            _toolOutput.value = null
            try {
                val cfg = prefs.settingsFlow.first()
                val result = ai.generateSingleResponse(
                    primaryModelName = cfg.primaryModelName,
                    preferLowLatency = cfg.thinkingLowLatency,
                    systemContext = "You are Maya $toolName specialist. Preferred language: ${cfg.language.displayName}. Provide structured, actionable output.",
                    prompt = prompt
                )
                _toolOutput.value = result.ifBlank { "No output generated." }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _toolError.value = e.localizedMessage ?: "Tool execution failed."
            } finally {
                _isToolLoading.value = false
            }
        }
    }

    fun saveDocument(title: String, content: String, docType: String) {
        viewModelScope.launch {
            _isToolLoading.value = true
            _toolError.value = null
            try {
                val cfg = prefs.settingsFlow.first()
                val summary = ai.generateSingleResponse(
                    primaryModelName = "gemini-3.5-flash-lite",
                    preferLowLatency = true,
                    systemContext = "Summarize this document in 2 concise sentences.",
                    prompt = content
                )
                repo.saveDocument(
                    DocumentNoteEntity(
                        title = title.trim(),
                        content = content.trim(),
                        summary = summary.ifBlank { content.take(120) },
                        docType = docType
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Save document locally even if summary generation fails offline
                repo.saveDocument(
                    DocumentNoteEntity(
                        title = title.trim(),
                        content = content.trim(),
                        summary = content.trim().take(120),
                        docType = docType
                    )
                )
                _toolError.value = "Saved locally (AI summary unavailable: ${e.localizedMessage})"
            } finally {
                _isToolLoading.value = false
            }
        }
    }

    fun deleteDocument(id: Long) {
        viewModelScope.launch { repo.deleteDocument(id) }
    }

    fun executeTerminalCommand(rawCommand: String) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return

        viewModelScope.launch {
            when {
                cmd == "/help" -> {
                    appendTerminal(
                        cmd,
                        """
                        Local Commands:
                          /help      - Show available commands
                          /memories  - Count stored Yaadein memories
                          /rules     - List active Maya Rules
                          /clear     - Clear terminal buffer
                        Any other input is executed directly by Maya AI.
                        """.trimIndent()
                    )
                }
                cmd == "/clear" -> {
                    _terminalLogs.value = emptyList()
                }
                cmd == "/memories" -> {
                    val count = repo.getRecentMemories(100).size
                    appendTerminal(cmd, "Yaadein holds $count verified memories in Room storage.")
                }
                cmd == "/rules" -> {
                    val rules = repo.getActiveRules()
                    val text = if (rules.isEmpty()) "No active Maya Rules."
                    else rules.joinToString("\n") { "• ${it.title}: ${it.ruleText}" }
                    appendTerminal(cmd, text)
                }
                else -> {
                    _isToolLoading.value = true
                    try {
                        val cfg = prefs.settingsFlow.first()
                        val reply = ai.generateSingleResponse(
                            primaryModelName = cfg.primaryModelName,
                            preferLowLatency = cfg.thinkingLowLatency,
                            systemContext = "You are Maya Terminal CLI assistant. Output concise monospace-friendly answers.",
                            prompt = cmd
                        )
                        appendTerminal(cmd, reply.ifBlank { "(empty output)" })
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        appendTerminal(cmd, "Error: ${e.localizedMessage}", isError = true)
                    } finally {
                        _isToolLoading.value = false
                    }
                }
            }
        }
    }

    private fun appendTerminal(command: String, output: String, isError: Boolean = false) {
        _terminalLogs.value = _terminalLogs.value + TerminalEntry(command, output, isError)
    }

    fun clearToolOutput() {
        _toolOutput.value = null
        _toolError.value = null
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WorkspaceViewModel(container) as T
        }
    }
}
