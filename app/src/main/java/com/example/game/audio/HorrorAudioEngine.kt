package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.model.SoundEvent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Lightweight real-time procedural stereo 3D-attenuated horror audio synthesizer using AudioTrack.
 * Generates hospital ambience, electrical buzz, adaptive chase dissonance, monster breathing, and 18+ SFX
 * with zero external audio asset dependencies.
 */
class HorrorAudioEngine {

    private class Voice(
        val event: SoundEvent,
        val durationSec: Float,
        val pan: Float, // -1 left, +1 right
        val gain: Float,
        var time: Float = 0f,
        var phase: Float = 0f,
    )

    companion object {
        private const val SAMPLE_RATE = 22050
        private const val BUFFER_FRAMES = 512
        private const val MAX_VOICES = 14
        private const val TWO_PI = (PI * 2.0).toFloat()
    }

    private val voiceLock = Any()
    private val voices = ArrayList<Voice>(MAX_VOICES)

    @Volatile private var running = false
    @Volatile private var paused = false
    @Volatile private var masterVol = 0.85f
    @Volatile private var musicVol = 0.75f
    @Volatile private var sfxVol = 0.90f

    @Volatile private var listenerX = 0f
    @Volatile private var listenerZ = 0f
    @Volatile private var listenerYaw = 0f
    @Volatile private var tension = 0f
    @Volatile private var powerOn = false
    @Volatile private var monsterActive = false
    @Volatile private var monsterX = 0f
    @Volatile private var monsterZ = 0f
    @Volatile private var isMenu = true

    private var thread: Thread? = null
    private var rngState = 0x12345678

    fun updateVolumes(master: Float, music: Float, sfx: Float) {
        masterVol = master.coerceIn(0f, 1f)
        musicVol = music.coerceIn(0f, 1f)
        sfxVol = sfx.coerceIn(0f, 1f)
    }

    fun updateSpatialState(
        lx: Float, lz: Float, lyaw: Float,
        currentTension: Float, hasPower: Boolean,
        mActive: Boolean, mx: Float, mz: Float, inMenu: Boolean,
    ) {
        listenerX = lx
        listenerZ = lz
        listenerYaw = lyaw
        tension = currentTension.coerceIn(0f, 1f)
        powerOn = hasPower
        monsterActive = mActive
        monsterX = mx
        monsterZ = mz
        isMenu = inMenu
    }

    fun play(event: SoundEvent, worldX: Float? = null, worldZ: Float? = null, volume: Float = 1f) {
        if (!running || paused) return
        var pan = 0f
        var gain = volume.coerceIn(0f, 1.2f)
        if (worldX != null && worldZ != null) {
            val dx = worldX - listenerX
            val dz = worldZ - listenerZ
            val dist = hypot(dx, dz)
            if (dist > 28f) return
            val atten = 1f / (1f + dist * 0.16f + dist * dist * 0.012f)
            gain *= atten
            if (dist > 0.2f) {
                val rx = cos(listenerYaw)
                val rz = sin(listenerYaw)
                pan = ((dx * rx + dz * rz) / dist).coerceIn(-0.92f, 0.92f)
            }
        }
        val duration = when (event) {
            SoundEvent.FOOTSTEP_TILE, SoundEvent.FOOTSTEP_CONCRETE, SoundEvent.FOOTSTEP_METAL -> 0.11f
            SoundEvent.FOOTSTEP_WET -> 0.15f
            SoundEvent.FLASHLIGHT_CLICK -> 0.055f
            SoundEvent.DOOR_CREAK -> 0.62f
            SoundEvent.DOOR_LOCKED -> 0.22f
            SoundEvent.DOOR_UNLOCK -> 0.28f
            SoundEvent.PICKUP -> 0.26f
            SoundEvent.PAPER -> 0.24f
            SoundEvent.KEYPAD_BEEP -> 0.08f
            SoundEvent.KEYPAD_ERROR -> 0.34f
            SoundEvent.KEYPAD_OK -> 0.42f
            SoundEvent.GENERATOR_START -> 2.1f
            SoundEvent.DRIP -> 0.14f
            SoundEvent.WHISPER -> 1.45f
            SoundEvent.CLANG -> 0.85f
            SoundEvent.SLAM -> 0.55f
            SoundEvent.MONSTER_ROAR -> 1.15f
            SoundEvent.MONSTER_STEP -> 0.18f
            SoundEvent.JUMPSCARE -> 1.25f
            SoundEvent.HURT -> 0.52f
            SoundEvent.ALARM -> 1.4f
            SoundEvent.TAPE_CLICK -> 0.14f
            SoundEvent.HEARTBEAT -> 0.34f
        }
        synchronized(voiceLock) {
            if (voices.size >= MAX_VOICES) voices.removeAt(0)
            voices.add(Voice(event, duration, pan, gain))
        }
    }

    fun start() {
        if (running) {
            paused = false
            return
        }
        running = true
        paused = false
        thread = Thread(::audioLoop, "HorrorAudioThread").apply {
            isDaemon = true
            start()
        }
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    fun release() {
        running = false
        thread?.interrupt()
        thread = null
    }

    private fun nextNoise(): Float {
        var x = rngState
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        rngState = x
        return (x and 0xFFFF) / 32768f - 1f
    }

    private fun audioLoop() {
        val minBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBytes <= 0) return

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build(),
                )
                .setBufferSizeInBytes(max(minBytes, BUFFER_FRAMES * 8))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            return
        }

        val pcm = ShortArray(BUFFER_FRAMES * 2)
        val dt = 1f / SAMPLE_RATE
        var t = 0f
        var lpNoise = 0f

        try {
            track.play()
            while (running) {
                if (paused) {
                    pcm.fill(0)
                    track.write(pcm, 0, pcm.size)
                    Thread.sleep(20)
                    continue
                }
                val mVol = masterVol
                val ambVol = musicVol * mVol
                val fxVol = sfxVol * mVol
                val curTension = if (isMenu) 0.25f else tension
                val humLevel = if (powerOn) 0.032f else 0.011f

                // Compute spatial monster breathing gain & pan
                var breathGain = 0f
                var breathPan = 0f
                if (monsterActive && !isMenu) {
                    val dx = monsterX - listenerX
                    val dz = monsterZ - listenerZ
                    val d = hypot(dx, dz)
                    if (d < 15f) {
                        breathGain = (1f - d / 15f) * 0.16f
                        val rx = cos(listenerYaw)
                        val rz = sin(listenerYaw)
                        if (d > 0.2f) breathPan = ((dx * rx + dz * rz) / d).coerceIn(-0.9f, 0.9f)
                    }
                }

                for (i in 0 until BUFFER_FRAMES) {
                    t += dt
                    val rawN = nextNoise()
                    lpNoise += (rawN - lpNoise) * 0.06f

                    // Dark sub-bass hospital drone (detuned beat)
                    val lfo = 0.65f + 0.35f * sin(t * 0.42f)
                    val drone = (sin(t * TWO_PI * 46f) * 0.55f +
                        sin(t * TWO_PI * 47.4f) * 0.45f +
                        sin(t * TWO_PI * 92.2f) * 0.18f) * 0.11f * lfo

                    // Fluorescent electrical buzz
                    val buzz = (sin(t * TWO_PI * 120f) * 0.6f + sin(t * TWO_PI * 60f) * 0.4f) * humLevel

                    // Adaptive horror chase tension pulse (minor-second & tritone)
                    val chase = if (curTension > 0.32f) {
                        val intensity = (curTension - 0.32f) / 0.68f
                        val pulse = 0.5f + 0.5f * sin(t * TWO_PI * (2.2f + intensity * 2.8f))
                        (sin(t * TWO_PI * 73.4f) + sin(t * TWO_PI * 77.8f) * 0.8f + sin(t * TWO_PI * 103.8f) * 0.5f) *
                            0.065f * intensity * (0.4f + 0.6f * pulse)
                    } else 0f

                    // Cold hallway wind noise
                    val wind = lpNoise * 0.06f * (0.6f + 0.4f * sin(t * 0.31f))

                    var left = (drone + buzz + chase + wind) * ambVol
                    var right = (drone + buzz * 0.9f - chase * 0.85f + wind) * ambVol

                    // 3D Monster ragged breathing
                    if (breathGain > 0.002f) {
                        val inhale = max(0f, sin(t * 2.1f))
                        val rasp = (rawN * 0.45f + sin(t * TWO_PI * 98f) * 0.35f) * inhale * inhale * breathGain * fxVol
                        left += rasp * (1f - max(0f, breathPan))
                        right += rasp * (1f + min(0f, breathPan))
                    }

                    pcm[i * 2] = (left * 32767f).toInt().coerceIn(-32767, 32767).toShort()
                    pcm[i * 2 + 1] = (right * 32767f).toInt().coerceIn(-32767, 32767).toShort()
                }

                // Mix active one-shot voices
                synchronized(voiceLock) {
                    var vi = voices.size - 1
                    while (vi >= 0) {
                        val v = voices[vi]
                        val lGain = (1f - max(0f, v.pan)) * v.gain * fxVol
                        val rGain = (1f + min(0f, v.pan)) * v.gain * fxVol
                        for (i in 0 until BUFFER_FRAMES) {
                            v.time += dt
                            if (v.time >= v.durationSec) break
                            val s = sampleVoice(v, dt)
                            val l = pcm[i * 2] + (s * lGain * 26000f).toInt()
                            val r = pcm[i * 2 + 1] + (s * rGain * 26000f).toInt()
                            pcm[i * 2] = l.coerceIn(-32767, 32767).toShort()
                            pcm[i * 2 + 1] = r.coerceIn(-32767, 32767).toShort()
                        }
                        if (v.time >= v.durationSec) voices.removeAt(vi)
                        vi--
                    }
                }

                track.write(pcm, 0, pcm.size)
            }
        } catch (_: InterruptedException) {
            // Normal shutdown
        } catch (_: Throwable) {
            // Prevent audio driver glitch from crashing game loop
        } finally {
            try {
                track.stop()
            } catch (_: Throwable) {}
            try {
                track.release()
            } catch (_: Throwable) {}
        }
    }

    private fun sampleVoice(v: Voice, dt: Float): Float {
        val u = (v.time / v.durationSec).coerceIn(0f, 1f)
        val env = exp(-u * 6.0f)
        val n = nextNoise()
        return when (v.event) {
            SoundEvent.FOOTSTEP_TILE -> (n * 0.45f + sin(v.time * TWO_PI * 165f) * 0.55f) * exp(-u * 11f) * 0.55f
            SoundEvent.FOOTSTEP_WET -> (n * 0.72f + sin(v.time * TWO_PI * (340f - u * 180f)) * 0.28f) * exp(-u * 8f) * 0.5f
            SoundEvent.FOOTSTEP_CONCRETE -> (n * 0.52f + sin(v.time * TWO_PI * 120f) * 0.48f) * exp(-u * 10f) * 0.6f
            SoundEvent.FOOTSTEP_METAL -> (n * 0.35f + sin(v.time * TWO_PI * 410f) * 0.4f + sin(v.time * TWO_PI * 210f) * 0.3f) * exp(-u * 9f) * 0.55f
            SoundEvent.FLASHLIGHT_CLICK -> (n * 0.6f + sin(v.time * TWO_PI * 1900f) * 0.4f) * (if (u < 0.35f || u in 0.55f..0.78f) 0.7f else 0.05f)
            SoundEvent.DOOR_CREAK -> {
                val freq = 260f + sin(u * 11f) * 65f - u * 90f
                v.phase += freq * dt * TWO_PI
                (sin(v.phase) * 0.55f + sin(v.phase * 2.13f) * 0.25f + n * 0.12f) * sin(u * PI.toFloat()) * 0.42f
            }
            SoundEvent.DOOR_LOCKED -> {
                val hit = if (u < 0.25f || u in 0.5f..0.75f) 1f else 0.05f
                (n * 0.55f + sin(v.time * TWO_PI * 140f) * 0.6f) * hit * 0.55f
            }
            SoundEvent.DOOR_UNLOCK -> (sin(v.time * TWO_PI * 520f) * 0.5f + sin(v.time * TWO_PI * 820f) * 0.3f + n * 0.2f) * env * 0.65f
            SoundEvent.PICKUP -> (sin(v.time * TWO_PI * (520f + u * 260f)) * 0.6f + sin(v.time * TWO_PI * 780f) * 0.3f) * exp(-u * 5f) * 0.5f
            SoundEvent.PAPER -> n * sin(u * PI.toFloat()) * 0.32f
            SoundEvent.KEYPAD_BEEP -> sin(v.time * TWO_PI * 980f) * env * 0.55f
            SoundEvent.KEYPAD_ERROR -> sin(v.time * TWO_PI * 190f) * (if (u < 0.45f || u > 0.55f) 0.65f else 0f)
            SoundEvent.KEYPAD_OK -> {
                val f = if (u < 0.45f) 660f else 990f
                sin(v.time * TWO_PI * f) * exp(-u * 3.2f) * 0.6f
            }
            SoundEvent.GENERATOR_START -> {
                val freq = 36f + u * 92f
                v.phase += freq * dt * TWO_PI
                val attack = min(1f, u * 4f)
                (sin(v.phase) * 0.5f + sin(v.phase * 2f) * 0.28f + n * 0.25f) * attack * (1f - u * 0.35f) * 0.72f
            }
            SoundEvent.DRIP -> {
                val freq = 950f + u * u * 1250f
                v.phase += freq * dt * TWO_PI
                sin(v.phase) * exp(-u * 9f) * 0.45f
            }
            SoundEvent.WHISPER -> n * (0.4f + 0.6f * sin(u * PI.toFloat())) * (0.5f + 0.5f * sin(v.time * 24f)) * 0.34f
            SoundEvent.CLANG -> (sin(v.time * TWO_PI * 318f) * 0.4f + sin(v.time * TWO_PI * 694f) * 0.35f + sin(v.time * TWO_PI * 1120f) * 0.25f + n * 0.4f) * exp(-u * 4.5f) * 0.68f
            SoundEvent.SLAM -> (sin(v.time * TWO_PI * (95f - u * 55f)) * 0.75f + n * 0.65f) * exp(-u * 6.5f) * 0.85f
            SoundEvent.MONSTER_ROAR -> {
                val f = 88f - u * 34f + sin(v.time * 29f) * 14f
                v.phase += f * dt * TWO_PI
                val grit = (sin(v.phase) + sin(v.phase * 1.49f) * 0.6f + n * 0.55f).coerceIn(-1f, 1f)
                grit * sin(u * PI.toFloat()) * 0.78f
            }
            SoundEvent.MONSTER_STEP -> (sin(v.time * TWO_PI * 72f) * 0.75f + n * 0.45f) * exp(-u * 9f) * 0.72f
            SoundEvent.JUMPSCARE -> {
                val screech = sin(v.time * TWO_PI * 622f) * 0.32f +
                    sin(v.time * TWO_PI * 659f) * 0.32f +
                    sin(v.time * TWO_PI * 932f) * 0.25f +
                    sin(v.time * TWO_PI * 110f) * 0.45f +
                    n * 0.45f
                screech.coerceIn(-1f, 1f) * exp(-u * 2.1f) * 0.88f
            }
            SoundEvent.HURT -> (sin(v.time * TWO_PI * 82f) * 0.7f + sin(v.time * TWO_PI * 1850f) * 0.22f + n * 0.5f) * exp(-u * 5f) * 0.82f
            SoundEvent.ALARM -> {
                val f = if (((v.time * 4f).toInt() % 2) == 0) 580f else 440f
                sin(v.time * TWO_PI * f) * (1f - u * 0.3f) * 0.42f
            }
            SoundEvent.TAPE_CLICK -> (n * 0.55f + sin(v.time * TWO_PI * 1100f) * 0.35f) * exp(-u * 14f) * 0.55f
            SoundEvent.HEARTBEAT -> {
                val lub = if (u < 0.35f) sin(v.time * TWO_PI * 58f) * exp(-u * 14f) else 0f
                val dub = if (u in 0.42f..0.85f) sin(v.time * TWO_PI * 48f) * exp(-(u - 0.42f) * 14f) * 0.82f else 0f
                (lub + dub) * 0.92f
            }
        }
    }
}
