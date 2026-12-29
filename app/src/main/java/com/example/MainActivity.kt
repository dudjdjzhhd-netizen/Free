package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.GeminiAiRepository
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.AppPreferences
import com.example.data.FaruRepository
import com.example.data.GuestSession
import com.example.data.PreferencesRepository
import com.example.data.UiState
import com.example.firebase.configureAppCheck
import com.example.ui.FaruViewModel
import com.example.ui.components.NeonBottomNavBar
import com.example.ui.components.NeonGradientBackground
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DocumentReaderScreen
import com.example.ui.screens.GiftAccessScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageGeneratorScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.screens.VoiceCollectionScreen
import com.example.ui.theme.FARUAITheme
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val MEMORY = "memory"
    const val SETTINGS = "settings"
    const val CHAT = "chat"
    const val VOICE = "voice"
    const val IMAGE_GEN = "image_gen"
    const val DOCS = "docs"
    const val GIFT_ACCESS = "gift_access"
    const val VOICE_COLLECTION = "voice_collection"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Full edge-to-edge layout
        enableEdgeToEdge()

        setContent {
            FaruAppRoot()
        }
    }
}

@Composable
private fun FaruAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsRepo = remember(context) { PreferencesRepository(context.applicationContext) }
    val appPrefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = AppPreferences())
    val pendingGiftId by prefsRepo.pendingGiftIdFlow.collectAsStateWithLifecycle(initialValue = "")
    val guestSession by prefsRepo.guestSessionFlow.collectAsStateWithLifecycle(initialValue = GuestSession())

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var splashDone by remember { mutableStateOf(false) }

    FARUAITheme(darkTheme = appPrefs.isDarkTheme) {
        if (!splashDone) {
            SplashScreen(onFinished = { splashDone = true })
        } else {
            val user = currentUser
            when {
                user != null -> {
                    key(user.uid) {
                        AuthenticatedFaruShell(
                            user = user,
                            guestId = "",
                            prefsRepo = prefsRepo,
                            onExitGuestMode = { scope.launch { prefsRepo.exitGuestMode() } }
                        )
                    }
                }
                guestSession.isActive -> {
                    key("guest_${guestSession.guestId}") {
                        AuthenticatedFaruShell(
                            user = null,
                            guestId = guestSession.guestId,
                            prefsRepo = prefsRepo,
                            onExitGuestMode = { scope.launch { prefsRepo.exitGuestMode() } }
                        )
                    }
                }
                else -> {
                    AuthScreen(
                        initialPendingGiftId = pendingGiftId,
                        onSavePendingGiftId = { id ->
                            prefsRepo.setPendingGiftId(id)
                        },
                        onEnterGuestMode = {
                            prefsRepo.enterGuestMode()
                        },
                        onAuthSuccess = {
                            scope.launch { prefsRepo.exitGuestMode() }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedFaruShell(
    user: FirebaseUser?,
    guestId: String,
    prefsRepo: PreferencesRepository,
    onExitGuestMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isGuestMode = user == null
    val sessionKey = user?.uid ?: "guest_${guestId.ifBlank { "local" }}"

    val viewModel: FaruViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repo = if (user != null) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    FaruRepository(FirebaseFirestore.getInstance(databaseId))
                } else {
                    null
                }
                FaruViewModel(
                    repository = repo,
                    aiRepository = GeminiAiRepository(),
                    preferencesRepository = prefsRepo,
                    currentUserId = sessionKey,
                    firebaseUser = user,
                    isGuestMode = isGuestMode,
                    guestId = guestId
                )
            }
        }
    )

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val documentsState by viewModel.documentsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val isChatSending by viewModel.isChatSending.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val selectedPersonality by viewModel.selectedPersonality.collectAsStateWithLifecycle()
    val customPersonalityPrompt by viewModel.customPersonalityPrompt.collectAsStateWithLifecycle()
    val voiceEnabled by viewModel.voiceEnabled.collectAsStateWithLifecycle()
    val lastChatReplyToSpeak by viewModel.lastChatReplyToSpeak.collectAsStateWithLifecycle()
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()
    val voiceUiState by viewModel.voiceUiState.collectAsStateWithLifecycle()
    val voiceTurns by viewModel.voiceTurns.collectAsStateWithLifecycle()
    val lastVoiceReply by viewModel.lastVoiceReply.collectAsStateWithLifecycle()
    val activeLoadedDoc by viewModel.activeLoadedDoc.collectAsStateWithLifecycle()
    val docSummaryState by viewModel.docSummaryState.collectAsStateWithLifecycle()
    val docQaHistory by viewModel.docQaHistory.collectAsStateWithLifecycle()
    val isDocAnswering by viewModel.isDocAnswering.collectAsStateWithLifecycle()
    val createdGiftCodesState by viewModel.createdGiftCodesState.collectAsStateWithLifecycle()
    val activeGiftPass by viewModel.activeGiftPass.collectAsStateWithLifecycle()
    val isGiftActionBusy by viewModel.isGiftActionBusy.collectAsStateWithLifecycle()
    val giftError by viewModel.giftError.collectAsStateWithLifecycle()
    val lastRedeemedGift by viewModel.lastRedeemedGift.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val displayName = (profileState as? UiState.Success)?.data?.displayName?.takeIf { it.isNotBlank() }
        ?: user?.displayName?.takeIf { it.isNotBlank() }
        ?: if (isGuestMode) "Guest" else "Friend"
    val email = (profileState as? UiState.Success)?.data?.email?.takeIf { it.isNotBlank() }
        ?: user?.email.orEmpty()
    val memoryCount = (memoriesState as? UiState.Success)?.data?.size ?: 0
    val chatCount = (chatsState as? UiState.Success)?.data?.size ?: 0

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        if (route == Routes.HOME || route == Routes.HISTORY || route == Routes.MEMORY || route == Routes.SETTINGS) {
            navController.navigate(route) {
                popUpTo(Routes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    val showBottomBar = currentRoute in setOf(Routes.HOME, Routes.HISTORY, Routes.MEMORY, Routes.SETTINGS)

    NeonGradientBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        displayName = displayName,
                        memoryCount = memoryCount,
                        chatCount = chatCount,
                        activeGiftPass = activeGiftPass,
                        isGuestMode = isGuestMode,
                        guestId = guestId,
                        onNavigate = navigateTo
                    )
                }

                composable(Routes.CHAT) {
                    ChatScreen(
                        displayName = displayName,
                        messagesState = messagesState,
                        isSending = isChatSending,
                        streamingReply = streamingReply,
                        chatError = chatError,
                        selectedPersonality = selectedPersonality,
                        customPersonalityPrompt = customPersonalityPrompt,
                        voiceEnabled = voiceEnabled,
                        ttsSpeechRate = preferences.ttsSpeechRate,
                        ttsVolume = preferences.ttsVolume,
                        preferredLanguage = preferences.preferredLanguage,
                        pendingSpeech = lastChatReplyToSpeak,
                        onBack = { navController.popBackStack() },
                        onNewChat = { viewModel.startNewChat() },
                        onClearChat = { viewModel.clearActiveChat() },
                        onOpenHistory = { navigateTo(Routes.HISTORY) },
                        onOpenImageGen = { navigateTo(Routes.IMAGE_GEN) },
                        onSelectPersonality = { viewModel.selectPersonality(it) },
                        onSaveCustomPersonality = { viewModel.saveCustomPersonality(it) },
                        onToggleVoice = { viewModel.setVoiceEnabled(it) },
                        onSpeechRateChange = { viewModel.setTtsSpeechRate(it) },
                        onVolumeChange = { viewModel.setTtsVolume(it) },
                        onReplySpoken = { viewModel.consumeLastChatReplyToSpeak() },
                        onSendMessage = { text, bitmap, label, doc ->
                            viewModel.sendChatMessage(text, bitmap, label, doc)
                        },
                        onRegenerateLast = { viewModel.regenerateLastResponse() },
                        onDismissError = { viewModel.clearChatError() },
                        ttsSpeechPitch = preferences.ttsSpeechPitch,
                        selectedVoiceStyleId = preferences.selectedVoiceStyleId,
                        selectedEngineVoiceName = preferences.selectedEngineVoiceName,
                        onSpeechPitchChange = { viewModel.setTtsSpeechPitch(it) },
                        onOpenVoiceCollection = { navigateTo(Routes.VOICE_COLLECTION) }
                    )
                }

                composable(Routes.VOICE) {
                    VoiceAssistantScreen(
                        voiceUiState = voiceUiState,
                        voiceTurns = voiceTurns,
                        lastReplyToSpeak = lastVoiceReply,
                        autoSpeakEnabled = preferences.autoSpeakResponses,
                        preferredLanguage = preferences.preferredLanguage,
                        onBack = { navController.popBackStack() },
                        onToggleAutoSpeak = { viewModel.setAutoSpeak(it) },
                        onVoiceInputRecognized = { viewModel.processVoiceInput(it) },
                        onVoiceStateChange = { viewModel.setVoiceUiState(it) },
                        onReplySpoken = { viewModel.consumeLastVoiceReply() },
                        onClearHistory = { viewModel.clearVoiceHistory() },
                        selectedPersonality = selectedPersonality,
                        voiceStyleId = preferences.selectedVoiceStyleId,
                        engineVoiceName = preferences.selectedEngineVoiceName,
                        ttsSpeechRate = preferences.ttsSpeechRate,
                        ttsSpeechPitch = preferences.ttsSpeechPitch,
                        ttsVolume = preferences.ttsVolume,
                        onOpenVoiceCollection = { navigateTo(Routes.VOICE_COLLECTION) },
                        onCancelVoiceRequest = { viewModel.cancelActiveVoiceRequest() },
                        onSelectVoiceProfile = { styleId, engineVoiceName ->
                            viewModel.selectVoiceProfile(styleId, engineVoiceName)
                        },
                        onSpeechRateChange = { viewModel.setTtsSpeechRate(it) }
                    )
                }

                composable(Routes.VOICE_COLLECTION) {
                    VoiceCollectionScreen(
                        preferences = preferences,
                        voiceEnabled = voiceEnabled,
                        onBack = { navController.popBackStack() },
                        onSelectVoiceProfile = { styleId, engineVoiceName ->
                            viewModel.selectVoiceProfile(styleId, engineVoiceName)
                        },
                        onToggleVoice = { viewModel.setVoiceEnabled(it) },
                        onSpeechRateChange = { viewModel.setTtsSpeechRate(it) },
                        onSpeechPitchChange = { viewModel.setTtsSpeechPitch(it) },
                        onVolumeChange = { viewModel.setTtsVolume(it) },
                        onSetLanguage = { viewModel.setLanguage(it) },
                        onResetDefaultVoice = { viewModel.resetVoiceToDefault() }
                    )
                }

                composable(Routes.IMAGE_GEN) {
                    ImageGeneratorScreen(
                        uiState = imageGenState,
                        onBack = { navController.popBackStack() },
                        onGenerate = { prompt, preset -> viewModel.generateImage(prompt, preset) }
                    )
                }

                composable(Routes.DOCS) {
                    DocumentReaderScreen(
                        activeDoc = activeLoadedDoc,
                        summaryState = docSummaryState,
                        qaHistory = docQaHistory,
                        isAnswering = isDocAnswering,
                        savedDocsState = documentsState,
                        onBack = { navController.popBackStack() },
                        onLoadDocument = { viewModel.loadDocument(it) },
                        onOpenSavedDoc = { viewModel.openSavedDocument(it) },
                        onDeleteSavedDoc = { viewModel.deleteSavedDocument(it) },
                        onSummarize = { viewModel.summarizeActiveDocument() },
                        onAskQuestion = { viewModel.askAboutActiveDocument(it) }
                    )
                }

                composable(Routes.MEMORY) {
                    MemoryScreen(
                        memoriesState = memoriesState,
                        onAddMemory = { title, content, cat -> viewModel.addMemory(title, content, cat) },
                        onDeleteMemory = { viewModel.deleteMemory(it) }
                    )
                }

                composable(Routes.HISTORY) {
                    HistoryScreen(
                        chatsState = chatsState,
                        onOpenChat = { chatId ->
                            viewModel.selectChat(chatId)
                            navigateTo(Routes.CHAT)
                        },
                        onNewChat = {
                            viewModel.startNewChat {
                                navigateTo(Routes.CHAT)
                            }
                        },
                        onRenameChat = { id, title -> viewModel.renameChat(id, title) },
                        onDeleteChat = { viewModel.deleteChat(it) }
                    )
                }

                val triggerGoogleSignIn: () -> Unit = {
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {
                            scope.launch { prefsRepo.exitGuestMode() }
                        },
                        onAuthCancelled = { },
                        onAuthError = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }

                composable(Routes.GIFT_ACCESS) {
                    GiftAccessScreen(
                        activeGiftPass = activeGiftPass,
                        createdGiftCodesState = createdGiftCodesState,
                        isBusy = isGiftActionBusy,
                        errorMessage = giftError,
                        isGuestMode = isGuestMode,
                        guestId = guestId,
                        onBack = { navController.popBackStack() },
                        onCreateGiftCode = { recipient, msg ->
                            viewModel.createGiftCode(recipient, msg)
                        },
                        onToggleActive = { id, active ->
                            viewModel.toggleGiftCodeActive(id, active)
                        },
                        onDeleteGiftCode = { id ->
                            viewModel.deleteGiftCode(id)
                        },
                        onRedeemGiftCode = { raw ->
                            viewModel.redeemGiftCode(raw)
                        },
                        onClearError = { viewModel.clearGiftError() },
                        onSignInWithGoogle = triggerGoogleSignIn
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        displayName = displayName,
                        email = email,
                        isGuestMode = isGuestMode,
                        guestId = guestId,
                        preferences = preferences,
                        onUpdateDisplayName = { viewModel.updateProfileName(it) },
                        onSetDarkTheme = { viewModel.setDarkTheme(it) },
                        onSetLanguage = { viewModel.setLanguage(it) },
                        onSetAutoSpeak = { viewModel.setAutoSpeak(it) },
                        onOpenGiftAccess = { navigateTo(Routes.GIFT_ACCESS) },
                        onOpenVoiceCollection = { navigateTo(Routes.VOICE_COLLECTION) },
                        onSignInWithGoogle = triggerGoogleSignIn,
                        onLogout = {
                            if (isGuestMode) {
                                onExitGuestMode()
                            } else {
                                signOutUser(credentialManager, scope)
                            }
                        }
                    )
                }
            }

            lastRedeemedGift?.let { gift ->
                val colors = LocalFaruColors.current
                AlertDialog(
                    onDismissRequest = { viewModel.consumeRedeemedGift() },
                    containerColor = colors.cardBg,
                    title = {
                        Text(
                            text = "Guest ID Unlocked!",
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Text(
                            text = buildString {
                                append("Welcome to Guest Access with ${gift.id}.\n\n")
                                append("Invited by ${gift.creatorName.ifBlank { "a friend" }}.")
                                if (gift.welcomeMessage.isNotBlank()) {
                                    append("\n\n“${gift.welcomeMessage}”")
                                }
                            },
                            color = colors.textMuted
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { viewModel.consumeRedeemedGift() },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPink, contentColor = Color.White)
                        ) {
                            Text("Awesome!")
                        }
                    }
                )
            }

            if (showBottomBar) {
                NeonBottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = navigateTo,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (showBottomBar) 92.dp else 20.dp)
            )
        }
    }
}
