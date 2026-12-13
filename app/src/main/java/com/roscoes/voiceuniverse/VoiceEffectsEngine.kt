package com.roscoes.voiceuniverse

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.PlaybackParams
import kotlin.math.pow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class VoicePreset(val title: String, val description: String, val mode: Int) {
    NATURAL("Natural", "Clean microphone monitor", 0),
    DEEP_NARRATOR("Deep Narrator", "Warm low-end and darker tone", 1),
    BRIGHT_POP("Bright Pop", "Clear, bright, energetic tone", 2),
    ROBOT("Classic Robot", "Metallic ring-modulated voice", 3),
    ALIEN("Alien Radio", "Wavering synthetic modulation", 4),
    RADIO("Vintage Radio", "Narrow-band, gritty radio sound", 5),
    MONSTER("Monster", "Heavy saturation and dark tone", 6),
    GLITCH("Digital Glitch", "Crushed, stuttering digital texture", 7),
    SOUTHERN_STORYTELLER("Southern Storyteller", "Warm, rounded conversational tone", 8),
    GRAVEL_MC("Gravel MC", "Raspy, saturated low-mid tone", 9),
    SMOOTH_CROONER("Smooth Crooner", "Soft, rounded vocal tone", 10),
    HYPE_HOST("Hype Host", "Forward, punchy announcer sound", 11),
    CARTOON_SPARK("Cartoon Spark", "Bouncy, bright character effect", 12),
    DARK_VILLAIN("Dark Villain", "Low, shadowy cinematic tone", 13),
    VINTAGE_SOUL("Vintage Soul", "Soft saturation and warm body", 14),
    CLUB_DJ("Club DJ", "Compressed, present radio voice", 15),
    STAGE_WHISPER("Stage Whisper", "Soft, intimate filtered voice", 16),
    TELEPHONE("Telephone", "Classic narrow telephone band", 17),
    JIGSAW("Jigsaw Horror", "Deep, eerie, vintage intercom distortion", 18)
}

/**
 * Local real-time microphone monitor. Processed samples are played to the selected
 * Android output (headphones recommended). This is not the cellular call uplink.
 */
class VoiceEffectsEngine {
    @Volatile private var running = false
    private var worker: Thread? = null
    private var recorder: AudioRecord? = null
    private var player: AudioTrack? = null

    fun start(preset: VoicePreset, pitchSemitones: Int = 0, onStatus: (String) -> Unit) {
        if (running) stop()
        val minIn = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val minOut = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minIn <= 0 || minOut <= 0) {
            onStatus("This device does not support the required 16 kHz audio format.")
            return
        }
        try {
            val input = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minIn * 2, FRAME * 4)
            )
            val output = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(maxOf(minOut * 2, FRAME * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            if (input.state != AudioRecord.STATE_INITIALIZED || output.state != AudioTrack.STATE_INITIALIZED) {
                input.release(); output.release()
                onStatus("Audio input/output could not initialize.")
                return
            }
            recorder = input
            player = output
            val pitchRatio = 2.0.pow(pitchSemitones.coerceIn(-12, 12) / 12.0).toFloat()
            output.playbackParams = PlaybackParams().setSpeed(1.0f).setPitch(pitchRatio)
            running = true
            input.startRecording()
            output.play()
            worker = Thread({ process(preset) }, "VoiceUniverseDSP").apply { isDaemon = true; start() }
            onStatus("LIVE PREVIEW ON • " + preset.title + " • " + pitchSemitones + " semitones • headphones recommended")
        } catch (t: Throwable) {
            stop()
            onStatus("AUDIO START FAILED: ${t.message}")
        }
    }

    private fun process(preset: VoicePreset) {
        val input = ShortArray(FRAME)
        val output = ShortArray(FRAME)
        var phase = 0.0
        var low = 0.0
        var previous = 0.0
        var frameNo = 0
        try {
            while (running) {
                val count = recorder?.read(input, 0, input.size) ?: break
                if (count <= 0) continue
                for (i in 0 until count) {
                    val x = input[i].toDouble() / 32768.0
                    val y = when (preset) {
                        VoicePreset.NATURAL -> x
                        VoicePreset.DEEP_NARRATOR -> {
                            low += 0.12 * (x - low)
                            (0.78 * x + 0.5 * low).coerceIn(-1.0, 1.0)
                        }
                        VoicePreset.BRIGHT_POP -> {
                            val high = x - previous
                            previous = x
                            (0.72 * x + 0.9 * high).coerceIn(-1.0, 1.0)
                        }
                        VoicePreset.ROBOT -> {
                            val carrier = sin(phase)
                            phase = (phase + 2.0 * PI * 65.0 / RATE) % (2.0 * PI)
                            x * (0.18 + 0.82 * carrier)
                        }
                        VoicePreset.ALIEN -> {
                            val carrier = sin(phase)
                            phase = (phase + 2.0 * PI * 8.0 / RATE) % (2.0 * PI)
                            x * (0.35 + 0.65 * carrier)
                        }
                        VoicePreset.RADIO -> {
                            val hp = x - previous + 0.92 * low
                            previous = x
                            low = hp
                            (hp * 2.2).coerceIn(-0.72, 0.72)
                        }
                        VoicePreset.MONSTER -> {
                            low += 0.08 * (x - low)
                            val v = (x * 3.8 + low * 1.5).coerceIn(-1.4, 1.4)
                            (v / (1.0 + abs(v) * 0.8)).coerceIn(-1.0, 1.0)
                        }
                        VoicePreset.GLITCH -> {
                            if (i % 4 == 0) previous = x
                            if ((frameNo % 7) == 0) 0.0 else previous * 1.6
                        }
                        VoicePreset.SOUTHERN_STORYTELLER -> {
                            low += 0.16 * (x - low)
                            (0.82 * x + 0.28 * low).coerceIn(-1.0, 1.0)
                        }
                        VoicePreset.GRAVEL_MC -> {
                            val v = x * 2.6
                            (v / (1.0 + abs(v))).coerceIn(-1.0, 1.0)
                        }
                        VoicePreset.SMOOTH_CROONER -> {
                            low += 0.07 * (x - low)
                            (0.68 * x + 0.45 * low).coerceIn(-1.0, 1.0)
                        }
                        VoicePreset.HYPE_HOST -> {
                            val v = x * 1.8
                            (v / (1.0 + abs(v) * 0.55)).coerceIn(-1.0, 1.0)
                        }
                        VoicePreset.CARTOON_SPARK -> {
                            val carrier = sin(phase)
                            phase = (phase + 2.0 * PI * 11.0 / RATE) % (2.0 * PI)
                            (x * (0.78 + 0.22 * carrier)).coerceIn(-1.0, 1.0)
                        }
                        VoicePreset.DARK_VILLAIN -> {
                            low += 0.045 * (x - low)
                            (0.48 * x + 0.72 * low).coerceIn(-1.0, 1.0)
                        }
                        VoicePreset.VINTAGE_SOUL -> {
                            val v = x * 1.35
                            (v / (1.0 + abs(v) * 0.42)).coerceIn(-1.0, 1.0)
                        }
                        VoicePreset.CLUB_DJ -> {
                            val v = x * 2.1
                            (v / (1.0 + abs(v) * 0.7)).coerceIn(-1.0, 1.0)
                        }
                        VoicePreset.STAGE_WHISPER -> (x * 0.52).coerceIn(-1.0, 1.0)
                        VoicePreset.TELEPHONE -> {
                            val hp = x - previous + 0.9 * low
                            previous = x
                            low = hp
                            (hp * 1.6).coerceIn(-0.85, 0.85)
                        }
                        VoicePreset.JIGSAW -> {
                            low += 0.035 * (x - low)
                            val carrier = sin(phase)
                            phase = (phase + 2.0 * PI * 42.0 / RATE) % (2.0 * PI)
                            val dark = (0.42 * x + 1.1 * low)
                            (dark * (0.42 + 0.58 * carrier)).coerceIn(-1.0, 1.0)
                        }
                    }
                    output[i] = (y * 30000.0).toInt().coerceIn(-32768, 32767).toShort()
                }
                player?.write(output, 0, count)
                frameNo++
            }
        } catch (_: Throwable) {
            // Stop and release below.
        } finally {
            releaseAudio()
        }
    }

    fun stop() {
        running = false
        runCatching { recorder?.stop() }
        runCatching { player?.pause() }
        runCatching { player?.flush() }
        releaseAudio()
    }

    private fun releaseAudio() {
        runCatching { recorder?.release() }
        runCatching { player?.release() }
        recorder = null
        player = null
        worker = null
    }

    companion object {
        private const val RATE = 16000
        private const val FRAME = 320
    }
}
