package com.example.data

import com.example.data.local.ChatMessageEntity
import com.example.data.local.DocumentNoteEntity
import com.example.data.local.LearnedTaskEntity
import com.example.data.local.MayaDatabase
import com.example.data.local.MayaRuleEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.NotificationItemEntity
import com.example.data.local.ScanHistoryEntity
import com.example.data.local.TaskHistoryEntity
import kotlinx.coroutines.flow.Flow

class MayaRepository(private val db: MayaDatabase) {

    // Yaadein Memories
    fun observeMemories(query: String = ""): Flow<List<MemoryEntity>> {
        return if (query.isBlank()) db.memoryDao().observeAll()
        else db.memoryDao().search(query.trim())
    }

    suspend fun getRecentMemories(limit: Int = 20): List<MemoryEntity> =
        db.memoryDao().getRecentMemories(limit)

    suspend fun saveMemory(memory: MemoryEntity): Long = db.memoryDao().insert(memory)

    suspend fun updateMemory(memory: MemoryEntity) = db.memoryDao().update(memory)

    suspend fun deleteMemory(id: Long) = db.memoryDao().deleteById(id)

    suspend fun clearAllMemories() = db.memoryDao().deleteAll()

    // Learned Tasks & Task History
    fun observeLearnedTasks(): Flow<List<LearnedTaskEntity>> = db.learnedTaskDao().observeAll()

    fun observeTaskHistory(): Flow<List<TaskHistoryEntity>> = db.taskHistoryDao().observeRecent()

    suspend fun saveLearnedTask(task: LearnedTaskEntity): Long = db.learnedTaskDao().insert(task)

    suspend fun updateLearnedTask(task: LearnedTaskEntity) = db.learnedTaskDao().update(task)

    suspend fun deleteLearnedTask(id: Long) = db.learnedTaskDao().deleteById(id)

    suspend fun logTaskExecution(entry: TaskHistoryEntity): Long = db.taskHistoryDao().insert(entry)

    suspend fun clearTaskHistory() = db.taskHistoryDao().clearAll()

    // Chat Messages
    fun observeChatMessages(sessionId: String = "default"): Flow<List<ChatMessageEntity>> =
        db.chatMessageDao().observeSession(sessionId)

    suspend fun getRecentChatHistory(sessionId: String = "default", limit: Int = 16): List<ChatMessageEntity> =
        db.chatMessageDao().getRecentMessages(sessionId, limit).reversed()

    suspend fun addChatMessage(message: ChatMessageEntity): Long = db.chatMessageDao().insert(message)

    suspend fun clearChat(sessionId: String = "default") = db.chatMessageDao().clearSession(sessionId)

    // Scan History
    fun observeScans(): Flow<List<ScanHistoryEntity>> = db.scanHistoryDao().observeAll()

    suspend fun saveScan(scan: ScanHistoryEntity): Long = db.scanHistoryDao().insert(scan)

    suspend fun deleteScan(id: Long) = db.scanHistoryDao().deleteById(id)

    // Maya Rules
    fun observeRules(): Flow<List<MayaRuleEntity>> = db.mayaRuleDao().observeAll()

    suspend fun getActiveRules(): List<MayaRuleEntity> = db.mayaRuleDao().getActiveRules()

    suspend fun saveRule(rule: MayaRuleEntity): Long = db.mayaRuleDao().insert(rule)

    suspend fun updateRule(rule: MayaRuleEntity) = db.mayaRuleDao().update(rule)

    suspend fun deleteRule(id: Long) = db.mayaRuleDao().deleteById(id)

    // Documents & Drafts
    fun observeDocuments(): Flow<List<DocumentNoteEntity>> = db.documentNoteDao().observeAll()

    suspend fun saveDocument(doc: DocumentNoteEntity): Long = db.documentNoteDao().insert(doc)

    suspend fun deleteDocument(id: Long) = db.documentNoteDao().deleteById(id)

    // Notifications
    fun observeNotifications(): Flow<List<NotificationItemEntity>> = db.notificationDao().observeAll()

    fun observeUnreadNotificationCount(): Flow<Int> = db.notificationDao().observeUnreadCount()

    suspend fun addNotification(item: NotificationItemEntity): Long = db.notificationDao().insert(item)

    suspend fun markNotificationRead(id: Long) = db.notificationDao().markRead(id)

    suspend fun markAllNotificationsRead() = db.notificationDao().markAllRead()

    suspend fun clearNotifications() = db.notificationDao().clearAll()

    suspend fun seedInitialDataIfEmpty() {
        if (db.learnedTaskDao().count() == 0) {
            db.learnedTaskDao().insert(
                LearnedTaskEntity(
                    title = "Morning Brief (সকালের ব্রিফিং)",
                    description = "Summarizes today's focus, saved preferences, and weather context.",
                    triggerPhrase = "সকালের ব্রিফিং দাও",
                    workflowPrompt = "Give me a crisp, motivating morning briefing based on my saved Yaadein memories and today's priorities.",
                    category = "Daily Routine"
                )
            )
            db.learnedTaskDao().insert(
                LearnedTaskEntity(
                    title = "Bilingual Translator (BN ↔ EN)",
                    description = "Translates any saved note or quick phrase fluently between Bengali and English.",
                    triggerPhrase = "অনুবাদ করো",
                    workflowPrompt = "Ask what text I want translated or translate my most recent saved context cleanly between Bengali and English with natural phrasing.",
                    category = "Language"
                )
            )
            db.learnedTaskDao().insert(
                LearnedTaskEntity(
                    title = "Study & Action Planner",
                    description = "Turns a goal into a 3-step focused study or work checklist.",
                    triggerPhrase = "প্ল্যান বানাও",
                    workflowPrompt = "Create a concise 3-step actionable plan for my highest-priority goal using my stored preferences.",
                    category = "Productivity"
                )
            )
        }
        if (db.notificationDao().count() == 0) {
            db.notificationDao().insert(
                NotificationItemEntity(
                    title = "নমস্কার! Maya প্রস্তুত",
                    body = "Maya 3D Assistant is ready in Bengali & English. Tap the central microphone to speak or open Yaadein to manage saved memories.",
                    type = "WELCOME",
                    isRead = false
                )
            )
        }
    }
}
