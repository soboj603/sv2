package com.example.automation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import com.example.data.local.LearnedTaskEntity
import com.example.ui.MayaRoutes

sealed interface AutomationProposal {
    val title: String
    val summary: String
    val requiresConfirmation: Boolean

    data class NavigateRoute(
        override val title: String,
        override val summary: String,
        val route: String,
        override val requiresConfirmation: Boolean = false
    ) : AutomationProposal

    data class OpenExternalIntent(
        override val title: String,
        override val summary: String,
        val action: String,
        val dataUri: String? = null,
        override val requiresConfirmation: Boolean = true
    ) : AutomationProposal

    data class ExecuteWorkflow(
        override val title: String,
        override val summary: String,
        val task: LearnedTaskEntity,
        override val requiresConfirmation: Boolean = true
    ) : AutomationProposal
}

data class SupportedAppAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val proposal: AutomationProposal
)

object MayaAutomationEngine {

    val quickSupportedActions: List<SupportedAppAction> = listOf(
        SupportedAppAction(
            id = "nav_scan",
            title = "Maya Vision Scan",
            subtitle = "Open Camera OCR & QR/Barcode scanner",
            proposal = AutomationProposal.NavigateRoute(
                title = "Open Vision Scan",
                summary = "Navigate to Maya's CameraX & OCR scanning workspace.",
                route = MayaRoutes.SCAN
            )
        ),
        SupportedAppAction(
            id = "nav_docs",
            title = "Documents Workspace",
            subtitle = "Draft and summarize notes locally",
            proposal = AutomationProposal.NavigateRoute(
                title = "Open Documents",
                summary = "Navigate to Maya Documents.",
                route = MayaRoutes.DOCUMENTS
            )
        ),
        SupportedAppAction(
            id = "ext_alarms",
            title = "Device Clock & Alarms",
            subtitle = "Launch Android Clock (asks confirmation)",
            proposal = AutomationProposal.OpenExternalIntent(
                title = "Open Device Clock / Alarms",
                summary = "Launch the system Clock & Alarms app outside Maya.",
                action = AlarmClock.ACTION_SHOW_ALARMS
            )
        ),
        SupportedAppAction(
            id = "ext_calendar",
            title = "Device Calendar",
            subtitle = "Open Android Calendar (asks confirmation)",
            proposal = AutomationProposal.OpenExternalIntent(
                title = "Open Device Calendar",
                summary = "Launch your system Calendar app outside Maya.",
                action = Intent.ACTION_VIEW,
                dataUri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build().toString()
            )
        )
    )

    fun detectAutomationProposal(
        rawInput: String,
        learnedTasks: List<LearnedTaskEntity>
    ): AutomationProposal? {
        val text = rawInput.trim()
        if (text.isEmpty()) return null
        val lower = text.lowercase()

        // 1. Learned workflow trigger matching
        val matchedTask = learnedTasks.firstOrNull { task ->
            task.triggerPhrase.isNotBlank() &&
                lower.contains(task.triggerPhrase.trim().lowercase())
        }
        if (matchedTask != null) {
            return AutomationProposal.ExecuteWorkflow(
                title = "Run Workflow: ${matchedTask.title}",
                summary = matchedTask.description.ifBlank { "Trigger phrase matched: ${matchedTask.triggerPhrase}" },
                task = matchedTask,
                requiresConfirmation = true
            )
        }

        // 2. Supported external Android app intents (explicit user confirmation required)
        when {
            lower.contains("open alarm") || lower.contains("open clock") || lower.contains("show alarms") -> {
                return AutomationProposal.OpenExternalIntent(
                    title = "Open Device Alarms",
                    summary = "Maya can open your device Clock & Alarms app. Confirm to proceed.",
                    action = AlarmClock.ACTION_SHOW_ALARMS
                )
            }
            lower.contains("open calendar") || lower.contains("show calendar") -> {
                return AutomationProposal.OpenExternalIntent(
                    title = "Open Device Calendar",
                    summary = "Maya can open your device Calendar app. Confirm to proceed.",
                    action = Intent.ACTION_VIEW,
                    dataUri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build().toString()
                )
            }
            lower.startsWith("search web ") || lower.startsWith("google ") -> {
                val query = text.substringAfter(' ').trim()
                if (query.isNotEmpty()) {
                    return AutomationProposal.OpenExternalIntent(
                        title = "Open Web Search",
                        summary = "Open your browser to search for \"$query\"?",
                        action = Intent.ACTION_VIEW,
                        dataUri = "https://www.google.com/search?q=${Uri.encode(query)}"
                    )
                }
            }
            lower.contains("open dialer") || lower.contains("open phone app") -> {
                return AutomationProposal.OpenExternalIntent(
                    title = "Open Phone Dialer",
                    summary = "Launch the system Phone dialer app?",
                    action = Intent.ACTION_DIAL
                )
            }
        }

        // 3. Supported internal Maya navigation commands
        val routeMatch: Pair<String, String>? = when {
            lower == "open scan" || lower == "start scan" || lower == "scan kholo" ->
                MayaRoutes.SCAN to "Vision Scan"
            lower == "open yaadein" || lower == "open memories" || lower == "yaadein kholo" ->
                MayaRoutes.YAADEIN to "Yaadein Memory"
            lower == "open settings" || lower == "settings kholo" ->
                MayaRoutes.SETTINGS to "Settings"
            lower == "open advanced settings" ->
                MayaRoutes.ADVANCED_SETTINGS to "Advanced Settings"
            lower == "open character management" ->
                MayaRoutes.CHARACTER_MANAGEMENT to "Character Management"
            lower == "open api management" ->
                MayaRoutes.API_MANAGEMENT to "API Management"
            lower == "open documents" ->
                MayaRoutes.DOCUMENTS to "Documents"
            lower == "open terminal" ->
                MayaRoutes.TERMINAL to "Maya Terminal"
            lower == "open rules" || lower == "open maya rules" ->
                MayaRoutes.MAYA_RULES to "Maya Rules"
            lower == "open chat" ->
                MayaRoutes.CHAT to "Maya Chat"
            else -> null
        }

        return routeMatch?.let { (route, label) ->
            AutomationProposal.NavigateRoute(
                title = "Open $label",
                summary = "Switch to Maya's $label screen.",
                route = route,
                requiresConfirmation = false
            )
        }
    }

    fun executeExternalIntent(
        context: Context,
        proposal: AutomationProposal.OpenExternalIntent
    ): Result<String> {
        return try {
            val intent = Intent(proposal.action).apply {
                if (!proposal.dataUri.isNullOrBlank()) {
                    data = Uri.parse(proposal.dataUri)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) == null) {
                Result.failure(IllegalStateException("No compatible application installed for ${proposal.title}."))
            } else {
                context.startActivity(intent)
                Result.success("Opened ${proposal.title}.")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
