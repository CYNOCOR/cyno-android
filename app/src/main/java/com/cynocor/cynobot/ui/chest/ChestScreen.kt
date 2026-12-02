package com.cynocor.cynobot.ui.chest

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cynocor.cynobot.data.KnowledgeEntry
import com.cynocor.cynobot.data.VoiceStatus
import com.cynocor.cynobot.ui.CynoUiState
import com.cynocor.cynobot.ui.theme.LocalCynoPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ChestScreen(
    state: CynoUiState,
    onTapToTalk: () -> Unit,
    onEndSession: () -> Unit,
    onToggleMute: () -> Unit,
    onSendText: (String) -> Unit,
    onQuickCard: (String) -> Unit,
    onDismissCard: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenControl: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val palette = LocalCynoPalette.current
    var textQuery by remember { mutableStateOf("") }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    val isLive = state.voiceStatus != VoiceStatus.STANDBY && state.voiceStatus != VoiceStatus.ERROR

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(palette.bg1, palette.bg2, palette.bg3),
                    radius = 1200f
                )
            )
    ) {
        // Animated neural-particle / audio-reactive chest background
        NeuralChestVisualizer(
            voiceStatus = state.voiceStatus,
            micLevel = state.micLevel,
            speakerLevel = state.speakerLevel,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---- Top Bar ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssetImage(
                        assetPath = "data/media/cynocor-wolf-white.png",
                        contentDescription = "Cynobot Logo",
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "CYNOBOT",
                        color = palette.muted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 4.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(voiceStatus = state.voiceStatus)

                    // Red / Blue Theme dot
                    Surface(
                        onClick = onToggleTheme,
                        shape = CircleShape,
                        color = palette.glass,
                        border = BorderStroke(1.dp, palette.glassEdge),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Switch Theme",
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Cyno Control button
                    Surface(
                        onClick = {
                            if (state.settings.staffPinEnabled) {
                                pinInput = ""
                                pinError = false
                                showPinDialog = true
                            } else {
                                onOpenControl()
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = palette.glass,
                        border = BorderStroke(1.dp, palette.glassEdge)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Cyno Control",
                                tint = palette.text,
                                modifier = Modifier.size(15.dp)
                            )
                            Text("Control", color = palette.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // ---- Toast Banner ----
            AnimatedVisibility(visible = state.toastMessage != null, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.panel,
                    border = BorderStroke(1.dp, palette.glassEdge),
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        color = palette.text,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // ---- Center Stage: Active Knowledge Card OR Orb Spacer ----
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (state.activeCard != null) {
                    KnowledgeInfoCard(
                        entry = state.activeCard,
                        onDismiss = onDismissCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )
                }
            }

            // ---- Captions & Primary Controls ----
            if (!isLive) {
                if (state.activeCard == null) {
                    Text(
                        text = "Hi, I'm Cynobot",
                        color = palette.text,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Light,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "IIT Receptionist · Tap to ask a question or play a game",
                        color = palette.muted,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))
                }

                // Glowing Tap-to-Talk Button
                Surface(
                    onClick = onTapToTalk,
                    shape = RoundedCornerShape(999.dp),
                    color = palette.accent.copy(alpha = 0.18f),
                    border = BorderStroke(1.5.dp, palette.accent.copy(alpha = 0.85f)),
                    shadowElevation = 12.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = palette.text,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Tap to Talk",
                            color = palette.text,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Quick-tap IIT shortcut chips + Games
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    QuickChip("Campus Map") { onQuickCard("campuses") }
                    QuickChip("About IIT") { onQuickCard("about") }
                    QuickChip("Apply") { onQuickCard("admission_process") }
                    QuickChip("Contact") { onQuickCard("contact") }
                    if (state.gamesConfig.enabled) {
                        QuickChip("Games", isAccent = true, onClick = onOpenGames)
                    }
                }
            } else {
                // Live Voice Conversation Captions
                if (state.userCaption.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.glass,
                        border = BorderStroke(1.dp, palette.glassEdge),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = "You: ${state.userCaption}",
                            color = palette.muted,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                Text(
                    text = state.botCaption.ifBlank {
                        when (state.voiceStatus) {
                            VoiceStatus.CONNECTING -> "Connecting to Gemini Live…"
                            VoiceStatus.THINKING -> "Thinking…"
                            VoiceStatus.SPEAKING -> "Speaking…"
                            else -> "Listening… ask me anything about IIT"
                        }
                    },
                    color = palette.text,
                    fontSize = if (state.activeCard != null) 18.sp else 23.sp,
                    fontWeight = FontWeight.Light,
                    lineHeight = if (state.activeCard != null) 24.sp else 30.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )

                Spacer(Modifier.height(10.dp))

                // Active Session Controls: Mute, Games, End
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onToggleMute,
                        shape = RoundedCornerShape(999.dp),
                        color = if (state.muted) palette.accent.copy(alpha = 0.35f) else palette.glass,
                        border = BorderStroke(1.dp, palette.glassEdge)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (state.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = "Mute",
                                tint = palette.text,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(if (state.muted) "Muted" else "Mic On", color = palette.text, fontSize = 13.sp)
                        }
                    }

                    if (state.gamesConfig.enabled) {
                        Surface(
                            onClick = onOpenGames,
                            shape = RoundedCornerShape(999.dp),
                            color = palette.glass,
                            border = BorderStroke(1.dp, palette.glassEdge)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = palette.text, modifier = Modifier.size(18.dp))
                                Text("Games", color = palette.text, fontSize = 13.sp)
                            }
                        }
                    }

                    Surface(
                        onClick = onEndSession,
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0x33FF4444),
                        border = BorderStroke(1.dp, Color(0x88FF4444))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = "End", tint = palette.text, modifier = Modifier.size(18.dp))
                            Text("End", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---- Bottom Text Question Bar (Ask by typing too!) ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = textQuery,
                    onValueChange = { textQuery = it },
                    placeholder = { Text("Or type a question for Cynobot…", color = palette.muted, fontSize = 14.sp) },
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
                    keyboardActions = KeyboardActions(onSend = {
                        if (textQuery.isNotBlank()) {
                            onSendText(textQuery)
                            textQuery = ""
                        }
                    }),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = {
                        if (textQuery.isNotBlank()) {
                            onSendText(textQuery)
                            textQuery = ""
                        }
                    },
                    shape = CircleShape,
                    color = palette.accent.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, palette.accent),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Send, contentDescription = "Send", tint = palette.text, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }

    // Optional Staff PIN Dialog for Cyno Control
    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = palette.bg2,
            title = { Text("Staff PIN", color = palette.text) },
            text = {
                Column {
                    Text("Enter PIN to open Cyno Control.", color = palette.muted, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it; pinError = false },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        isError = pinError,
                        placeholder = { Text("PIN") }
                    )
                    if (pinError) {
                        Text("Incorrect PIN", color = Color(0xFFFF6B6B), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pinInput == state.settings.staffPin) {
                            showPinDialog = false
                            onOpenControl()
                        } else {
                            pinError = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Unlock") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel", color = palette.muted) }
            }
        )
    }
}

@Composable
private fun StatusPill(voiceStatus: VoiceStatus) {
    val palette = LocalCynoPalette.current
    val (label, dotColor) = when (voiceStatus) {
        VoiceStatus.STANDBY -> "Standby" to palette.accent.copy(alpha = 0.75f)
        VoiceStatus.CONNECTING -> "Connecting" to Color(0xFFFFCC4D)
        VoiceStatus.LISTENING -> "Listening" to Color(0xFF4ADE80)
        VoiceStatus.THINKING -> "Thinking" to Color(0xFFFFCC4D)
        VoiceStatus.SPEAKING -> "Speaking" to palette.accent
        VoiceStatus.ERROR -> "Offline" to Color(0xFFFF6B6B)
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = palette.glass,
        border = BorderStroke(1.dp, palette.glassEdge)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(label, color = palette.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun QuickChip(
    label: String,
    isAccent: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalCynoPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (isAccent) palette.accent.copy(alpha = 0.22f) else palette.glass,
        border = BorderStroke(1.dp, if (isAccent) palette.accent else palette.glassEdge)
    ) {
        Text(
            text = label,
            color = palette.text,
            fontSize = 13.sp,
            fontWeight = if (isAccent) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun KnowledgeInfoCard(
    entry: KnowledgeEntry,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCynoPalette.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.panel,
        border = BorderStroke(1.dp, palette.glassEdge),
        shadowElevation = 16.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.title,
                    color = palette.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Card", tint = palette.muted)
                }
            }

            if (entry.image.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                AssetImage(
                    assetPath = "data/media/${entry.image}",
                    contentDescription = entry.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(155.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, palette.glassEdge, RoundedCornerShape(14.dp))
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = entry.answer,
                    color = palette.text.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.weight(1f)
                )
                if (entry.qrTarget.isNotBlank()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        QrCodeView(data = entry.qrTarget, size = 82.dp)
                        Spacer(Modifier.height(4.dp))
                        Text("Scan QR", color = palette.muted, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun NeuralChestVisualizer(
    voiceStatus: VoiceStatus,
    micLevel: Float,
    speakerLevel: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalCynoPalette.current
    val transition = rememberInfiniteTransition(label = "cyno_orb")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val energy = when (voiceStatus) {
        VoiceStatus.SPEAKING -> (0.35f + speakerLevel * 2.5f).coerceIn(0.25f, 1.3f)
        VoiceStatus.LISTENING -> (0.20f + micLevel * 3.0f).coerceIn(0.15f, 1.1f)
        VoiceStatus.CONNECTING, VoiceStatus.THINKING -> 0.45f
        else -> 0.15f
    }

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.34f
        val baseRadius = size.minDimension * 0.24f * (1f + energy * 0.22f)

        // Outer neon halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.accent.copy(alpha = 0.26f * (0.6f + energy * 0.6f)),
                    palette.p2.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = baseRadius * 2.1f
            ),
            radius = baseRadius * 2.1f,
            center = Offset(cx, cy)
        )

        // Concentric breathing rings
        for (ring in 1..3) {
            val r = baseRadius * (0.58f + ring * 0.22f) + sin(phase * ring + ring) * 6f
            drawCircle(
                color = palette.accent.copy(alpha = (0.35f / ring) * (0.7f + energy * 0.5f)),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = if (ring == 2) 2.5f else 1.5f)
            )
        }

        // Orbiting neural nodes + firing connections
        val nodeCount = 26
        val nodes = Array(nodeCount) { i ->
            val angle = (i.toFloat() / nodeCount) * (2f * PI.toFloat()) + phase * (if (i % 2 == 0) 0.6f else -0.4f)
            val orbit = baseRadius * (0.45f + 0.55f * ((i * 37 % 100) / 100f)) + sin(phase * 2 + i) * (8f + energy * 16f)
            Offset(
                x = cx + cos(angle) * orbit,
                y = cy + sin(angle) * orbit
            )
        }

        for (i in nodes.indices) {
            val a = nodes[i]
            val b = nodes[(i + 3) % nodes.size]
            drawLine(
                color = palette.p1.copy(alpha = 0.18f + energy * 0.15f),
                start = a,
                end = b,
                strokeWidth = 1.4f
            )
            drawCircle(
                color = if (i % 4 == 0) palette.p3 else palette.accent,
                radius = if (i % 4 == 0) 3.8f + energy * 2f else 2.5f,
                center = a
            )
        }
    }
}
