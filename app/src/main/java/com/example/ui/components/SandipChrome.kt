package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppScreen
import com.example.data.ChatMessage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SandipTheme

@Composable
fun SandipBrandLogo(
    size: Dp,
    modifier: Modifier = Modifier,
    glowAlpha: Float = 0.55f
) {
    val tokens = SandipTheme.tokens
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_sandip_logo_1798468464220)
    } else null

    Box(
        modifier = modifier.size(size + 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size + 32.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            tokens.magenta.copy(alpha = glowAlpha * 0.8f),
                            tokens.violet.copy(alpha = glowAlpha * 0.55f),
                            tokens.cyan.copy(alpha = glowAlpha * 0.35f),
                            Color.Transparent
                        )
                    )
                )
        )
        AsyncImage(
            model = R.drawable.ic_sandip_logo_1798468464220,
            contentDescription = "SANDIP AI Logo",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.28f))
                .border(
                    width = 1.6.dp,
                    brush = Brush.linearGradient(
                        listOf(tokens.cyan, tokens.violet, tokens.magenta, tokens.gold)
                    ),
                    shape = RoundedCornerShape(size * 0.28f)
                )
        )
    }
}

@Composable
fun SandipAvatar(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val tokens = SandipTheme.tokens
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_sandip_avatar_1798468466678)
    } else null

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.sweepGradient(
                    listOf(tokens.cyan, tokens.blue, tokens.violet, tokens.magenta, tokens.gold, tokens.emerald, tokens.cyan)
                )
            )
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.img_sandip_avatar_1798468466678,
            contentDescription = "SANDIP AI Profile Avatar",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
        )
    }
}

@Composable
fun ProBadgePill(
    label: String = "Pro",
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = SandipTheme.tokens
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        tokens.magenta.copy(alpha = 0.28f),
                        tokens.violet.copy(alpha = 0.28f),
                        tokens.cyan.copy(alpha = 0.22f)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.horizontalGradient(listOf(tokens.magenta, tokens.gold, tokens.cyan)),
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WorkspacePremium,
                contentDescription = null,
                tint = tokens.gold,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary
            )
        }
    }
}

@Composable
fun SandipBottomBar(
    currentScreen: AppScreen,
    onSelectScreen: (AppScreen) -> Unit,
    onCenterNewChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = SandipTheme.tokens
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    listOf(
                        tokens.panel.copy(alpha = 0.98f),
                        tokens.panelElevated.copy(alpha = 0.96f),
                        tokens.panel.copy(alpha = 0.98f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        tokens.cyan.copy(alpha = 0.65f),
                        tokens.violet.copy(alpha = 0.65f),
                        tokens.magenta.copy(alpha = 0.65f),
                        tokens.gold.copy(alpha = 0.65f),
                        tokens.emerald.copy(alpha = 0.65f)
                    )
                ),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                label = "Home",
                selected = currentScreen == AppScreen.HOME,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                activeTint = tokens.cyan,
                tag = "nav_home",
                onClick = { onSelectScreen(AppScreen.HOME) }
            )
            BottomNavItem(
                label = "History",
                selected = currentScreen == AppScreen.HISTORY,
                selectedIcon = Icons.Filled.History,
                unselectedIcon = Icons.Outlined.History,
                activeTint = tokens.magenta,
                tag = "nav_history",
                onClick = { onSelectScreen(AppScreen.HISTORY) }
            )
            // Center glowing rainbow crown action button
            Box(
                modifier = Modifier
                    .offset(y = (-8).dp)
                    .size(58.dp)
                    .shadow(18.dp, CircleShape, ambientColor = tokens.magenta, spotColor = tokens.cyan)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            listOf(
                                tokens.cyan,
                                tokens.blue,
                                tokens.violet,
                                tokens.magenta,
                                tokens.amber,
                                tokens.gold,
                                tokens.emerald,
                                tokens.cyan
                            )
                        )
                    )
                    .border(2.5.dp, tokens.bgDeep, CircleShape)
                    .clickable(onClick = onCenterNewChat)
                    .testTag("nav_center_crown"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = "New AI Chat",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            BottomNavItem(
                label = "Tools",
                selected = currentScreen == AppScreen.TOOLS,
                selectedIcon = Icons.Filled.GridView,
                unselectedIcon = Icons.Outlined.GridView,
                activeTint = tokens.amber,
                tag = "nav_tools",
                onClick = { onSelectScreen(AppScreen.TOOLS) }
            )
            BottomNavItem(
                label = "Settings",
                selected = currentScreen == AppScreen.SETTINGS,
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                activeTint = tokens.emerald,
                tag = "nav_settings",
                onClick = { onSelectScreen(AppScreen.SETTINGS) }
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    activeTint: Color,
    tag: String,
    onClick: () -> Unit
) {
    val tokens = SandipTheme.tokens
    val tint = if (selected) activeTint else tokens.textMuted
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) activeTint.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
fun SandipDrawerContent(
    modelLabel: String,
    userEmail: String?,
    isAdmin: Boolean = false,
    onClose: () -> Unit,
    onNewChat: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onOpenAdmin: (() -> Unit)? = null,
    onCredits: () -> Unit,
    onAbout: () -> Unit,
    onShare: () -> Unit,
    onRate: () -> Unit,
    onPrivacy: () -> Unit,
    onReplaySplash: (() -> Unit)? = null,
    onLogout: (() -> Unit)? = null
) {
    val tokens = SandipTheme.tokens
    ModalDrawerSheet(
        drawerContainerColor = tokens.bgDeep,
        drawerContentColor = tokens.textPrimary,
        modifier = Modifier.widthIn(max = 310.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("drawer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Menu",
                        tint = tokens.textMuted
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SandipAvatar(size = 86.dp)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "SANDIP AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Verified",
                        tint = tokens.blue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = userEmail ?: modelLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                ProBadgePill(label = if (isAdmin) "Admin Owner" else "Pro Plan")
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = tokens.border.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(10.dp))

            if (isAdmin && onOpenAdmin != null) {
                DrawerMenuRow(Icons.Filled.Shield, "Admin Panel", tokens.gold) { onOpenAdmin() }
            }
            DrawerMenuRow(Icons.Filled.AddCircleOutline, "New Chat", tokens.cyan) { onNewChat() }
            DrawerMenuRow(Icons.Filled.History, "Chat History", tokens.blue) { onNavigate(AppScreen.HISTORY) }
            DrawerMenuRow(Icons.Filled.Image, "AI Image Generator", tokens.violet) { onNavigate(AppScreen.IMAGE_GEN) }
            DrawerMenuRow(Icons.Filled.RecordVoiceOver, "AI Voice Generator", tokens.cyan) { onNavigate(AppScreen.VOICE_GEN) }
            DrawerMenuRow(Icons.Filled.Mic, "Voice Chat", tokens.cyan) { onNavigate(AppScreen.VOICE_CHAT) }
            DrawerMenuRow(Icons.Filled.Description, "PDF Reader", tokens.rose) { onNavigate(AppScreen.PDF_READER) }
            DrawerMenuRow(Icons.Filled.Code, "Coding Assistant", tokens.emerald) { onNavigate(AppScreen.CODING) }
            DrawerMenuRow(Icons.Filled.AccountBalanceWallet, "Credits & Usage", tokens.gold) { onCredits() }
            DrawerMenuRow(Icons.Filled.Settings, "Settings", tokens.blue) { onNavigate(AppScreen.SETTINGS) }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = tokens.border.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(6.dp))

            if (onReplaySplash != null) {
                DrawerMenuRow(Icons.Filled.AutoAwesome, "Loading Screen", tokens.magenta) { onReplaySplash() }
            }
            DrawerMenuRow(Icons.Filled.Info, "About App", tokens.textMuted) { onAbout() }
            DrawerMenuRow(Icons.Filled.Share, "Share App", tokens.textMuted) { onShare() }
            DrawerMenuRow(Icons.Filled.StarOutline, "Rate Us", tokens.textMuted) { onRate() }
            DrawerMenuRow(Icons.Filled.PrivacyTip, "Privacy Policy", tokens.textMuted) { onPrivacy() }

            if (onLogout != null) {
                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    onClick = onLogout,
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.danger.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, tokens.danger.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("drawer_logout_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = null,
                            tint = tokens.danger,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Logout",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.danger
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun DrawerMenuRow(
    icon: ImageVector,
    title: String,
    iconTint: Color,
    onClick: () -> Unit
) {
    val tokens = SandipTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.16f))
                .border(1.dp, iconTint.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = tokens.textPrimary
        )
    }
}

@Composable
fun GlowingComposerBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onAttachClick: () -> Unit,
    placeholder: String = "Type your message...",
    isGenerating: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = SandipTheme.tokens
    val hasText = value.isNotBlank()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (hasText) 18.dp else 10.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = tokens.magenta.copy(alpha = 0.45f),
                spotColor = tokens.cyan.copy(alpha = 0.4f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(tokens.panel, tokens.panelElevated.copy(alpha = 0.96f))
                )
            )
            .border(
                width = if (hasText) 1.6.dp else 1.2.dp,
                brush = Brush.horizontalGradient(
                    if (hasText) listOf(tokens.cyan, tokens.violet, tokens.magenta, tokens.gold)
                    else listOf(
                        tokens.cyan.copy(alpha = 0.55f),
                        tokens.violet.copy(alpha = 0.5f),
                        tokens.magenta.copy(alpha = 0.55f)
                    )
                ),
                shape = RoundedCornerShape(28.dp)
            )
            .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onAttachClick,
            modifier = Modifier.testTag("composer_attach_button")
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tokens.bgDeep.copy(alpha = 0.65f))
                    .border(1.dp, tokens.border.copy(alpha = 0.8f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AttachFile,
                    contentDescription = "Attach file or image",
                    tint = tokens.cyan,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 10.dp, horizontal = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary),
                cursorBrush = SolidColor(tokens.cyan),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (!isGenerating) onSend() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("composer_input")
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        when {
                            isGenerating -> listOf(tokens.panelElevated, tokens.border)
                            hasText -> listOf(tokens.magenta, tokens.violet, tokens.cyan)
                            else -> listOf(tokens.violet, tokens.blue, tokens.cyan)
                        }
                    )
                )
                .clickable(enabled = !isGenerating, onClick = onSend)
                .testTag("composer_send_button"),
            contentAlignment = Alignment.Center
        ) {
            if (isGenerating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = tokens.cyan
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun FormattedMessageBubble(
    message: ChatMessage,
    isStreaming: Boolean = false,
    onCopyToast: () -> Unit = {},
    onPreviewHtml: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = SandipTheme.tokens
    val isUser = message.role == "user"
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (!isUser) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(tokens.cyan, tokens.blue, tokens.violet))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = "SANDIP AI",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    ),
                    color = tokens.cyan
                )
                if (isStreaming) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(tokens.cyan.copy(alpha = 0.16f))
                            .border(0.8.dp, tokens.cyan.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Writing...",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = tokens.cyan
                        )
                    }
                }
            }
        }

        val bubbleShape = RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = if (isUser) 20.dp else 6.dp,
            bottomEnd = if (isUser) 6.dp else 20.dp
        )

        Box(
            modifier = Modifier
                .widthIn(max = if (isUser) 300.dp else 340.dp)
                .shadow(
                    elevation = if (isUser) 10.dp else 4.dp,
                    shape = bubbleShape,
                    ambientColor = if (isUser) tokens.blue.copy(alpha = 0.45f) else Color.Black,
                    spotColor = if (isUser) tokens.violet.copy(alpha = 0.35f) else Color.Black
                )
                .clip(bubbleShape)
                .background(
                    if (isUser) {
                        Brush.linearGradient(listOf(tokens.blue, tokens.violet, tokens.magenta))
                    } else {
                        Brush.verticalGradient(
                            listOf(tokens.panelElevated.copy(alpha = 0.96f), tokens.panel.copy(alpha = 0.95f))
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    brush = if (isUser) {
                        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.35f), tokens.gold.copy(alpha = 0.3f)))
                    } else {
                        Brush.linearGradient(listOf(tokens.cyan.copy(alpha = 0.45f), tokens.magenta.copy(alpha = 0.35f), tokens.border))
                    },
                    shape = bubbleShape
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp)) {
                if (!message.attachmentName.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = message.attachmentName,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val parts = message.text.split("```")
                parts.forEachIndexed { index, part ->
                    if (index % 2 == 1) {
                        val hasNewline = part.contains('\n')
                        val lang = if (hasNewline) {
                            part.substringBefore('\n', "").trim().takeIf { it.isNotEmpty() && it.length <= 16 && !it.contains(' ') }
                        } else null
                        val cleanCode = if (hasNewline && lang != null) {
                            part.substringAfter('\n', "").trimEnd()
                        } else {
                            part.trim('\n', '\r')
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.bgDeep)
                                .border(1.dp, tokens.border.copy(alpha = 0.9f), RoundedCornerShape(14.dp))
                        ) {
                            // Sleek IDE-style header bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(tokens.panel.copy(alpha = 0.7f))
                                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(tokens.rose.copy(alpha = 0.85f)))
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(tokens.amber.copy(alpha = 0.85f)))
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(tokens.emerald.copy(alpha = 0.85f)))
                                    }
                                    Text(
                                        text = lang?.uppercase() ?: "CODE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = tokens.cyan
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val previewDoc = if (!isStreaming && onPreviewHtml != null) {
                                        buildSingleBlockPreviewHtml(lang, cleanCode)
                                    } else null
                                    if (previewDoc != null && onPreviewHtml != null) {
                                        Surface(
                                            onClick = { onPreviewHtml(previewDoc) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = tokens.emerald.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, tokens.emerald.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .padding(end = 4.dp)
                                                .minimumInteractiveComponentSize()
                                                .testTag("code_live_preview_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = "Open live demo preview",
                                                    tint = tokens.emerald,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Demo",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = tokens.emerald
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(cleanCode))
                                            onCopyToast()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy code",
                                            tint = tokens.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = tokens.border.copy(alpha = 0.6f))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = cleanCode,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 19.sp,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    } else if (part.isNotBlank()) {
                        Text(
                            text = formatChatMarkdown(
                                raw = part,
                                textColor = if (isUser) Color.White else tokens.textPrimary,
                                accentColor = if (isUser) Color.White else tokens.cyan,
                                codeBgColor = tokens.bgDeep.copy(alpha = 0.9f),
                                isUser = isUser
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                lineHeight = 22.sp
                            ),
                            color = if (isUser) Color.White else tokens.textPrimary
                        )
                    }
                }
            }
        }

        if (!isUser && !isStreaming && message.text.isNotBlank()) {
            Row(
                modifier = Modifier
                    .padding(top = 2.dp, start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Google AI",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = tokens.textMuted.copy(alpha = 0.7f),
                    modifier = Modifier.padding(end = 4.dp)
                )
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(message.text))
                        onCopyToast()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy reply",
                        tint = tokens.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
