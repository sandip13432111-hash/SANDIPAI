package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.MediaAndApkHelper
import com.example.data.AppStatus
import com.example.data.STORE_NAME
import com.example.data.STORE_TAGLINE
import com.example.data.StoreApp
import com.example.data.StoreUser
import com.example.data.ZenoTab
import com.example.ui.theme.ZenoTheme

@Composable
fun ZenoLogoMark(size: Dp = 38.dp, modifier: Modifier = Modifier) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.zeno_store_logo_custom)
    } else null
    AsyncImage(
        model = R.drawable.zeno_store_logo_custom,
        contentDescription = "$STORE_NAME Logo",
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.24f))
    )
}

@Composable
fun ZenoUserAvatar(
    profile: StoreUser?,
    fallbackPhotoUrl: String? = null,
    size: Dp = 38.dp,
    showRing: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tokens = ZenoTheme.tokens
    val decodedBitmap = remember(profile?.photoBase64) {
        MediaAndApkHelper.decodeBase64Bitmap(profile?.photoBase64)
    }
    val url = profile?.photoUrl?.takeIf { it.isNotBlank() } ?: fallbackPhotoUrl?.takeIf { it.isNotBlank() }

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (showRing) Modifier.border(2.dp, tokens.green, CircleShape).padding(2.dp) else Modifier
            )
            .clip(CircleShape)
            .background(tokens.greenSoft),
        contentAlignment = Alignment.Center
    ) {
        when {
            decodedBitmap != null -> Image(
                bitmap = decodedBitmap.asImageBitmap(),
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
            url != null -> AsyncImage(
                model = url,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
            else -> Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = "Account",
                tint = tokens.green,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
fun ZenoTopBar(
    unreadCount: Int,
    profile: StoreUser?,
    googlePhotoUrl: String?,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ZenoTheme.tokens
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            ZenoLogoMark(size = 40.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = STORE_NAME,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.2.sp
                    ),
                    color = tokens.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = STORE_TAGLINE,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    maxLines = 1
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier.testTag("top_notifications_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = "Notifications",
                        tint = tokens.textPrimary
                    )
                }
                if (unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-6).dp, y = 8.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(tokens.red),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onProfileClick)
                    .testTag("top_profile_button"),
                contentAlignment = Alignment.Center
            ) {
                ZenoUserAvatar(
                    profile = profile,
                    fallbackPhotoUrl = googlePhotoUrl,
                    size = 38.dp,
                    showRing = true
                )
            }
        }
    }
}

@Composable
fun ZenoSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search for apps & games...",
    modifier: Modifier = Modifier
) {
    val tokens = ZenoTheme.tokens
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.border),
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Search",
                tint = tokens.textSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary),
                    cursorBrush = SolidColor(tokens.green),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("store_search_input")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear search",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ZenoBottomBar(
    selectedTab: ZenoTab,
    unreadChatCount: Int = 0,
    onSelectTab: (ZenoTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ZenoTheme.tokens
    Surface(
        color = tokens.bg,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            HorizontalDivider(color = tokens.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(68.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZenoTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    val isCenterChat = tab == ZenoTab.CHAT
                    val tint = if (selected) tokens.green else tokens.textSecondary
                    val icon = when (tab) {
                        ZenoTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                        ZenoTab.GAMES -> if (selected) Icons.Filled.SportsEsports else Icons.Outlined.SportsEsports
                        ZenoTab.CHAT -> if (selected) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline
                        ZenoTab.APPS -> if (selected) Icons.Filled.Apps else Icons.Outlined.Apps
                        ZenoTab.OFFERS -> if (selected) Icons.Filled.LocalOffer else Icons.Outlined.LocalOffer
                    }

                    if (isCenterChat) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectTab(tab) }
                                .padding(vertical = 4.dp)
                                .testTag("tab_chat"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) tokens.green else tokens.greenSoft,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = tokens.green.copy(alpha = if (selected) 1f else 0.4f)
                                    ),
                                    shadowElevation = if (selected) 4.dp else 1.dp,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = tab.label,
                                            tint = if (selected) Color.White else tokens.green,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (unreadChatCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 4.dp, y = (-2).dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(tokens.red),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (unreadChatCount > 9) "9+" else unreadChatCount.toString(),
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                color = if (selected) tokens.green else tokens.textPrimary,
                                maxLines = 1
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectTab(tab) }
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("tab_${tab.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) tokens.greenSoft else Color.Transparent)
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = tint,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 10.sp
                                ),
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ZenoAppIcon(
    name: String,
    iconBase64: String,
    size: Dp = 64.dp,
    cornerRadius: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val tokens = ZenoTheme.tokens
    val bitmap = remember(iconBase64) { MediaAndApkHelper.decodeBase64Bitmap(iconBase64) }
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(listOf(tokens.greenSoft, tokens.blueSoft))
            )
            .border(0.8.dp, tokens.border, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "$name icon",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = tokens.green
            )
        }
    }
}

@Composable
fun ZenoEmptyStateCard(
    title: String = "No apps available yet",
    subtitle: String = "Apps appear here only after review and approval by the ZENO STORE administrator.",
    modifier: Modifier = Modifier
) {
    val tokens = ZenoTheme.tokens
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tokens.greenSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Apps,
                    contentDescription = null,
                    tint = tokens.green,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ZenoStatusChip(status: String, modifier: Modifier = Modifier) {
    val tokens = ZenoTheme.tokens
    val (bg, fg) = when (status) {
        AppStatus.PUBLISHED -> tokens.greenSoft to tokens.green
        AppStatus.APPROVED -> tokens.blueSoft to tokens.blue
        AppStatus.UNDER_REVIEW -> tokens.amberSoft to tokens.amber
        AppStatus.SUBMITTED -> tokens.purpleSoft to tokens.purple
        AppStatus.REJECTED, AppStatus.REMOVED -> tokens.redSoft to tokens.red
        else -> tokens.surfaceVariant to tokens.textSecondary
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = AppStatus.label(status),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ZenoRatingInline(app: StoreApp) {
    val tokens = ZenoTheme.tokens
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = if (app.ratingCount > 0) String.format("%.1f", app.averageRating) else "New",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = tokens.textSecondary
        )
        if (app.ratingCount > 0) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = tokens.green,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}
