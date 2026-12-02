package com.cynocor.cynobot.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cynocor.cynobot.ui.CynoUiState
import com.cynocor.cynobot.ui.CynoViewModel
import com.cynocor.cynobot.ui.theme.LocalCynoPalette

private data class GameTile(
    val id: String,
    val emoji: String,
    val title: String,
    val subtitle: String,
    val bestLabel: String?
)

@Composable
fun GamesHubScreen(
    state: CynoUiState,
    vm: CynoViewModel,
    onBackToChest: () -> Unit
) {
    val palette = LocalCynoPalette.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(palette.bg1, palette.bg2, palette.bg3), radius = 1200f))
            .then(if (state.settings.fullScreen) Modifier.padding(top = 10.dp) else Modifier.statusBarsPadding())
            .navigationBarsPadding()
    ) {
        when (state.activeGameId) {
            "riddles" -> RiddlesGame(
                riddles = vm.riddles,
                onScore = { vm.recordGameScore("riddles", it) },
                onBack = { vm.openGame(null) }
            )
            "memory" -> MemoryGame(
                onFinishMoves = { vm.recordGameScore("memory", it, lowerIsBetter = true) },
                onBack = { vm.openGame(null) }
            )
            "puzzle" -> PuzzleGame(
                puzzleAssets = vm.puzzleAssets,
                onFinishMoves = { vm.recordGameScore("puzzle", it, lowerIsBetter = true) },
                onBack = { vm.openGame(null) }
            )
            "degree" -> DegreeQuizGame(
                quiz = vm.degreeQuiz,
                onBack = { vm.openGame(null) }
            )
            "wordchain" -> WordChainGame(
                engine = vm.wordChainEngine,
                dictReady = state.wordChainDictReady,
                onStreak = { vm.recordGameScore("wordchain", it) },
                onBack = { vm.openGame(null) }
            )
            "runner" -> CynoRunGame(
                bestScore = state.highScores["runner"] ?: 0,
                onScore = { vm.recordGameScore("runner", it) },
                onBack = { vm.openGame(null) }
            )
            else -> {
                val cfg = state.gamesConfig
                val tiles = buildList {
                    if (cfg.wordchain) add(GameTile("wordchain", "🔤", "Word Chain", "204k-word zero-hallucination chain", bestStr(state.highScores["wordchain"], "streak")))
                    if (cfg.riddles) add(GameTile("riddles", "🧠", "Brain Riddles", "Test your wit on fun riddles", bestStr(state.highScores["riddles"], "pts")))
                    if (cfg.memory) add(GameTile("memory", "🃏", "Memory Match", "Flip neon pairs in fewest moves", bestStr(state.highScores["memory"], "moves")))
                    if (cfg.puzzle) add(GameTile("puzzle", "🧩", "Picture Puzzle", "Slide 3×3 space & tech tiles", bestStr(state.highScores["puzzle"], "moves")))
                    if (cfg.degree) add(GameTile("degree", "🎓", "Find Your Degree", "Discover your ideal IIT degree", null))
                    if (cfg.runner) add(GameTile("runner", "⚡", "Cyno Run", "Endless neon arcade runner", bestStr(state.highScores["runner"], "pts")))
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBackToChest) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.text)
                        }
                        Text(
                            text = "Chest Games",
                            color = palette.text,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(tiles) { tile ->
                            Surface(
                                onClick = { vm.openGame(tile.id) },
                                shape = RoundedCornerShape(20.dp),
                                color = palette.panel,
                                border = BorderStroke(1.dp, palette.glassEdge)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .padding(16.dp)
                                        .height(145.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(tile.emoji, fontSize = 30.sp)
                                    Column {
                                        Text(tile.title, color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.height(3.dp))
                                        Text(tile.subtitle, color = palette.muted, fontSize = 12.sp, lineHeight = 16.sp)
                                    }
                                    if (tile.bestLabel != null) {
                                        Text(tile.bestLabel, color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    } else {
                                        Text("Tap to play", color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun bestStr(value: Int?, unit: String): String? =
    if (value != null && value > 0) "Today's best: $value $unit" else null
