package com.cynocor.cynobot.ui.chest

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.School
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.cynocor.cynobot.ui.theme.EaseOutQuint
import com.cynocor.cynobot.ui.theme.LocalCynoPalette
import com.cynocor.cynobot.ui.theme.pressScale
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
    onToggleTheme: () -> Unit,
    onToggleFullScreen: () -> Unit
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
                    radius = 1100f
                )
            )
    ) {
        NeuralChestVisualizer(
            voiceStatus = state.voiceStatus,
            micLevel = state.micLevel,
            speakerLevel = state.speakerLevel,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (state.settings.fullScreen) Modifier.padding(top = 12.dp) else Modifier.statusBarsPadding())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---- Compact Portrait-Optimized Top Bar ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AssetImage(
                        assetPath = "data/media/cynocor-wolf-white.png",
                        contentDescription = "Cynobot Logo",
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "CYNOBOT",
                        color = palette.muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 3.2.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(voiceStatus = state.voiceStatus)

                    TopIconButton(
                        icon = if (state.settings.fullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = "Toggle Full Screen",
                        tint = palette.muted,
                        onClick = onToggleFullScreen
                    )

                    TopIconButton(
                        icon = Icons.Rounded.AutoAwesome,
                        contentDescription = "Switch Theme",
                        tint = palette.accent,
                        onClick = onToggleTheme
                    )

                    TopIconButton(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Cyno Control",
                        tint = palette.text,
                        onClick = {
                            if (state.settings.staffPinEnabled) {
                                pinInput = ""
                                pinError = false
                                showPinDialog = true
                            } else {
                                onOpenControl()
                            }
                        }
                    )
                }
            }

            // ---- Floating Toast Pill ----
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(tween(220, easing = EaseOutQuint)) + slideInVertically(tween(240, easing = EaseOutQuint)) { -it / 2 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 2 }
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.panel,
                    border = BorderStroke(1.dp, palette.glassEdge),
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        color = palette.text,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            // ---- Upper Breathing Space / Knowledge Card Stage ----
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.activeCard != null,
                    enter = fadeIn(tween(260, easing = EaseOutQuint)) +
                        scaleIn(initialScale = 0.96f, animationSpec = tween(280, easing = EaseOutQuint)),
                    exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.97f, animationSpec = tween(180))
                ) {
                    state.activeCard?.let { card ->
                        KnowledgeInfoCard(
                            entry = card,
                            onDismiss = onDismissCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        )
                    }
                }
            }

            // ---- Smooth Standby <-> Live Conversation Stage ----
            AnimatedContent(
                targetState = isLive,
                transitionSpec = {
                    (fadeIn(tween(260, easing = EaseOutQuint)) + slideInVertically(tween(280, easing = EaseOutQuint)) { 18 })
                        .togetherWith(fadeOut(tween(160)))
                },
                label = "chest_mode"
            ) { live ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!live) {
                        if (state.activeCard == null) {
                            Text(
                                text = "Hi, I'm Cynobot.",
                                color = palette.text,
                                fontSize = 31.sp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = (-0.6).sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = "Ask about IIT, or tap below to talk.",
                                color = palette.muted,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(20.dp))
                        }

                        Surface(
                            onClick = onTapToTalk,
                            shape = RoundedCornerShape(999.dp),
                            color = palette.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.5.dp, palette.accent.copy(alpha = 0.85f)),
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .height(56.dp)
                                .pressScale(0.96f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 30.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = palette.text,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Tap to talk",
                                    color = palette.text,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PortraitQuickChip("Find us", Icons.Rounded.LocationOn, Modifier.weight(1f)) { onQuickCard("campuses") }
                                PortraitQuickChip("About IIT", Icons.Rounded.Info, Modifier.weight(1f)) { onQuickCard("about") }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PortraitQuickChip("Apply", Icons.Rounded.School, Modifier.weight(1f)) { onQuickCard("admission_process") }
                                if (state.gamesConfig.enabled) {
                                    PortraitQuickChip("Games", Icons.Rounded.SportsEsports, Modifier.weight(1f), isAccent = true, onClick = onOpenGames)
                                } else {
                                    PortraitQuickChip("Contact", Icons.Rounded.Info, Modifier.weight(1f)) { onQuickCard("contact") }
                                }
                            }
                        }
                    } else {
                        if (state.userCaption.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.glass,
                                border = BorderStroke(1.dp, palette.glassEdge),
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Text(
                                    text = state.userCaption,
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
                                    else -> "Listening… ask me anything"
                                }
                            },
                            color = palette.text,
                            fontSize = if (state.activeCard != null) 17.sp else 22.sp,
                            fontWeight = FontWeight.Light,
                            lineHeight = if (state.activeCard != null) 23.sp else 29.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )

                        Spacer(Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onToggleMute,
                                shape = RoundedCornerShape(999.dp),
                                color = if (state.muted) palette.accent.copy(alpha = 0.3f) else palette.glass,
                                border = BorderStroke(1.dp, palette.glassEdge),
                                modifier = Modifier.pressScale()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (state.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                        contentDescription = "Mute",
                                        tint = palette.text,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(if (state.muted) "Muted" else "Mic", color = palette.text, fontSize = 13.sp)
                                }
                            }

                            if (state.gamesConfig.enabled) {
                                Surface(
                                    onClick = onOpenGames,
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.glass,
                                    border = BorderStroke(1.dp, palette.glassEdge),
                                    modifier = Modifier.pressScale()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = palette.text, modifier = Modifier.size(17.dp))
                                        Text("Games", color = palette.text, fontSize = 13.sp)
                                    }
                                }
                            }

                            Surface(
                                onClick = onEndSession,
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0x2EFF4444),
                                border = BorderStroke(1.dp, Color(0x80FF4444)),
                                modifier = Modifier.pressScale()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "End", tint = palette.text, modifier = Modifier.size(17.dp))
                                    Text("End", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---- Bottom Text Question Pill ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = textQuery,
                    onValueChange = { textQuery = it },
                    placeholder = { Text("Ask by typing…", color = palette.muted, fontSize = 14.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.text,
                        unfocusedTextColor = palette.text,
                        focusedBorderColor = palette.accent.copy(alpha = 0.8f),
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
                    color = palette.accent.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .size(48.dp)
                        .pressScale(0.92f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send",
                            tint = palette.text,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }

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
private fun TopIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    val palette = LocalCynoPalette.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = palette.glass,
        border = BorderStroke(1.dp, palette.glassEdge),
        modifier = Modifier
            .size(34.dp)
            .pressScale(0.92f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun StatusPill(voiceStatus: VoiceStatus) {
    val palette = LocalCynoPalette.current
    val (label, dotColor) = when (voiceStatus) {
        VoiceStatus.STANDBY -> "Standby" to palette.accent.copy(alpha = 0.8f)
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(label, color = palette.muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun PortraitQuickChip(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    isAccent: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalCynoPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (isAccent) palette.accent.copy(alpha = 0.20f) else palette.glass,
        border = BorderStroke(1.dp, if (isAccent) palette.accent.copy(alpha = 0.7f) else palette.glassEdge),
        modifier = modifier
            .height(44.dp)
            .pressScale(0.96f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isAccent) palette.accent else palette.muted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.size(7.dp))
            Text(
                text = label,
                color = palette.text,
                fontSize = 13.sp,
                fontWeight = if (isAccent) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
        shape = RoundedCornerShape(20.dp),
        color = palette.panel,
        border = BorderStroke(1.dp, palette.glassEdge),
        shadowElevation = 14.dp,
        modifier = modifier.heightIn(max = 310.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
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
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Card", tint = palette.muted, modifier = Modifier.size(18.dp))
                }
            }

            if (entry.image.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                AssetImage(
                    assetPath = "data/media/${entry.image}",
                    contentDescription = entry.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, palette.glassEdge, RoundedCornerShape(12.dp))
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = entry.answer,
                    color = palette.text.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.weight(1f)
                )
                if (entry.qrTarget.isNotBlank()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        QrCodeView(data = entry.qrTarget, size = 72.dp)
                        Spacer(Modifier.height(3.dp))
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
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val rawEnergy = when (voiceStatus) {
        VoiceStatus.SPEAKING -> (0.30f + speakerLevel * 2.2f).coerceIn(0.22f, 1.1f)
        VoiceStatus.LISTENING -> (0.18f + micLevel * 2.6f).coerceIn(0.14f, 0.95f)
        VoiceStatus.CONNECTING, VoiceStatus.THINKING -> 0.36f
        else -> 0.12f
    }
    val energy by animateFloatAsState(
        targetValue = rawEnergy,
        animationSpec = spring(stiffness = 120f),
        label = "orb_energy"
    )

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.31f
        val baseRadius = size.minDimension * 0.22f * (1f + energy * 0.18f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.accent.copy(alpha = 0.22f * (0.65f + energy * 0.5f)),
                    palette.p2.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = baseRadius * 2.2f
            ),
            radius = baseRadius * 2.2f,
            center = Offset(cx, cy)
        )

        for (ring in 1..3) {
            val r = baseRadius * (0.56f + ring * 0.22f) + sin(phase * ring + ring) * 5f
            drawCircle(
                color = palette.accent.copy(alpha = (0.28f / ring) * (0.7f + energy * 0.4f)),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = if (ring == 2) 2.0f else 1.2f)
            )
        }

        val nodeCount = 22
        val nodes = Array(nodeCount) { i ->
            val angle = (i.toFloat() / nodeCount) * (2f * PI.toFloat()) + phase * (if (i % 2 == 0) 0.5f else -0.35f)
            val orbit = baseRadius * (0.45f + 0.55f * ((i * 37 % 100) / 100f)) + sin(phase * 2 + i) * (6f + energy * 12f)
            Offset(
                x = cx + cos(angle) * orbit,
                y = cy + sin(angle) * orbit
            )
        }

        for (i in nodes.indices) {
            val a = nodes[i]
            val b = nodes[(i + 3) % nodes.size]
            drawLine(
                color = palette.p1.copy(alpha = 0.14f + energy * 0.12f),
                start = a,
                end = b,
                strokeWidth = 1.1f
            )
            drawCircle(
                color = if (i % 4 == 0) palette.p3 else palette.accent,
                radius = if (i % 4 == 0) 3.2f + energy * 1.5f else 2.0f,
                center = a
            )
        }
    }
}
