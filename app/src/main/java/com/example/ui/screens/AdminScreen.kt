package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminAccess
import com.example.data.AppConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.theme.SandipTheme
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminScreen(
    adminEmail: String,
    appConfig: AppConfig,
    usersState: UiState<List<UserProfile>>,
    isSavingConfig: Boolean,
    onBack: () -> Unit,
    onSaveConfig: (
        announcement: String,
        announcementEnabled: Boolean,
        voiceStudioEnabled: Boolean,
        imageGenEnabled: Boolean,
        maintenanceMode: Boolean
    ) -> Unit,
    onDeleteUser: (String) -> Unit,
    onOpenFirebaseConsole: () -> Unit
) {
    BackHandler { onBack() }
    val tokens = SandipTheme.tokens

    var announcement by remember { mutableStateOf(appConfig.announcement) }
    var announcementEnabled by remember { mutableStateOf(appConfig.announcementEnabled) }
    var voiceStudioEnabled by remember { mutableStateOf(appConfig.voiceStudioEnabled) }
    var imageGenEnabled by remember { mutableStateOf(appConfig.imageGenEnabled) }
    var maintenanceMode by remember { mutableStateOf(appConfig.maintenanceMode) }
    var searchQuery by remember { mutableStateOf("") }
    var pendingDeleteUser by remember { mutableStateOf<UserProfile?>(null) }

    LaunchedEffect(appConfig) {
        announcement = appConfig.announcement
        announcementEnabled = appConfig.announcementEnabled
        voiceStudioEnabled = appConfig.voiceStudioEnabled
        imageGenEnabled = appConfig.imageGenEnabled
        maintenanceMode = appConfig.maintenanceMode
    }

    val hasChanges = announcement != appConfig.announcement ||
        announcementEnabled != appConfig.announcementEnabled ||
        voiceStudioEnabled != appConfig.voiceStudioEnabled ||
        imageGenEnabled != appConfig.imageGenEnabled ||
        maintenanceMode != appConfig.maintenanceMode

    val totalUsersCount = when (usersState) {
        is UiState.Success -> usersState.data.size.toString()
        is UiState.Loading -> "…"
        is UiState.Error -> "!"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bgDeep)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("admin_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = tokens.textPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Admin Panel",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.textPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tokens.gold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, tokens.gold.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = tokens.gold,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "OWNER",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = tokens.gold
                            )
                        }
                    }
                }
                Text(
                    text = adminEmail,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onOpenFirebaseConsole,
                modifier = Modifier.testTag("admin_console_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open Firebase Console",
                    tint = tokens.cyan
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Stats strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminStatCard(
                        title = "Users",
                        value = totalUsersCount,
                        icon = Icons.Filled.People,
                        accent = tokens.cyan,
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatCard(
                        title = "App Status",
                        value = if (appConfig.maintenanceMode) "Paused" else "Live",
                        icon = if (appConfig.maintenanceMode) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                        accent = if (appConfig.maintenanceMode) tokens.amber else tokens.emerald,
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatCard(
                        title = "Security",
                        value = "Locked",
                        icon = Icons.Filled.AdminPanelSettings,
                        accent = tokens.gold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Live Announcement card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.panel,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Campaign,
                                    contentDescription = null,
                                    tint = tokens.cyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Home Announcement Banner",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary
                                )
                            }
                            Switch(
                                checked = announcementEnabled,
                                onCheckedChange = { announcementEnabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = tokens.cyan
                                ),
                                modifier = Modifier.testTag("admin_announcement_switch")
                            )
                        }
                        OutlinedTextField(
                            value = announcement,
                            onValueChange = { announcement = it.take(300) },
                            placeholder = { Text("Example: New Bunty Style AI voice is live!") },
                            supportingText = {
                                Text(
                                    text = "${announcement.length}/300",
                                    color = tokens.textMuted
                                )
                            },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = tokens.cyan,
                                unfocusedBorderColor = tokens.border,
                                focusedContainerColor = tokens.bgDeep,
                                unfocusedContainerColor = tokens.bgDeep,
                                focusedTextColor = tokens.textPrimary,
                                unfocusedTextColor = tokens.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_announcement_input")
                        )
                    }
                }
            }

            // Live Feature Controls card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.panel,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = tokens.gold,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Live App Controls",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary
                            )
                        }

                        AdminToggleRow(
                            icon = Icons.Filled.RecordVoiceOver,
                            iconTint = tokens.cyan,
                            title = "AI Voice Studio",
                            subtitle = "Enable voice generator for all users",
                            checked = voiceStudioEnabled,
                            onCheckedChange = { voiceStudioEnabled = it },
                            tag = "admin_voice_toggle"
                        )
                        HorizontalDivider(color = tokens.border.copy(alpha = 0.6f))
                        AdminToggleRow(
                            icon = Icons.Filled.Image,
                            iconTint = tokens.violet,
                            title = "AI Image Generator",
                            subtitle = "Enable image generation for all users",
                            checked = imageGenEnabled,
                            onCheckedChange = { imageGenEnabled = it },
                            tag = "admin_image_toggle"
                        )
                        HorizontalDivider(color = tokens.border.copy(alpha = 0.6f))
                        AdminToggleRow(
                            icon = Icons.Filled.Warning,
                            iconTint = if (maintenanceMode) tokens.amber else tokens.textMuted,
                            title = "Maintenance Mode",
                            subtitle = "Show maintenance notice to non-admin users",
                            checked = maintenanceMode,
                            onCheckedChange = { maintenanceMode = it },
                            tag = "admin_maintenance_toggle"
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                onSaveConfig(
                                    announcement,
                                    announcementEnabled,
                                    voiceStudioEnabled,
                                    imageGenEnabled,
                                    maintenanceMode
                                )
                            },
                            enabled = !isSavingConfig && (hasChanges || appConfig.updatedBy.isBlank()),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.cyan,
                                contentColor = Color(0xFF06101B)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_save_config_button")
                        ) {
                            if (isSavingConfig) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF06101B)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Publishing…", fontWeight = FontWeight.Bold)
                            } else {
                                Text(
                                    text = if (hasChanges || appConfig.updatedBy.isBlank()) "Save & Publish Live" else "All Changes Live",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Users Directory Header + Search
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Registered Users",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Private chats remain protected",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textMuted
                        )
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search users by name or email...") },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = tokens.textMuted)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.cyan,
                            unfocusedBorderColor = tokens.border,
                            focusedContainerColor = tokens.panel,
                            unfocusedContainerColor = tokens.panel,
                            focusedTextColor = tokens.textPrimary,
                            unfocusedTextColor = tokens.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_user_search_input")
                    )
                }
            }

            // Users list states
            when (usersState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = tokens.cyan)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = tokens.danger.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, tokens.danger.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = usersState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.danger,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val filteredUsers = usersState.data.filter { profile ->
                        searchQuery.isBlank() ||
                            profile.email.contains(searchQuery, ignoreCase = true) ||
                            profile.displayName.contains(searchQuery, ignoreCase = true)
                    }
                    if (filteredUsers.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = tokens.panel,
                                border = BorderStroke(1.dp, tokens.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (searchQuery.isBlank()) "No users synced yet." else "No matching users found.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredUsers, key = { it.id.ifBlank { it.userId } }) { profile ->
                            val isOwnerRow = AdminAccess.isAdmin(profile.email)
                            UserDirectoryRow(
                                profile = profile,
                                isOwnerRow = isOwnerRow,
                                onRequestDelete = { pendingDeleteUser = profile }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDeleteUser?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteUser = null },
            containerColor = tokens.panel,
            title = { Text("Remove User Entry?", color = tokens.textPrimary) },
            text = {
                Text(
                    text = "This removes ${target.email} from the Admin directory list.",
                    color = tokens.textMuted
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteUser = null }) {
                    Text("Cancel", color = tokens.textMuted)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uid = target.id.ifBlank { target.userId }
                        pendingDeleteUser = null
                        onDeleteUser(uid)
                    }
                ) {
                    Text("Remove", color = tokens.danger)
                }
            }
        )
    }
}

@Composable
private fun AdminStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = SandipTheme.tokens
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.16f), tokens.panel)
                )
            )
            .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = tokens.textPrimary,
            maxLines = 1
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun AdminToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    val tokens = SandipTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconTint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = tokens.cyan
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun UserDirectoryRow(
    profile: UserProfile,
    isOwnerRow: Boolean,
    onRequestDelete: () -> Unit
) {
    val tokens = SandipTheme.tokens
    val initial = profile.displayName.firstOrNull()?.uppercaseChar()?.toString()
        ?: profile.email.firstOrNull()?.uppercaseChar()?.toString()
        ?: "U"
    val formattedDate = remember(profile.lastSeenAt) {
        profile.lastSeenAt?.toDate()?.let { date ->
            SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(date)
        } ?: "Active recently"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tokens.panel,
        border = BorderStroke(1.dp, if (isOwnerRow) tokens.gold.copy(alpha = 0.55f) else tokens.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (isOwnerRow) tokens.gold.copy(alpha = 0.22f)
                        else tokens.blue.copy(alpha = 0.22f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isOwnerRow) tokens.gold else tokens.cyan
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = profile.displayName.ifBlank { "SANDIP AI User" },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isOwnerRow) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = tokens.gold.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "ADMIN",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = tokens.gold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = profile.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Last active: $formattedDate",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.cyan.copy(alpha = 0.8f)
                )
            }
            if (!isOwnerRow) {
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.testTag("admin_delete_user_${profile.userId}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Remove user from directory",
                        tint = tokens.danger
                    )
                }
            }
        }
    }
}
