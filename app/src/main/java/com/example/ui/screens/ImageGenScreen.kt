package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ImageSaver
import com.example.data.ImageGenUiState
import com.example.data.ImagePromptRecord
import com.example.data.UiState
import com.example.ui.components.ProBadgePill
import com.example.ui.theme.SandipTheme

private val STYLE_PRESETS = listOf(
    "Cyber Neon",
    "Anime Art",
    "Photorealistic",
    "3D Render",
    "Digital Fantasy",
    "Natural"
)

@Composable
fun ImageGenScreen(
    state: ImageGenUiState,
    promptHistory: UiState<List<ImagePromptRecord>>,
    onBack: () -> Unit,
    onGenerate: (String, String) -> Unit,
    onShowToast: (String) -> Unit
) {
    BackHandler { onBack() }
    val tokens = SandipTheme.tokens
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("A futuristic hero with a glowing crown, neon blue background, ultra detailed") }
    var selectedStyle by remember { mutableStateOf("Cyber Neon") }

    val shimmerTransition = rememberInfiniteTransition(label = "img_shimmer")
    val shimmerOffset by shimmerTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("image_gen_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = tokens.textPrimary
                    )
                }
                Text(
                    text = "AI Image Generator",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary
                )
            }
            ProBadgePill(label = "Free")
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Describe your image") },
                placeholder = { Text("e.g., Neon cyber city at midnight in rain") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.cyan,
                    unfocusedBorderColor = tokens.border,
                    focusedContainerColor = tokens.panel,
                    unfocusedContainerColor = tokens.panel,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary,
                    focusedLabelColor = tokens.cyan,
                    unfocusedLabelColor = tokens.textMuted
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("image_prompt_input")
            )

            // Style preset chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                STYLE_PRESETS.forEach { preset ->
                    val active = preset == selectedStyle
                    Surface(
                        onClick = { selectedStyle = preset },
                        shape = RoundedCornerShape(50),
                        color = if (active) tokens.violet.copy(alpha = 0.28f) else tokens.panel,
                        border = BorderStroke(
                            1.dp,
                            if (active) tokens.cyan else tokens.border
                        )
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) tokens.cyan else tokens.textMuted,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Signature electric cyan/blue -> magenta gradient button matching mockup
            Button(
                onClick = { onGenerate(prompt, selectedStyle) },
                enabled = state !is ImageGenUiState.Loading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(tokens.cyan, tokens.blue, tokens.magenta)
                        )
                    )
                    .testTag("generate_image_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state is ImageGenUiState.Loading) "Generating..." else "Generate Image",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }

            // Output preview card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(tokens.panel)
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(tokens.cyan.copy(alpha = 0.55f), tokens.violet.copy(alpha = 0.45f))),
                        RoundedCornerShape(20.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                when (state) {
                    is ImageGenUiState.Idle -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Image,
                                contentDescription = null,
                                tint = tokens.blue.copy(alpha = 0.7f),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Your generated artwork will appear here",
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    is ImageGenUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            tokens.panel,
                                            tokens.panelElevated,
                                            tokens.blue.copy(alpha = 0.2f),
                                            tokens.panel
                                        ),
                                        start = Offset(shimmerOffset - 400f, 0f),
                                        end = Offset(shimmerOffset, 600f)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = tokens.cyan)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Creating artwork (30–60s)...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    }

                    is ImageGenUiState.Success -> {
                        Image(
                            bitmap = state.bitmap.asImageBitmap(),
                            contentDescription = "Generated image: ${state.prompt}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = {
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        ImageSaver.saveToGallery(context, state.bitmap)
                                    }
                                    result
                                        .onSuccess { onShowToast(it) }
                                        .onFailure { onShowToast(it.localizedMessage ?: "Download failed") }
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clip(CircleShape)
                                .background(tokens.bgDeep.copy(alpha = 0.75f))
                                .border(1.dp, tokens.cyan.copy(alpha = 0.6f), CircleShape)
                                .testTag("image_overlay_download_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = "Save image",
                                tint = Color.White
                            )
                        }
                    }

                    is ImageGenUiState.Error -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = tokens.danger,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Bottom Share & Download action row matching mockup
            if (state is ImageGenUiState.Success) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    ImageSaver.shareBitmap(context, state.bitmap, state.prompt)
                                }
                                result.onFailure { onShowToast(it.localizedMessage ?: "Share failed") }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("image_share_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = tokens.textPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share", color = tokens.textPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    ImageSaver.saveToGallery(context, state.bitmap)
                                }
                                result
                                    .onSuccess { onShowToast(it) }
                                    .onFailure { onShowToast(it.localizedMessage ?: "Download failed") }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, tokens.cyan.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("image_download_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = tokens.cyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download", color = tokens.cyan)
                    }
                }
            }

            // Recent saved prompts
            if (promptHistory is UiState.Success && promptHistory.data.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Recent Prompts",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                promptHistory.data.take(6).forEach { record ->
                    Surface(
                        onClick = {
                            prompt = record.prompt
                            selectedStyle = record.stylePreset
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.panel,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = record.prompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = record.stylePreset,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.cyan
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
