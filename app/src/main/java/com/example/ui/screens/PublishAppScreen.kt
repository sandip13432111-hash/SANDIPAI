package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.MediaAndApkHelper
import com.example.data.DEFAULT_APP_CATEGORIES
import com.example.data.DEFAULT_GAME_CATEGORIES
import com.example.data.SelectedApkInfo
import com.example.data.StoreCategory
import com.example.ui.theme.ZenoTheme
import kotlinx.coroutines.launch

@Composable
fun PublishAppScreen(
    isSignedIn: Boolean,
    defaultEmail: String,
    adminCategories: List<StoreCategory>,
    isSubmitting: Boolean,
    uploadProgress: Float,
    reviewTargetText: String,
    submitError: String? = null,
    onDismissError: () -> Unit = {},
    onBack: () -> Unit,
    onSignInClick: () -> Unit,
    onShowToast: (String) -> Unit,
    onSubmit: (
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
        selectedApk: SelectedApkInfo?
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = ZenoTheme.tokens
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var appName by remember { mutableStateOf("") }
    var shortDesc by remember { mutableStateOf("") }
    var fullDesc by remember { mutableStateOf("") }
    var isGame by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf("Tools") }
    var version by remember { mutableStateOf("1.0.0") }
    var privacyUrl by remember { mutableStateOf("") }
    var contactEmail by remember(defaultEmail) { mutableStateOf(defaultEmail) }

    var iconUri by remember { mutableStateOf<Uri?>(null) }
    var screenshotUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pendingSlotIndex by remember { mutableStateOf<Int?>(null) }
    var selectedApk by remember { mutableStateOf<SelectedApkInfo?>(null) }
    var isHashingApk by remember { mutableStateOf(false) }

    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) iconUri = uri }

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            screenshotUris = (screenshotUris + uris).distinct().take(4)
        }
    }

    val singleScreenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val slot = pendingSlotIndex
        pendingSlotIndex = null
        if (uri != null) {
            val updated = screenshotUris.toMutableList()
            if (slot != null && slot in updated.indices) {
                updated[slot] = uri
            } else if (updated.size < 4 && uri !in updated) {
                updated.add(uri)
            }
            screenshotUris = updated.distinct().take(4)
        }
    }

    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isHashingApk = true
            scope.launch {
                MediaAndApkHelper.copyAndHashApk(context, uri)
                    .onSuccess { info ->
                        selectedApk = info
                        onShowToast("APK verified locally & SHA-256 computed!")
                    }
                    .onFailure { err ->
                        onShowToast(err.message ?: "Unable to read APK file.")
                    }
                isHashingApk = false
            }
        }
    }

    val categories = remember(isGame, adminCategories) {
        val custom = adminCategories.filter { it.isGame == isGame }.map { it.name }
        custom.ifEmpty { if (isGame) DEFAULT_GAME_CATEGORIES else DEFAULT_APP_CATEGORIES }
    }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("publish_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Text(
                text = "Publish Your App",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = tokens.textPrimary
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = tokens.greenSoft,
                border = BorderStroke(1.dp, tokens.green.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = tokens.green, modifier = Modifier.size(30.dp))
                    Column {
                        Text(
                            text = "Share your app on ZENO STORE",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Reviewed manually before appearing publicly. No automatic approval.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }
            }

            if (!isSignedIn) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.amberSoft,
                    border = BorderStroke(1.dp, tokens.amber),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Google Sign-In required to submit apps.",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                        Button(
                            onClick = onSignInClick,
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.green)
                        ) {
                            Text("Sign in with Google")
                        }
                    }
                }
            }

            // Icon + 4 mandatory screenshot slots side-by-side
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "App Icon & 4 Screenshots *",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary
                    )
                    Text(
                        text = when {
                            iconUri != null && screenshotUris.size == 4 -> "Ready (4/4 photos)"
                            screenshotUris.size < 4 -> "Photos: ${screenshotUris.size}/4 required"
                            else -> "App Icon required"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (iconUri != null && screenshotUris.size == 4) tokens.green else tokens.amber
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: App Icon
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.surface,
                        border = BorderStroke(
                            width = if (iconUri != null) 2.dp else 1.dp,
                            color = if (iconUri != null) tokens.green else tokens.border
                        ),
                        modifier = Modifier
                            .size(96.dp)
                            .clickable {
                                iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .testTag("pick_app_icon_button")
                    ) {
                        if (iconUri != null) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = iconUri,
                                    contentDescription = "Selected app icon",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "App icon selected",
                                    tint = tokens.green,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(18.dp)
                                        .background(Color.White, RoundedCornerShape(50))
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = tokens.green)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "App Icon *",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary
                                )
                                Text("512×512", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            }
                        }
                    }

                    // Right: 4 Screenshot slots
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.surface,
                        border = BorderStroke(
                            width = if (screenshotUris.size == 4) 2.dp else 1.dp,
                            color = if (screenshotUris.size == 4) tokens.green else tokens.border
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(96.dp)
                            .testTag("pick_screenshots_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            repeat(4) { idx ->
                                val uri = screenshotUris.getOrNull(idx)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (uri != null) tokens.bg else tokens.blue.copy(alpha = 0.06f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (uri != null) tokens.green.copy(alpha = 0.6f) else tokens.border
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(84.dp)
                                        .clickable {
                                            if (uri != null) {
                                                pendingSlotIndex = idx
                                                singleScreenshotPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            } else if (screenshotUris.size < 3) {
                                                screenshotPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            } else {
                                                pendingSlotIndex = idx
                                                singleScreenshotPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                        }
                                        .testTag("screenshot_slot_${idx + 1}")
                                ) {
                                    if (uri != null) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            AsyncImage(
                                                model = uri,
                                                contentDescription = "Screenshot ${idx + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(2.dp)
                                                    .size(18.dp)
                                                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(50))
                                                    .clickable {
                                                        screenshotUris = screenshotUris.filterIndexed { i, _ -> i != idx }
                                                    }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Remove screenshot ${idx + 1}",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AddPhotoAlternate,
                                                contentDescription = "Add screenshot ${idx + 1}",
                                                tint = tokens.blue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = tokens.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "App Icon and all 4 screenshots are required before submitting your app.",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (iconUri != null && screenshotUris.size == 4) tokens.green else tokens.textSecondary
                )
            }

            OutlinedTextField(
                value = appName,
                onValueChange = { appName = it },
                label = { Text("Application Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("publish_app_name")
            )
            OutlinedTextField(
                value = shortDesc,
                onValueChange = { shortDesc = it.take(120) },
                label = { Text("Short Description *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = fullDesc,
                onValueChange = { fullDesc = it.take(4000) },
                label = { Text("Full Description *") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )

            // Type toggle + Category selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isGame,
                    onClick = {
                        isGame = false
                        category = adminCategories.firstOrNull { !it.isGame }?.name
                            ?: DEFAULT_APP_CATEGORIES.first()
                    },
                    label = { Text("App") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = tokens.greenSoft, selectedLabelColor = tokens.green)
                )
                FilterChip(
                    selected = isGame,
                    onClick = {
                        isGame = true
                        category = adminCategories.firstOrNull { it.isGame }?.name
                            ?: DEFAULT_GAME_CATEGORIES.first()
                    },
                    label = { Text("Game") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = tokens.greenSoft, selectedLabelColor = tokens.green)
                )
            }

            Text("App Category", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = cat == category,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = tokens.greenSoft, selectedLabelColor = tokens.green)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = version,
                    onValueChange = { version = it },
                    label = { Text("App Version *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = contactEmail,
                    onValueChange = { contactEmail = it },
                    label = { Text("Contact Email *") },
                    singleLine = true,
                    modifier = Modifier.weight(1.6f)
                )
            }

            OutlinedTextField(
                value = privacyUrl,
                onValueChange = { privacyUrl = it },
                label = { Text("Privacy Policy URL (optional)") },
                placeholder = { Text("https://yourdomain.com/privacy") },
                supportingText = { Text("Optional — leave blank or paste a valid https:// link.") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // APK file upload card (direct upload, no HTTPS link needed)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tokens.surface,
                border = BorderStroke(1.dp, if (selectedApk != null) tokens.green else tokens.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Android, contentDescription = null, tint = tokens.green)
                        Text("Upload APK File *", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    OutlinedButton(
                        onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                        enabled = !isHashingApk && !isSubmitting,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_apk_button")
                    ) {
                        if (isHashingApk) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tokens.green)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reading & verifying APK...")
                        } else {
                            Icon(Icons.Filled.UploadFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (selectedApk != null) "Change .APK File" else "Select .APK File")
                        }
                    }
                    if (selectedApk != null) {
                        val apk = selectedApk!!
                        val within2Gb = apk.sizeBytes in 1L..MediaAndApkHelper.MAX_STORAGE_APK_BYTES
                        Text(
                            text = "${apk.fileName} (${MediaAndApkHelper.formatBytes(apk.sizeBytes)})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (within2Gb) tokens.green else tokens.red
                        )
                        Text(
                            text = "SHA-256: ${apk.sha256.take(28)}...",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                        Text(
                            text = if (within2Gb) {
                                "Ready for Firebase Storage upload (up to 2 GB) — downloads on all phones."
                            } else {
                                "APK exceeds the 2 GB maximum limit. Please choose a smaller file."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (within2Gb) tokens.green else tokens.red
                        )
                    } else {
                        Text(
                            text = "Select your Android .apk directly from phone storage (up to 2 GB via Firebase Storage). HTML/HTM files are blocked.",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                    }
                }
            }

            if (isSubmitting) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { uploadProgress.coerceIn(0f, 1f) },
                        color = tokens.green,
                        trackColor = tokens.greenSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Text(
                        text = "Uploading app & APK... ${(uploadProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.green
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = tokens.amber, modifier = Modifier.size(18.dp))
                Text(
                    text = "Target publishing time: $reviewTargetText after review & security checks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }

            if (!submitError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.redSoft,
                    border = BorderStroke(1.dp, tokens.red.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = submitError,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.red,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss error",
                                tint = tokens.red,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSubmit(
                        appName, shortDesc, fullDesc, category, isGame,
                        version, privacyUrl, contactEmail,
                        iconUri, screenshotUris, selectedApk
                    )
                },
                enabled = isSignedIn && !isSubmitting && !isHashingApk,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = tokens.green),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_for_review_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Uploading ${(uploadProgress * 100).toInt()}%...", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("SUBMIT FOR REVIEW", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
