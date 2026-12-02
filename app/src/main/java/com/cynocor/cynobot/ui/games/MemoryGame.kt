package com.cynocor.cynobot.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cynocor.cynobot.ui.theme.LocalCynoPalette
import kotlinx.coroutines.delay

private val MEMORY_ICONS = listOf("🤖", "🚀", "🧠", "⚡", "🎓", "💻", "🛰️", "🔬")

@Composable
fun MemoryGame(
    onFinishMoves: (Int) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalCynoPalette.current
    var deck by remember { mutableStateOf((MEMORY_ICONS + MEMORY_ICONS).shuffled()) }
    var matched by remember { mutableStateOf(setOf<Int>()) }
    var flipped by remember { mutableStateOf(listOf<Int>()) }
    var moves by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var won by remember { mutableStateOf(false) }

    LaunchedEffect(flipped) {
        if (flipped.size == 2) {
            locked = true
            moves += 1
            val (a, b) = flipped
            if (deck[a] == deck[b]) {
                matched = matched + a + b
                flipped = emptyList()
                locked = false
                if (matched.size == deck.size) {
                    won = true
                    onFinishMoves(moves)
                }
            } else {
                delay(650)
                flipped = emptyList()
                locked = false
            }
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
            Text("Memory Match", color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Moves: $moves", color = palette.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(16.dp))

        if (won) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🏆", fontSize = 52.sp)
                Spacer(Modifier.height(10.dp))
                Text("All Pairs Matched!", color = palette.text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                Text("Completed in $moves moves", color = palette.muted, fontSize = 16.sp)
                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = {
                        deck = (MEMORY_ICONS + MEMORY_ICONS).shuffled()
                        matched = emptySet()
                        flipped = emptyList()
                        moves = 0
                        won = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Play Again") }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(deck.size) { idx ->
                    val isFaceUp = idx in matched || idx in flipped
                    Surface(
                        onClick = {
                            if (!locked && !isFaceUp) {
                                flipped = flipped + idx
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            idx in matched -> Color(0x284ADE80)
                            isFaceUp -> palette.accent.copy(alpha = 0.25f)
                            else -> palette.panel
                        },
                        border = BorderStroke(
                            1.dp,
                            if (idx in matched) Color(0xFF4ADE80) else palette.glassEdge
                        ),
                        modifier = Modifier.aspectRatio(1f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isFaceUp) deck[idx] else "?",
                                fontSize = if (isFaceUp) 30.sp else 24.sp,
                                color = if (isFaceUp) palette.text else palette.muted
                            )
                        }
                    }
                }
            }
        }
    }
}
