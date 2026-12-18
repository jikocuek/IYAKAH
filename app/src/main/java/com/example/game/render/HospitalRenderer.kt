package com.example.game.render

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.GameSettings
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
    private val simulation: GameSimulation,
    private val audioEngine: HorrorAudioEngine,
    private val onHudTick: () -> Unit,
) : GLSurfaceView.Renderer {

    @Volatile var settings: GameSettings = GameSettings()

    private val textures = ProceduralTextures()
    private var staticBatches: List<StaticBatch> = emptyList()

    // Shader programs & uniform/attribute locations
    private var litProg = 0
    private var aPos = 0; private var aNorm = 0; private var aUv = 0; private var aCol = 0
    private var uMvp = 0; private var uTex = 0; private var uCamPos = 0
    private var uAmbient = 0; private var uFogColor = 0; private var uFogDensity = 0
    private var uBrightness = 0; private var uShininess = 0; private var uSpec = 0
    private var uWetness = 0; private var uEmissive = 0; private var uAlphaCutoff = 0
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

    // Dynamic reusable builders
    private val dynDoorOpen = MeshBuilder(4096)
    private val dynDoorLocked = MeshBuilder(4096)
    private val dynMetal = MeshBuilder(4096)
    private val dynMonster = MeshBuilder(4096)
    private val dynEmissive = MeshBuilder(4096)
    private var fbDoorOpen: FloatBuffer? = null
    private var fbDoorLocked: FloatBuffer? = null
    private var fbMetal: FloatBuffer? = null
    private var fbMonster: FloatBuffer? = null
    private var fbEmissive: FloatBuffer? = null

    private var viewportWidth = 1280
    private var viewportHeight = 720
    private var currentFov = 68f
    private var appliedFov = -1f
    private var lastFrameNs = 0L
    private var hudAccumSec = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.012f, 0.018f, 0.020f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glFrontFace(GLES20.GL_CCW)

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
        uFlashPos = GLES20.glGetUniformLocation(litProg, "uFlashPos")
        uFlashDir = GLES20.glGetUniformLocation(litProg, "uFlashDir")
        uFlashColor = GLES20.glGetUniformLocation(litProg, "uFlashColor")
        uFlashInt = GLES20.glGetUniformLocation(litProg, "uFlashIntensity")
        uFlashInner = GLES20.glGetUniformLocation(litProg, "uFlashInnerCos")
        uFlashOuter = GLES20.glGetUniformLocation(litProg, "uFlashOuterCos")
        uLightCount = GLES20.glGetUniformLocation(litProg, "uLightCount")
        uLightPosRad = GLES20.glGetUniformLocation(litProg, "uLightPosRad")
        uLightColInt = GLES20.glGetUniformLocation(litProg, "uLightColorInt")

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

        textures.generateAll()
        staticBatches = HospitalGeometry.buildStaticBatches(simulation.map)
        buildDustParticles()
        lastFrameNs = System.nanoTime()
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
        val dt = if (lastFrameNs == 0L) 0.016f else ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastFrameNs = now

        simulation.step(dt)

        hudAccumSec += dt
        if (hudAccumSec >= 0.05f) { // 20 Hz crisp UI telemetry snapshot without starving GL thread
            hudAccumSec = 0f
            onHudTick()
        }

        val curSettings = settings
        val maxLights = curSettings.graphicsQuality.maxLights
        val partCount = min(maxParticles, curSettings.graphicsQuality.particleCount)

        // Capture consistent frame state under lock
        val camX: Float; val camY: Float; val camZ: Float
        val camYaw: Float; val camPitch: Float; val camRoll: Float
        val worldTime: Float; val tension: Float; val powerOn: Boolean
        val blackout: Boolean; val emergencyOverride: Boolean
        val screen: GameScreen
        val flashOn: Boolean; val flashFocused: Boolean; val flashFlicker: Float
        val isSprinting: Boolean
        val activeLightCount: Int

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
            flashFlicker = if (screen == GameScreen.TRAILER) 0.85f else simulation.player.flashlightFlicker

            audioEngine.updateSpatialState(
                camX, camZ, camYaw, tension, powerOn,
                simulation.monster.active, simulation.monster.x, simulation.monster.z,
                inMenu = screen == GameScreen.MAIN_MENU || screen == GameScreen.PAUSED || screen == GameScreen.GAME_OVER || screen == GameScreen.ENDING,
            )

            // Build dynamic meshes
            dynDoorOpen.clear()
            dynDoorLocked.clear()
            dynMetal.clear()
            dynMonster.clear()
            dynEmissive.clear()

            HospitalGeometry.appendDoors(simulation.map.doors, dynDoorOpen, dynDoorLocked, dynEmissive)
            HospitalGeometry.appendPickups(simulation.map.pickups, worldTime, dynEmissive, dynMetal)

            // Interactive console glowing strips (generator breaker, lab synthesizer)
            val gp = simulation.map.generatorPanelPos
            if (simulation.generatorSolved) {
                dynEmissive.box(gp.first, 1.38f, gp.second + 0.21f, 0.56f, 0.14f, 0.04f, r = 0.25f, g = 0.95f, b = 0.52f)
            } else {
                val p = 0.6f + 0.4f * sin(worldTime * 4f)
                dynEmissive.box(gp.first, 1.38f, gp.second + 0.21f, 0.56f, 0.14f, 0.04f, r = 1.0f * p, g = 0.48f * p, b = 0.14f)
            }
            val rp = simulation.map.reagentStationPos
            dynEmissive.box(rp.first - 0.28f, 1.02f, rp.second + 0.1f, 0.09f, 0.22f, 0.09f, r = 0.25f, g = 0.82f, b = 1.0f)
            dynEmissive.box(rp.first - 0.08f, 1.02f, rp.second + 0.1f, 0.09f, 0.22f, 0.09f, r = 0.85f, g = 0.95f, b = 0.92f)
            dynEmissive.box(rp.first + 0.12f, 1.02f, rp.second + 0.1f, 0.09f, 0.22f, 0.09f, r = 0.68f, g = 0.42f, b = 0.96f)
            dynEmissive.box(rp.first + 0.32f, 1.02f, rp.second + 0.1f, 0.09f, 0.22f, 0.09f, r = 0.35f, g = 0.96f, b = 0.62f)

            // Monster / Menu Lobby silhouette / Nurse Station glass silhouette
            if (screen == GameScreen.MAIN_MENU) {
                val sp = simulation.map.menuSilhouettePos
                HospitalGeometry.appendMonster(
                    sp.first, sp.second, PI.toFloat(),
                    worldTime * 0.45f, MonsterState.IDLE, sin(worldTime * 0.7f) * 0.12f,
                    dynMonster, dynEmissive, isSilhouetteOnly = true,
                )
            } else if (simulation.monster.active || screen == GameScreen.JUMPSCARE) {
                HospitalGeometry.appendMonster(
                    simulation.monster.x, simulation.monster.z, simulation.monster.yaw,
                    simulation.monster.animTime, simulation.monster.state, simulation.monster.headYawOffset,
                    dynMonster, dynEmissive, isSilhouetteOnly = false,
                    jumpscare = screen == GameScreen.JUMPSCARE,
                )
            }
            if (simulation.silhouette.active) {
                HospitalGeometry.appendMonster(
                    simulation.silhouette.x, simulation.silhouette.z, simulation.silhouette.yaw,
                    worldTime * 2.2f, MonsterState.PATROL, 0f,
                    dynMonster, dynEmissive, isSilhouetteOnly = true,
                )
            }

            // Select nearest active dynamic lights & draw glowing fluorescent bulbs
            val scored = simulation.map.lights.mapNotNull { l ->
                val d = hypot(l.x - camX, l.z - camZ)
                if (d > l.radius + 14f) return@mapNotNull null
                val on = when {
                    blackout && !l.isEmergency -> false
                    l.requiresPower && !powerOn -> false
                    else -> true
                }
                if (!on) return@mapNotNull null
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
                        dynEmissive.box(l.x, l.y + 0.01f, l.z, 0.20f, 0.08f, 0.20f, r = l.r, g = l.g, b = l.b)
                    } else {
                        dynEmissive.box(l.x, l.y + 0.01f, l.z, 1.24f, 0.05f, 0.16f, r = l.r, g = l.g, b = l.b)
                    }
                }
                Triple(l, d - intensity * 2.2f, intensity)
            }.sortedBy { it.second }.take(maxLights)

            // During jumpscare, inject a harsh strobing crimson light right in front of the player
            var count = 0
            if (screen == GameScreen.JUMPSCARE) {
                val strobe = if (((worldTime * 22f).toInt() % 2) == 0) 3.2f else 1.4f
                lightPosRadArr[0] = camX + sin(camYaw) * 0.45f
                lightPosRadArr[1] = camY + 0.1f
                lightPosRadArr[2] = camZ - cos(camYaw) * 0.45f
                lightPosRadArr[3] = 6.0f
                lightColIntArr[0] = 1.0f; lightColIntArr[1] = 0.26f; lightColIntArr[2] = 0.20f; lightColIntArr[3] = strobe
                count = 1
            }
            for ((l, _, inten) in scored) {
                if (count >= maxLights) break
                val i4 = count * 4
                lightPosRadArr[i4] = l.x; lightPosRadArr[i4 + 1] = l.y; lightPosRadArr[i4 + 2] = l.z; lightPosRadArr[i4 + 3] = l.radius
                lightColIntArr[i4] = l.r; lightColIntArr[i4 + 1] = l.g; lightColIntArr[i4 + 2] = l.b; lightColIntArr[i4 + 3] = inten
                count++
            }
            activeLightCount = count
        }

        fbDoorOpen = dynDoorOpen.copyInto(fbDoorOpen)
        fbDoorLocked = dynDoorLocked.copyInto(fbDoorLocked)
        fbMetal = dynMetal.copyInto(fbMetal)
        fbMonster = dynMonster.copyInto(fbMonster)
        fbEmissive = dynEmissive.copyInto(fbEmissive)

        // Dynamic widescreen FOV (cinematic in menu, kick while sprinting, focus zoom while narrowing flashlight beam)
        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        val baseFov = if (aspect < 1f) 76f else 68f
        val targetFov = when {
            screen == GameScreen.MAIN_MENU -> if (aspect < 1f) 72f else 63f
            screen == GameScreen.TRAILER -> 64f
            screen == GameScreen.JUMPSCARE -> 78f
            isSprinting -> baseFov + 5.5f
            flashOn && flashFocused -> baseFov - 4.0f
            else -> baseFov
        }
        currentFov += (targetFov - currentFov) * (1f - exp(-7.5f * dt))
        updateProjection()

        // Camera forward, right, up (with roll)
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
        val fogB = 0.026f * (1f - tension * 0.60f)
        val fogDensity = if (screen == GameScreen.MAIN_MENU) 0.072f else 0.088f + tension * 0.022f

        GLES20.glClearColor(fogR, fogG, fogB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Flashlight origin offset slightly to player's right hand
        val fPosX = camX + rightX * 0.18f
        val fPosY = camY - 0.14f
        val fPosZ = camZ + rightZ * 0.18f
        val fInt = if (flashOn) (if (flashFocused) 3.4f else 2.55f) * flashFlicker else 0f
        val fInner = if (flashFocused) 0.968f else 0.905f
        val fOuter = if (flashFocused) 0.895f else 0.725f

        GLES20.glUseProgram(litProg)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, vpMatrix, 0)
        GLES20.glUniform1i(uTex, 0)
        GLES20.glUniform3f(uCamPos, camX, camY, camZ)
        val ambScale = if (powerOn) 1.25f else 0.95f
        GLES20.glUniform3f(uAmbient, 0.085f * ambScale, 0.105f * ambScale, 0.102f * ambScale)
        GLES20.glUniform3f(uFogColor, fogR, fogG, fogB)
        GLES20.glUniform1f(uFogDensity, fogDensity)
        GLES20.glUniform1f(uBrightness, curSettings.brightness)
        GLES20.glUniform1f(uAlphaCutoff, 0.02f)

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

        // 1. Opaque static hospital geometry
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glUniform1f(uEmissive, 0f)
        for (batch in staticBatches) {
            if (batch.isAlpha) continue
            drawBuffer(batch.tex, batch.mesh.buffer, batch.mesh.vertexCount, batch.shininess, batch.specStrength, batch.wetness)
        }

        // 2. Opaque dynamic meshes (doors, pickup bodies, articulated monster)
        fbDoorOpen?.let { if (dynDoorOpen.vertexCount > 0) drawBuffer(TexId.DOOR, it, dynDoorOpen.vertexCount, 22f, 0.2f, 0f) }
        fbDoorLocked?.let { if (dynDoorLocked.vertexCount > 0) drawBuffer(TexId.DOOR_LOCKED, it, dynDoorLocked.vertexCount, 26f, 0.26f, 0f) }
        fbMetal?.let { if (dynMetal.vertexCount > 0) drawBuffer(TexId.METAL_RUST, it, dynMetal.vertexCount, 42f, 0.42f, 0f) }
        fbMonster?.let { if (dynMonster.vertexCount > 0) drawBuffer(TexId.MONSTER, it, dynMonster.vertexCount, 24f, 0.35f, 0.2f) }

        // 3. Emissive pass (fluorescent tubes, lock LEDs, pickup glints, monster eyes!)
        fbEmissive?.let {
            if (dynEmissive.vertexCount > 0) {
                GLES20.glUniform1f(uEmissive, 1.45f)
                drawBuffer(TexId.WHITE, it, dynEmissive.vertexCount, 8f, 0f, 0f)
                GLES20.glUniform1f(uEmissive, 0f)
            }
        }

        // 4. Transparent decals & dirty cracked glass
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        for (batch in staticBatches) {
            if (!batch.isAlpha) continue
            drawBuffer(batch.tex, batch.mesh.buffer, batch.mesh.vertexCount, batch.shininess, batch.specStrength, batch.wetness)
        }

        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNorm)
        GLES20.glDisableVertexAttribArray(aUv)
        GLES20.glDisableVertexAttribArray(aCol)

        // 5. Floating atmospheric dust particles (wrapped gently around camera cell)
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
