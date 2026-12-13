package com.roscoes.voiceuniverse

import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Process
import kotlin.math.PI
import kotlin.math.sin

/**
 * Runs inside Shizuku's shell-UID UserService process.
 *
 * The call-uplink API is hidden/SystemApi and requires CALL_AUDIO_INTERCEPTION.
 * The shell identity may hold the permission, but the OEM audio HAL must also
 * implement a working telephony injection route. Creating an AudioTrack is not
 * proof that audio reaches the remote caller.
 */
class CallAudioUserService(private val context: Context) : ICallAudioService.Stub() {
    @Volatile private var running = false
    @Volatile private var worker: Thread? = null
    private var recorder: AudioRecord? = null
    private var injectionTrack: AudioTrack? = null

    override fun probeCallRoute(): String {
        return try {
            val uid = Process.myUid()
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val mode = audio.mode
            val pstn = if (mode == AudioManager.MODE_IN_CALL || mode == 5) {
                runCatching {
                    AudioManager::class.java.getMethod("isPstnCallAudioInterceptable")
                        .invoke(audio) as Boolean
                }.getOrElse { false }
            } else false

            val modeName = when (mode) {
                AudioManager.MODE_IN_CALL -> "CELLULAR_IN_CALL"
                AudioManager.MODE_IN_COMMUNICATION -> "VOIP_IN_COMMUNICATION"
                5 -> "CALL_REDIRECT"
                6 -> "VOIP_REDIRECT"
                else -> "NO_ACTIVE_CALL (mode=$mode)"
            }
            "SHELL_UID=$uid; AUDIO_MODE=$modeName; PSTN_INTERCEPTABLE=$pstn; " +
                "NEXT=attempt uplink track creation during an active call"
        } catch (t: Throwable) {
            "PROBE_ERROR: ${t.javaClass.simpleName}: ${t.message}"
        }
    }

    override fun startLiveEffect(effectMode: Int): String {
        if (running) return "LIVE AUDIO ALREADY RUNNING"
        return try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            val mode = audio.mode
            if (mode != AudioManager.MODE_IN_CALL &&
                mode != AudioManager.MODE_IN_COMMUNICATION &&
                mode != 5 && mode != 6) {
                return "NO ACTIVE CALL ROUTE. Start a call first, then retry."
            }

            val create = AudioManager::class.java.getMethod(
                "getCallUplinkInjectionAudioTrack", AudioFormat::class.java
            )
            val track = create.invoke(audio, format) as AudioTrack
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return "HAL REJECTED CALL UPLINK TRACK"
            }

            val min = AudioRecord.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            if (min <= 0) {
                track.release()
                return "MICROPHONE FORMAT NOT SUPPORTED ($min)"
            }
            val mic = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(min * 2, FRAME_SAMPLES * 4)
            )
            if (mic.state != AudioRecord.STATE_INITIALIZED) {
                track.release()
                mic.release()
                return "SHELL PROCESS COULD NOT OPEN MICROPHONE"
            }

            injectionTrack = track
            recorder = mic
            track.play()
            mic.startRecording()
            running = true
            worker = Thread({ pump(effectMode) }, "VoiceUniverseCallAudio").apply {
                isDaemon = true
                start()
            }
            "PIPE STARTED: mic capture + call-uplink track created. " +
                "REMOTE HEARING IS NOT VERIFIED; confirm with a consenting test caller."
        } catch (t: Throwable) {
            stopLiveEffect()
            "ROUTE FAILED: ${t.javaClass.simpleName}: ${t.message}"
        }
    }

    private fun pump(effectMode: Int) {
        val input = ShortArray(FRAME_SAMPLES)
        val output = ByteArray(FRAME_SAMPLES * 2)
        var phase = 0.0
        try {
            while (running) {
                val count = recorder?.read(input, 0, input.size) ?: break
                if (count <= 0) continue
                for (i in 0 until count) {
                    val raw = input[i].toDouble()
                    // Mode 1 is a lightweight robotic/ring-mod voice effect.
                    val processed = if (effectMode == 1) {
                        val carrier = sin(phase)
                        phase += 2.0 * PI * ROBOT_HZ / SAMPLE_RATE
                        if (phase >= 2.0 * PI) phase -= 2.0 * PI
                        raw * (0.35 + 0.65 * carrier)
                    } else raw
                    val sample = processed.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    output[i * 2] = (sample.toInt() and 0xff).toByte()
                    output[i * 2 + 1] = ((sample.toInt() shr 8) and 0xff).toByte()
                }
                injectionTrack?.write(output, 0, count * 2, AudioTrack.WRITE_BLOCKING)
            }
        } catch (_: Throwable) {
            // The UI's stop/probe action reports state; never crash the phone process.
        } finally {
            stopLiveEffect()
        }
    }

    override fun stopLiveEffect() {
        running = false
        runCatching { recorder?.stop() }
        runCatching { injectionTrack?.pause() }
        runCatching { injectionTrack?.flush() }
        runCatching { injectionTrack?.release() }
        runCatching { recorder?.release() }
        injectionTrack = null
        recorder = null
        worker = null
    }

    companion object {
        private const val SAMPLE_RATE = 16000
        private const val FRAME_SAMPLES = 320
        private const val ROBOT_HZ = 72.0
    }
}
