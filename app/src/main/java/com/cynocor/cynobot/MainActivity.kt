package com.cynocor.cynobot

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.cynocor.cynobot.ui.AppScreen
import com.cynocor.cynobot.ui.CynoViewModel
import com.cynocor.cynobot.ui.chest.ChestScreen
import com.cynocor.cynobot.ui.control.ControlScreen
import com.cynocor.cynobot.ui.games.GamesHubScreen
import com.cynocor.cynobot.ui.theme.CynobotTheme
import com.cynocor.cynobot.ui.theme.EaseOutQuint

class MainActivity : ComponentActivity() {

    private val vm: CynoViewModel by viewModels()
    private var pendingMicAction: (() -> Unit)? = null

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingMicAction?.invoke()
        } else {
            vm.showToast("Microphone permission is needed to talk to Cynobot")
        }
        pendingMicAction = null
    }

    private fun runWithMicPermission(action: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            action()
        } else {
            pendingMicAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            val state by vm.ui.collectAsState()

            // Switch system bar contrast & immersive full-screen mode cleanly
            LaunchedEffect(state.screen, state.settings.fullScreen) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (state.settings.fullScreen && state.screen != AppScreen.CONTROL) {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
                if (state.screen == AppScreen.CONTROL) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                }
            }

            CynobotTheme(mode = state.settings.theme) {
                // Handle Android Back button cleanly across Games & Control
                BackHandler(enabled = state.screen != AppScreen.CHEST) {
                    when {
                        state.screen == AppScreen.GAMES && state.activeGameId != null -> vm.openGame(null)
                        else -> vm.openScreen(AppScreen.CHEST)
                    }
                }

                AnimatedContent(
                    targetState = state.screen,
                    transitionSpec = {
                        (fadeIn(tween(240, easing = EaseOutQuint)) +
                            scaleIn(initialScale = 0.985f, animationSpec = tween(260, easing = EaseOutQuint)))
                            .togetherWith(fadeOut(tween(160)))
                    },
                    label = "screen_transition"
                ) { screen ->
                    when (screen) {
                        AppScreen.CHEST -> ChestScreen(
                            state = state,
                            onTapToTalk = { runWithMicPermission { vm.startVoiceSession() } },
                            onEndSession = { vm.stopVoiceSession() },
                            onToggleMute = { vm.toggleMute() },
                            onSendText = { q -> runWithMicPermission { vm.sendTextQuestion(q) } },
                            onQuickCard = { id -> vm.showQuickCard(id) },
                            onDismissCard = { vm.dismissCard() },
                            onOpenGames = { vm.openScreen(AppScreen.GAMES) },
                            onOpenControl = { vm.openScreen(AppScreen.CONTROL) },
                            onToggleTheme = { vm.toggleTheme() },
                            onToggleFullScreen = { vm.updateSettings { it.copy(fullScreen = !it.fullScreen) } }
                        )

                        AppScreen.GAMES -> GamesHubScreen(
                            state = state,
                            vm = vm,
                            onBackToChest = { vm.openScreen(AppScreen.CHEST) }
                        )

                        AppScreen.CONTROL -> ControlScreen(
                            state = state,
                            vm = vm,
                            onRequestMicAndStartVoice = {
                                runWithMicPermission {
                                    vm.openScreen(AppScreen.CHEST)
                                    vm.startVoiceSession()
                                }
                            },
                            onRequestMicAndMonitor = { enable ->
                                if (enable) {
                                    runWithMicPermission { vm.setMicMonitor(true) }
                                } else {
                                    vm.setMicMonitor(false)
                                }
                            },
                            onBackToChest = { vm.openScreen(AppScreen.CHEST) }
                        )
                    }
                }
            }
        }
    }
}
