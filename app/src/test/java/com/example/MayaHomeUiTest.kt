package com.example

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ui.MicVoiceUiState
import com.example.ui.components.MayaBottomBar
import com.example.ui.theme.MayaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MayaHomeUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeScreen_displaysAllRequiredElements_andNoLicenseBanner() {
        composeRule.waitForIdle()

        // 1. Header, 3D Character, Weather/Date/Mood cards, Chat Input, and 5-tab Bottom Bar
        composeRule.onNodeWithTag("home_menu_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_title").assertIsDisplayed().assertTextEquals("Maya")
        composeRule.onNodeWithTag("home_notifications_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_3d_character").assertIsDisplayed()
        composeRule.onNodeWithTag("home_weather_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_date_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_mood_card").assertIsDisplayed()

        // Restored Chat Input Box
        composeRule.onNodeWithTag("home_chat_input_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("home_attach_button").assertIsDisplayed()
        composeRule.onNodeWithText("Maya se kuch bhi poochho...").assertIsDisplayed()
        composeRule.onNodeWithTag("home_send_button").assertIsDisplayed()

        // Permanent 5-position Bottom Navigation
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_scan").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_voice_mic").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_yaadein").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_chat").assertIsDisplayed()

        // Free Mode / License banner is completely removed
        assertEquals(0, composeRule.onAllNodesWithTag("home_license_card").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("home_activate_button").fetchSemanticsNodes().size)
    }

    @Test
    fun clickingMicrophone_keepsHomeScreenCardsAndBottomBarVisible() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
        composeRule.waitForIdle()

        // 2. Click central microphone
        composeRule.onNodeWithTag("nav_voice_mic").performClick()
        composeRule.waitForIdle()

        // 3 & 4. Confirm Home Screen character, Weather/Date/Mood cards, Chat input, and Bottom Nav remain visible
        composeRule.onNodeWithTag("home_3d_character").assertIsDisplayed()
        composeRule.onNodeWithTag("home_weather_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_date_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_mood_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_chat_input_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_scan").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_voice_mic").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_yaadein").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_chat").assertIsDisplayed()
    }

    @Test
    fun homeChatInput_sendsMessageAndPreservesHome_thenOpensChatAndReturnsHome() {
        composeRule.waitForIdle()

        // 7 & 8. Type message in Home chat input and tap Send
        val sampleMessage = "Hello Maya test message"
        composeRule.onNodeWithTag("home_chat_input").performTextInput(sampleMessage)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_send_button").performClick()
        composeRule.waitForIdle()

        // Home screen remains visible after sending
        composeRule.onNodeWithTag("home_3d_character").assertIsDisplayed()
        composeRule.onNodeWithTag("home_chat_input_bar").assertIsDisplayed()

        // 9. Open Chat tab from bottom navigation and verify message was persisted/processed
        composeRule.onNodeWithTag("nav_chat").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Maya Chat").assertIsDisplayed()
        composeRule.onNodeWithText(sampleMessage).assertIsDisplayed()

        // 10. Return to Home and verify original layout is preserved
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_3d_character").assertIsDisplayed()
        composeRule.onNodeWithTag("home_weather_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_date_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_mood_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_chat_input_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_voice_mic").assertIsDisplayed()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MayaMicrophoneStateTest {

    @get:Rule
    val composeRule = androidx.compose.ui.test.junit4.createComposeRule()

    @Test
    fun centralMicrophone_rendersAllVoiceStates_andReturnsToIdle() {
        val stateHolder = androidx.compose.runtime.mutableStateOf(MicVoiceUiState.IDLE)
        composeRule.setContent {
            MayaTheme {
                MayaBottomBar(
                    currentRoute = com.example.ui.MayaRoutes.HOME,
                    micVoiceState = stateHolder.value,
                    onNavigate = {},
                    onVoiceClick = {}
                )
            }
        }

        composeRule.onNodeWithContentDescription("Voice input idle").assertIsDisplayed()

        stateHolder.value = MicVoiceUiState.LISTENING
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Listening to voice input").assertIsDisplayed()

        stateHolder.value = MicVoiceUiState.PROCESSING
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Processing voice request").assertIsDisplayed()

        stateHolder.value = MicVoiceUiState.SPEAKING
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Maya is speaking").assertIsDisplayed()

        stateHolder.value = MicVoiceUiState.IDLE
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Voice input idle").assertIsDisplayed()
    }
}
