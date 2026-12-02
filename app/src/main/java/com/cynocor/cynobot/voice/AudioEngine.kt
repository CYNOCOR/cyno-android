package com.cynocor.cynobot.voice

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * Full-duplex Android audio engine for Cynobot:
 * - Captures 16 kHz 16-bit mono PCM with hardware AEC + NoiseSuppressor
 * - Computes live RMS level + enforces Crowd Noise Gate & optional Half-Duplex
 * - Plays back 24 kHz 16-bit mono PCM from Gemini Live HD Audio
 */
class AudioEngine(
    private val scope: CoroutineScope,
    private val onMicLevel: (Float) -> Unit,
    private val onSpeakerLevel: (Float) -> Unit
) {
    companion object {
        const val CAPTURE_RATE = 16000
        const val PLAYBACK_RATE = 24000
        private const val CHUNK_SAMPLES = 1600 // 100 ms at 16 kHz
    }

    private var recordJob: Job? = null
    private var playJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var aec: AcousticEchoCanceler? = null
    private var ns: NoiseSuppressor? = null

    private val playbackQueue = LinkedBlockingQueue<ByteArray>(200)
    private val isRecording = AtomicBoolean(false)
    private val isPlaying = AtomicBoolean(false)

    @Volatile var rmsGate: Float = 0.015f
    @Volatile var halfDuplex: Boolean = true
    @Volatile var muted: Boolean = false
    @Volatile var botSpeaking: Boolean = false

    @SuppressLint("MissingPermission")
    fun startCapture(onPcmChunk: ((ByteArray) -> Unit)? = null) {
        stopCapture()
        val minBuf = AudioRecord.getMinBufferSize(
            CAPTURE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(CHUNK_SAMPLES * 4)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            CAPTURE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 2
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return
        }

        if (AcousticEchoCanceler.isAvailable()) {
            aec = AcousticEchoCanceler.create(recorder.audioSessionId)?.apply { enabled = true }
        }
        if (NoiseSuppressor.isAvailable()) {
            ns = NoiseSuppressor.create(recorder.audioSessionId)?.apply { enabled = true }
        }

        audioRecord = recorder
        isRecording.set(true)
        recorder.startRecording()

        recordJob = scope.launch(Dispatchers.IO) {
            val shortBuf = ShortArray(CHUNK_SAMPLES)
            var gateHoldFrames = 0
            while (isActive && isRecording.get()) {
                val read = recorder.read(shortBuf, 0, shortBuf.size)
                if (read <= 0) continue

                val rms = computeRms(shortBuf, read)
                onMicLevel(rms)

                if (onPcmChunk == null || muted) continue
                if (halfDuplex && botSpeaking) continue

                // Proximity RMS gate with 400ms hang-time so word endings aren't clipped
                if (rms >= rmsGate) {
                    gateHoldFrames = 4
                } else if (gateHoldFrames > 0) {
                    gateHoldFrames--
                }

                if (rmsGate <= 0.001f || gateHoldFrames > 0) {
                    val bytes = ByteArray(read * 2)
                    ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(shortBuf, 0, read)
                    onPcmChunk(bytes)
                }
            }
        }
    }

    fun stopCapture() {
        isRecording.set(false)
        recordJob?.cancel()
        recordJob = null
        try {
            aec?.release()
            ns?.release()
        } catch (_: Exception) {}
        aec = null
        ns = null
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (_: Exception) {}
        audioRecord = null
        onMicLevel(0f)
    }

    fun startPlayback() {
        stopPlayback()
        val minBuf = AudioTrack.getMinBufferSize(
            PLAYBACK_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4800)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(PLAYBACK_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(minBuf * 3)
            .build()

        audioTrack = track
        isPlaying.set(true)
        track.play()

        playJob = scope.launch(Dispatchers.IO) {
            while (isActive && isPlaying.get()) {
                val chunk = try {
                    playbackQueue.take()
                } catch (_: InterruptedException) {
                    break
                }
                if (!isPlaying.get()) break
                val rms = computeRmsBytes(chunk)
                onSpeakerLevel(rms)
                try {
                    track.write(chunk, 0, chunk.size)
                } catch (_: Exception) {}
                if (playbackQueue.isEmpty()) {
                    onSpeakerLevel(0f)
                }
            }
        }
    }

    fun enqueueAudio(pcm24k: ByteArray) {
        if (isPlaying.get()) {
            playbackQueue.offer(pcm24k)
        }
    }

    fun flushPlayback() {
        playbackQueue.clear()
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.play()
        } catch (_: Exception) {}
        onSpeakerLevel(0f)
    }

    fun stopPlayback() {
        isPlaying.set(false)
        playbackQueue.clear()
        playJob?.cancel()
        playJob = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {}
        audioTrack = null
        onSpeakerLevel(0f)
    }

    fun releaseAll() {
        stopCapture()
        stopPlayback()
    }

    private fun computeRms(samples: ShortArray, count: Int): Float {
        var sum = 0.0
        for (i in 0 until count) {
            val v = samples[i] / 32768.0
            sum += v * v
        }
        return sqrt(sum / count.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
    }

    private fun computeRmsBytes(bytes: ByteArray): Float {
        val count = bytes.size / 2
        if (count == 0) return 0f
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var sum = 0.0
        for (i in 0 until count) {
            val v = bb.short / 32768.0
            sum += v * v
        }
        return sqrt(sum / count).toFloat().coerceIn(0f, 1f)
    }
}
