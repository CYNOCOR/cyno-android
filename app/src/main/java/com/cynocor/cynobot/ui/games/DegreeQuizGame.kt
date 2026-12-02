package com.cynocor.cynobot.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cynocor.cynobot.data.DegreeQuizData
import com.cynocor.cynobot.ui.theme.LocalCynoPalette

@Composable
fun DegreeQuizGame(
    quiz: DegreeQuizData,
    onBack: () -> Unit
) {
    val palette = LocalCynoPalette.current
    var selectedLevel by remember { mutableStateOf<String?>(null) }
    var qIndex by remember { mutableIntStateOf(0) }
    var tagScores by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var done by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.text)
            }
            Text("Find Your IIT Degree", color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(16.dp))

        when {
            selectedLevel == null -> {
                Text("First, where are you in your studies?", color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(14.dp))
                quiz.levels.forEach { lvl ->
                    Surface(
                        onClick = { selectedLevel = lvl.id },
                        shape = RoundedCornerShape(16.dp),
                        color = palette.panel,
                        border = BorderStroke(1.dp, palette.glassEdge),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Text(lvl.label, color = palette.text, fontSize = 16.sp, modifier = Modifier.padding(18.dp))
                    }
                }
            }

            !done -> {
                val q = quiz.questions[qIndex]
                Text("Question ${qIndex + 1} of ${quiz.questions.size}", color = palette.muted, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Text(q.question, color = palette.text, fontSize = 21.sp, fontWeight = FontWeight.Medium, lineHeight = 28.sp)
                Spacer(Modifier.height(16.dp))

                q.options.forEach { opt ->
                    Surface(
                        onClick = {
                            val next = tagScores.toMutableMap()
                            opt.tags.forEach { (k, v) -> next[k] = (next[k] ?: 0) + v }
                            tagScores = next
                            if (qIndex + 1 >= quiz.questions.size) {
                                done = true
                            } else {
                                qIndex += 1
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = palette.glass,
                        border = BorderStroke(1.dp, palette.glassEdge),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Text(opt.label, color = palette.text, fontSize = 16.sp, modifier = Modifier.padding(16.dp))
                    }
                }
            }

            else -> {
                val progs = quiz.programmesByLevel[selectedLevel].orEmpty()
                val ranked = progs.sortedByDescending { p ->
                    p.tags.entries.sumOf { (tag, w) -> (tagScores[tag] ?: 0) * w }
                }.take(3)

                Text("🎓 Your Top IIT Matches", color = palette.text, fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))

                ranked.forEachIndexed { idx, p ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.panel,
                        border = BorderStroke(1.dp, if (idx == 0) palette.accent else palette.glassEdge),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = if (idx == 0) "★ Best Match · ${p.name}" else "${idx + 1}. ${p.name}",
                                color = if (idx == 0) palette.accent else palette.text,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(p.why, color = palette.muted, fontSize = 14.sp)
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        selectedLevel = null
                        qIndex = 0
                        tagScores = emptyMap()
                        done = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Retake Quiz") }
            }
        }
    }
}
