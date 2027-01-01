package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

const val SUPER_ADMIN_EMAIL = "sandip13432111@gmail.com"
const val STORE_NAME = "ZENO STORE"
const val STORE_TAGLINE = "Your Apps, Your World."

fun isSuperAdminAccount(
    uid: String?,
    email: String?,
    isEmailVerified: Boolean
): Boolean {
    if (uid.isNullOrBlank()) return false
    return isEmailVerified && email.equals(SUPER_ADMIN_EMAIL, ignoreCase = true)
}

val DEFAULT_APP_CATEGORIES = listOf(
    "Tools", "Productivity", "Social", "Entertainment", "Education",
    "Photography", "Music & Audio", "Finance", "Lifestyle", "Health & Fitness"
)

val DEFAULT_GAME_CATEGORIES = listOf(
    "Action", "Arcade", "Racing", "Strategy", "Puzzle",
    "Adventure", "Sports", "Simulation", "Role Playing", "Casual"
)

object AppStatus {
    const val SUBMITTED = "SUBMITTED"
    const val UNDER_REVIEW = "UNDER_REVIEW"
    const val APPROVED = "APPROVED"
    const val PUBLISHED = "PUBLISHED"
    const val REJECTED = "REJECTED"
    const val REMOVED = "REMOVED"

    fun label(status: String): String = when (status) {
        SUBMITTED -> "Submitted"
        UNDER_REVIEW -> "Under Review"
        APPROVED -> "Approved"
        PUBLISHED -> "Published"
        REJECTED -> "Rejected"
        REMOVED -> "Removed"
        else -> status
    }
}

sealed class UiState<out T> {
    data object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}

enum class ZenoTab(val label: String) {
    HOME("Home"),
    GAMES("Games"),
    CHAT("Chat"),
    APPS("Apps"),
    OFFERS("Offers")
}

sealed class ZenoScreen {
    data class MainTabs(val tab: ZenoTab = ZenoTab.HOME) : ZenoScreen()
    data class AppDetails(val appId: String) : ZenoScreen()
    data object PublishApp : ZenoScreen()
    data object MyApps : ZenoScreen()
    data object Downloads : ZenoScreen()
    data object Notifications : ZenoScreen()
    data object Profile : ZenoScreen()
    data object Settings : ZenoScreen()
    data object AdminDashboard : ZenoScreen()
}

@Keep
@IgnoreExtraProperties
data class StoreUser(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoBase64: String = "",
    val photoUrl: String = "",
    val role: String = "USER",
    val suspended: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DownloadRecord(
    @DocumentId val id: String = "",
    val appId: String = "",
    val appName: String = "",
    val version: String = "",
    val sizeBytes: Long = 0L,
    val sha256: String = "",
    val status: String = "VERIFIED",
    val downloadedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreApp(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val developerName: String = "",
    val name: String = "",
    val packageHint: String = "",
    val shortDescription: String = "",
    val fullDescription: String = "",
    val category: String = "Tools",
    val isGame: Boolean = false,
    val version: String = "1.0.0",
    val sizeBytes: Long = 0L,
    val apkFileName: String = "",
    val apkSha256: String = "",
    val apkUrl: String = "",
    val apkChunkCount: Int = 0,
    val hasLocalApk: Boolean = false,
    val iconBase64: String = "",
    val screenshotsCount: Int = 0,
    val privacyPolicyUrl: String = "",
    val contactEmail: String = "",
    val status: String = AppStatus.SUBMITTED,
    val reviewNote: String = "",
    val featuredOffer: Boolean = false,
    val offerText: String = "",
    val downloadsCount: Long = 0L,
    val ratingSum: Long = 0L,
    val ratingCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val averageRating: Float
        get() = if (ratingCount > 0L) (ratingSum.toFloat() / ratingCount.toFloat()) else 0f
}

@Keep
@IgnoreExtraProperties
data class AppScreenshot(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val order: Int = 0,
    val imageBase64: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppReport(
    @DocumentId val id: String = "",
    val appId: String = "",
    val appName: String = "",
    val reporterId: String = "",
    val reporterEmail: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val isGame: Boolean = false,
    val order: Int = 0,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val targetUserId: String = "ALL",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreConfig(
    val bannerTitle: String = "Top Free Games",
    val bannerSubtitle: String = "Play More, Enjoy More!",
    val bannerCta: String = "Explore Games",
    val bannerEnabled: Boolean = true,
    val reviewTargetMinutes: String = "30-60 minutes",
    val updatedAt: Timestamp? = null
)

data class DownloadUiProgress(
    val appId: String = "",
    val progress: Float = 0f,
    val isDownloading: Boolean = false,
    val statusText: String = "",
    val verifiedFilePath: String? = null,
    val error: String? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderEmail: String = "",
    val senderPhotoUrl: String = "",
    val text: String = "",
    val isAdmin: Boolean = false,
    val createdAt: Timestamp? = null
)

data class SelectedApkInfo(
    val uriString: String,
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String,
    val localPath: String
)
