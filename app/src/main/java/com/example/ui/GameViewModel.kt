package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.EndingType
import com.example.data.GameSettings
import com.example.data.HorrorDatabase
import com.example.data.SLOT_CHECKPOINT
import com.example.data.SLOT_MAIN
import com.example.data.SaveRepository
import com.example.data.SaveSlotSummary
import com.example.data.SettingsRepository
import com.example.game.audio.HorrorAudioEngine
import com.example.game.engine.GameSimulation
import com.example.game.engine.SimulationCallbacks
import com.example.game.model.ActiveOverlay
import com.example.game.model.AreaId
import com.example.game.model.GameScreen
import com.example.game.model.HudSnapshot
import com.example.game.model.ItemIds
import com.example.game.model.SoundEvent
import com.example.game.render.HospitalRenderer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FpsTelemetry(
    val fps: Int = 60,
    val frameMs: Float = 16.7f,
)

data class LoadingTransition(
    val areaName: String,
    val missionIndex: Int,
    val isContinue: Boolean,
    val seed: Int,
)

class GameViewModel(application: Application) : AndroidViewModel(application), SimulationCallbacks {

    private val settingsRepo = SettingsRepository(application)
    private val saveRepo = SaveRepository(HorrorDatabase.getInstance(application).saveSlotDao())

    val simulation = GameSimulation()
    val audioEngine = HorrorAudioEngine(application)

    private val _fps = MutableStateFlow(FpsTelemetry())
    val fps: StateFlow<FpsTelemetry> = _fps.asStateFlow()

    val renderer = HospitalRenderer(
        context = application,
        simulation = simulation,
        audioEngine = audioEngine,
        onHudTick = ::publishHud,
        onFpsUpdate = { f, ms -> _fps.value = FpsTelemetry(f, ms) },
    )

    private val _hud = MutableStateFlow(simulation.snapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _overlay = MutableStateFlow(ActiveOverlay.NONE)
    val overlay: StateFlow<ActiveOverlay> = _overlay.asStateFlow()

    private val _activeDocumentId = MutableStateFlow<String?>(null)
    val activeDocumentId: StateFlow<String?> = _activeDocumentId.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _showStudioIntro = MutableStateFlow(true)
    val showStudioIntro: StateFlow<Boolean> = _showStudioIntro.asStateFlow()

    private val _loadingState = MutableStateFlow<LoadingTransition?>(null)
    val loadingState: StateFlow<LoadingTransition?> = _loadingState.asStateFlow()

    val settings: StateFlow<GameSettings> = settingsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = GameSettings(),
    )

    val saveSummaries: StateFlow<List<SaveSlotSummary>> = saveRepo.summariesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList(),
    )

    val latestSave: StateFlow<SaveSlotSummary?> = saveSummaries
        .map { list ->
            list.firstOrNull()?.let { s ->
                s.copy(areaName = localizeLegacyAreaName(s.areaName))
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val hasCheckpoint: StateFlow<Boolean> = saveSummaries
        .map { list -> list.any { it.slotId == SLOT_CHECKPOINT } || list.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val unlockedEndings: StateFlow<Set<EndingType>> = saveRepo.unlockedEndingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptySet(),
    )

    private var toastSeq = 0
    private var savePulseSeq = 0
    private var loadingSeed = 0

    init {
        simulation.callbacks = this
        audioEngine.start()
        viewModelScope.launch {
            settings.collect { s ->
                renderer.settings = s
                audioEngine.updateVolumes(s.masterVolume, s.musicVolume, s.sfxVolume)
            }
        }
    }

    private fun publishHud() {
        _hud.value = simulation.snapshot()
    }

    // --- SimulationCallbacks (may be invoked on GL thread) ---

    override fun onSound(event: SoundEvent, worldX: Float?, worldZ: Float?, volume: Float) {
        audioEngine.play(event, worldX, worldZ, volume)
    }

    override fun onHaptic(strength: Int) {
        if (!settings.value.hapticsEnabled) return
        try {
            val ctx = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            val ms = when (strength) {
                1 -> 18L
                2 -> 42L
                else -> 110L
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = when (strength) {
                    1 -> 60
                    2 -> 140
                    else -> VibrationEffect.DEFAULT_AMPLITUDE
                }
                vibrator.vibrate(VibrationEffect.createOneShot(ms, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        } catch (_: Throwable) {
            // Haptics unavailable on emulator/device
        }
    }

    override fun onOpenOverlay(overlay: ActiveOverlay, payloadId: String?) {
        if (overlay == ActiveOverlay.DOCUMENT) {
            _activeDocumentId.value = payloadId
        }
        _overlay.value = overlay
    }

    override fun onCheckpointReached() {
        val snap = simulation.exportSave()
        pulseSavingIndicator()
        viewModelScope.launch {
            saveRepo.save(SLOT_CHECKPOINT, snap)
        }
        onToast(getApplication<Application>().getString(R.string.toast_checkpoint_saved))
    }

    private fun pulseSavingIndicator() {
        val seq = ++savePulseSeq
        _isSaving.value = true
        viewModelScope.launch {
            delay(1600)
            if (savePulseSeq == seq) _isSaving.value = false
        }
    }

    fun dismissStudioIntro() {
        _showStudioIntro.value = false
    }

    override fun onEndingReached(ending: EndingType, elapsedSeconds: Float) {
        viewModelScope.launch {
            saveRepo.recordEnding(ending, elapsedSeconds)
        }
    }

    override fun onToast(message: String) {
        val seq = ++toastSeq
        _toastMessage.value = message
        viewModelScope.launch {
            delay(2800)
            if (toastSeq == seq) _toastMessage.value = null
        }
    }

    // --- UI Actions ---

    fun requestPlay() {
        if (latestSave.value != null) {
            openOverlay(ActiveOverlay.CONFIRM_NEW_GAME)
        } else {
            startNewGameConfirmed()
        }
    }

    fun finishLoading() {
        val wasActive = _loadingState.value != null
        simulation.frozenForLoading = false
        _loadingState.value = null
        if (wasActive) {
            audioEngine.play(SoundEvent.DOOR_UNLOCK, volume = 0.55f)
        }
    }

    fun startNewGameConfirmed() {
        _overlay.value = ActiveOverlay.NONE
        viewModelScope.launch {
            saveRepo.clearAll()
        }
        simulation.startNewGame()
        val snap = simulation.snapshot()
        simulation.frozenForLoading = true
        _loadingState.value = LoadingTransition(
            areaName = snap.areaName,
            missionIndex = snap.missionIndex,
            isContinue = false,
            seed = ++loadingSeed,
        )
        publishHud()
    }

    fun continueGame() {
        viewModelScope.launch {
            val data = saveRepo.loadLatest()
            if (data != null) {
                _overlay.value = ActiveOverlay.NONE
                simulation.loadSave(data)
                val snap = simulation.snapshot()
                simulation.frozenForLoading = true
                _loadingState.value = LoadingTransition(
                    areaName = snap.areaName,
                    missionIndex = snap.missionIndex,
                    isContinue = true,
                    seed = ++loadingSeed,
                )
                publishHud()
            } else {
                onToast(getApplication<Application>().getString(R.string.toast_no_valid_save))
                startNewGameConfirmed()
            }
        }
    }

    fun loadCheckpoint() {
        viewModelScope.launch {
            val data = saveRepo.load(SLOT_CHECKPOINT) ?: saveRepo.loadLatest()
            if (data != null) {
                _overlay.value = ActiveOverlay.NONE
                simulation.loadSave(data)
                val snap = simulation.snapshot()
                simulation.frozenForLoading = true
                _loadingState.value = LoadingTransition(
                    areaName = snap.areaName,
                    missionIndex = snap.missionIndex,
                    isContinue = true,
                    seed = ++loadingSeed,
                )
                onToast(getApplication<Application>().getString(R.string.toast_checkpoint_loaded))
                publishHud()
            } else {
                startNewGameConfirmed()
            }
        }
    }

    fun saveManual() {
        val snap = simulation.exportSave()
        pulseSavingIndicator()
        viewModelScope.launch {
            saveRepo.save(SLOT_MAIN, snap)
            onToast(getApplication<Application>().getString(R.string.toast_progress_saved))
        }
    }

    fun watchTrailer() {
        _overlay.value = ActiveOverlay.NONE
        simulation.startTrailer()
        audioEngine.restartTrailerMusic()
        publishHud()
    }

    fun returnToMainMenu() {
        _overlay.value = ActiveOverlay.NONE
        simulation.stageMainMenu()
        publishHud()
    }

    fun openOverlay(target: ActiveOverlay, docId: String? = null) {
        if (docId != null) _activeDocumentId.value = docId
        _overlay.value = target
        simulation.setOverlay(target)
    }

    fun closeOverlay() {
        _overlay.value = ActiveOverlay.NONE
        simulation.setOverlay(ActiveOverlay.NONE)
    }

    fun setPaused(paused: Boolean) {
        if (!paused) _overlay.value = ActiveOverlay.NONE
        simulation.setPaused(paused)
        publishHud()
    }

    fun onBackPressed(): Boolean {
        if (_overlay.value != ActiveOverlay.NONE) {
            closeOverlay()
            return true
        }
        return when (simulation.screen) {
            GameScreen.TRAILER -> {
                returnToMainMenu()
                true
            }
            GameScreen.PLAYING -> {
                setPaused(true)
                true
            }
            GameScreen.PAUSED -> {
                setPaused(false)
                true
            }
            else -> false
        }
    }

    fun setMoveInput(x: Float, y: Float) {
        simulation.inputMoveX = x
        simulation.inputMoveY = y
    }

    fun setSprintHeld(held: Boolean) {
        simulation.inputSprintHeld = held
    }

    fun onLookDrag(dxPx: Float, dyPx: Float) {
        val s = settings.value
        val scale = 0.0042f * s.lookSensitivity
        val invert = if (s.invertY) -1f else 1f
        simulation.addLookDelta(dxPx * scale, -dyPx * scale * invert)
    }

    fun toggleFlashlight() = simulation.toggleFlashlight()
    fun toggleBeamFocus() = simulation.toggleBeamFocus()
    fun toggleCrouch() = simulation.toggleCrouch()
    fun triggerQuickTurn() = simulation.triggerQuickTurn()
    fun stopTape() {
        simulation.stopTape()
        publishHud()
    }
    fun quickHeal() = useItem(ItemIds.MEDKIT)
    fun quickRecharge() = useItem(ItemIds.BATTERY)
    fun interact() = simulation.interact()

    fun useItem(itemId: String) {
        simulation.useItem(itemId)
        publishHud()
    }

    fun submitKeypad(code: String): Boolean {
        val ok = simulation.submitKeypad(code)
        if (ok) _overlay.value = ActiveOverlay.NONE
        return ok
    }

    fun submitGenerator(indices: Set<Int>): Boolean {
        val ok = simulation.submitGenerator(indices)
        if (ok) _overlay.value = ActiveOverlay.NONE
        return ok
    }

    fun submitLabReagents(sequence: List<String>): Boolean {
        val ok = simulation.submitLabReagents(sequence)
        if (ok) _overlay.value = ActiveOverlay.NONE
        return ok
    }

    fun chooseExit(broadcast: Boolean) {
        _overlay.value = ActiveOverlay.NONE
        simulation.chooseExit(broadcast)
        publishHud()
    }

    fun playUiClick() {
        audioEngine.play(SoundEvent.KEYPAD_BEEP, volume = 0.35f)
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val next = transform(settings.value)
        viewModelScope.launch { settingsRepo.save(next) }
    }

    fun resetSettings() {
        viewModelScope.launch { settingsRepo.resetDefaults() }
    }

    fun onAppPaused() {
        audioEngine.setPaused(true)
        if (simulation.screen == GameScreen.PLAYING) {
            setPaused(true)
        }
    }

    fun onAppResumed() {
        audioEngine.setPaused(false)
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }

    private fun localizeLegacyAreaName(raw: String): String = when (raw) {
        "Patient Room 104" -> AreaId.PATIENT_ROOM_104.displayName
        "Patient Room 101" -> AreaId.PATIENT_ROOM_101.displayName
        "Main Hallway" -> AreaId.MAIN_HALLWAY.displayName
        "Reception Lobby" -> AreaId.RECEPTION.displayName
        "Nurse Station" -> AreaId.NURSE_STATION.displayName
        "Emergency Dept." -> AreaId.EMERGENCY_DEPT.displayName
        "Operation Theater" -> AreaId.OPERATION_THEATER.displayName
        "Storage Room" -> AreaId.STORAGE_ROOM.displayName
        "Generator Room" -> AreaId.GENERATOR_ROOM.displayName
        "Medical Laboratory" -> AreaId.MEDICAL_LAB.displayName
        "Basement" -> AreaId.BASEMENT.displayName
        "Underground Tunnel" -> AreaId.UNDERGROUND_TUNNEL.displayName
        "Emergency Exit" -> AreaId.FINAL_EXIT.displayName
        else -> raw
    }
}
