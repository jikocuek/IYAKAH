package com.example.game.render

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.game.audio.HorrorAudioEngine
import com.example.game.engine.GameSimulation
import com.example.game.model.GameScreen
import com.example.game.model.MonsterState
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class HospitalRenderer(
    context: Context,
    private val simulation: GameSimulation,
    private val audioEngine: HorrorAudioEngine,
    private val onHudTick: () -> Unit,
    private val onFpsUpdate: (Int, Float) -> Unit = { _, _ -> },
) : GLSurfaceView.Renderer {

    private val resources = context.applicationContext.resources
    private val assets = context.applicationContext.assets

    @Volatile var settings: GameSettings = GameSettings()

    private val textures = ProceduralTextures()
    private var staticBatches: List<StaticBatch> = emptyList()
    @Volatile private var pendingBatches: List<StaticBatch>? = null
    @Volatile private var pendingBitmaps: List<PreparedTexture>? = null
    private val uploadTexQueue = ArrayList<PreparedTexture>()
    @Volatile private var sceneGen = 0
    private var shadersStage = 0
    private var texturesReady = false
    private var sceneReady = false
    private var warmupFrames = 0

    // Shader programs & uniform/attribute locations
    private var litProg = 0
    private var aPos = 0; private var aNorm = 0; private var aUv = 0; private var aCol = 0
    private var uMvp = 0; private var uTex = 0; private var uCamPos = 0
    private var uAmbient = 0; private var uFogColor = 0; private var uFogDensity = 0
    private var uBrightness = 0; private var uShininess = 0; private var uSpec = 0
    private var uWetness = 0; private var uEmissive = 0; private var uAlphaCutoff = 0
    private var uAlphaMul = 0; private var uGhostMode = 0; private var uRimBoost = 0
    private var uFlashPos = 0; private var uFlashDir = 0; private var uFlashColor = 0
    private var uFlashInt = 0; private var uFlashInner = 0; private var uFlashOuter = 0
    private var uLightCount = 0; private var uLightPosRad = 0; private var uLightColInt = 0

    private var partProg = 0
    private var paPos = 0; private var paPhase = 0
    private var puMvp = 0; private var puCam = 0; private var puTime = 0; private var puVh = 0
    private var puFlashPos = 0; private var puFlashDir = 0; private var puFlashInt = 0
    private var puFlashOuter = 0; private var puBright = 0
    private var particleBuffer: FloatBuffer? = null
    private val maxParticles = 160

    // Matrices & scratch buffers (zero per-frame allocations)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val particleModelMatrix = FloatArray(16)
    private val particleMvpMatrix = FloatArray(16)
    private val lightPosRadArr = FloatArray(8 * 4)
    private val lightColIntArr = FloatArray(8 * 4)
    private val topLightIdx = IntArray(8)
    private val topLightScore = FloatArray(8)
    private val topLightInt = FloatArray(8)

    // Dynamic reusable builders
    private val dynDoorOpen = MeshBuilder(4096)
    private val dynDoorLocked = MeshBuilder(4096)
    private val dynMetal = MeshBuilder(4096)
    private val dynEmissive = MeshBuilder(4096)
    private val dynShadow = MeshBuilder(2048)
    private val dynGhostIdle = MeshBuilder(4096)
    private val dynGhostLunge = MeshBuilder(4096)
    private val dynPhantom = MeshBuilder(4096)
    private var fbDoorOpen: FloatBuffer? = null
    private var fbDoorLocked: FloatBuffer? = null
    private var fbMetal: FloatBuffer? = null
    private var fbEmissive: FloatBuffer? = null
    private var fbShadow: FloatBuffer? = null
    private var fbGhostIdle: FloatBuffer? = null
    private var fbGhostLunge: FloatBuffer? = null
    private var fbPhantom: FloatBuffer? = null

    private var viewportWidth = 1280
    private var viewportHeight = 720
    private var currentFov = 68f
    private var appliedFov = -1f
    private var lastFrameNs = 0L
    private var hudAccumSec = 0f

    // Real-time FPS / frame-time telemetry
    private var fpsAccumNs = 0L
    private var fpsFrames = 0
    private var smoothedFps = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.012f, 0.018f, 0.020f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glFrontFace(GLES20.GL_CCW)

        // Defer shader compilation, bitmap decoding, and geometry prep out of onSurfaceCreated
        // so the SurfaceView presents its first frame immediately and never triggers SurfaceSyncGroup timeout.
        litProg = 0
        partProg = 0
        shadersStage = 0
        releaseStaticVbos()
        textures.release()
        recycleQueuedBitmaps()
        pendingBatches = null
        texturesReady = false
        sceneReady = false
        warmupFrames = 0
        val gen = ++sceneGen
        Thread({
            val preppedBitmaps = try {
                textures.prepareAllBitmaps(resources, assets)
            } catch (_: Throwable) {
                emptyList()
            }
            if (sceneGen == gen) {
                pendingBitmaps = preppedBitmaps
            } else {
                for (item in preppedBitmaps) {
                    if (!item.bitmap.isRecycled) item.bitmap.recycle()
                }
            }
            try {
                val objModels = ObjLoader.loadHospitalModels(assets)
                val built = HospitalGeometry.buildStaticBatches(simulation.map, objModels)
                if (sceneGen == gen) {
                    pendingBatches = built
                }
            } catch (_: Throwable) {
                if (sceneGen == gen) {
                    pendingBatches = HospitalGeometry.buildStaticBatches(simulation.map, emptyMap())
                }
            }
        }, "HospitalScenePreload").apply {
            isDaemon = true
            start()
        }
        lastFrameNs = System.nanoTime()
        fpsAccumNs = 0L
        fpsFrames = 0
        smoothedFps = 0f
    }

    private fun compileLitShader() {
        litProg = HospitalShaders.compileProgram(HospitalShaders.LIT_VERTEX, HospitalShaders.LIT_FRAGMENT)
        aPos = GLES20.glGetAttribLocation(litProg, "aPosition")
        aNorm = GLES20.glGetAttribLocation(litProg, "aNormal")
        aUv = GLES20.glGetAttribLocation(litProg, "aTexCoord")
        aCol = GLES20.glGetAttribLocation(litProg, "aColor")
        uMvp = GLES20.glGetUniformLocation(litProg, "uMVPMatrix")
        uTex = GLES20.glGetUniformLocation(litProg, "uTexture")
        uCamPos = GLES20.glGetUniformLocation(litProg, "uCamPos")
        uAmbient = GLES20.glGetUniformLocation(litProg, "uAmbientColor")
        uFogColor = GLES20.glGetUniformLocation(litProg, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(litProg, "uFogDensity")
        uBrightness = GLES20.glGetUniformLocation(litProg, "uBrightness")
        uShininess = GLES20.glGetUniformLocation(litProg, "uShininess")
        uSpec = GLES20.glGetUniformLocation(litProg, "uSpecStrength")
        uWetness = GLES20.glGetUniformLocation(litProg, "uWetness")
        uEmissive = GLES20.glGetUniformLocation(litProg, "uEmissive")
        uAlphaCutoff = GLES20.glGetUniformLocation(litProg, "uAlphaCutoff")
        uAlphaMul = GLES20.glGetUniformLocation(litProg, "uAlphaMul")
        uGhostMode = GLES20.glGetUniformLocation(litProg, "uGhostMode")
        uRimBoost = GLES20.glGetUniformLocation(litProg, "uRimBoost")
        uFlashPos = GLES20.glGetUniformLocation(litProg, "uFlashPos")
        uFlashDir = GLES20.glGetUniformLocation(litProg, "uFlashDir")
        uFlashColor = GLES20.glGetUniformLocation(litProg, "uFlashColor")
        uFlashInt = GLES20.glGetUniformLocation(litProg, "uFlashIntensity")
        uFlashInner = GLES20.glGetUniformLocation(litProg, "uFlashInnerCos")
        uFlashOuter = GLES20.glGetUniformLocation(litProg, "uFlashOuterCos")
        uLightCount = GLES20.glGetUniformLocation(litProg, "uLightCount")
        uLightPosRad = GLES20.glGetUniformLocation(litProg, "uLightPosRad")
        uLightColInt = GLES20.glGetUniformLocation(litProg, "uLightColorInt")
    }

    private fun compileParticleShader() {
        partProg = HospitalShaders.compileProgram(HospitalShaders.PARTICLE_VERTEX, HospitalShaders.PARTICLE_FRAGMENT)
        paPos = GLES20.glGetAttribLocation(partProg, "aPosition")
        paPhase = GLES20.glGetAttribLocation(partProg, "aPhase")
        puMvp = GLES20.glGetUniformLocation(partProg, "uMVPMatrix")
        puCam = GLES20.glGetUniformLocation(partProg, "uCamPos")
        puTime = GLES20.glGetUniformLocation(partProg, "uTime")
        puVh = GLES20.glGetUniformLocation(partProg, "uViewportHeight")
        puFlashPos = GLES20.glGetUniformLocation(partProg, "uFlashPos")
        puFlashDir = GLES20.glGetUniformLocation(partProg, "uFlashDir")
        puFlashInt = GLES20.glGetUniformLocation(partProg, "uFlashIntensity")
        puFlashOuter = GLES20.glGetUniformLocation(partProg, "uFlashOuterCos")
        puBright = GLES20.glGetUniformLocation(partProg, "uBrightness")
        buildDustParticles()
    }

    private fun recycleQueuedBitmaps() {
        pendingBitmaps?.let { list ->
            for (item in list) if (!item.bitmap.isRecycled) item.bitmap.recycle()
        }
        pendingBitmaps = null
        for (item in uploadTexQueue) if (!item.bitmap.isRecycled) item.bitmap.recycle()
        uploadTexQueue.clear()
    }

    private fun releaseStaticVbos() {
        val ids = staticBatches.mapNotNull { b -> b.mesh.vboId.takeIf { it != 0 } }.toIntArray()
        if (ids.isNotEmpty()) {
            GLES20.glDeleteBuffers(ids.size, ids, 0)
        }
        for (b in staticBatches) b.mesh.vboId = 0
    }

    private fun uploadStaticVbos() {
        if (staticBatches.isEmpty()) return
        val ids = IntArray(staticBatches.size)
        GLES20.glGenBuffers(ids.size, ids, 0)
        for (i in staticBatches.indices) {
            val mesh = staticBatches[i].mesh
            val vbo = ids[i]
            if (vbo != 0) {
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
                mesh.buffer.position(0)
                GLES20.glBufferData(
                    GLES20.GL_ARRAY_BUFFER,
                    mesh.vertexCount * STRIDE_BYTES,
                    mesh.buffer,
                    GLES20.GL_STATIC_DRAW,
                )
                mesh.vboId = vbo
            }
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun buildDustParticles() {
        val rng = Random(4242)
        val arr = FloatArray(maxParticles * 4)
        for (i in 0 until maxParticles) {
            arr[i * 4] = (rng.nextFloat() - 0.5f) * 20f
            arr[i * 4 + 1] = 0.25f + rng.nextFloat() * 2.65f
            arr[i * 4 + 2] = (rng.nextFloat() - 0.5f) * 20f
            arr[i * 4 + 3] = rng.nextFloat()
        }
        particleBuffer = ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(arr)
            position(0)
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = max(1, width)
        viewportHeight = max(1, height)
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
        appliedFov = -1f
        updateProjection()
    }

    private fun updateProjection() {
        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        if (abs(currentFov - appliedFov) > 0.04f) {
            Matrix.perspectiveM(projMatrix, 0, currentFov, aspect, 0.12f, 44f)
            appliedFov = currentFov
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val rawDeltaNs = if (lastFrameNs == 0L) 16_666_667L else (now - lastFrameNs).coerceIn(1_000_000L, 1_000_000_000L)
        lastFrameNs = now
        val dt = (rawDeltaNs / 1_000_000_000f).coerceIn(0f, 0.05f)

        // Update real-time FPS telemetry at ~4 Hz without impacting GL performance
        fpsAccumNs += rawDeltaNs
        fpsFrames++
        if (fpsAccumNs >= 250_000_000L) {
            val instFps = fpsFrames * 1_000_000_000f / fpsAccumNs
            val avgMs = (fpsAccumNs.toFloat() / fpsFrames) / 1_000_000f
            smoothedFps = if (smoothedFps <= 0f) instFps else smoothedFps * 0.45f + instFps * 0.55f
            fpsAccumNs = 0L
            fpsFrames = 0
            onFpsUpdate(smoothedFps.toInt().coerceIn(1, 240), avgMs)
        }

        // Present initial dark clear frames immediately so SurfaceSyncGroup never times out (1000ms limit),
        // then stagger shader compilation and amortized texture uploads across subsequent frames.
        if (!sceneReady) {
            GLES20.glClearColor(0.012f, 0.018f, 0.020f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            warmupFrames++
            if (warmupFrames <= 3) return

            if (shadersStage == 0) {
                compileLitShader()
                shadersStage = 1
                return
            }
            if (shadersStage == 1) {
                compileParticleShader()
                shadersStage = 2
                return
            }

            if (!texturesReady) {
                if (uploadTexQueue.isEmpty()) {
                    val prepared = pendingBitmaps ?: return
                    pendingBitmaps = null
                    uploadTexQueue.addAll(prepared)
                }
                var uploaded = 0
                while (uploadTexQueue.isNotEmpty() && uploaded < 2) {
                    val next = uploadTexQueue.removeAt(uploadTexQueue.lastIndex)
                    if (!next.bitmap.isRecycled) {
                        textures.uploadSingle(next)
                    }
                    uploaded++
                }
                if (uploadTexQueue.isEmpty()) {
                    texturesReady = true
                }
                return
            }

            val built = pendingBatches
            if (built != null) {
                staticBatches = built
                pendingBatches = null
                uploadStaticVbos()
                sceneReady = true
                lastFrameNs = System.nanoTime()
            }
            return
        }

        simulation.step(dt)

        hudAccumSec += dt
        if (hudAccumSec >= 0.05f) {
            hudAccumSec = 0f
            onHudTick()
        }

        val curSettings = settings
        val maxLights = curSettings.graphicsQuality.maxLights.coerceAtMost(8)
        val partCount = min(maxParticles, curSettings.graphicsQuality.particleCount)
        val highGhostDetail = curSettings.graphicsQuality != GraphicsQuality.LOW

        val camX: Float; val camY: Float; val camZ: Float
        val camYaw: Float; val camPitch: Float; val camRoll: Float
        val worldTime: Float; val tension: Float; val powerOn: Boolean
        val blackout: Boolean; val emergencyOverride: Boolean
        val screen: GameScreen
        val flashOn: Boolean; val flashFocused: Boolean; val flashFlicker: Float
        val isSprinting: Boolean
        val activeLightCount: Int
        var phantomAlpha = 0f
        var phantomTex = TexId.GHOST_IDLE

        synchronized(simulation.stateLock) {
            camX = simulation.camX; camY = simulation.camY; camZ = simulation.camZ
            camYaw = simulation.camYaw; camPitch = simulation.camPitch; camRoll = simulation.camRoll
            worldTime = simulation.worldTime
            tension = simulation.tension
            powerOn = simulation.powerRestored
            blackout = simulation.blackoutTimer > 0f
            emergencyOverride = simulation.emergencyOverrideTimer > 0f
            screen = simulation.screen
            isSprinting = screen == GameScreen.PLAYING && simulation.player.sprinting
            flashOn = (screen == GameScreen.PLAYING && simulation.player.hasFlashlight && simulation.player.flashlightOn) ||
                screen == GameScreen.TRAILER
            flashFocused = simulation.player.flashlightFocused
            flashFlicker = if (screen == GameScreen.TRAILER) 0.88f else simulation.player.flashlightFlicker

            audioEngine.updateSpatialState(
                camX, camZ, camYaw, tension, powerOn,
                simulation.monster.active, simulation.monster.x, simulation.monster.z,
                inMenu = screen == GameScreen.MAIN_MENU || screen == GameScreen.PAUSED || screen == GameScreen.GAME_OVER || screen == GameScreen.ENDING,
                inTrailer = screen == GameScreen.TRAILER,
            )

            dynDoorOpen.clear()
            dynDoorLocked.clear()
            dynMetal.clear()
            dynEmissive.clear()
            dynShadow.clear()
            dynGhostIdle.clear()
            dynGhostLunge.clear()
            dynPhantom.clear()

            HospitalGeometry.appendDoors(simulation.map.doors, dynDoorOpen, dynDoorLocked, dynEmissive)
            HospitalGeometry.appendPickups(simulation.map.pickups, worldTime, dynEmissive, dynMetal, dynShadow)

            // Interactive console glowing strips & cylindrical reagent vials
            val gp = simulation.map.generatorPanelPos
            if (simulation.generatorSolved) {
                dynEmissive.box(gp.first, 1.38f, gp.second + 0.21f, 0.56f, 0.14f, 0.04f, r = 0.25f, g = 0.95f, b = 0.52f)
            } else {
                val p = 0.6f + 0.4f * sin(worldTime * 4f)
                dynEmissive.box(gp.first, 1.38f, gp.second + 0.21f, 0.56f, 0.14f, 0.04f, r = 1.0f * p, g = 0.48f * p, b = 0.14f)
            }
            val rp = simulation.map.reagentStationPos
            dynEmissive.frustumY(rp.first - 0.28f, 1.04f, rp.second + 0.1f, 0.042f, 0.042f, 0.22f, 8, 0.25f, 0.84f, 1.0f)
            dynEmissive.frustumY(rp.first - 0.08f, 1.04f, rp.second + 0.1f, 0.042f, 0.042f, 0.22f, 8, 0.86f, 0.96f, 0.92f)
            dynEmissive.frustumY(rp.first + 0.12f, 1.04f, rp.second + 0.1f, 0.042f, 0.042f, 0.22f, 8, 0.70f, 0.42f, 0.98f)
            dynEmissive.frustumY(rp.first + 0.32f, 1.04f, rp.second + 0.1f, 0.042f, 0.042f, 0.22f, 8, 0.35f, 0.96f, 0.62f)

            // Realistic ghost apparition (Menu lobby, active stalking/chase, jumpscare, glass silhouette)
            if (screen == GameScreen.MAIN_MENU) {
                val sp = simulation.map.menuSilhouettePos
                HospitalGeometry.appendGhost(
                    sp.first, sp.second, PI.toFloat(),
                    camX, camZ,
                    worldTime * 0.65f, MonsterState.IDLE, sin(worldTime * 0.7f) * 0.12f,
                    dynGhostIdle, dynGhostLunge, dynShadow,
                    isSilhouetteOnly = true,
                    highDetail = highGhostDetail,
                    scale = 1.05f,
                )
            } else if (simulation.monster.active || screen == GameScreen.JUMPSCARE) {
                HospitalGeometry.appendGhost(
                    simulation.monster.x, simulation.monster.z, simulation.monster.yaw,
                    camX, camZ,
                    simulation.monster.animTime, simulation.monster.state, simulation.monster.headYawOffset,
                    dynGhostIdle, dynGhostLunge, dynShadow,
                    isSilhouetteOnly = false,
                    jumpscare = screen == GameScreen.JUMPSCARE,
                    highDetail = highGhostDetail,
                )
            }
            if (simulation.silhouette.active) {
                HospitalGeometry.appendGhost(
                    simulation.silhouette.x, simulation.silhouette.z, simulation.silhouette.yaw,
                    camX, camZ,
                    worldTime * 1.9f, MonsterState.PATROL, 0f,
                    dynGhostIdle, dynGhostLunge, dynShadow,
                    isSilhouetteOnly = true,
                    highDetail = highGhostDetail,
                )
            }
            val ph = simulation.phantom
            if (ph.active && ph.duration > 0f) {
                val u = (ph.timer / ph.duration).coerceIn(0f, 1f)
                val env = min(1f, u * 6f) * min(1f, (1f - u) * 3.5f)
                val flicker = if (sin(worldTime * 54f) > -0.55f) 1f else 0.35f
                phantomAlpha = (env * flicker * 0.92f).coerceIn(0f, 1f)
                val usedLunge = HospitalGeometry.appendGhost(
                    ph.x, ph.z, ph.yaw,
                    camX, camZ,
                    worldTime * 2.8f, MonsterState.INVESTIGATE, sin(worldTime * 18f) * 0.25f,
                    dynPhantom, dynPhantom, dynShadow,
                    isSilhouetteOnly = false,
                    forceLunge = ph.useLunge,
                    highDetail = highGhostDetail,
                )
                phantomTex = if (usedLunge || ph.useLunge) TexId.GHOST_LUNGE else TexId.GHOST_IDLE
            }

            // Zero-allocation top-K nearest active dynamic light selection
            val lights = simulation.map.lights
            var count = 0
            if (screen == GameScreen.JUMPSCARE) {
                val strobe = if (((worldTime * 24f).toInt() % 2) == 0) 3.4f else 1.5f
                lightPosRadArr[0] = camX + sin(camYaw) * 0.45f
                lightPosRadArr[1] = camY + 0.1f
                lightPosRadArr[2] = camZ - cos(camYaw) * 0.45f
                lightPosRadArr[3] = 6.0f
                lightColIntArr[0] = 1.0f; lightColIntArr[1] = 0.24f; lightColIntArr[2] = 0.18f; lightColIntArr[3] = strobe
                count = 1
            }
            val budget = maxLights - count
            var picked = 0
            for (i in lights.indices) {
                val l = lights[i]
                val d = hypot(l.x - camX, l.z - camZ)
                if (d > l.radius + 14f) continue
                val on = when {
                    blackout && !l.isEmergency -> false
                    l.requiresPower && !powerOn -> false
                    else -> true
                }
                if (!on) continue
                var intensity = l.baseIntensity
                if (l.flickerSpeed > 0f) {
                    val wave = sin(worldTime * l.flickerSpeed + l.seed * 7.1f) * sin(worldTime * l.flickerSpeed * 2.37f + l.seed)
                    if (wave < -0.45f) intensity *= (1f - l.flickerAmount)
                }
                if (l.isEmergency && (emergencyOverride || tension > 0.65f)) {
                    intensity *= 1.1f + 0.55f * sin(worldTime * 7.5f + l.seed)
                }
                if (emergencyOverride && !l.isEmergency) intensity *= 0.35f
                if (l.isEmissiveTube && intensity > 0.08f) {
                    if (l.isEmergency) {
                        dynEmissive.frustumY(l.x, l.y + 0.01f, l.z, 0.10f, 0.11f, 0.08f, 8, l.r, l.g, l.b)
                    } else {
                        dynEmissive.box(l.x, l.y + 0.01f, l.z, 1.24f, 0.05f, 0.16f, r = l.r, g = l.g, b = l.b)
                    }
                }
                if (budget <= 0) continue
                val score = d - intensity * 2.2f
                if (picked < budget) {
                    var pos = picked
                    while (pos > 0 && score < topLightScore[pos - 1]) {
                        topLightScore[pos] = topLightScore[pos - 1]
                        topLightIdx[pos] = topLightIdx[pos - 1]
                        topLightInt[pos] = topLightInt[pos - 1]
                        pos--
                    }
                    topLightScore[pos] = score
                    topLightIdx[pos] = i
                    topLightInt[pos] = intensity
                    picked++
                } else if (score < topLightScore[budget - 1]) {
                    var pos = budget - 1
                    while (pos > 0 && score < topLightScore[pos - 1]) {
                        topLightScore[pos] = topLightScore[pos - 1]
                        topLightIdx[pos] = topLightIdx[pos - 1]
                        topLightInt[pos] = topLightInt[pos - 1]
                        pos--
                    }
                    topLightScore[pos] = score
                    topLightIdx[pos] = i
                    topLightInt[pos] = intensity
                }
            }
            for (k in 0 until picked) {
                val l = lights[topLightIdx[k]]
                val i4 = count * 4
                lightPosRadArr[i4] = l.x; lightPosRadArr[i4 + 1] = l.y; lightPosRadArr[i4 + 2] = l.z; lightPosRadArr[i4 + 3] = l.radius
                lightColIntArr[i4] = l.r; lightColIntArr[i4 + 1] = l.g; lightColIntArr[i4 + 2] = l.b; lightColIntArr[i4 + 3] = topLightInt[k]
                count++
            }
            activeLightCount = count
        }

        fbDoorOpen = dynDoorOpen.copyInto(fbDoorOpen)
        fbDoorLocked = dynDoorLocked.copyInto(fbDoorLocked)
        fbMetal = dynMetal.copyInto(fbMetal)
        fbEmissive = dynEmissive.copyInto(fbEmissive)
        fbShadow = dynShadow.copyInto(fbShadow)
        fbGhostIdle = dynGhostIdle.copyInto(fbGhostIdle)
        fbGhostLunge = dynGhostLunge.copyInto(fbGhostLunge)
        if (dynPhantom.vertexCount > 0) fbPhantom = dynPhantom.copyInto(fbPhantom)

        // Dynamic widescreen FOV
        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        val baseFov = if (aspect < 1f) 76f else 68f
        val targetFov = when {
            screen == GameScreen.MAIN_MENU -> if (aspect < 1f) 72f else 62f
            screen == GameScreen.TRAILER -> 63f
            screen == GameScreen.JUMPSCARE -> 78f
            isSprinting -> baseFov + 5.5f
            flashOn && flashFocused -> baseFov - 4.0f
            else -> baseFov
        }
        currentFov += (targetFov - currentFov) * (1f - exp(-7.5f * dt))
        updateProjection()

        val cp = cos(camPitch); val sp = sin(camPitch)
        val cy = cos(camYaw); val sy = sin(camYaw)
        val lookX = sy * cp
        val lookY = sp
        val lookZ = -cy * cp
        val rightX = cy; val rightZ = sy
        val upX = sin(camRoll) * rightX
        val upY = cos(camRoll)
        val upZ = sin(camRoll) * rightZ
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, camX + lookX, camY + lookY, camZ + lookZ, upX, upY, upZ)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val fogR = 0.015f + tension * 0.055f + (if (emergencyOverride) 0.03f else 0f)
        val fogG = 0.024f * (1f - tension * 0.55f)
        val fogB = 0.027f * (1f - tension * 0.60f)
        val fogDensity = if (screen == GameScreen.MAIN_MENU) 0.056f else 0.086f + tension * 0.022f

        GLES20.glClearColor(fogR, fogG, fogB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val fPosX = camX + rightX * 0.18f
        val fPosY = camY - 0.14f
        val fPosZ = camZ + rightZ * 0.18f
        val fInt = if (flashOn) (if (flashFocused) 3.45f else 2.60f) * flashFlicker else 0f
        val fInner = if (flashFocused) 0.968f else 0.905f
        val fOuter = if (flashFocused) 0.895f else 0.725f

        GLES20.glUseProgram(litProg)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, vpMatrix, 0)
        GLES20.glUniform1i(uTex, 0)
        GLES20.glUniform3f(uCamPos, camX, camY, camZ)
        val ambScale = when {
            screen == GameScreen.MAIN_MENU -> 1.42f
            powerOn -> 1.25f
            else -> 0.96f
        }
        GLES20.glUniform3f(uAmbient, 0.088f * ambScale, 0.108f * ambScale, 0.105f * ambScale)
        GLES20.glUniform3f(uFogColor, fogR, fogG, fogB)
        GLES20.glUniform1f(uFogDensity, fogDensity)
        GLES20.glUniform1f(uBrightness, curSettings.brightness)
        GLES20.glUniform1f(uAlphaCutoff, 0.02f)
        GLES20.glUniform1f(uAlphaMul, 1.0f)
        GLES20.glUniform1f(uGhostMode, 0.0f)
        GLES20.glUniform1f(uRimBoost, 0.0f)

        GLES20.glUniform3f(uFlashPos, fPosX, fPosY, fPosZ)
        GLES20.glUniform3f(uFlashDir, lookX, lookY, lookZ)
        GLES20.glUniform3f(uFlashColor, 1.0f, 0.92f, 0.76f)
        GLES20.glUniform1f(uFlashInt, fInt)
        GLES20.glUniform1f(uFlashInner, fInner)
        GLES20.glUniform1f(uFlashOuter, fOuter)

        GLES20.glUniform1i(uLightCount, activeLightCount)
        if (activeLightCount > 0) {
            GLES20.glUniform4fv(uLightPosRad, activeLightCount, lightPosRadArr, 0)
            GLES20.glUniform4fv(uLightColInt, activeLightCount, lightColIntArr, 0)
        }

        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glEnableVertexAttribArray(aNorm)
        GLES20.glEnableVertexAttribArray(aUv)
        GLES20.glEnableVertexAttribArray(aCol)

        // 1. Opaque static hospital geometry (GPU VBO-accelerated)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glUniform1f(uEmissive, 0f)
        for (batch in staticBatches) {
            if (batch.isAlpha) continue
            drawStaticBatch(batch)
        }

        // 2. Opaque dynamic meshes (doors, realistic pickups)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        fbDoorOpen?.let { if (dynDoorOpen.vertexCount > 0) drawBuffer(TexId.DOOR, it, dynDoorOpen.vertexCount, 24f, 0.22f, 0f) }
        fbDoorLocked?.let { if (dynDoorLocked.vertexCount > 0) drawBuffer(TexId.DOOR_LOCKED, it, dynDoorLocked.vertexCount, 28f, 0.28f, 0f) }
        fbMetal?.let { if (dynMetal.vertexCount > 0) drawBuffer(TexId.METAL_RUST, it, dynMetal.vertexCount, 54f, 0.56f, 0f) }

        // 3. Emissive pass (fluorescent tubes, lock LEDs, pickup glints, glowing reagent vials)
        fbEmissive?.let {
            if (dynEmissive.vertexCount > 0) {
                GLES20.glUniform1f(uEmissive, 1.48f)
                drawBuffer(TexId.WHITE, it, dynEmissive.vertexCount, 8f, 0f, 0f)
                GLES20.glUniform1f(uEmissive, 0f)
            }
        }

        // 4. Transparent pass: decals, cracked glass, grounded shadows & realistic ghost apparitions
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        for (batch in staticBatches) {
            if (!batch.isAlpha) continue
            drawStaticBatch(batch)
        }

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        fbShadow?.let {
            if (dynShadow.vertexCount > 0) {
                GLES20.glUniform1f(uAlphaMul, 0.78f)
                drawBuffer(TexId.SHADOW_DISC, it, dynShadow.vertexCount, 8f, 0f, 0f)
                GLES20.glUniform1f(uAlphaMul, 1.0f)
            }
        }

        // Render photorealistic animated ghost with spectral wrap/rim lighting
        if (dynGhostIdle.vertexCount > 0 || dynGhostLunge.vertexCount > 0 || (dynPhantom.vertexCount > 0 && phantomAlpha > 0.02f)) {
            GLES20.glUniform1f(uGhostMode, 1.0f)
            GLES20.glUniform1f(uAlphaCutoff, 0.03f)
            GLES20.glUniform1f(uRimBoost, if (screen == GameScreen.MAIN_MENU) 0.55f else (0.35f + tension * 0.55f))
            fbGhostIdle?.let { if (dynGhostIdle.vertexCount > 0) drawBuffer(TexId.GHOST_IDLE, it, dynGhostIdle.vertexCount, 12f, 0.12f, 0f) }
            fbGhostLunge?.let { if (dynGhostLunge.vertexCount > 0) drawBuffer(TexId.GHOST_LUNGE, it, dynGhostLunge.vertexCount, 12f, 0.14f, 0f) }
            if (dynPhantom.vertexCount > 0 && phantomAlpha > 0.02f) {
                fbPhantom?.let {
                    GLES20.glUniform1f(uAlphaMul, phantomAlpha)
                    GLES20.glUniform1f(uRimBoost, 0.85f)
                    drawBuffer(phantomTex, it, dynPhantom.vertexCount, 12f, 0.10f, 0f)
                    GLES20.glUniform1f(uAlphaMul, 1.0f)
                }
            }
            GLES20.glUniform1f(uGhostMode, 0.0f)
            GLES20.glUniform1f(uRimBoost, 0.0f)
        }

        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNorm)
        GLES20.glDisableVertexAttribArray(aUv)
        GLES20.glDisableVertexAttribArray(aCol)

        // 5. Floating atmospheric dust particles
        val pBuf = particleBuffer
        if (pBuf != null && partCount > 0) {
            GLES20.glUseProgram(partProg)
            val snapX = kotlin.math.floor(camX / 20f) * 20f + 10f
            val snapZ = kotlin.math.floor(camZ / 20f) * 20f + 10f
            Matrix.setIdentityM(particleModelMatrix, 0)
            Matrix.translateM(particleModelMatrix, 0, snapX, 0f, snapZ)
            Matrix.multiplyMM(particleMvpMatrix, 0, vpMatrix, 0, particleModelMatrix, 0)
            GLES20.glUniformMatrix4fv(puMvp, 1, false, particleMvpMatrix, 0)
            GLES20.glUniform3f(puCam, camX - snapX, camY, camZ - snapZ)
            GLES20.glUniform1f(puTime, worldTime)
            GLES20.glUniform1f(puVh, viewportHeight.toFloat())
            GLES20.glUniform3f(puFlashPos, fPosX - snapX, fPosY, fPosZ - snapZ)
            GLES20.glUniform3f(puFlashDir, lookX, lookY, lookZ)
            GLES20.glUniform1f(puFlashInt, fInt)
            GLES20.glUniform1f(puFlashOuter, fOuter)
            GLES20.glUniform1f(puBright, curSettings.brightness)

            pBuf.position(0)
            GLES20.glEnableVertexAttribArray(paPos)
            GLES20.glVertexAttribPointer(paPos, 3, GLES20.GL_FLOAT, false, 16, pBuf)
            pBuf.position(3)
            GLES20.glEnableVertexAttribArray(paPhase)
            GLES20.glVertexAttribPointer(paPhase, 1, GLES20.GL_FLOAT, false, 16, pBuf)
            GLES20.glDrawArrays(GLES20.GL_POINTS, 0, partCount)
            GLES20.glDisableVertexAttribArray(paPos)
            GLES20.glDisableVertexAttribArray(paPhase)
        }

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawStaticBatch(batch: StaticBatch) {
        val vbo = batch.mesh.vboId
        if (vbo != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures[batch.tex])
            GLES20.glUniform1f(uShininess, batch.shininess)
            GLES20.glUniform1f(uSpec, batch.specStrength)
            GLES20.glUniform1f(uWetness, batch.wetness)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 0)
            GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 3 * 4)
            GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, 6 * 4)
            GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 8 * 4)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, batch.mesh.vertexCount)
        } else {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            drawBuffer(batch.tex, batch.mesh.buffer, batch.mesh.vertexCount, batch.shininess, batch.specStrength, batch.wetness)
        }
    }

    private fun drawBuffer(tex: TexId, buf: FloatBuffer, count: Int, shin: Float, spec: Float, wet: Float) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures[tex])
        GLES20.glUniform1f(uShininess, shin)
        GLES20.glUniform1f(uSpec, spec)
        GLES20.glUniform1f(uWetness, wet)

        buf.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buf)
        buf.position(3)
        GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buf)
        buf.position(6)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, buf)
        buf.position(8)
        GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count)
    }
}
