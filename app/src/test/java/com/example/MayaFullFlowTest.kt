package com.example

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.automation.AutomationProposal
import com.example.automation.MayaAutomationEngine
import com.example.character.CharacterAnimationState
import com.example.character.CharacterRegistry
import com.example.data.local.AssistantLanguage
import com.example.data.local.AssistantMood
import com.example.data.local.ChatMessageEntity
import com.example.data.local.LearnedTaskEntity
import com.example.data.local.MayaDatabase
import com.example.data.local.MayaRuleEntity
import com.example.data.local.MayaSettingsState
import com.example.data.local.MemoryCategory
import com.example.data.local.MemoryEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.VoiceGender
import com.example.ui.AiChatUiState
import com.example.ui.MayaRoutes
import com.example.ui.screens.ChatScreen
import com.example.ui.theme.MayaTheme
import com.example.ui.theme.MayaThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MayaFullFlowUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetDefaultPreferences() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.setLanguage(AssistantLanguage.BENGALI)
            repo.setMood(AssistantMood.HAPPY)
            repo.setThemeMode(MayaThemeMode.PEARL_WHITE)
        }
    }

    @Test
    fun homeMoodCard_cyclesMoodAcrossAllStates() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Happy").assertIsDisplayed()

        composeRule.onNodeWithTag("home_mood_card").performClick()
        composeRule.waitUntil(3000) {
            composeRule.onAllNodesWithText("Focused").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Focused").assertIsDisplayed()

        composeRule.onNodeWithTag("home_mood_card").performClick()
        composeRule.waitUntil(3000) {
            composeRule.onAllNodesWithText("Calm").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Calm").assertIsDisplayed()

        composeRule.onNodeWithTag("home_mood_card").performClick()
        composeRule.waitUntil(3000) {
            composeRule.onAllNodesWithText("Curious").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Curious").assertIsDisplayed()
    }

    @Test
    fun bottomNavigation_visitsScanYaadeinAndChat_andTriggersConfirmationDialog() {
        composeRule.waitForIdle()

        // Scan tab + scan mode chips (Smart Scan, Barcode / QR, Document OCR)
        composeRule.onNodeWithTag("nav_scan").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Maya Vision Scan").assertIsDisplayed()
        composeRule.onNodeWithTag("scan_mode_barcode_qr").performClick()
        composeRule.onNodeWithTag("scan_mode_document_ocr").performClick()
        composeRule.onNodeWithTag("scan_mode_smart_vision").performClick()

        // Yaadein tab -> Learned Tasks -> Supported System Action requires explicit confirmation
        composeRule.onNodeWithTag("nav_yaadein").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Yaadein • AI Memory").assertIsDisplayed()

        composeRule.onNodeWithText("Learned Tasks").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("yaadein_list").performScrollToNode(hasTestTag("automation_action_ext_alarms"))
        composeRule.onNodeWithTag("automation_action_ext_alarms").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Open Device Clock / Alarms").assertIsDisplayed()
        composeRule.onNodeWithText("Confirm").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        // Chat tab -> attachment icon visible + language cycle BN -> EN
        composeRule.onNodeWithTag("nav_chat").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Maya Chat").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_attach_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_language_toggle").performClick()
        composeRule.waitUntil(3000) {
            composeRule.onAllNodesWithText("EN").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("EN").assertIsDisplayed()

        // Return Home
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_3d_character").assertIsDisplayed()
    }

    @Test
    fun sidebarDrawer_navigatesToSettingsAdvancedAndCharacterManagement() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_menu_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sidebar_search_input").performTextInput("Settings")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sidebar_item_settings").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_advanced_button"))
        composeRule.onNodeWithTag("settings_advanced_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("adv_character_management_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Release v1.0 must only contain ONE implemented character (Maya)
        composeRule.onNodeWithText("Character Management").assertIsDisplayed()
        composeRule.onNodeWithText("Maya (Default • Active)").assertIsDisplayed()
        assertEquals(1, CharacterRegistry.getInstalledCharacters().size)

        // Interactive character expression selector
        composeRule.onNodeWithText("Listening").performClick()
        composeRule.onNodeWithText("Speaking").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun settings_switchesBetweenPearlWhiteAndMidnightBlue_withoutLosingNavigationState() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sidebar_search_input").performTextInput("Settings")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sidebar_item_settings").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("theme_option_midnight_blue"))
        composeRule.onNodeWithTag("theme_option_midnight_blue").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Remains on Settings screen (no screen reload / lost navigation)
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("theme_option_pearl_white"))
        composeRule.onNodeWithTag("theme_option_pearl_white").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_option_pearl_white").assertIsDisplayed()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MayaChatRetryUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun chatErrorBanner_showsRetryButton_andInvokesCallback() {
        var retried = false
        val uiState = mutableStateOf<AiChatUiState>(
            AiChatUiState.Error("Temporary network hiccup", canRetry = true)
        )

        composeRule.setContent {
            MayaTheme {
                ChatScreen(
                    messages = emptyList(),
                    chatUiState = uiState.value,
                    settings = MayaSettingsState(),
                    characterState = CharacterAnimationState.IDLE,
                    speechEnergy = 0f,
                    isListening = false,
                    isSpeaking = false,
                    onSendMessage = {},
                    onRetryLastMessage = { retried = true },
                    onSpeakMessage = {},
                    onSaveMessageToMemory = { _, _ -> },
                    onStartVoiceInput = {},
                    onStopVoiceInput = {},
                    onStopSpeaking = {},
                    onToggleAutoSpeak = {},
                    onCycleLanguage = {},
                    onClearChat = {}
                )
            }
        }

        composeRule.onNodeWithText("Temporary network hiccup").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_retry_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("chat_attach_button").assertIsDisplayed()
        assertTrue(retried)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MayaCoreSystemsTest {

    @Test
    fun themeSystem_hasExactlyTwoBuiltInThemes_withPearlWhiteDefaultAndPersistence() = runTest {
        assertEquals(2, MayaThemeMode.entries.size)
        assertEquals(MayaThemeMode.PEARL_WHITE, MayaThemeMode.entries[0])
        assertEquals(MayaThemeMode.MIDNIGHT_BLUE, MayaThemeMode.entries[1])
        assertEquals(MayaThemeMode.PEARL_WHITE, MayaSettingsState().themeMode)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        try {
            repo.setThemeMode(MayaThemeMode.MIDNIGHT_BLUE)
            assertEquals(MayaThemeMode.MIDNIGHT_BLUE, PreferencesRepository(context).settingsFlow.first().themeMode)

            repo.setThemeMode(MayaThemeMode.PEARL_WHITE)
            assertEquals(MayaThemeMode.PEARL_WHITE, PreferencesRepository(context).settingsFlow.first().themeMode)
        } finally {
            repo.setThemeMode(MayaThemeMode.PEARL_WHITE)
        }
    }

    @Test
    fun preferencesRepository_persistsVoiceSpeechAndDeveloperSettings() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        try {
            repo.setLanguage(AssistantLanguage.ENGLISH)
            repo.setMood(AssistantMood.FOCUSED)
            repo.setVoiceConfig(VoiceGender.MALE, pitch = 0.92f, speed = 1.15f, autoSpeak = false)
            repo.setSpeechProcessingConfig(
                noiseSuppression = false,
                echoCancellation = true,
                vadSensitivity = 0.85f,
                autoLanguageSwitch = false
            )
            repo.setDeveloperAndAutomation(devOverlay = true, autoRun = true)

            val reloaded = PreferencesRepository(context).settingsFlow.first()
            assertEquals(AssistantLanguage.ENGLISH, reloaded.language)
            assertEquals(AssistantMood.FOCUSED, reloaded.currentMood)
            assertEquals(VoiceGender.MALE, reloaded.voiceGender)
            assertEquals(0.92f, reloaded.voicePitch, 0.01f)
            assertEquals(1.15f, reloaded.voiceSpeed, 0.01f)
            assertEquals(false, reloaded.autoSpeakReplies)
            assertEquals(false, reloaded.noiseSuppressionEnabled)
            assertEquals(true, reloaded.echoCancellationEnabled)
            assertEquals(0.85f, reloaded.vadSensitivity, 0.01f)
            assertEquals(false, reloaded.autoLanguageSwitch)
            assertEquals(true, reloaded.developerDebugOverlay)
            assertEquals(true, reloaded.automationAutoRun)
        } finally {
            repo.setLanguage(AssistantLanguage.BENGALI)
            repo.setMood(AssistantMood.HAPPY)
            repo.setVoiceConfig(VoiceGender.FEMALE, pitch = 1.04f, speed = 1.0f, autoSpeak = true)
            repo.setSpeechProcessingConfig(
                noiseSuppression = true,
                echoCancellation = true,
                vadSensitivity = 0.6f,
                autoLanguageSwitch = true
            )
            repo.setDeveloperAndAutomation(devOverlay = false, autoRun = false)
        }
    }

    @Test
    fun mayaDatabase_persistsMemoriesChatRulesAndLearnedTasks() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MayaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.memoryDao().insert(
                MemoryEntity(
                    category = MemoryCategory.PERSONAL.label,
                    title = "Favorite Language",
                    content = "Prefers Bengali and English answers"
                )
            )
            db.chatMessageDao().insert(
                ChatMessageEntity(role = "user", text = "Kemon acho Maya?", languageCode = "bn")
            )
            db.mayaRuleDao().insert(
                MayaRuleEntity(title = "Concise Tone", ruleText = "Keep replies brief", isEnabled = true)
            )
            db.learnedTaskDao().insert(
                LearnedTaskEntity(
                    title = "Daily Recap",
                    description = "Summarize tasks",
                    triggerPhrase = "daily recap",
                    workflowPrompt = "Give my recap"
                )
            )

            assertEquals(1, db.memoryDao().getRecentMemories().size)
            assertEquals(1, db.chatMessageDao().observeSession().first().size)
            assertEquals(1, db.mayaRuleDao().getActiveRules().size)
            assertEquals(1, db.learnedTaskDao().observeAll().first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun automationEngine_detectsSafeRoutesAndConfirmationGatedIntents() {
        val tasks = listOf(
            LearnedTaskEntity(
                id = 1L,
                title = "Morning Brief",
                description = "Summarize weather and priorities",
                triggerPhrase = "morning brief",
                workflowPrompt = "Give morning brief"
            )
        )

        val workflow = MayaAutomationEngine.detectAutomationProposal("Run my morning brief please", tasks)
        assertTrue(workflow is AutomationProposal.ExecuteWorkflow)
        assertTrue(workflow?.requiresConfirmation == true)

        val alarm = MayaAutomationEngine.detectAutomationProposal("open alarms", tasks)
        assertTrue(alarm is AutomationProposal.OpenExternalIntent)
        assertTrue(alarm?.requiresConfirmation == true)

        val scanNav = MayaAutomationEngine.detectAutomationProposal("open scan", tasks)
        assertTrue(scanNav is AutomationProposal.NavigateRoute)
        assertEquals(MayaRoutes.SCAN, (scanNav as AutomationProposal.NavigateRoute).route)
    }

    @Test
    fun characterRegistry_containsOnlySingleMayaCharacter() {
        val characters = CharacterRegistry.getInstalledCharacters()
        assertEquals(1, characters.size)
        val maya = characters.first()
        assertNotNull(maya)
        assertEquals(CharacterRegistry.MAYA_CHARACTER_ID, maya.id)
        assertEquals("Maya", maya.name)
        assertEquals("Female", maya.gender)
        assertTrue(maya.isBuiltIn && maya.isDefault && maya.isEnabled)
    }
}
