package com.cynocor.cynobot

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.cynocor.cynobot.ui.AppScreen
import com.cynocor.cynobot.ui.CynoViewModel
import com.cynocor.cynobot.ui.chest.ChestScreen
import com.cynocor.cynobot.ui.control.ControlScreen
import com.cynocor.cynobot.ui.games.GamesHubScreen
import com.cynocor.cynobot.ui.theme.CynobotTheme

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
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            val state by vm.ui.collectAsState()

            CynobotTheme(mode = state.settings.theme) {
                when (state.screen) {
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
                        onToggleTheme = { vm.toggleTheme() }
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
