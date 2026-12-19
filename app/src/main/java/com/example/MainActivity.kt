package com.example

import android.graphics.Color
import android.opengl.GLSurfaceView
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.EndingType
import com.example.game.model.ActiveOverlay
import com.example.game.model.GameScreen
import com.example.game.model.HospitalLore
import com.example.game.model.ScareVariant
import com.example.ui.GameViewModel
import com.example.ui.components.FpsOverlayBadge
import com.example.ui.components.JumpscareOverlay
import com.example.ui.components.PostProcessOverlay
import com.example.ui.screens.ConfirmNewGameOverlay
import com.example.ui.screens.ControlsOverlay
import com.example.ui.screens.CreditsOverlay
import com.example.ui.screens.DocumentOverlay
import com.example.ui.screens.EndingScreen
import com.example.ui.screens.ExitChoiceOverlay
import com.example.ui.screens.GameHudScreen
import com.example.ui.screens.GameOverScreen
import com.example.ui.screens.GeneratorPuzzleOverlay
import com.example.ui.screens.HospitalMapOverlay
import com.example.ui.screens.InventoryOverlay
import com.example.ui.screens.KeypadPuzzleOverlay
import com.example.ui.screens.LabReagentPuzzleOverlay
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.PauseMenuOverlay
import com.example.ui.screens.SettingsOverlay
import com.example.ui.screens.StudioIntroOverlay
import com.example.ui.screens.TrailerOverlay
import com.example.ui.theme.HorrorEscapeTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()
    private var glView: GLSurfaceView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        configureImmersiveBars()

        setContent {
            HorrorEscapeTheme {
                HorrorEscapeApp(
                    viewModel = viewModel,
                    onBindGlView = { glView = it },
                    onQuit = { finish() },
                )
            }
        }
    }

    private fun configureImmersiveBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) configureImmersiveBars()
    }

    override fun onResume() {
        super.onResume()
        glView?.onResume()
        viewModel.onAppResumed()
        configureImmersiveBars()
    }

    override fun onPause() {
        super.onPause()
        glView?.onPause()
        viewModel.onAppPaused()
    }
}

@Composable
private fun HorrorEscapeApp(
    viewModel: GameViewModel,
    onBindGlView: (GLSurfaceView) -> Unit,
    onQuit: () -> Unit,
) {
    val hud by viewModel.hud.collectAsStateWithLifecycle()
    val overlay by viewModel.overlay.collectAsStateWithLifecycle()
    val activeDocId by viewModel.activeDocumentId.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val latestSave by viewModel.latestSave.collectAsStateWithLifecycle()
    val hasCheckpoint by viewModel.hasCheckpoint.collectAsStateWithLifecycle()
    val unlockedEndings by viewModel.unlockedEndings.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val showStudioIntro by viewModel.showStudioIntro.collectAsStateWithLifecycle()
    val loadingState by viewModel.loadingState.collectAsStateWithLifecycle()
    val fps by viewModel.fps.collectAsStateWithLifecycle()

    BackHandler(enabled = showStudioIntro || loadingState != null || overlay != ActiveOverlay.NONE || hud.screen != GameScreen.MAIN_MENU) {
        when {
            showStudioIntro -> viewModel.dismissStudioIntro()
            loadingState != null -> Unit
            else -> viewModel.onBackPressed()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent live OpenGL ES 2.0 3D hospital viewport (zero reload flash across Menu -> Trailer -> Play)
        AndroidView(
            factory = { context ->
                GLSurfaceView(context).apply {
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                    preserveEGLContextOnPause = true
                    setRenderer(viewModel.renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    onBindGlView(this)
                }
            },
            update = { v ->
                // Skala render dari pengaturan grafis (sebelumnya tidak dipakai) + batas 1280 px agar ringan di HP menengah
                val dm = v.resources.displayMetrics
                val longSide = maxOf(dm.widthPixels, dm.heightPixels).toFloat()
                val sc = minOf(settings.graphicsQuality.renderScale, 1280f / longSide).coerceIn(0.5f, 1f)
                val w = (dm.widthPixels * sc).toInt().coerceAtLeast(320)
                val h = (dm.heightPixels * sc).toInt().coerceAtLeast(240)
                if (v.tag != w to h) {
                    v.holder.setFixedSize(w, h)
                    v.tag = w to h
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Post-processing film grain, vignette, directional threat edge glow, heartbeat pulse, locker slats
        PostProcessOverlay(
            tension = hud.tension,
            damageFlash = hud.damageFlash,
            blackoutFlash = hud.blackoutFlash,
            heartbeatPulse = hud.heartbeatPulse,
            wakeFade = if (hud.screen == GameScreen.PLAYING) hud.wakeFade else 0f,
            isHiding = hud.screen == GameScreen.PLAYING && hud.isHiding,
            jumpscareProgress = if (hud.screen == GameScreen.JUMPSCARE) hud.jumpscareProgress else 0f,
            lowBattery = hud.screen == GameScreen.PLAYING && hud.hasFlashlight && hud.battery < 18f,
            filmGrainEnabled = settings.filmGrainEnabled,
            monsterRelativeAngle = if (hud.screen == GameScreen.PLAYING) hud.monsterRelativeAngle else null,
        )

        // Primary screen layer
        when (hud.screen) {
            GameScreen.MAIN_MENU -> MainMenuScreen(
                latestSave = latestSave,
                endingsUnlocked = unlockedEndings.size,
                onPlay = viewModel::requestPlay,
                onContinue = viewModel::continueGame,
                onWatchTrailer = viewModel::watchTrailer,
                onSettings = { viewModel.openOverlay(ActiveOverlay.SETTINGS) },
                onCredits = { viewModel.openOverlay(ActiveOverlay.CREDITS) },
                onQuit = onQuit,
            )
            GameScreen.TRAILER -> TrailerOverlay(
                caption = hud.trailerCaption,
                progress = hud.trailerProgress,
                onSkip = viewModel::returnToMainMenu,
            )
            GameScreen.PLAYING -> if (loadingState == null) GameHudScreen(
                hud = hud,
                subtitlesEnabled = settings.subtitlesEnabled,
                showCompass = settings.showCompass,
                isSaving = isSaving,
                toastMessage = toastMessage,
                onMove = viewModel::setMoveInput,
                onLookDrag = viewModel::onLookDrag,
                onToggleFlashlight = viewModel::toggleFlashlight,
                onToggleBeam = viewModel::toggleBeamFocus,
                onToggleCrouch = viewModel::toggleCrouch,
                onSprintChanged = viewModel::setSprintHeld,
                onQuickTurn = viewModel::triggerQuickTurn,
                onQuickHeal = viewModel::quickHeal,
                onQuickRecharge = viewModel::quickRecharge,
                onInteract = viewModel::interact,
                onStopTape = viewModel::stopTape,
                onOpenInventory = { viewModel.openOverlay(ActiveOverlay.INVENTORY) },
                onOpenMap = { viewModel.openOverlay(ActiveOverlay.MAP) },
                onPause = { viewModel.setPaused(true) },
                showFps = settings.showFps,
                fps = fps.fps,
                frameMs = fps.frameMs,
            )
            GameScreen.PAUSED -> if (overlay == ActiveOverlay.NONE) {
                PauseMenuOverlay(
                    hud = hud,
                    hasCheckpoint = hasCheckpoint,
                    onResume = { viewModel.setPaused(false) },
                    onSave = viewModel::saveManual,
                    onLoadCheckpoint = viewModel::loadCheckpoint,
                    onSettings = { viewModel.openOverlay(ActiveOverlay.SETTINGS) },
                    onControls = { viewModel.openOverlay(ActiveOverlay.CONTROLS) },
                    onRestart = viewModel::startNewGameConfirmed,
                    onMainMenu = viewModel::returnToMainMenu,
                )
            }
            GameScreen.JUMPSCARE -> Unit
            GameScreen.GAME_OVER -> GameOverScreen(
                hud = hud,
                hasCheckpoint = hasCheckpoint,
                onLoadCheckpoint = viewModel::loadCheckpoint,
                onRestart = viewModel::startNewGameConfirmed,
                onMainMenu = viewModel::returnToMainMenu,
            )
            GameScreen.ENDING -> EndingScreen(
                ending = hud.ending ?: EndingType.ESCAPED_ALONE,
                hud = hud,
                totalUnlockedEndings = unlockedEndings.size,
                onPlayAgain = viewModel::startNewGameConfirmed,
                onMainMenu = viewModel::returnToMainMenu,
            )
        }

        // Photorealistic lethal jumpscare & dynamic micro-scare overlay (covers HUD and trailer climax)
        JumpscareOverlay(
            isFatal = hud.screen == GameScreen.JUMPSCARE,
            fatalProgress = hud.jumpscareProgress,
            fatalVariant = hud.jumpscareVariant,
            microVariant = if (hud.screen == GameScreen.PLAYING || hud.screen == GameScreen.TRAILER) {
                hud.microScareVariant
            } else {
                ScareVariant.NONE
            },
            microProgress = hud.microScareProgress,
        )

        // Modal overlays
        when (overlay) {
            ActiveOverlay.SETTINGS -> SettingsOverlay(
                settings = settings,
                onUpdate = viewModel::updateSettings,
                onReset = viewModel::resetSettings,
                onClose = viewModel::closeOverlay,
            )
            ActiveOverlay.CONTROLS -> ControlsOverlay(onClose = viewModel::closeOverlay)
            ActiveOverlay.CREDITS -> CreditsOverlay(onClose = viewModel::closeOverlay)
            ActiveOverlay.INVENTORY -> InventoryOverlay(
                hud = hud,
                onUseItem = viewModel::useItem,
                onClose = viewModel::closeOverlay,
            )
            ActiveOverlay.MAP -> {
                val mission = viewModel.simulation.missions[(hud.missionIndex - 1).coerceIn(0, 11)]
                HospitalMapOverlay(
                    map = viewModel.simulation.map,
                    hud = hud,
                    mission = mission,
                    onClose = viewModel::closeOverlay,
                )
            }
            ActiveOverlay.DOCUMENT -> {
                val doc = activeDocId?.let { HospitalLore.documents[it] }
                if (doc != null) DocumentOverlay(document = doc, onClose = viewModel::closeOverlay)
            }
            ActiveOverlay.PUZZLE_KEYPAD -> KeypadPuzzleOverlay(
                onBeep = viewModel::playUiClick,
                onSubmit = viewModel::submitKeypad,
                onClose = viewModel::closeOverlay,
            )
            ActiveOverlay.PUZZLE_GENERATOR -> GeneratorPuzzleOverlay(
                onBeep = viewModel::playUiClick,
                onSubmit = viewModel::submitGenerator,
                onClose = viewModel::closeOverlay,
            )
            ActiveOverlay.PUZZLE_LAB -> LabReagentPuzzleOverlay(
                labNoteFound = hud.labNoteFound,
                onBeep = viewModel::playUiClick,
                onSubmit = viewModel::submitLabReagents,
                onClose = viewModel::closeOverlay,
            )
            ActiveOverlay.EXIT_CHOICE -> ExitChoiceOverlay(
                onBroadcast = { viewModel.chooseExit(broadcast = true) },
                onDestroy = { viewModel.chooseExit(broadcast = false) },
                onClose = viewModel::closeOverlay,
            )
            ActiveOverlay.CONFIRM_NEW_GAME -> ConfirmNewGameOverlay(
                onConfirm = viewModel::startNewGameConfirmed,
                onCancel = viewModel::closeOverlay,
            )
            ActiveOverlay.NONE -> Unit
        }

        // Floating real-time FPS telemetry pill on Menu, Trailer, Pause, Game Over & Ending
        if (settings.showFps && !showStudioIntro && loadingState == null && hud.screen != GameScreen.PLAYING && hud.screen != GameScreen.JUMPSCARE) {
            FpsOverlayBadge(
                fps = fps.fps,
                frameMs = fps.frameMs,
                modifier = if (hud.screen == GameScreen.TRAILER) {
                    Modifier
                        .align(Alignment.BottomStart)
                        .displayCutoutPadding()
                        .padding(start = 18.dp, bottom = 60.dp)
                } else {
                    Modifier
                        .align(Alignment.TopEnd)
                        .displayCutoutPadding()
                        .padding(top = 42.dp, end = 36.dp)
                },
            )
        }

        // Cinematic Surgical Cryo-Tactical Loading Screen between menu/pause and active gameplay
        loadingState?.let { state ->
            LoadingScreen(
                state = state,
                onFinished = viewModel::finishLoading,
            )
        }

        // Skippable jiko studio intro splash over live 3D lobby
        if (showStudioIntro) {
            StudioIntroOverlay(onFinished = viewModel::dismissStudioIntro)
        }
    }
}
