package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.GeneratedVoiceClip
import com.example.data.NeuralVoiceProfile
import com.example.ui.theme.SandipTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.sin

internal fun formatAudioDuration(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%02d:%02d".format(mins, secs)
}

@Composable
internal fun VoiceAvatarOrb(
    voice: NeuralVoiceProfile,
    size: Dp = 44.dp,
    isActive: Boolean = false
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(voice.accentColor, voice.accentEndColor)
                )
            )
            .border(
                width = if (isActive) 2.dp else 1.dp,
                color = if (isActive) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.28f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.GraphicEq,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

internal data class SavedAudioInfo(
    val uri: Uri,
    val fileName: String,
    val locationLabel: String
)

@Composable
internal fun StudioAudioPlayerCard(
    clip: GeneratedVoiceClip,
    voice: NeuralVoiceProfile,
    isPlaying: Boolean,
    positionMs: Int,
    durationMs: Int,
    isSaving: Boolean,
    savedInfo: SavedAudioInfo?,
    wavePhase: Float,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onDownload: () -> Unit,
    onOpenFiles: () -> Unit,
    onShare: () -> Unit
) {
    val tokens = SandipTheme.tokens
    val safeDuration = durationMs.coerceAtLeast(clip.durationMs).coerceAtLeast(1)
    val progress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val bars = remember(clip.id) {
        List(38) { idx ->
            val seed = (clip.id.hashCode() + idx * 31)
            val base = 0.28f + (abs(seed % 60) / 100f)
            val envelope = 0.55f + 0.45f * sin(idx / 37f * Math.PI).toFloat()
            (base * envelope).coerceIn(0.2f, 0.98f)
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = tokens.panelElevated,
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(voice.accentColor.copy(alpha = 0.7f), voice.accentEndColor.copy(alpha = 0.5f))
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_studio_player_card")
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
                    modifier = Modifier.weight(1f)
                ) {
                    VoiceAvatarOrb(voice = voice, size = 38.dp, isActive = isPlaying)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${clip.voiceName} • ${clip.styleLabel}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${clip.languageLabel} • ${formatAudioDuration(positionMs)} / ${formatAudioDuration(safeDuration)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = voice.accentColor
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = tokens.emerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, tokens.emerald.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "READY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = tokens.emerald,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Play button + Waveform visual
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onTogglePlay,
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(voice.accentColor, voice.accentEndColor)))
                        .testTag("voice_player_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause audio" else "Play audio",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                    ) {
                        val count = bars.size
                        val gap = size.width / (count * 1.9f)
                        val barW = (size.width - gap * (count - 1)) / count
                        val midY = size.height / 2f
                        bars.forEachIndexed { i, b ->
                            val frac = i.toFloat() / (count - 1).coerceAtLeast(1)
                            val played = frac <= progress
                            val pulse = if (isPlaying) 0.78f + 0.22f * abs(sin(wavePhase + i * 0.42f).toFloat()) else 1f
                            val h = (size.height * b * pulse).coerceAtLeast(6f)
                            drawRoundRect(
                                brush = if (played) {
                                    Brush.verticalGradient(listOf(voice.accentColor, voice.accentEndColor))
                                } else {
                                    Brush.verticalGradient(
                                        listOf(tokens.textMuted.copy(alpha = 0.35f), tokens.border)
                                    )
                                },
                                topLeft = Offset(i * (barW + gap), midY - h / 2f),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                            )
                        }
                    }
                    Slider(
                        value = progress,
                        onValueChange = onSeek,
                        colors = SliderDefaults.colors(
                            thumbColor = voice.accentColor,
                            activeTrackColor = voice.accentColor,
                            inactiveTrackColor = tokens.bgDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                    )
                }
            }

            // Download WAV & Share actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onDownload,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.blue),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("voice_gen_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSaving) "Saving..." else "Download WAV", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, tokens.cyan.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("voice_gen_share_button")
                ) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = null,
                        tint = tokens.cyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", color = tokens.cyan, fontWeight = FontWeight.Bold)
                }
            }

            if (savedInfo != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.emerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, tokens.emerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            tint = tokens.emerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Saved to ${savedInfo.locationLabel}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.emerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = savedInfo.fileName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = tokens.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            onClick = onOpenFiles,
                            shape = RoundedCornerShape(50),
                            color = tokens.emerald.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, tokens.emerald.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("voice_open_downloads_button")
                        ) {
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.emerald,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun VoiceLibraryCard(
    voice: NeuralVoiceProfile,
    isSelected: Boolean,
    isPreviewLoading: Boolean,
    isPreviewPlaying: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit
) {
    val tokens = SandipTheme.tokens
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) tokens.panelElevated else tokens.panel,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) voice.accentColor else tokens.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .testTag("voice_library_card_${voice.id.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VoiceAvatarOrb(voice = voice, size = 46.dp, isActive = isSelected || isPreviewPlaying)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = voice.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = voice.accentColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = voice.gender,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = voice.accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${voice.primaryTag} • ${voice.useCase}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted
                    )
                }

                IconButton(
                    onClick = onPreview,
                    modifier = Modifier.testTag("voice_preview_${voice.id.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (isPreviewPlaying) voice.accentColor else voice.accentColor.copy(alpha = 0.16f)
                            )
                            .border(1.dp, voice.accentColor.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isPreviewLoading -> CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = voice.accentColor
                            )
                            isPreviewPlaying -> Icon(
                                Icons.Filled.Stop,
                                contentDescription = "Stop preview",
                                tint = Color.Black,
                                modifier = Modifier.size(18.dp)
                            )
                            else -> Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = "Preview ${voice.displayName}",
                                tint = voice.accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = voice.description,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
                lineHeight = 18.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isSelected) "Active in Studio" else "Tap to select",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) voice.accentColor else tokens.textMuted
                )
                Surface(
                    onClick = onSelect,
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) voice.accentColor.copy(alpha = 0.2f) else tokens.bgDeep,
                    border = BorderStroke(1.dp, if (isSelected) voice.accentColor else tokens.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = voice.accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (isSelected) "Selected" else "Use Voice",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) voice.accentColor else tokens.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun VoiceHistoryItemCard(
    clip: GeneratedVoiceClip,
    voice: NeuralVoiceProfile,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onReuseScript: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = SandipTheme.tokens
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tokens.panel,
        border = BorderStroke(1.dp, if (isPlaying) voice.accentColor else tokens.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VoiceAvatarOrb(voice = voice, size = 38.dp, isActive = isPlaying)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${clip.voiceName} • ${clip.styleLabel}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "${clip.languageLabel} • ${formatAudioDuration(clip.durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted
                    )
                }
                IconButton(onClick = onPlay) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Stop" else "Play",
                        tint = voice.accentColor
                    )
                }
            }
            Text(
                text = clip.script,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onReuseScript) {
                    Icon(Icons.Filled.EditNote, contentDescription = "Load script", tint = tokens.textMuted, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDownload) {
                    Icon(Icons.Filled.Download, contentDescription = "Download WAV", tint = tokens.cyan, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Filled.Share, contentDescription = "Share WAV", tint = tokens.blue, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete clip", tint = tokens.rose, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

internal suspend fun saveWavToDownloads(
    context: Context,
    sourceFile: File,
    voiceName: String
): Result<SavedAudioInfo> = withContext(Dispatchers.IO) {
    runCatching {
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            error("Audio file missing — dubara generate karo.")
        }
        val cleanName = voiceName.replace(Regex("[^A-Za-z0-9]"), "_").take(24).ifBlank { "Voice" }
        val fileName = "SANDIP_${cleanName}_${System.currentTimeMillis()}.wav"
        val relativeFolder = "${Environment.DIRECTORY_DOWNLOADS}/SANDIP_AI"
        val resolver = context.contentResolver

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "audio/wav")
                put(MediaStore.Downloads.RELATIVE_PATH, relativeFolder)
                put(MediaStore.Downloads.SIZE, sourceFile.length())
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Downloads folder mein file create nahi ho payi.")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { inp -> inp.copyTo(out) }
                    out.flush()
                } ?: error("Audio stream open nahi ho paya.")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)

                // Immediately notify Android MediaScanner so Files/My Files/CapCut/VN show it right away
                val absPath = runCatching {
                    File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "SANDIP_AI/$fileName").absolutePath
                }.getOrNull()
                if (!absPath.isNullOrBlank()) {
                    MediaScannerConnection.scanFile(
                        context.applicationContext,
                        arrayOf(absPath),
                        arrayOf("audio/wav"),
                        null
                    )
                }

                SavedAudioInfo(
                    uri = uri,
                    fileName = fileName,
                    locationLabel = "Downloads/SANDIP_AI"
                )
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
        } else {
            val pubDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "SANDIP_AI"
            )
            pubDir.mkdirs()
            val dest = File(pubDir, fileName)
            sourceFile.copyTo(dest, overwrite = true)
            MediaScannerConnection.scanFile(
                context.applicationContext,
                arrayOf(dest.absolutePath),
                arrayOf("audio/wav"),
                null
            )
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
            SavedAudioInfo(
                uri = uri,
                fileName = fileName,
                locationLabel = "Downloads/SANDIP_AI"
            )
        }
    }
}

internal suspend fun writeWavToUri(
    context: Context,
    sourceFile: File,
    destinationUri: Uri,
    displayName: String
): Result<SavedAudioInfo> = withContext(Dispatchers.IO) {
    runCatching {
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            error("Audio file missing — dubara generate karo.")
        }
        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
            sourceFile.inputStream().use { inp -> inp.copyTo(out) }
            out.flush()
        } ?: error("Selected folder mein save nahi ho paya.")
        SavedAudioInfo(
            uri = destinationUri,
            fileName = displayName,
            locationLabel = "selected folder"
        )
    }
}

internal fun openDownloadsFolder(context: Context, savedUri: Uri?, onError: (String) -> Unit) {
    val candidates = listOfNotNull(
        savedUri?.let {
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(it, "audio/wav")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        },
        Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS),
        Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "audio/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
    )
    for (intent in candidates) {
        val opened = runCatching {
            context.startActivity(intent)
        }.isSuccess
        if (opened) return
    }
    onError("File Manager khol ke Downloads → SANDIP_AI folder check karo.")
}

internal fun shareWavFile(context: Context, wavFile: File, onError: (String) -> Unit) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", wavFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share AI Voice"))
    }.onFailure {
        onError("Share sheet open nahi ho paya.")
    }
}
