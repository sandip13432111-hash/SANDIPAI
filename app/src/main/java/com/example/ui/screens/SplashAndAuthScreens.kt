package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.core.attemptAutoSignIn
import com.example.core.onGoogleSignInClicked
import com.example.ui.theme.SandipTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private data class SparkleParticle(
    val xFraction: Float,
    val startY: Float,
    val speed: Float,
    val radius: Float,
    val swayAmplitude: Float,
    val phase: Float,
    val colorIndex: Int
)

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val tokens = SandipTheme.tokens
    var started by remember { mutableStateOf(false) }
    var targetProgress by remember { mutableFloatStateOf(0.06f) }

    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 3300, easing = FastOutSlowInEasing),
        label = "splash_progress"
    )
    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "splash_logo_scale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0.45f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "splash_content_alpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "splash_infinite")
    val spinDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_spin"
    )
    val auroraPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val shimmerOffset by infiniteTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_sweep"
    )
    val particleClock by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_clock"
    )

    val particles = remember {
        List(26) { i ->
            val seed = (i * 73 + 19) % 100
            SparkleParticle(
                xFraction = ((i * 37 + 11) % 94 + 3) / 100f,
                startY = ((i * 53 + 7) % 100) / 100f,
                speed = 0.45f + (seed % 55) / 100f,
                radius = 2.5f + (i % 5) * 1.4f,
                swayAmplitude = 10f + (i % 4) * 7f,
                phase = i * 0.85f,
                colorIndex = i % 6
            )
        }
    }

    val statusText = when {
        progress < 0.28f -> "Awakening colors..."
        progress < 0.56f -> "Warming up Google AI..."
        progress < 0.84f -> "Tuning Voices & Creative Studio..."
        else -> "Ready to shine!"
    }
    val percent = (progress * 100).toInt().coerceIn(0, 100)

    val previewHeroPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_splash_hero_1798468466944)
    } else null
    val previewLogoPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_sandip_logo_1798468464220)
    } else null

    val splashDarkBg = Color(0xFF09051C)
    val palette = listOf(
        tokens.cyan,
        tokens.magenta,
        tokens.violet,
        tokens.gold,
        tokens.emerald,
        tokens.amber
    )

    LaunchedEffect(Unit) {
        started = true
        targetProgress = 1f
        delay(3800L)
        onFinished()
    }

    val swallowInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(splashDarkBg)
            .clickable(
                interactionSource = swallowInteraction,
                indication = null,
                onClick = {}
            )
    ) {
        // Softly blended hero art with gentle breathing zoom
        AsyncImage(
            model = R.drawable.img_splash_hero_1798468466944,
            contentDescription = "SANDIP AI Hero",
            placeholder = previewHeroPainter,
            error = previewHeroPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(1.02f + (pulse - 0.88f) * 0.22f)
                .alpha(0.32f)
        )

        // Multi-layered animated aurora mesh + floating luminous sparkles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            // 5 drifting radial aurora clouds
            val orbs = listOf(
                Triple(
                    Offset(
                        w * (0.2f + 0.14f * cos(auroraPhase)),
                        h * (0.18f + 0.08f * sin(auroraPhase))
                    ),
                    w * 0.72f,
                    tokens.magenta.copy(alpha = 0.42f)
                ),
                Triple(
                    Offset(
                        w * (0.82f + 0.12f * sin(auroraPhase + 1.2f)),
                        h * (0.26f + 0.1f * cos(auroraPhase * 0.8f))
                    ),
                    w * 0.68f,
                    tokens.cyan.copy(alpha = 0.36f)
                ),
                Triple(
                    Offset(
                        w * (0.5f + 0.18f * cos(auroraPhase + 2.4f)),
                        h * (0.48f + 0.08f * sin(auroraPhase + 1.1f))
                    ),
                    w * 0.78f,
                    tokens.violet.copy(alpha = 0.42f)
                ),
                Triple(
                    Offset(
                        w * (0.18f + 0.12f * sin(auroraPhase + 3.8f)),
                        h * (0.76f + 0.08f * cos(auroraPhase))
                    ),
                    w * 0.62f,
                    tokens.amber.copy(alpha = 0.3f)
                ),
                Triple(
                    Offset(
                        w * (0.84f + 0.1f * cos(auroraPhase + 4.9f)),
                        h * (0.8f + 0.07f * sin(auroraPhase + 2f))
                    ),
                    w * 0.58f,
                    tokens.emerald.copy(alpha = 0.28f)
                )
            )
            orbs.forEach { (center, radius, color) ->
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color, Color.Transparent),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }

            // Rising twinkling sparkle bokeh particles
            particles.forEach { p ->
                val rawY = (p.startY - particleClock * p.speed + 10f) % 1f
                val y = rawY * h
                val sway = sin(auroraPhase * 1.5f + p.phase) * p.swayAmplitude
                val x = p.xFraction * w + sway
                val twinkle = (0.35f + 0.65f * ((sin(auroraPhase * 3f + p.phase) + 1f) * 0.5f))
                val c = palette[p.colorIndex]

                drawCircle(
                    color = c.copy(alpha = twinkle * 0.32f),
                    radius = p.radius * 3.2f,
                    center = Offset(x, y)
                )
                drawCircle(
                    color = Color.White.copy(alpha = twinkle * 0.85f),
                    radius = p.radius * 0.9f,
                    center = Offset(x, y)
                )
            }
        }

        // Subtle vignette to keep foreground text crystal clear
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to splashDarkBg.copy(alpha = 0.32f),
                        0.38f to Color.Transparent,
                        0.72f to splashDarkBg.copy(alpha = 0.58f),
                        1.0f to splashDarkBg.copy(alpha = 0.92f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 28.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top row: sparkle studio pill + Skip button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .alpha(contentAlpha),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.1f),
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(tokens.cyan.copy(alpha = 0.7f), tokens.magenta.copy(alpha = 0.7f), tokens.gold.copy(alpha = 0.7f))
                        )
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = tokens.gold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "CREATIVE AI STUDIO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            ),
                            color = Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clickable(onClick = onFinished)
                        .testTag("splash_skip_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Centerpiece glowing spinning emblem
            Box(
                modifier = Modifier
                    .size(216.dp)
                    .scale(logoScale),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.minDimension <= 1f) return@Canvas
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseR = size.minDimension / 2f

                    // Outer pulsing multi-color aura bloom
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.magenta.copy(alpha = 0.55f),
                                tokens.violet.copy(alpha = 0.35f),
                                tokens.cyan.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = baseR * pulse
                        ),
                        radius = baseR * pulse,
                        center = center
                    )

                    // Outer spinning full-rainbow halo ring
                    rotate(degrees = spinDeg, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    tokens.cyan,
                                    tokens.blue,
                                    tokens.violet,
                                    tokens.magenta,
                                    tokens.rose,
                                    tokens.amber,
                                    tokens.gold,
                                    tokens.emerald,
                                    tokens.cyan
                                ),
                                center = center
                            ),
                            radius = baseR * 0.78f,
                            center = center,
                            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Counter-rotating luminous arc segments
                    rotate(degrees = -spinDeg * 1.45f, pivot = center) {
                        val arcDiameter = baseR * 1.32f
                        val topLeft = Offset(center.x - arcDiameter / 2f, center.y - arcDiameter / 2f)
                        val arcSize = Size(arcDiameter, arcDiameter)
                        val stroke = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)

                        drawArc(tokens.gold, 10f, 55f, false, topLeft, arcSize, style = stroke)
                        drawArc(tokens.cyan, 100f, 55f, false, topLeft, arcSize, style = stroke)
                        drawArc(tokens.magenta, 190f, 55f, false, topLeft, arcSize, style = stroke)
                        drawArc(tokens.emerald, 280f, 55f, false, topLeft, arcSize, style = stroke)
                    }

                    // Orbiting luminous stars
                    repeat(4) { idx ->
                        val angleRad = (spinDeg * 1.2f + idx * 90f) * PI / 180.0
                        val orbitR = baseR * 0.9f
                        val dotPos = Offset(
                            center.x + (orbitR * cos(angleRad)).toFloat(),
                            center.y + (orbitR * sin(angleRad)).toFloat()
                        )
                        val dotColor = palette[idx]
                        drawCircle(dotColor.copy(alpha = 0.45f), radius = 10.dp.toPx(), center = dotPos)
                        drawCircle(Color.White, radius = 3.5.dp.toPx(), center = dotPos)
                    }
                }

                // Glossy brand squircle logo
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .shadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(32.dp),
                            ambientColor = tokens.magenta,
                            spotColor = tokens.cyan
                        )
                        .clip(RoundedCornerShape(32.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(tokens.cyan, tokens.violet, tokens.magenta, tokens.gold)
                            )
                        )
                        .padding(3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = R.drawable.ic_sandip_logo_1798468464220,
                        contentDescription = "SANDIP AI Logo",
                        placeholder = previewLogoPainter,
                        error = previewLogoPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(29.dp))
                    )
                }
            }

            // Bottom brand wordmark, badge & shimmering rainbow loader
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .alpha(contentAlpha)
                    .padding(bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = null,
                    tint = tokens.gold,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "SANDIP ",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 42.sp,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        ),
                        color = Color.White
                    )
                    Text(
                        text = "AI",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 42.sp,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.ExtraBold,
                            brush = Brush.horizontalGradient(
                                colors = listOf(tokens.cyan, tokens.violet, tokens.magenta, tokens.gold)
                            )
                        )
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Rangin • Tez • Smart AI Studio",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        brush = Brush.horizontalGradient(
                            listOf(tokens.cyan, Color.White, tokens.gold)
                        )
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF140D34).copy(alpha = 0.86f),
                    border = BorderStroke(
                        width = 1.2.dp,
                        brush = Brush.horizontalGradient(
                            listOf(tokens.cyan, tokens.magenta, tokens.gold, tokens.emerald)
                        )
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(tokens.emerald)
                        )
                        Text(
                            text = "Powered by ",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                        Text(
                            text = "Google AI",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                brush = Brush.horizontalGradient(listOf(tokens.cyan, tokens.gold))
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Glowing Rainbow Shimmer Progress Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .height(12.dp)
                        .shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(50),
                            ambientColor = tokens.magenta.copy(alpha = 0.7f),
                            spotColor = tokens.cyan.copy(alpha = 0.7f)
                        )
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(tokens.cyan.copy(alpha = 0.6f), tokens.magenta.copy(alpha = 0.6f), tokens.gold.copy(alpha = 0.6f))
                            ),
                            shape = RoundedCornerShape(50)
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        tokens.cyan,
                                        tokens.blue,
                                        tokens.violet,
                                        tokens.magenta,
                                        tokens.amber,
                                        tokens.gold
                                    )
                                )
                            )
                    ) {
                        // Moving glossy shimmer highlight
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (size.width <= 1f || size.height <= 1f) return@Canvas
                            val sheenWidth = size.width * 0.42f
                            val sheenX = size.width * shimmerOffset
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.68f),
                                        Color.Transparent
                                    ),
                                    startX = sheenX - sheenWidth,
                                    endX = sheenX + sheenWidth
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(0.84f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedContent(
                        targetState = statusText,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                        label = "splash_status"
                    ) { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            brush = Brush.horizontalGradient(listOf(tokens.cyan, tokens.gold))
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val tokens = SandipTheme.tokens
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_splash_hero_1798468466944)
    } else null

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bgDeep)
    ) {
        AsyncImage(
            model = R.drawable.img_splash_hero_1798468466944,
            contentDescription = "SANDIP AI Welcome Illustration",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to tokens.bgDeep.copy(alpha = 0.2f),
                        0.45f to tokens.bgDeep.copy(alpha = 0.35f),
                        0.72f to tokens.bgDeep.copy(alpha = 0.9f),
                        1.0f to tokens.bgDeep
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.WorkspacePremium,
                contentDescription = null,
                tint = tokens.gold,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "SANDIP ",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color.White
                )
                Text(
                    text = "AI",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.ExtraBold,
                        brush = Brush.horizontalGradient(
                            listOf(tokens.cyan, tokens.violet, tokens.magenta, tokens.gold)
                        )
                    )
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Sign in to sync your chats, voice notes, PDFs, and AI image prompts securely across devices.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textMuted,
                textAlign = TextAlign.Center
            )

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.danger.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, tokens.danger.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                    disabledContainerColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(listOf(tokens.magenta, tokens.violet, tokens.cyan))
                    )
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Signing in...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Sign in with Google",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
