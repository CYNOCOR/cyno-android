package com.cynocor.cynobot.ui.chest

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.cynocor.cynobot.data.KnowledgeEntry
import com.cynocor.cynobot.data.ThemeMode
import com.cynocor.cynobot.data.VoiceStatus
import com.cynocor.cynobot.ui.CynoUiState
import com.cynocor.cynobot.ui.CynoViewModel
import com.cynocor.cynobot.ui.theme.LocalCynoPalette
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream

/**
 * Wraps the EXACT PC Chest web UI (cyno/web/chest/index.html + 3D neuron brain.js +
 * WebGL particles.js + all PC touch games.js + runner.js) inside an Android WebView,
 * bridged locally to the standalone Kotlin Gemini Live + WordChain + Knowledge engine.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PcChestWebViewScreen(
    state: CynoUiState,
    vm: CynoViewModel,
    onTapToTalk: () -> Unit,
    onEndSession: () -> Unit,
    onSendText: (String) -> Unit,
    onOpenControl: () -> Unit,
    onToggleFullScreen: () -> Unit
) {
    val palette = LocalCynoPalette.current
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }

    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    // Push live Cynobot state into the PC Chest WebView whenever state updates
    LaunchedEffect(
        pageLoaded,
        state.voiceStatus,
        state.userCaption,
        state.botCaption,
        state.activeCard,
        state.settings.theme,
        state.gamesConfig
    ) {
        if (!pageLoaded) return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        val jsState = buildPcBusStateJson(state)
        wv.evaluateJavascript("window.__cynoReceiveState && window.__cynoReceiveState($jsState);", null)
    }

    // Forward Android toast messages cleanly into the Chest glass toast pill
    LaunchedEffect(pageLoaded, state.toastMessage) {
        if (!pageLoaded) return@LaunchedEffect
        val msg = state.toastMessage ?: return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        wv.evaluateJavascript("window.__cynoToast && window.__cynoToast(${JSONObject.quote(msg)});", null)
    }

    // Push live mic / speaker voice level into WebGL particles
    LaunchedEffect(pageLoaded, state.micLevel, state.speakerLevel, state.voiceStatus) {
        if (!pageLoaded) return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        val level = when (state.voiceStatus) {
            VoiceStatus.SPEAKING -> (state.speakerLevel * 2.4f).coerceIn(0f, 1f)
            VoiceStatus.LISTENING -> (state.micLevel * 2.8f).coerceIn(0f, 1f)
            else -> 0f
        }
        wv.evaluateJavascript("window.__cynoLevel && window.__cynoLevel($level);", null)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg3)
            .then(if (state.settings.fullScreen) Modifier else Modifier.statusBarsPadding().navigationBarsPadding())
            .imePadding()
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.parseColor("#060102"))
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        cacheMode = WebSettings.LOAD_NO_CACHE
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        allowFileAccess = true
                    }
                    webChromeClient = WebChromeClient()

                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun startTalk() {
                                post { onTapToTalk() }
                            }

                            @JavascriptInterface
                            fun stopTalk() {
                                post { onEndSession() }
                            }

                            @JavascriptInterface
                            fun askText(q: String) {
                                post { onSendText(q) }
                            }

                            @JavascriptInterface
                            fun openControl() {
                                post {
                                    if (vm.ui.value.settings.staffPinEnabled) {
                                        pinInput = ""
                                        pinError = false
                                        showPinDialog = true
                                    } else {
                                        onOpenControl()
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun toggleFullScreen() {
                                post { onToggleFullScreen() }
                            }
                        },
                        "CynoAndroid"
                    )

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            pageLoaded = true
                            val initial = buildPcBusStateJson(vm.ui.value)
                            view?.evaluateJavascript("window.__cynoReceiveState && window.__cynoReceiveState($initial);", null)
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val uri = request?.url ?: return null
                            if (uri.host != "cyno.local") return null
                            return serveLocalRequest(ctx, vm, uri)
                        }
                    }

                    loadUrl("https://cyno.local/chest/index.html")
                    webViewRef = this
                }
            },
            onRelease = { wv ->
                wv.destroy()
            }
        )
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

private fun buildPcBusStateJson(state: CynoUiState): String {
    val voiceStatusStr = when (state.voiceStatus) {
        VoiceStatus.STANDBY, VoiceStatus.ERROR -> "OFFLINE"
        VoiceStatus.CONNECTING -> "CONNECTING"
        VoiceStatus.LISTENING, VoiceStatus.THINKING, VoiceStatus.SPEAKING -> "LIVE"
    }
    val expr = when (state.voiceStatus) {
        VoiceStatus.SPEAKING -> "SPEAKING"
        VoiceStatus.THINKING -> "THINKING"
        VoiceStatus.LISTENING -> "LISTENING"
        else -> "IDLE"
    }
    val obj = JSONObject().apply {
        put("voice_status", voiceStatusStr)
        put("expression", expr)
        put("theme", if (state.settings.theme == ThemeMode.BLUE) "BLUE" else "RED")
        put("last_spoken_text", state.botCaption)
        put("user_text", state.userCaption)
        put("wake_status", "OFF")
        put("wake_settings", JSONObject().put("enabled", false))
        put("chest_scene", "auto")
        put("mode", "online")
        put("games_rev", state.gamesConfig.hashCode())
        if (state.activeCard != null) {
            put("card", knowledgeToCardJson(state.activeCard))
        } else {
            put("card", JSONObject.NULL)
        }
    }
    return obj.toString()
}

private fun knowledgeToCardJson(e: KnowledgeEntry): JSONObject = JSONObject().apply {
    put("id", e.id)
    put("title", e.title)
    put("body", e.answer)
    if (e.image.isNotBlank()) put("image", "/media/${e.image}")
    if (e.qrTarget.isNotBlank()) put("link", e.qrTarget)
}

private fun serveLocalRequest(context: Context, vm: CynoViewModel, uri: Uri): WebResourceResponse {
    val path = uri.path.orEmpty()
    val headers = mapOf("Access-Control-Allow-Origin" to "*")

    return try {
        when {
            path.startsWith("/chest/") -> serveAsset(context, "web/chest/${path.removePrefix("/chest/")}", headers)
            path.startsWith("/shared/") -> serveAsset(context, "web/shared/${path.removePrefix("/shared/")}", headers)
            path.startsWith("/media/") -> serveAsset(context, "data/media/${path.removePrefix("/media/")}", headers)

            path.startsWith("/api/card/") -> {
                val id = Uri.decode(path.removePrefix("/api/card/"))
                val entry = vm.ui.value.knowledge.firstOrNull { it.id == id }
                if (entry != null) jsonResponse(knowledgeToCardJson(entry).toString(), headers)
                else jsonResponse("{\"error\":\"Not found\"}", headers, 404)
            }

            path == "/api/qr" -> {
                val data = uri.getQueryParameter("data").orEmpty()
                val svg = generateQrSvg(data)
                WebResourceResponse("image/svg+xml", "UTF-8", 200, "OK", headers, ByteArrayInputStream(svg.toByteArray()))
            }

            path == "/api/games" -> {
                jsonResponse(buildGamesApiJson(context, vm), headers)
            }

            path == "/api/state" -> {
                jsonResponse(buildPcBusStateJson(vm.ui.value), headers)
            }

            path.startsWith("/api/") -> {
                jsonResponse("{\"ok\":true}", headers)
            }

            else -> jsonResponse("{\"error\":\"Not found\"}", headers, 404)
        }
    } catch (e: Exception) {
        jsonResponse("{\"error\":\"${e.message}\"}", headers, 500)
    }
}

private fun serveAsset(context: Context, assetPath: String, headers: Map<String, String>): WebResourceResponse {
    val clean = assetPath.substringBefore("?").trimStart('/')
    val mime = when {
        clean.endsWith(".html", true) -> "text/html"
        clean.endsWith(".js", true) -> "application/javascript"
        clean.endsWith(".css", true) -> "text/css"
        clean.endsWith(".png", true) -> "image/png"
        clean.endsWith(".jpg", true) || clean.endsWith(".jpeg", true) -> "image/jpeg"
        clean.endsWith(".svg", true) -> "image/svg+xml"
        clean.endsWith(".json", true) -> "application/json"
        else -> "application/octet-stream"
    }
    val stream = context.assets.open(clean)
    return WebResourceResponse(mime, "UTF-8", 200, "OK", headers, stream)
}

private fun jsonResponse(json: String, headers: Map<String, String>, status: Int = 200): WebResourceResponse =
    WebResourceResponse("application/json", "UTF-8", status, if (status == 200) "OK" else "Error", headers, ByteArrayInputStream(json.toByteArray()))

private fun buildGamesApiJson(context: Context, vm: CynoViewModel): String {
    val cfg = vm.ui.value.gamesConfig
    val rawContent = JSONObject(context.assets.open("data/game_content.json").bufferedReader().use { it.readText() })

    val gamesArr = JSONArray()
    fun addGame(enabled: Boolean, id: String, title: String, about: String, voice: Boolean = false) {
        if (!enabled) return
        gamesArr.put(JSONObject().apply {
            put("id", id); put("title", title); put("about", about); put("voice", voice)
        })
    }
    addGame(cfg.riddles, "riddles", "Brain Riddles", "Test your wit on fun riddles")
    addGame(cfg.memory, "memory", "Memory Match", "Flip neon pairs in fewest moves")
    addGame(cfg.puzzle, "puzzle", "Picture Puzzle", "Slide 3×3 space & tech tiles")
    addGame(cfg.degree, "degree", "Find Your Degree", "Discover your ideal IIT degree")
    addGame(cfg.runner, "runner", "Cyno Run", "Endless neon arcade runner")

    val puzzles = JSONArray()
    vm.puzzleAssets.forEach { asset ->
        val name = asset.substringAfterLast("/")
        puzzles.put("/media/puzzles/$name")
    }

    return JSONObject().apply {
        put("enabled", cfg.enabled && gamesArr.length() > 0)
        put("games", gamesArr)
        put("time_limit_secs", cfg.timeLimitSecs)
        put("idle_secs", cfg.idleSecs)
        put("sound", true)
        put("riddles", rawContent.optJSONArray("riddles") ?: JSONArray())
        put("degree", rawContent.optJSONObject("degree") ?: JSONObject())
        put("puzzle_images", puzzles)
        put("admissions_link", "https://www.iit.ac.lk/admission/")
        put("best", JSONObject())
        put("lower_is_better", JSONArray().put("memory").put("puzzle"))
        put("ts", System.currentTimeMillis())
    }.toString()
}

private fun generateQrSvg(content: String): String {
    if (content.isBlank()) return "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 1 1'/>"
    val hints = mapOf(EncodeHintType.MARGIN to 2)
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
    val w = matrix.width
    val h = matrix.height
    val sb = StringBuilder()
    sb.append("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 $w $h' shape-rendering='crispEdges'>")
    sb.append("<rect width='$w' height='$h' fill='#fff'/>")
    sb.append("<path fill='#000' d='")
    for (y in 0 until h) {
        for (x in 0 until w) {
            if (matrix[x, y]) sb.append("M${x},${y}h1v1h-1z")
        }
    }
    sb.append("'/></svg>")
    return sb.toString()
}
