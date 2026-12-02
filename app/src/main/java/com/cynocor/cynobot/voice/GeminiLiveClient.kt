package com.cynocor.cynobot.voice

import android.util.Base64
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Direct WebSocket client for Google Gemini Live API (BidiGenerateContent).
 * Streams 16kHz PCM audio in, receives 24kHz HD audio + live input/output transcriptions out.
 */
class GeminiLiveClient(
    private val onSetupComplete: () -> Unit,
    private val onAudioChunk: (ByteArray) -> Unit,
    private val onUserTranscript: (String) -> Unit,
    private val onBotTranscript: (String) -> Unit,
    private val onTurnComplete: () -> Unit,
    private val onInterrupted: () -> Unit,
    private val onQuotaError: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onClosed: (String) -> Unit
) {
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private val isReady = AtomicBoolean(false)
    private val closingIntentionally = AtomicBoolean(false)

    fun connect(
        apiKey: String,
        model: String,
        voiceName: String,
        systemInstruction: String,
        crowdVad: Boolean
    ) {
        disconnect()
        closingIntentionally.set(false)
        isReady.set(false)

        val cleanModel = if (model.startsWith("models/")) model else "models/$model"
        val url = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=$apiKey"
        val request = Request.Builder().url(url).build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                val setupMsg = buildSetupPayload(cleanModel, voiceName, systemInstruction, crowdVad)
                ws.send(setupMsg)
            }

            override fun onMessage(ws: WebSocket, text: String) {
                handleServerJson(text)
            }

            override fun onMessage(ws: WebSocket, bytes: ByteString) {
                handleServerJson(bytes.utf8())
            }

            override fun onClosing(ws: WebSocket, code: Int, reason: String) {
                ws.close(code, reason)
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                isReady.set(false)
                if (!closingIntentionally.get()) {
                    if (reason.contains("quota", true) || reason.contains("429") || reason.contains("RESOURCE_EXHAUSTED", true)) {
                        onQuotaError(reason.ifBlank { "Quota exceeded (code $code)" })
                    } else {
                        onClosed(reason.ifBlank { "Connection closed (code $code)" })
                    }
                }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                isReady.set(false)
                if (closingIntentionally.get()) return
                val code = response?.code ?: 0
                val msg = t.message ?: response?.message ?: "Network error"
                if (code == 429 || msg.contains("429") || msg.contains("quota", true) || msg.contains("RESOURCE_EXHAUSTED", true)) {
                    onQuotaError("Quota exceeded ($code): $msg")
                } else {
                    onError("Connection failed ($code): $msg")
                }
            }
        })
    }

    fun sendPcmAudio(pcm16k: ByteArray) {
        val ws = webSocket ?: return
        if (!isReady.get()) return
        val b64 = Base64.encodeToString(pcm16k, Base64.NO_WRAP)
        val payload = JSONObject().put(
            "realtimeInput",
            JSONObject().put(
                "audio",
                JSONObject()
                    .put("mimeType", "audio/pcm;rate=16000")
                    .put("data", b64)
            )
        )
        ws.send(payload.toString())
    }

    fun sendTextPrompt(text: String) {
        val ws = webSocket ?: return
        if (!isReady.get()) return
        val payload = JSONObject().put(
            "clientContent",
            JSONObject()
                .put(
                    "turns",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", text)))
                    )
                )
                .put("turnComplete", true)
        )
        ws.send(payload.toString())
    }

    fun disconnect() {
        closingIntentionally.set(true)
        isReady.set(false)
        try {
            webSocket?.close(1000, "Session ended")
        } catch (_: Exception) {}
        webSocket = null
    }

    private fun buildSetupPayload(
        model: String,
        voiceName: String,
        systemInstruction: String,
        crowdVad: Boolean
    ): String {
        val generationConfig = JSONObject()
            .put("responseModalities", JSONArray().put("AUDIO"))
            .put(
                "speechConfig",
                JSONObject().put(
                    "voiceConfig",
                    JSONObject().put(
                        "prebuiltVoiceConfig",
                        JSONObject().put("voiceName", voiceName)
                    )
                )
            )

        val setup = JSONObject()
            .put("model", model)
            .put("generationConfig", generationConfig)
            .put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstruction))
                )
            )
            .put("inputAudioTranscription", JSONObject())
            .put("outputAudioTranscription", JSONObject())

        if (crowdVad) {
            setup.put(
                "realtimeInputConfig",
                JSONObject().put(
                    "automaticActivityDetection",
                    JSONObject()
                        .put("startOfSpeechSensitivity", "START_SENSITIVITY_LOW")
                        .put("endOfSpeechSensitivity", "END_SENSITIVITY_HIGH")
                        .put("prefixPaddingMs", 200)
                        .put("silenceDurationMs", 600)
                )
            )
        }

        return JSONObject().put("setup", setup).toString()
    }

    private fun handleServerJson(raw: String) {
        val obj = try {
            JSONObject(raw)
        } catch (_: Exception) {
            return
        }

        if (obj.has("setupComplete")) {
            isReady.set(true)
            onSetupComplete()
            return
        }

        val serverContent = obj.optJSONObject("serverContent") ?: return

        if (serverContent.optBoolean("interrupted", false)) {
            onInterrupted()
        }

        val inputTrans = serverContent.optJSONObject("inputTranscription")?.optString("text").orEmpty()
        if (inputTrans.isNotEmpty()) {
            onUserTranscript(inputTrans)
        }

        val outputTrans = serverContent.optJSONObject("outputTranscription")?.optString("text").orEmpty()
        if (outputTrans.isNotEmpty()) {
            onBotTranscript(outputTrans)
        }

        val modelTurn = serverContent.optJSONObject("modelTurn")
        val parts = modelTurn?.optJSONArray("parts")
        if (parts != null) {
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                val inlineData = part.optJSONObject("inlineData")
                if (inlineData != null) {
                    val mime = inlineData.optString("mimeType", "")
                    val data = inlineData.optString("data", "")
                    if (mime.startsWith("audio/pcm") && data.isNotEmpty()) {
                        val pcm = Base64.decode(data, Base64.DEFAULT)
                        onAudioChunk(pcm)
                    }
                }
            }
        }

        if (serverContent.optBoolean("turnComplete", false)) {
            onTurnComplete()
        }
    }
}
