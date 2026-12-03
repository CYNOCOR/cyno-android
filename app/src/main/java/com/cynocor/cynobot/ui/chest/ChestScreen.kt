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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MailOutline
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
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
import kotlin.math.sqrt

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

    // Subtle breathing glow for the signature "Tap to talk" neon ring
    val glowAnim = rememberInfiniteTransition(label = "tap_glow")
    val ringBreath by glowAnim.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_breath"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(palette.bg1, palette.bg2, palette.bg3),
                    center = Offset(0.5f, 0.28f),
                    radius = 1250f
                )
            )
    ) {
        // Real 3D firing-neuron brain (idle/thinking) + audio-reactive neon wave (listening/speaking)
        RealChestSceneCanvas(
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
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---- Authentic Minimal PC Chest Top Bar ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "C Y N O B O T",
                    color = palette.muted.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.6.sp
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(voiceStatus = state.voiceStatus)

                    TopGhostButton(
                        icon = if (state.settings.fullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = "Full Screen",
                        tint = palette.muted,
                        onClick = onToggleFullScreen
                    )

                    TopGhostButton(
                        icon = Icons.Rounded.AutoAwesome,
                        contentDescription = "Switch Theme",
                        tint = palette.accent,
                        onClick = onToggleTheme
                    )

                    TopGhostButton(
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

            // ---- Floating Glass Toast Pill ----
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
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // ---- Upper Stage: 3D Neuron Brain Space / Floating Info Card ----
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

            // ---- Lower Stage: Standby Greeting OR Live Conversation ----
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
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = (-0.8).sp,
                                textAlign = TextAlign.Center,
                                style = TextStyle(
                                    shadow = Shadow(
                                        color = palette.bg3,
                                        offset = Offset(0f, 2f),
                                        blurRadius = 18f
                                    )
                                )
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Tap to talk, or pick a topic.",
                                color = palette.muted,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(22.dp))
                        }

                        // Signature PC Chest Glowing Neon "Tap to talk" Pill
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .drawBehind {
                                    val glowR = size.maxDimension * 0.78f * ringBreath
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                palette.accent.copy(alpha = 0.32f * ringBreath),
                                                palette.accent.copy(alpha = 0.10f * ringBreath),
                                                Color.Transparent
                                            ),
                                            center = center,
                                            radius = glowR
                                        ),
                                        radius = glowR,
                                        center = center
                                    )
                                }
                        ) {
                            Surface(
                                onClick = onTapToTalk,
                                shape = RoundedCornerShape(999.dp),
                                color = palette.panel.copy(alpha = 0.65f),
                                border = BorderStroke(1.5.dp, palette.accent.copy(alpha = 0.85f * ringBreath)),
                                modifier = Modifier
                                    .height(58.dp)
                                    .pressScale(0.96f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 34.dp),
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
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Authentic chest-home.png 4 shortcut chips (Find us, Courses, Apply, Games)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ChestShortcutChip("Find us", Icons.Rounded.LocationOn, Modifier.weight(1f)) { onQuickCard("campuses") }
                                ChestShortcutChip("Courses", Icons.Rounded.School, Modifier.weight(1f)) { onQuickCard("undergraduate") }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ChestShortcutChip("Apply", Icons.Rounded.MailOutline, Modifier.weight(1f)) { onQuickCard("admission_process") }
                                if (state.gamesConfig.enabled) {
                                    ChestShortcutChip("Games", Icons.Rounded.SportsEsports, Modifier.weight(1f), onClick = onOpenGames)
                                } else {
                                    ChestShortcutChip("Contact", Icons.Rounded.MailOutline, Modifier.weight(1f)) { onQuickCard("contact") }
                                }
                            }
                        }
                    } else {
                        // Live Conversation Captions (mirrors .talk .you + .talk .line)
                        if (state.userCaption.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.glass,
                                border = BorderStroke(1.dp, palette.glassEdge),
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Text(
                                    text = "“${state.userCaption}”",
                                    color = palette.muted,
                                    fontSize = 13.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Text(
                            text = state.botCaption.ifBlank {
                                when (state.voiceStatus) {
                                    VoiceStatus.CONNECTING -> "One moment…"
                                    VoiceStatus.THINKING -> "Thinking…"
                                    VoiceStatus.SPEAKING -> "Speaking…"
                                    else -> "Listening…"
                                }
                            },
                            color = palette.text.copy(alpha = if (state.voiceStatus == VoiceStatus.THINKING) 0.5f else 1f),
                            fontSize = if (state.activeCard != null) 18.sp else 24.sp,
                            fontWeight = FontWeight.Light,
                            lineHeight = if (state.activeCard != null) 24.sp else 31.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                shadow = Shadow(color = palette.bg3, offset = Offset(0f, 2f), blurRadius = 16f)
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )

                        Spacer(Modifier.height(14.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onToggleMute,
                                shape = RoundedCornerShape(999.dp),
                                color = if (state.muted) palette.accent.copy(alpha = 0.28f) else palette.glass,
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
                                        modifier = Modifier.size(16.dp)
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
                                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = palette.text, modifier = Modifier.size(16.dp))
                                        Text("Games", color = palette.text, fontSize = 13.sp)
                                    }
                                }
                            }

                            Surface(
                                onClick = onEndSession,
                                shape = RoundedCornerShape(999.dp),
                                color = palette.glass,
                                border = BorderStroke(1.dp, palette.glassEdge),
                                modifier = Modifier.pressScale()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "End", tint = palette.muted, modifier = Modifier.size(16.dp))
                                    Text("End", color = palette.muted, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---- Sleek Frosted Minimal Keyboard Bar ----
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.panel.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, palette.glassEdge.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (textQuery.isEmpty()) {
                            Text("Ask by typing…", color = palette.muted.copy(alpha = 0.7f), fontSize = 13.sp)
                        }
                        BasicTextField(
                            value = textQuery,
                            onValueChange = { textQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = palette.text, fontSize = 14.sp),
                            cursorBrush = SolidColor(palette.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (textQuery.isNotBlank()) {
                                    onSendText(textQuery)
                                    textQuery = ""
                                }
                            }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Surface(
                        onClick = {
                            if (textQuery.isNotBlank()) {
                                onSendText(textQuery)
                                textQuery = ""
                            }
                        },
                        shape = CircleShape,
                        color = palette.accent.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .size(34.dp)
                            .pressScale(0.92f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send",
                                tint = palette.text,
                                modifier = Modifier.size(15.dp)
                            )
                        }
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
private fun TopGhostButton(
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
            .size(30.dp)
            .pressScale(0.92f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun StatusPill(voiceStatus: VoiceStatus) {
    val palette = LocalCynoPalette.current
    val (label, dotColor) = when (voiceStatus) {
        VoiceStatus.STANDBY -> "Ready" to palette.accent.copy(alpha = 0.85f)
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
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(label, color = palette.muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ChestShortcutChip(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalCynoPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = palette.glass,
        border = BorderStroke(1.dp, palette.glassEdge),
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
                tint = palette.muted.copy(alpha = 0.8f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.size(7.dp))
            Text(
                text = label,
                color = palette.text.copy(alpha = 0.92f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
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
        color = palette.panel.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, palette.glassEdge),
        shadowElevation = 16.dp,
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

private data class Neuron3D(val x: Float, val y: Float, val z: Float, val seed: Float)

/**
 * Mirrors Cynobot's real PC Chest 3D firing-neuron brain (brain.js) in Standby/Thinking
 * and smoothly morphs into an audio-reactive neon particle wave (particles.js) when Listening/Speaking.
 */
@Composable
private fun RealChestSceneCanvas(
    voiceStatus: VoiceStatus,
    micLevel: Float,
    speakerLevel: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalCynoPalette.current

    // Deterministic 3D two-hemisphere brain point cloud + synaptic edges
    val brainNodes = remember {
        val list = mutableListOf<Neuron3D>()
        val count = 88
        for (i in 0 until count) {
            val hemi = if (i % 2 == 0) -1f else 1f
            val u = ((i * 73) % 100) / 100f
            val v = ((i * 37) % 100) / 100f
            val theta = u * (2f * PI.toFloat())
            val phi = (v - 0.5f) * PI.toFloat() * 0.92f
            val r = 0.58f + 0.32f * ((i * 19) % 100) / 100f
            val rx = cos(phi) * cos(theta) * 0.52f * r + hemi * 0.34f
            val ry = sin(phi) * 0.72f * r
            val rz = cos(phi) * sin(theta) * 0.85f * r
            list.add(Neuron3D(rx, ry, rz, ((i * 29) % 100) / 100f))
        }
        list
    }

    val brainEdges = remember(brainNodes) {
        val edges = mutableListOf<Pair<Int, Int>>()
        for (i in brainNodes.indices) {
            val a = brainNodes[i]
            var links = 0
            for (j in i + 1 until brainNodes.size) {
                val b = brainNodes[j]
                val dx = a.x - b.x; val dy = a.y - b.y; val dz = a.z - b.z
                if (sqrt(dx * dx + dy * dy + dz * dz) < 0.44f && links < 3) {
                    edges.add(i to j)
                    links++
                }
            }
        }
        edges
    }

    val dustStars = remember {
        List(56) { i ->
            Triple(
                ((i * 41 + 13) % 100) / 100f,
                ((i * 67 + 7) % 100) / 100f,
                ((i * 23) % 100) / 100f
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "real_chest_scene")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "t"
    )
    val pulseT by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    val isSpeakingOrListening = voiceStatus == VoiceStatus.LISTENING || voiceStatus == VoiceStatus.SPEAKING
    val rawLevel = when (voiceStatus) {
        VoiceStatus.SPEAKING -> (0.28f + speakerLevel * 2.5f).coerceIn(0.2f, 1.2f)
        VoiceStatus.LISTENING -> (0.18f + micLevel * 3.0f).coerceIn(0.14f, 1.1f)
        VoiceStatus.THINKING, VoiceStatus.CONNECTING -> 0.42f
        else -> 0.1f
    }
    val level by animateFloatAsState(
        targetValue = rawLevel,
        animationSpec = spring(stiffness = 140f),
        label = "voice_level"
    )

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.30f

        // 1) Subtle atmospheric cosmic dust (matches chest-home.png starfield)
        for ((sx, sy, sd) in dustStars) {
            val dx = (sx * size.width + sin(t + sd * 6f) * 10f)
            val dy = (sy * size.height * 0.72f + cos(t * 0.7f + sd * 5f) * 8f)
            drawCircle(
                color = palette.p3.copy(alpha = 0.08f + sd * 0.14f),
                radius = 1.1f + sd * 1.3f,
                center = Offset(dx, dy)
            )
        }

        // 2) Soft radial visor nebula glow
        val haloR = size.minDimension * 0.55f * (1f + level * 0.18f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.accent.copy(alpha = 0.22f + level * 0.10f),
                    palette.p2.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = haloR
            ),
            radius = haloR,
            center = Offset(cx, cy)
        )

        if (!isSpeakingOrListening) {
            // 3A) 3D Rotating Firing-Neuron Brain (Standby / Thinking)
            val rotY = t * (if (voiceStatus == VoiceStatus.THINKING || voiceStatus == VoiceStatus.CONNECTING) 2.2f else 1.0f)
            val cosY = cos(rotY); val sinY = sin(rotY)
            val scale = size.minDimension * 0.30f

            val projected = Array(brainNodes.size) { idx ->
                val n = brainNodes[idx]
                val rx = n.x * cosY - n.z * sinY
                val rz = n.x * sinY + n.z * cosY
                val persp = 2.4f / (2.4f - rz * 0.65f)
                Triple(cx + rx * scale * persp, cy + n.y * scale * persp, rz)
            }

            // Synaptic axons + traveling firing sparks
            brainEdges.forEachIndexed { idx, (i, j) ->
                val (x1, y1, z1) = projected[i]
                val (x2, y2, z2) = projected[j]
                val depthAlpha = ((z1 + z2 + 2.2f) / 4.4f).coerceIn(0.08f, 0.36f)
                drawLine(
                    color = palette.p1.copy(alpha = depthAlpha * 0.65f),
                    start = Offset(x1, y1),
                    end = Offset(x2, y2),
                    strokeWidth = 1.0f
                )
                // Periodic electric impulse racing along select axons
                if (idx % 5 == 0) {
                    val f = (pulseT + (idx * 0.17f)) % 1f
                    val px = x1 + (x2 - x1) * f
                    val py = y1 + (y2 - y1) * f
                    drawCircle(
                        color = palette.p3.copy(alpha = 0.85f * (1f - kotlin.math.abs(f - 0.5f) * 1.6f).coerceIn(0f, 1f)),
                        radius = 2.6f,
                        center = Offset(px, py)
                    )
                }
            }

            // Neurons (depth-shaded)
            projected.forEachIndexed { idx, (px, py, pz) ->
                val depth = ((pz + 1.2f) / 2.4f).coerceIn(0.25f, 1f)
                val firing = sin(t * 6f + brainNodes[idx].seed * 20f) > 0.82f
                drawCircle(
                    color = if (firing) palette.p3 else palette.accent.copy(alpha = 0.35f + depth * 0.55f),
                    radius = (if (firing) 3.4f else 2.0f) * (0.7f + depth * 0.5f),
                    center = Offset(px, py)
                )
            }
        } else {
            // 3B) Audio-Reactive Neon Ribbon Wave + Ring (Listening / Speaking — mirrors particles.js)
            val waveWidth = size.width * 0.84f
            val startX = (size.width - waveWidth) / 2f
            val amp = size.minDimension * (0.045f + level * 0.11f)

            for (layer in 0..2) {
                val path = Path()
                val steps = 64
                for (s in 0..steps) {
                    val frac = s.toFloat() / steps
                    val envelope = sin(frac * PI.toFloat()) // tapers cleanly to 0 at edges
                    val x = startX + frac * waveWidth
                    val freq = 3.2f + layer * 1.1f
                    val y = cy + sin(frac * freq * PI.toFloat() + t * (4.5f + layer) + layer * 1.3f) * amp * envelope
                    if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = when (layer) {
                        0 -> palette.accent.copy(alpha = 0.85f)
                        1 -> palette.p3.copy(alpha = 0.45f)
                        else -> palette.p2.copy(alpha = 0.40f)
                    },
                    style = Stroke(width = if (layer == 0) 3.0f else 1.6f, cap = StrokeCap.Round)
                )
            }

            // Subtle pulsing energy ring behind the wave
            drawCircle(
                color = palette.accent.copy(alpha = 0.25f + level * 0.25f),
                radius = size.minDimension * (0.16f + level * 0.08f),
                center = Offset(cx, cy),
                style = Stroke(width = 1.6f)
            )
        }
    }
}
