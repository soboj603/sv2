package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.AssistantLanguage
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MayaRuleEntity
import com.example.data.local.MemoryEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

enum class ScanMode(val label: String) {
    SMART_VISION("Smart Scan"),
    BARCODE_QR("Barcode / QR"),
    DOCUMENT_OCR("Document OCR")
}

data class ScanAnalysisResult(
    val detectedType: String,
    val language: String,
    val extractedText: String,
    val barcodeValue: String,
    val summary: String,
    val keyInsights: List<String>
)

data class MemoryExtractionCandidate(
    val shouldSave: Boolean,
    val category: String,
    val title: String,
    val content: String,
    val tags: String
)

class MayaAiService {

    companion object {
        private const val TAG = "MayaAiService"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }

    private fun resolveThinkingLevel(modelName: String, preferLowLatency: Boolean): ThinkingLevel {
        return when (modelName) {
            "gemini-3.5-flash-lite" -> ThinkingLevel.MINIMAL
            "gemini-4-hydrogen", "gemini-3.8-flash", "gemini-4-argon" ->
                if (preferLowLatency) ThinkingLevel.LOW else ThinkingLevel.MEDIUM
            else -> ThinkingLevel.LOW
        }
    }

    private fun createTextModel(
        modelName: String,
        preferLowLatency: Boolean,
        systemInstructionText: String? = null
    ): GenerativeModel {
        val level = resolveThinkingLevel(modelName, preferLowLatency)
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemInstructionText?.let { text ->
                content { text(text) }
            }
        )
    }

    private val scanSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "detectedType" to Schema.string(description = "QR Code, Barcode, Document, Receipt, Handwritten Note, Product, Code, Scene, or Signage"),
                "language" to Schema.string(description = "Primary detected language e.g. Bengali, English, Bilingual, or Code"),
                "extractedText" to Schema.string(description = "Accurate verbatim OCR text found in the image, or empty if none"),
                "barcodeValue" to Schema.string(description = "Exact decoded QR code URL/text or barcode digits/payload if visible, else empty string"),
                "summary" to Schema.string(description = "Clear helpful explanation and AI understanding of the image"),
                "keyInsights" to Schema.array(
                    items = Schema.string(),
                    description = "2 to 4 concise actionable points"
                )
            )
        )
    }

    private val memoryExtractionSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "shouldSave" to Schema.boolean(description = "True only if the user explicitly stated a personal fact, preference, or standing instruction worth remembering long-term"),
                "category" to Schema.enumeration(
                    values = listOf("PERSONAL", "INSTRUCTION", "PREFERENCE", "CONVERSATION"),
                    description = "Best matching memory category"
                ),
                "title" to Schema.string(description = "Short 2-5 word memory title"),
                "content" to Schema.string(description = "Concise factual statement to remember"),
                "tags" to Schema.string(description = "Comma-separated keywords")
            )
        )
    }

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryScanModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, scanSchema)
    }

    private val fallbackScanModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, scanSchema)
    }

    private val primaryMemoryModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, memoryExtractionSchema)
    }

    private val fallbackMemoryModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, memoryExtractionSchema)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun detectLanguageCode(text: String, preferred: AssistantLanguage): String {
        val hasBengaliScript = text.any { it in '\u0980'..'\u09FF' }
        if (hasBengaliScript) return "bn"
        return when (preferred) {
            AssistantLanguage.BENGALI -> {
                // If user writes clearly in ASCII English sentences (>2 words), respect auto-switch while keeping Maya fluent in both
                val asciiLetters = text.count { it in 'a'..'z' || it in 'A'..'Z' }
                if (asciiLetters >= 12 && text.trim().contains(' ')) "en" else "bn"
            }
            AssistantLanguage.ENGLISH -> "en"
            AssistantLanguage.AUTO -> if (hasBengaliScript) "bn" else "en"
        }
    }

    private fun buildSystemPrompt(
        language: AssistantLanguage,
        detectedUserLang: String,
        memories: List<MemoryEntity>,
        rules: List<MayaRuleEntity>
    ): String {
        val langDirective = when {
            language == AssistantLanguage.BENGALI && detectedUserLang == "bn" ->
                "Respond naturally in warm, articulate Bengali (বাংলা). Keep technical terms clear."
            language == AssistantLanguage.ENGLISH ->
                "Respond clearly and warmly in English."
            else ->
                "Automatically match the user's language (Bengali বাংলা or English). Default to Bengali if ambiguous."
        }

        val rulesBlock = if (rules.isNotEmpty()) {
            "\nActive User Rules (must follow):\n" + rules.joinToString("\n") { "- ${it.title}: ${it.ruleText}" }
        } else ""

        val memoryBlock = if (memories.isNotEmpty()) {
            "\nVerified Yaadein Memories (use only facts actually stored here):\n" +
                memories.take(12).joinToString("\n") { "- [${it.category}] ${it.title}: ${it.content}" }
        } else ""

        return """
            You are Maya, a refined, helpful 3D AI companion on Android.
            $langDirective
            Be concise, friendly, accurate, and grounded. Never fabricate memories or claim to have completed real-world actions you did not execute.
            $rulesBlock
            $memoryBlock
        """.trimIndent()
    }

    fun streamConversationReply(
        primaryModelName: String,
        preferLowLatency: Boolean,
        language: AssistantLanguage,
        history: List<ChatMessageEntity>,
        userMessage: String,
        memories: List<MemoryEntity>,
        rules: List<MayaRuleEntity>
    ): Flow<String> = flow {
        val detectedLang = detectLanguageCode(userMessage, language)
        val sysPrompt = buildSystemPrompt(language, detectedLang, memories, rules)
        val primary = createTextModel(primaryModelName, preferLowLatency, sysPrompt)
        val fallback = createTextModel(FALLBACK_MODEL, true, sysPrompt)

        val chatHistory: List<Content> = history.takeLast(12).map { msg ->
            content(role = if (msg.role == "user") "user" else "model") {
                text(msg.text)
            }
        }

        val fullBuffer = StringBuilder()
        runWithFallback(primary, fallback) { model ->
            fullBuffer.clear()
            val chat = model.startChat(history = chatHistory)
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    fullBuffer.append(delta)
                    emit(fullBuffer.toString())
                }
            }
        }
    }

    suspend fun generateSingleResponse(
        primaryModelName: String,
        preferLowLatency: Boolean,
        systemContext: String,
        prompt: String
    ): String {
        val primary = createTextModel(primaryModelName, preferLowLatency, systemContext)
        val fallback = createTextModel(FALLBACK_MODEL, true, systemContext)

        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString().trim()
        }
    }

    suspend fun analyzeScannedImage(
        bitmap: Bitmap,
        userQuestion: String?,
        scanMode: ScanMode = ScanMode.SMART_VISION
    ): ScanAnalysisResult {
        val modePrompt = when (scanMode) {
            ScanMode.BARCODE_QR ->
                "Inspect this image for any QR code, 2D matrix code, or barcode. Decode/read its exact payload/URL/digits into barcodeValue, classify detectedType as QR Code or Barcode, extract any printed text, and summarize what it points to."
            ScanMode.DOCUMENT_OCR ->
                "Perform high-accuracy verbatim OCR text recognition (preserving Bengali বাংলা and English text structure), classify detectedType, extract barcodeValue if any, and provide a structured summary and key takeaways."
            ScanMode.SMART_VISION ->
                "Analyze this image, perform complete OCR text extraction (preserve Bengali and English text accurately), extract any QR/barcode value if visible into barcodeValue, classify the content type, and provide a concise helpful summary and key insights."
        }
        val promptText = if (userQuestion.isNullOrBlank()) {
            modePrompt
        } else {
            "$modePrompt Also answer the user's question: $userQuestion"
        }

        val prompt = content {
            image(bitmap)
            text(promptText)
        }

        val jsonString = runWithFallback(primaryScanModel, fallbackScanModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonString)
        val insightsArr = json.optJSONArray("keyInsights")
        val insights = if (insightsArr != null) {
            (0 until insightsArr.length()).mapNotNull { idx ->
                insightsArr.optString(idx).takeIf { it.isNotBlank() }
            }
        } else {
            emptyList()
        }

        return ScanAnalysisResult(
            detectedType = json.optString("detectedType", "Image"),
            language = json.optString("language", "Detected"),
            extractedText = json.optString("extractedText", ""),
            barcodeValue = json.optString("barcodeValue", "").trim(),
            summary = json.optString("summary", "Analysis complete."),
            keyInsights = insights
        )
    }

    suspend fun extractMemoryCandidate(
        userMessage: String,
        assistantReply: String
    ): MemoryExtractionCandidate? {
        if (userMessage.length < 8) return null
        val prompt = """
            Analyze this single exchange and decide if the user revealed a durable personal detail, preference, or standing instruction worth storing in long-term AI memory (Yaadein).
            Do not invent details. Only set shouldSave=true when clearly stated by the user.
            User: $userMessage
            Assistant: $assistantReply
        """.trimIndent()

        return try {
            val jsonString = runWithFallback(primaryMemoryModel, fallbackMemoryModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) return null
            val json = JSONObject(jsonString)
            if (!json.optBoolean("shouldSave", false)) return null
            val title = json.optString("title", "").trim()
            val content = json.optString("content", "").trim()
            if (title.isEmpty() || content.isEmpty()) return null
            MemoryExtractionCandidate(
                shouldSave = true,
                category = json.optString("category", "CONVERSATION"),
                title = title,
                content = content,
                tags = json.optString("tags", "")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Memory extraction skipped: ${e.message}")
            null
        }
    }
}
