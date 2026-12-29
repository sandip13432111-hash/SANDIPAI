package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.AppScreen
import com.example.data.AssistantMode
import com.example.ui.components.GlowingComposerBar
import com.example.ui.components.ProBadgePill
import com.example.ui.components.SandipBrandLogo
import com.example.ui.theme.SandipTheme

private data class HomeFeatureTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val secondaryTint: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    modelDisplayName: String,
    isGenerating: Boolean,
    pendingAttachmentName: String?,
    appConfig: AppConfig = AppConfig(),
    isAdmin: Boolean = false,
    onOpenDrawer: () -> Unit,
    onOpenProInfo: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onStartChatMode: (AssistantMode, AppScreen) -> Unit,
    onSendPrompt: (String) -> Unit,
    onAttachClick: () -> Unit,
    onClearAttachment: () -> Unit
) {
    val tokens = SandipTheme.tokens
    var promptText by remember { mutableStateOf("") }

    val tiles = listOf(
        HomeFeatureTile(
            title = "AI Chat",
            subtitle = "Ask anything",
            icon = Icons.Filled.ChatBubble,
            tint = tokens.blue,
            secondaryTint = tokens.cyan,
            tag = "tile_ai_chat",
            onClick = { onStartChatMode(AssistantMode.CHAT, AppScreen.CHAT) }
        ),
        HomeFeatureTile(
            title = "AI Image",
            subtitle = "Create images",
            icon = Icons.Filled.Image,
            tint = tokens.magenta,
            secondaryTint = tokens.violet,
            tag = "tile_ai_image",
            onClick = { onNavigate(AppScreen.IMAGE_GEN) }
        ),
        HomeFeatureTile(
            title = "Voice Chat",
            subtitle = "Talk & chat",
            icon = Icons.Filled.Mic,
            tint = tokens.cyan,
            secondaryTint = tokens.emerald,
            tag = "tile_voice_chat",
            onClick = { onNavigate(AppScreen.VOICE_CHAT) }
        ),
        HomeFeatureTile(
            title = "PDF Reader",
            subtitle = "Read files",
            icon = Icons.Filled.Description,
            tint = tokens.rose,
            secondaryTint = tokens.amber,
            tag = "tile_pdf_reader",
            onClick = { onStartChatMode(AssistantMode.PDF, AppScreen.PDF_READER) }
        ),
        HomeFeatureTile(
            title = "Coding",
            subtitle = "Write code",
            icon = Icons.Filled.Code,
            tint = tokens.emerald,
            secondaryTint = tokens.cyan,
            tag = "tile_coding",
            onClick = { onStartChatMode(AssistantMode.CODING, AppScreen.CODING) }
        ),
        HomeFeatureTile(
            title = "More Tools",
            subtitle = "Explore more",
            icon = Icons.Filled.GridView,
            tint = tokens.amber,
            secondaryTint = tokens.gold,
            tag = "tile_more_tools",
            onClick = { onNavigate(AppScreen.TOOLS) }
        )
    )

    val auraAlpha = if (tokens.isDark) 0.34f else 0.18f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        tokens.bgDeep,
                        tokens.panel.copy(alpha = 0.72f),
                        tokens.bgDeep
                    )
                )
            )
    ) {
        // Multi-color ambient aurora orbs
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(300.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            tokens.magenta.copy(alpha = auraAlpha),
                            tokens.violet.copy(alpha = auraAlpha * 0.45f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(300.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            tokens.cyan.copy(alpha = auraAlpha),
                            tokens.blue.copy(alpha = auraAlpha * 0.4f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(340.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            tokens.amber.copy(alpha = auraAlpha * 0.55f),
                            tokens.violet.copy(alpha = auraAlpha * 0.5f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar matching mockup
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("home_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "Open menu",
                            tint = tokens.textPrimary
                        )
                    }
                    SandipBrandLogo(size = 34.dp, glowAlpha = 0.35f)
                    Spacer(modifier = Modifier.width(2.dp))
                    Column {
                        Row {
                            Text(
                                text = "SANDIP ",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "AI",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    brush = Brush.horizontalGradient(
                                        listOf(tokens.cyan, tokens.magenta, tokens.gold)
                                    )
                                )
                            )
                        }
                        Text(
                            text = modelDisplayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textMuted
                        )
                    }
                }
                ProBadgePill(
                    label = if (isAdmin) "Admin" else "Pro",
                    onClick = onOpenProInfo,
                    modifier = Modifier.testTag("home_pro_badge")
                )
            }

            if (appConfig.maintenanceMode && !isAdmin) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.amber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, tokens.amber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(bottom = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = tokens.amber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "App is under maintenance. Some features may be paused temporarily.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textPrimary
                        )
                    }
                }
            }

            if (appConfig.announcementEnabled && appConfig.announcement.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.cyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, tokens.cyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(bottom = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = null,
                            tint = tokens.cyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = appConfig.announcement,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = tokens.textPrimary
                        )
                    }
                }
            }

            // Scrollable hero + 2x3 feature grid
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                SandipBrandLogo(size = 98.dp, glowAlpha = 0.72f)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = buildAnnotatedString {
                        append("Hello, I'm ")
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.ExtraBold,
                                brush = Brush.horizontalGradient(
                                    listOf(tokens.cyan, tokens.violet, tokens.magenta, tokens.gold)
                                )
                            )
                        ) {
                            append("SANDIP AI")
                        }
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    color = tokens.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "How can I help you today?",
                    style = MaterialTheme.typography.bodyLarge,
                    color = tokens.textMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(26.dp))

                tiles.chunked(2).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowTiles.forEach { tile ->
                            FeatureGridCard(
                                tile = tile,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Featured full-width AI Voice Studio card on Home screen
                Surface(
                    onClick = { onNavigate(AppScreen.VOICE_GEN) },
                    shape = RoundedCornerShape(20.dp),
                    color = tokens.panel.copy(alpha = 0.94f),
                    border = BorderStroke(
                        width = 1.4.dp,
                        brush = Brush.horizontalGradient(
                            listOf(tokens.magenta, tokens.violet, tokens.cyan, tokens.gold)
                        )
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .testTag("tile_voice_gen")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        tokens.magenta.copy(alpha = 0.22f),
                                        tokens.violet.copy(alpha = 0.16f),
                                        tokens.cyan.copy(alpha = 0.18f)
                                    )
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(tokens.magenta, tokens.violet, tokens.cyan)
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(15.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RecordVoiceOver,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "AI Voice Studio",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = tokens.emerald.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, tokens.emerald.copy(alpha = 0.75f))
                                ) {
                                    Text(
                                        text = "FREE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = tokens.emerald,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "9 AI voices • ElevenLabs • Save WAV",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open AI Voice Studio",
                            tint = tokens.gold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Optional attachment preview strip
            if (!pendingAttachmentName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.panelElevated,
                    border = BorderStroke(1.dp, tokens.cyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Attached: $pendingAttachmentName",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.cyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Remove",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textMuted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onClearAttachment() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Bottom chat composer
            GlowingComposerBar(
                value = promptText,
                onValueChange = { promptText = it },
                onSend = {
                    val toSend = promptText
                    promptText = ""
                    onSendPrompt(toSend)
                },
                onAttachClick = onAttachClick,
                isGenerating = isGenerating,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .padding(bottom = 14.dp)
            )
        }
    }
}

@Composable
private fun FeatureGridCard(
    tile: HomeFeatureTile,
    modifier: Modifier = Modifier
) {
    val tokens = SandipTheme.tokens
    Surface(
        onClick = tile.onClick,
        shape = RoundedCornerShape(20.dp),
        color = tokens.panel.copy(alpha = 0.92f),
        border = BorderStroke(
            width = 1.25.dp,
            brush = Brush.linearGradient(
                listOf(tile.tint.copy(alpha = 0.85f), tile.secondaryTint.copy(alpha = 0.65f))
            )
        ),
        modifier = modifier
            .height(84.dp)
            .testTag(tile.tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            tile.tint.copy(alpha = if (tokens.isDark) 0.2f else 0.12f),
                            tile.secondaryTint.copy(alpha = if (tokens.isDark) 0.08f else 0.05f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(listOf(tile.tint, tile.secondaryTint))
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tile.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
