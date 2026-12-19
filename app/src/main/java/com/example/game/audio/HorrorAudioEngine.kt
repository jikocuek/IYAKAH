package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.R
import com.example.game.model.SoundEvent
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Hybrid horror audio engine:
 * 1. Adaptive looping BGM via MediaPlayer (Kevin MacLeod CC BY 4.0 tracks in res/raw)
 *    with smooth crossfading across menu, ambient exploration, chase tension, and trailer,
 *    plus automatic volume ducking on jumpscares.
 * 2. Low-latency SoundPool one-shots for randomized layered jumpscare shrieks, stingers, and whispers.
 * 3. Real-time procedural stereo 3D-attenuated AudioTrack synthesizer for footsteps, door creaks,
 *    electrical buzz, monster breathing, heartbeat, and fallback SFX.
 */
class HorrorAudioEngine(context: Context? = null) {

    private val appContext: Context? = context?.applicationContext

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
    private val mediaLock = Any()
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
    @Volatile private var isTrailer = false
    @Volatile private var musicActive = false
    @Volatile private var duckUntilNs = 0L

    private var thread: Thread? = null
    private var rngState = 0x12345678
    private val sfxRng = Random(System.nanoTime())

    // MediaPlayer adaptive tracks
    private var mpMenu: MediaPlayer? = null
    private var mpAmbient: MediaPlayer? = null
    private var mpChase: MediaPlayer? = null
    private var mpTrailer: MediaPlayer? = null
    private var mpTrailerVo: MediaPlayer? = null
    private var volMenu = 0f
    private var volAmbient = 0f
    private var volChase = 0f
    private var volTrailer = 0f
    private var volTrailerVo = 0f
    private var wasTrailer = false
    private var trailerBgmDone = false
    private var trailerVoDone = false
    private var lastMixUpdateNs = 0L

    // SoundPool layered horror & real foley SFX (Kenney CC0 + custom jumpscares)
    private var soundPool: SoundPool? = null
    private val loadedSamples = HashSet<Int>()
    private val jumpscareIds = IntArray(3)
    private val stepTileIds = IntArray(3)
    private val stepConcreteIds = IntArray(3)
    private val stepWetIds = IntArray(2)
    private val stepMetalIds = IntArray(2)
    private val doorOpenIds = IntArray(2)
    private var doorCreakId = 0
    private var doorSlamId = 0
    private var doorLockedId = 0
    private var doorUnlockId = 0
    private var flashlightId = 0
    private var flashlightOffId = 0
    @Volatile private var flashlightNextOff = false
    private var tapeClickId = 0
    private var paperId = 0
    private var pickupId = 0
    private var keypadBeepId = 0
    private var keypadErrorId = 0
    private var keypadOkId = 0
    private var clangId = 0
    private var hurtId = 0
    private var generatorStartId = 0
    private var monsterStepId = 0
    private var stingerId = 0
    private var whisperId = 0
    private var lastJumpscareIdx = -1
    private var lastStepIdx = -1
    private var lastDoorIdx = -1

    fun updateVolumes(master: Float, music: Float, sfx: Float) {
        masterVol = master.coerceIn(0f, 1f)
        musicVol = music.coerceIn(0f, 1f)
        sfxVol = sfx.coerceIn(0f, 1f)
    }

    fun updateSpatialState(
        lx: Float, lz: Float, lyaw: Float,
        currentTension: Float, hasPower: Boolean,
        mActive: Boolean, mx: Float, mz: Float,
        inMenu: Boolean,
        inTrailer: Boolean = false,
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
        isTrailer = inTrailer

        val now = System.nanoTime()
        if (now - lastMixUpdateNs >= 65_000_000L) {
            val dt = ((now - lastMixUpdateNs).coerceIn(16_000_000L, 250_000_000L)) / 1_000_000_000f
            lastMixUpdateNs = now
            updateMusicMix(dt)
        }
    }

    fun restartTrailerMusic() {
        synchronized(mediaLock) {
            try {
                trailerBgmDone = false
                trailerVoDone = false
                val bgmVol = (masterVol * musicVol * 0.36f).coerceIn(0f, 1f)
                val voVol = (masterVol * sfxVol).coerceIn(0f, 1f)
                mpTrailer?.let { mp ->
                    mp.seekTo(0)
                    mp.setVolume(bgmVol, bgmVol)
                    if (!mp.isPlaying && !paused && bgmVol > 0.01f) mp.start()
                    volTrailer = bgmVol
                }
                mpTrailerVo?.let { mp ->
                    mp.seekTo(0)
                    mp.setVolume(voVol, voVol)
                    if (!mp.isPlaying && !paused && voVol > 0.01f) mp.start()
                    volTrailerVo = voVol
                }
            } catch (_: Throwable) {}
        }
    }

    fun play(event: SoundEvent, worldX: Float? = null, worldZ: Float? = null, volume: Float = 1f) {
        if (!running || paused) return
        var pan = 0f
        var gain = volume.coerceIn(0f, 1.25f)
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

        // Trigger real CC0 SoundPool samples with stereo panning & natural pitch variation
        val fxVol = (sfxVol * masterVol).coerceIn(0f, 1f)
        val lSp = ((1f - max(0f, pan)) * gain * fxVol).coerceIn(0f, 1f)
        val rSp = ((1f + min(0f, pan)) * gain * fxVol).coerceIn(0f, 1f)

        fun playSample(id: Int, volMul: Float = 1f, minRate: Float = 0.94f, maxRate: Float = 1.06f, priority: Int = 1, minVol: Float = 0f): Boolean {
            if (!isSampleReady(id)) return false
            val rate = minRate + sfxRng.nextFloat() * (maxRate - minRate)
            val lv = max(minVol, (lSp * volMul).coerceIn(0f, 1f))
            val rv = max(minVol, (rSp * volMul).coerceIn(0f, 1f))
            return try {
                soundPool?.play(id, lv, rv, priority, 0, rate)
                true
            } catch (_: Throwable) {
                false
            }
        }

        fun pickVariant(ids: IntArray, lastRef: Int, updateLast: (Int) -> Unit): Int {
            val ready = synchronized(mediaLock) {
                ids.indices.mapNotNull { idx ->
                    val id = ids[idx]
                    if (id != 0 && loadedSamples.contains(id)) idx to id else null
                }
            }
            if (ready.isEmpty()) return 0
            val filtered = if (ready.size > 1) ready.filter { it.first != lastRef } else ready
            val chosen = filtered[sfxRng.nextInt(filtered.size)]
            updateLast(chosen.first)
            return chosen.second
        }

        when (event) {
            SoundEvent.JUMPSCARE -> {
                duckUntilNs = System.nanoTime() + 1_850_000_000L
                val picked = pickJumpscareSample()
                if (picked != 0) playSample(picked, 1f, 0.94f, 1.08f, priority = 3, minVol = 0.35f)
            }
            SoundEvent.STINGER -> {
                duckUntilNs = System.nanoTime() + 900_000_000L
                if (playSample(stingerId, 1f, 0.92f, 1.10f, priority = 2)) return
            }
            SoundEvent.WHISPER -> {
                if (playSample(whisperId, 0.95f, 0.88f, 1.10f, priority = 1)) return
            }
            SoundEvent.FOOTSTEP_TILE -> {
                val id = pickVariant(stepTileIds, lastStepIdx) { lastStepIdx = it }
                if (id != 0 && playSample(id, 0.92f, 0.91f, 1.09f)) return
            }
            SoundEvent.FOOTSTEP_CONCRETE -> {
                val id = pickVariant(stepConcreteIds, lastStepIdx) { lastStepIdx = it }
                if (id != 0 && playSample(id, 0.98f, 0.90f, 1.06f)) return
            }
            SoundEvent.FOOTSTEP_WET -> {
                val id = pickVariant(stepWetIds, lastStepIdx) { lastStepIdx = it }
                if (id != 0 && playSample(id, 0.95f, 0.92f, 1.12f)) return
            }
            SoundEvent.FOOTSTEP_METAL -> {
                val id = pickVariant(stepMetalIds, lastStepIdx) { lastStepIdx = it }
                if (id != 0 && playSample(id, 0.78f, 0.94f, 1.10f)) return
            }
            SoundEvent.MONSTER_STEP -> {
                if (playSample(monsterStepId, 1.15f, 0.82f, 0.96f, priority = 2)) return
            }
            SoundEvent.DOOR_CREAK -> {
                val openId = pickVariant(doorOpenIds, lastDoorIdx) { lastDoorIdx = it }
                val playedOpen = openId != 0 && playSample(openId, 1.0f, 0.88f, 1.04f, priority = 2)
                val playedCreak = sfxRng.nextFloat() < 0.72f && playSample(doorCreakId, 0.62f, 0.86f, 1.05f, priority = 1)
                if (playedOpen || playedCreak) return
            }
            SoundEvent.SLAM -> {
                if (playSample(doorSlamId, 1.15f, 0.85f, 1.02f, priority = 2)) return
            }
            SoundEvent.DOOR_LOCKED -> {
                if (playSample(doorLockedId, 1.0f, 0.92f, 1.08f, priority = 2)) return
            }
            SoundEvent.DOOR_UNLOCK -> {
                if (playSample(doorUnlockId, 1.0f, 0.95f, 1.06f, priority = 2)) return
            }
            SoundEvent.FLASHLIGHT_CLICK -> {
                val clickId = if (flashlightNextOff && isSampleReady(flashlightOffId)) flashlightOffId else flashlightId
                flashlightNextOff = !flashlightNextOff
                if (playSample(clickId, 1.08f, 0.98f, 1.03f, priority = 2)) return
            }
            SoundEvent.TAPE_CLICK -> {
                if (playSample(tapeClickId, 1.02f, 0.97f, 1.03f, priority = 1)) return
            }
            SoundEvent.PAPER -> {
                if (playSample(paperId, 1.0f, 0.92f, 1.08f, priority = 1)) return
            }
            SoundEvent.PICKUP -> {
                if (playSample(pickupId, 1.0f, 0.94f, 1.08f, priority = 2)) return
            }
            SoundEvent.KEYPAD_BEEP -> {
                if (playSample(keypadBeepId, 0.82f, 0.96f, 1.06f, priority = 1)) return
            }
            SoundEvent.KEYPAD_ERROR -> {
                if (playSample(keypadErrorId, 0.95f, 0.96f, 1.02f, priority = 2)) return
            }
            SoundEvent.KEYPAD_OK -> {
                if (playSample(keypadOkId, 0.95f, 0.98f, 1.04f, priority = 2)) return
            }
            SoundEvent.CLANG -> {
                if (playSample(clangId, 1.05f, 0.86f, 1.06f, priority = 2)) return
            }
            SoundEvent.HURT -> {
                if (playSample(hurtId, 1.1f, 0.88f, 1.02f, priority = 3)) return
            }
            SoundEvent.GENERATOR_START -> {
                if (playSample(generatorStartId, 1.0f, 0.88f, 0.96f, priority = 2)) return
            }
            else -> Unit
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
            SoundEvent.JUMPSCARE -> 1.15f
            SoundEvent.STINGER -> 0.72f
            SoundEvent.HURT -> 0.52f
            SoundEvent.ALARM -> 1.4f
            SoundEvent.TAPE_CLICK -> 0.14f
            SoundEvent.HEARTBEAT -> 0.34f
        }
        synchronized(voiceLock) {
            if (voices.size >= MAX_VOICES) voices.removeAt(0)
            voices.add(Voice(event, duration, pan, if (event == SoundEvent.JUMPSCARE && pickReadyCount() > 0) gain * 0.42f else gain))
        }
    }

    private fun isSampleReady(id: Int): Boolean = id != 0 && synchronized(mediaLock) { loadedSamples.contains(id) }

    private fun pickReadyCount(): Int = synchronized(mediaLock) { jumpscareIds.count { it != 0 && loadedSamples.contains(it) } }

    private fun pickJumpscareSample(): Int {
        synchronized(mediaLock) {
            val ready = jumpscareIds.indices.mapNotNull { idx ->
                val id = jumpscareIds[idx]
                if (id != 0 && loadedSamples.contains(id)) idx to id else null
            }
            if (ready.isEmpty()) return 0
            val filtered = if (ready.size > 1) ready.filter { it.first != lastJumpscareIdx } else ready
            val chosen = filtered[sfxRng.nextInt(filtered.size)]
            lastJumpscareIdx = chosen.first
            return chosen.second
        }
    }

    fun start() {
        if (running) {
            setPaused(false)
            return
        }
        running = true
        paused = false
        initMediaPlayersAsync()
        thread = Thread(::audioLoop, "HorrorAudioThread").apply {
            isDaemon = true
            start()
        }
    }

    private fun initMediaPlayersAsync() {
        val ctx = appContext ?: return
        Thread({
            synchronized(mediaLock) {
                if (!running) return@synchronized
                try {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()

                    fun createTrack(resId: Int, looping: Boolean): MediaPlayer? {
                        val mp = MediaPlayer()
                        return try {
                            mp.setAudioAttributes(attrs)
                            mp.setOnErrorListener { _, _, _ -> true }
                            ctx.resources.openRawResourceFd(resId).use { afd ->
                                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            }
                            mp.isLooping = looping
                            mp.setVolume(0f, 0f)
                            mp.prepare()
                            mp
                        } catch (_: Throwable) {
                            try { mp.release() } catch (_: Throwable) {}
                            null
                        }
                    }

                    mpMenu = createTrack(R.raw.bgm_menu, looping = true)
                    mpAmbient = createTrack(R.raw.bgm_ambient, looping = true)
                    mpChase = createTrack(R.raw.bgm_chase, looping = true)
                    mpTrailer = createTrack(R.raw.bgm_trailer, looping = false)?.apply {
                        setOnCompletionListener { synchronized(mediaLock) { trailerBgmDone = true } }
                    }
                    mpTrailerVo = createTrack(R.raw.vo_trailer, looping = false)?.apply {
                        setOnCompletionListener { synchronized(mediaLock) { trailerVoDone = true } }
                    }
                    musicActive = (mpMenu != null || mpAmbient != null)

                    val sfxAttrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val sp = SoundPool.Builder()
                        .setMaxStreams(12)
                        .setAudioAttributes(sfxAttrs)
                        .build()
                    sp.setOnLoadCompleteListener { _, sampleId, status ->
                        if (status == 0) {
                            synchronized(mediaLock) { loadedSamples.add(sampleId) }
                        }
                    }
                    jumpscareIds[0] = sp.load(ctx, R.raw.sfx_jumpscare_1, 1)
                    jumpscareIds[1] = sp.load(ctx, R.raw.sfx_jumpscare_2, 1)
                    jumpscareIds[2] = sp.load(ctx, R.raw.sfx_jumpscare_3, 1)
                    stingerId = sp.load(ctx, R.raw.sfx_stinger, 1)
                    whisperId = sp.load(ctx, R.raw.sfx_whisper, 1)

                    stepTileIds[0] = sp.load(ctx, R.raw.sfx_step_tile_1, 1)
                    stepTileIds[1] = sp.load(ctx, R.raw.sfx_step_tile_2, 1)
                    stepTileIds[2] = sp.load(ctx, R.raw.sfx_step_tile_3, 1)
                    stepConcreteIds[0] = sp.load(ctx, R.raw.sfx_step_concrete_1, 1)
                    stepConcreteIds[1] = sp.load(ctx, R.raw.sfx_step_concrete_2, 1)
                    stepConcreteIds[2] = sp.load(ctx, R.raw.sfx_step_concrete_3, 1)
                    stepWetIds[0] = sp.load(ctx, R.raw.sfx_step_wet_1, 1)
                    stepWetIds[1] = sp.load(ctx, R.raw.sfx_step_wet_2, 1)
                    stepMetalIds[0] = sp.load(ctx, R.raw.sfx_step_metal_1, 1)
                    stepMetalIds[1] = sp.load(ctx, R.raw.sfx_step_metal_2, 1)
                    monsterStepId = sp.load(ctx, R.raw.sfx_monster_step, 1)

                    doorOpenIds[0] = sp.load(ctx, R.raw.sfx_door_open_1, 1)
                    doorOpenIds[1] = sp.load(ctx, R.raw.sfx_door_open_2, 1)
                    doorCreakId = sp.load(ctx, R.raw.sfx_door_creak, 1)
                    doorSlamId = sp.load(ctx, R.raw.sfx_door_slam, 1)
                    doorLockedId = sp.load(ctx, R.raw.sfx_door_locked, 1)
                    doorUnlockId = sp.load(ctx, R.raw.sfx_door_unlock, 1)

                    flashlightId = sp.load(ctx, R.raw.sfx_flashlight, 1)
                    flashlightOffId = sp.load(ctx, R.raw.sfx_flashlight_off, 1)
                    tapeClickId = sp.load(ctx, R.raw.sfx_tape_click, 1)
                    paperId = sp.load(ctx, R.raw.sfx_paper, 1)
                    pickupId = sp.load(ctx, R.raw.sfx_pickup, 1)
                    keypadBeepId = sp.load(ctx, R.raw.sfx_keypad_beep, 1)
                    keypadErrorId = sp.load(ctx, R.raw.sfx_keypad_error, 1)
                    keypadOkId = sp.load(ctx, R.raw.sfx_keypad_ok, 1)
                    clangId = sp.load(ctx, R.raw.sfx_clang, 1)
                    hurtId = sp.load(ctx, R.raw.sfx_hurt, 1)
                    generatorStartId = sp.load(ctx, R.raw.sfx_generator_start, 1)
                    soundPool = sp

                    lastMixUpdateNs = System.nanoTime()
                    if (!paused) updateMusicMix(0.1f)
                } catch (_: Throwable) {
                    musicActive = false
                }
            }
        }, "HorrorMediaInit").apply {
            isDaemon = true
            start()
        }
    }

    private fun updateMusicMix(dt: Float) {
        if (!running || paused) return
        synchronized(mediaLock) {
            val duck = if (System.nanoTime() < duckUntilNs) 0.22f else 1.0f
            val base = (masterVol * musicVol * duck * 0.72f).coerceIn(0f, 1f)
            val t = tension.coerceIn(0f, 1f)

            val tgtMenu: Float
            val tgtAmb: Float
            val tgtChase: Float
            val tgtTrl: Float
            val tgtTrlVo: Float

            when {
                isTrailer -> {
                    tgtMenu = 0f
                    tgtAmb = 0f
                    tgtChase = 0f
                    // Keep trailer music subtle beneath the voiceover so every whispered line is crisp
                    tgtTrl = base * 0.48f
                    tgtTrlVo = (masterVol * sfxVol).coerceIn(0f, 1f)
                }
                isMenu -> {
                    tgtMenu = base; tgtAmb = 0f; tgtChase = 0f; tgtTrl = 0f; tgtTrlVo = 0f
                }
                else -> {
                    val chaseMix = ((t - 0.30f) / 0.55f).coerceIn(0f, 1f)
                    tgtMenu = 0f
                    tgtAmb = base * (0.92f - chaseMix * 0.52f)
                    tgtChase = base * chaseMix * 1.12f
                    tgtTrl = 0f
                    tgtTrlVo = 0f
                }
            }

            if (isTrailer && !wasTrailer) {
                trailerBgmDone = false
                trailerVoDone = false
                try { mpTrailer?.seekTo(0) } catch (_: Throwable) {}
                try { mpTrailerVo?.seekTo(0) } catch (_: Throwable) {}
                volTrailerVo = tgtTrlVo
            } else if (!isTrailer && wasTrailer) {
                trailerBgmDone = false
                trailerVoDone = false
                try {
                    mpTrailer?.pause()
                    mpTrailer?.seekTo(0)
                } catch (_: Throwable) {}
                try {
                    mpTrailerVo?.pause()
                    mpTrailerVo?.seekTo(0)
                } catch (_: Throwable) {}
                volTrailer = 0f
                volTrailerVo = 0f
            }
            wasTrailer = isTrailer

            val rate = (dt * 2.2f).coerceIn(0.04f, 1f)
            volMenu += (tgtMenu - volMenu) * rate
            volAmbient += (tgtAmb - volAmbient) * rate
            volChase += (tgtChase - volChase) * rate
            volTrailer += (tgtTrl - volTrailer) * (rate * 1.5f).coerceAtMost(1f)
            volTrailerVo = tgtTrlVo

            applyTrackVolume(mpMenu, volMenu)
            applyTrackVolume(mpAmbient, volAmbient)
            applyTrackVolume(mpChase, volChase)
            applyTrackVolume(mpTrailer, if (trailerBgmDone) 0f else volTrailer)
            applyTrackVolume(mpTrailerVo, if (trailerVoDone) 0f else volTrailerVo)
        }
    }

    private fun applyTrackVolume(mp: MediaPlayer?, vol: Float) {
        if (mp == null) return
        try {
            val v = vol.coerceIn(0f, 1f)
            if (v > 0.01f) {
                mp.setVolume(v, v)
                if (!mp.isPlaying) mp.start()
            } else {
                mp.setVolume(0f, 0f)
                if (mp.isPlaying) mp.pause()
            }
        } catch (_: Throwable) {}
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
        synchronized(mediaLock) {
            listOf(mpMenu, mpAmbient, mpChase, mpTrailer, mpTrailerVo).forEach { mp ->
                try {
                    if (isPaused && mp?.isPlaying == true) mp.pause()
                } catch (_: Throwable) {}
            }
            if (isPaused) {
                try { soundPool?.autoPause() } catch (_: Throwable) {}
            } else {
                try { soundPool?.autoResume() } catch (_: Throwable) {}
                updateMusicMix(0.1f)
            }
        }
    }

    fun release() {
        running = false
        thread?.interrupt()
        thread = null
        synchronized(mediaLock) {
            listOf(mpMenu, mpAmbient, mpChase, mpTrailer, mpTrailerVo).forEach { mp ->
                try { mp?.stop() } catch (_: Throwable) {}
                try { mp?.release() } catch (_: Throwable) {}
            }
            mpMenu = null; mpAmbient = null; mpChase = null; mpTrailer = null; mpTrailerVo = null
            try { soundPool?.release() } catch (_: Throwable) {}
            soundPool = null
            loadedSamples.clear()
            musicActive = false
        }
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
                // Musik dijaga tetap hidup: mix diperbarui dari thread audio juga, bukan hanya dari renderer
                run {
                    val now = System.nanoTime()
                    if (now - lastMixUpdateNs >= 65_000_000L) {
                        val mdt = ((now - lastMixUpdateNs).coerceIn(16_000_000L, 250_000_000L)) / 1_000_000_000f
                        lastMixUpdateNs = now
                        updateMusicMix(mdt)
                    }
                }
                val mVol = masterVol
                // Gently lower synthetic drone when real orchestral BGM tracks are active so they blend cleanly
                val droneScale = if (musicActive) 0.24f else 1.0f
                val ambVol = musicVol * mVol * (if (isTrailer && musicActive) 0.08f else 1f)
                val fxVol = sfxVol * mVol
                val curTension = if (isMenu) 0.18f else tension
                val humLevel = if (powerOn) 0.024f else 0.008f

                var breathGain = 0f
                var breathPan = 0f
                if (monsterActive && !isMenu && !isTrailer) {
                    val dx = monsterX - listenerX
                    val dz = monsterZ - listenerZ
                    val d = hypot(dx, dz)
                    if (d < 16f) {
                        breathGain = (1f - d / 16f) * 0.18f
                        val rx = cos(listenerYaw)
                        val rz = sin(listenerYaw)
                        if (d > 0.2f) breathPan = ((dx * rx + dz * rz) / d).coerceIn(-0.9f, 0.9f)
                    }
                }

                for (i in 0 until BUFFER_FRAMES) {
                    t += dt
                    val rawN = nextNoise()
                    lpNoise += (rawN - lpNoise) * 0.06f

                    val lfo = 0.65f + 0.35f * sin(t * 0.42f)
                    val drone = (sin(t * TWO_PI * 46f) * 0.55f +
                        sin(t * TWO_PI * 47.4f) * 0.45f +
                        sin(t * TWO_PI * 92.2f) * 0.18f) * 0.10f * lfo * droneScale

                    val buzz = (sin(t * TWO_PI * 120f) * 0.6f + sin(t * TWO_PI * 60f) * 0.4f) * humLevel
                    val chase = if (curTension > 0.32f) {
                        val intensity = (curTension - 0.32f) / 0.68f
                        val pulse = 0.5f + 0.5f * sin(t * TWO_PI * (2.2f + intensity * 2.8f))
                        (sin(t * TWO_PI * 73.4f) + sin(t * TWO_PI * 77.8f) * 0.8f) *
                            0.055f * intensity * (0.4f + 0.6f * pulse) * droneScale
                    } else 0f

                    val wind = lpNoise * 0.05f * (0.6f + 0.4f * sin(t * 0.31f)) * (if (musicActive) 0.55f else 1f)

                    var left = (drone + buzz + chase + wind) * ambVol
                    var right = (drone + buzz * 0.9f - chase * 0.85f + wind) * ambVol

                    if (breathGain > 0.002f) {
                        val inhale = max(0f, sin(t * 2.1f))
                        val rasp = (rawN * 0.48f + sin(t * TWO_PI * 98f) * 0.32f) * inhale * inhale * breathGain * fxVol
                        left += rasp * (1f - max(0f, breathPan))
                        right += rasp * (1f + min(0f, breathPan))
                    }

                    pcm[i * 2] = (left * 32767f).toInt().coerceIn(-32767, 32767).toShort()
                    pcm[i * 2 + 1] = (right * 32767f).toInt().coerceIn(-32767, 32767).toShort()
                }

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
            try { track.stop() } catch (_: Throwable) {}
            try { track.release() } catch (_: Throwable) {}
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
                val sub = sin(v.time * TWO_PI * (120f * exp(-u * 3.5f) + 34f)) * 0.55f
                val screech = sin(v.time * TWO_PI * 622f) * 0.25f + sin(v.time * TWO_PI * 932f) * 0.20f + n * 0.35f
                (sub + screech).coerceIn(-1f, 1f) * exp(-u * 2.3f) * 0.88f
            }
            SoundEvent.STINGER -> {
                val stab = sin(v.time * TWO_PI * 311f) * 0.35f + sin(v.time * TWO_PI * 622f) * 0.30f +
                    sin(v.time * TWO_PI * 659f) * 0.28f + sin(v.time * TWO_PI * 68f) * 0.55f
                abs(stab).coerceAtMost(1f) * (if (stab < 0f) -1f else 1f) * exp(-u * 4.2f) * 0.82f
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
