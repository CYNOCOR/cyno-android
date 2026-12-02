package com.cynocor.cynobot.ui.games

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cynocor.cynobot.ui.theme.LocalCynoPalette
import kotlin.math.abs

@Composable
fun PuzzleGame(
    puzzleAssets: List<String>,
    onFinishMoves: (Int) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalCynoPalette.current
    val context = LocalContext.current
    var assetIndex by remember { mutableIntStateOf(0) }
    val currentAsset = puzzleAssets.getOrElse(assetIndex) { "" }

    val tilesBmp = remember(currentAsset) {
        if (currentAsset.isBlank()) emptyList()
        else sliceAssetInto3x3(context.assets.open(currentAsset).use { BitmapFactory.decodeStream(it) })
    }

    var board by remember(currentAsset) { mutableStateOf(shuffledSolvableBoard()) }
    var moves by remember(currentAsset) { mutableIntStateOf(0) }
    var solved by remember(currentAsset) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.text)
            }
            Text("Picture Puzzle", color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Moves: $moves", color = palette.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(14.dp))

        if (solved) {
            Text("🎉 Puzzle Solved in $moves moves!", color = palette.accent, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.panel,
            border = BorderStroke(1.dp, palette.glassEdge),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (r in 0 until 3) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (c in 0 until 3) {
                            val pos = r * 3 + c
                            val tileId = board[pos]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (tileId == 8 && !solved) palette.bg3 else palette.glass)
                                    .clickable(enabled = !solved && tileId != 8) {
                                        val blankPos = board.indexOf(8)
                                        if (isAdjacent(pos, blankPos)) {
                                            val next = board.toMutableList()
                                            next[blankPos] = tileId
                                            next[pos] = 8
                                            board = next
                                            moves += 1
                                            if (next == (0..8).toList()) {
                                                solved = true
                                                onFinishMoves(moves)
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if ((tileId != 8 || solved) && tileId in tilesBmp.indices) {
                                    Image(
                                        bitmap = tilesBmp[tileId].asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (tileId != 8) {
                                    Text("${tileId + 1}", color = palette.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = {
                    board = shuffledSolvableBoard()
                    moves = 0
                    solved = false
                }
            ) { Text("Shuffle", color = palette.text) }

            if (puzzleAssets.size > 1) {
                Button(
                    onClick = { assetIndex = (assetIndex + 1) % puzzleAssets.size },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Next Picture") }
            }
        }
    }
}

private fun isAdjacent(a: Int, b: Int): Boolean {
    val ra = a / 3; val ca = a % 3
    val rb = b / 3; val cb = b % 3
    return abs(ra - rb) + abs(ca - cb) == 1
}

private fun shuffledSolvableBoard(): List<Int> {
    val board = (0..8).toMutableList()
    var blank = 8
    var prev = -1
    repeat(60) {
        val neighbors = (0..8).filter { isAdjacent(it, blank) && it != prev }
        val pick = neighbors.random()
        board[blank] = board[pick]
        board[pick] = 8
        prev = blank
        blank = pick
    }
    return board
}

private fun sliceAssetInto3x3(src: Bitmap?): List<Bitmap> {
    if (src == null) return emptyList()
    val side = minOf(src.width, src.height)
    val ox = (src.width - side) / 2
    val oy = (src.height - side) / 2
    val square = Bitmap.createBitmap(src, ox, oy, side, side)
    val tile = side / 3
    return List(9) { i ->
        val r = i / 3
        val c = i % 3
        Bitmap.createBitmap(square, c * tile, r * tile, tile, tile)
    }
}
