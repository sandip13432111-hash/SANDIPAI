package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.STORE_TAGLINE
import com.example.data.SUPER_ADMIN_EMAIL
import com.example.data.StoreApp
import com.example.data.StoreUser
import com.example.ui.components.ZenoAppIcon
import com.example.ui.components.ZenoEmptyStateCard
import com.example.ui.components.ZenoStatusChip
import com.example.ui.components.ZenoUserAvatar
import com.example.ui.theme.ZenoTheme
import com.google.firebase.Timestamp

private val HeaderDeep = Color(0xFF1A0847)
private val HeaderMid = Color(0xFF3A1488)
private val StoreAccentViolet = Color(0xFFC084FC)
private val KpiBlueStart = Color(0xFF00A2FF)
private val KpiBlueEnd = Color(0xFF0057D9)
private val KpiGreenStart = Color(0xFF00D455)
private val KpiGreenEnd = Color(0xFF009A2B)
private val KpiAmberStart = Color(0xFFFFC11E)
private val KpiAmberEnd = Color(0xFFF58200)
private val KpiPurpleStart = Color(0xFFAD58FF)
private val KpiPurpleEnd = Color(0xFF691EE0)
private val ChartGreen = Color(0xFF00B843)
private val BadgeGreenBg = Color(0xFFD7FCE1)
private val BadgeGreenFg = Color(0xFF009938)

internal fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000L -> String.format("%.1fM", count / 1_000_000.0)
    count >= 1_000L -> String.format("%.1fK", count / 1_000.0)
    else -> count.toString()
}

internal fun relativeTimeLabel(ts: Timestamp?): String {
    if (ts == null) return "Just now"
    val diffSec = ((System.currentTimeMillis() - ts.toDate().time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L} min ago"
        diffSec < 86_400L -> "${diffSec / 3600L}h ago"
        else -> "${diffSec / 86_400L}d ago"
    }
}

@Composable
internal fun AdminPurpleHeader(
    profile: StoreUser?,
    googlePhotoUrl: String?,
    unreadCount: Int,
    onMenuClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(HeaderDeep, HeaderMid, HeaderDeep)))
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier.testTag("admin_back_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = "Back to Store",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                            append("ZENO ")
                        }
                        withStyle(SpanStyle(color = StoreAccentViolet, fontWeight = FontWeight.ExtraBold)) {
                            append("STORE")
                        }
                    },
                    style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 0.5.sp),
                    maxLines = 1
                )
                Text(
                    text = STORE_TAGLINE,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1
                )
            }

            Box(contentAlignment = Alignment.Center) {
                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier.testTag("admin_notifications_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = "Notifications",
                        tint = Color.White
                    )
                }
                if (unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-6).dp, y = 8.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444)),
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
                    .clickable(onClick = onProfileClick),
                contentAlignment = Alignment.Center
            ) {
                ZenoUserAvatar(
                    profile = profile,
                    fallbackPhotoUrl = googlePhotoUrl,
                    size = 38.dp,
                    showRing = false,
                    modifier = Modifier.border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-2).dp, y = (-2).dp)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(ChartGreen)
                        .border(1.5.dp, Color.White, CircleShape)
                )
            }
        }
    }
}

@Composable
internal fun AdminProfileHeroCard(
    profile: StoreUser?,
    googlePhotoUrl: String?
) {
    val tokens = ZenoTheme.tokens
    val displayName = profile?.displayName?.takeIf { it.isNotBlank() }
        ?: SUPER_ADMIN_EMAIL.substringBefore("@").replaceFirstChar { it.uppercase() }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, tokens.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box {
                ZenoUserAvatar(
                    profile = profile,
                    fallbackPhotoUrl = googlePhotoUrl,
                    size = 64.dp,
                    showRing = true
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(ChartGreen)
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Verified",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(HeaderMid, KpiPurpleEnd)))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WorkspacePremium,
                            contentDescription = null,
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Super Admin",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = SUPER_ADMIN_EMAIL,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BadgeGreenBg,
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = BadgeGreenFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Role",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                        Text(
                            text = "Super\nAdmin",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 13.sp
                            ),
                            color = tokens.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminKpiGrid(
    totalUsers: Int,
    publishedApps: Int,
    pendingApprovals: Int,
    totalDownloads: Long,
    onUsersClick: () -> Unit,
    onAppsClick: () -> Unit,
    onPendingClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GradientKpiTile(
                icon = Icons.Filled.Group,
                value = formatCompactCount(totalUsers.toLong()),
                label = "Total Users",
                subLabel = "Registered accounts",
                colors = listOf(KpiBlueStart, KpiBlueEnd),
                onClick = onUsersClick,
                modifier = Modifier.weight(1f)
            )
            GradientKpiTile(
                icon = Icons.Filled.Inventory2,
                value = publishedApps.toString(),
                label = "Published Apps",
                subLabel = "Live on store",
                colors = listOf(KpiGreenStart, KpiGreenEnd),
                onClick = onAppsClick,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GradientKpiTile(
                icon = Icons.Filled.Schedule,
                value = pendingApprovals.toString(),
                label = "Pending Approvals",
                subLabel = if (pendingApprovals > 0) "Needs review" else "All clear",
                colors = listOf(KpiAmberStart, KpiAmberEnd),
                onClick = onPendingClick,
                modifier = Modifier.weight(1f)
            )
            GradientKpiTile(
                icon = Icons.Filled.Download,
                value = formatCompactCount(totalDownloads),
                label = "Total Downloads",
                subLabel = "Verified APKs",
                colors = listOf(KpiPurpleStart, KpiPurpleEnd),
                onClick = onAppsClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GradientKpiTile(
    icon: ImageVector,
    value: String,
    label: String,
    subLabel: String,
    colors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(colors))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.94f),
                modifier = Modifier.size(34.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White.copy(alpha = 0.95f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "▲ $subLabel",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFFDCFCE7),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun AdminDownloadStatsCard(
    apps: List<StoreApp>,
    totalDownloads: Long
) {
    val tokens = ZenoTheme.tokens
    val chartPoints = remember(apps) {
        val sorted = apps.sortedByDescending { it.downloadsCount }.take(7)
        if (sorted.isEmpty()) listOf("—" to 0f, "—" to 0f, "—" to 0f, "—" to 0f)
        else sorted.map { it.name.take(7) to it.downloadsCount.toFloat() }
    }
    val maxValue = remember(chartPoints) { (chartPoints.maxOfOrNull { it.second } ?: 0f).coerceAtLeast(1f) }
    val hasRealDownloads = totalDownloads > 0L

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, tokens.border),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        imageVector = Icons.Filled.BarChart,
                        contentDescription = null,
                        tint = ChartGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Download Statistics",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.textPrimary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ChartGreen
                ) {
                    Text(
                        text = "● ${formatCompactCount(totalDownloads)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(top = 8.dp, bottom = 4.dp)) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    val gridColor = Color(0xFFE5E7EB)
                    val rows = 4
                    for (r in 0..rows) {
                        val y = h * (r.toFloat() / rows.toFloat())
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.5f
                        )
                    }

                    val count = chartPoints.size.coerceAtLeast(2)
                    val stepX = if (count > 1) w / (count - 1).toFloat() else w
                    val pts = chartPoints.mapIndexed { idx, (_, value) ->
                        val ratio = if (hasRealDownloads) (value / maxValue).coerceIn(0f, 1f) else 0f
                        Offset(
                            x = idx * stepX,
                            y = h - (ratio * (h - 14f)) - 4f
                        )
                    }

                    val linePath = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 0 until pts.lastIndex) {
                            val p0 = pts[i]
                            val p1 = pts[i + 1]
                            val cx = (p0.x + p1.x) / 2f
                            cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(pts.last().x, h)
                        lineTo(pts.first().x, h)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(ChartGreen.copy(alpha = 0.28f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = ChartGreen,
                        style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    pts.forEach { p ->
                        drawCircle(color = ChartGreen, radius = 9f, center = p)
                        drawCircle(color = Color.White, radius = 4.5f, center = p)
                    }
                }

                if (!hasRealDownloads) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tokens.surface,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text(
                            text = "No downloads yet — live chart updates automatically",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (hasRealDownloads) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    chartPoints.forEach { (label, _) ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminQuickActionsSection(
    openReportsCount: Int,
    onManageApps: () -> Unit,
    onManageUsers: () -> Unit,
    onManageCategories: () -> Unit,
    onManageBanners: () -> Unit,
    onNotify: () -> Unit,
    onReports: () -> Unit
) {
    val tokens = ZenoTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color(0xFFE91E63), modifier = Modifier.size(22.dp))
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = tokens.textPrimary
                )
            }
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onManageApps)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("View All", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = KpiBlueEnd)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = KpiBlueEnd, modifier = Modifier.size(14.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionTile("Manage\nApps", Icons.Filled.CloudUpload, Color(0xFFE6FAEC), ChartGreen, onManageApps, Modifier.weight(1f))
            QuickActionTile("Manage\nUsers", Icons.Filled.Group, Color(0xFFE5F0FF), KpiBlueEnd, onManageUsers, Modifier.weight(1f))
            QuickActionTile("Manage\nCategories", Icons.Filled.GridView, Color(0xFFF3E8FF), KpiPurpleEnd, onManageCategories, Modifier.weight(1f))
            QuickActionTile("Manage\nBanners", Icons.Filled.Image, Color(0xFFFFF3E0), KpiAmberEnd, onManageBanners, Modifier.weight(1f))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onNotify,
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = KpiPurpleEnd, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Broadcast", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                }
            }
            Surface(
                onClick = onReports,
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, if (openReportsCount > 0) Color(0xFFEF4444) else tokens.border),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(Icons.Filled.Flag, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (openReportsCount > 0) "Reports ($openReportsCount)" else "Reports",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    bgColor: Color,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ZenoTheme.tokens
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.16f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label.replace("\n", " "), tint = tint, modifier = Modifier.size(26.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, lineHeight = 13.sp),
                color = tokens.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
internal fun AdminRecentAppsSection(
    apps: List<StoreApp>,
    onViewAll: () -> Unit,
    onOpenApp: (StoreApp) -> Unit
) {
    val tokens = ZenoTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = KpiPurpleEnd, modifier = Modifier.size(20.dp))
                Text(
                    text = "Recent Submitted Apps",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = tokens.textPrimary
                )
            }
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onViewAll)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("View All", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = KpiBlueEnd)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = KpiBlueEnd, modifier = Modifier.size(14.dp))
            }
        }

        if (apps.isEmpty()) {
            ZenoEmptyStateCard(
                title = "No apps available yet",
                subtitle = "Developer submissions will show up here for your review."
            )
        } else {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    apps.take(4).forEachIndexed { idx, app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenApp(app) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ZenoAppIcon(app.name, app.iconBase64, size = 46.dp, cornerRadius = 12.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${app.category} • v${app.version}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary,
                                    maxLines = 1
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                ZenoStatusChip(app.status)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Visibility,
                                        contentDescription = "Preview app",
                                        tint = KpiPurpleEnd,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Preview • ${relativeTimeLabel(app.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = KpiPurpleEnd
                                    )
                                }
                            }
                        }
                        if (idx < apps.take(4).lastIndex) {
                            HorizontalDivider(color = tokens.border, modifier = Modifier.padding(horizontal = 12.dp))
                        }
                    }
                }
            }
        }
    }
}
