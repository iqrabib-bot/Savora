package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.AuroraBackground
import com.example.ui.theme.AuroraHighlight
import com.example.ui.theme.AuroraPrimary
import com.example.ui.theme.AuroraSecondary
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.NunitoFontFamily
import kotlinx.coroutines.delay

// 1. Animated Dash Border for Upload box
@Composable
fun MarchingDashBorder(
    modifier: Modifier = Modifier,
    color: Color,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "DashTransition")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "DashPhase"
    )

    Box(
        modifier = modifier
            .drawBehind {
                val strokeWidth = 3.dp.toPx()
                val pathEffect = PathEffect.dashPathEffect(floatArrayOf(25f, 15f), phase)
                drawRoundRect(
                    color = color,
                    size = size,
                    cornerRadius = CornerRadius(16.dp.toPx()),
                    style = Stroke(
                        width = strokeWidth,
                        pathEffect = pathEffect
                    )
                )
            }
            .padding(4.dp)
    ) {
        content()
    }
}

// 2. Beautiful Draggable Before/After comparison slider
@Composable
fun BeforeAfterSlider(
    beforeImage: Any,
    afterImage: Any,
    modifier: Modifier = Modifier
) {
    var sliderPosition by remember { mutableStateOf(0.5f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(350.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, AuroraPrimary.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
    ) {
        val widthPx = constraints.maxWidth.toFloat()

        val dragModifier = Modifier.pointerInput(Unit) {
            detectTapGestures(
                onPress = { offset ->
                    sliderPosition = (offset.x / widthPx).coerceIn(0f, 1f)
                }
            ).let { }
            detectDragGestures { change, dragAmount ->
                change.consume()
                sliderPosition = ((sliderPosition * widthPx + dragAmount.x) / widthPx).coerceIn(0f, 1f)
            }
        }

        Box(modifier = Modifier.fillMaxSize().then(dragModifier)) {
            // Under layer: AFTER (Sharp HD)
            AsyncImage(
                model = afterImage,
                contentDescription = "Restored Enhanced Image",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Upper layer: BEFORE (Clipped dynamically by sliderPosition)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(right = size.width * sliderPosition) {
                            this@drawWithContent.drawContent()
                        }
                    }
            ) {
                AsyncImage(
                    model = beforeImage,
                    contentDescription = "Original Uploaded Image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // Glowing teal divider line
            val lineOffsetDp = with(LocalDensity.current) { (widthPx * sliderPosition).toDp() }
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.dp)
                    .offset(x = lineOffsetDp - 2.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(AuroraPrimary, AuroraHighlight, AuroraSecondary)
                        )
                    )
            )

            // Draggable Glowing Handle
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .offset(x = lineOffsetDp - 22.dp, y = (this@BoxWithConstraints.maxHeight / 2) - 22.dp)
                    .background(AuroraBackground, shape = CircleShape)
                    .border(2.dp, AuroraPrimary, CircleShape)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "Slide Comparison",
                    tint = AuroraHighlight,
                    modifier = Modifier.size(24.dp)
                )
            }

            // BEFORE/AFTER labels in Exo 2
            Text(
                text = "BEFORE",
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )

            Text(
                text = "AFTER",
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Bold,
                color = AuroraHighlight,
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

// 3. Premium Rotating Aurora Arc loading overlay + text switching
@Composable
fun AuroraLoadingOverlay(
    modifier: Modifier = Modifier
) {
    val loadingTexts = listOf(
        "Healing the pixels...",
        "Restoring your memory...",
        "AI is working its magic...",
        "Analyzing structural data...",
        "Applying deep filters..."
    )

    var currentTextIndex by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            currentTextIndex = (currentTextIndex + 1) % loadingTexts.size
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "LoadingTransition")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "RingRotation"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AuroraBackground.copy(alpha = 0.9f)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Rotating Aurora gradient arc ring
        Box(
            modifier = Modifier.size(100.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 6.dp.toPx()
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(AuroraPrimary, AuroraSecondary, AuroraHighlight, AuroraPrimary)
                    ),
                    startAngle = rotation,
                    sweepAngle = 280f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Text display in Exo 2
        Text(
            text = loadingTexts[currentTextIndex],
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = AuroraHighlight,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

// 4. Premium Glowing Gradient button with scale anim & haptic click
@Composable
fun GlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "ButtonScale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .pointerInput(enabled) {
                if (enabled) {
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            tryAwaitRelease()
                            isPressed = false
                        },
                        onTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onClick()
                        }
                    )
                }
            }
            .clip(RoundedCornerShape(14.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = if (enabled) {
                        listOf(AuroraPrimary, AuroraSecondary, AuroraHighlight)
                    } else {
                        listOf(Color.Gray.copy(alpha = 0.5f), Color.DarkGray.copy(alpha = 0.5f))
                    },
                    start = Offset(0f, 0f),
                    end = Offset(200f, 200f)
                )
            )
            .border(
                width = 1.dp,
                color = if (enabled) AuroraHighlight.copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(vertical = 16.dp, horizontal = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
            textAlign = TextAlign.Center
        )
    }
}
