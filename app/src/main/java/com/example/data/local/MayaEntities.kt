package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MemoryCategory(val label: String) {
    PERSONAL("Personal Info"),
    CONVERSATION("Conversation"),
    INSTRUCTION("Saved Instruction"),
    PREFERENCE("Preference")
}

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val title: String,
    val content: String,
    val tags: String = "",
    val isPinned: Boolean = false,
    val source: String = "manual",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "learned_tasks")
data class LearnedTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val triggerPhrase: String,
    val workflowPrompt: String,
    val category: String = "Workflow",
    val runCount: Int = 0,
    val lastRunAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "task_history")
data class TaskHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val taskTitle: String,
    val inputSummary: String,
    val outputSummary: String,
    val status: String = "SUCCESS",
    val executedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String = "default",
    val role: String, // "user" or "model"
    val text: String,
    val languageCode: String = "bn",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val imageUri: String,
    val detectedType: String,
    val language: String,
    val extractedText: String,
    val aiSummary: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "maya_rules")
data class MayaRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val ruleText: String,
    val isEnabled: Boolean = true,
    val priority: Int = 1,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "document_notes")
data class DocumentNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val summary: String,
    val docType: String = "Note",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val type: String = "SYSTEM",
    val isRead: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
