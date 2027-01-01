package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.MediaAndApkHelper
import com.example.data.AppReview
import com.example.data.AppScreenshot
import com.example.data.AppStatus
import com.example.data.DownloadUiProgress
import com.example.data.StoreApp
import com.example.ui.components.ZenoAppIcon
import com.example.ui.components.ZenoStatusChip
import com.example.ui.theme.ZenoTheme
import java.io.File

@Composable
fun AppDetailsScreen(
    app: StoreApp?,
    isNotFound: Boolean = false,
    screenshots: List<AppScreenshot>,
    reviews: List<AppReview>,
    downloadProgress: DownloadUiProgress,
    isSignedIn: Boolean,
    isSuperAdmin: Boolean = false,
    onBack: () -> Unit,
    onDownloadClick: (StoreApp) -> Unit,
    onSubmitReview: (Int, String) -> Unit,
    onSubmitReport: (StoreApp, String, String) -> Unit,
    onAdminSetStatus: (appId: String, status: String, note: String) -> Unit = { _, _, _ -> },
    onShowToast: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = ZenoTheme.tokens
    val context = LocalContext.current

    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("Malware / Unsafe APK") }
    var reportDetails by remember { mutableStateOf("") }

    var showAdminRejectDialog by remember { mutableStateOf(false) }
    var adminRejectNote by remember { mutableStateOf("") }

    var selectedStars by remember { mutableIntStateOf(5) }
    var reviewText by remember { mutableStateOf("") }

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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("details_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            if (app != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                append("Check out ${app.name} (v${app.version}) on ZENO STORE!\n")
                                if (app.shortDescription.isNotBlank()) append("${app.shortDescription}\n")
                                append("Category: ${app.category} • ${MediaAndApkHelper.formatBytes(app.sizeBytes)}")
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, app.name)
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, "Share ${app.name}"))
                            }.onFailure {
                                onShowToast("No app available to share.")
                            }
                        },
                        modifier = Modifier.testTag("details_share_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share app", tint = tokens.textSecondary)
                    }
                    IconButton(onClick = { showReportDialog = true }, modifier = Modifier.testTag("details_report_button")) {
                        Icon(Icons.Filled.Flag, contentDescription = "Report app", tint = tokens.textSecondary)
                    }
                }
            }
        }

        if (app == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isNotFound) "App not found or unavailable." else "Loading app details...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                    if (isNotFound) {
                        OutlinedButton(onClick = onBack) { Text("Go Back") }
                    }
                }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                val isDownloadingThis = downloadProgress.isDownloading && downloadProgress.appId == app.id
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(86.dp)) {
                        ZenoAppIcon(
                            name = app.name,
                            iconBase64 = app.iconBase64,
                            size = if (isDownloadingThis) 58.dp else 76.dp,
                            cornerRadius = if (isDownloadingThis) 16.dp else 20.dp
                        )
                        if (isDownloadingThis) {
                            CircularProgressIndicator(
                                progress = { downloadProgress.progress.coerceIn(0.05f, 1f) },
                                color = tokens.green,
                                trackColor = tokens.greenSoft,
                                strokeWidth = 4.dp,
                                modifier = Modifier.size(82.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = tokens.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.developerName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.green
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            ZenoStatusChip(app.status)
                            Text(
                                text = "v${app.version}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }
            }

            // Admin Preview Mode controls for unpublished submissions
            if (isSuperAdmin && app.status != AppStatus.PUBLISHED) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFF3E8FF),
                        border = BorderStroke(1.dp, Color(0xFFC4B5FD)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_preview_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Visibility,
                                    contentDescription = null,
                                    tint = Color(0xFF5B21B6),
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Admin Preview Mode",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color(0xFF4C1D95)
                                    )
                                    Text(
                                        text = "Inspect icon, screenshots, APK & test install before publishing live to all users.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF5B21B6)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onAdminSetStatus(app.id, AppStatus.PUBLISHED, "Verified & published live on ZENO STORE.")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = tokens.green),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_preview_publish_button")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Approve & Publish", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onAdminSetStatus(app.id, AppStatus.UNDER_REVIEW, "Security checks in progress.")
                                    },
                                    border = BorderStroke(1.dp, tokens.amber),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Filled.PendingActions, contentDescription = null, tint = tokens.amber, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Under Review", color = tokens.amber, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        adminRejectNote = app.reviewNote
                                        showAdminRejectDialog = true
                                    },
                                    border = BorderStroke(1.dp, tokens.red),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, tint = tokens.red, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reject", color = tokens.red, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Stats row
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surface,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatColumn(
                            value = if (app.ratingCount > 0) String.format("%.1f ★", app.averageRating) else "New",
                            label = "${app.ratingCount} reviews",
                            modifier = Modifier.weight(1f)
                        )
                        StatColumn(
                            value = MediaAndApkHelper.formatBytes(app.sizeBytes),
                            label = "APK Size",
                            modifier = Modifier.weight(1f)
                        )
                        StatColumn(
                            value = app.downloadsCount.toString(),
                            label = "Downloads",
                            modifier = Modifier.weight(1f)
                        )
                        StatColumn(
                            value = app.category,
                            label = if (app.isGame) "Game" else "App",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Install / Download APK button + Play Store-style progress + Downloads folder action
            item {
                val existingLocalPath by produceState<String?>(
                    initialValue = null,
                    app.id,
                    app.apkSha256,
                    downloadProgress.verifiedFilePath
                ) {
                    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        MediaAndApkHelper.findDownloadedApk(context, app.id, app.apkSha256)?.absolutePath
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val isBusy = downloadProgress.isDownloading && downloadProgress.appId == app.id
                    val canDownload = app.status == AppStatus.PUBLISHED || isSuperAdmin
                    val hasHttpsApkUrl = MediaAndApkHelper.isTrustedHttpsApkUrl(app.apkUrl)
                    val readyPath = downloadProgress.verifiedFilePath
                        .takeIf { downloadProgress.appId == app.id }
                        ?: existingLocalPath

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (readyPath != null) {
                                    MediaAndApkHelper.launchApkInstaller(context, File(readyPath)).onFailure { err ->
                                        onShowToast(
                                            err.message?.takeIf { it.isNotBlank() }
                                                ?: "Saved in Downloads/ZENO_STORE. Open your Files app to tap and install."
                                        )
                                    }
                                } else {
                                    onDownloadClick(app)
                                }
                            },
                            enabled = !isBusy && canDownload,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.green),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("download_apk_button")
                        ) {
                            Icon(
                                imageVector = if (readyPath != null) Icons.Filled.InstallMobile else Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    !canDownload -> "Not published yet"
                                    isBusy -> "Downloading ${(downloadProgress.progress * 100).toInt()}%"
                                    readyPath != null -> "Install APK"
                                    app.status != AppStatus.PUBLISHED && isSuperAdmin -> "Download & Test"
                                    else -> "Install"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        if (readyPath != null && !isBusy) {
                            OutlinedButton(
                                onClick = {
                                    MediaAndApkHelper.openDownloadsFolder(context).onFailure {
                                        onShowToast("Open your phone's Files → Downloads → ZENO_STORE folder.")
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("open_downloads_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FolderOpen,
                                    contentDescription = "Open Downloads",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Files")
                            }
                        }
                    }

                    if (canDownload && hasHttpsApkUrl && !isBusy) {
                        OutlinedButton(
                            onClick = {
                                MediaAndApkHelper.openInBrowserDownload(context, app.apkUrl).onFailure { err ->
                                    onShowToast(err.message ?: "No browser available to download this APK.")
                                }
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, tokens.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("chrome_download_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInBrowser,
                                contentDescription = "Chrome Download",
                                tint = tokens.blue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Chrome Download",
                                color = tokens.blue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (isBusy) {
                        LinearProgressIndicator(
                            progress = { downloadProgress.progress },
                            color = tokens.green,
                            trackColor = tokens.greenSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Text(
                            text = downloadProgress.statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.green
                        )
                    }

                    if (!downloadProgress.error.isNullOrBlank() && downloadProgress.appId == app.id) {
                        Text(
                            text = downloadProgress.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.red
                        )
                    } else if (readyPath != null) {
                        Text(
                            text = "Saved to Downloads/ZENO_STORE — tap Install APK or Files to install.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.green
                        )
                    } else if (canDownload && app.apkChunkCount == 0 && app.apkUrl.isBlank()) {
                        Text(
                            text = "APK file is not uploaded to cloud storage yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.amber
                        )
                    }

                    if (app.apkSha256.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = tokens.green,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "SHA-256 verified: ${app.apkSha256.take(18)}...",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }
            }

            if (screenshots.isNotEmpty()) {
                item {
                    Text(
                        text = "Screenshots",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(screenshots, key = { it.id }) { shot ->
                            val bmp = remember(shot.imageBase64) {
                                MediaAndApkHelper.decodeBase64Bitmap(shot.imageBase64)
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "App screenshot",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(170.dp)
                                        .height(280.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, tokens.border, RoundedCornerShape(16.dp))
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "About this ${if (app.isGame) "game" else "app"}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary
                    )
                    Text(
                        text = app.shortDescription,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary
                    )
                    Text(
                        text = app.fullDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
            }

            if (app.privacyPolicyUrl.isNotBlank() || app.contactEmail.isNotBlank()) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (app.privacyPolicyUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val cleanUrl = app.privacyPolicyUrl.trim()
                                    if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
                                        onShowToast("Only HTTPS privacy policy links are supported.")
                                    } else {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)))
                                        }.onFailure { onShowToast("No browser available to open link.") }
                                    }
                                }
                            ) {
                                Text("Privacy Policy")
                            }
                        }
                        if (app.contactEmail.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${app.contactEmail}")))
                                    }.onFailure { onShowToast(app.contactEmail) }
                                }
                            ) {
                                Text("Contact Dev")
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(color = tokens.border)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Ratings & reviews",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surface,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val canReview = isSignedIn && app.status == AppStatus.PUBLISHED
                        Text(
                            text = when {
                                app.status != AppStatus.PUBLISHED -> "Reviews open after this app is published"
                                !isSignedIn -> "Sign in with Google to leave a review"
                                else -> "Rate this app"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            (1..5).forEach { star ->
                                IconButton(
                                    onClick = { selectedStars = star },
                                    enabled = canReview,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (star <= selectedStars) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = "$star stars",
                                        tint = if (star <= selectedStars) tokens.amber else tokens.textSecondary
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = reviewText,
                            onValueChange = { reviewText = it.take(1000) },
                            enabled = canReview,
                            label = { Text("Write a short review") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSubmitReview(selectedStars, reviewText)
                                reviewText = ""
                            },
                            enabled = canReview,
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.green),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Post Review")
                        }
                    }
                }
            }

            items(reviews, key = { it.id }) { rev ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.bg,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(rev.userName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            Text("${"★".repeat(rev.rating.coerceIn(1, 5))}", color = tokens.amber, style = MaterialTheme.typography.labelMedium)
                        }
                        if (rev.comment.isNotBlank()) {
                            Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showReportDialog && app != null) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = tokens.bg,
            title = { Text("Report ${app.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reportReason,
                        onValueChange = { reportReason = it },
                        label = { Text("Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reportDetails,
                        onValueChange = { reportDetails = it },
                        label = { Text("Details") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitReport(app, reportReason, reportDetails)
                        showReportDialog = false
                        reportDetails = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.red)
                ) {
                    Text("Submit Report")
                }
            }
        )
    }

    if (showAdminRejectDialog && app != null && isSuperAdmin) {
        AlertDialog(
            onDismissRequest = { showAdminRejectDialog = false },
            containerColor = tokens.bg,
            title = { Text("Reject \"${app.name}\"") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Explain what the developer needs to fix before resubmitting.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    OutlinedTextField(
                        value = adminRejectNote,
                        onValueChange = { adminRejectNote = it },
                        label = { Text("Rejection reason") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdminRejectDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAdminSetStatus(app.id, AppStatus.REJECTED, adminRejectNote.ifBlank { "Rejected during review." })
                        showAdminRejectDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.red)
                ) {
                    Text("Reject")
                }
            }
        )
    }
}

@Composable
private fun StatColumn(value: String, label: String, modifier: Modifier = Modifier) {
    val tokens = ZenoTheme.tokens
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
