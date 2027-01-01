package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.core.MediaAndApkHelper
import com.example.data.AppStatus
import com.example.data.ChatMessage
import com.example.data.DownloadUiProgress
import com.example.data.STORE_NAME
import com.example.data.SUPER_ADMIN_EMAIL
import com.example.data.StoreApp
import com.example.data.StoreConfig
import com.example.data.ZenoTab
import com.example.data.isSuperAdminAccount
import com.example.ui.components.ZenoBottomBar
import com.example.ui.screens.AccountMenuBottomSheet
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AppDetailsScreen
import com.example.ui.screens.CatalogTabScreen
import com.example.ui.screens.CommunityChatScreen
import com.example.ui.screens.HomeStoreScreen
import com.example.ui.screens.LoginGateScreen
import com.example.ui.screens.PublishAppScreen
import com.example.ui.ZenoViewModel
import com.example.ui.screens.SettingsInfoScreen
import com.example.ui.screens.ZenoSplashScreen
import com.example.ui.theme.ZenoStoreTheme
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ZenoStoreQaTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun app_name_matches_zeno_store() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(STORE_NAME, context.getString(R.string.app_name))
    }

    @Test
    fun media_helper_formats_sizes_and_hashes_sha256_accurately() {
        assertEquals("Size pending", MediaAndApkHelper.formatBytes(0L))
        assertEquals("512 B", MediaAndApkHelper.formatBytes(512L))
        assertEquals("2 KB", MediaAndApkHelper.formatBytes(2048L))
        assertEquals("1.0 MB", MediaAndApkHelper.formatBytes(1024L * 1024L))
        assertNull(MediaAndApkHelper.decodeBase64Bitmap(""))
        assertNull(MediaAndApkHelper.decodeBase64Bitmap("   "))

        val tmp = File.createTempFile("zeno_hash_", ".apk")
        try {
            tmp.writeText("abc")
            // Standard SHA-256("abc")
            assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                MediaAndApkHelper.computeSha256(tmp)
            )
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun store_models_calculate_ratings_and_status_labels() {
        val app = StoreApp(id = "1", name = "Test", ratingSum = 13L, ratingCount = 3L)
        assertEquals(13f / 3f, app.averageRating, 0.001f)
        assertEquals(0f, StoreApp().averageRating, 0.001f)
        assertEquals("Submitted", AppStatus.label(AppStatus.SUBMITTED))
        assertEquals("Under Review", AppStatus.label(AppStatus.UNDER_REVIEW))
        assertEquals("Approved", AppStatus.label(AppStatus.APPROVED))
        assertEquals("Published", AppStatus.label(AppStatus.PUBLISHED))
        assertEquals("Rejected", AppStatus.label(AppStatus.REJECTED))
    }

    @Test
    fun home_screen_initially_shows_zero_fake_apps() {
        composeRule.setContent {
            ZenoStoreTheme {
                HomeStoreScreen(
                    apps = emptyList(),
                    config = StoreConfig(),
                    searchQuery = "",
                    onSearchChange = {},
                    onExploreGames = {},
                    onExploreApps = {},
                    onOpenApp = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hero_games_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("store_search_input").assertIsDisplayed()
        val emptyNodes = composeRule.onAllNodesWithText("No apps available yet").fetchSemanticsNodes()
        assertTrue("Expected empty-state placeholders on Home screen", emptyNodes.isNotEmpty())
    }

    @Test
    fun catalog_tabs_show_empty_state_when_no_apps_published() {
        composeRule.setContent {
            ZenoStoreTheme {
                CatalogTabScreen(
                    tab = ZenoTab.GAMES,
                    apps = emptyList(),
                    adminCategories = emptyList(),
                    searchQuery = "",
                    onSearchChange = {},
                    onOpenApp = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No apps available yet").assertIsDisplayed()
    }

    @Test
    fun account_menu_hides_admin_button_for_regular_user_and_shows_publish() {
        composeRule.setContent {
            ZenoStoreTheme {
                AccountMenuBottomSheet(
                    profile = null,
                    userEmail = "regular@example.com",
                    googlePhotoUrl = null,
                    isSuperAdmin = false,
                    unreadCount = 0,
                    onDismiss = {},
                    onManageProfile = {},
                    onOpenMyApps = {},
                    onOpenDownloads = {},
                    onOpenNotifications = {},
                    onOpenSettings = {},
                    onOpenHelp = {},
                    onPublishApp = {},
                    onSignIn = {},
                    onSignOut = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_publish_app_button").performScrollTo().assertIsDisplayed()
        assertTrue(
            "Admin Panel button must not appear in Account menu",
            composeRule.onAllNodesWithText("Admin Panel").fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Regular users must never see Super Admin Dashboard button",
            composeRule.onAllNodesWithText("Super Admin Dashboard").fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun account_menu_keeps_admin_panel_inside_settings_only() {
        composeRule.setContent {
            ZenoStoreTheme {
                AccountMenuBottomSheet(
                    profile = null,
                    userEmail = SUPER_ADMIN_EMAIL,
                    googlePhotoUrl = null,
                    isSuperAdmin = true,
                    unreadCount = 0,
                    onDismiss = {},
                    onManageProfile = {},
                    onOpenMyApps = {},
                    onOpenDownloads = {},
                    onOpenNotifications = {},
                    onOpenSettings = {},
                    onOpenHelp = {},
                    onPublishApp = {},
                    onSignIn = {},
                    onSignOut = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertTrue(
            "Admin Panel entry belongs inside Settings, not directly in Account menu",
            composeRule.onAllNodesWithText("Super Admin Dashboard").fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Admin Panel entry belongs inside Settings, not directly in Account menu",
            composeRule.onAllNodesWithText("Admin Panel").fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun settings_hides_admin_panel_option_for_non_admin_user() {
        composeRule.setContent {
            ZenoStoreTheme {
                SettingsInfoScreen(
                    reviewTarget = "30-60 minutes",
                    isSuperAdmin = false,
                    onOpenAdmin = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertTrue(
            "Non-admin users must never see Admin Panel option in Settings",
            composeRule.onAllNodesWithText("Admin Panel").fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun settings_shows_admin_panel_option_for_verified_super_admin() {
        var adminOpened = false
        composeRule.setContent {
            ZenoStoreTheme {
                SettingsInfoScreen(
                    reviewTarget = "30-60 minutes",
                    isSuperAdmin = true,
                    onOpenAdmin = { adminOpened = true },
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_admin_panel_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_admin_panel_button").performClick()
        assertTrue("Expected Admin Panel button click in Settings to open dashboard", adminOpened)
    }

    @Test
    fun admin_dashboard_blocks_non_admin_and_renders_for_super_admin() {
        composeRule.setContent {
            ZenoStoreTheme {
                AdminDashboardScreen(
                    isSuperAdmin = false,
                    isBusy = false,
                    apps = emptyList(),
                    users = emptyList(),
                    reports = emptyList(),
                    categories = emptyList(),
                    notifications = emptyList(),
                    config = StoreConfig(),
                    onBack = {},
                    onOpenApp = {},
                    onSetAppStatus = { _, _, _ -> },
                    onToggleOffer = { _, _, _ -> },
                    onDeleteApp = {},
                    onToggleSuspendUser = { _, _ -> },
                    onSaveConfig = {},
                    onAddCategory = { _, _ -> },
                    onDeleteCategory = {},
                    onBroadcastNotification = { _, _ -> },
                    onResolveReport = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Super Admin Access Only").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun admin_dashboard_renders_redesigned_overview_with_live_empty_data() {
        composeRule.setContent {
            ZenoStoreTheme {
                AdminDashboardScreen(
                    isSuperAdmin = true,
                    isBusy = false,
                    apps = emptyList(),
                    users = emptyList(),
                    reports = emptyList(),
                    categories = emptyList(),
                    notifications = emptyList(),
                    config = StoreConfig(),
                    onBack = {},
                    onOpenApp = {},
                    onSetAppStatus = { _, _, _ -> },
                    onToggleOffer = { _, _, _ -> },
                    onDeleteApp = {},
                    onToggleSuspendUser = { _, _ -> },
                    onSaveConfig = {},
                    onAddCategory = { _, _ -> },
                    onDeleteCategory = {},
                    onBroadcastNotification = { _, _ -> },
                    onResolveReport = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        val list = composeRule.onNodeWithTag("admin_overview_list")
        list.performScrollToNode(hasText("Total Users"))
        composeRule.onNodeWithText("Total Users").assertIsDisplayed()
        composeRule.onNodeWithText("Published Apps").assertIsDisplayed()
        composeRule.onNodeWithText("Pending Approvals").assertIsDisplayed()
        composeRule.onNodeWithText("Total Downloads").assertIsDisplayed()
        list.performScrollToNode(hasText("Download Statistics"))
        composeRule.onNodeWithText("Download Statistics").assertIsDisplayed()
        list.performScrollToNode(hasText("Quick Actions"))
        composeRule.onNodeWithText("Quick Actions").assertIsDisplayed()
        list.performScrollToNode(hasText("Recent Submitted Apps"))
        composeRule.onNodeWithText("Recent Submitted Apps").assertIsDisplayed()
        list.performScrollToNode(hasText("No apps available yet"))
        composeRule.onNodeWithText("No apps available yet").assertIsDisplayed()
    }

    @Test
    fun publish_screen_has_direct_apk_picker_and_no_https_apk_url_field() {
        composeRule.setContent {
            ZenoStoreTheme {
                PublishAppScreen(
                    isSignedIn = true,
                    defaultEmail = "dev@example.com",
                    adminCategories = emptyList(),
                    isSubmitting = false,
                    uploadProgress = 0f,
                    reviewTargetText = "30-60 minutes",
                    onBack = {},
                    onSignInClick = {},
                    onShowToast = {},
                    onSubmit = { _, _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pick_app_icon_button").assertIsDisplayed()
        composeRule.onNodeWithTag("screenshot_slot_1").assertIsDisplayed()
        composeRule.onNodeWithTag("screenshot_slot_2").assertIsDisplayed()
        composeRule.onNodeWithTag("screenshot_slot_3").assertIsDisplayed()
        composeRule.onNodeWithTag("screenshot_slot_4").assertIsDisplayed()
        composeRule.onNodeWithTag("pick_apk_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("submit_for_review_button").performScrollTo().assertIsDisplayed()
        assertTrue(
            "HTTPS APK URL input must not appear on Publish screen",
            composeRule.onAllNodesWithText("Direct HTTPS APK URL (for multi-device downloads)")
                .fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun app_details_shows_not_found_state_instead_of_infinite_spinner() {
        composeRule.setContent {
            ZenoStoreTheme {
                AppDetailsScreen(
                    app = null,
                    isNotFound = true,
                    screenshots = emptyList(),
                    reviews = emptyList(),
                    downloadProgress = DownloadUiProgress(),
                    isSignedIn = true,
                    onBack = {},
                    onDownloadClick = {},
                    onSubmitReview = { _, _ -> },
                    onSubmitReport = { _, _, _ -> },
                    onShowToast = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("App not found or unavailable.").assertIsDisplayed()
        composeRule.onNodeWithText("Go Back").assertIsDisplayed()
    }

    @Test
    fun super_admin_email_restriction_allows_only_verified_owner_email() {
        assertEquals("sandip13432111@gmail.com", SUPER_ADMIN_EMAIL)
        assertTrue(isSuperAdminAccount("u1", "sandip13432111@gmail.com", true))
        assertTrue(isSuperAdminAccount("u1", "SANDIP13432111@GMAIL.COM", true))
        assertFalse(isSuperAdminAccount("u1", "sandip13432111@gmail.com", false))
        assertFalse(isSuperAdminAccount("u2", "other@gmail.com", true))
        assertFalse(isSuperAdminAccount("", "sandip13432111@gmail.com", true))
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun login_gate_screen_shows_google_sign_in_and_handles_click_and_error() {
        var signInClicked = false
        composeRule.setContent {
            ZenoStoreTheme {
                LoginGateScreen(
                    isSigningIn = false,
                    errorMessage = "Network error. Try again.",
                    onContinueWithGoogle = { signInClicked = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_gate_screen").assertIsDisplayed()
        composeRule.onNodeWithText("ZENO STORE").assertIsDisplayed()
        composeRule.onNodeWithText("Continue with Google").assertIsDisplayed()
        composeRule.onNodeWithText("Network error. Try again.").assertIsDisplayed()
        composeRule.onNodeWithTag("login_gate_google_button").performClick()
        assertTrue("Expected Continue with Google click callback", signInClicked)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun login_gate_screen_shows_loading_state_while_signing_in() {
        composeRule.setContent {
            ZenoStoreTheme {
                LoginGateScreen(
                    isSigningIn = true,
                    errorMessage = null,
                    onContinueWithGoogle = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Signing in...").assertIsDisplayed()
    }

    @Test
    fun format_submission_failure_returns_specific_actionable_reasons() {
        val denied = IllegalStateException(
            """{"error":"PERMISSION_DENIED","operationType":"create","path":"apps/a1/screenshots/shot_0"}""",
            FirebaseFirestoreException("Denied", FirebaseFirestoreException.Code.PERMISSION_DENIED)
        )
        val deniedMsg = ZenoViewModel.formatSubmissionFailure(denied)
        assertTrue(deniedMsg.contains("PERMISSION_DENIED"))
        assertTrue(deniedMsg.contains("apps/a1/screenshots/shot_0"))

        val offline = FirebaseFirestoreException("Offline", FirebaseFirestoreException.Code.UNAVAILABLE)
        assertTrue(ZenoViewModel.formatSubmissionFailure(offline).contains("UNAVAILABLE"))

        val expired = FirebaseFirestoreException("Expired", FirebaseFirestoreException.Code.UNAUTHENTICATED)
        assertTrue(ZenoViewModel.formatSubmissionFailure(expired).contains("session expired", ignoreCase = true))

        val tooBig = FirebaseFirestoreException("Too big", FirebaseFirestoreException.Code.INVALID_ARGUMENT)
        assertTrue(ZenoViewModel.formatSubmissionFailure(tooBig).contains("INVALID_ARGUMENT"))

        val storageMissing = IllegalStateException(
            "Firebase Storage is not enabled yet. Enable Storage in Firebase Console."
        )
        assertEquals(
            "Firebase Storage is not enabled yet. Enable Storage in Firebase Console.",
            ZenoViewModel.formatSubmissionFailure(storageMissing)
        )
        assertEquals(2L * 1024L * 1024L * 1024L, MediaAndApkHelper.MAX_STORAGE_APK_BYTES)
    }

    @Test
    fun publish_requires_app_icon_and_all_four_screenshots() {
        assertTrue(ZenoViewModel.validateRequiredMedia(hasIcon = false, screenshotCount = 4)!!.contains("App Icon"))
        assertTrue(ZenoViewModel.validateRequiredMedia(hasIcon = true, screenshotCount = 0)!!.contains("0/4"))
        assertTrue(ZenoViewModel.validateRequiredMedia(hasIcon = true, screenshotCount = 3)!!.contains("3/4"))
        assertNull(ZenoViewModel.validateRequiredMedia(hasIcon = true, screenshotCount = 4))
    }

    @Test
    fun bottom_bar_places_chat_option_in_exact_center() {
        assertEquals(5, ZenoTab.entries.size)
        assertEquals(ZenoTab.CHAT, ZenoTab.entries[2])

        var selected: ZenoTab? = null
        composeRule.setContent {
            ZenoStoreTheme {
                ZenoBottomBar(
                    selectedTab = ZenoTab.HOME,
                    unreadChatCount = 3,
                    onSelectTab = { selected = it }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_chat").assertIsDisplayed()
        composeRule.onNodeWithText("3").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_chat").performClick()
        assertEquals(ZenoTab.CHAT, selected)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun community_chat_screen_shows_notification_prompt_and_messages() {
        composeRule.setContent {
            ZenoStoreTheme {
                CommunityChatScreen(
                    messages = listOf(
                        ChatMessage(id = "m1", senderId = "admin", senderName = "ZENO Admin", text = "Welcome!", isAdmin = true),
                        ChatMessage(id = "m2", senderId = "me", senderName = "Sandip", text = "Hello everyone!")
                    ),
                    currentUid = "me",
                    isSuperAdmin = false,
                    isSending = false,
                    notificationsEnabled = false,
                    onEnableNotifications = {},
                    onSendMessage = { _, _ -> },
                    onDeleteMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_enable_notifications_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Welcome!").assertIsDisplayed()
        composeRule.onNodeWithText("Admin").assertIsDisplayed()
        composeRule.onNodeWithText("Hello everyone!").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_message_input").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_send_button").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun community_chat_screen_prompts_google_sign_in_when_signed_out() {
        var signInTriggered = false
        composeRule.setContent {
            ZenoStoreTheme {
                CommunityChatScreen(
                    messages = emptyList(),
                    currentUid = null,
                    isSuperAdmin = false,
                    isSending = false,
                    chatError = null,
                    notificationsEnabled = true,
                    onEnableNotifications = {},
                    onSignInClick = { signInTriggered = true },
                    onSendMessage = { _, _ -> },
                    onDeleteMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_sign_in_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_send_button").performClick()
        assertTrue("Expected tapping Send while signed out to trigger Google Sign-In", signInTriggered)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun splash_screen_renders_branding_and_security_badge() {
        composeRule.setContent {
            ZenoStoreTheme {
                ZenoSplashScreen()
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("zeno_splash_screen").assertIsDisplayed()
        composeRule.onNodeWithText("ZENO STORE").assertIsDisplayed()
        composeRule.onNodeWithText("Your Apps, Your World.").assertIsDisplayed()
        composeRule.onNodeWithText("SHA-256 Verified · Safe Downloads").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun settings_screen_shows_notifications_and_downloads_shortcuts() {
        var notifClicked = false
        var downloadsClicked = false
        composeRule.setContent {
            ZenoStoreTheme {
                SettingsInfoScreen(
                    reviewTarget = "30-60 minutes",
                    isSuperAdmin = false,
                    notificationsEnabled = false,
                    onEnableNotifications = { notifClicked = true },
                    onOpenDownloads = { downloadsClicked = true },
                    onOpenAdmin = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_notifications_button").performClick()
        composeRule.onNodeWithTag("settings_downloads_button").performClick()
        assertTrue("Expected Notifications shortcut click", notifClicked)
        assertTrue("Expected Downloads shortcut click", downloadsClicked)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun app_details_shows_share_button_for_published_app() {
        composeRule.setContent {
            ZenoStoreTheme {
                AppDetailsScreen(
                    app = StoreApp(
                        id = "app1",
                        name = "Sample Tool",
                        developerName = "Zeno Dev",
                        status = AppStatus.PUBLISHED
                    ),
                    isNotFound = false,
                    screenshots = emptyList(),
                    reviews = emptyList(),
                    downloadProgress = DownloadUiProgress(),
                    isSignedIn = true,
                    onBack = {},
                    onDownloadClick = {},
                    onSubmitReview = { _, _ -> },
                    onSubmitReport = { _, _, _ -> },
                    onShowToast = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("details_share_button").assertIsDisplayed()
    }

    @Test
    fun apk_validation_allows_real_apk_and_blocks_html_htm_or_renamed_html() {
        val validZipMagic = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
        val htmlMagic = "<!DO".toByteArray()

        val valid = MediaAndApkHelper.isAllowedApkFile(
            fileName = "my_game.apk",
            mimeType = "application/vnd.android.package-archive",
            headerBytes = validZipMagic
        )
        assertTrue("Expected genuine .apk with ZIP header to be allowed", valid.first)

        val htmlExt = MediaAndApkHelper.isAllowedApkFile(
            fileName = "index.html",
            mimeType = "text/html",
            headerBytes = htmlMagic
        )
        assertFalse("Expected .html file to be rejected", htmlExt.first)
        assertTrue(htmlExt.second!!.contains("HTML", ignoreCase = true))

        val htmExt = MediaAndApkHelper.isAllowedApkFile(
            fileName = "page.htm",
            mimeType = "application/octet-stream",
            headerBytes = validZipMagic
        )
        assertFalse("Expected .htm file to be rejected", htmExt.first)

        val renamedHtml = MediaAndApkHelper.isAllowedApkFile(
            fileName = "fake_game.apk",
            mimeType = "application/vnd.android.package-archive",
            headerBytes = htmlMagic
        )
        assertFalse("Expected HTML disguised as .apk to be rejected", renamedHtml.first)
        assertTrue(renamedHtml.second!!.contains("HTML", ignoreCase = true))

        val tmpApk = File.createTempFile("zeno_real_", ".apk")
        val tmpHtml = File.createTempFile("zeno_fake_", ".apk")
        try {
            tmpApk.writeBytes(validZipMagic + byteArrayOf(0x14, 0x00, 0x00, 0x00))
            tmpHtml.writeText("<!DOCTYPE html><html></html>")
            assertTrue(MediaAndApkHelper.hasValidApkMagicHeader(tmpApk))
            assertFalse(MediaAndApkHelper.hasValidApkMagicHeader(tmpHtml))
        } finally {
            tmpApk.delete()
            tmpHtml.delete()
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun admin_dashboard_apps_tab_shows_preview_button_and_opens_full_app() {
        val sampleApp = StoreApp(
            id = "sub_1",
            name = "Sky Runner",
            developerName = "Indie Studio",
            category = "Action",
            version = "1.2.0",
            status = AppStatus.SUBMITTED
        )
        var previewedApp: StoreApp? = null
        composeRule.setContent {
            ZenoStoreTheme {
                AdminDashboardScreen(
                    isSuperAdmin = true,
                    isBusy = false,
                    apps = listOf(sampleApp),
                    users = emptyList(),
                    reports = emptyList(),
                    categories = emptyList(),
                    notifications = emptyList(),
                    config = StoreConfig(),
                    onBack = {},
                    onOpenApp = { previewedApp = it },
                    onSetAppStatus = { _, _, _ -> },
                    onToggleOffer = { _, _, _ -> },
                    onDeleteApp = {},
                    onToggleSuspendUser = { _, _ -> },
                    onSaveConfig = {},
                    onAddCategory = { _, _ -> },
                    onDeleteCategory = {},
                    onBroadcastNotification = { _, _ -> },
                    onResolveReport = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_tab_reviews").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_preview_button_sub_1").assertIsDisplayed().performClick()
        assertEquals("sub_1", previewedApp?.id)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun app_details_admin_preview_allows_test_download_and_publish() {
        var publishedStatus: String? = null
        var publishedAppId: String? = null
        val pendingApp = StoreApp(
            id = "pending_1",
            name = "Zeno Puzzle",
            developerName = "Dev One",
            status = AppStatus.SUBMITTED,
            apkUrl = "https://firebasestorage.googleapis.com/v0/b/demo/o/zeno.apk?alt=media"
        )
        composeRule.setContent {
            ZenoStoreTheme {
                AppDetailsScreen(
                    app = pendingApp,
                    isNotFound = false,
                    screenshots = emptyList(),
                    reviews = emptyList(),
                    downloadProgress = DownloadUiProgress(),
                    isSignedIn = true,
                    isSuperAdmin = true,
                    onBack = {},
                    onDownloadClick = {},
                    onSubmitReview = { _, _ -> },
                    onSubmitReport = { _, _, _ -> },
                    onAdminSetStatus = { id, status, _ ->
                        publishedAppId = id
                        publishedStatus = status
                    },
                    onShowToast = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_preview_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Admin Preview Mode").assertIsDisplayed()
        composeRule.onNodeWithText("Download & Test").assertIsDisplayed()
        composeRule.onNodeWithTag("chrome_download_button").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_preview_publish_button").performClick()
        assertEquals("pending_1", publishedAppId)
        assertEquals(AppStatus.PUBLISHED, publishedStatus)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun app_details_published_shows_install_and_chrome_download_for_https_apk() {
        composeRule.setContent {
            ZenoStoreTheme {
                AppDetailsScreen(
                    app = StoreApp(
                        id = "pub_1",
                        name = "Turbo Racer",
                        developerName = "Speed Labs",
                        status = AppStatus.PUBLISHED,
                        apkUrl = "https://firebasestorage.googleapis.com/v0/b/demo/o/racer.apk?alt=media"
                    ),
                    isNotFound = false,
                    screenshots = emptyList(),
                    reviews = emptyList(),
                    downloadProgress = DownloadUiProgress(),
                    isSignedIn = true,
                    isSuperAdmin = false,
                    onBack = {},
                    onDownloadClick = {},
                    onSubmitReview = { _, _ -> },
                    onSubmitReport = { _, _, _ -> },
                    onShowToast = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Install").assertIsDisplayed()
        composeRule.onNodeWithTag("chrome_download_button").assertIsDisplayed()
        assertTrue(
            "Regular users must not see Admin Preview Mode",
            composeRule.onAllNodesWithText("Admin Preview Mode").fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun trusted_https_apk_url_blocks_http_javascript_localhost_and_html() {
        assertTrue(
            MediaAndApkHelper.isTrustedHttpsApkUrl(
                "https://firebasestorage.googleapis.com/v0/b/gen-lang.firebasestorage.app/o/app.apk?alt=media"
            )
        )
        assertFalse(MediaAndApkHelper.isTrustedHttpsApkUrl("http://example.com/app.apk"))
        assertFalse(MediaAndApkHelper.isTrustedHttpsApkUrl("javascript:alert(1)"))
        assertFalse(MediaAndApkHelper.isTrustedHttpsApkUrl("https://localhost/app.apk"))
        assertFalse(MediaAndApkHelper.isTrustedHttpsApkUrl("https://127.0.0.1/app.apk"))
        assertFalse(MediaAndApkHelper.isTrustedHttpsApkUrl("https://example.com/index.html"))
        assertFalse(MediaAndApkHelper.isTrustedHttpsApkUrl("https://example.com/page.htm"))
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun settings_screen_shows_zeno_shield_active_card() {
        composeRule.setContent {
            ZenoStoreTheme {
                SettingsInfoScreen(
                    reviewTarget = "30-60 minutes",
                    isSuperAdmin = false,
                    onOpenAdmin = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_shield_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("ZENO Shield Active").assertIsDisplayed()
    }
}
