package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AssistantMode
import com.example.data.ChatMessage
import com.example.ui.components.FormattedMessageBubble
import com.example.ui.components.GlowingComposerBar
import com.example.ui.components.LiveAppPreviewDialog
import com.example.ui.components.ProBadgePill
import com.example.ui.components.extractRunnableHtmlPreview
import com.example.ui.theme.SandipTheme
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    mode: AssistantMode,
    messages: List<ChatMessage>,
    streamingReply: String?,
    isGenerating: Boolean,
    errorMessage: String?,
    pendingAttachmentName: String?,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onSendMessage: (String) -> Unit,
    onAttachFile: () -> Unit,
    onAttachPdf: () -> Unit,
    onClearAttachment: () -> Unit,
    onDismissError: () -> Unit,
    onCopied: () -> Unit
) {
    BackHandler { onBack() }
    val tokens = SandipTheme.tokens
    var inputText by remember { mutableStateOf("") }
    var previewHtml by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val latestPreviewHtml = remember(messages) {
        messages.asReversed()
            .filter { it.role != "user" }
            .firstNotNullOfOrNull { extractRunnableHtmlPreview(it.text) }
    }

    val accentColor = when (mode) {
        AssistantMode.CODING -> tokens.emerald
        AssistantMode.PDF -> tokens.rose
        else -> tokens.cyan
    }

    val headerTitle = when (mode) {
        AssistantMode.CODING -> "Coding Assistant"
        AssistantMode.PDF -> "PDF Reader"
        AssistantMode.TOOLS -> "AI Tools Chat"
        else -> "AI Chat"
    }

    val headerSubtitle = when {
        isGenerating -> "Thinking..."
        mode == AssistantMode.CODING -> "Google AI • Live Demo"
        mode == AssistantMode.PDF -> "Google AI • Doc Analyst"
        else -> "Google AI • Online"
    }

    val starterItems: List<Pair<ImageVector, String>> = when (mode) {
        AssistantMode.CODING -> listOf(
            Icons.Filled.Bolt to "Build a neon calculator app with working buttons",
            Icons.Filled.Code to "Create an interactive to-do list app demo",
            Icons.Filled.PlayArrow to "Make a sleek stopwatch & timer app"
        )
        AssistantMode.PDF -> listOf(
            Icons.Filled.Description to "Summarize this document in 5 bullet points",
            Icons.Filled.Bolt to "List all key action items and dates",
            Icons.Filled.AutoAwesome to "Explain the main conclusions simply"
        )
        else -> listOf(
            Icons.Filled.AutoAwesome to "Plan a productive daily study schedule",
            Icons.Filled.Bolt to "Explain quantum computing simply",
            Icons.Filled.Description to "Write a crisp professional intro email"
        )
    }

    val showScrollToBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 3 && lastVisible < total - 2
        }
    }

    LaunchedEffect(messages.size, streamingReply) {
        val total = messages.size + if (streamingReply != null) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bgDeep)
            .drawBehind {
                // Soft ambient cyber-neon depth backdrop
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.12f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.15f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tokens.violet.copy(alpha = 0.13f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.72f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.88f, size.height * 0.72f)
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
            // Glassy elevated header bar
            Surface(
                color = tokens.panel.copy(alpha = 0.82f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("chat_back_button")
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
                                            listOf(accentColor.copy(alpha = 0.35f), tokens.blue.copy(alpha = 0.25f))
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        accentColor.copy(alpha = 0.55f),
                                        RoundedCornerShape(11.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (mode) {
                                        AssistantMode.CODING -> Icons.Filled.Code
                                        AssistantMode.PDF -> Icons.Filled.Description
                                        else -> Icons.Filled.AutoAwesome
                                    },
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = headerTitle,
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
                                            .background(if (isGenerating) tokens.amber else tokens.emerald)
                                    )
                                    Text(
                                        text = headerSubtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = tokens.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (latestPreviewHtml != null) {
                                Surface(
                                    onClick = { previewHtml = latestPreviewHtml },
                                    shape = RoundedCornerShape(50),
                                    color = tokens.emerald.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, tokens.emerald.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .testTag("chat_header_preview_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Open latest demo",
                                            tint = tokens.emerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Preview",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = tokens.emerald
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onNewChat,
                                modifier = Modifier.testTag("chat_new_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "New Chat",
                                    tint = tokens.cyan
                                )
                            }
                            ProBadgePill(label = "Pro")
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                    }
                    // Gradient hairline divider under header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        accentColor.copy(alpha = 0.45f),
                                        tokens.violet.copy(alpha = 0.35f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
            }

            // Message stream or elevated starter state
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                if (messages.isEmpty() && streamingReply == null) {
                    ChatEmptyHeroState(
                        mode = mode,
                        accentColor = accentColor,
                        starterItems = starterItems,
                        onAttachPdf = onAttachPdf,
                        onSelectPrompt = onSendMessage
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(messages, key = { it.id.ifBlank { "${it.role}_${it.hashCode()}" } }) { msg ->
                            FormattedMessageBubble(
                                message = msg,
                                onCopyToast = onCopied,
                                onPreviewHtml = { html -> previewHtml = html }
                            )
                        }
                        if (streamingReply != null) {
                            item(key = "streaming_active") {
                                if (streamingReply.isEmpty()) {
                                    TypingIndicatorBubble(accentColor = accentColor)
                                } else {
                                    FormattedMessageBubble(
                                        message = ChatMessage(role = "assistant", text = streamingReply),
                                        isStreaming = true,
                                        onCopyToast = onCopied
                                    )
                                }
                            }
                        }
                    }

                    // Floating jump-to-bottom button for long chats
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showScrollToBottom,
                        enter = fadeIn() + scaleIn(animationSpec = spring()),
                        exit = fadeOut() + scaleOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 12.dp)
                    ) {
                        Surface(
                            onClick = {
                                scope.launch {
                                    val target = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                                    listState.animateScrollToItem(target)
                                }
                            },
                            shape = CircleShape,
                            color = tokens.panelElevated,
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                            shadowElevation = 8.dp,
                            modifier = Modifier.testTag("chat_scroll_bottom_button")
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Scroll to latest message",
                                    tint = accentColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Error banner
            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.danger.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, tokens.danger.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Dismiss error",
                                tint = tokens.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Pending attachment chip
            if (!pendingAttachmentName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.panelElevated,
                    border = BorderStroke(1.dp, tokens.cyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AttachFile,
                            contentDescription = null,
                            tint = tokens.cyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = pendingAttachmentName,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.cyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Remove",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textMuted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onClearAttachment() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            GlowingComposerBar(
                value = inputText,
                onValueChange = { inputText = it },
                onSend = {
                    val prompt = inputText
                    inputText = ""
                    onSendMessage(prompt)
                },
                onAttachClick = if (mode == AssistantMode.PDF) onAttachPdf else onAttachFile,
                placeholder = when (mode) {
                    AssistantMode.CODING -> "App ya code describe karo..."
                    AssistantMode.PDF -> "PDF ke baare me pucho..."
                    else -> "Kuch bhi pucho..."
                },
                isGenerating = isGenerating,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }

    previewHtml?.let { html ->
        LiveAppPreviewDialog(
            htmlCode = html,
            title = if (mode == AssistantMode.CODING) "Live App Demo" else "App Preview",
            onDismiss = { previewHtml = null },
            onCopied = onCopied
        )
    }
}

@Composable
private fun ChatEmptyHeroState(
    mode: AssistantMode,
    accentColor: Color,
    starterItems: List<Pair<ImageVector, String>>,
    onAttachPdf: () -> Unit,
    onSelectPrompt: (String) -> Unit
) {
    val tokens = SandipTheme.tokens
    val breathTransition = rememberInfiniteTransition(label = "chat_hero_breath")
    val pulse by breathTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Concentric glowing hero emblem
        Box(
            modifier = Modifier.size(116.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .scale(pulse)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(accentColor.copy(alpha = 0.28f), tokens.violet.copy(alpha = 0.1f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(accentColor.copy(alpha = 0.5f), tokens.violet.copy(alpha = 0.4f))),
                        RoundedCornerShape(26.dp)
                    )
            )
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .shadow(16.dp, RoundedCornerShape(22.dp), ambientColor = accentColor, spotColor = tokens.blue)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(accentColor.copy(alpha = 0.35f), tokens.panelElevated)
                        )
                    )
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(accentColor, tokens.violet)),
                        RoundedCornerShape(22.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (mode) {
                        AssistantMode.CODING -> Icons.Filled.Code
                        AssistantMode.PDF -> Icons.Filled.Description
                        else -> Icons.Filled.AutoAwesome
                    },
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = when (mode) {
                AssistantMode.CODING -> "Build, debug & preview apps"
                AssistantMode.PDF -> "Smart PDF & doc analysis"
                else -> "Ask SANDIP AI anything"
            },
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = tokens.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when (mode) {
                AssistantMode.CODING -> "App banate hi live demo preview yahin chala ke dekho"
                AssistantMode.PDF -> "Koi bhi PDF ya file upload karke instant summary pao"
                else -> "Fast answers, ideas, coding help aur writing ek hi jagah"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp)
        )

        if (mode == AssistantMode.PDF) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAttachPdf,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.rose,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("pdf_upload_button")
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Select PDF / Document", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        starterItems.forEach { (icon, prompt) ->
            Surface(
                onClick = { onSelectPrompt(prompt) },
                shape = RoundedCornerShape(16.dp),
                color = tokens.panel.copy(alpha = 0.92f),
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.35f), tokens.border))
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = tokens.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TypingIndicatorBubble(accentColor: Color) {
    val tokens = SandipTheme.tokens
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val dotPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dot_phase"
    )

    Column(horizontalAlignment = Alignment.Start) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(tokens.cyan, tokens.blue, tokens.violet))),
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
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 6.dp))
                .background(tokens.panelElevated)
                .border(
                    1.dp,
                    Brush.linearGradient(listOf(accentColor.copy(alpha = 0.45f), tokens.border)),
                    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 6.dp)
                )
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(3) { idx ->
                val dist = kotlin.math.abs(dotPhase - idx).coerceAtMost(1f)
                val lift = (1f - dist) * -4f
                val alpha = 0.35f + (1f - dist) * 0.65f
                Box(
                    modifier = Modifier
                        .offset(y = lift.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = alpha))
                )
            }
        }
    }
}
