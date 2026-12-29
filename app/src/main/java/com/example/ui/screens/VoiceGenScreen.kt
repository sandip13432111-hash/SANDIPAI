package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.RecognizerIntent
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import com.example.data.GeneratedVoiceClip
import com.example.data.NEURAL_VOICES
import com.example.data.NeuralVoiceProfile
import com.example.data.SpeakerBlock
import com.example.data.VOICE_DELIVERY_STYLES
import com.example.data.VOICE_LANG_PRESETS
import com.example.data.VOICE_SCRIPT_SAMPLES
import com.example.data.VoiceDeliveryStyle
import com.example.data.VoiceGenUiState
import com.example.ui.theme.SandipTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

private const val TAG = "VoiceGenScreen"
private const val MAX_SPEAKERS = 6
private const val MAX_BLOCK_CHARS = 800

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceGenScreen(
    uiState: VoiceGenUiState,
    historyClips: List<GeneratedVoiceClip>,
    previewVoiceId: String?,
    isWritingScript: Boolean,
    availableVoices: List<NeuralVoiceProfile> = NEURAL_VOICES,
    hasElevenLabsKey: Boolean = false,
    onOpenElevenLabsSettings: () -> Unit = {},
    onBack: () -> Unit,
    onGenerateSpeech: (
        blocks: List<SpeakerBlock>,
        languageLabel: String,
        style: VoiceDeliveryStyle,
        expressiveness: Float,
        pace: Float
    ) -> Unit,
    onPreviewVoice: (NeuralVoiceProfile, String, (File) -> Unit) -> Unit,
    onWriteAiScript: (String, String, (String) -> Unit) -> Unit,
    onDeleteClip: (String) -> Unit,
    onClearError: () -> Unit,
    onShowToast: (String) -> Unit
) {
    BackHandler { onBack() }
    val tokens = SandipTheme.tokens
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Multi-speaker blocks (clean minimal single speaker initially, just like screenshot)
    var speakers by remember {
        mutableStateOf(
            listOf(
                SpeakerBlock(id = "spk_1", voiceId = availableVoices.firstOrNull()?.id ?: NEURAL_VOICES.first().id, text = "")
            )
        )
    }
    var focusedBlockId by remember { mutableStateOf("spk_1") }
    var voicePickerTargetBlockId by remember { mutableStateOf<String?>(null) }

    // Voice settings
    var selectedLang by remember { mutableStateOf(VOICE_LANG_PRESETS[1]) } // Hinglish
    var selectedStyle by remember { mutableStateOf(VOICE_DELIVERY_STYLES.first()) }
    var expressiveness by remember { mutableFloatStateOf(0.55f) }
    var pace by remember { mutableFloatStateOf(1.0f) }

    // UI overlays
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var voiceSearch by remember { mutableStateOf("") }
    var genderFilter by remember { mutableStateOf("All") }
    var isSavingWav by remember { mutableStateOf(false) }
    var savedInfoByClipId by remember { mutableStateOf<Map<String, SavedAudioInfo>>(emptyMap()) }
    var pendingSaveAsClip by remember { mutableStateOf<GeneratedVoiceClip?>(null) }

    val saveAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav")
    ) { destUri ->
        val clip = pendingSaveAsClip
        pendingSaveAsClip = null
        if (destUri != null && clip != null) {
            isSavingWav = true
            val suggestedName = "SANDIP_${clip.voiceName.replace(Regex("[^A-Za-z0-9]"), "_")}.wav"
            scope.launch {
                val res = writeWavToUri(context, clip.wavFile, destUri, suggestedName)
                isSavingWav = false
                res.onSuccess { info ->
                    savedInfoByClipId = savedInfoByClipId + (clip.id to info)
                    onShowToast("Saved: ${info.fileName}")
                }.onFailure { err ->
                    onShowToast(err.message ?: "Save failed.")
                }
            }
        }
    }

    // MediaPlayer playback state
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingSourceKey by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }

    fun releasePlayer() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        isPlaying = false
        positionMs = 0
        durationMs = 0
        playingSourceKey = null
    }

    fun playWavFile(file: File, sourceKey: String) {
        if (playingSourceKey == sourceKey && player != null) {
            val mp = player!!
            runCatching {
                if (mp.isPlaying) {
                    mp.pause()
                    isPlaying = false
                } else {
                    mp.start()
                    isPlaying = true
                }
            }
            return
        }
        releasePlayer()
        if (!file.exists() || file.length() == 0L) {
            onShowToast("Audio file missing — dubara try karo.")
            return
        }
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    isPlaying = false
                    positionMs = 0
                    runCatching { seekTo(0) }
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                    releasePlayer()
                    onShowToast("Audio playback fail ho gaya.")
                    true
                }
                prepare()
                start()
            }
            player = mp
            playingSourceKey = sourceKey
            durationMs = mp.duration.coerceAtLeast(1)
            positionMs = 0
            isPlaying = true
        }.onFailure { err ->
            Log.e(TAG, "Failed to play WAV", err)
            releasePlayer()
            onShowToast("Audio play nahi ho paya.")
        }
    }

    // Speech-to-text dictation launcher for the Mic circle button
    val dictateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                val targetId = focusedBlockId.takeIf { id -> speakers.any { it.id == id } }
                    ?: speakers.first().id
                speakers = speakers.map { block ->
                    if (block.id == targetId) {
                        val merged = if (block.text.isBlank()) spoken else "${block.text.trimEnd()} $spoken"
                        block.copy(text = merged.take(MAX_BLOCK_CHARS))
                    } else block
                }
            }
        }
    }

    // Auto-play newly generated audio
    val latestClipId = (uiState as? VoiceGenUiState.Success)?.clip?.id
    LaunchedEffect(latestClipId) {
        val clip = (uiState as? VoiceGenUiState.Success)?.clip ?: return@LaunchedEffect
        playWavFile(clip.wavFile, clip.id)
    }

    LaunchedEffect(isPlaying, playingSourceKey) {
        while (isPlaying) {
            val mp = player
            if (mp != null) {
                runCatching {
                    positionMs = mp.currentPosition.coerceAtLeast(0)
                    if (mp.duration > 0) durationMs = mp.duration
                }
            }
            delay(120L)
        }
    }

    DisposableEffect(Unit) {
        onDispose { releasePlayer() }
    }

    val waveTransition = rememberInfiniteTransition(label = "tts_wave")
    val wavePhase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val hasAnyText = speakers.any { it.text.trim().isNotEmpty() }
    val isGenerating = uiState is VoiceGenUiState.Generating
    val generatingLabel = (uiState as? VoiceGenUiState.Generating)?.label ?: "Generating..."
    val activeClip = (uiState as? VoiceGenUiState.Success)?.clip
    val activeClipVoice = activeClip?.let { c ->
        availableVoices.firstOrNull { it.id == c.voiceId }
    } ?: availableVoices.firstOrNull() ?: NEURAL_VOICES.first()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = tokens.bgDeep
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal ElevenLabs-style Top Bar:  <  Text to speech     ⋮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        releasePlayer()
                        onBack()
                    },
                    modifier = Modifier.testTag("voice_gen_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Text to speech",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 21.sp
                    ),
                    color = tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (isWritingScript) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp),
                        strokeWidth = 2.dp,
                        color = tokens.cyan
                    )
                }
                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.testTag("voice_gen_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "More options",
                            tint = tokens.textPrimary
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Change voice") },
                            leadingIcon = { Icon(Icons.Filled.RecordVoiceOver, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                voicePickerTargetBlockId = focusedBlockId.takeIf { id -> speakers.any { it.id == id } }
                                    ?: speakers.first().id
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("AI Write Script") },
                            leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                val targetId = focusedBlockId.takeIf { id -> speakers.any { it.id == id } }
                                    ?: speakers.first().id
                                val seed = speakers.firstOrNull { it.id == targetId }?.text
                                    ?.takeIf { it.isNotBlank() } ?: "A viral short reel intro"
                                onWriteAiScript(seed, selectedLang.label) { generated ->
                                    speakers = speakers.map { b ->
                                        if (b.id == targetId) b.copy(text = generated.take(MAX_BLOCK_CHARS)) else b
                                    }
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Load sample script") },
                            leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                val sample = VOICE_SCRIPT_SAMPLES.first()
                                speakers = listOf(speakers.first().copy(text = sample.text))
                                focusedBlockId = speakers.first().id
                                VOICE_LANG_PRESETS.firstOrNull { it.label == sample.languageLabel }?.let {
                                    selectedLang = it
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (historyClips.isEmpty()) "History"
                                    else "History (${historyClips.size})"
                                )
                            },
                            leadingIcon = { Icon(Icons.Filled.History, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                showHistorySheet = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear all") },
                            leadingIcon = { Icon(Icons.Filled.DeleteSweep, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                speakers = listOf(SpeakerBlock(id = "spk_1", voiceId = speakers.first().voiceId, text = ""))
                                focusedBlockId = "spk_1"
                                onClearError()
                            }
                        )
                    }
                }
            }

            // Spacious scrollable multi-speaker script area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                speakers.forEach { block ->
                    val voice = availableVoices.firstOrNull { it.id == block.voiceId } ?: availableVoices.firstOrNull() ?: NEURAL_VOICES.first()
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Speaker row:  (orb) VoiceName ▾        [×]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { voicePickerTargetBlockId = block.id }
                                    .padding(end = 8.dp, top = 4.dp, bottom = 4.dp)
                                    .testTag("speaker_voice_picker_${block.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VoiceAvatarOrb(voice = voice, size = 28.dp, isActive = focusedBlockId == block.id)
                                Text(
                                    text = voice.displayName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 17.sp
                                    ),
                                    color = tokens.textPrimary
                                )
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Change voice",
                                    tint = tokens.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            if (speakers.size > 1) {
                                IconButton(
                                    onClick = {
                                        speakers = speakers.filterNot { it.id == block.id }
                                        if (focusedBlockId == block.id) {
                                            focusedBlockId = speakers.first().id
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove speaker",
                                        tint = tokens.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Borderless spacious text input matching screenshot
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 68.dp)
                        ) {
                            if (block.text.isEmpty()) {
                                Text(
                                    text = "Start typing here...",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 19.sp,
                                        lineHeight = 27.sp
                                    ),
                                    color = tokens.textMuted.copy(alpha = 0.65f)
                                )
                            }
                            BasicTextField(
                                value = block.text,
                                onValueChange = { updated ->
                                    if (updated.length <= MAX_BLOCK_CHARS) {
                                        speakers = speakers.map {
                                            if (it.id == block.id) it.copy(text = updated) else it
                                        }
                                    }
                                },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 19.sp,
                                    lineHeight = 27.sp,
                                    color = tokens.textPrimary
                                ),
                                cursorBrush = SolidColor(voice.accentColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { if (it.isFocused) focusedBlockId = block.id }
                                    .testTag("voice_gen_text_input_${block.id}")
                            )
                        }
                    }
                }

                // Soft pill "+ Add a speaker" button right below blocks
                if (speakers.size < MAX_SPEAKERS) {
                    Surface(
                        onClick = {
                            val usedIds = speakers.map { it.voiceId }.toSet()
                            val nextVoice = availableVoices.firstOrNull { it.id !in usedIds }
                                ?: availableVoices[speakers.size % availableVoices.size]
                            val newId = "spk_${UUID.randomUUID().toString().take(6)}"
                            speakers = speakers + SpeakerBlock(id = newId, voiceId = nextVoice.id, text = "")
                            focusedBlockId = newId
                        },
                        shape = RoundedCornerShape(50),
                        color = tokens.panelElevated,
                        border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("voice_add_speaker_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonAddAlt1,
                                contentDescription = null,
                                tint = tokens.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Add a speaker",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp
                                ),
                                color = tokens.textPrimary
                            )
                        }
                    }
                }

                // Subtle status chip showing current language & style
                Row(
                    modifier = Modifier.clickable { showSettingsSheet = true },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${selectedLang.label} • ${selectedStyle.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted.copy(alpha = 0.78f)
                    )
                }

                // Error banner (real error visibility)
                if (uiState is VoiceGenUiState.Error) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.rose.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, tokens.rose.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = tokens.rose)
                            Text(
                                text = uiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onClearError) {
                                Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = tokens.textMuted)
                            }
                        }
                    }
                }

                // Generated Studio Audio Player Card
                if (activeClip != null) {
                    StudioAudioPlayerCard(
                        clip = activeClip,
                        voice = activeClipVoice,
                        isPlaying = isPlaying && playingSourceKey == activeClip.id,
                        positionMs = if (playingSourceKey == activeClip.id) positionMs else 0,
                        durationMs = if (playingSourceKey == activeClip.id) durationMs else activeClip.durationMs,
                        isSaving = isSavingWav,
                        savedInfo = savedInfoByClipId[activeClip.id],
                        wavePhase = wavePhase,
                        onTogglePlay = { playWavFile(activeClip.wavFile, activeClip.id) },
                        onSeek = { fraction ->
                            if (playingSourceKey == activeClip.id) {
                                player?.let { mp ->
                                    val target = (fraction * mp.duration.coerceAtLeast(1)).toInt()
                                    runCatching {
                                        mp.seekTo(target)
                                        positionMs = target
                                    }
                                }
                            }
                        },
                        onDownload = {
                            if (!isSavingWav) {
                                isSavingWav = true
                                scope.launch {
                                    val res = saveWavToDownloads(context, activeClip.wavFile, activeClip.voiceName)
                                    isSavingWav = false
                                    res.onSuccess { info ->
                                        savedInfoByClipId = savedInfoByClipId + (activeClip.id to info)
                                        onShowToast("Saved in Downloads/SANDIP_AI!")
                                    }.onFailure {
                                        // Fallback to system file picker so user can save directly into any folder
                                        pendingSaveAsClip = activeClip
                                        val suggested = "SANDIP_${activeClip.voiceName.replace(Regex("[^A-Za-z0-9]"), "_")}.wav"
                                        runCatching { saveAsLauncher.launch(suggested) }
                                            .onFailure { onShowToast("Save failed — Share button se save karo.") }
                                    }
                                }
                            }
                        },
                        onOpenFiles = {
                            openDownloadsFolder(context, savedInfoByClipId[activeClip.id]?.uri, onShowToast)
                        },
                        onShare = { shareWavFile(context, activeClip.wavFile, onShowToast) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Bottom Docked Action Bar:  (Sliders)   (Mic)   [      Generate      ]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { showSettingsSheet = true },
                    shape = CircleShape,
                    color = tokens.panelElevated,
                    border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("voice_settings_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Voice settings",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedLang.code)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your script...")
                        }
                        runCatching {
                            dictateLauncher.launch(intent)
                        }.onFailure {
                            onShowToast("Voice typing available nahi hai — seedha type ya AI Write use karo.")
                        }
                    },
                    shape = CircleShape,
                    color = tokens.panelElevated,
                    border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("voice_mic_dictate_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Dictate script",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                val activeAccent = (availableVoices.firstOrNull { it.id == speakers.firstOrNull()?.voiceId }
                    ?: availableVoices.firstOrNull() ?: NEURAL_VOICES.first())
                val generateEnabled = hasAnyText && !isGenerating
                Button(
                    onClick = {
                        onClearError()
                        onGenerateSpeech(speakers, selectedLang.label, selectedStyle, expressiveness, pace)
                    },
                    enabled = generateEnabled,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (generateEnabled) Color.Transparent else tokens.panelElevated,
                        disabledContainerColor = tokens.panelElevated,
                        contentColor = Color.White,
                        disabledContentColor = tokens.textMuted.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (generateEnabled || isGenerating) {
                                Modifier.background(
                                    Brush.horizontalGradient(
                                        listOf(activeAccent.accentColor, activeAccent.accentEndColor)
                                    )
                                )
                            } else Modifier
                        )
                        .testTag("voice_gen_play_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = generatingLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "Generate",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            )
                        )
                    }
                }
            }
        }
    }

    // 1. Voice Picker / Change Voice Bottom Sheet
    if (voicePickerTargetBlockId != null) {
        val targetId = voicePickerTargetBlockId!!
        val currentVoiceId = speakers.firstOrNull { it.id == targetId }?.voiceId ?: availableVoices.firstOrNull()?.id ?: NEURAL_VOICES.first().id
        ModalBottomSheet(
            onDismissRequest = { voicePickerTargetBlockId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = tokens.panel
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Choose a voice",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary
                    )
                    Surface(
                        onClick = {
                            voicePickerTargetBlockId = null
                            onOpenElevenLabsSettings()
                        },
                        shape = RoundedCornerShape(50),
                        color = if (hasElevenLabsKey) tokens.emerald.copy(alpha = 0.16f) else tokens.cyan.copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            if (hasElevenLabsKey) tokens.emerald.copy(alpha = 0.55f) else tokens.cyan.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.testTag("voice_picker_api_key_button")
                    ) {
                        Text(
                            text = if (hasElevenLabsKey) "API Connected" else "Add ElevenLabs Key",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (hasElevenLabsKey) tokens.emerald else tokens.cyan,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = voiceSearch,
                    onValueChange = { voiceSearch = it },
                    placeholder = { Text("Search voices...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = tokens.textMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tokens.cyan,
                        unfocusedBorderColor = tokens.border,
                        focusedContainerColor = tokens.bgDeep,
                        unfocusedContainerColor = tokens.bgDeep,
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Male", "Female").forEach { filter ->
                        val active = genderFilter == filter
                        Surface(
                            onClick = { genderFilter = filter },
                            shape = RoundedCornerShape(50),
                            color = if (active) tokens.cyan.copy(alpha = 0.2f) else tokens.bgDeep,
                            border = BorderStroke(1.dp, if (active) tokens.cyan else tokens.border)
                        ) {
                            Text(
                                text = filter,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) tokens.cyan else tokens.textMuted,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                val filtered = remember(voiceSearch, genderFilter, availableVoices) {
                    val q = voiceSearch.trim().lowercase()
                    availableVoices.filter { v ->
                        (genderFilter == "All" || v.gender.equals(genderFilter, ignoreCase = true) || v.gender == "All") &&
                            (q.isEmpty() ||
                                v.displayName.lowercase().contains(q) ||
                                v.primaryTag.lowercase().contains(q) ||
                                v.useCase.lowercase().contains(q) ||
                                v.gender.lowercase().contains(q) ||
                                v.description.lowercase().contains(q))
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    filtered.forEach { voice ->
                        val pKey = "preview_${voice.id}"
                        VoiceLibraryCard(
                            voice = voice,
                            isSelected = voice.id == currentVoiceId,
                            isPreviewLoading = previewVoiceId == voice.id,
                            isPreviewPlaying = isPlaying && playingSourceKey == pKey,
                            onSelect = {
                                speakers = speakers.map { b ->
                                    if (b.id == targetId) b.copy(voiceId = voice.id) else b
                                }
                                voicePickerTargetBlockId = null
                                onShowToast("${voice.displayName} selected!")
                            },
                            onPreview = {
                                if (isPlaying && playingSourceKey == pKey) {
                                    releasePlayer()
                                } else {
                                    onPreviewVoice(voice, selectedLang.label) { wavFile ->
                                        playWavFile(wavFile, pKey)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // 2. Voice Settings Bottom Sheet (Sliders button)
    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = tokens.panel
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Voice settings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary
                )

                Text("Language", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VOICE_LANG_PRESETS.forEach { lang ->
                        val active = lang.label == selectedLang.label
                        Surface(
                            onClick = { selectedLang = lang },
                            shape = RoundedCornerShape(50),
                            color = if (active) tokens.cyan.copy(alpha = 0.2f) else tokens.bgDeep,
                            border = BorderStroke(1.dp, if (active) tokens.cyan else tokens.border)
                        ) {
                            Text(
                                text = lang.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) tokens.cyan else tokens.textMuted,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                Text("Voice style", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VOICE_DELIVERY_STYLES.forEach { style ->
                        val active = style.id == selectedStyle.id
                        Surface(
                            onClick = { selectedStyle = style },
                            shape = RoundedCornerShape(50),
                            color = if (active) tokens.violet.copy(alpha = 0.25f) else tokens.bgDeep,
                            border = BorderStroke(1.dp, if (active) tokens.violet else tokens.border)
                        ) {
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) Color.White else tokens.textMuted,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Expressiveness", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                        Text(
                            text = when {
                                expressiveness < 0.34f -> "Calm & Steady"
                                expressiveness > 0.68f -> "Very Expressive"
                                else -> "Balanced"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.cyan
                        )
                    }
                    Slider(
                        value = expressiveness,
                        onValueChange = { expressiveness = it },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = tokens.cyan,
                            activeTrackColor = tokens.cyan,
                            inactiveTrackColor = tokens.bgDeep
                        )
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Speed", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                        Text("%.2fx".format(pace), style = MaterialTheme.typography.labelMedium, color = tokens.violet)
                    }
                    Slider(
                        value = pace,
                        onValueChange = { pace = it },
                        valueRange = 0.7f..1.4f,
                        colors = SliderDefaults.colors(
                            thumbColor = tokens.violet,
                            activeTrackColor = tokens.violet,
                            inactiveTrackColor = tokens.bgDeep
                        )
                    )
                }

                Button(
                    onClick = { showSettingsSheet = false },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.blue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // 3. History Bottom Sheet
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = tokens.panel
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Generated audio history",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary
                )
                if (historyClips.isEmpty()) {
                    Text(
                        text = "Abhi tak koi audio generate nahi hui hai.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textMuted,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        historyClips.forEach { clip ->
                            val v = availableVoices.firstOrNull { it.id == clip.voiceId } ?: availableVoices.firstOrNull() ?: NEURAL_VOICES.first()
                            VoiceHistoryItemCard(
                                clip = clip,
                                voice = v,
                                isPlaying = isPlaying && playingSourceKey == clip.id,
                                onPlay = { playWavFile(clip.wavFile, clip.id) },
                                onReuseScript = {
                                    speakers = listOf(SpeakerBlock(id = "spk_1", voiceId = v.id, text = clip.script))
                                    focusedBlockId = "spk_1"
                                    showHistorySheet = false
                                },
                                onDownload = {
                                    scope.launch {
                                        val res = saveWavToDownloads(context, clip.wavFile, clip.voiceName)
                                        res.onSuccess { info ->
                                            savedInfoByClipId = savedInfoByClipId + (clip.id to info)
                                            onShowToast("Saved in Downloads/SANDIP_AI!")
                                        }.onFailure {
                                            pendingSaveAsClip = clip
                                            val suggested = "SANDIP_${clip.voiceName.replace(Regex("[^A-Za-z0-9]"), "_")}.wav"
                                            runCatching { saveAsLauncher.launch(suggested) }
                                                .onFailure { onShowToast("Save failed — Share button se save karo.") }
                                        }
                                    }
                                },
                                onShare = { shareWavFile(context, clip.wavFile, onShowToast) },
                                onDelete = {
                                    if (playingSourceKey == clip.id) releasePlayer()
                                    onDeleteClip(clip.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
