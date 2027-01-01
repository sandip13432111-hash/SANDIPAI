package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.MediaAndApkHelper
import com.example.data.AppStatus
import com.example.data.DownloadRecord
import com.example.data.STORE_NAME
import com.example.data.StoreApp
import com.example.data.StoreNotification
import com.example.data.StoreUser
import com.example.ui.components.ZenoAppIcon
import com.example.ui.components.ZenoEmptyStateCard
import com.example.ui.components.ZenoStatusChip
import com.example.ui.components.ZenoUserAvatar
import com.example.ui.theme.ZenoTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountMenuBottomSheet(
    profile: StoreUser?,
    userEmail: String?,
    googlePhotoUrl: String?,
    isSuperAdmin: Boolean,
    unreadCount: Int,
    onDismiss: () -> Unit,
    onManageProfile: () -> Unit,
    onOpenMyApps: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit,
    onPublishApp: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val tokens = ZenoTheme.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Account",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = tokens.textSecondary)
                }
            }

            // Profile card matching mockup
            Surface(
                onClick = onManageProfile,
                shape = RoundedCornerShape(18.dp),
                color = tokens.surface,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ZenoUserAvatar(profile = profile, fallbackPhotoUrl = googlePhotoUrl, size = 54.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName?.ifBlank { "ZENO User" }
                                    ?: if (userEmail != null) userEmail.substringBefore("@") else "Guest User",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = userEmail ?: "Sign in to publish & sync",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                            if (isSuperAdmin) {
                                Text(
                                    text = "SUPER ADMIN",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = tokens.amber
                                )
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = tokens.textSecondary)
                    }

                    if (userEmail == null) {
                        Button(
                            onClick = onSignIn,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.green),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("menu_google_sign_in_button")
                        ) {
                            Icon(Icons.Filled.AccountCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign in with Google")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onManageProfile,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Manage your Google Account")
                        }
                    }
                }
            }

            AccountMenuRow(Icons.Filled.Apps, "My apps & games", onClick = onOpenMyApps)
            AccountMenuRow(Icons.Filled.DownloadDone, "Downloads", onClick = onOpenDownloads)
            AccountMenuRow(
                icon = Icons.Filled.Notifications,
                label = "Notifications",
                badgeCount = unreadCount,
                onClick = onOpenNotifications
            )
            AccountMenuRow(Icons.Filled.Shield, "ZENO Play Protect (SHA-256)", onClick = onOpenDownloads)
            AccountMenuRow(Icons.Filled.Settings, "Settings", onClick = onOpenSettings)
            AccountMenuRow(Icons.AutoMirrored.Filled.HelpOutline, "Help & feedback", onClick = onOpenHelp)

            // Prominent red-outlined PUBLISH YOUR APP card button (matching attached mockup!)
            Surface(
                onClick = onPublishApp,
                shape = RoundedCornerShape(16.dp),
                color = tokens.bg,
                border = BorderStroke(1.8.dp, tokens.red),
                modifier = Modifier.fillMaxWidth().testTag("menu_publish_app_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.RocketLaunch,
                        contentDescription = null,
                        tint = tokens.red,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PUBLISH YOUR APP",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Make your app available on $STORE_NAME",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = tokens.textPrimary)
                }
            }

            if (userEmail != null) {
                HorizontalDivider(color = tokens.border)
                AccountMenuRow(
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    label = "Sign out",
                    tint = tokens.red,
                    onClick = onSignOut
                )
            }
        }
    }
}

@Composable
private fun AccountMenuRow(
    icon: ImageVector,
    label: String,
    badgeCount: Int = 0,
    tint: Color = ZenoTheme.tokens.textPrimary,
    onClick: () -> Unit
) {
    val tokens = ZenoTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = tint, modifier = Modifier.weight(1f))
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(tokens.red)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(badgeCount.toString(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
            }
        }
    }
}

@Composable
fun ProfileScreen(
    profile: StoreUser?,
    userEmail: String?,
    googlePhotoUrl: String?,
    isSuperAdmin: Boolean,
    onBack: () -> Unit,
    onSave: (String, Uri?) -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = ZenoTheme.tokens
    var name by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) pickedPhotoUri = uri }

    SimpleSubPage(title = "Manage Profile", onBack = onBack) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ZenoUserAvatar(
                profile = if (pickedPhotoUri != null) null else profile,
                fallbackPhotoUrl = pickedPhotoUri?.toString() ?: googlePhotoUrl,
                size = 96.dp
            )
            if (userEmail == null) {
                Text("Sign in with Google to manage your profile and upload a photo.", color = tokens.textSecondary)
                Button(onClick = onSignIn, colors = ButtonDefaults.buttonColors(containerColor = tokens.green), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Text("Sign in with Google")
                }
            } else {
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (pickedPhotoUri != null) "New Photo Selected" else "Upload Profile Picture")
                }
                Text(userEmail, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                Surface(shape = RoundedCornerShape(50), color = if (isSuperAdmin) tokens.amberSoft else tokens.greenSoft) {
                    Text(
                        text = if (isSuperAdmin) "ROLE: SUPER ADMIN" else "ROLE: USER",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isSuperAdmin) tokens.amber else tokens.green,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSave(name.ifBlank { userEmail.substringBefore("@") }, pickedPhotoUri) },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.green),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Save Profile")
                }
                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Sign Out", color = tokens.red)
                }
            }
        }
    }
}

@Composable
fun MyAppsScreen(
    myApps: List<StoreApp>,
    onBack: () -> Unit,
    onOpenApp: (StoreApp) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onPublishNew: () -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = ZenoTheme.tokens
    SimpleSubPage(title = "My Apps & Games", onBack = onBack) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(
                    onClick = onPublishNew,
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.green),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Publish New App")
                }
            }
            if (myApps.isEmpty()) {
                item {
                    ZenoEmptyStateCard(
                        title = "No submitted apps yet",
                        subtitle = "Apps you submit show Submitted, Under Review, Approved, Published, or Rejected status here."
                    )
                }
            } else {
                items(myApps, key = { it.id }) { app ->
                    Surface(
                        onClick = { onOpenApp(app) },
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.bg,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ZenoAppIcon(app.name, app.iconBase64, size = 50.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text("v${app.version} • ${app.category}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                }
                                ZenoStatusChip(app.status)
                            }
                            if (app.reviewNote.isNotBlank()) {
                                Text("Admin note: ${app.reviewNote}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                            }
                            if (app.status != AppStatus.PUBLISHED) {
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { onDeleteDraft(app.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = tokens.red)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Delete", color = tokens.red)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadsScreen(
    records: List<DownloadRecord>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = ZenoTheme.tokens
    val context = LocalContext.current
    SimpleSubPage(title = "Downloads & Integrity", onBack = onBack) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedButton(
                    onClick = { MediaAndApkHelper.openDownloadsFolder(context) },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("downloads_open_folder_button")
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Downloads / ZENO_STORE")
                }
            }
            if (records.isEmpty()) {
                item {
                    ZenoEmptyStateCard(
                        title = "No downloads yet",
                        subtitle = "Verified APK downloads and SHA-256 integrity logs appear here."
                    )
                }
            } else {
                items(records, key = { it.id }) { rec ->
                    val localFile by produceState<java.io.File?>(initialValue = null, rec.appId, rec.sha256, rec.status) {
                        value = if (rec.status == "VERIFIED") {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                MediaAndApkHelper.findDownloadedApk(
                                    context = context,
                                    appId = rec.appId,
                                    expectedSha256 = rec.sha256,
                                    verifyHash = false
                                )
                            }
                        } else null
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.surface,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = if (rec.status == "VERIFIED") tokens.green else tokens.red
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${rec.appName} v${rec.version}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("${MediaAndApkHelper.formatBytes(rec.sizeBytes)} • ${rec.status}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                if (rec.sha256.isNotBlank()) {
                                    Text("SHA-256: ${rec.sha256.take(20)}...", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                }
                            }
                            val apkFile = localFile
                            if (apkFile != null) {
                                OutlinedButton(
                                    onClick = { MediaAndApkHelper.launchApkInstaller(context, apkFile) },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Filled.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Install")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<StoreNotification>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = ZenoTheme.tokens
    SimpleSubPage(title = "Notifications", onBack = onBack) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (notifications.isEmpty()) {
                item {
                    ZenoEmptyStateCard(
                        title = "No notifications yet",
                        subtitle = "Announcements and review updates from ZENO STORE will appear here."
                    )
                }
            } else {
                items(notifications, key = { it.id }) { n ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.surface,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                            Text(n.body, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsInfoScreen(
    reviewTarget: String,
    isSuperAdmin: Boolean,
    notificationsEnabled: Boolean = true,
    onEnableNotifications: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onOpenAdmin: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = ZenoTheme.tokens
    SimpleSubPage(title = "Settings & Info", onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isSuperAdmin) {
                Surface(
                    onClick = onOpenAdmin,
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.amberSoft,
                    border = BorderStroke(1.5.dp, tokens.amber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_admin_panel_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tokens.amber.copy(alpha = 0.16f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = "Super Admin Panel",
                                    tint = tokens.amber,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Admin Panel",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Manage apps, users, banners, categories & reports",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open Admin Panel",
                            tint = tokens.textPrimary
                        )
                    }
                }
            }

            // Notifications & Downloads quick preferences
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tokens.surface,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onEnableNotifications)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("settings_notifications_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = null,
                            tint = if (notificationsEnabled) tokens.green else tokens.amber
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Message Notifications",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = if (notificationsEnabled) "Enabled for community messages" else "Tap to turn on alerts",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (notificationsEnabled) tokens.green else tokens.amber
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = tokens.textSecondary
                        )
                    }
                    HorizontalDivider(color = tokens.border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenDownloads)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("settings_downloads_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            tint = tokens.blue
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Downloads & Integrity",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Saved APKs in Downloads/ZENO_STORE",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = tokens.textSecondary
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tokens.greenSoft,
                border = BorderStroke(1.dp, tokens.green.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_shield_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "ZENO Shield Active",
                        tint = tokens.green,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "ZENO Shield Active",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "• Admin Panel locked strictly to verified owner Google account\n" +
                                "• Screen-capture protection on Admin Panel & unpublished apps\n" +
                                "• Real .APK-only validation (HTML/HTM & fake APKs blocked)\n" +
                                "• HTTPS-only network, backup extraction lock & SHA-256 checks\n" +
                                "• Private emails hidden from public Community Chat",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tokens.surface,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("$STORE_NAME v1.0", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Your Apps, Your World.", style = MaterialTheme.typography.bodySmall, color = tokens.green)
                    Text("Review target: $reviewTarget after security checks. Never automatic approval.", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    Text("Security: Google Sign-In via Firebase Auth, hardened Firestore rules, Firebase Storage APK uploads (up to 2 GB) with SHA-256 verification.", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }
            }
        }
    }
}

@Composable
fun SimpleSubPage(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    val tokens = ZenoTheme.tokens
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = tokens.textPrimary
            )
        }
        HorizontalDivider(color = tokens.border)
        content()
    }
}
