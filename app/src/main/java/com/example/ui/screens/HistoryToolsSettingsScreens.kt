package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import com.example.data.AiModels
import com.example.data.AssistantMode
import com.example.data.Conversation
import com.example.data.SettingsData
import com.example.data.UiState
import com.example.ui.components.SandipAvatar
import com.example.ui.theme.SandipTheme

@Composable
fun HistoryScreen(
    conversationsState: UiState<List<Conversation>>,
    onBack: () -> Unit,
    onOpenConversation: (Conversation) -> Unit,
    onDeleteConversation: (String) -> Unit
) {
    BackHandler { onBack() }
    val tokens = SandipTheme.tokens
    var searchQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bgDeep)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("history_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Text("Chat History", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search conversations...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = tokens.textMuted) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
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
                .widthIn(max = 680.dp)
                .padding(bottom = 12.dp)
                .testTag("history_search_input")
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
        ) {
            when (conversationsState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(
                        color = tokens.cyan,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is UiState.Error -> {
                    Text(
                        text = conversationsState.message,
                        color = tokens.danger,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }
                is UiState.Success -> {
                    val filtered = remember(conversationsState.data, searchQuery) {
                        if (searchQuery.isBlank()) conversationsState.data
                        else conversationsState.data.filter {
                            it.title.contains(searchQuery, ignoreCase = true) ||
                                it.lastMessage.contains(searchQuery, ignoreCase = true)
                        }
                    }
                    if (filtered.isEmpty()) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = tokens.textMuted.copy(alpha = 0.6f),
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (searchQuery.isBlank()) "No saved chats yet" else "No matching chats",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Start a conversation to see it saved here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textMuted
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { conv ->
                                val mode = AssistantMode.fromRaw(conv.mode)
                                val iconTint = when (mode) {
                                    AssistantMode.CODING -> tokens.emerald
                                    AssistantMode.PDF -> tokens.rose
                                    AssistantMode.VOICE -> tokens.cyan
                                    AssistantMode.TOOLS -> tokens.amber
                                    else -> tokens.blue
                                }
                                val icon = when (mode) {
                                    AssistantMode.CODING -> Icons.Filled.Code
                                    AssistantMode.PDF -> Icons.Filled.Description
                                    AssistantMode.VOICE -> Icons.Filled.Mic
                                    else -> Icons.Filled.ChatBubble
                                }
                                Surface(
                                    onClick = { onOpenConversation(conv) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = tokens.panel,
                                    border = BorderStroke(1.dp, tokens.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("history_item_${conv.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(iconTint.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = conv.title.ifBlank { mode.displayName },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = tokens.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = conv.lastMessage.ifBlank { "${conv.messageCount} messages" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteConversation(conv.id) },
                                            modifier = Modifier.testTag("history_delete_${conv.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete chat",
                                                tint = tokens.textMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ToolPreset(
    val title: String,
    val description: String,
    val prompt: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun ToolsScreen(
    onBack: () -> Unit,
    onOpenVoiceGen: () -> Unit = {},
    onLaunchToolPrompt: (String) -> Unit
) {
    BackHandler { onBack() }
    val tokens = SandipTheme.tokens
    val tools = listOf(
        ToolPreset(
            "Email Writer",
            "Draft polished emails fast",
            "Help me write a clear, professional email about: ",
            Icons.Filled.Email,
            tokens.blue
        ),
        ToolPreset(
            "Summarizer",
            "Condense long articles",
            "Summarize the following text into crisp bullet points and key takeaways:\n\n",
            Icons.Filled.Summarize,
            tokens.cyan
        ),
        ToolPreset(
            "Translator",
            "Natural language translation",
            "Translate the following text accurately into natural Hindi and Spanish:\n\n",
            Icons.Filled.Translate,
            tokens.violet
        ),
        ToolPreset(
            "Idea Studio",
            "Brainstorm fresh concepts",
            "Give me 7 creative, high-impact ideas for: ",
            Icons.Filled.Lightbulb,
            tokens.amber
        ),
        ToolPreset(
            "Resume Helper",
            "Sharpen career bullets",
            "Rewrite these resume bullet points to sound stronger and more measurable:\n\n",
            Icons.Filled.WorkOutline,
            tokens.emerald
        ),
        ToolPreset(
            "Quiz Maker",
            "Turn notes into quizzes",
            "Create a 5-question multiple choice quiz with answers about: ",
            Icons.Filled.Quiz,
            tokens.rose
        ),
        ToolPreset(
            "Grammar Polish",
            "Fix tone & clarity",
            "Proofread and polish the grammar and clarity of this message:\n\n",
            Icons.Filled.AutoFixHigh,
            tokens.cyan
        ),
        ToolPreset(
            "Code Review",
            "Find bugs & optimize",
            "Review this code for bugs, performance improvements, and clean style:\n\n",
            Icons.Filled.Code,
            tokens.blue
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bgDeep)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("tools_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Text("More Tools", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                onClick = onOpenVoiceGen,
                shape = RoundedCornerShape(18.dp),
                color = tokens.panel,
                border = BorderStroke(1.dp, tokens.cyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tools_voice_gen_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                listOf(tokens.cyan.copy(alpha = 0.22f), tokens.blue.copy(alpha = 0.14f), tokens.panel)
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.cyan.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RecordVoiceOver,
                            contentDescription = null,
                            tint = tokens.cyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Voice Generator  •  Free",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Text to Speech • Save & Share WAV",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = tokens.cyan
                    )
                }
            }
            tools.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { tool ->
                        Surface(
                            onClick = { onLaunchToolPrompt(tool.prompt) },
                            shape = RoundedCornerShape(18.dp),
                            color = tokens.panel,
                            border = BorderStroke(1.dp, tokens.border),
                            modifier = Modifier
                                .weight(1f)
                                .height(126.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tool.tint.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(tool.icon, contentDescription = null, tint = tool.tint, modifier = Modifier.size(22.dp))
                                }
                                Column {
                                    Text(
                                        text = tool.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tool.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private val LANGUAGES = listOf("English", "Hindi", "Spanish", "French", "German", "Japanese")

@Composable
fun SettingsScreen(
    settings: SettingsData,
    userEmail: String?,
    onBack: () -> Unit,
    onSelectModel: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onClearAllData: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit,
    onOptionalSignIn: (() -> Unit)? = null,
    elevenLabsBusy: Boolean = false,
    elevenLabsStatus: String? = null,
    elevenLabsVoiceCount: Int = 0,
    onSaveElevenLabsKey: (String) -> Unit = {},
    onClearElevenLabsKey: () -> Unit = {},
    onGetElevenLabsKey: () -> Unit = {}
) {
    BackHandler { onBack() }
    val tokens = SandipTheme.tokens
    var showModelDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var elevenLabsKeyDraft by remember { mutableStateOf(settings.elevenLabsApiKey) }
    var showKeyText by remember { mutableStateOf(false) }

    LaunchedEffect(settings.elevenLabsApiKey) {
        elevenLabsKeyDraft = settings.elevenLabsApiKey
    }

    val selectedModel = AiModels.resolve(settings.selectedModelId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bgDeep)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Text("Settings", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profile card matching mockup
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = tokens.panel,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SandipAvatar(size = 64.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "SANDIP AI",
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.textPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verified",
                                tint = tokens.blue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = userEmail ?: selectedModel.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = tokens.emerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pro Plan Active",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.emerald
                            )
                        }
                    }
                }
            }

            Text(
                text = "AI Configuration",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textMuted,
                modifier = Modifier.padding(start = 4.dp)
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = tokens.panel,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsNavRow(Icons.Filled.Memory, "AI Engine", selectedModel.displayName, "setting_ai_model") {
                        showModelDialog = true
                    }
                    HorizontalDivider(color = tokens.border.copy(alpha = 0.6f))
                    SettingsNavRow(Icons.Filled.Language, "Language", settings.language, "setting_language") {
                        showLanguageDialog = true
                    }
                    HorizontalDivider(color = tokens.border.copy(alpha = 0.6f))
                    SettingsToggleRow(
                        icon = Icons.Filled.Palette,
                        title = "Dark Mode",
                        checked = settings.darkMode,
                        tag = "setting_dark_mode",
                        onCheckedChange = onToggleDarkMode
                    )
                    HorizontalDivider(color = tokens.border.copy(alpha = 0.6f))
                    SettingsToggleRow(
                        icon = Icons.Filled.Save,
                        title = "Auto Save Chats",
                        checked = settings.autoSaveChats,
                        tag = "setting_auto_save",
                        onCheckedChange = onToggleAutoSave
                    )
                    HorizontalDivider(color = tokens.border.copy(alpha = 0.6f))
                    SettingsToggleRow(
                        icon = Icons.Filled.Notifications,
                        title = "Show Notifications",
                        checked = settings.showNotifications,
                        tag = "setting_notifications",
                        onCheckedChange = onToggleNotifications
                    )
                }
            }

            // ElevenLabs API Key configuration card
            val hasSavedKey = settings.elevenLabsApiKey.isNotBlank()
            Text(
                text = "ElevenLabs Voice API",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textMuted,
                modifier = Modifier.padding(start = 4.dp)
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = tokens.panel,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (hasSavedKey) tokens.emerald.copy(alpha = 0.55f) else tokens.border
                ),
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
                                imageVector = Icons.Filled.Key,
                                contentDescription = null,
                                tint = tokens.cyan,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = "ElevenLabs API Key",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (hasSavedKey) tokens.emerald.copy(alpha = 0.16f) else tokens.bgDeep,
                            border = BorderStroke(
                                1.dp,
                                if (hasSavedKey) tokens.emerald.copy(alpha = 0.55f) else tokens.border
                            )
                        ) {
                            Text(
                                text = if (hasSavedKey) {
                                    if (elevenLabsVoiceCount > 0) "$elevenLabsVoiceCount Voices" else "Saved"
                                } else "Optional",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (hasSavedKey) tokens.emerald else tokens.textMuted,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = "Apni ElevenLabs API key paste karein taaki AI Voice Studio mein real ElevenLabs voices (including Bunty ya aapki library voices) load ho sakein. Key sirf aapke phone par save hoti hai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textMuted
                    )

                    OutlinedTextField(
                        value = elevenLabsKeyDraft,
                        onValueChange = { elevenLabsKeyDraft = it },
                        placeholder = { Text("sk_... paste ElevenLabs API key") },
                        singleLine = true,
                        visualTransformation = if (showKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showKeyText = !showKeyText },
                                modifier = Modifier.testTag("elevenlabs_toggle_visibility")
                            ) {
                                Icon(
                                    imageVector = if (showKeyText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showKeyText) "Hide API key" else "Show API key",
                                    tint = tokens.textMuted
                                )
                            }
                        },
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
                            .testTag("elevenlabs_api_key_input")
                    )

                    if (!elevenLabsStatus.isNullOrBlank()) {
                        Text(
                            text = elevenLabsStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (elevenLabsStatus.contains("connected", ignoreCase = true) ||
                                elevenLabsStatus.contains("ready", ignoreCase = true)
                            ) tokens.emerald else tokens.amber
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onGetElevenLabsKey,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, tokens.cyan.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("elevenlabs_get_key_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = tokens.cyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Get Key",
                                color = tokens.cyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = { onSaveElevenLabsKey(elevenLabsKeyDraft.trim()) },
                            enabled = !elevenLabsBusy && elevenLabsKeyDraft.trim().isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.cyan,
                                contentColor = Color(0xFF06101B)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("elevenlabs_save_key_button")
                        ) {
                            if (elevenLabsBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF06101B)
                                )
                            } else {
                                Text(
                                    text = "Save & Test",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (hasSavedKey) {
                        TextButton(
                            onClick = {
                                elevenLabsKeyDraft = ""
                                onClearElevenLabsKey()
                            },
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("elevenlabs_remove_key_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = null,
                                tint = tokens.danger,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Remove Key", color = tokens.danger)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = tokens.panel,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    if (userEmail == null && onOptionalSignIn != null) {
                        SettingsNavRow(
                            icon = Icons.Filled.AccountCircle,
                            title = "Admin / Cloud Sign-In",
                            value = "Optional",
                            tag = "setting_optional_signin",
                            onClick = onOptionalSignIn
                        )
                        HorizontalDivider(color = tokens.border.copy(alpha = 0.6f))
                    }
                    SettingsNavRow(Icons.AutoMirrored.Filled.HelpOutline, "Help & Support", "", "setting_help") { onOpenHelp() }
                    HorizontalDivider(color = tokens.border.copy(alpha = 0.6f))
                    SettingsNavRow(Icons.Filled.Info, "About App", "", "setting_about") { onOpenAbout() }
                }
            }

            Surface(
                onClick = { showClearConfirm = true },
                shape = RoundedCornerShape(16.dp),
                color = tokens.danger.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, tokens.danger.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("setting_clear_data_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = tokens.danger)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Clear All Data",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.danger
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showModelDialog) {
        AlertDialog(
            onDismissRequest = { showModelDialog = false },
            containerColor = tokens.panel,
            title = { Text("Select AI Model", color = tokens.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiModels.options.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectModel(option.id)
                                    showModelDialog = false
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = option.id == settings.selectedModelId,
                                onClick = {
                                    onSelectModel(option.id)
                                    showModelDialog = false
                                }
                            )
                            Column {
                                Text(option.displayName, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                Text(option.tagline, style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModelDialog = false }) { Text("Close") }
            }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = tokens.panel,
            title = { Text("Response Language", color = tokens.textPrimary) },
            text = {
                Column {
                    LANGUAGES.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelectLanguage(lang)
                                    showLanguageDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = lang == settings.language,
                                onClick = {
                                    onSelectLanguage(lang)
                                    showLanguageDialog = false
                                }
                            )
                            Text(lang, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("Close") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = tokens.panel,
            title = { Text("Clear All Data?", color = tokens.textPrimary) },
            text = {
                Text(
                    "This permanently deletes your saved chat conversations, image prompt history, and resets app preferences.",
                    color = tokens.textMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearAllData()
                    }
                ) { Text("Clear", color = tokens.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    value: String,
    tag: String,
    onClick: () -> Unit
) {
    val tokens = SandipTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tokens.cyan, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = tokens.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (value.isNotEmpty()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textMuted
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = tokens.textMuted)
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = SandipTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tokens.cyan, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = tokens.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = tokens.blue,
                uncheckedTrackColor = tokens.bgDeep,
                uncheckedBorderColor = tokens.border
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
