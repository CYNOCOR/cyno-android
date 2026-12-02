package com.cynocor.cynobot.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cynocor.cynobot.data.WordChainEngine
import com.cynocor.cynobot.ui.theme.LocalCynoPalette

@Composable
fun WordChainGame(
    engine: WordChainEngine,
    dictReady: Boolean,
    onStreak: (Int) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalCynoPalette.current
    var state by remember { mutableStateOf(engine.startNewRound()) }
    var input by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf(state.feedback) }

    fun submit() {
        if (input.isBlank()) return
        val res = engine.submitVisitorWord(input)
        state = res
        feedback = res.feedback
        input = ""
        if (res.accepted && res.streak > 0) {
            onStreak(res.streak)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.text)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Word Chain", color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (dictReady) "204k English dictionary active" else "Loading dictionary…",
                    color = palette.muted,
                    fontSize = 11.sp
                )
            }
            Text("Streak: ${state.streak}", color = palette.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = {
                feedback = engine.hint()
            }) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = "Hint", tint = palette.accent)
            }
            IconButton(onClick = {
                state = engine.startNewRound()
                feedback = state.feedback
            }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Restart", tint = palette.text)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Required Letter Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.panel,
            border = BorderStroke(1.dp, palette.accent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Next word must start with '${state.requiredLetter.uppercaseChar()}'",
                    color = palette.accent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(feedback, color = palette.text, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.history.reversed()) { (word, isBot) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isBot) Arrangement.Start else Arrangement.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isBot) palette.panel else palette.accent.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, if (isBot) palette.glassEdge else palette.accent)
                    ) {
                        Text(
                            text = (if (isBot) "🤖 " else "You: ") + word.replaceFirstChar { it.uppercase() },
                            color = palette.text,
                            fontSize = 15.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Type a '${state.requiredLetter.uppercaseChar()}' word…", color = palette.muted) },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.text,
                    unfocusedTextColor = palette.text,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.glassEdge,
                    focusedContainerColor = palette.panel,
                    unfocusedContainerColor = palette.panel
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submit() }),
                modifier = Modifier.weight(1f)
            )
            Surface(
                onClick = { submit() },
                shape = RoundedCornerShape(999.dp),
                color = palette.accent,
                modifier = Modifier.height(50.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Submit", tint = palette.bg3)
                }
            }
        }
    }
}
