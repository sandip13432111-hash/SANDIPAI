package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.MediaAndApkHelper
import com.example.data.AppReport
import com.example.data.AppReview
import com.example.data.AppScreenshot
import com.example.data.ChatMessage
import com.example.data.DownloadRecord
import com.example.data.DownloadUiProgress
import com.example.data.SUPER_ADMIN_EMAIL
import com.example.data.SelectedApkInfo
import com.example.data.StoreApp
import com.example.data.StoreCategory
import com.example.data.StoreConfig
import com.example.data.StoreNotification
import com.example.data.StoreRepository
import com.example.data.StoreUser
import com.example.data.ZenoScreen
import com.example.data.ZenoTab
import com.example.data.isSuperAdminAccount
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ZenoViewModel(
    private val repo: StoreRepository,
    val currentUid: String?,
    val currentEmail: String?,
    val isEmailVerified: Boolean
) : ViewModel() {

    val isSuperAdmin: Boolean = isSuperAdminAccount(
        uid = currentUid,
        email = currentEmail,
        isEmailVerified = isEmailVerified
    )

    private val _backStack = MutableStateFlow<List<ZenoScreen>>(listOf(ZenoScreen.MainTabs(ZenoTab.HOME)))
    val currentScreen: StateFlow<ZenoScreen> = _backStack
        .map { stack -> stack.lastOrNull() ?: ZenoScreen.MainTabs(ZenoTab.HOME) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ZenoScreen.MainTabs(ZenoTab.HOME))

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    // Public catalog
    private val _publishedApps = MutableStateFlow<List<StoreApp>>(emptyList())
    val publishedApps: StateFlow<List<StoreApp>> = _publishedApps.asStateFlow()

    private val _storeConfig = MutableStateFlow(StoreConfig())
    val storeConfig: StateFlow<StoreConfig> = _storeConfig.asStateFlow()

    private val _categories = MutableStateFlow<List<StoreCategory>>(emptyList())
    val categories: StateFlow<List<StoreCategory>> = _categories.asStateFlow()

    private val _notifications = MutableStateFlow<List<StoreNotification>>(emptyList())
    val notifications: StateFlow<List<StoreNotification>> = _notifications.asStateFlow()

    // User state
    private val _userProfile = MutableStateFlow<StoreUser?>(null)
    val userProfile: StateFlow<StoreUser?> = _userProfile.asStateFlow()

    private val _myApps = MutableStateFlow<List<StoreApp>>(emptyList())
    val myApps: StateFlow<List<StoreApp>> = _myApps.asStateFlow()

    private val _downloads = MutableStateFlow<List<DownloadRecord>>(emptyList())
    val downloads: StateFlow<List<DownloadRecord>> = _downloads.asStateFlow()

    // Detail state
    private val _detailApp = MutableStateFlow<StoreApp?>(null)
    val detailApp: StateFlow<StoreApp?> = _detailApp.asStateFlow()

    private val _detailNotFound = MutableStateFlow(false)
    val detailNotFound: StateFlow<Boolean> = _detailNotFound.asStateFlow()

    private val _detailScreenshots = MutableStateFlow<List<AppScreenshot>>(emptyList())
    val detailScreenshots: StateFlow<List<AppScreenshot>> = _detailScreenshots.asStateFlow()

    private val _detailReviews = MutableStateFlow<List<AppReview>>(emptyList())
    val detailReviews: StateFlow<List<AppReview>> = _detailReviews.asStateFlow()

    private val _downloadProgress = MutableStateFlow(DownloadUiProgress())
    val downloadProgress: StateFlow<DownloadUiProgress> = _downloadProgress.asStateFlow()

    // Publishing state
    private val _isSubmittingApp = MutableStateFlow(false)
    val isSubmittingApp: StateFlow<Boolean> = _isSubmittingApp.asStateFlow()

    private val _uploadProgress = MutableStateFlow(0f)
    val uploadProgress: StateFlow<Float> = _uploadProgress.asStateFlow()

    private val _publishError = MutableStateFlow<String?>(null)
    val publishError: StateFlow<String?> = _publishError.asStateFlow()

    // Admin state
    private val _adminApps = MutableStateFlow<List<StoreApp>>(emptyList())
    val adminApps: StateFlow<List<StoreApp>> = _adminApps.asStateFlow()

    private val _adminUsers = MutableStateFlow<List<StoreUser>>(emptyList())
    val adminUsers: StateFlow<List<StoreUser>> = _adminUsers.asStateFlow()

    private val _adminReports = MutableStateFlow<List<AppReport>>(emptyList())
    val adminReports: StateFlow<List<AppReport>> = _adminReports.asStateFlow()

    private val _isAdminBusy = MutableStateFlow(false)
    val isAdminBusy: StateFlow<Boolean> = _isAdminBusy.asStateFlow()

    // Community chat state
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _unreadChatCount = MutableStateFlow(0)
    val unreadChatCount: StateFlow<Int> = _unreadChatCount.asStateFlow()

    private val _isSendingChat = MutableStateFlow(false)
    val isSendingChat: StateFlow<Boolean> = _isSendingChat.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _incomingChatAlert = MutableSharedFlow<ChatMessage>(extraBufferCapacity = 16)
    val incomingChatAlert: SharedFlow<ChatMessage> = _incomingChatAlert.asSharedFlow()

    private val _unreadNotificationsCount = MutableStateFlow(0)
    val unreadNotificationsCount: StateFlow<Int> = _unreadNotificationsCount.asStateFlow()

    private var notificationsSeeded = false
    private val seenNotificationIds = mutableSetOf<String>()
    private var chatSeeded = false
    private val seenChatIds = mutableSetOf<String>()
    private var detailJob: Job? = null

    init {
        viewModelScope.launch {
            repo.observePublishedApps()
                .catch { e ->
                    if (e is CancellationException) throw e
                    _publishedApps.value = emptyList()
                }
                .collect { _publishedApps.value = it }
        }
        viewModelScope.launch {
            repo.observeStoreConfig().catch { }.collect { _storeConfig.value = it }
        }
        viewModelScope.launch {
            repo.observeCategories().catch { }.collect { _categories.value = it }
        }
        viewModelScope.launch {
            repo.observeNotifications(currentUid).catch { }.collect { list ->
                _notifications.value = list
                if (!notificationsSeeded) {
                    _unreadNotificationsCount.value = list.size
                    notificationsSeeded = true
                } else {
                    val onNotifScreen = currentScreen.value == ZenoScreen.Notifications
                    if (onNotifScreen) {
                        seenNotificationIds.addAll(list.map { it.id })
                        _unreadNotificationsCount.value = 0
                    } else {
                        _unreadNotificationsCount.value = list.count { it.id !in seenNotificationIds }
                    }
                }
            }
        }

        if (!currentUid.isNullOrBlank()) {
            viewModelScope.launch {
                repo.observeUserProfile(currentUid).catch { }.collect { _userProfile.value = it }
            }
            viewModelScope.launch {
                repo.observeMyApps(currentUid).catch { }.collect { _myApps.value = it }
            }
            viewModelScope.launch {
                repo.observeDownloads(currentUid).catch { }.collect { _downloads.value = it }
            }
            viewModelScope.launch {
                repo.observeChatMessages()
                    .catch { }
                    .collect { messages ->
                        _chatMessages.value = messages
                        if (!chatSeeded) {
                            seenChatIds.addAll(messages.map { it.id })
                            chatSeeded = true
                        } else {
                            val newOnes = messages.filter { it.id.isNotBlank() && seenChatIds.add(it.id) }
                            val fromOthers = newOnes.filter { it.senderId != currentUid }
                            val onChatTab = (currentScreen.value as? ZenoScreen.MainTabs)?.tab == ZenoTab.CHAT
                            if (fromOthers.isNotEmpty()) {
                                if (!onChatTab) {
                                    _unreadChatCount.value = _unreadChatCount.value + fromOthers.size
                                }
                                fromOthers.lastOrNull()?.let { latest ->
                                    _incomingChatAlert.tryEmit(latest)
                                }
                            }
                        }
                    }
            }
        }

        if (isSuperAdmin) {
            viewModelScope.launch {
                repo.observeAllAppsAdmin().catch { }.collect { _adminApps.value = it }
            }
            viewModelScope.launch {
                repo.observeAllUsersAdmin().catch { }.collect { _adminUsers.value = it }
            }
            viewModelScope.launch {
                repo.observeAllReportsAdmin().catch { }.collect { _adminReports.value = it }
            }
        }
    }

    // --- Navigation ---

    fun selectTab(tab: ZenoTab) {
        if (tab == ZenoTab.CHAT) {
            _unreadChatCount.value = 0
        }
        _backStack.value = listOf(ZenoScreen.MainTabs(tab))
    }

    fun navigateTo(screen: ZenoScreen) {
        if (screen is ZenoScreen.AdminDashboard && !isSuperAdmin) {
            showToast("Super Admin access only.")
            return
        }
        if (screen is ZenoScreen.Notifications) {
            seenNotificationIds.addAll(_notifications.value.map { it.id })
            _unreadNotificationsCount.value = 0
        }
        if (screen is ZenoScreen.AppDetails) {
            loadAppDetails(screen.appId)
        }
        val current = _backStack.value
        if (current.lastOrNull() != screen) {
            _backStack.value = current + screen
        }
    }

    fun navigateBack(): Boolean {
        val current = _backStack.value
        return if (current.size > 1) {
            _backStack.value = current.dropLast(1)
            true
        } else {
            false
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun showToast(msg: String) {
        _toast.value = msg
    }

    fun consumeToast() {
        _toast.value = null
    }

    fun clearPublishError() {
        _publishError.value = null
    }

    // --- User Profile ---

    fun syncUser(user: FirebaseUser) {
        viewModelScope.launch {
            repo.syncUserProfile(user).onFailure {
                showToast("Unable to sync account profile right now.")
            }
        }
    }

    fun updateProfile(context: Context, displayName: String, newPhotoUri: Uri?) {
        val uid = currentUid ?: return
        viewModelScope.launch {
            val encodedPhoto = if (newPhotoUri != null) {
                MediaAndApkHelper.encodeUriToBase64(context, newPhotoUri, maxDimension = 220, jpegQuality = 78)
                    .getOrNull()
            } else null

            repo.updateUserProfile(uid, displayName, encodedPhoto)
                .onSuccess { showToast("Profile updated!") }
                .onFailure { showToast("Failed to update profile.") }
        }
    }

    // --- App Details & Downloads ---

    private fun loadAppDetails(appId: String) {
        detailJob?.cancel()
        val cached = _publishedApps.value.firstOrNull { it.id == appId }
            ?: _myApps.value.firstOrNull { it.id == appId }
            ?: _adminApps.value.firstOrNull { it.id == appId }
        _detailApp.value = cached
        _detailNotFound.value = false
        _detailScreenshots.value = emptyList()
        _detailReviews.value = emptyList()
        _downloadProgress.value = DownloadUiProgress(appId = appId)

        detailJob = viewModelScope.launch {
            launch {
                repo.observeAppById(appId)
                    .catch {
                        if (_detailApp.value == null) _detailNotFound.value = true
                    }
                    .collect { fetched ->
                        _detailApp.value = fetched
                        _detailNotFound.value = (fetched == null)
                    }
            }
            launch {
                repo.observeScreenshots(appId).catch { }.collect { _detailScreenshots.value = it }
            }
            launch {
                repo.observeReviews(appId).catch { }.collect { _detailReviews.value = it }
            }
        }
    }

    fun downloadApk(context: Context, app: StoreApp) {
        val isPublished = app.status == com.example.data.AppStatus.PUBLISHED
        if (!isPublished && !isSuperAdmin) {
            showToast("Only published apps can be downloaded.")
            return
        }
        if (_downloadProgress.value.isDownloading) return
        viewModelScope.launch {
            _downloadProgress.value = DownloadUiProgress(
                appId = app.id,
                progress = 0.05f,
                isDownloading = true,
                statusText = "Preparing secure download..."
            )
            val result = MediaAndApkHelper.downloadAndVerifyApk(
                context = context,
                appId = app.id,
                apkFileName = app.apkFileName,
                apkUrl = app.apkUrl,
                apkChunkCount = app.apkChunkCount,
                expectedSha256 = app.apkSha256,
                fetchChunk = { idx -> repo.fetchApkChunk(app.id, idx) },
                onProgress = { pct ->
                    _downloadProgress.value = _downloadProgress.value.copy(
                        progress = pct,
                        statusText = if (pct >= 0.96f) "Verifying SHA-256 integrity..." else "Downloading APK ${(pct * 100).toInt()}%"
                    )
                }
            )

            result.onSuccess { (file, hash) ->
                _downloadProgress.value = DownloadUiProgress(
                    appId = app.id,
                    progress = 1f,
                    isDownloading = false,
                    statusText = "Saved to Downloads/ZENO_STORE & SHA-256 verified",
                    verifiedFilePath = file.absolutePath
                )
                if (isPublished) {
                    repo.recordDownloadAndIncrement(currentUid, app, hash, "VERIFIED")
                }
                showToast("APK verified & saved to Downloads/ZENO_STORE!")
                MediaAndApkHelper.launchApkInstaller(context, file).onFailure { err ->
                    showToast(
                        err.message?.takeIf { it.isNotBlank() }
                            ?: "Saved in Downloads/ZENO_STORE. Open your Files app to tap and install."
                    )
                }
            }.onFailure { err ->
                val message = err.message ?: "Download failed."
                _downloadProgress.value = DownloadUiProgress(
                    appId = app.id,
                    progress = 0f,
                    isDownloading = false,
                    statusText = "",
                    error = message
                )
                if (isPublished) {
                    repo.recordDownloadAndIncrement(currentUid, app, app.apkSha256, "FAILED")
                }
                showToast(message)
            }
        }
    }

    fun submitReview(appId: String, rating: Int, comment: String) {
        val uid = currentUid
        if (uid.isNullOrBlank()) {
            showToast("Sign in with Google to rate and review apps.")
            return
        }
        val currentApp = _detailApp.value
        if (currentApp != null && currentApp.status != com.example.data.AppStatus.PUBLISHED) {
            showToast("You can review an app only after it is published.")
            return
        }
        val name = _userProfile.value?.displayName?.takeIf { it.isNotBlank() }
            ?: currentEmail?.substringBefore("@")
            ?: "ZENO User"
        viewModelScope.launch {
            repo.submitReview(appId, uid, name, rating, comment.trim().take(1000))
                .onSuccess { showToast("Review submitted!") }
                .onFailure { showToast("Unable to submit review right now.") }
        }
    }

    fun submitReport(app: StoreApp, reason: String, details: String) {
        val uid = currentUid
        if (uid.isNullOrBlank()) {
            showToast("Sign in with Google to report an app.")
            return
        }
        viewModelScope.launch {
            repo.submitReport(app.id, app.name, uid, currentEmail.orEmpty(), reason, details)
                .onSuccess { showToast("Report sent to Super Admin for review.") }
                .onFailure { showToast("Failed to submit report.") }
        }
    }

    // --- Community Chat ---

    fun sendChatMessage(text: String, fallbackPhotoUrl: String = "", onSent: () -> Unit = {}) {
        val uid = currentUid
        if (uid.isNullOrBlank()) {
            val msg = "Please sign in with Google first to send messages."
            _chatError.value = msg
            showToast(msg)
            return
        }
        if (_userProfile.value?.suspended == true) {
            val msg = "Your account is suspended from sending messages."
            _chatError.value = msg
            showToast(msg)
            return
        }
        val clean = text.trim()
        if (clean.isEmpty()) return

        val senderName = _userProfile.value?.displayName?.takeIf { it.isNotBlank() }
            ?: currentEmail?.substringBefore("@")
            ?: "ZENO User"
        val senderPhoto = _userProfile.value?.photoUrl?.takeIf { it.isNotBlank() } ?: fallbackPhotoUrl

        _chatError.value = null
        viewModelScope.launch {
            _isSendingChat.value = true
            try {
                runCatching { Firebase.auth.currentUser?.getIdToken(false)?.await() }
                repo.sendChatMessage(
                    senderId = uid,
                    senderName = senderName,
                    senderEmail = currentEmail.orEmpty(),
                    senderPhotoUrl = senderPhoto,
                    text = clean,
                    isAdmin = isSuperAdmin
                ).onSuccess {
                    _chatError.value = null
                    onSent()
                }.onFailure { err ->
                    val readable = formatSubmissionFailure(err)
                    _chatError.value = readable
                    showToast(readable)
                }
            } finally {
                _isSendingChat.value = false
            }
        }
    }

    fun deleteChatMessage(messageId: String) {
        if (messageId.isBlank()) return
        viewModelScope.launch {
            repo.deleteChatMessage(messageId)
                .onSuccess { showToast("Message deleted.") }
                .onFailure { showToast("Unable to delete this message.") }
        }
    }

    // --- Publishing ---

    fun publishApp(
        context: Context,
        name: String,
        shortDescription: String,
        fullDescription: String,
        category: String,
        isGame: Boolean,
        version: String,
        privacyPolicyUrl: String,
        contactEmail: String,
        iconUri: Uri?,
        screenshotUris: List<Uri>,
        selectedApk: SelectedApkInfo?,
        onSuccess: () -> Unit
    ) {
        val uid = currentUid
        if (uid.isNullOrBlank()) {
            showToast("Please sign in with Google first to publish your app.")
            return
        }
        if (_userProfile.value?.suspended == true) {
            showToast("Your account is suspended from submitting apps.")
            return
        }
        if (name.isBlank() || shortDescription.isBlank() || fullDescription.isBlank() ||
            version.isBlank() || contactEmail.isBlank()
        ) {
            showToast("Please fill in all required app details.")
            return
        }
        if (!contactEmail.trim().contains("@") || !contactEmail.trim().contains(".")) {
            showToast("Please enter a valid contact email address.")
            return
        }
        if (privacyPolicyUrl.isNotBlank() && !privacyPolicyUrl.trim().startsWith("https://", ignoreCase = true)) {
            showToast("Privacy Policy URL must start with https://")
            return
        }
        val mediaError = validateRequiredMedia(hasIcon = iconUri != null, screenshotCount = screenshotUris.size)
        if (mediaError != null) {
            showToast(mediaError)
            return
        }
        if (selectedApk == null) {
            showToast("Please select your .APK file before submitting.")
            return
        }
        if (selectedApk.sizeBytes > MediaAndApkHelper.MAX_STORAGE_APK_BYTES) {
            showToast("APK exceeds the 2 GB maximum upload limit.")
            return
        }

        _publishError.value = null
        _isSubmittingApp.value = true
        _uploadProgress.value = 0.02f
        viewModelScope.launch {
            try {
                // Force-refresh the Firebase Auth ID token so rules always see fresh claims
                val authUser = Firebase.auth.currentUser
                if (authUser == null) {
                    val msg = "Login session expired. Please sign in with Google again."
                    _publishError.value = msg
                    showToast(msg)
                    return@launch
                }
                val tokenRefresh = runCatching { authUser.getIdToken(true).await() }
                if (tokenRefresh.isFailure) {
                    val msg = "Could not refresh login session. Please check your internet or sign in again."
                    _publishError.value = msg
                    showToast(msg)
                    return@launch
                }
                val activeUid = authUser.uid

                val iconB64 = iconUri?.let {
                    MediaAndApkHelper.encodeUriToBase64(
                        context = context,
                        uri = it,
                        maxDimension = 192,
                        jpegQuality = 80,
                        maxBase64Chars = 175_000
                    ).getOrDefault("")
                }.orEmpty()
                if (iconB64.isBlank()) {
                    showToast("Unable to read your App Icon image. Please select another icon.")
                    return@launch
                }

                val shotB64s = screenshotUris.take(4).mapNotNull { uri ->
                    MediaAndApkHelper.encodeUriToBase64(
                        context = context,
                        uri = uri,
                        maxDimension = 640,
                        jpegQuality = 68,
                        maxBase64Chars = 380_000
                    ).getOrNull()
                }
                if (shotB64s.size < REQUIRED_SCREENSHOT_COUNT) {
                    showToast("All $REQUIRED_SCREENSHOT_COUNT screenshots must be valid images. Please re-select the missing photo(s).")
                    return@launch
                }

                val devName = _userProfile.value?.displayName?.takeIf { it.isNotBlank() }
                    ?: currentEmail?.substringBefore("@")
                    ?: "Developer"

                val localFile = selectedApk.localPath.takeIf { it.isNotBlank() }?.let { java.io.File(it) }

                val result = repo.submitAppForReview(
                    ownerId = activeUid,
                    developerName = devName,
                    name = name,
                    shortDescription = shortDescription,
                    fullDescription = fullDescription,
                    category = category,
                    isGame = isGame,
                    version = version,
                    sizeBytes = selectedApk.sizeBytes,
                    apkFileName = selectedApk.fileName,
                    apkSha256 = selectedApk.sha256,
                    localApkFile = localFile,
                    hasLocalApk = localFile != null,
                    iconBase64 = iconB64,
                    screenshotsBase64 = shotB64s,
                    privacyPolicyUrl = privacyPolicyUrl,
                    contactEmail = contactEmail,
                    onUploadProgress = { pct -> _uploadProgress.value = pct }
                )
                result.onSuccess {
                    _publishError.value = null
                    showToast("App submitted for review! Target: 30–60 minutes.")
                    onSuccess()
                }.onFailure { err ->
                    val readable = formatSubmissionFailure(err)
                    _publishError.value = readable
                    showToast(readable)
                }
            } finally {
                _isSubmittingApp.value = false
                _uploadProgress.value = 0f
            }
        }
    }

    fun deleteMyDraftApp(appId: String) {
        viewModelScope.launch {
            repo.deleteDraftApp(appId)
                .onSuccess { showToast("Submission deleted.") }
                .onFailure { showToast("Only unpublished apps can be deleted.") }
        }
    }

    // --- Super Admin ---

    fun adminSetAppStatus(appId: String, status: String, note: String) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            _isAdminBusy.value = true
            repo.adminUpdateAppStatus(appId, status, note)
                .onSuccess { showToast("Status updated to ${com.example.data.AppStatus.label(status)}.") }
                .onFailure { showToast("Admin update failed.") }
            _isAdminBusy.value = false
        }
    }

    fun adminToggleOffer(appId: String, enabled: Boolean, offerText: String) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            repo.adminToggleOffer(appId, enabled, offerText)
                .onSuccess { showToast(if (enabled) "Added to Offers!" else "Removed from Offers.") }
                .onFailure { showToast("Failed to update offer.") }
        }
    }

    fun adminRemoveAppPermanently(appId: String) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            repo.adminDeleteApp(appId)
                .onSuccess { showToast("App deleted permanently.") }
                .onFailure { showToast("Failed to delete app.") }
        }
    }

    fun adminToggleSuspendUser(uid: String, suspended: Boolean) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            repo.adminSetUserSuspended(uid, suspended)
                .onSuccess { showToast(if (suspended) "Account suspended." else "Account restored.") }
                .onFailure { showToast("Failed to update account status.") }
        }
    }

    fun adminSaveConfig(config: StoreConfig) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            _isAdminBusy.value = true
            repo.adminSaveBannerConfig(config)
                .onSuccess { showToast("Featured banner updated live!") }
                .onFailure { showToast("Failed to save banner settings.") }
            _isAdminBusy.value = false
        }
    }

    fun adminAddCategory(name: String, isGame: Boolean) {
        if (!isSuperAdmin || name.isBlank()) return
        viewModelScope.launch {
            repo.adminAddCategory(name, isGame)
                .onSuccess { showToast("Category added.") }
                .onFailure { showToast("Failed to add category.") }
        }
    }

    fun adminDeleteCategory(catId: String) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            repo.adminDeleteCategory(catId)
                .onSuccess { showToast("Category removed.") }
                .onFailure { showToast("Failed to remove category.") }
        }
    }

    fun adminBroadcastNotification(title: String, body: String) {
        if (!isSuperAdmin || title.isBlank() || body.isBlank()) return
        viewModelScope.launch {
            repo.adminSendNotification(title, body, "ALL")
                .onSuccess { showToast("Notification sent to all users!") }
                .onFailure { showToast("Failed to send notification.") }
        }
    }

    fun adminResolveReport(reportId: String, status: String) {
        if (!isSuperAdmin) return
        if (status !in setOf("RESOLVED", "DISMISSED")) return
        viewModelScope.launch {
            repo.adminUpdateReportStatus(reportId, status)
                .onSuccess { showToast("Report marked $status.") }
                .onFailure { showToast("Failed to update report.") }
        }
    }

    companion object {
        const val REQUIRED_SCREENSHOT_COUNT = 4

        fun validateRequiredMedia(hasIcon: Boolean, screenshotCount: Int): String? {
            return when {
                !hasIcon -> "Please select your App Icon before submitting."
                screenshotCount < REQUIRED_SCREENSHOT_COUNT ->
                    "Please add all $REQUIRED_SCREENSHOT_COUNT screenshots next to the App Icon ($screenshotCount/$REQUIRED_SCREENSHOT_COUNT added)."
                else -> null
            }
        }

        fun formatSubmissionFailure(error: Throwable): String {
            val rawMsg = error.message.orEmpty()
            if (rawMsg.contains("Firebase Storage", ignoreCase = true)) {
                return rawMsg
            }
            val pathHint = Regex("\"path\"\\s*:\\s*\"([^\"]+)\"")
                .find(rawMsg)
                ?.groupValues
                ?.getOrNull(1)
                ?.takeIf { it.isNotBlank() }
            val fsError = generateSequence(error) { it.cause }
                .firstOrNull { it is FirebaseFirestoreException } as? FirebaseFirestoreException
            return when (fsError?.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    val where = if (pathHint != null) " at $pathHint" else ""
                    "Submission blocked by security rules (PERMISSION_DENIED$where). Please sign out, sign in again, and retry."
                }
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "Login session expired. Please sign in with Google again."
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "Slow or offline internet (${fsError.code.name}). Please check your connection and retry."
                FirebaseFirestoreException.Code.INVALID_ARGUMENT,
                FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                    "App details or image size exceeded limit (${fsError.code.name}). Try smaller screenshots."
                null -> rawMsg.takeIf { it.isNotBlank() } ?: "Submission failed. Please check your connection and retry."
                else -> "Submission failed (${fsError.code.name}). Please retry."
            }
        }

        fun provideFactory(
            context: Context,
            uid: String?,
            email: String?,
            emailVerified: Boolean
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val dbId = context.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val storage = runCatching { Firebase.storage }.getOrNull()
                return ZenoViewModel(
                    repo = StoreRepository(db, storage),
                    currentUid = uid,
                    currentEmail = email,
                    isEmailVerified = emailVerified
                ) as T
            }
        }
    }
}
