package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.MediaAndApkHelper
import com.example.data.AppReport
import com.example.data.AppStatus
import com.example.data.SUPER_ADMIN_EMAIL
import com.example.data.StoreApp
import com.example.data.StoreCategory
import com.example.data.StoreConfig
import com.example.data.StoreNotification
import com.example.data.StoreUser
import com.example.data.ZenoTab
import com.example.ui.components.ZenoAppIcon
import com.example.ui.components.ZenoBottomBar
import com.example.ui.components.ZenoEmptyStateCard
import com.example.ui.components.ZenoStatusChip
import com.example.ui.components.ZenoUserAvatar
import com.example.ui.theme.ZenoTheme

private enum class AdminTab(val label: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Filled.Dashboard),
    REVIEWS("Apps", Icons.Filled.PendingActions),
    USERS("Users", Icons.Filled.Group),
    BANNER("Banner", Icons.Filled.Image),
    CATEGORIES("Categories", Icons.Filled.Category),
    NOTIFY("Notify", Icons.Filled.Campaign),
    REPORTS("Reports", Icons.Filled.Flag)
}

@Composable
fun AdminDashboardScreen(
    isSuperAdmin: Boolean,
    isBusy: Boolean,
    apps: List<StoreApp>,
    users: List<StoreUser>,
    reports: List<AppReport>,
    categories: List<StoreCategory>,
    notifications: List<StoreNotification>,
    config: StoreConfig,
    adminProfile: StoreUser? = null,
    adminPhotoUrl: String? = null,
    onBack: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onSelectStoreTab: (ZenoTab) -> Unit = { onBack() },
    onOpenApp: (StoreApp) -> Unit,
    onSetAppStatus: (appId: String, status: String, note: String) -> Unit,
    onToggleOffer: (appId: String, enabled: Boolean, offerText: String) -> Unit,
    onDeleteApp: (appId: String) -> Unit,
    onToggleSuspendUser: (uid: String, suspended: Boolean) -> Unit,
    onSaveConfig: (StoreConfig) -> Unit,
    onAddCategory: (name: String, isGame: Boolean) -> Unit,
    onDeleteCategory: (catId: String) -> Unit,
    onBroadcastNotification: (title: String, body: String) -> Unit,
    onResolveReport: (reportId: String, status: String) -> Unit
) {
    val tokens = ZenoTheme.tokens
    var selectedTab by remember { mutableStateOf(AdminTab.OVERVIEW) }

    BackHandler {
        if (selectedTab != AdminTab.OVERVIEW) selectedTab = AdminTab.OVERVIEW else onBack()
    }

    if (!isSuperAdmin) {
        SimpleSubPage(title = "Access Restricted", onBack = onBack) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = null,
                    tint = tokens.red,
                    modifier = Modifier.size(54.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Super Admin Access Only",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Only the verified store owner account can access administrator tools.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.green),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Return Home")
                }
            }
        }
        return
    }

    var rejectTarget by remember { mutableStateOf<StoreApp?>(null) }
    var rejectNote by remember { mutableStateOf("") }
    var offerTarget by remember { mutableStateOf<StoreApp?>(null) }
    var offerTextInput by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<StoreApp?>(null) }

    val pendingCount = remember(apps) {
        apps.count { it.status == AppStatus.SUBMITTED || it.status == AppStatus.UNDER_REVIEW || it.status == AppStatus.APPROVED }
    }
    val publishedCount = remember(apps) { apps.count { it.status == AppStatus.PUBLISHED } }
    val totalDownloads = remember(apps) { apps.sumOf { it.downloadsCount } }
    val openReportsCount = remember(reports) { reports.count { it.status.equals("OPEN", ignoreCase = true) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F6FA))
    ) {
        AdminPurpleHeader(
            profile = adminProfile,
            googlePhotoUrl = adminPhotoUrl,
            unreadCount = notifications.size,
            onMenuClick = onBack,
            onNotificationsClick = onOpenNotifications,
            onProfileClick = onOpenProfile
        )

        if (isBusy) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.greenSoft)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = tokens.green)
                Text("Saving administrator change...", style = MaterialTheme.typography.labelSmall, color = tokens.green)
            }
        }

        // Scrollable tab strip for quick switching across all admin tools
        Surface(color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    FilterChip(
                        selected = selected,
                        onClick = { selectedTab = tab },
                        leadingIcon = {
                            Icon(imageVector = tab.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(
                                text = if (tab == AdminTab.REPORTS && openReportsCount > 0) "${tab.label} ($openReportsCount)" else tab.label
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFEDE9FE),
                            selectedLabelColor = Color(0xFF5B21B6),
                            selectedLeadingIconColor = Color(0xFF5B21B6)
                        ),
                        modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }
        HorizontalDivider(color = tokens.border)

        Column(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                AdminTab.OVERVIEW -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("admin_overview_list"),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        AdminProfileHeroCard(profile = adminProfile, googlePhotoUrl = adminPhotoUrl)
                    }
                    item {
                        AdminKpiGrid(
                            totalUsers = users.size,
                            publishedApps = publishedCount,
                            pendingApprovals = pendingCount,
                            totalDownloads = totalDownloads,
                            onUsersClick = { selectedTab = AdminTab.USERS },
                            onAppsClick = { selectedTab = AdminTab.REVIEWS },
                            onPendingClick = { selectedTab = AdminTab.REVIEWS }
                        )
                    }
                    item {
                        AdminDownloadStatsCard(apps = apps, totalDownloads = totalDownloads)
                    }
                    item {
                        AdminQuickActionsSection(
                            openReportsCount = openReportsCount,
                            onManageApps = { selectedTab = AdminTab.REVIEWS },
                            onManageUsers = { selectedTab = AdminTab.USERS },
                            onManageCategories = { selectedTab = AdminTab.CATEGORIES },
                            onManageBanners = { selectedTab = AdminTab.BANNER },
                            onNotify = { selectedTab = AdminTab.NOTIFY },
                            onReports = { selectedTab = AdminTab.REPORTS }
                        )
                    }
                    item {
                        AdminRecentAppsSection(
                            apps = apps,
                            onViewAll = { selectedTab = AdminTab.REVIEWS },
                            onOpenApp = onOpenApp
                        )
                    }
                    item { Spacer(modifier = Modifier.height(6.dp)) }
                }

                AdminTab.REVIEWS -> AdminReviewsTab(
                    apps = apps,
                    onOpenApp = onOpenApp,
                    onSetStatus = onSetAppStatus,
                    onRequestReject = { app ->
                        rejectTarget = app
                        rejectNote = app.reviewNote
                    },
                    onRequestOffer = { app ->
                        offerTarget = app
                        offerTextInput = app.offerText.ifBlank { "Featured Deal" }
                    },
                    onDisableOffer = { app -> onToggleOffer(app.id, false, "") },
                    onRequestDelete = { app -> deleteTarget = app }
                )

                AdminTab.USERS -> AdminUsersTab(users = users, onToggleSuspend = onToggleSuspendUser)
                AdminTab.BANNER -> AdminBannerTab(config = config, onSave = onSaveConfig)
                AdminTab.CATEGORIES -> AdminCategoriesTab(
                    categories = categories,
                    onAddCategory = onAddCategory,
                    onDeleteCategory = onDeleteCategory
                )
                AdminTab.NOTIFY -> AdminNotifyTab(notifications = notifications, onBroadcast = onBroadcastNotification)
                AdminTab.REPORTS -> AdminReportsTab(
                    reports = reports,
                    onResolve = onResolveReport,
                    onRemoveApp = { appId -> onSetAppStatus(appId, AppStatus.REMOVED, "Removed following report review.") }
                )
            }
        }

        ZenoBottomBar(
            selectedTab = ZenoTab.HOME,
            onSelectTab = onSelectStoreTab
        )
    }

    rejectTarget?.let { app ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Reject \"${app.name}\"") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Explain what the developer needs to fix before resubmitting.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    OutlinedTextField(
                        value = rejectNote,
                        onValueChange = { rejectNote = it },
                        label = { Text("Rejection reason") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetAppStatus(app.id, AppStatus.REJECTED, rejectNote.ifBlank { "Rejected during review." })
                        rejectTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.red)
                ) { Text("Reject") }
            },
            dismissButton = {
                TextButton(onClick = { rejectTarget = null }) { Text("Cancel") }
            }
        )
    }

    offerTarget?.let { app ->
        AlertDialog(
            onDismissRequest = { offerTarget = null },
            title = { Text("Feature Offer: ${app.name}") },
            text = {
                OutlinedTextField(
                    value = offerTextInput,
                    onValueChange = { offerTextInput = it },
                    label = { Text("Offer label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onToggleOffer(app.id, true, offerTextInput.ifBlank { "Featured Deal" })
                        offerTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.green)
                ) { Text("Add to Offers") }
            },
            dismissButton = {
                TextButton(onClick = { offerTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteTarget?.let { app ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete \"${app.name}\"?") },
            text = {
                Text(
                    text = "This permanently deletes the app listing, screenshots, APK chunks, and reviews.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteApp(app.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.red)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminReviewsTab(
    apps: List<StoreApp>,
    onOpenApp: (StoreApp) -> Unit,
    onSetStatus: (String, String, String) -> Unit,
    onRequestReject: (StoreApp) -> Unit,
    onRequestOffer: (StoreApp) -> Unit,
    onDisableOffer: (StoreApp) -> Unit,
    onRequestDelete: (StoreApp) -> Unit
) {
    val tokens = ZenoTheme.tokens
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (apps.isEmpty()) {
            item {
                ZenoEmptyStateCard(
                    title = "No submitted apps yet",
                    subtitle = "New developer submissions will appear here for manual security review and approval."
                )
            }
        } else {
            items(apps, key = { it.id }) { app ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { onOpenApp(app) }
                        ) {
                            ZenoAppIcon(app.name, app.iconBase64, size = 52.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${app.developerName} • ${app.category} • v${app.version}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${app.downloadsCount} downloads • ${MediaAndApkHelper.formatBytes(app.sizeBytes)}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            }
                            ZenoStatusChip(app.status)
                        }
                        if (app.apkSha256.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(10.dp), color = tokens.surface, modifier = Modifier.fillMaxWidth()) {
                                Text("SHA-256: ${app.apkSha256.take(28)}...", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                        if (app.reviewNote.isNotBlank()) {
                            Text("Note: ${app.reviewNote}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdminActionChip(
                                label = "Preview",
                                icon = Icons.Filled.Visibility,
                                tint = Color(0xFF5B21B6),
                                bg = Color(0xFFEDE9FE),
                                testTag = "admin_preview_button_${app.id}"
                            ) { onOpenApp(app) }
                            AdminActionChip("Under Review", Icons.Filled.PendingActions, tokens.amber, tokens.amberSoft) { onSetStatus(app.id, AppStatus.UNDER_REVIEW, "Security checks in progress.") }
                            AdminActionChip("Approve", Icons.Filled.CheckCircle, tokens.blue, tokens.blueSoft) { onSetStatus(app.id, AppStatus.APPROVED, "Approved by Super Admin.") }
                            AdminActionChip("Publish", Icons.Filled.Publish, tokens.green, tokens.greenSoft) { onSetStatus(app.id, AppStatus.PUBLISHED, "Live on ZENO STORE.") }
                            AdminActionChip("Reject", Icons.Filled.Close, tokens.red, tokens.redSoft) { onRequestReject(app) }
                            if (app.status == AppStatus.PUBLISHED) {
                                AdminActionChip("Remove", Icons.Filled.VisibilityOff, tokens.textSecondary, tokens.surfaceVariant) { onSetStatus(app.id, AppStatus.REMOVED, "Removed from public store.") }
                                AdminActionChip(if (app.featuredOffer) "Remove Offer" else "Add Offer", Icons.Filled.LocalOffer, tokens.purple, tokens.purpleSoft) {
                                    if (app.featuredOffer) onDisableOffer(app) else onRequestOffer(app)
                                }
                            }
                            AdminActionChip("Delete", Icons.Filled.DeleteOutline, tokens.red, tokens.redSoft) { onRequestDelete(app) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminActionChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = tint)
        }
    }
}

@Composable
private fun AdminUsersTab(users: List<StoreUser>, onToggleSuspend: (String, Boolean) -> Unit) {
    val tokens = ZenoTheme.tokens
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (users.isEmpty()) {
            item { ZenoEmptyStateCard("No registered users yet", "Users who sign in with Google will appear here.") }
        } else {
            items(users, key = { it.uid.ifBlank { it.id } }) { user ->
                val isOwner = user.email.equals(SUPER_ADMIN_EMAIL, ignoreCase = true)
                val targetUid = user.uid.ifBlank { user.id }
                Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, tokens.border), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ZenoUserAvatar(profile = user, fallbackPhotoUrl = user.photoUrl, size = 46.dp, showRing = isOwner)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.displayName.ifBlank { user.email.substringBefore("@") }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(user.email, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(shape = RoundedCornerShape(50), color = if (isOwner) tokens.amberSoft else tokens.greenSoft) {
                                    Text(if (isOwner) "SUPER ADMIN" else "USER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (isOwner) tokens.amber else tokens.green, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                                if (user.suspended) {
                                    Surface(shape = RoundedCornerShape(50), color = tokens.redSoft) {
                                        Text("SUSPENDED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.red, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                }
                            }
                        }
                        if (!isOwner) {
                            OutlinedButton(
                                onClick = { onToggleSuspend(targetUid, !user.suspended) },
                                border = BorderStroke(1.dp, if (user.suspended) tokens.green else tokens.red),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(if (user.suspended) Icons.Filled.CheckCircle else Icons.Filled.Block, contentDescription = null, tint = if (user.suspended) tokens.green else tokens.red, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (user.suspended) "Restore" else "Suspend", color = if (user.suspended) tokens.green else tokens.red)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBannerTab(config: StoreConfig, onSave: (StoreConfig) -> Unit) {
    val tokens = ZenoTheme.tokens
    var title by remember(config.bannerTitle) { mutableStateOf(config.bannerTitle) }
    var subtitle by remember(config.bannerSubtitle) { mutableStateOf(config.bannerSubtitle) }
    var cta by remember(config.bannerCta) { mutableStateOf(config.bannerCta) }
    var enabled by remember(config.bannerEnabled) { mutableStateOf(config.bannerEnabled) }
    var reviewTarget by remember(config.reviewTargetMinutes) { mutableStateOf(config.reviewTargetMinutes) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, tokens.border), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Home Featured Banner", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Banner on Home", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = enabled, onCheckedChange = { enabled = it }, colors = SwitchDefaults.colors(checkedTrackColor = tokens.green))
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Banner Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Banner Subtitle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cta, onValueChange = { cta = it }, label = { Text("Button Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = reviewTarget, onValueChange = { reviewTarget = it }, label = { Text("Target Review Time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSave(config.copy(bannerTitle = title.ifBlank { "Top Free Games" }, bannerSubtitle = subtitle.ifBlank { "Play More, Enjoy More!" }, bannerCta = cta.ifBlank { "Explore Games" }, bannerEnabled = enabled, reviewTargetMinutes = reviewTarget.ifBlank { "30-60 minutes" }))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.green),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_banner_button")
                    ) { Text("Save Banner Live", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun AdminCategoriesTab(categories: List<StoreCategory>, onAddCategory: (String, Boolean) -> Unit, onDeleteCategory: (String) -> Unit) {
    val tokens = ZenoTheme.tokens
    var name by remember { mutableStateOf("") }
    var isGame by remember { mutableStateOf(false) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, tokens.border), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Add Store Category", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isGame, onClick = { isGame = false }, label = { Text("App Category") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = tokens.greenSoft, selectedLabelColor = tokens.green))
                        FilterChip(selected = isGame, onClick = { isGame = true }, label = { Text("Game Category") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = tokens.greenSoft, selectedLabelColor = tokens.green))
                    }
                    Button(
                        onClick = { if (name.isNotBlank()) { onAddCategory(name.trim(), isGame); name = "" } },
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.green),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Icon(Icons.Filled.Add, contentDescription = null); Spacer(modifier = Modifier.width(6.dp)); Text("Add Category") }
                }
            }
        }
        if (categories.isEmpty()) {
            item { ZenoEmptyStateCard("Using default categories", "Add custom categories above to override the default App and Game tabs.") }
        } else {
            items(categories, key = { it.id }) { cat ->
                Surface(shape = RoundedCornerShape(14.dp), color = Color.White, border = BorderStroke(1.dp, tokens.border), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(if (cat.isGame) "Game category" else "App category", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                        IconButton(onClick = { onDeleteCategory(cat.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete category", tint = tokens.red)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminNotifyTab(notifications: List<StoreNotification>, onBroadcast: (String, String) -> Unit) {
    val tokens = ZenoTheme.tokens
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, tokens.border), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Broadcast Notification", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Notification Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message Body") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { if (title.isNotBlank() && body.isNotBlank()) { onBroadcast(title.trim(), body.trim()); title = ""; body = "" } },
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.green),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null); Spacer(modifier = Modifier.width(8.dp)); Text("Send to All Users", fontWeight = FontWeight.Bold) }
                }
            }
        }
        if (notifications.isEmpty()) {
            item { ZenoEmptyStateCard("No notifications sent yet", "Announcements sent from here appear instantly in every user's bell feed.") }
        } else {
            items(notifications, key = { it.id }) { n ->
                Surface(shape = RoundedCornerShape(14.dp), color = Color.White, border = BorderStroke(1.dp, tokens.border), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = tokens.green)
                        Column {
                            Text(n.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(n.body, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminReportsTab(reports: List<AppReport>, onResolve: (String, String) -> Unit, onRemoveApp: (String) -> Unit) {
    val tokens = ZenoTheme.tokens
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (reports.isEmpty()) {
            item { ZenoEmptyStateCard("No app reports", "Safety or policy reports submitted by users will appear here.") }
        } else {
            items(reports, key = { it.id }) { report ->
                Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, tokens.border), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(report.appName.ifBlank { report.appId }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Surface(shape = RoundedCornerShape(50), color = if (report.status == "OPEN") tokens.redSoft else tokens.greenSoft) {
                                Text(report.status, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (report.status == "OPEN") tokens.red else tokens.green, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        Text("Reason: ${report.reason}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                        if (report.details.isNotBlank()) Text(report.details, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        Text("Reporter: ${report.reporterEmail.ifBlank { report.reporterId }}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdminActionChip("Resolve", Icons.Filled.CheckCircle, tokens.green, tokens.greenSoft) { onResolve(report.id, "RESOLVED") }
                            AdminActionChip("Dismiss", Icons.Filled.Close, tokens.textSecondary, tokens.surfaceVariant) { onResolve(report.id, "DISMISSED") }
                            if (report.appId.isNotBlank()) {
                                AdminActionChip("Remove App", Icons.Filled.VisibilityOff, tokens.red, tokens.redSoft) { onRemoveApp(report.appId) }
                            }
                        }
                    }
                }
            }
        }
    }
}
