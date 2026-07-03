package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuroraBackground
import com.example.ui.theme.AuroraHighlight
import com.example.ui.theme.AuroraPrimary
import com.example.ui.theme.AuroraSecondary
import com.example.ui.theme.AuroraTextSecondary
import com.example.ui.theme.Exo2FontFamily
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.random.Random

class Sparkle(
    var x: Float,
    var y: Float,
    var vy: Float,
    var size: Float,
    var alpha: Float,
    val color: Color,
    val phase: Float
)

@Composable
fun SplashScreen(onTimeout: () -> Unit) {
    val context = LocalContext.current
    
    // Text to Speech
    var tts: TextToSpeech? by remember { mutableStateOf(null) }
    LaunchedEffect(Unit) {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.let {
                    it.language = Locale.US
                    it.speak(
                        "Luxe Restore AI — Revive Every Pixel, Relive Every Memory",
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "LuxeRestoreTTS"
                    )
                }
            }
        }
        
        // Timeout to Home screen after 4 seconds
        delay(4000)
        onTimeout()
    }
    
    DisposableEffect(Unit) {
        onDispose {
            tts?.stop()
            tts?.shutdown()
        }
    }

    // Infinite transitions for Aurora Waves
    val infiniteTransition = rememberInfiniteTransition(label = "AuroraTransition")
    
    val auroraOffset1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2000f,
        animationSpec = infiniteRepeatable(
            animation = tween(15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "AuroraOffset1"
    )

    val auroraOffset2 by infiniteTransition.animateFloat(
        initialValue = 2000f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "AuroraOffset2"
    )

    val auroraPulse by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AuroraPulse"
    )

    // Sparkles float upwards
    val sparkles = remember {
        mutableStateListOf<Sparkle>().apply {
            repeat(30) {
                add(
                    Sparkle(
                        x = Random.nextFloat() * 1200f,
                        y = Random.nextFloat() * 2000f,
                        vy = -Random.nextFloat() * 3f - 1.5f,
                        size = Random.nextFloat() * 10f + 4f,
                        alpha = Random.nextFloat(),
                        color = if (Random.nextBoolean()) AuroraPrimary else AuroraHighlight,
                        phase = Random.nextFloat() * 2f * Math.PI.toFloat()
                    )
                )
            }
        }
    }

    // Tick sparkles frame animation
    var animationTick by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withInfiniteAnimationFrameMillis { time ->
                animationTick = time
                for (s in sparkles) {
                    s.y += s.vy
                    s.alpha = (s.alpha + 0.01f) % 1.0f
                    if (s.y < 0) {
                        s.y = 2200f
                        s.x = Random.nextFloat() * 1200f
                    }
                }
            }
        }
    }

    // Letter by letter reveal animation for LuxeRestore AI
    val appName = "LuxeRestore AI"
    var visibleLettersCount by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        delay(300)
        for (i in 1..appName.length) {
            visibleLettersCount = i
            delay(120)
        }
    }

    // Cyberpunk single glitch flicker at 2.0s - 2.3s
    var isFlickering by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(2000)
        isFlickering = true
        delay(60)
        isFlickering = false
        delay(120)
        isFlickering = true
        delay(40)
        isFlickering = false
    }

    // Tagline fade in
    val taglineAlpha by animateFloatAsState(
        targetValue = if (visibleLettersCount == appName.length) 1f else 0f,
        animationSpec = tween(1200, easing = EaseInOutQuad),
        label = "TaglineAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        // Northern Lights Aurora Wave Flow (Using Canvas drawRect & linearGradient)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Wave 1: Teal Aurora Flow
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        AuroraPrimary.copy(alpha = 0.15f * auroraPulse),
                        AuroraSecondary.copy(alpha = 0.08f * auroraPulse),
                        Color.Transparent
                    ),
                    start = Offset(auroraOffset1 % width, 0f),
                    end = Offset((auroraOffset1 + width) % width, height),
                    tileMode = TileMode.Repeated
                ),
                size = size
            )

            // Wave 2: Violet & Emerald Aurora flow in reverse
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        AuroraSecondary.copy(alpha = 0.12f * (1f - auroraPulse)),
                        AuroraHighlight.copy(alpha = 0.1f * auroraPulse),
                        Color.Transparent
                    ),
                    start = Offset(auroraOffset2 % width, height),
                    end = Offset((auroraOffset2 + width) % width, 0f),
                    tileMode = TileMode.Repeated
                ),
                size = size
            )

            // Draw Sparkles Particle System
            for (s in sparkles) {
                val scaleX = s.x / 1200f * width
                val scaleY = s.y / 2000f * height
                drawCircle(
                    color = s.color,
                    radius = s.size / 2f,
                    center = Offset(scaleX, scaleY),
                    alpha = s.alpha * 0.8f
                )
            }
        }

        // Title and tagline center column
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            // App Name Letter by letter reveal + single glitch flicker effect
            val currentText = appName.take(visibleLettersCount)
            val textAlpha = if (isFlickering) 0.3f else 1f
            val textShadowColor = AuroraHighlight.copy(alpha = if (isFlickering) 0.1f else 0.7f)

            Box(modifier = Modifier.height(60.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = currentText,
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 38.sp,
                    color = AuroraPrimary.copy(alpha = textAlpha),
                    textAlign = TextAlign.Center,
                    letterSpacing = 1.5.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tagline fading in
            Text(
                text = "Revive Every Pixel, Relive Every Memory",
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = AuroraTextSecondary.copy(alpha = taglineAlpha),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
