package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.HistoryToggleOff
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuroraBackground
import com.example.ui.theme.AuroraHighlight
import com.example.ui.theme.AuroraPrimary
import com.example.ui.theme.AuroraSecondary
import com.example.ui.theme.AuroraTextPrimary
import com.example.ui.theme.AuroraTextSecondary
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.NunitoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onNavigateToMemoryRestorer: () -> Unit,
    onNavigateToAuraEnhancer: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // 1. Slow-shifting subtle aurora background animation
    val infiniteTransition = rememberInfiniteTransition(label = "BackgroundTransition")
    val bgAnimOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "BgAnimOffset"
    )

    // Breathing pulse for card borders
    val borderPulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "BorderPulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AuroraBackground)
            .drawBehind {
                // Low opacity dynamic shifting radial/linear gradient background
                val width = size.width
                val height = size.height
                val centerOffset = Offset(
                    x = width / 2f + (bgAnimOffset % 200f) - 100f,
                    y = height / 3f + (bgAnimOffset % 150f) - 75f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AuroraSecondary.copy(alpha = 0.08f),
                            AuroraPrimary.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = centerOffset,
                        radius = width * 0.9f
                    ),
                    center = centerOffset,
                    radius = width * 0.9f
                )
            }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(36.dp))

        // LuxeRestore AI Header with soft glow
        Text(
            text = "LuxeRestore AI",
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
            color = Color.White,
            textAlign = TextAlign.Center,
            letterSpacing = 1.sp
        )

        Text(
            text = "Revive Every Pixel, Relive Every Memory",
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = AuroraTextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 40.dp)
        )

        // CARD 1: Memory Restorer
        HeroCard(
            title = "Memory Restorer",
            tagline = "Fix old damaged, torn or scratched photos",
            description = "Uses AI Image Restoration to heal structural scratches, balance torn pieces and recover rich details instantly.",
            icon = {
                Icon(
                    imageVector = Icons.Default.HistoryToggleOff,
                    contentDescription = "Restore icon",
                    tint = AuroraPrimary,
                    modifier = Modifier.size(36.dp)
                )
            },
            glowColor = AuroraPrimary,
            pulseAlpha = borderPulse,
            onTap = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch {
                    delay(300) // let scale animation play
                    onNavigateToMemoryRestorer()
                }
            }
        )

        Spacer(modifier = Modifier.height(28.dp))

        // CARD 2: Aura Enhancer
        HeroCard(
            title = "Aura Enhancer",
            tagline = "Super-resolve blurry or low-res memories",
            description = "Upscales low resolution snaps to razor sharp HD quality with smart detail injection & custom Waifu2x backup engine.",
            icon = {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "HD Sparkle icon",
                    tint = AuroraSecondary,
                    modifier = Modifier.size(36.dp)
                )
            },
            glowColor = AuroraSecondary,
            pulseAlpha = borderPulse,
            onTap = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch {
                    delay(300) // let scale animation play
                    onNavigateToAuraEnhancer()
                }
            }
        )

        Spacer(modifier = Modifier.height(48.dp))
    }
}

@Composable
fun HeroCard(
    title: String,
    tagline: String,
    description: String,
    icon: @Composable () -> Unit,
    glowColor: Color,
    pulseAlpha: Float,
    onTap: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "HeroCardScale"
    )

    // Ripple expanding wave coordinates and progress
    var rippleOffset by remember { mutableStateOf(Offset.Zero) }
    val rippleAnim = remember { Animatable(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .scale(scale)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        isPressed = true
                        rippleOffset = offset
                        rippleAnim.snapTo(0f)
                        tryAwaitRelease()
                        isPressed = false
                        rippleAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(400, easing = LinearOutSlowInEasing)
                        )
                    },
                    onTap = {
                        onTap()
                    }
                )
            }
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0F1A1F).copy(alpha = 0.85f)) // glassmorphism semi-transparent card surface
            .border(
                width = (1.5.dp + (0.5.dp * pulseAlpha)),
                color = glowColor.copy(alpha = 0.3f + (0.5f * pulseAlpha)),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        // Draw expanding aurora ripple wave centered at touch point
        if (rippleAnim.value > 0f && rippleAnim.value < 1f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                clipRect {
                    drawCircle(
                        color = AuroraPrimary.copy(alpha = 0.15f * (1f - rippleAnim.value)),
                        radius = size.width * 0.8f * rippleAnim.value,
                        center = rippleOffset
                    )
                }
            }
        }

        // Card Content
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Icon container with background glow
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(glowColor.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                    .border(1.dp, glowColor.copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }

            Spacer(modifier = Modifier.width(18.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color.White
                )

                Text(
                    text = tagline,
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = AuroraHighlight,
                    modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                )

                Text(
                    text = description,
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    color = AuroraTextSecondary,
                    lineHeight = 18.sp
                )
            }
        }
    }
}
