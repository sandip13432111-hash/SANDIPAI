package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.STORE_NAME
import com.example.data.STORE_TAGLINE
import com.example.ui.components.ZenoLogoMark
import com.example.ui.theme.ZenoTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin

private val SPLASH_STATUS_STEPS = listOf(
    "Welcome to ZENO STORE",
    "Loading verified apps & games",
    "Preparing community chat",
    "Checking SHA-256 security",
    "Opening Sign-In..."
)

private data class SplashHighlightChip(
    val label: String,
    val icon: ImageVector
)

private val SPLASH_HIGHLIGHTS = listOf(
    SplashHighlightChip("Apps", Icons.Filled.Apps),
    SplashHighlightChip("Games", Icons.Filled.SportsEsports),
    SplashHighlightChip("Chat", Icons.Filled.ChatBubble),
    SplashHighlightChip("Safe", Icons.Filled.Shield)
)

private data class SparkleSeed(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val driftSpeed: Float,
    val phase: Float,
    val isStar: Boolean
)

private val SPARKLE_SEEDS = listOf(
    SparkleSeed(0.11f, 0.14f, 8f, 1.0f, 0.0f, true),
    SparkleSeed(0.86f, 0.16f, 6f, 1.3f, 1.1f, true),
    SparkleSeed(0.20f, 0.30f, 4.5f, 0.9f, 2.2f, false),
    SparkleSeed(0.90f, 0.36f, 7f, 1.1f, 0.7f, true),
    SparkleSeed(0.09f, 0.56f, 6.5f, 0.8f, 1.8f, true),
    SparkleSeed(0.88f, 0.62f, 5f, 1.2f, 2.8f, false),
    SparkleSeed(0.18f, 0.78f, 5.5f, 1.0f, 0.4f, false),
    SparkleSeed(0.79f, 0.80f, 7.5f, 0.9f, 1.6f, true),
    SparkleSeed(0.50f, 0.11f, 5f, 1.1f, 2.0f, false)
)

/**
 * Full-screen cinematic 5-second emerald aurora loading screen displayed before Sign-In.
 */
@Composable
fun ZenoSplashScreen(
    modifier: Modifier = Modifier,
    totalDurationMs: Int = 5000
) {
    val tokens = ZenoTheme.tokens
    var entered by remember { mutableStateOf(false) }
    var statusIndex by remember { mutableIntStateOf(0) }
    var showChips by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        entered = true
        delay(260)
        showChips = true
    }

    LaunchedEffect(totalDurationMs) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = totalDurationMs.coerceAtLeast(1000),
                easing = LinearEasing
            )
        )
    }

    LaunchedEffect(totalDurationMs) {
        val stepDelay = (totalDurationMs / SPLASH_STATUS_STEPS.size).toLong().coerceAtLeast(400L)
        for (idx in 1 until SPLASH_STATUS_STEPS.size) {
            delay(stepDelay)
            statusIndex = idx
        }
    }

    val logoScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.55f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "splash_logo_scale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "splash_content_alpha"
    )
    val titleOffsetDp by animateFloatAsState(
        targetValue = if (entered) 0f else 22f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "splash_title_offset"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "splash_infinite")
    val ringSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_ring_spin"
    )
    val floatWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_float_wave"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_pulse"
    )
    val shimmerX by infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_shimmer"
    )

    val percent = (progress.value * 100f).toInt().coerceIn(0, 100)
    val remainingSec = ceil(((1f - progress.value) * (totalDurationMs / 1000f)).toDouble())
        .toInt()
        .coerceIn(0, (totalDurationMs / 1000).coerceAtLeast(1))
    val bobOffset = (sin(floatWave.toDouble()) * 6.0).dp
    val bgZoom = 1f + (progress.value * 0.11f)

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_splash_aurora_bg_1798716537941)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.splashDeep)
            .testTag("zeno_splash_screen")
    ) {
        // Full-bleed bespoke emerald aurora background with slow Ken Burns cinematic zoom
        AsyncImage(
            model = R.drawable.img_splash_aurora_bg_1798716537941,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(bgZoom)
        )

        // Subtle atmospheric depth vignette + glowing center highlight
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to tokens.splashDeep.copy(alpha = 0.35f),
                    0.45f to Color.Transparent,
                    0.78f to tokens.splashDeep.copy(alpha = 0.55f),
                    1.0f to tokens.splashDeep.copy(alpha = 0.88f)
                )
            )

            val w = size.width
            val h = size.height

            // Animated twinkling stars & luminous bokeh motes
            SPARKLE_SEEDS.forEachIndexed { idx, seed ->
                val yDrift = sin((floatWave * seed.driftSpeed + seed.phase).toDouble()).toFloat() * 12.dp.toPx()
                val twinkle = 0.35f + 0.65f * ((sin((floatWave * 1.5f + seed.phase).toDouble()).toFloat() + 1f) / 2f)
                val cx = w * seed.xFraction
                val cy = h * seed.yFraction + yDrift
                val r = seed.radiusDp.dp.toPx() * (0.78f + 0.34f * twinkle)
                val tint = when (idx % 3) {
                    0 -> tokens.mintGlow
                    1 -> tokens.aquaGlow
                    else -> Color.White
                }.copy(alpha = 0.58f * twinkle)

                if (seed.isStar) {
                    val path = Path().apply {
                        moveTo(cx, cy - r)
                        quadraticTo(cx, cy, cx + r, cy)
                        quadraticTo(cx, cy, cx, cy + r)
                        quadraticTo(cx, cy, cx - r, cy)
                        quadraticTo(cx, cy, cx, cy - r)
                        close()
                    }
                    drawPath(path = path, color = tint)
                } else {
                    drawCircle(color = tint, radius = r * 0.55f, center = Offset(cx, cy))
                }
            }
        }

        // Top translucent welcome capsule
        Surface(
            shape = RoundedCornerShape(50),
            color = tokens.splashTeal.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, tokens.mintGlow.copy(alpha = 0.38f)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 22.dp)
                .alpha(contentAlpha)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = tokens.mintGlow,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Welcome to your app universe",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp
                    ),
                    color = Color.White.copy(alpha = 0.94f)
                )
            }
        }

        // Center hero lockup
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 26.dp)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Levitating jewel-framed logo stage
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(230.dp)
                    .offset(y = bobOffset)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseR = size.minDimension * 0.31f
                    val maxR = size.minDimension * 0.50f

                    // Soft radial emerald backlight aura
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.mintGlow.copy(alpha = 0.34f),
                                tokens.aquaGlow.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.48f
                        ),
                        radius = size.minDimension * 0.48f,
                        center = center
                    )

                    // Sonar ripple 1
                    val r1 = baseR + (maxR - baseR) * pulse
                    drawCircle(
                        color = tokens.mintGlow.copy(alpha = (1f - pulse) * 0.55f),
                        radius = r1,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    // Sonar ripple 2
                    val p2 = (pulse + 0.5f) % 1f
                    val r2 = baseR + (maxR - baseR) * p2
                    drawCircle(
                        color = tokens.aquaGlow.copy(alpha = (1f - p2) * 0.38f),
                        radius = r2,
                        center = center,
                        style = Stroke(width = 1.6.dp.toPx())
                    )

                    // Orbiting luminous dual jewel arcs
                    val arcR = size.minDimension * 0.355f
                    val arcSize = Size(arcR * 2f, arcR * 2f)
                    val arcTopLeft = Offset(center.x - arcR, center.y - arcR)
                    rotate(degrees = ringSpin, pivot = center) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    tokens.mintGlow,
                                    tokens.aquaGlow,
                                    Color.White,
                                    Color.Transparent
                                ),
                                center = center
                            ),
                            startAngle = 0f,
                            sweepAngle = 225f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    rotate(degrees = -ringSpin * 0.65f + 140f, pivot = center) {
                        drawArc(
                            color = Color.White.copy(alpha = 0.42f),
                            startAngle = 0f,
                            sweepAngle = 60f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Elevated glossy white emblem card with diagonal light sheen
                Surface(
                    shape = RoundedCornerShape(36.dp),
                    color = Color.White,
                    shadowElevation = 28.dp,
                    border = BorderStroke(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White,
                                tokens.mintGlow,
                                tokens.aquaGlow
                            )
                        )
                    ),
                    modifier = Modifier
                        .size(130.dp)
                        .scale(logoScale)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.padding(8.dp)) {
                            ZenoLogoMark(size = 114.dp)
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val bandW = size.width * 0.34f
                            val x = size.width * shimmerX
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.45f),
                                        Color.Transparent
                                    ),
                                    start = Offset(x - bandW, 0f),
                                    end = Offset(x + bandW, size.height)
                                ),
                                size = size
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Luminous hero title
            Text(
                text = STORE_NAME,
                style = TextStyle(
                    fontSize = 38.sp,
                    lineHeight = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.6.sp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White,
                            tokens.mintGlow,
                            tokens.aquaGlow
                        )
                    )
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.offset(y = titleOffsetDp.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = STORE_TAGLINE,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                ),
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
                modifier = Modifier.offset(y = titleOffsetDp.dp)
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Frosted dark-glass store pillar pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SPLASH_HIGHLIGHTS.forEachIndexed { idx, item ->
                    val chipScale by animateFloatAsState(
                        targetValue = if (showChips) 1f else 0.65f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "splash_chip_scale_$idx"
                    )
                    val chipAlpha by animateFloatAsState(
                        targetValue = if (showChips) 1f else 0f,
                        animationSpec = tween(
                            durationMillis = 400,
                            delayMillis = idx * 90,
                            easing = FastOutSlowInEasing
                        ),
                        label = "splash_chip_alpha_$idx"
                    )
                    val accent = when (idx) {
                        0 -> tokens.mintGlow
                        1 -> tokens.aquaGlow
                        2 -> Color.White
                        else -> tokens.greenBright
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tokens.splashTeal.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
                        modifier = Modifier
                            .scale(chipScale)
                            .alpha(chipAlpha)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(34.dp))

            // Frosted dark-glass 5-second progress & countdown card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = tokens.splashTeal.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, tokens.mintGlow.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth(0.88f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AnimatedContent(
                            targetState = statusIndex,
                            transitionSpec = {
                                (fadeIn(tween(280)) + slideInVertically { it / 2 }) togetherWith
                                    (fadeOut(tween(180)) + slideOutVertically { -it / 2 })
                            },
                            label = "splash_status_transition",
                            modifier = Modifier.weight(1f)
                        ) { idx ->
                            Text(
                                text = SPLASH_STATUS_STEPS[idx],
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White.copy(alpha = 0.94f),
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = tokens.mintGlow.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, tokens.mintGlow.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = if (remainingSec > 0) "${remainingSec}s" else "Go",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = tokens.mintGlow,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Glowing progress track with traveling light bead
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val fillW = (size.width * progress.value).coerceIn(0f, size.width)
                            if (fillW > 0f) {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            tokens.greenBright,
                                            tokens.mintGlow,
                                            tokens.aquaGlow
                                        )
                                    ),
                                    topLeft = Offset.Zero,
                                    size = Size(fillW, size.height),
                                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.90f),
                                    radius = size.height * 0.62f,
                                    center = Offset(fillW.coerceIn(size.height / 2f, size.width - size.height / 2f), size.height / 2f)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Preparing Sign-In",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = tokens.mintGlow
                        )
                    }
                }
            }
        }

        // Bottom verified trust badge
        Surface(
            shape = RoundedCornerShape(50),
            color = tokens.splashTeal.copy(alpha = 0.62f),
            border = BorderStroke(1.dp, tokens.mintGlow.copy(alpha = 0.28f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 26.dp)
                .alpha(contentAlpha)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = tokens.mintGlow,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "SHA-256 Verified · Safe Downloads",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White.copy(alpha = 0.90f)
                )
            }
        }
    }
}
