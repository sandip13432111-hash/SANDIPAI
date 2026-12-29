package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.credentials.CredentialManager
import com.example.core.ImageSaver
import com.example.core.configureAppCheck
import com.example.core.onGoogleSignInClicked
import com.example.core.signOutWithCleanup
import com.example.data.AiModels
import com.example.data.AppScreen
import com.example.data.AssistantMode
import com.example.data.ELEVENLABS_API_KEYS_URL
import com.example.data.NEURAL_VOICES
import com.example.data.UiState
import com.example.ui.SandipViewModel
import com.example.ui.components.SandipBottomBar
import com.example.ui.components.SandipDrawerContent
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageGenScreen
import com.example.ui.screens.VoiceGenScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.VoiceChatScreen
import com.example.ui.theme.SandipAiTheme
import com.example.ui.theme.SandipBgDark
import com.example.ui.theme.SandipTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(SandipBgDark.toArgb())
        )

        setContent {
            var showSplash by remember { mutableStateOf(true) }
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose {
                    Firebase.auth.removeAuthStateListener(listener)
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                val user = currentUser
                key(user?.uid ?: "guest") {
                    SandipAppShell(
                        user = user,
                        onReplaySplash = { showSplash = true }
                    )
                }

                AnimatedVisibility(
                    visible = showSplash,
                    enter = fadeIn(animationSpec = tween(260)),
                    exit = fadeOut(animationSpec = tween(550))
                ) {
                    SandipAiTheme(darkTheme = true) {
                        SplashScreen(onFinished = { showSplash = false })
                    }
                }
            }
        }
    }
}

private enum class InfoDialogType {
    ABOUT,
    PRIVACY,
    HELP,
    PRO,
    CREDITS
}

@Composable
private fun SandipAppShell(
    user: FirebaseUser?,
    onReplaySplash: () -> Unit = {}
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val viewModel: SandipViewModel = viewModel(
        key = user?.uid ?: "guest",
        factory = SandipViewModel.provideFactory(context, user?.uid, user?.email)
    )

    LaunchedEffect(user?.uid) {
        if (user != null) {
            viewModel.syncUserProfile(user)
        }
    }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val isSavingAdminConfig by viewModel.isSavingAdminConfig.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val activeMode by viewModel.activeMode.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val pendingAttachment by viewModel.pendingAttachment.collectAsStateWithLifecycle()
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()
    val voiceScriptBusy by viewModel.voiceScriptBusy.collectAsStateWithLifecycle()
    val voiceGenState by viewModel.voiceGenState.collectAsStateWithLifecycle()
    val voiceHistory by viewModel.voiceHistory.collectAsStateWithLifecycle()
    val previewVoiceId by viewModel.previewVoiceId.collectAsStateWithLifecycle()
    val elevenLabsVoices by viewModel.elevenLabsVoices.collectAsStateWithLifecycle()
    val elevenLabsBusy by viewModel.elevenLabsBusy.collectAsStateWithLifecycle()
    val elevenLabsStatus by viewModel.elevenLabsStatus.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val imagePromptsState by viewModel.imagePromptsState.collectAsStateWithLifecycle()
    val voiceUserTranscript by viewModel.voiceUserTranscript.collectAsStateWithLifecycle()
    val voiceReplyText by viewModel.voiceReplyText.collectAsStateWithLifecycle()
    val voiceBusy by viewModel.voiceBusy.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(settings.elevenLabsApiKey) {
        if (settings.elevenLabsApiKey.isNotBlank() && elevenLabsVoices.isEmpty()) {
            viewModel.refreshElevenLabsVoices(settings.elevenLabsApiKey)
        }
    }

    val allVoices = remember(elevenLabsVoices) {
        elevenLabsVoices + NEURAL_VOICES
    }

    val navigateGuarded: (AppScreen) -> Unit = { target ->
        when {
            target == AppScreen.VOICE_GEN && !appConfig.voiceStudioEnabled && !viewModel.isAdmin ->
                viewModel.showToast("AI Voice Studio is temporarily paused by Admin.")
            target == AppScreen.IMAGE_GEN && !appConfig.imageGenEnabled && !viewModel.isAdmin ->
                viewModel.showToast("AI Image Generator is temporarily paused by Admin.")
            target == AppScreen.ADMIN && !viewModel.isAdmin ->
                viewModel.showToast("Admin access is restricted.")
            else -> viewModel.navigateTo(target)
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeDialog by remember { mutableStateOf<InfoDialogType?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.attachUri(context, it) }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.attachUri(context, it) }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    val showBottomBar = currentScreen in setOf(
        AppScreen.HOME,
        AppScreen.HISTORY,
        AppScreen.TOOLS,
        AppScreen.SETTINGS
    )

    val modelDisplayName = AiModels.resolve(settings.selectedModelId).displayName

    SandipAiTheme(darkTheme = settings.darkMode) {
        val tokens = SandipTheme.tokens
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                SandipDrawerContent(
                    modelLabel = modelDisplayName,
                    userEmail = user?.email,
                    isAdmin = viewModel.isAdmin,
                    onClose = { scope.launch { drawerState.close() } },
                    onNewChat = {
                        scope.launch { drawerState.close() }
                        viewModel.startNewChat(AssistantMode.CHAT, AppScreen.CHAT)
                    },
                    onNavigate = { target ->
                        scope.launch { drawerState.close() }
                        navigateGuarded(target)
                    },
                    onOpenAdmin = if (viewModel.isAdmin) {
                        {
                            scope.launch { drawerState.close() }
                            viewModel.navigateTo(AppScreen.ADMIN)
                        }
                    } else null,
                    onCredits = {
                        scope.launch { drawerState.close() }
                        activeDialog = InfoDialogType.CREDITS
                    },
                    onAbout = {
                        scope.launch { drawerState.close() }
                        activeDialog = InfoDialogType.ABOUT
                    },
                    onShare = {
                        scope.launch { drawerState.close() }
                        ImageSaver.shareText(
                            context,
                            "Check out SANDIP AI — smart assistant for chat, coding, voice, PDF reading, and AI image generation!",
                            "SANDIP AI"
                        )
                    },
                    onRate = {
                        scope.launch { drawerState.close() }
                        val marketIntent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("market://details?id=${context.packageName}")
                        )
                        try {
                            context.startActivity(marketIntent)
                        } catch (_: Exception) {
                            viewModel.showToast("Thanks for supporting SANDIP AI!")
                        }
                    },
                    onPrivacy = {
                        scope.launch { drawerState.close() }
                        activeDialog = InfoDialogType.PRIVACY
                    },
                    onReplaySplash = {
                        scope.launch { drawerState.close() }
                        onReplaySplash()
                    },
                    onLogout = if (user != null) {
                        {
                            scope.launch { drawerState.close() }
                            signOutWithCleanup(credentialManager, scope)
                        }
                    } else null
                )
            }
        ) {
            Scaffold(
                containerColor = tokens.bgDeep,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showBottomBar) {
                        SandipBottomBar(
                            currentScreen = currentScreen,
                            onSelectScreen = { viewModel.navigateTo(it) },
                            onCenterNewChat = {
                                viewModel.startNewChat(AssistantMode.CHAT, AppScreen.CHAT)
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    Crossfade(targetState = currentScreen, label = "screen_transition") { screen ->
                        when (screen) {
                            AppScreen.HOME -> HomeScreen(
                                modelDisplayName = modelDisplayName,
                                isGenerating = isGenerating,
                                pendingAttachmentName = pendingAttachment?.name,
                                appConfig = appConfig,
                                isAdmin = viewModel.isAdmin,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onOpenProInfo = {
                                    if (viewModel.isAdmin) viewModel.navigateTo(AppScreen.ADMIN)
                                    else activeDialog = InfoDialogType.PRO
                                },
                                onNavigate = navigateGuarded,
                                onStartChatMode = { mode, target ->
                                    viewModel.startNewChat(mode, target)
                                },
                                onSendPrompt = { prompt ->
                                    viewModel.sendMessage(
                                        rawPrompt = prompt,
                                        modeOverride = AssistantMode.CHAT,
                                        openChatScreen = true
                                    )
                                },
                                onAttachClick = {
                                    filePickerLauncher.launch(arrayOf("image/*", "application/pdf", "text/*"))
                                },
                                onClearAttachment = { viewModel.clearAttachment() }
                            )

                            AppScreen.CHAT, AppScreen.CODING, AppScreen.PDF_READER -> ChatScreen(
                                mode = activeMode,
                                messages = messages,
                                streamingReply = streamingReply,
                                isGenerating = isGenerating,
                                errorMessage = chatError,
                                pendingAttachmentName = pendingAttachment?.name,
                                onBack = { viewModel.navigateBack() },
                                onNewChat = {
                                    viewModel.startNewChat(activeMode, screen)
                                },
                                onSendMessage = { viewModel.sendMessage(it) },
                                onAttachFile = {
                                    filePickerLauncher.launch(arrayOf("image/*", "application/pdf", "text/*"))
                                },
                                onAttachPdf = {
                                    pdfPickerLauncher.launch(arrayOf("application/pdf", "text/plain"))
                                },
                                onClearAttachment = { viewModel.clearAttachment() },
                                onDismissError = { viewModel.clearChatError() },
                                onCopied = { viewModel.showToast("Copied to clipboard") }
                            )

                            AppScreen.IMAGE_GEN -> ImageGenScreen(
                                state = imageGenState,
                                promptHistory = imagePromptsState,
                                onBack = { viewModel.navigateBack() },
                                onGenerate = { prompt, style ->
                                    viewModel.generateImage(prompt, style)
                                },
                                onShowToast = { viewModel.showToast(it) }
                            )

                            AppScreen.VOICE_CHAT -> VoiceChatScreen(
                                language = settings.language,
                                userTranscript = voiceUserTranscript,
                                replyText = voiceReplyText,
                                isBusy = voiceBusy,
                                aiError = voiceError,
                                onBack = { viewModel.navigateBack() },
                                onQueryReady = { spoken, speakCallback ->
                                    viewModel.sendVoiceQuery(spoken, speakCallback)
                                }
                            )

                            AppScreen.HISTORY -> HistoryScreen(
                                conversationsState = conversationsState,
                                onBack = { viewModel.navigateBack() },
                                onOpenConversation = { viewModel.openConversation(it) },
                                onDeleteConversation = { viewModel.deleteConversation(it) }
                            )

                            AppScreen.VOICE_GEN -> VoiceGenScreen(
                                uiState = voiceGenState,
                                historyClips = voiceHistory,
                                previewVoiceId = previewVoiceId,
                                isWritingScript = voiceScriptBusy,
                                availableVoices = allVoices,
                                hasElevenLabsKey = settings.elevenLabsApiKey.isNotBlank(),
                                onOpenElevenLabsSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
                                onBack = { viewModel.navigateBack() },
                                onGenerateSpeech = { blocks, lang, style, expressiveness, pace ->
                                    viewModel.generateMultiSpeakerSpeech(
                                        context = context,
                                        blocks = blocks,
                                        languageLabel = lang,
                                        style = style,
                                        expressiveness = expressiveness,
                                        pace = pace
                                    )
                                },
                                onPreviewVoice = { voice, lang, onReady ->
                                    viewModel.previewVoice(context, voice, lang, onReady)
                                },
                                onWriteAiScript = { topic, lang, onResult ->
                                    viewModel.generateVoiceScript(topic, lang, onResult)
                                },
                                onDeleteClip = { viewModel.deleteVoiceClip(it) },
                                onClearError = { viewModel.clearVoiceGenError() },
                                onShowToast = { viewModel.showToast(it) }
                            )

                            AppScreen.TOOLS -> ToolsScreen(
                                onBack = { viewModel.navigateBack() },
                                onOpenVoiceGen = { navigateGuarded(AppScreen.VOICE_GEN) },
                                onLaunchToolPrompt = { presetPrompt ->
                                    viewModel.startNewChat(AssistantMode.TOOLS, AppScreen.CHAT)
                                    viewModel.sendMessage(presetPrompt, AssistantMode.TOOLS)
                                }
                            )

                            AppScreen.SETTINGS -> SettingsScreen(
                                settings = settings,
                                userEmail = user?.email,
                                onBack = { viewModel.navigateBack() },
                                onSelectModel = { viewModel.updateModel(it) },
                                onSelectLanguage = { viewModel.updateLanguage(it) },
                                onToggleDarkMode = { viewModel.updateDarkMode(it) },
                                onToggleAutoSave = { viewModel.updateAutoSave(it) },
                                onToggleNotifications = { viewModel.updateNotifications(it) },
                                onClearAllData = { viewModel.clearAllData() },
                                onOpenHelp = { activeDialog = InfoDialogType.HELP },
                                onOpenAbout = { activeDialog = InfoDialogType.ABOUT },
                                onOptionalSignIn = if (user == null) {
                                    {
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                viewModel.showToast("Signed in with Google")
                                            },
                                            onAuthError = { msg ->
                                                viewModel.showToast(msg)
                                            },
                                            scope = scope
                                        )
                                    }
                                } else null,
                                elevenLabsBusy = elevenLabsBusy,
                                elevenLabsStatus = elevenLabsStatus,
                                elevenLabsVoiceCount = elevenLabsVoices.size,
                                onSaveElevenLabsKey = { key -> viewModel.saveAndTestElevenLabsKey(key) },
                                onClearElevenLabsKey = { viewModel.clearElevenLabsKey() },
                                onGetElevenLabsKey = {
                                    try {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(ELEVENLABS_API_KEYS_URL))
                                        )
                                    } catch (_: Exception) {
                                        viewModel.showToast("Open elevenlabs.io/app/settings/api-keys in your browser")
                                    }
                                }
                            )

                            AppScreen.ADMIN -> {
                                if (viewModel.isAdmin && user != null) {
                                    AdminScreen(
                                        adminEmail = user.email.orEmpty(),
                                        appConfig = appConfig,
                                        usersState = adminUsersState,
                                        isSavingConfig = isSavingAdminConfig,
                                        onBack = { viewModel.navigateBack() },
                                        onSaveConfig = { announcement, enabled, voiceEnabled, imageEnabled, maintenance ->
                                            viewModel.saveAdminConfig(
                                                announcement = announcement,
                                                announcementEnabled = enabled,
                                                voiceStudioEnabled = voiceEnabled,
                                                imageGenEnabled = imageEnabled,
                                                maintenanceMode = maintenance
                                            )
                                        },
                                        onDeleteUser = { uid -> viewModel.deleteUserProfile(uid) },
                                        onOpenFirebaseConsole = {
                                            try {
                                                context.startActivity(
                                                    Intent(
                                                        Intent.ACTION_VIEW,
                                                        Uri.parse("https://console.firebase.google.com")
                                                    )
                                                )
                                            } catch (_: Exception) {
                                                viewModel.showToast("Visit console.firebase.google.com")
                                            }
                                        }
                                    )
                                } else {
                                    LaunchedEffect(Unit) {
                                        viewModel.navigateTo(AppScreen.HOME)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        activeDialog?.let { type ->
            if (type == InfoDialogType.CREDITS) {
                val convList = (conversationsState as? UiState.Success)?.data.orEmpty()
                val imgList = (imagePromptsState as? UiState.Success)?.data.orEmpty()
                val totalChats = convList.size
                val totalMessages = convList.sumOf { it.messageCount.toInt() }
                val totalImages = imgList.size

                AlertDialog(
                    onDismissRequest = { activeDialog = null },
                    containerColor = tokens.panel,
                    title = {
                        Column {
                            Text(
                                text = "Credits & Usage",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Free Plan Active • ₹0 / No card needed",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.emerald
                            )
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Real local usage counters
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                UsageStatBox("Chats", totalChats.toString(), tokens.cyan, Modifier.weight(1f))
                                UsageStatBox("Messages", totalMessages.toString(), tokens.blue, Modifier.weight(1f))
                                UsageStatBox("Images", totalImages.toString(), tokens.violet, Modifier.weight(1f))
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = tokens.bgDeep,
                                border = BorderStroke(1.dp, tokens.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Google AI (Chat, Coding, Voice, PDF)",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.cyan
                                    )
                                    Text(
                                        text = "No paid credit balance is used here — it runs on Firebase's built-in free quota. Tap Check Quota to inspect cloud usage in Firebase Console.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textMuted
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = tokens.bgDeep,
                                border = BorderStroke(1.dp, tokens.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "AI Image Generator (Pollinations.ai)",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.violet
                                    )
                                    Text(
                                        text = "Free endpoint with no account or credit meter. If traffic is high, simply try again after a short wait.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textMuted
                                    )
                                }
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                try {
                                    val browserIntent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://console.firebase.google.com")
                                    )
                                    context.startActivity(browserIntent)
                                } catch (_: Exception) {
                                    viewModel.showToast("Visit console.firebase.google.com to view usage")
                                }
                            }
                        ) {
                            Text("Check Quota", color = tokens.emerald)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { activeDialog = null }) {
                            Text("Got it", color = tokens.cyan)
                        }
                    }
                )
            } else {
                val (title, body) = when (type) {
                    InfoDialogType.ABOUT -> "About SANDIP AI" to
                        "SANDIP AI v1.0 is your all-in-one personal assistant for streaming AI chat, coding help, voice conversations, PDF & image analysis, and AI image generation."
                    InfoDialogType.PRIVACY -> "Privacy Policy" to
                        "Your conversations and image prompts are saved locally on your device. You can disable auto-save or permanently erase all stored data anytime from Settings."
                    InfoDialogType.HELP -> "Help & Support" to
                        "• Tap the paperclip icon to attach PDFs or images.\n• Use Voice Chat for hands-free spoken replies.\n• Powered by Google AI across all tools with no API key required."
                    InfoDialogType.PRO -> "SANDIP AI Pro" to
                        "Pro Plan Active — enjoy full access to AI Chat, Voice Chat, PDF Reader, Coding Assistant, Tools, and AI Image Generation."
                    InfoDialogType.CREDITS -> "" to ""
                }
                AlertDialog(
                    onDismissRequest = { activeDialog = null },
                    containerColor = tokens.panel,
                    title = { Text(title, color = tokens.textPrimary) },
                    text = { Text(body, color = tokens.textMuted) },
                    confirmButton = {
                        TextButton(onClick = { activeDialog = null }) {
                            Text("Got it", color = tokens.cyan)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun UsageStatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = SandipTheme.tokens
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.2f), tokens.bgDeep)
                )
            )
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = accent
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textMuted
        )
    }
}
