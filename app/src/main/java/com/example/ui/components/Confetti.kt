package com.example.ui.components

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.ui.theme.AuroraHighlight
import com.example.ui.theme.AuroraPrimary
import com.example.ui.theme.AuroraSecondary
import kotlin.random.Random

class ConfettiParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    val size: Float,
    var alpha: Float,
    var rotation: Float,
    val rotationSpeed: Float
)

@Composable
fun ConfettiContainer(
    modifier: Modifier = Modifier,
    active: Boolean,
    onFinished: () -> Unit
) {
    if (!active) return

    val particles = remember { mutableStateListOf<ConfettiParticle>() }
    val colors = listOf(AuroraPrimary, AuroraSecondary, AuroraHighlight, Color.Yellow, Color.Cyan)

    LaunchedEffect(active) {
        if (active) {
            particles.clear()
            // Seed particles
            repeat(80) {
                particles.add(
                    ConfettiParticle(
                        x = Random.nextFloat() * 1000f,
                        y = -Random.nextFloat() * 300f - 50f,
                        vx = Random.nextFloat() * 10f - 5f,
                        vy = Random.nextFloat() * 15f + 10f,
                        color = colors[Random.nextInt(colors.size)],
                        size = Random.nextFloat() * 15f + 10f,
                        alpha = 1.0f,
                        rotation = Random.nextFloat() * 360f,
                        rotationSpeed = Random.nextFloat() * 10f - 5f
                    )
                )
            }
        }
    }

    var frameTime by remember { mutableStateOf(0L) }

    LaunchedEffect(active) {
        var startTime = -1L
        while (active) {
            withInfiniteAnimationFrameMillis { time ->
                if (startTime == -1L) startTime = time
                frameTime = time - startTime
                
                // Update particles
                var allDead = true
                for (p in particles) {
                    p.x += p.vx
                    p.y += p.vy
                    p.vy += 0.2f // gravity
                    p.rotation += p.rotationSpeed
                    if (p.y < 2500f) {
                        allDead = false
                    }
                }
                
                if (allDead && particles.isNotEmpty()) {
                    onFinished()
                }
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        for (p in particles) {
            if (p.y < size.height && p.y > -100f) {
                withTransform({
                    translate(p.x, p.y)
                    rotate(p.rotation)
                }) {
                    drawRect(
                        color = p.color,
                        topLeft = Offset(-p.size / 2, -p.size / 2),
                        size = Size(p.size, p.size * 1.5f),
                        alpha = p.alpha
                    )
                }
            }
        }
    }
}
