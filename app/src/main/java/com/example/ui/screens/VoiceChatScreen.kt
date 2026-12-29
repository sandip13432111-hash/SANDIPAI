package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.VoiceHelper
import com.example.ui.components.ProBadgePill
import com.example.ui.theme.SandipTheme
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun VoiceChatScreen(
    language: String,
    userTranscript: String,
    replyText: String,
    isBusy: Boolean,
    aiError: String?,
    onBack: () -> Unit,
    onQueryReady: (String, (String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val tokens = SandipTheme.tokens
    val keyboardController = LocalSoftwareKeyboardController.current
    val voiceHelper = remember(context) { VoiceHelper(context) }

    val isListening by voiceHelper.isListening.collectAsStateWithLifecycle()
    val isSpeaking by voiceHelper.isSpeaking.collectAsStateWithLifecycle()
    val partialText by voiceHelper.partialText.collectAsStateWithLifecycle()
    val rmsLevel by voiceHelper.rmsLevel.collectAsStateWithLifecycle()
    val speechError by voiceHelper.errorMessage.collectAsStateWithLifecycle()

    var permissionDenied by remember { mutableStateOf(false) }
    var typedPrompt by remember { mutableStateOf("") }

    fun submitQuery(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        voiceHelper.clearError()
        voiceHelper.stopListening()
        onQueryReady(clean) { reply ->
            voiceHelper.speak(reply, language)
        }
    }

    val systemSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                submitQuery(spoken)
            } else {
                voiceHelper.setError("Awaz samajh nahi aayi. Dobara try karo ya neeche type karo.")
            }
        }
    }

    fun launchSpeechWithFallback() {
        voiceHelper.startListening(
            language = language,
            onUnavailable = {
                if (voiceHelper.hasSystemSpeechActivity()) {
                    try {
                        systemSpeechLauncher.launch(voiceHelper.buildRecognizerIntent(language))
                    } catch (_: ActivityNotFoundException) {
                        voiceHelper.setError("Is device par voice mic engine nahi hai. Neeche type karke reply sun sakte ho.")
                    } catch (_: Exception) {
                        voiceHelper.setError("Voice mic start nahi ho paya. Neeche type karke pucho.")
                    }
                } else {
                    voiceHelper.setError("Is device/emulator par voice mic engine nahi hai. Neeche type karke reply sun sakte ho.")
                }
            },
            onFinalResult = { spoken ->
                submitQuery(spoken)
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionDenied = !granted
        if (granted) {
            launchSpeechWithFallback()
        }
    }

    DisposableEffect(voiceHelper) {
        onDispose { voiceHelper.release() }
    }

    BackHandler {
        voiceHelper.release()
        onBack()
    }

    val transition = rememberInfiniteTransition(label = "voice_studio_motion")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isListening || isBusy || isSpeaking) 5500 else 14000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val breath by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breath"
    )

    val stateAccent = when {
        isListening -> tokens.emerald
        isBusy -> tokens.violet
        isSpeaking -> tokens.cyan
        else -> tokens.blue
    }
    val secondaryAccent = when {
        isListening -> tokens.cyan
        isBusy -> tokens.magenta
        isSpeaking -> tokens.blue
        else -> tokens.violet
    }
    val activeEnergy = isListening || isSpeaking || isBusy
    val orbScale = when {
        isListening -> 1f + rmsLevel * 0.16f
        activeEnergy -> breath
        else -> 1f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bgDeep)
            .drawBehind {
                // Atmospheric dynamic ambient glows reacting to voice state
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            stateAccent.copy(alpha = if (activeEnergy) 0.28f else 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.36f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.5f, size.height * 0.36f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryAccent.copy(alpha = if (activeEnergy) 0.22f else 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.78f),
                        radius = size.width * 0.75f
                    ),
                    radius = size.width * 0.75f,
                    center = Offset(size.width * 0.85f, size.height * 0.78f)
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Glassy Header matching ChatScreen
            Surface(
                color = tokens.panel.copy(alpha = 0.82f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = {
                                    voiceHelper.release()
                                    onBack()
                                },
                                modifier = Modifier.testTag("voice_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = tokens.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(stateAccent.copy(alpha = 0.35f), secondaryAccent.copy(alpha = 0.25f))
                                        )
                                    )
                                    .border(1.dp, stateAccent.copy(alpha = 0.55f), RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = stateAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Voice Studio",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(stateAccent)
                                    )
                                    Text(
                                        text = when {
                                            isListening -> "Listening live..."
                                            isBusy -> "Thinking..."
                                            isSpeaking -> "Speaking reply..."
                                            else -> "Google AI • Ready"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = tokens.textMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        ProBadgePill(label = language)
                    }
                    // Gradient hairline divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        stateAccent.copy(alpha = 0.55f),
                                        secondaryAccent.copy(alpha = 0.45f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
            }

            // Center scrollable stage: Living Orb + Status + Transcript + Reply Card
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Multi-layered Living AI Voice Orb
                Box(
                    modifier = Modifier
                        .size(236.dp)
                        .scale(orbScale),
                    contentAlignment = Alignment.Center
                ) {
                    // Ambient outer aura halo
                    Box(
                        modifier = Modifier
                            .size(232.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        stateAccent.copy(alpha = if (activeEnergy) 0.36f else 0.18f),
                                        secondaryAccent.copy(alpha = if (activeEnergy) 0.14f else 0.05f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Rotating orbital arc ring
                    Canvas(
                        modifier = Modifier
                            .size(214.dp)
                            .rotate(orbitAngle)
                    ) {
                        val strokeW = 2.dp.toPx()
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(Color.Transparent, stateAccent, secondaryAccent, Color.Transparent)
                            ),
                            startAngle = 0f,
                            sweepAngle = 210f,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(Color.Transparent, secondaryAccent.copy(alpha = 0.7f), Color.Transparent)
                            ),
                            startAngle = 235f,
                            sweepAngle = 95f,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }

                    // Counter-rotating soft dashed ring
                    Canvas(
                        modifier = Modifier
                            .size(182.dp)
                            .rotate(-orbitAngle * 0.6f)
                    ) {
                        val strokeW = 1.5.dp.toPx()
                        for (seg in 0 until 6) {
                            drawArc(
                                color = if (seg % 2 == 0) stateAccent.copy(alpha = 0.48f) else secondaryAccent.copy(alpha = 0.3f),
                                startAngle = seg * 60f + 8f,
                                sweepAngle = 32f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                    }

                    // Central interactive glass orb button
                    Box(
                        modifier = Modifier
                            .size(138.dp)
                            .shadow(
                                elevation = if (activeEnergy) 26.dp else 14.dp,
                                shape = CircleShape,
                                ambientColor = stateAccent,
                                spotColor = secondaryAccent
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        stateAccent.copy(alpha = if (activeEnergy) 0.48f else 0.28f),
                                        tokens.panelElevated,
                                        tokens.panel
                                    )
                                )
                            )
                            .border(
                                width = 2.5.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.55f), stateAccent, secondaryAccent)
                                ),
                                shape = CircleShape
                            )
                            .clickable {
                                when {
                                    isListening -> voiceHelper.stopListening()
                                    isSpeaking -> voiceHelper.stopSpeaking()
                                    else -> {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            permissionDenied = false
                                            launchSpeechWithFallback()
                                        } else {
                                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                }
                            }
                            .testTag("voice_mic_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isBusy -> CircularProgressIndicator(
                                color = tokens.cyan,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(46.dp)
                            )
                            isSpeaking -> Icon(
                                imageVector = Icons.Filled.VolumeUp,
                                contentDescription = "Stop speaking reply",
                                tint = Color.White,
                                modifier = Modifier.size(54.dp)
                            )
                            isListening -> Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = "Stop listening",
                                tint = Color.White,
                                modifier = Modifier.size(48.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "Tap to speak",
                                tint = Color.White,
                                modifier = Modifier.size(54.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Status badge pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = stateAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, stateAccent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(stateAccent)
                        )
                        Text(
                            text = when {
                                isListening -> "Listening..."
                                isBusy -> "Thinking..."
                                isSpeaking -> "Speaking • tap orb to stop"
                                else -> "Tap orb to speak"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Error / Live partial text / User transcript
                val isError = permissionDenied || !speechError.isNullOrBlank() || !aiError.isNullOrBlank()
                val statusBody = when {
                    permissionDenied -> "Microphone permission chahiye. Allow karo ya neeche type karke reply suno."
                    !speechError.isNullOrBlank() -> speechError.orEmpty()
                    !aiError.isNullOrBlank() -> aiError
                    isListening && partialText.isNotBlank() -> partialText
                    userTranscript.isNotBlank() -> "“$userTranscript”"
                    else -> "Kuch bhi bolo — main sun raha hoon aur bolkar jawab dunga"
                }

                if (isError) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.danger.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, tokens.danger.copy(alpha = 0.5f)),
                        modifier = Modifier.widthIn(max = 420.dp)
                    ) {
                        Text(
                            text = statusBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                } else {
                    Text(
                        text = statusBody,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontStyle = if (userTranscript.isNotBlank() || (isListening && partialText.isNotBlank())) {
                                FontStyle.Italic
                            } else FontStyle.Normal
                        ),
                        color = if (isListening && partialText.isNotBlank()) tokens.cyan else tokens.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 360.dp)
                    )
                }

                // Elevated AI Reply Card with avatar header + glowing Replay button
                AnimatedVisibility(
                    visible = replyText.isNotBlank(),
                    enter = fadeIn() + scaleIn(animationSpec = spring(), initialScale = 0.96f),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = tokens.panelElevated.copy(alpha = 0.94f),
                        border = BorderStroke(
                            1.dp,
                            Brush.linearGradient(listOf(stateAccent.copy(alpha = 0.45f), tokens.border))
                        ),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                            .widthIn(max = 460.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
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
                                            modifier = Modifier.size(12.dp)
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
                                }
                                IconButton(
                                    onClick = {
                                        if (isSpeaking) voiceHelper.stopSpeaking()
                                        else voiceHelper.speak(replyText, language)
                                    },
                                    modifier = Modifier.testTag("voice_replay_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(stateAccent.copy(alpha = 0.16f))
                                            .border(1.dp, stateAccent.copy(alpha = 0.45f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                                            contentDescription = if (isSpeaking) "Stop speaking" else "Replay voice reply",
                                            tint = stateAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = replyText,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = tokens.textPrimary
                            )
                        }
                    }
                }
            }

            // Bottom Studio Controls: Equalizer + Glassy Input Dock + End Pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Symmetrical glowing waveform equalizer
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    val barCount = 36
                    val gap = size.width / (barCount * 1.75f)
                    val barWidth = (size.width - gap * (barCount - 1)) / barCount
                    val midY = size.height / 2f
                    val gradient = Brush.horizontalGradient(
                        listOf(secondaryAccent, stateAccent, tokens.cyan, secondaryAccent)
                    )

                    for (i in 0 until barCount) {
                        val centerWeight = 1f - abs((i - barCount / 2f) / (barCount / 2f))
                        val wave = sin(wavePhase + i * 0.46f).toFloat()
                        val amp = when {
                            isListening -> (0.24f + rmsLevel * 0.76f) * (0.35f + abs(wave) * 0.65f)
                            isSpeaking || isBusy -> 0.30f + abs(wave) * 0.68f
                            else -> 0.14f + abs(wave) * 0.24f
                        }
                        val h = (size.height * amp * (0.30f + centerWeight * 0.70f)).coerceAtLeast(6f)
                        val x = i * (barWidth + gap)
                        drawRoundRect(
                            brush = gradient,
                            topLeft = Offset(x, midY - h / 2f),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                            alpha = 0.45f + centerWeight * 0.55f
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Glassy composer bar matching ChatScreen
                val hasTyped = typedPrompt.isNotBlank()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = if (hasTyped) 14.dp else 6.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = stateAccent.copy(alpha = 0.4f),
                            spotColor = secondaryAccent.copy(alpha = 0.35f)
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(tokens.panel, tokens.panelElevated.copy(alpha = 0.96f))
                            )
                        )
                        .border(
                            width = if (hasTyped) 1.4.dp else 1.dp,
                            brush = Brush.horizontalGradient(
                                if (hasTyped) listOf(stateAccent, tokens.cyan, secondaryAccent)
                                else listOf(tokens.border, stateAccent.copy(alpha = 0.45f), secondaryAccent.copy(alpha = 0.38f))
                            ),
                            shape = RoundedCornerShape(28.dp)
                        )
                        .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (typedPrompt.isEmpty()) {
                            Text(
                                text = "Type karke bhi reply suno...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = typedPrompt,
                            onValueChange = { typedPrompt = it },
                            singleLine = true,
                            textStyle = TextStyle(color = tokens.textPrimary, fontSize = 15.sp),
                            cursorBrush = SolidColor(tokens.cyan),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (typedPrompt.isNotBlank() && !isBusy) {
                                        val q = typedPrompt
                                        typedPrompt = ""
                                        keyboardController?.hide()
                                        submitQuery(q)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voice_text_input")
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    if (hasTyped && !isBusy) listOf(tokens.cyan, tokens.blue, tokens.violet)
                                    else listOf(tokens.panelElevated, tokens.border)
                                )
                            )
                            .clickable(enabled = hasTyped && !isBusy) {
                                val q = typedPrompt
                                typedPrompt = ""
                                keyboardController?.hide()
                                submitQuery(q)
                            }
                            .testTag("voice_send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send to voice assistant",
                            tint = if (hasTyped && !isBusy) Color.White else tokens.textMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Sleek End Session pill button
                Surface(
                    onClick = {
                        voiceHelper.release()
                        onBack()
                    },
                    shape = RoundedCornerShape(50),
                    color = tokens.danger.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, tokens.danger.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .width(156.dp)
                        .height(48.dp)
                        .testTag("voice_end_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CallEnd,
                            contentDescription = null,
                            tint = tokens.danger,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "End Call",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                    }
                }
            }
        }
    }
}
