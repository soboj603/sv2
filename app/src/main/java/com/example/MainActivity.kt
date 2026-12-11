package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.security.configureAppCheck
import com.example.data.local.AssistantLanguage
import com.example.di.AppContainer
import com.example.ui.AiChatUiState
import com.example.ui.MayaRoutes
import com.example.ui.MayaViewModel
import com.example.ui.WorkspaceViewModel
import com.example.ui.components.MayaBottomBar
import com.example.ui.components.MayaGradientBackground
import com.example.ui.components.MayaSidebarDrawer
import com.example.ui.screens.AboutMayaScreen
import com.example.ui.screens.AccessibilityScreen
import com.example.ui.screens.AdvancedSettingsScreen
import com.example.ui.screens.AiPromptWorkspaceScreen
import com.example.ui.screens.ApiManagementScreen
import com.example.ui.screens.CharacterManagementScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DocumentsWorkspaceScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MainSettingsScreen
import com.example.ui.screens.MayaRulesScreen
import com.example.ui.screens.MyPhotosWorkspaceScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PcPhoneSyncScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.TerminalWorkspaceScreen
import com.example.ui.screens.YaadeinScreen
import com.example.ui.theme.LocalMayaColors
import com.example.ui.theme.MayaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        val container = (application as MayaApplication).container

        setContent {
            MayaAppRoot(container = container)
        }
    }
}

@Composable
fun MayaAppRoot(container: AppContainer) {
    val mainViewModel: MayaViewModel = viewModel(factory = MayaViewModel.Factory(container))
    val workspaceViewModel: WorkspaceViewModel = viewModel(factory = WorkspaceViewModel.Factory(container))

    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val characterState by mainViewModel.characterState.collectAsStateWithLifecycle()
    val micVoiceState by mainViewModel.micVoiceUiState.collectAsStateWithLifecycle()
    val weatherState by mainViewModel.weatherState.collectAsStateWithLifecycle()
    val chatMessages by mainViewModel.chatMessages.collectAsStateWithLifecycle()
    val chatUiState by mainViewModel.chatUiState.collectAsStateWithLifecycle()
    val memories by mainViewModel.memories.collectAsStateWithLifecycle()
    val memoryQuery by mainViewModel.memoryQuery.collectAsStateWithLifecycle()
    val learnedTasks by mainViewModel.learnedTasks.collectAsStateWithLifecycle()
    val taskHistory by mainViewModel.taskHistory.collectAsStateWithLifecycle()
    val isTaskRunning by mainViewModel.isTaskRunning.collectAsStateWithLifecycle()
    val taskOutput by mainViewModel.taskExecutionOutput.collectAsStateWithLifecycle()
    val scanUiState by mainViewModel.scanUiState.collectAsStateWithLifecycle()
    val scanHistory by mainViewModel.scanHistory.collectAsStateWithLifecycle()
    val mayaRules by mainViewModel.mayaRules.collectAsStateWithLifecycle()
    val notifications by mainViewModel.notifications.collectAsStateWithLifecycle()
    val unreadCount by mainViewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val inPlaceVoiceError by mainViewModel.inPlaceVoiceError.collectAsStateWithLifecycle()
    val pendingAutomation by mainViewModel.pendingAutomation.collectAsStateWithLifecycle()
    val pendingNavigationRoute by mainViewModel.pendingNavigationRoute.collectAsStateWithLifecycle()

    val isListening by mainViewModel.voiceController.isListening.collectAsStateWithLifecycle()
    val isSpeaking by mainViewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()
    val speechEnergy by mainViewModel.voiceController.speechEnergy.collectAsStateWithLifecycle()
    val listeningEnergy by mainViewModel.voiceController.listeningEnergy.collectAsStateWithLifecycle()
    val voiceControllerError by mainViewModel.voiceController.voiceError.collectAsStateWithLifecycle()
    val voiceCapabilities by mainViewModel.voiceController.capabilities.collectAsStateWithLifecycle()

    val documents by workspaceViewModel.documents.collectAsStateWithLifecycle()
    val toolOutput by workspaceViewModel.toolOutput.collectAsStateWithLifecycle()
    val isToolLoading by workspaceViewModel.isToolLoading.collectAsStateWithLifecycle()
    val toolError by workspaceViewModel.toolError.collectAsStateWithLifecycle()
    val terminalLogs by workspaceViewModel.terminalLogs.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MayaRoutes.HOME

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            mainViewModel.startInPlaceVoiceListening()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Microphone permission is needed for voice input.")
            }
        }
    }

    val activeSnackbarError = inPlaceVoiceError ?: voiceControllerError
        ?: (chatUiState as? AiChatUiState.Error)?.takeIf { currentRoute == MayaRoutes.HOME }?.message

    LaunchedEffect(activeSnackbarError) {
        if (!activeSnackbarError.isNullOrBlank()) {
            snackbarHostState.showSnackbar(activeSnackbarError)
            mainViewModel.clearVoiceError()
        }
    }

    val showBottomBar = currentRoute in setOf(
        MayaRoutes.HOME,
        MayaRoutes.SCAN,
        MayaRoutes.YAADEIN,
        MayaRoutes.CHAT
    )

    val navigateTo: (String) -> Unit = { route ->
        if (route == MayaRoutes.HOME) {
            navController.navigate(MayaRoutes.HOME) {
                popUpTo(MayaRoutes.HOME) { inclusive = true }
                launchSingleTop = true
            }
        } else {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(pendingNavigationRoute) {
        val target = pendingNavigationRoute
        if (!target.isNullOrBlank()) {
            navigateTo(target)
            mainViewModel.consumePendingNavigationRoute()
        }
    }

    MayaTheme(
        themeMode = settings.themeMode,
        highContrastGlow = settings.highContrastGlow
    ) {
        val mayaColors = LocalMayaColors.current
        MayaGradientBackground {
            ModalNavigationDrawer(
                drawerState = drawerState,
                scrimColor = mayaColors.scrimColor,
                drawerContent = {
                    MayaSidebarDrawer(
                        currentRoute = currentRoute,
                        unreadNotifications = unreadCount,
                        onSelectRoute = { route ->
                            scope.launch { drawerState.close() }
                            workspaceViewModel.clearToolOutput()
                            navigateTo(route)
                        }
                    )
                }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (showBottomBar) {
                                MayaBottomBar(
                                    currentRoute = currentRoute,
                                    micVoiceState = micVoiceState,
                                    listeningEnergy = listeningEnergy,
                                    speechEnergy = speechEnergy,
                                    onNavigate = navigateTo,
                                    onVoiceClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            mainViewModel.onCentralMicClicked()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                )
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = MayaRoutes.HOME,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = innerPadding.calculateBottomPadding())
                        ) {
                            composable(MayaRoutes.HOME) {
                                HomeScreen(
                                    settings = settings,
                                    characterState = characterState,
                                    speechEnergy = speechEnergy,
                                    listeningEnergy = listeningEnergy,
                                    weatherState = weatherState,
                                    unreadNotificationCount = unreadCount,
                                    onOpenMenu = { scope.launch { drawerState.open() } },
                                    onOpenNotifications = { navigateTo(MayaRoutes.NOTIFICATIONS) },
                                    onRefreshWeather = { mainViewModel.refreshWeather() },
                                    onCycleMood = { mainViewModel.cycleMood() },
                                    onSendMessage = mainViewModel::sendChatMessage,
                                    onAttachImage = mainViewModel::attachAndAnalyzeImageFromHome
                                )
                            }

                            composable(MayaRoutes.SCAN) {
                                ScanScreen(
                                    scanUiState = scanUiState,
                                    scanHistory = scanHistory,
                                    onAnalyzeBitmap = mainViewModel::analyzeBitmap,
                                    onSaveScanToMemory = { title, details ->
                                        mainViewModel.saveMemory("CONVERSATION", title, details, "scan,ocr")
                                    },
                                    onDeleteScan = mainViewModel::deleteScan,
                                    onResetState = mainViewModel::resetScanState
                                )
                            }

                            composable(MayaRoutes.YAADEIN) {
                                YaadeinScreen(
                                    memories = memories,
                                    learnedTasks = learnedTasks,
                                    taskHistory = taskHistory,
                                    searchQuery = memoryQuery,
                                    autoMemoryEnabled = settings.autoMemoryEnabled,
                                    isTaskRunning = isTaskRunning,
                                    taskOutput = taskOutput,
                                    onSearchChange = mainViewModel::updateMemorySearch,
                                    onToggleAutoMemory = { enabled ->
                                        mainViewModel.setMemoryConfig(enabled, settings.privacyRedactPii)
                                    },
                                    onSaveMemory = mainViewModel::saveMemory,
                                    onTogglePin = mainViewModel::toggleMemoryPin,
                                    onDeleteMemory = mainViewModel::deleteMemory,
                                    onAddLearnedTask = mainViewModel::addLearnedTask,
                                    onRunTask = mainViewModel::runLearnedTask,
                                    onDeleteTask = mainViewModel::deleteLearnedTask,
                                    onClearTaskHistory = mainViewModel::clearTaskHistory,
                                    onTriggerAutomation = mainViewModel::proposeAutomation,
                                    onDismissTaskOutput = mainViewModel::dismissTaskOutput
                                )
                            }

                            composable(MayaRoutes.CHAT) {
                                ChatScreen(
                                    messages = chatMessages,
                                    chatUiState = chatUiState,
                                    settings = settings,
                                    characterState = characterState,
                                    speechEnergy = speechEnergy,
                                    isListening = isListening,
                                    isSpeaking = isSpeaking,
                                    onSendMessage = mainViewModel::sendChatMessage,
                                    onRetryLastMessage = mainViewModel::retryLastMessage,
                                    onSpeakMessage = mainViewModel::speakMessage,
                                    onSaveMessageToMemory = { title, content ->
                                        mainViewModel.saveMemory("CONVERSATION", title, content, "chat,saved")
                                    },
                                    onStartVoiceInput = {
                                        mainViewModel.voiceController.startListening(settings.language) { spoken ->
                                            mainViewModel.sendChatMessage(spoken)
                                        }
                                    },
                                    onStopVoiceInput = { mainViewModel.voiceController.stopListening() },
                                    onStopSpeaking = { mainViewModel.voiceController.stopSpeaking() },
                                    onToggleAutoSpeak = { enabled ->
                                        mainViewModel.setVoice(
                                            settings.voiceGender,
                                            settings.voicePitch,
                                            settings.voiceSpeed,
                                            enabled
                                        )
                                    },
                                    onCycleLanguage = {
                                        val all = AssistantLanguage.entries
                                        val next = all[(all.indexOf(settings.language) + 1) % all.size]
                                        mainViewModel.setLanguage(next)
                                    },
                                    onClearChat = mainViewModel::clearChatHistory,
                                    onAttachImage = mainViewModel::attachAndAnalyzeImageFromHome
                                )
                            }

                            composable(MayaRoutes.SETTINGS) {
                                MainSettingsScreen(
                                    settings = settings,
                                    onBack = { navController.popBackStack() },
                                    onLanguageChange = mainViewModel::setLanguage,
                                    onVoiceChange = mainViewModel::setVoice,
                                    onThemeChange = mainViewModel::setTheme,
                                    onNotificationsChange = mainViewModel::setNotificationsConfig,
                                    onMemoryConfigChange = mainViewModel::setMemoryConfig,
                                    onOpenApiManagement = { navigateTo(MayaRoutes.API_MANAGEMENT) },
                                    onOpenAdvancedSettings = { navigateTo(MayaRoutes.ADVANCED_SETTINGS) }
                                )
                            }

                            composable(MayaRoutes.ADVANCED_SETTINGS) {
                                AdvancedSettingsScreen(
                                    settings = settings,
                                    voiceCapabilities = voiceCapabilities,
                                    onBack = { navController.popBackStack() },
                                    onOpenCharacterManagement = { navigateTo(MayaRoutes.CHARACTER_MANAGEMENT) },
                                    onOpenApiManagement = { navigateTo(MayaRoutes.API_MANAGEMENT) },
                                    onUpdateRenderConfig = mainViewModel::setRenderConfig,
                                    onUpdateAiModel = mainViewModel::setAiModelConfig,
                                    onUpdateSpeechProcessing = mainViewModel::setSpeechProcessing,
                                    onTestVoicePreview = mainViewModel::testVoicePreview,
                                    onUpdateDevAndAuto = mainViewModel::setDeveloperAndAutomation
                                )
                            }

                            composable(MayaRoutes.CHARACTER_MANAGEMENT) {
                                CharacterManagementScreen(
                                    settings = settings,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MayaRoutes.API_MANAGEMENT) {
                                ApiManagementScreen(
                                    credentialStore = mainViewModel.credentialStore,
                                    onSaveCredential = mainViewModel::saveApiCredential,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MayaRoutes.MARKETS) {
                                AiPromptWorkspaceScreen(
                                    title = "Markets",
                                    subtitle = "AI Market Strategy & Macro Analysis",
                                    hint = "Ask about sector trends, risk ratios, or portfolio breakdown...",
                                    quickChips = listOf(
                                        "Analyze key tech & AI semiconductor market trends in 2026",
                                        "Compare dollar-cost averaging vs lump-sum strategy",
                                        "বাংলায় শেয়ার বাজারের মৌলিক ঝুঁকিগুলো বুঝিয়ে দাও"
                                    ),
                                    toolOutput = toolOutput,
                                    isLoading = isToolLoading,
                                    error = toolError,
                                    onRunPrompt = { workspaceViewModel.runAiTool("Markets", it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MayaRoutes.MARKETING) {
                                AiPromptWorkspaceScreen(
                                    title = "Marketing",
                                    subtitle = "Campaigns, Social Copy & Growth",
                                    hint = "Describe your product or campaign goal...",
                                    quickChips = listOf(
                                        "Write 3 high-converting launch captions for a tech product",
                                        "একটি নতুন অনলাইন কোর্সের জন্য বাংলা মার্কেটিং ক্যাম্পেইন আইডিয়া দাও",
                                        "Draft a concise product launch email sequence"
                                    ),
                                    toolOutput = toolOutput,
                                    isLoading = isToolLoading,
                                    error = toolError,
                                    onRunPrompt = { workspaceViewModel.runAiTool("Marketing", it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MayaRoutes.CODING) {
                                AiPromptWorkspaceScreen(
                                    title = "Website / Coding",
                                    subtitle = "Kotlin, Web, Python & Architecture",
                                    hint = "Describe the code, bug, or webpage you want built...",
                                    quickChips = listOf(
                                        "Write a clean responsive landing page hero section in HTML/CSS",
                                        "Show a Kotlin Coroutine Flow retry pattern with exponential backoff",
                                        "Explain REST vs GraphQL trade-offs concisely"
                                    ),
                                    toolOutput = toolOutput,
                                    isLoading = isToolLoading,
                                    error = toolError,
                                    onRunPrompt = { workspaceViewModel.runAiTool("Website & Coding", it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MayaRoutes.DOCUMENTS) {
                                DocumentsWorkspaceScreen(
                                    documents = documents,
                                    isLoading = isToolLoading,
                                    error = toolError,
                                    onSaveDocument = workspaceViewModel::saveDocument,
                                    onDeleteDocument = workspaceViewModel::deleteDocument,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MayaRoutes.MY_PHOTOS) {
                                MyPhotosWorkspaceScreen(
                                    scanUiState = scanUiState,
                                    onAnalyzeBitmap = mainViewModel::analyzeBitmap,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MayaRoutes.TERMINAL) {
                                TerminalWorkspaceScreen(
                                    logs = terminalLogs,
                                    isLoading = isToolLoading,
                                    onExecuteCommand = workspaceViewModel::executeTerminalCommand,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MayaRoutes.MAYA_RULES) {
                                MayaRulesScreen(
                                    rules = mayaRules,
                                    onAddRule = mainViewModel::addRule,
                                    onToggleRule = mainViewModel::toggleRule,
                                    onDeleteRule = mainViewModel::deleteRule,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MayaRoutes.PC_PHONE) {
                                PcPhoneSyncScreen(
                                    memories = memories,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MayaRoutes.NOTIFICATIONS) {
                                NotificationsScreen(
                                    notifications = notifications,
                                    onMarkAllRead = mainViewModel::markAllNotificationsRead,
                                    onClearAll = mainViewModel::clearNotifications,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MayaRoutes.ACCESSIBILITY) {
                                AccessibilityScreen(
                                    settings = settings,
                                    onUpdateAccessibility = mainViewModel::setAccessibility,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MayaRoutes.PRIVACY_POLICY) {
                                PrivacyPolicyScreen(onBack = { navController.popBackStack() })
                            }

                            composable(MayaRoutes.ABOUT) {
                                AboutMayaScreen(onBack = { navController.popBackStack() })
                            }
                        }
                    }

                    // Developer Telemetry HUD (only displayed when explicitly enabled in Advanced Settings)
                    if (settings.developerDebugOverlay) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = 68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(mayaColors.glassFill)
                                .border(1.dp, mayaColors.cyanGlow.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("developer_telemetry_hud")
                        ) {
                            Text(
                                text = "${settings.primaryModelName} • ${settings.renderConfig.qualityTier.targetFps}fps • Mem:${memories.size} • TTS:${if (voiceCapabilities.ttsReady) "OK" else "Init"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = mayaColors.cyanGlow
                            )
                        }
                    }

                    pendingAutomation?.let { proposal ->
                        AlertDialog(
                            onDismissRequest = mainViewModel::dismissAutomationProposal,
                            title = { Text(proposal.title) },
                            text = { Text(proposal.summary) },
                            confirmButton = {
                                TextButton(onClick = { mainViewModel.confirmAutomationProposal(context) }) {
                                    Text("Confirm")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = mainViewModel::dismissAutomationProposal) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
