package com.cynocor.cynobot.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cynocor.cynobot.ui.theme.LocalCynoPalette
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class RunnerObstacle(var x: Float, val w: Float, val h: Float)

@Composable
fun CynoRunGame(
    bestScore: Int,
    onScore: (Int) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalCynoPalette.current
    var running by remember { mutableStateOf(true) }
    var score by remember { mutableIntStateOf(0) }
    var playerY by remember { mutableFloatStateOf(0f) } // height above ground (0 = on ground)
    var playerVy by remember { mutableFloatStateOf(0f) }
    var jumpsLeft by remember { mutableIntStateOf(2) }
    var obstacles by remember { mutableStateOf(listOf(RunnerObstacle(1.1f, 0.06f, 0.14f))) }
    var tick by remember { mutableIntStateOf(0) }

    fun jump() {
        if (!running) return
        if (jumpsLeft > 0) {
            playerVy = 0.036f
            jumpsLeft -= 1
        }
    }

    fun restart() {
        score = 0
        playerY = 0f
        playerVy = 0f
        jumpsLeft = 2
        obstacles = listOf(RunnerObstacle(1.1f, 0.06f, 0.14f))
        running = true
    }

    LaunchedEffect(running) {
        var frames = 0
        while (running) {
            delay(16L) // ~60 fps
            frames++
            if (frames % 6 == 0) score += 1
            val speed = (0.011f + score * 0.000015f).coerceAtMost(0.022f)

            // Physics
            playerY += playerVy
            playerVy -= 0.0022f
            if (playerY <= 0f) {
                playerY = 0f
                playerVy = 0f
                jumpsLeft = 2
            }

            // Move obstacles
            val nextObs = obstacles.mapNotNull { o ->
                val nx = o.x - speed
                if (nx + o.w < -0.1f) null else o.copy(x = nx)
            }.toMutableList()

            val lastX = nextObs.maxOfOrNull { it.x } ?: 0f
            if (lastX < 0.55f + Random.nextFloat() * 0.25f) {
                nextObs.add(
                    RunnerObstacle(
                        x = 1.15f + Random.nextFloat() * 0.25f,
                        w = 0.055f + Random.nextFloat() * 0.025f,
                        h = 0.11f + Random.nextFloat() * 0.09f
                    )
                )
            }
            obstacles = nextObs

            // Collision check (player at x=0.16..0.24)
            val px1 = 0.16f
            val px2 = 0.23f
            val hit = nextObs.any { o ->
                val overlapX = px2 > o.x && px1 < (o.x + o.w)
                val overlapY = playerY < o.h * 0.85f
                overlapX && overlapY
            }
            if (hit) {
                running = false
                onScore(score)
            }
            tick++
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.text)
            }
            Text("Cyno Run", color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Score: $score  ·  Best: ${maxOf(bestScore, score)}", color = palette.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.panel,
            border = BorderStroke(1.dp, palette.glassEdge),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(running) {
                    detectTapGestures(onPress = { jump() })
                }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Read tick so Canvas redraws every frame
                    val frameGuard = tick
                    val groundY = size.height * 0.78f

                    // Neon horizon ground line
                    drawLine(
                        color = palette.accent,
                        start = Offset(0f, groundY),
                        end = Offset(size.width, groundY),
                        strokeWidth = 3f
                    )

                    // Player (Cynobot runner block with visor)
                    val pw = size.width * 0.08f
                    val ph = size.height * 0.11f
                    val px = size.width * 0.16f
                    val py = groundY - ph - (playerY * size.height * 0.7f)
                    drawRoundRect(
                        color = palette.accent,
                        topLeft = Offset(px, py),
                        size = Size(pw, ph),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    // Glowing visor eye
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(px + pw * 0.45f, py + ph * 0.22f),
                        size = Size(pw * 0.42f, ph * 0.2f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )

                    // Obstacles
                    obstacles.forEach { o ->
                        val ow = o.w * size.width
                        val oh = o.h * size.height * 0.7f
                        drawRoundRect(
                            color = palette.p3,
                            topLeft = Offset(o.x * size.width, groundY - oh),
                            size = Size(ow, oh),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }
                    if (frameGuard < 0) Unit
                }

                if (running) {
                    Text(
                        text = "Tap anywhere to Jump (Double-jump enabled!)",
                        color = palette.muted,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Game Over!", color = palette.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text("Score: $score", color = palette.accent, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Button(
                            onClick = { restart() },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) { Text("Run Again") }
                    }
                }
            }
        }
    }
}
