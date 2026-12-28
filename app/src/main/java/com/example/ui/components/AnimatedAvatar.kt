package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AssistantEmotion
import com.example.data.local.AvatarStyle
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.CosmicViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalBhavishyaColors
import com.example.ui.theme.RoseAlert
import com.example.voice.VoiceState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Unified AI presence supporting BOTH:
 * 1) Bhavishya AI Animated Anime Avatar (breathing, eye-blink shimmer, lip-sync pulse, emotional aura)
 * 2) Nova Flow 3D Glowing Orb (smooth purple/blue volumetric sphere, floating levitation, orbital rings)
 */
@Composable
fun BhavishyaPresence(
    style: AvatarStyle,
    voiceState: VoiceState,
    emotion: AssistantEmotion,
    amplitude: Float,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    if (style == AvatarStyle.ORB) {
        NovaFlowGlowingOrb(
            voiceState = voiceState,
            emotion = emotion,
            amplitude = amplitude,
            size = size,
            modifier = modifier,
        )
    } else {
        AnimatedAnimeAvatar(
            voiceState = voiceState,
            emotion = emotion,
            amplitude = amplitude,
            size = size,
            modifier = modifier,
        )
    }
}

@Composable
fun NovaFlowGlowingOrb(
    voiceState: VoiceState,
    emotion: AssistantEmotion,
    amplitude: Float,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "orb")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(
                durationMillis = when (voiceState) {
                    VoiceState.THINKING -> 1600
                    VoiceState.LISTENING -> 2800
                    VoiceState.SPEAKING -> 2200
                    VoiceState.IDLE -> 6000
                },
                easing = LinearEasing,
            ),
            RepeatMode.Restart,
        ),
        label = "orbitAngle",
    )
    val floatOffset by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            tween(2600, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
        ),
        label = "floatY",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            tween(if (voiceState == VoiceState.IDLE) 2400 else 650, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    val reactiveScale = pulse + (amplitude * 0.14f)
    val accent = when (emotion) {
        AssistantEmotion.ALERT -> RoseAlert
        AssistantEmotion.LISTENING -> AuroraTeal
        AssistantEmotion.THINKING -> CosmicViolet
        AssistantEmotion.SPEAKING -> ElectricCyan
        else -> ElectricCyan
    }

    Box(
        modifier = modifier
            .size(size)
            .offset { IntOffset(0, (floatOffset * 0.8f).roundToInt()) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .scale(reactiveScale)
        ) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val coreR = w * 0.34f

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CosmicViolet.copy(alpha = if (voiceState == VoiceState.IDLE) 0.32f else 0.55f),
                        accent.copy(alpha = 0.18f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.5f,
                ),
                radius = w * 0.5f,
                center = Offset(cx, cy),
            )

            // Rotating orbital ring 1
            rotate(degrees = orbitAngle, pivot = Offset(cx, cy)) {
                drawOval(
                    brush = Brush.sweepGradient(
                        listOf(Color.Transparent, ElectricCyan.copy(alpha = 0.9f), CosmicViolet, Color.Transparent)
                    ),
                    topLeft = Offset(cx - w * 0.44f, cy - h * 0.18f),
                    size = Size(w * 0.88f, h * 0.36f),
                    style = Stroke(width = w * 0.018f, cap = StrokeCap.Round),
                )
            }

            // Counter-rotating orbital ring 2
            rotate(degrees = -orbitAngle * 0.72f + 58f, pivot = Offset(cx, cy)) {
                drawOval(
                    brush = Brush.sweepGradient(
                        listOf(Color.Transparent, AuroraTeal.copy(alpha = 0.75f), CosmicViolet.copy(alpha = 0.85f), Color.Transparent)
                    ),
                    topLeft = Offset(cx - w * 0.40f, cy - h * 0.15f),
                    size = Size(w * 0.80f, h * 0.30f),
                    style = Stroke(width = w * 0.012f, cap = StrokeCap.Round),
                )
            }

            // Volumetric 3D sphere base
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE0F2FE),
                        accent,
                        CosmicViolet,
                        Color(0xFF1E1B4B),
                    ),
                    center = Offset(cx - coreR * 0.32f, cy - coreR * 0.34f),
                    radius = coreR * 1.45f,
                ),
                radius = coreR,
                center = Offset(cx, cy),
            )

            // Inner glowing core wave during listening/speaking
            if (voiceState != VoiceState.IDLE) {
                val innerWaveR = coreR * (0.45f + amplitude * 0.35f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.85f), accent.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = innerWaveR,
                    ),
                    radius = innerWaveR,
                    center = Offset(cx, cy),
                )
            }

            // Crisp Fresnel specular highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = coreR * 0.22f,
                center = Offset(cx - coreR * 0.34f, cy - coreR * 0.36f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.18f),
                radius = coreR * 0.99f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.8f),
            )
        }
    }
}

@Composable
fun AnimatedAnimeAvatar(
    voiceState: VoiceState,
    emotion: AssistantEmotion,
    amplitude: Float,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "avatar")
    val ringRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(if (voiceState == VoiceState.THINKING) 1800 else 5500, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "ringRot",
    )
    val breathe by transition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            tween(2400, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
        ),
        label = "breathe",
    )
    val speakWave by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Restart),
        label = "speakWave",
    )

    // Periodic natural blink shimmer state
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3600L)
            isBlinking = true
            delay(130L)
            isBlinking = false
        }
    }

    val auraColor = when (emotion) {
        AssistantEmotion.ALERT -> RoseAlert
        AssistantEmotion.LISTENING -> AuroraTeal
        AssistantEmotion.THINKING -> CosmicViolet
        AssistantEmotion.SPEAKING -> ElectricCyan
        AssistantEmotion.HAPPY -> Color(0xFF60A5FA)
        AssistantEmotion.NEUTRAL -> CosmicViolet
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_avatar_bhavishya)
    } else {
        null
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        // Luminous emotional rotating halo ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val r = w * 0.49f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(auraColor.copy(alpha = 0.42f + amplitude * 0.25f), Color.Transparent),
                    radius = r,
                )
            )
            rotate(ringRotation) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(auraColor, ElectricCyan, Color.Transparent, CosmicViolet, auraColor)
                    ),
                    radius = r * 0.94f,
                    style = Stroke(width = w * 0.022f, cap = StrokeCap.Round),
                )
            }
        }

        // Portrait circle
        Box(
            modifier = Modifier
                .size(size * 0.84f)
                .scale(breathe + amplitude * 0.03f)
                .clip(CircleShape)
                .border(1.5.dp, auraColor.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = R.drawable.img_avatar_bhavishya,
                contentDescription = stringResource(R.string.desc_avatar),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            // Subtle blinking shimmer line across eyes band
            if (isBlinking) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        color = Color(0x550B1020),
                        topLeft = Offset(size.toPx() * 0.12f, size.toPx() * 0.34f),
                        size = Size(size.toPx() * 0.60f, size.toPx() * 0.06f),
                    )
                }
            }

            // Reactive lip-sync holographic wave bar at lower chin when speaking/listening
            if (voiceState == VoiceState.SPEAKING || voiceState == VoiceState.LISTENING) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = size * 0.07f)
                        .size(width = size * 0.38f, height = size * 0.08f)
                ) {
                    val barCount = 7
                    val step = this.size.width / barCount
                    for (i in 0 until barCount) {
                        val mod = kotlin.math.abs(sin((speakWave + i * 0.75f).toDouble())).toFloat()
                        val h = (this.size.height * (0.28f + mod * (0.4f + amplitude * 0.55f))).coerceIn(4f, this.size.height)
                        drawRoundRect(
                            color = if (voiceState == VoiceState.SPEAKING) ElectricCyan else AuroraTeal,
                            topLeft = Offset(i * step + step * 0.2f, (this.size.height - h) / 2f),
                            size = Size(step * 0.55f, h),
                            cornerRadius = CornerRadius(8f, 8f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * In-app movable floating assistant bubble that works everywhere inside the app
 * with zero overlay permission required. Supports expand/minimize & avatar/orb mode!
 */
@Composable
fun FloatingAssistantBubble(
    style: AvatarStyle,
    voiceState: VoiceState,
    emotion: AssistantEmotion,
    amplitude: Float,
    onOpenVoice: () -> Unit,
    onOpenChat: () -> Unit,
    onToggleStyle: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var offsetX by remember { mutableFloatStateOf(24f) }
    var offsetY by remember { mutableFloatStateOf(160f) }
    var expanded by remember { mutableStateOf(false) }
    val ext = LocalBhavishyaColors.current

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .clickable { expanded = !expanded },
                contentAlignment = Alignment.Center,
            ) {
                BhavishyaPresence(
                    style = style,
                    voiceState = voiceState,
                    emotion = emotion,
                    amplitude = amplitude,
                    size = 62.dp,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ext.glassFill,
                    tonalElevation = 6.dp,
                    modifier = Modifier.border(1.dp, ext.cyanGlow.copy(alpha = 0.45f), RoundedCornerShape(50)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { expanded = false; onOpenVoice() }) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Voice", tint = ext.cyanGlow)
                        }
                        IconButton(onClick = { expanded = false; onOpenChat() }) {
                            Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Chat", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = onToggleStyle) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Switch Avatar or Orb", tint = ext.violetGlow)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Minimize", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
