package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.ChatNotificationHelper
import com.example.core.configureAppCheck
import com.example.core.findActivity
import com.example.core.onGoogleSignInClicked
import com.example.core.signOutWithCleanup
import com.example.data.AppStatus
import com.example.data.STORE_NAME
import com.example.data.STORE_TAGLINE
import com.example.data.SUPER_ADMIN_EMAIL
import com.example.data.ZenoScreen
import com.example.data.ZenoTab
import com.example.ui.ZenoViewModel
import com.example.ui.components.ZenoBottomBar
import com.example.ui.components.ZenoLogoMark
import com.example.ui.components.ZenoTopBar
import com.example.ui.screens.AccountMenuBottomSheet
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AppDetailsScreen
import com.example.ui.screens.CatalogTabScreen
import com.example.ui.screens.CommunityChatScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomeStoreScreen
import com.example.ui.screens.LoginGateScreen
import com.example.ui.screens.MyAppsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PublishAppScreen
import com.example.ui.screens.SettingsInfoScreen
import com.example.ui.screens.ZenoSplashScreen
import com.example.ui.theme.ZenoStoreTheme
import com.example.ui.theme.ZenoTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val openChatSignal = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        ChatNotificationHelper.ensureChannel(this)
        if (intent?.getBooleanExtra(ChatNotificationHelper.EXTRA_OPEN_CHAT_TAB, false) == true) {
            openChatSignal.value = true
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
        )
        setContent {
            ZenoStoreTheme {
                val openChat by openChatSignal.collectAsStateWithLifecycle()
                ZenoStoreApp(
                    openChatRequested = openChat,
                    onConsumeOpenChat = { openChatSignal.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(ChatNotificationHelper.EXTRA_OPEN_CHAT_TAB, false)) {
            openChatSignal.value = true
        }
    }
}

@Composable
private fun ZenoStoreApp(
    openChatRequested: Boolean,
    onConsumeOpenChat: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showSplash by remember { mutableStateOf(true) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var pendingWelcome by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val view = LocalView.current
    DisposableEffect(showSplash) {
        val window = context.findActivity()?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !showSplash
            controller.isAppearanceLightNavigationBars = !showSplash
        }
        onDispose {}
    }

    LaunchedEffect(Unit) {
        delay(5000)
        showSplash = false
    }

    val triggerGoogleSignIn: ((String?) -> Unit) -> Unit = { onDone ->
        isSigningIn = true
        authError = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                val signedIn = Firebase.auth.currentUser
                isSigningIn = false
                authError = null
                currentUser = signedIn
                val isOwner = signedIn?.isEmailVerified == true &&
                    signedIn.email.equals(SUPER_ADMIN_EMAIL, ignoreCase = true)
                val msg = if (isOwner) {
                    "Signed in as Super Admin! Open Settings for Admin Panel."
                } else {
                    "Signed in with Google!"
                }
                pendingWelcome = msg
                onDone(msg)
            },
            onAuthCancelled = {
                isSigningIn = false
            },
            onAuthError = { msg ->
                isSigningIn = false
                authError = msg
                onDone(msg)
            },
            scope = scope
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val signedInUser = currentUser
        if (signedInUser == null) {
            LoginGateScreen(
                isSigningIn = isSigningIn,
                errorMessage = authError,
                onContinueWithGoogle = {
                    triggerGoogleSignIn { /* transitions automatically on auth state change */ }
                }
            )
        } else {
            val vmKey = "zeno_${signedInUser.uid}_${signedInUser.email.orEmpty()}_${signedInUser.isEmailVerified}"
            key(vmKey) {
                val viewModel: ZenoViewModel = viewModel(
                    key = vmKey,
                    factory = ZenoViewModel.provideFactory(
                        context = context,
                        uid = signedInUser.uid,
                        email = signedInUser.email,
                        emailVerified = signedInUser.isEmailVerified
                    )
                )

                LaunchedEffect(signedInUser.uid) {
                    viewModel.syncUser(signedInUser)
                    pendingWelcome?.let { msg ->
                        viewModel.showToast(msg)
                        pendingWelcome = null
                    }
                }

                ZenoStoreContent(
                    viewModel = viewModel,
                    userEmail = signedInUser.email,
                    googlePhotoUrl = signedInUser.photoUrl?.toString(),
                    openChatRequested = openChatRequested,
                    onConsumeOpenChat = onConsumeOpenChat,
                    onSignIn = {
                        triggerGoogleSignIn { msg ->
                            if (!msg.isNullOrBlank()) viewModel.showToast(msg)
                        }
                    },
                    onSignOut = {
                        signOutWithCleanup(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = {
                                authError = null
                                isSigningIn = false
                                currentUser = null
                                viewModel.selectTab(ZenoTab.HOME)
                            }
                        )
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(550)) +
                scaleOut(targetScale = 1.07f, animationSpec = tween(550))
        ) {
            ZenoSplashScreen(totalDurationMs = 5000)
        }
    }
}

@Composable
private fun ZenoStoreContent(
    viewModel: ZenoViewModel,
    userEmail: String?,
    googlePhotoUrl: String?,
    openChatRequested: Boolean,
    onConsumeOpenChat: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val tokens = ZenoTheme.tokens
    val snackbarHostState = remember { SnackbarHostState() }

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()

    val publishedApps by viewModel.publishedApps.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val myApps by viewModel.myApps.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()

    val detailApp by viewModel.detailApp.collectAsStateWithLifecycle()
    val detailNotFound by viewModel.detailNotFound.collectAsStateWithLifecycle()
    val detailScreenshots by viewModel.detailScreenshots.collectAsStateWithLifecycle()
    val detailReviews by viewModel.detailReviews.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val isSubmittingApp by viewModel.isSubmittingApp.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()
    val publishError by viewModel.publishError.collectAsStateWithLifecycle()

    val adminApps by viewModel.adminApps.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminReports by viewModel.adminReports.collectAsStateWithLifecycle()
    val isAdminBusy by viewModel.isAdminBusy.collectAsStateWithLifecycle()

    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val unreadChatCount by viewModel.unreadChatCount.collectAsStateWithLifecycle()
    val isSendingChat by viewModel.isSendingChat.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()

    var showAccountSheet by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var notificationsEnabled by remember {
        mutableStateOf(ChatNotificationHelper.hasNotificationPermission(context))
    }
    var isAppInForeground by remember { mutableStateOf(true) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isAppInForeground = true
                    notificationsEnabled = ChatNotificationHelper.hasNotificationPermission(context)
                }
                Lifecycle.Event.ON_PAUSE -> isAppInForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabled = granted || ChatNotificationHelper.hasNotificationPermission(context)
        if (granted) {
            ChatNotificationHelper.ensureChannel(context)
            viewModel.showToast("Message notifications enabled!")
        } else {
            viewModel.showToast("Enable notifications anytime from the Chat screen for message alerts.")
        }
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            notificationsEnabled = ChatNotificationHelper.hasNotificationPermission(context)
            if (!notificationsEnabled) {
                viewModel.showToast("Please enable notifications for ZENO STORE in phone Settings.")
            }
        }
    }

    // Automatically prompt to enable notifications upon entering the app
    LaunchedEffect(Unit) {
        ChatNotificationHelper.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ChatNotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(openChatRequested) {
        if (openChatRequested) {
            viewModel.selectTab(ZenoTab.CHAT)
            onConsumeOpenChat()
        }
    }

    LaunchedEffect(toast) {
        val msg = toast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    val isOnMainTabs = currentScreen is ZenoScreen.MainTabs
    val activeTab = (currentScreen as? ZenoScreen.MainTabs)?.tab ?: ZenoTab.HOME

    // Screen-capture & idea-protection shield (FLAG_SECURE) on Admin Panel & unpublished app screens
    val shouldProtectScreen = when (currentScreen) {
        ZenoScreen.AdminDashboard,
        ZenoScreen.PublishApp,
        ZenoScreen.MyApps -> true
        is ZenoScreen.AppDetails -> detailApp?.status != AppStatus.PUBLISHED
        else -> false
    }
    DisposableEffect(shouldProtectScreen, context) {
        val window = context.findActivity()?.window
        if (window != null) {
            if (shouldProtectScreen) {
                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.incomingChatAlert.collect { incoming ->
            val currentlyViewingChat = isAppInForeground &&
                (viewModel.currentScreen.value as? ZenoScreen.MainTabs)?.tab == ZenoTab.CHAT
            if (!currentlyViewingChat) {
                ChatNotificationHelper.showNewMessageNotification(
                    context = context,
                    messageId = incoming.id,
                    senderName = incoming.senderName,
                    messageText = incoming.text
                )
            }
        }
    }

    // Navigate back to Home tab if user presses Back on another main tab
    BackHandler(enabled = isOnMainTabs && activeTab != ZenoTab.HOME) {
        viewModel.selectTab(ZenoTab.HOME)
    }

    Scaffold(
        containerColor = tokens.bg,
        contentWindowInsets = if (currentScreen == ZenoScreen.AdminDashboard) {
            WindowInsets(0, 0, 0, 0)
        } else {
            ScaffoldDefaults.contentWindowInsets
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.imePadding()
            )
        },
        topBar = {
            if (isOnMainTabs) {
                ZenoTopBar(
                    unreadCount = unreadNotificationsCount,
                    profile = userProfile,
                    googlePhotoUrl = googlePhotoUrl,
                    onNotificationsClick = { viewModel.navigateTo(ZenoScreen.Notifications) },
                    onProfileClick = { showAccountSheet = true }
                )
            }
        },
        bottomBar = {
            if (isOnMainTabs) {
                ZenoBottomBar(
                    selectedTab = activeTab,
                    unreadChatCount = unreadChatCount,
                    onSelectTab = { tab -> viewModel.selectTab(tab) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(
                targetState = currentScreen,
                animationSpec = tween(200),
                label = "zeno_screen_transition"
            ) { screen ->
                when (screen) {
                    is ZenoScreen.MainTabs -> when (screen.tab) {
                        ZenoTab.HOME -> HomeStoreScreen(
                            apps = publishedApps,
                            config = storeConfig,
                            searchQuery = searchQuery,
                            onSearchChange = viewModel::updateSearchQuery,
                            onExploreGames = { viewModel.selectTab(ZenoTab.GAMES) },
                            onExploreApps = { viewModel.selectTab(ZenoTab.APPS) },
                            onOpenApp = { app -> viewModel.navigateTo(ZenoScreen.AppDetails(app.id)) }
                        )

                        ZenoTab.CHAT -> CommunityChatScreen(
                            messages = chatMessages,
                            currentUid = viewModel.currentUid,
                            isSuperAdmin = viewModel.isSuperAdmin,
                            isSending = isSendingChat,
                            chatError = chatError,
                            notificationsEnabled = notificationsEnabled,
                            onEnableNotifications = requestNotifications,
                            onSignInClick = onSignIn,
                            onSendMessage = { text, onSent ->
                                viewModel.sendChatMessage(
                                    text = text,
                                    fallbackPhotoUrl = googlePhotoUrl.orEmpty(),
                                    onSent = onSent
                                )
                            },
                            onDeleteMessage = viewModel::deleteChatMessage
                        )

                        ZenoTab.GAMES, ZenoTab.APPS, ZenoTab.OFFERS -> CatalogTabScreen(
                            tab = screen.tab,
                            apps = publishedApps,
                            adminCategories = categories,
                            searchQuery = searchQuery,
                            onSearchChange = viewModel::updateSearchQuery,
                            onOpenApp = { app -> viewModel.navigateTo(ZenoScreen.AppDetails(app.id)) }
                        )
                    }

                    is ZenoScreen.AppDetails -> AppDetailsScreen(
                        app = detailApp,
                        isNotFound = detailNotFound,
                        screenshots = detailScreenshots,
                        reviews = detailReviews,
                        downloadProgress = downloadProgress,
                        isSignedIn = userEmail != null,
                        isSuperAdmin = viewModel.isSuperAdmin,
                        onBack = { viewModel.navigateBack() },
                        onDownloadClick = { app -> viewModel.downloadApk(context, app) },
                        onSubmitReview = { rating, comment ->
                            viewModel.submitReview(screen.appId, rating, comment)
                        },
                        onSubmitReport = viewModel::submitReport,
                        onAdminSetStatus = viewModel::adminSetAppStatus,
                        onShowToast = viewModel::showToast
                    )

                    ZenoScreen.PublishApp -> PublishAppScreen(
                        isSignedIn = userEmail != null,
                        defaultEmail = userEmail.orEmpty(),
                        adminCategories = categories,
                        isSubmitting = isSubmittingApp,
                        uploadProgress = uploadProgress,
                        reviewTargetText = storeConfig.reviewTargetMinutes,
                        submitError = publishError,
                        onDismissError = viewModel::clearPublishError,
                        onBack = { viewModel.navigateBack() },
                        onSignInClick = onSignIn,
                        onShowToast = viewModel::showToast,
                        onSubmit = { name, shortDesc, fullDesc, category, isGame, version, privacyUrl, contactEmail, iconUri, screenshotUris, selectedApk ->
                            viewModel.publishApp(
                                context = context,
                                name = name,
                                shortDescription = shortDesc,
                                fullDescription = fullDesc,
                                category = category,
                                isGame = isGame,
                                version = version,
                                privacyPolicyUrl = privacyUrl,
                                contactEmail = contactEmail,
                                iconUri = iconUri,
                                screenshotUris = screenshotUris,
                                selectedApk = selectedApk,
                                onSuccess = {
                                    viewModel.navigateBack()
                                    viewModel.navigateTo(ZenoScreen.MyApps)
                                }
                            )
                        }
                    )

                    ZenoScreen.MyApps -> MyAppsScreen(
                        myApps = myApps,
                        onBack = { viewModel.navigateBack() },
                        onOpenApp = { app -> viewModel.navigateTo(ZenoScreen.AppDetails(app.id)) },
                        onDeleteDraft = viewModel::deleteMyDraftApp,
                        onPublishNew = { viewModel.navigateTo(ZenoScreen.PublishApp) }
                    )

                    ZenoScreen.Downloads -> DownloadsScreen(
                        records = downloads,
                        onBack = { viewModel.navigateBack() }
                    )

                    ZenoScreen.Notifications -> NotificationsScreen(
                        notifications = notifications,
                        onBack = { viewModel.navigateBack() }
                    )

                    ZenoScreen.Profile -> ProfileScreen(
                        profile = userProfile,
                        userEmail = userEmail,
                        googlePhotoUrl = googlePhotoUrl,
                        isSuperAdmin = viewModel.isSuperAdmin,
                        onBack = { viewModel.navigateBack() },
                        onSave = { name, uri -> viewModel.updateProfile(context, name, uri) },
                        onSignIn = onSignIn,
                        onSignOut = {
                            onSignOut()
                            viewModel.navigateBack()
                        }
                    )

                    ZenoScreen.Settings -> SettingsInfoScreen(
                        reviewTarget = storeConfig.reviewTargetMinutes,
                        isSuperAdmin = viewModel.isSuperAdmin,
                        notificationsEnabled = notificationsEnabled,
                        onEnableNotifications = requestNotifications,
                        onOpenDownloads = { viewModel.navigateTo(ZenoScreen.Downloads) },
                        onOpenAdmin = {
                            if (viewModel.isSuperAdmin) {
                                viewModel.navigateTo(ZenoScreen.AdminDashboard)
                            }
                        },
                        onBack = { viewModel.navigateBack() }
                    )

                    ZenoScreen.AdminDashboard -> AdminDashboardScreen(
                        isSuperAdmin = viewModel.isSuperAdmin,
                        isBusy = isAdminBusy,
                        apps = adminApps,
                        users = adminUsers,
                        reports = adminReports,
                        categories = categories,
                        notifications = notifications,
                        config = storeConfig,
                        adminProfile = userProfile,
                        adminPhotoUrl = googlePhotoUrl,
                        onBack = { viewModel.navigateBack() },
                        onOpenNotifications = { viewModel.navigateTo(ZenoScreen.Notifications) },
                        onOpenProfile = { viewModel.navigateTo(ZenoScreen.Profile) },
                        onSelectStoreTab = { tab -> viewModel.selectTab(tab) },
                        onOpenApp = { app -> viewModel.navigateTo(ZenoScreen.AppDetails(app.id)) },
                        onSetAppStatus = viewModel::adminSetAppStatus,
                        onToggleOffer = viewModel::adminToggleOffer,
                        onDeleteApp = viewModel::adminRemoveAppPermanently,
                        onToggleSuspendUser = viewModel::adminToggleSuspendUser,
                        onSaveConfig = viewModel::adminSaveConfig,
                        onAddCategory = viewModel::adminAddCategory,
                        onDeleteCategory = viewModel::adminDeleteCategory,
                        onBroadcastNotification = viewModel::adminBroadcastNotification,
                        onResolveReport = viewModel::adminResolveReport
                    )
                }
            }
        }
    }

    if (showAccountSheet) {
        AccountMenuBottomSheet(
            profile = userProfile,
            userEmail = userEmail,
            googlePhotoUrl = googlePhotoUrl,
            isSuperAdmin = viewModel.isSuperAdmin,
            unreadCount = unreadNotificationsCount,
            onDismiss = { showAccountSheet = false },
            onManageProfile = {
                showAccountSheet = false
                viewModel.navigateTo(ZenoScreen.Profile)
            },
            onOpenMyApps = {
                showAccountSheet = false
                viewModel.navigateTo(ZenoScreen.MyApps)
            },
            onOpenDownloads = {
                showAccountSheet = false
                viewModel.navigateTo(ZenoScreen.Downloads)
            },
            onOpenNotifications = {
                showAccountSheet = false
                viewModel.navigateTo(ZenoScreen.Notifications)
            },
            onOpenSettings = {
                showAccountSheet = false
                viewModel.navigateTo(ZenoScreen.Settings)
            },
            onOpenHelp = {
                showAccountSheet = false
                showHelpDialog = true
            },
            onPublishApp = {
                showAccountSheet = false
                viewModel.navigateTo(ZenoScreen.PublishApp)
            },
            onSignIn = {
                showAccountSheet = false
                onSignIn()
            },
            onSignOut = {
                showAccountSheet = false
                onSignOut()
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Help & Feedback") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "$STORE_NAME reviews every submitted app manually before publishing. Target review time is ${storeConfig.reviewTargetMinutes}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = "Every APK download is checked using SHA-256 integrity verification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = "Support: $SUPER_ADMIN_EMAIL",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.green
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text("Close") }
            }
        )
    }
}
