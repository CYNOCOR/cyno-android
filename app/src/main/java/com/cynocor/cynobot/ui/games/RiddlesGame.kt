package com.cynocor.cynobot.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cynocor.cynobot.data.RiddleItem
import com.cynocor.cynobot.ui.theme.LocalCynoPalette

@Composable
fun RiddlesGame(
    riddles: List<RiddleItem>,
    onScore: (Int) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalCynoPalette.current
    var roundRiddles by remember { mutableStateOf(riddles.shuffled().take(5)) }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var finished by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.text)
            }
            Text("Brain Riddles", color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Score: $score", color = palette.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(16.dp))

        if (finished || roundRiddles.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🎉", fontSize = 52.sp)
                Spacer(Modifier.height(12.dp))
                Text("Round Complete!", color = palette.text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text("You scored $score / ${roundRiddles.size}", color = palette.muted, fontSize = 18.sp)
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = {
                        roundRiddles = riddles.shuffled().take(5)
                        index = 0
                        score = 0
                        selected = null
                        finished = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Play Again") }
            }
        } else {
            val item = roundRiddles[index]
            Text("Riddle ${index + 1} of ${roundRiddles.size} · ${item.level.uppercase()}", color = palette.muted, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.panel,
                border = BorderStroke(1.dp, palette.glassEdge),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.question,
                    color = palette.text,
                    fontSize = 20.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(20.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            item.options.forEachIndexed { optIdx, label ->
                val isPicked = selected == optIdx
                val isRight = optIdx == item.answerIndex
                val borderColor = when {
                    selected == null -> palette.glassEdge
                    isRight -> Color(0xFF4ADE80)
                    isPicked -> Color(0xFFFF5555)
                    else -> palette.glassEdge.copy(alpha = 0.3f)
                }
                val bgColor = when {
                    selected == null -> palette.glass
                    isRight -> Color(0x284ADE80)
                    isPicked -> Color(0x28FF5555)
                    else -> palette.glass
                }

                Surface(
                    onClick = {
                        if (selected == null) {
                            selected = optIdx
                            if (isRight) score += 1
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                ) {
                    Text(
                        text = label,
                        color = palette.text,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
            }

            if (selected != null) {
                Spacer(Modifier.height(12.dp))
                if (item.why.isNotBlank()) {
                    Text(item.why, color = palette.muted, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                }
                Button(
                    onClick = {
                        if (index + 1 >= roundRiddles.size) {
                            finished = true
                            onScore(score)
                        } else {
                            index += 1
                            selected = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (index + 1 >= roundRiddles.size) "Finish" else "Next Riddle")
                }
            }
        }
    }
}
