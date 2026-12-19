package com.example.game.engine

import com.example.data.EndingType
import com.example.data.GameSaveData
import com.example.game.model.ActiveOverlay
import com.example.game.model.AreaId
import com.example.game.model.DoorIds
import com.example.game.model.DoorState
import com.example.game.model.GameScreen
import com.example.game.model.HospitalLore
import com.example.game.model.HudSnapshot
import com.example.game.model.InteractPrompt
import com.example.game.model.InteractTargetKind
import com.example.game.model.ItemIds
import com.example.game.model.LockType
import com.example.game.model.MonsterEntity
import com.example.game.model.MonsterState
import com.example.game.model.PhantomApparition
import com.example.game.model.PickupKind
import com.example.game.model.PlayerState
import com.example.game.model.ScareVariant
import com.example.game.model.SilhouetteProp
import com.example.game.model.SoundEvent
import com.example.game.model.TileType
import com.example.game.model.StealthLevel
import com.example.game.model.SubtitleLine
import com.example.game.model.SurfaceType
import com.example.game.world.HospitalMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

interface SimulationCallbacks {
    fun onSound(event: SoundEvent, worldX: Float? = null, worldZ: Float? = null, volume: Float = 1f)
    fun onHaptic(strength: Int) // 1=light, 2=medium, 3=heavy
    fun onOpenOverlay(overlay: ActiveOverlay, payloadId: String? = null)
    fun onCheckpointReached()
    fun onEndingReached(ending: EndingType, elapsedSeconds: Float)
    fun onToast(message: String)
}

/**
 * Pure-Kotlin survival horror simulation engine. Thread-safe snapshot lock shared with GL renderer & UI.
 */
class GameSimulation(
    val map: HospitalMap = HospitalMap(),
) {
    val stateLock = Any()

    var callbacks: SimulationCallbacks? = null

    val missions = HospitalLore.buildMissions(HospitalMap.CELL)

    var screen: GameScreen = GameScreen.MAIN_MENU
    var overlay: ActiveOverlay = ActiveOverlay.NONE
        private set
    var worldTime: Float = 0f
        private set
    var elapsedSeconds: Float = 0f
        private set
    var trailerTime: Float = 0f
        private set

    val player = PlayerState()
    val monster = MonsterEntity()
    val silhouette = SilhouetteProp()
    val phantom = PhantomApparition()

    var missionIndex: Int = 1
        private set
    var powerRestored: Boolean = false
        private set
    var generatorSolved: Boolean = false
        private set
    var keypadSolved: Boolean = false
        private set
    var labPuzzleSolved: Boolean = false
        private set
    var ending: EndingType? = null
        private set

    val inventory: MutableMap<String, Int> = mutableMapOf()
    val readDocuments: MutableSet<String> = mutableSetOf()
    val playedTapes: MutableSet<String> = mutableSetOf()
    val triggeredEvents: MutableSet<String> = mutableSetOf()
    val visitedAreas: MutableSet<AreaId> = mutableSetOf(AreaId.PATIENT_ROOM_104)

    // Atmospheric & feedback values
    var tension: Float = 0f
        private set
    var damageFlash: Float = 0f
        private set
    var blackoutFlash: Float = 0f
        private set
    var blackoutTimer: Float = 0f
        private set
    var emergencyOverrideTimer: Float = 0f
        private set
    var wakeFade: Float = 0f
        private set
    var jumpscareTimer: Float = 0f
        private set
    var cameraShake: Float = 0f
        private set
    var heartbeatPulse: Float = 0f
        private set
    private var heartbeatAccum: Float = 0f
    private var dripTimer: Float = 3.5f
    private var mission8EvadeTimer: Float = 0f
    private var seenEnteringHiding: Boolean = false
    private var objectiveBanner: String? = null
    private var objectiveBannerTimer: Float = 0f

    private var subtitleQueue: ArrayDeque<SubtitleLine> = ArrayDeque()
    private var currentSubtitle: SubtitleLine? = null
    private var currentInteract: InteractPrompt? = null
    private var activeTapeId: String? = null
    private var activeTapeTitle: String? = null
    private var activeTapeElapsed: Float = 0f
    private var activeTapeDuration: Float = 0f
    private var noiseLevel: Float = 0f
    private var quickTurnRemaining: Float = 0f
    private var lastMonsterSawPlayer: Boolean = false

    // Dynamic unpredictable Scare Director state
    private val scareRng = Random(System.nanoTime() xor 0x5A3C91L)
    private var scareCooldown: Float = 26f
    private var flashlightOffSec: Float = 0f
    private var lastArea: AreaId = AreaId.PATIENT_ROOM_104
    private var lastScareVariant: ScareVariant = ScareVariant.NONE
    private var jumpscareVariant: ScareVariant = ScareVariant.FACE_LUNGE
    private var jumpscareDuration: Float = JUMPSCARE_DURATION
    private var microScareVariant: ScareVariant = ScareVariant.NONE
    private var microScareTimer: Float = 0f
    private var microScareDuration: Float = 0.45f
    private var trailerStingerPlayed: Boolean = false

    // Live player input (updated from Compose touch thread)
    @Volatile var inputMoveX: Float = 0f // -1 left, +1 right
    @Volatile var inputMoveY: Float = 0f // -1 back, +1 forward
    @Volatile var inputSprintHeld: Boolean = false
    private var pendingLookYaw: Float = 0f
    private var pendingLookPitch: Float = 0f
    private var lookVelYaw: Float = 0f
    private var lookVelPitch: Float = 0f

    // Camera output read by OpenGL renderer
    var camX: Float = map.menuCamPos.first
        private set
    var camY: Float = map.menuCamPos.second
        private set
    var camZ: Float = map.menuCamPos.third
        private set
    var camYaw: Float = -0.02f
        private set
    var camPitch: Float = 0.02f
        private set
    var camRoll: Float = 0f
        private set

    companion object {
        const val TRAILER_DURATION = 29.0f
        const val JUMPSCARE_DURATION = 1.45f
        private const val WALK_SPEED = 3.25f
        private const val SPRINT_SPEED = 5.35f
        private const val CROUCH_SPEED = 1.85f
        private const val INTERACT_RANGE = 2.55f
    }

    init {
        stageMainMenu()
    }

    fun stageMainMenu() = synchronized(stateLock) {
        screen = GameScreen.MAIN_MENU
        overlay = ActiveOverlay.NONE
        powerRestored = false
        blackoutTimer = 0f
        emergencyOverrideTimer = 0f
        tension = 0.15f
        damageFlash = 0f
        wakeFade = 0f
        jumpscareTimer = 0f
        inputMoveX = 0f
        inputMoveY = 0f
        inputSprintHeld = false
        map.resetDynamicState()
        silhouette.active = false
        phantom.active = false
        microScareVariant = ScareVariant.NONE
        microScareTimer = 0f
        monster.active = false
        updateMenuCamera()
    }

    fun startTrailer() = synchronized(stateLock) {
        screen = GameScreen.TRAILER
        overlay = ActiveOverlay.NONE
        trailerTime = 0f
        trailerStingerPlayed = false
        powerRestored = false
        blackoutTimer = 0f
        blackoutFlash = 0f
        emergencyOverrideTimer = 0f
        cameraShake = 0f
        phantom.active = false
        microScareVariant = ScareVariant.NONE
        microScareTimer = 0f
        map.resetDynamicState()
        for (id in listOf(DoorIds.ROOM_104, DoorIds.EMERGENCY, DoorIds.OR_FROM_ER, DoorIds.LAB_NORTH, DoorIds.LAB_VAULT)) {
            map.doorsById[id]?.apply { unlocked = true; isOpen = true; openAmount = 1f }
        }
        monster.active = true
        monster.state = MonsterState.IDLE
        monster.x = HospitalMap.wx(4.9f)
        monster.z = HospitalMap.wz(6.8f)
        monster.yaw = PI.toFloat()
        updateTrailerCamera()
    }

    fun startNewGame() = synchronized(stateLock) {
        resetForNewRun(emitCheckpoint = true)
    }

    private fun resetForNewRun(emitCheckpoint: Boolean) {
        map.resetDynamicState()
        elapsedSeconds = 0f
        missionIndex = 1
        powerRestored = false
        generatorSolved = false
        keypadSolved = false
        labPuzzleSolved = false
        ending = null
        inventory.clear()
        readDocuments.clear()
        playedTapes.clear()
        triggeredEvents.clear()
        visitedAreas.clear()
        visitedAreas += AreaId.PATIENT_ROOM_104

        player.x = map.playerSpawn.first
        player.z = map.playerSpawn.second
        player.yaw = map.playerSpawn.third
        player.pitch = -0.10f
        player.vx = 0f
        player.vz = 0f
        player.eyeHeight = 1.62f
        player.headBobPhase = 0f
        player.headBobAmount = 0f
        player.swayX = 0f
        player.health = 100f
        player.stamina = 100f
        player.exhausted = false
        player.hasFlashlight = false
        player.flashlightOn = false
        player.flashlightFocused = false
        player.battery = 100f
        player.flashlightFlicker = 1f
        player.crouching = false
        player.sprinting = false
        player.hidingSpotId = null
        player.stepAccumulator = 0f
        player.movedDistance = 0f

        monster.active = false
        monster.state = MonsterState.IDLE
        monster.x = map.monsterSpawn.first
        monster.z = map.monsterSpawn.second
        monster.yaw = -(PI / 2.0).toFloat()
        monster.speed = 0f
        monster.path = emptyList()
        monster.pathIndex = 0
        monster.attackCooldown = 0f

        silhouette.active = false
        phantom.active = false
        scareCooldown = 22f + scareRng.nextFloat() * 20f
        flashlightOffSec = 0f
        lastArea = AreaId.PATIENT_ROOM_104
        lastScareVariant = ScareVariant.NONE
        microScareVariant = ScareVariant.NONE
        microScareTimer = 0f
        jumpscareVariant = ScareVariant.FACE_LUNGE
        jumpscareDuration = JUMPSCARE_DURATION
        tension = 0f
        damageFlash = 0f
        blackoutFlash = 0f
        blackoutTimer = 0f
        emergencyOverrideTimer = 0f
        wakeFade = 1f
        jumpscareTimer = 0f
        cameraShake = 0f
        mission8EvadeTimer = 0f
        subtitleQueue.clear()
        currentSubtitle = null
        activeTapeId = null
        activeTapeTitle = null
        activeTapeElapsed = 0f
        activeTapeDuration = 0f
        noiseLevel = 0f
        quickTurnRemaining = 0f
        lastMonsterSawPlayer = false
        pendingLookYaw = 0f
        pendingLookPitch = 0f
        lookVelYaw = 0f
        lookVelPitch = 0f
        inputMoveX = 0f
        inputMoveY = 0f
        inputSprintHeld = false

        screen = GameScreen.PLAYING
        overlay = ActiveOverlay.NONE
        updatePlayerCamera(0f)

        showObjectiveBanner("MISI 1 — TERBANGUN")
        pushSubtitle("…Kepalaku pusing. RSU St. Jude? Kenapa Bangsal IV gelap gulita?", false, 4.5f)
        if (emitCheckpoint) {
            callbacks?.onCheckpointReached()
        }
    }

    fun exportSave(): GameSaveData = synchronized(stateLock) {
        val safePos = player.hidingSpotId?.let { id ->
            map.hidingSpots.firstOrNull { it.id == id }?.let { it.exitX to it.exitZ }
        } ?: (player.x to player.z)
        GameSaveData(
            elapsedSeconds = elapsedSeconds,
            missionIndex = missionIndex,
            areaName = map.getArea(safePos.first, safePos.second).displayName,
            playerX = safePos.first,
            playerZ = safePos.second,
            playerYaw = player.yaw,
            playerPitch = player.pitch,
            health = player.health.coerceAtLeast(15f),
            stamina = player.stamina,
            hasFlashlight = player.hasFlashlight,
            flashlightOn = player.flashlightOn,
            flashlightFocused = player.flashlightFocused,
            battery = player.battery,
            crouching = player.crouching,
            powerRestored = powerRestored,
            generatorSolved = generatorSolved,
            keypadSolved = keypadSolved,
            labPuzzleSolved = labPuzzleSolved,
            monsterActive = monster.active,
            monsterX = monster.x,
            monsterZ = monster.z,
            monsterState = monster.state.name,
            inventory = inventory.toMap(),
            collectedPickups = map.pickups.filter { it.collected }.map { it.id }.toSet(),
            unlockedDoors = map.doors.filter { it.unlocked }.map { it.id }.toSet(),
            openDoors = map.doors.filter { it.isOpen }.map { it.id }.toSet(),
            readDocuments = readDocuments.toSet(),
            playedTapes = playedTapes.toSet(),
            triggeredEvents = triggeredEvents.toSet(),
            visitedAreas = visitedAreas.map { it.id }.toSet(),
        )
    }

    fun loadSave(data: GameSaveData) = synchronized(stateLock) {
        resetForNewRun(emitCheckpoint = false)
        elapsedSeconds = data.elapsedSeconds
        missionIndex = data.missionIndex.coerceIn(1, 12)
        player.x = data.playerX
        player.z = data.playerZ
        player.yaw = data.playerYaw
        player.pitch = data.playerPitch
        player.health = data.health.coerceIn(20f, 100f)
        player.stamina = data.stamina.coerceIn(0f, 100f)
        player.hasFlashlight = data.hasFlashlight
        player.flashlightOn = data.flashlightOn && data.hasFlashlight && data.battery > 0.5f
        player.flashlightFocused = data.flashlightFocused
        player.battery = data.battery.coerceIn(0f, 100f)
        player.crouching = data.crouching
        player.eyeHeight = if (player.crouching) 1.05f else 1.62f
        player.movedDistance = if (missionIndex > 1) 3f else 0f

        powerRestored = data.powerRestored
        generatorSolved = data.generatorSolved
        keypadSolved = data.keypadSolved
        labPuzzleSolved = data.labPuzzleSolved

        inventory.clear()
        inventory.putAll(data.inventory)
        readDocuments.clear()
        readDocuments.addAll(data.readDocuments)
        playedTapes.clear()
        playedTapes.addAll(data.playedTapes)
        triggeredEvents.clear()
        triggeredEvents.addAll(data.triggeredEvents)
        visitedAreas.clear()
        for (aid in data.visitedAreas) {
            AreaId.entries.firstOrNull { it.id == aid }?.let { visitedAreas += it }
        }
        visitedAreas += map.getArea(player.x, player.z)

        for (p in map.pickups) {
            p.collected = p.id in data.collectedPickups
        }
        for (d in map.doors) {
            if (d.id in data.unlockedDoors) d.unlocked = true
            if (d.id in data.openDoors && d.unlocked) {
                d.isOpen = true
                d.openAmount = 1f
            }
        }

        monster.active = data.monsterActive
        monster.x = data.monsterX
        monster.z = data.monsterZ
        // Prevent spawn-killing player immediately on checkpoint reload
        if (monster.active && hypot(monster.x - player.x, monster.z - player.z) < 8f) {
            monster.x = map.monsterSpawn.first
            monster.z = map.monsterSpawn.second
        }
        monster.state = if (monster.active) MonsterState.PATROL else MonsterState.IDLE
        monster.path = emptyList()
        monster.pathIndex = 0
        monster.attackCooldown = 1.0f

        wakeFade = 0.65f
        subtitleQueue.clear()
        currentSubtitle = null
        pushSubtitle("Checkpoint dipulihkan — ${map.getArea(player.x, player.z).displayName}.", false, 3.0f)
        updatePlayerCamera(0f)
    }

    fun addLookDelta(deltaYawRad: Float, deltaPitchRad: Float) = synchronized(stateLock) {
        if (screen != GameScreen.PLAYING || overlay != ActiveOverlay.NONE) return
        pendingLookYaw += deltaYawRad
        pendingLookPitch += deltaPitchRad
    }

    fun toggleFlashlight() {
        synchronized(stateLock) {
            if (screen != GameScreen.PLAYING || overlay != ActiveOverlay.NONE) return
            if (!player.hasFlashlight) {
                pushSubtitle("Aku belum memiliki senter.", false, 2.0f)
                return
            }
            if (player.battery <= 0.2f && !player.flashlightOn) {
                callbacks?.onSound(SoundEvent.FLASHLIGHT_CLICK)
                pushSubtitle("Baterai habis. Gunakan Baterai Litium dari Inventaris.", true, 2.8f)
                return
            }
            val turningOn = !player.flashlightOn
            player.flashlightOn = turningOn
            callbacks?.onSound(SoundEvent.FLASHLIGHT_CLICK)
            callbacks?.onHaptic(1)
            if (turningOn && flashlightOffSec > 4.0f) {
                maybeTriggerScare(chance = 0.38f, allowCorridor = true, allowFace = true)
            }
            if (turningOn) flashlightOffSec = 0f
        }
    }

    fun toggleBeamFocus() {
        synchronized(stateLock) {
            if (!player.hasFlashlight) return
            player.flashlightFocused = !player.flashlightFocused
            callbacks?.onSound(SoundEvent.FLASHLIGHT_CLICK, volume = 0.7f)
        }
    }

    fun toggleCrouch() {
        synchronized(stateLock) {
            if (screen != GameScreen.PLAYING || player.hidingSpotId != null) return
            player.crouching = !player.crouching
            if (player.crouching) player.sprinting = false
            callbacks?.onHaptic(1)
        }
    }

    fun triggerQuickTurn() {
        synchronized(stateLock) {
            if (screen != GameScreen.PLAYING || overlay != ActiveOverlay.NONE || player.hidingSpotId != null) return
            if (quickTurnRemaining > 0.05f) return
            quickTurnRemaining = PI.toFloat()
            lookVelYaw = 0f
            pendingLookYaw = 0f
            callbacks?.onHaptic(1)
        }
    }

    fun stopTape() {
        synchronized(stateLock) {
            val tid = activeTapeId ?: return
            if (currentSubtitle?.fromTapeId == tid) currentSubtitle = null
            subtitleQueue.removeAll { it.fromTapeId == tid }
            if (currentSubtitle == null) currentSubtitle = subtitleQueue.removeFirstOrNull()
            activeTapeId = null
            activeTapeTitle = null
            activeTapeElapsed = 0f
            activeTapeDuration = 0f
            callbacks?.onSound(SoundEvent.TAPE_CLICK, volume = 0.55f)
        }
    }

    fun setPaused(paused: Boolean) = synchronized(stateLock) {
        if (paused && screen == GameScreen.PLAYING) {
            screen = GameScreen.PAUSED
            inputMoveX = 0f
            inputMoveY = 0f
            inputSprintHeld = false
        } else if (!paused && screen == GameScreen.PAUSED) {
            screen = GameScreen.PLAYING
            overlay = ActiveOverlay.NONE
        }
    }

    fun setOverlay(newOverlay: ActiveOverlay) = synchronized(stateLock) {
        overlay = newOverlay
        if (newOverlay != ActiveOverlay.NONE) {
            inputMoveX = 0f
            inputMoveY = 0f
            inputSprintHeld = false
        }
    }

    fun interact() {
        synchronized(stateLock) {
        if (screen != GameScreen.PLAYING || overlay != ActiveOverlay.NONE) return

        // If already hiding, step out safely
        val hidingId = player.hidingSpotId
        if (hidingId != null) {
            val spot = map.hidingSpots.firstOrNull { it.id == hidingId }
            player.hidingSpotId = null
            if (spot != null) {
                player.x = spot.exitX
                player.z = spot.exitZ
                player.yaw = spot.lookYaw
            }
            seenEnteringHiding = false
            callbacks?.onSound(SoundEvent.DOOR_CREAK, player.x, player.z, 0.55f)
            callbacks?.onHaptic(1)
            maybeTriggerScare(chance = 0.28f, allowCorridor = true, allowFace = true)
            return
        }

        val prompt = currentInteract ?: return
        when (prompt.kind) {
            InteractTargetKind.PICKUP -> handlePickup(prompt.id)
            InteractTargetKind.DOOR -> handleDoor(prompt.id)
            InteractTargetKind.HIDING -> handleEnterHiding(prompt.id)
            InteractTargetKind.GENERATOR_PANEL -> {
                if (generatorSolved) {
                    pushSubtitle("Generator sudah beroperasi stabil di 110 kW.", false, 2.5f)
                } else {
                    overlay = ActiveOverlay.PUZZLE_GENERATOR
                    callbacks?.onOpenOverlay(ActiveOverlay.PUZZLE_GENERATOR)
                }
            }
            InteractTargetKind.REAGENT_STATION -> {
                if (labPuzzleSolved) {
                    pushSubtitle("Segel brankas penahanan sudah dinetralkan.", false, 2.5f)
                } else {
                    overlay = ActiveOverlay.PUZZLE_LAB
                    callbacks?.onOpenOverlay(ActiveOverlay.PUZZLE_LAB)
                }
            }
            InteractTargetKind.EXIT_TERMINAL -> {
                if ((inventory[ItemIds.BLACKBOX_DRIVE] ?: 0) > 0) {
                    overlay = ActiveOverlay.EXIT_CHOICE
                    callbacks?.onOpenOverlay(ActiveOverlay.EXIT_CHOICE)
                } else {
                    triggerEnding(EndingType.ESCAPED_ALONE)
                }
            }
        }
        }
    }

    private fun handlePickup(pickupId: String) {
        val pickup = map.pickups.firstOrNull { it.id == pickupId && !it.collected } ?: return
        pickup.collected = true
        addItem(pickup.itemId)
        callbacks?.onHaptic(1)

        when (pickup.kind) {
            PickupKind.FLASHLIGHT -> {
                player.hasFlashlight = true
                player.flashlightOn = true
                player.battery = 100f
                callbacks?.onSound(SoundEvent.FLASHLIGHT_CLICK)
                pushSubtitle("Senter Taktis diambil. Geser layar untuk menoleh dan menerangi ruangan.", false, 4.0f)
                if (missionIndex < 3) advanceMission(3)
            }
            PickupKind.DOCUMENT -> {
                callbacks?.onSound(SoundEvent.PAPER)
                readDocuments += pickup.itemId
                overlay = ActiveOverlay.DOCUMENT
                callbacks?.onOpenOverlay(ActiveOverlay.DOCUMENT, pickup.itemId)
                if (pickup.itemId == ItemIds.DOC_PATIENT_01) {
                    if (missionIndex < 5) advanceMission(5)
                    triggerGlassSilhouette()
                }
                if (pickup.itemId == ItemIds.DOC_SUBJECT_ZERO) {
                    checkMission9Complete()
                }
            }
            PickupKind.TAPE -> {
                callbacks?.onSound(SoundEvent.TAPE_CLICK)
                callbacks?.onToast("Ditemukan: ${pickup.label}")
                playTape(pickup.itemId)
            }
            else -> {
                callbacks?.onSound(SoundEvent.PICKUP)
                callbacks?.onToast("Diambil: ${pickup.label}")
                when (pickup.itemId) {
                    ItemIds.NURSE_KEY -> if (missionIndex < 4) advanceMission(4)
                    ItemIds.LAB_KEYCARD -> {
                        if (missionIndex < 7) advanceMission(7)
                        triggerOnce("or_door_slam") {
                            callbacks?.onSound(SoundEvent.SLAM, HospitalMap.wx(20f), HospitalMap.wz(7f), 0.9f)
                            pushSubtitle("Sesuatu baru saja membanting pintu di lorong…", true, 3.6f)
                            alertMonsterTo(HospitalMap.wx(20f), HospitalMap.wz(7f))
                        }
                    }
                    ItemIds.BASEMENT_KEY -> checkMission9Complete()
                    ItemIds.BLACKBOX_DRIVE -> {
                        pushSubtitle("Drive Blackbox Lazarus ditemukan! Bawa ke pemancar di Pintu Darurat.", false, 4.5f)
                    }
                }
            }
        }
    }

    private fun checkMission9Complete() {
        val hasDoc = ItemIds.DOC_SUBJECT_ZERO in readDocuments
        val hasKey = (inventory[ItemIds.BASEMENT_KEY] ?: 0) > 0
        if (hasDoc && hasKey && missionIndex < 10) {
            advanceMission(10)
        } else if (hasDoc && !hasKey) {
            pushSubtitle("Ambil Kunci Ruang Bawah Tanah tepat di samping berkas.", false, 3.5f)
        }
    }

    private fun handleDoor(doorId: String) {
        val door = map.doorsById[doorId] ?: return
        val dx = HospitalMap.wx(door.gridX + 0.5f)
        val dz = HospitalMap.wz(door.gridZ + 0.5f)

        if (!door.unlocked) {
            when (door.lockType) {
                LockType.NONE -> door.unlocked = true
                LockType.ITEM_KEY -> {
                    val req = door.requiredItemId
                    if (req != null && (inventory[req] ?: 0) > 0) {
                        unlockDoorWithLink(door)
                        door.isOpen = true
                        callbacks?.onSound(SoundEvent.DOOR_UNLOCK, dx, dz, 0.95f)
                        callbacks?.onHaptic(2)
                        val keyName = HospitalLore.items[req]?.name ?: "Kunci"
                        pushSubtitle("${door.label} dibuka dengan $keyName.", false, 3.0f)
                        if (door.id == DoorIds.BASEMENT && missionIndex < 11) {
                            advanceMission(11)
                        }
                        if (door.id == DoorIds.LAB_NORTH || door.id == DoorIds.LAB_WEST) {
                            pushSubtitle("Cari Lembar Sintesis Reagen di atas meja laboratorium.", false, 3.8f)
                        }
                    } else {
                        callbacks?.onSound(SoundEvent.DOOR_LOCKED, dx, dz, 0.8f)
                        val reqName = HospitalLore.items[req]?.name ?: "kunci khusus"
                        pushSubtitle("Terkunci. Memerlukan $reqName.", false, 2.8f)
                    }
                    return
                }
                LockType.KEYPAD -> {
                    overlay = ActiveOverlay.PUZZLE_KEYPAD
                    callbacks?.onOpenOverlay(ActiveOverlay.PUZZLE_KEYPAD)
                    return
                }
                LockType.POWER_MAGLOCK -> {
                    callbacks?.onSound(SoundEvent.DOOR_LOCKED, dx, dz, 0.8f)
                    pushSubtitle("Kunci elektromagnetik aktif. Pulihkan listrik di Ruang Generator.", false, 3.5f)
                    return
                }
                LockType.LAB_PUZZLE -> {
                    callbacks?.onSound(SoundEvent.DOOR_LOCKED, dx, dz, 0.8f)
                    pushSubtitle("Tersegel kunci kimia. Gunakan Alat Sintesis Reagen.", false, 3.2f)
                    return
                }
            }
        }

        door.isOpen = !door.isOpen
        callbacks?.onSound(SoundEvent.DOOR_CREAK, dx, dz, 0.72f)
        callbacks?.onHaptic(1)
        noiseLevel = max(noiseLevel, if (player.crouching) 0.25f else 0.58f)
        if (monster.active && hypot(monster.x - dx, monster.z - dz) < 11f && !player.crouching) {
            alertMonsterTo(dx, dz)
        }
        if (door.isOpen) {
            maybeTriggerScare(chance = 0.20f, allowCorridor = true, allowFace = true)
        }
    }

    private fun unlockDoorWithLink(door: DoorState) {
        door.unlocked = true
        door.linkedDoorId?.let { linked ->
            map.doorsById[linked]?.unlocked = true
        }
    }

    private fun handleEnterHiding(spotId: String) {
        val spot = map.hidingSpots.firstOrNull { it.id == spotId } ?: return
        seenEnteringHiding = monster.active &&
            (monster.state == MonsterState.CHASE || monster.state == MonsterState.ATTACK) &&
            hypot(monster.x - player.x, monster.z - player.z) < 8.5f &&
            map.hasLineOfSight(monster.x, monster.z, player.x, player.z, 9.5f)
        player.hidingSpotId = spot.id
        player.x = spot.x
        player.z = spot.z
        player.yaw = spot.lookYaw
        player.pitch = 0f
        player.vx = 0f
        player.vz = 0f
        player.sprinting = false
        player.flashlightOn = false
        quickTurnRemaining = 0f
        callbacks?.onSound(SoundEvent.DOOR_CREAK, spot.x, spot.z, 0.55f)
        callbacks?.onHaptic(1)
        if (seenEnteringHiding) {
            pushSubtitle("Ia melihatmu masuk! Cepat keluar!", true, 2.5f)
        }
    }

    fun submitKeypad(code: String): Boolean = synchronized(stateLock) {
        if (code == HospitalLore.GENERATOR_KEYPAD_CODE) {
            keypadSolved = true
            map.doorsById[DoorIds.GENERATOR]?.apply { unlocked = true; isOpen = true }
            callbacks?.onSound(SoundEvent.KEYPAD_OK)
            callbacks?.onSound(SoundEvent.DOOR_UNLOCK)
            callbacks?.onHaptic(2)
            overlay = ActiveOverlay.NONE
            pushSubtitle("Ruang Generator terbuka. Seimbangkan sakelar ke tepat 110 kW.", false, 4.0f)
            return true
        }
        callbacks?.onSound(SoundEvent.KEYPAD_ERROR)
        callbacks?.onHaptic(2)
        return false
    }

    fun submitGenerator(selectedIndices: Set<Int>): Boolean = synchronized(stateLock) {
        val total = selectedIndices.sumOf { idx -> HospitalLore.GENERATOR_BREAKERS_KW.getOrElse(idx) { 0 } }
        if (total == HospitalLore.GENERATOR_TARGET_KW) {
            generatorSolved = true
            powerRestored = true
            map.doorsById[DoorIds.OR_FROM_ER]?.unlocked = true
            map.doorsById[DoorIds.OR_FROM_HALL]?.unlocked = true
            overlay = ActiveOverlay.NONE
            cameraShake = 0.55f
            callbacks?.onSound(SoundEvent.GENERATOR_START)
            callbacks?.onHaptic(3)

            // Awaken Subject Zero safely far away in the east wing!
            monster.active = true
            monster.x = HospitalMap.wx(22.0f)
            monster.z = HospitalMap.wz(7.0f)
            monster.state = MonsterState.PATROL
            monster.path = emptyList()
            monster.patrolIndex = 0
            callbacks?.onSound(SoundEvent.MONSTER_ROAR, monster.x, monster.z, 0.9f)

            advanceMission(6)
            pushSubtitle("Listrik pulih! Kunci magnetik Ruang Operasi terbuka.", false, 3.8f)
            pushSubtitle("…Tunggu. Sesuatu baru saja meraung dari sayap timur.", true, 4.2f)
            return true
        }
        callbacks?.onSound(SoundEvent.KEYPAD_ERROR)
        callbacks?.onHaptic(1)
        return false
    }

    fun submitLabReagents(sequence: List<String>): Boolean = synchronized(stateLock) {
        if (sequence == HospitalLore.LAB_REAGENT_SOLUTION) {
            labPuzzleSolved = true
            map.doorsById[DoorIds.LAB_VAULT]?.apply { unlocked = true; isOpen = true }
            overlay = ActiveOverlay.NONE
            emergencyOverrideTimer = 18f
            cameraShake = 0.4f
            callbacks?.onSound(SoundEvent.KEYPAD_OK)
            callbacks?.onSound(SoundEvent.ALARM, map.reagentStationPos.first, map.reagentStationPos.second, 0.95f)
            callbacks?.onHaptic(3)

            // Ensure monster hunts near the lab for Mission 8 (never teleporting right onto player!)
            if (!monster.active) {
                monster.active = true
                monster.x = HospitalMap.wx(10.0f)
                monster.z = HospitalMap.wz(7.0f)
            }
            alertMonsterTo(HospitalMap.wx(19.5f), HospitalMap.wz(11.0f))
            mission8EvadeTimer = 10.5f
            advanceMission(8)
            pushSubtitle("Brankas terbuka — alarm berbunyi! Sembunyi atau menjauh dari Subjek Nol!", true, 5.0f)
            return true
        }
        callbacks?.onSound(SoundEvent.KEYPAD_ERROR)
        callbacks?.onHaptic(2)
        return false
    }

    fun chooseExit(broadcastEvidence: Boolean) = synchronized(stateLock) {
        overlay = ActiveOverlay.NONE
        val type = if (broadcastEvidence && (inventory[ItemIds.BLACKBOX_DRIVE] ?: 0) > 0) {
            EndingType.TRUTH_REVEALED
        } else if ((inventory[ItemIds.BLACKBOX_DRIVE] ?: 0) > 0) {
            EndingType.SILENT_WITNESS
        } else {
            EndingType.ESCAPED_ALONE
        }
        triggerEnding(type)
    }

    private fun triggerEnding(type: EndingType) {
        ending = type
        screen = GameScreen.ENDING
        overlay = ActiveOverlay.NONE
        inputMoveX = 0f
        inputMoveY = 0f
        callbacks?.onHaptic(2)
        callbacks?.onEndingReached(type, elapsedSeconds)
    }

    fun useItem(itemId: String): Boolean = synchronized(stateLock) {
        val count = inventory[itemId] ?: 0
        if (count <= 0) return false
        return when (itemId) {
            ItemIds.BATTERY -> {
                if (player.battery >= 99f) {
                    callbacks?.onToast("Baterai senter sudah penuh.")
                    false
                } else {
                    removeItem(itemId)
                    player.battery = (player.battery + 45f).coerceAtMost(100f)
                    callbacks?.onSound(SoundEvent.PICKUP)
                    callbacks?.onHaptic(1)
                    callbacks?.onToast("Senter terisi hingga ${player.battery.toInt()}%.")
                    true
                }
            }
            ItemIds.MEDKIT -> {
                if (player.health >= 99f) {
                    callbacks?.onToast("Darah sudah penuh.")
                    false
                } else {
                    removeItem(itemId)
                    player.health = (player.health + 60f).coerceAtMost(100f)
                    callbacks?.onSound(SoundEvent.PICKUP)
                    callbacks?.onHaptic(1)
                    callbacks?.onToast("Luka dibalut. Darah: ${player.health.toInt()}%.")
                    true
                }
            }
            else -> {
                val def = HospitalLore.items[itemId]
                if (def?.category?.name == "DOCUMENT") {
                    overlay = ActiveOverlay.DOCUMENT
                    callbacks?.onOpenOverlay(ActiveOverlay.DOCUMENT, itemId)
                    true
                } else if (def?.category?.name == "TAPE") {
                    playTape(itemId)
                    overlay = ActiveOverlay.NONE
                    true
                } else {
                    callbacks?.onToast("${def?.name ?: "Item"} digunakan otomatis pada kunci yang sesuai.")
                    false
                }
            }
        }
    }

    fun playTape(tapeId: String) = synchronized(stateLock) {
        val tape = HospitalLore.tapes[tapeId] ?: return
        playedTapes += tapeId
        callbacks?.onSound(SoundEvent.TAPE_CLICK)
        subtitleQueue.clear()
        currentSubtitle = null
        activeTapeId = tape.id
        activeTapeTitle = tape.title
        activeTapeElapsed = 0f
        activeTapeDuration = tape.transcript.sumOf { it.durationSec.toDouble() }.toFloat().coerceAtLeast(1f)
        for (line in tape.transcript) {
            pushSubtitle("[${line.speaker}] ${line.text}", false, line.durationSec, fromTapeId = tape.id)
        }
    }

    private fun addItem(id: String) {
        inventory[id] = (inventory[id] ?: 0) + 1
    }

    private fun removeItem(id: String) {
        val cur = (inventory[id] ?: 0) - 1
        if (cur <= 0) inventory.remove(id) else inventory[id] = cur
    }

    private fun advanceMission(nextIndex: Int) {
        if (nextIndex <= missionIndex || nextIndex > 12) return
        missionIndex = nextIndex
        val m = missions[missionIndex - 1]
        showObjectiveBanner("MISI ${m.index} — ${m.title.uppercase()}")
        callbacks?.onCheckpointReached()
    }

    private fun showObjectiveBanner(text: String) {
        objectiveBanner = text
        objectiveBannerTimer = 3.8f
    }

    private fun pushSubtitle(text: String, warning: Boolean, duration: Float, fromTapeId: String? = null) {
        val line = SubtitleLine(text, warning, duration, fromTapeId)
        if (currentSubtitle == null) currentSubtitle = line
        else subtitleQueue.addLast(line)
    }

    private fun triggerOnce(id: String, action: () -> Unit) {
        if (triggeredEvents.add(id)) action()
    }

    private fun triggerGlassSilhouette() {
        triggerOnce("nurse_silhouette") {
            silhouette.active = true
            silhouette.x = HospitalMap.wx(11.4f)
            silhouette.z = HospitalMap.wz(6.55f)
            silhouette.yaw = (PI / 2.0).toFloat()
            silhouette.timer = 2.6f
            callbacks?.onSound(SoundEvent.WHISPER, silhouette.x, silhouette.z, 0.85f)
            pushSubtitle("[BISIKAN] …jangan nyalakan lampunya…", true, 3.0f)
        }
    }

    fun alertMonsterTo(x: Float, z: Float) {
        if (!monster.active) return
        if (monster.state == MonsterState.CHASE || monster.state == MonsterState.ATTACK) return
        monster.state = MonsterState.INVESTIGATE
        monster.lastKnownX = x
        monster.lastKnownZ = z
        monster.targetX = x
        monster.targetZ = z
        monster.repathTimer = 0f
    }

    /** While the cinematic loading screen is up, the world is frozen so nothing can happen unseen. */
    @Volatile
    var frozenForLoading: Boolean = false

    fun step(rawDt: Float) {
        if (frozenForLoading) return
        stepInternal(rawDt)
    }

    private fun stepInternal(rawDt: Float) = synchronized(stateLock) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        worldTime += dt

        when (screen) {
            GameScreen.MAIN_MENU -> updateMenuCamera()
            GameScreen.TRAILER -> {
                trailerTime += dt
                updateScareTimers(dt)
                cameraShake = (cameraShake - dt * 1.9f).coerceAtLeast(0f)
                blackoutFlash = (blackoutFlash - dt * 1.8f).coerceAtLeast(0f)
                if (trailerTime >= TRAILER_DURATION) {
                    stageMainMenu()
                } else {
                    updateTrailerCamera()
                }
            }
            GameScreen.JUMPSCARE -> {
                jumpscareTimer += dt
                monster.animTime += dt * 4.8f
                cameraShake = 1.0f
                tension = 1.0f
                val fx = sin(player.yaw)
                val fz = -cos(player.yaw)
                monster.x = player.x + fx * 0.90f
                monster.z = player.z + fz * 0.90f
                monster.yaw = atan2(-fx, fz)
                camX = player.x + sin(worldTime * 68f) * 0.06f
                camY = 1.66f + cos(worldTime * 74f) * 0.05f
                camZ = player.z + cos(worldTime * 59f) * 0.06f
                camYaw = player.yaw + sin(worldTime * 51f) * 0.12f
                camPitch = 0.06f + sin(worldTime * 62f) * 0.10f
                camRoll = sin(worldTime * 43f) * 0.18f
                if (jumpscareTimer >= jumpscareDuration) {
                    screen = GameScreen.GAME_OVER
                    damageFlash = 0.85f
                    cameraShake = 0f
                }
            }
            GameScreen.PLAYING -> {
                if (overlay == ActiveOverlay.NONE) {
                    elapsedSeconds += dt
                    updateDoors(dt)
                    updatePlayer(dt)
                    updateFlashlight(dt)
                    updateMonster(dt)
                    updateSilhouette(dt)
                    updateScareTimers(dt)
                    updateEventsAndMissions(dt)
                    updateAtmosphere(dt)
                    updateSubtitles(dt)
                    updateInteractPrompt()
                    updatePlayerCamera(dt)
                }
            }
            else -> Unit
        }
    }

    private fun updateMenuCamera() {
        val t = worldTime
        camX = map.menuCamPos.first + sin(t * 0.28f) * 0.34f
        camY = map.menuCamPos.second + sin(t * 0.72f) * 0.032f
        camZ = map.menuCamPos.third + cos(t * 0.21f) * 0.24f
        camYaw = -0.20f + sin(t * 0.19f) * 0.055f
        camPitch = 0.01f + cos(t * 0.54f) * 0.014f
        camRoll = sin(t * 0.31f) * 0.007f
    }

    private fun updateTrailerCamera() {
        val t = trailerTime
        when {
            // 0.0-5.0s: "Aku tidak ingat... bagaimana bisa terbangun di sini."
            t < 5.0f -> {
                val u = t / 5.0f
                camX = lerp(HospitalMap.wx(2.0f), HospitalMap.wx(3.2f), u)
                camY = 1.54f + sin(t * 1.3f) * 0.03f
                camZ = lerp(HospitalMap.wz(3.6f), HospitalMap.wz(2.2f), u)
                camYaw = lerp(0.35f, 1.12f, u)
                camPitch = -0.05f
                tension = 0.14f
            }
            // 5.0-9.5s: "...di tempat yang seharusnya sudah ditutup bertahun-tahun lalu."
            t < 9.5f -> {
                val u = (t - 5.0f) / 4.5f
                camX = lerp(HospitalMap.wx(3.0f), HospitalMap.wx(15.5f), u)
                camY = 1.58f
                camZ = HospitalMap.wz(7.0f) + sin(t * 0.9f) * 0.22f
                camYaw = (PI / 2.0).toFloat() + sin(t * 0.8f) * 0.08f
                camPitch = 0.0f
                tension = 0.30f
            }
            // 9.5-14.0s: "Listrik mati. Semua pintu... terkunci dari luar."
            t < 14.0f -> {
                val u = (t - 9.5f) / 4.5f
                camX = lerp(HospitalMap.wx(24.4f), HospitalMap.wx(26.6f), u)
                camY = 1.72f
                camZ = lerp(HospitalMap.wz(3.9f), HospitalMap.wz(1.8f), u)
                camYaw = lerp(0.55f, -0.52f, u)
                camPitch = -0.14f
                tension = 0.46f
            }
            // 14.0-16.8s: "Jangan menoleh. Tahan napasmu."
            t < 16.8f -> {
                val u = (t - 14.0f) / 2.8f
                camX = lerp(HospitalMap.wx(20.2f), HospitalMap.wx(24.8f), u)
                camY = 1.62f
                camZ = lerp(HospitalMap.wz(11.4f), HospitalMap.wz(11.5f), u)
                camYaw = (PI / 2.0).toFloat() + sin(t * 1.1f) * 0.10f
                camPitch = 0.02f
                tension = 0.64f
            }
            // 16.8-21.3s: "Mereka menyembunyikan sesuatu di bawah sini—dan sekarang ia bebas!"
            t < 21.3f -> {
                val u = (t - 16.8f) / 4.5f
                camX = lerp(HospitalMap.wx(20.0f), HospitalMap.wx(25.2f), u)
                camY = 1.60f
                camZ = HospitalMap.wz(22.0f)
                camYaw = -(PI / 2.0).toFloat()
                camPitch = 0.0f
                emergencyOverrideTimer = 1.0f
                tension = 0.84f
            }
            // 21.3-29.0s: Scream climax (21.55s) + blackout silence + "Horror Escape 3D... kabur, atau mati."
            else -> {
                val u = ((t - 21.3f) / 7.7f).coerceIn(0f, 1f)
                emergencyOverrideTimer = 1.0f
                tension = 0.98f
                monster.state = if (t >= 21.35f) MonsterState.CHASE else MonsterState.IDLE
                monster.animTime += 0.048f
                camX = HospitalMap.wx(4.9f)
                camY = 1.54f
                camZ = lerp(HospitalMap.wz(12.8f), HospitalMap.wz(8.4f), u)
                camYaw = 0f
                camPitch = 0.05f
                if (!trailerStingerPlayed && t >= 21.55f) {
                    trailerStingerPlayed = true
                    triggerMicroScare(ScareVariant.GLITCH_SNAP, 0.90f, playStinger = true)
                    cameraShake = 0.90f
                    blackoutFlash = 0.68f
                }
                // Hold cinematic dark blackout behind the title reveal from 22.8s onward
                if (t >= 22.8f) {
                    val fadeAmt = ((t - 22.8f) / 0.9f).coerceIn(0f, 1f)
                    blackoutFlash = maxOf(blackoutFlash, lerp(0.55f, 0.94f, fadeAmt))
                }
            }
        }
        val shakeX = if (cameraShake > 0f) sin(worldTime * 57f) * 0.04f * cameraShake else 0f
        camX += shakeX
        camRoll = sin(t * 0.6f) * 0.015f + (if (cameraShake > 0f) sin(worldTime * 49f) * 0.06f * cameraShake else 0f)
    }

    private fun updateDoors(dt: Float) {
        for (door in map.doors) {
            val target = if (door.isOpen) 1f else 0f
            if (door.openAmount != target) {
                val speed = 2.6f
                door.openAmount = if (door.openAmount < target) {
                    min(target, door.openAmount + speed * dt)
                } else {
                    max(target, door.openAmount - speed * dt)
                }
            }
        }
    }

    private fun updatePlayer(dt: Float) {
        // Smooth camera look inertia
        val lookSmooth = (1f - kotlin.math.exp(-26f * dt))
        val applyYaw = pendingLookYaw
        val applyPitch = pendingLookPitch
        pendingLookYaw = 0f
        pendingLookPitch = 0f
        lookVelYaw += (applyYaw - lookVelYaw * lookSmooth)
        lookVelPitch += (applyPitch - lookVelPitch * lookSmooth)
        val dyaw = lookVelYaw * lookSmooth
        val dpitch = lookVelPitch * lookSmooth
        lookVelYaw -= dyaw
        lookVelPitch -= dpitch

        if (quickTurnRemaining > 0f) {
            val turnStep = min(quickTurnRemaining, dt * 12.6f)
            player.yaw = normalizeAngle(player.yaw + turnStep)
            quickTurnRemaining -= turnStep
            if (quickTurnRemaining <= 0f) {
                maybeTriggerScare(chance = 0.34f, allowCorridor = true, allowFace = true)
            }
        }
        player.yaw = normalizeAngle(player.yaw + dyaw)
        player.pitch = (player.pitch + dpitch).coerceIn(-1.12f, 1.12f)
        player.breathPhase += dt * (1.8f + tension * 3.8f)
        noiseLevel = (noiseLevel - dt * 1.15f).coerceAtLeast(0f)

        val hidingId = player.hidingSpotId
        if (hidingId != null) {
            // Clamp view when peeking through locker slats
            val spot = map.hidingSpots.firstOrNull { it.id == hidingId }
            if (spot != null) {
                val diff = normalizeAngle(player.yaw - spot.lookYaw).coerceIn(-0.62f, 0.62f)
                player.yaw = normalizeAngle(spot.lookYaw + diff)
            }
            player.stamina = (player.stamina + 22f * dt).coerceAtMost(100f)
            return
        }

        val rawX = inputMoveX.coerceIn(-1f, 1f)
        val rawY = inputMoveY.coerceIn(-1f, 1f)
        val mag = hypot(rawX, rawY)
        val dirX = if (mag > 1f) rawX / mag else rawX
        val dirY = if (mag > 1f) rawY / mag else rawY

        val wantsSprint = (inputSprintHeld || mag > 0.94f && rawY > 0.72f) && rawY > 0.25f && !player.crouching
        if (wantsSprint && !player.exhausted && player.stamina > 1f) {
            player.sprinting = true
            player.stamina = (player.stamina - 24f * dt).coerceAtLeast(0f)
            if (player.stamina <= 0.5f) {
                player.exhausted = true
                player.sprinting = false
            }
        } else {
            player.sprinting = false
            val regen = if (mag < 0.1f) 22f else 13f
            player.stamina = (player.stamina + regen * dt).coerceAtMost(100f)
            if (player.exhausted && player.stamina >= 28f) player.exhausted = false
        }

        val maxSpeed = when {
            player.sprinting -> SPRINT_SPEED
            player.crouching -> CROUCH_SPEED
            else -> WALK_SPEED
        }

        val fx = sin(player.yaw)
        val fz = -cos(player.yaw)
        val rx = cos(player.yaw)
        val rz = sin(player.yaw)

        val wishVx = (fx * dirY + rx * dirX) * maxSpeed
        val wishVz = (fz * dirY + rz * dirX) * maxSpeed
        val accel = if (mag > 0.05f) 11.5f else 14.0f
        val blend = 1f - kotlin.math.exp(-accel * dt)
        player.vx += (wishVx - player.vx) * blend
        player.vz += (wishVz - player.vz) * blend

        val oldX = player.x
        val oldZ = player.z
        val resolved = map.resolveMovement(oldX, oldZ, oldX + player.vx * dt, oldZ + player.vz * dt, HospitalMap.PLAYER_RADIUS, forMonster = false)
        player.x = resolved.first
        player.z = resolved.second

        val moved = hypot(player.x - oldX, player.z - oldZ)
        player.movedDistance += moved
        val speed = if (dt > 0f) moved / dt else 0f

        // Smooth crouch transition
        val targetEye = if (player.crouching) 1.04f else 1.62f
        player.eyeHeight += (targetEye - player.eyeHeight) * (1f - kotlin.math.exp(-9f * dt))

        // Natural head bob & lateral sway
        val targetBob = (speed / WALK_SPEED).coerceIn(0f, 1.55f)
        player.headBobAmount += (targetBob - player.headBobAmount) * (1f - kotlin.math.exp(-10f * dt))
        if (speed > 0.25f) {
            player.headBobPhase += dt * (if (player.sprinting) 12.8f else if (player.crouching) 6.4f else 8.8f)
        }
        val targetSway = -dirX * 0.022f - dyaw * 0.16f
        player.swayX += (targetSway - player.swayX) * (1f - kotlin.math.exp(-8f * dt))

        // Footsteps & surface noise
        val stride = if (player.sprinting) 1.55f else if (player.crouching) 1.15f else 1.38f
        player.stepAccumulator += moved
        if (player.stepAccumulator >= stride) {
            player.stepAccumulator -= stride
            val surface = map.getSurface(player.x, player.z)
            val sfx = when (surface) {
                SurfaceType.TILE -> SoundEvent.FOOTSTEP_TILE
                SurfaceType.WET_TILE -> SoundEvent.FOOTSTEP_WET
                SurfaceType.CONCRETE -> SoundEvent.FOOTSTEP_CONCRETE
                SurfaceType.METAL -> SoundEvent.FOOTSTEP_METAL
            }
            val vol = if (player.sprinting) 0.78f else if (player.crouching) 0.24f else 0.48f
            noiseLevel = max(noiseLevel, if (player.sprinting) 1.0f else if (player.crouching) 0.22f else 0.52f)
            callbacks?.onSound(sfx, player.x, player.z, vol)

            // Monster hearing
            if (monster.active && !player.crouching) {
                val hearRange = if (player.sprinting) 16.5f else 6.2f
                if (hypot(monster.x - player.x, monster.z - player.z) < hearRange) {
                    alertMonsterTo(player.x, player.z)
                }
            }
        }
    }

    private fun updateFlashlight(dt: Float) {
        if (!player.hasFlashlight || !player.flashlightOn) {
            player.flashlightFlicker = 0f
            if (player.hasFlashlight) flashlightOffSec += dt
            return
        }
        flashlightOffSec = 0f
        val drain = if (player.flashlightFocused) 1.05f else 0.62f // ~2.5 min per full battery + 7 pickups
        player.battery = (player.battery - drain * dt).coerceAtLeast(0f)
        if (player.battery <= 0f) {
            player.flashlightOn = false
            player.flashlightFlicker = 0f
            callbacks?.onSound(SoundEvent.FLASHLIGHT_CLICK)
            pushSubtitle("Baterai senter habis! Isi ulang di Inventaris.", true, 3.2f)
            return
        }
        player.flashlightFlicker = when {
            player.battery < 10f -> if (sin(worldTime * 37f) + sin(worldTime * 19f) > 0.35f) 0.85f else 0.14f
            player.battery < 22f -> if (sin(worldTime * 23f) > -0.45f) 0.96f else 0.35f
            else -> 1f
        }
    }

    private fun updateMonster(dt: Float) {
        if (!monster.active) {
            lastMonsterSawPlayer = false
            return
        }
        monster.animTime += dt * (1f + monster.speed * 0.55f)
        monster.attackCooldown = (monster.attackCooldown - dt).coerceAtLeast(0f)
        monster.repathTimer = (monster.repathTimer - dt).coerceAtLeast(0f)
        monster.stateTimer += dt

        val dx = player.x - monster.x
        val dz = player.z - monster.z
        val distToPlayer = hypot(dx, dz)

        // Check visibility
        val hidingInvisible = player.hidingSpotId != null && !seenEnteringHiding
        val visionRange = when {
            hidingInvisible -> 0f
            player.flashlightOn && player.flashlightFocused -> 19.5f
            player.flashlightOn -> 15.5f
            player.crouching -> 5.8f
            else -> 8.5f
        }
        val angleToPlayer = atan2(dx, -dz)
        val angleDiff = abs(normalizeAngle(angleToPlayer - monster.yaw))
        val inCone = angleDiff < 1.18f || distToPlayer < 2.9f
        val canSeePlayer = !hidingInvisible &&
            distToPlayer <= visionRange &&
            inCone &&
            map.hasLineOfSight(monster.x, monster.z, player.x, player.z, visionRange)
        lastMonsterSawPlayer = canSeePlayer

        // State transitions
        when (monster.state) {
            MonsterState.IDLE -> {
                monster.speed = 0f
                if (monster.stateTimer > 1.5f) {
                    monster.state = MonsterState.PATROL
                    monster.stateTimer = 0f
                }
            }
            MonsterState.PATROL -> {
                if (canSeePlayer) enterChase()
                else {
                    val wp = map.patrolWaypoints[monster.patrolIndex % map.patrolWaypoints.size]
                    monster.targetX = wp.first
                    monster.targetZ = wp.second
                    moveMonsterAlongPath(dt, 2.05f)
                    if (hypot(monster.x - wp.first, monster.z - wp.second) < 1.1f) {
                        monster.patrolIndex = (monster.patrolIndex + 1) % map.patrolWaypoints.size
                        monster.state = MonsterState.IDLE
                        monster.stateTimer = 0f
                    }
                }
            }
            MonsterState.INVESTIGATE -> {
                if (canSeePlayer) enterChase()
                else {
                    monster.targetX = monster.lastKnownX
                    monster.targetZ = monster.lastKnownZ
                    moveMonsterAlongPath(dt, 2.9f)
                    if (hypot(monster.x - monster.lastKnownX, monster.z - monster.lastKnownZ) < 1.15f || monster.stateTimer > 14f) {
                        monster.state = MonsterState.SEARCH
                        monster.stateTimer = 0f
                    }
                }
            }
            MonsterState.SEARCH -> {
                monster.speed = 0f
                monster.headYawOffset = sin(monster.stateTimer * 2.4f) * 0.95f
                if (canSeePlayer) {
                    monster.headYawOffset = 0f
                    enterChase()
                } else if (monster.stateTimer > 4.6f) {
                    monster.headYawOffset = 0f
                    monster.state = MonsterState.RETURN
                    monster.stateTimer = 0f
                    monster.repathTimer = 0f
                }
            }
            MonsterState.CHASE -> {
                monster.headYawOffset = sin(worldTime * 11f) * 0.08f
                if (canSeePlayer || (player.hidingSpotId != null && seenEnteringHiding)) {
                    monster.lastKnownX = player.x
                    monster.lastKnownZ = player.z
                    monster.stateTimer = 0f
                }
                monster.targetX = monster.lastKnownX
                monster.targetZ = monster.lastKnownZ
                val chaseSpeed = if (missionIndex >= 11) 4.15f else 3.95f
                moveMonsterAlongPath(dt, chaseSpeed)

                val attackDist = if (player.hidingSpotId != null && seenEnteringHiding) 2.25f else 1.48f
                if (distToPlayer <= attackDist && monster.attackCooldown <= 0f) {
                    monster.state = MonsterState.ATTACK
                    monster.stateTimer = 0f
                    performMonsterAttack()
                } else if (monster.stateTimer > 5.5f && !canSeePlayer) {
                    monster.state = MonsterState.SEARCH
                    monster.stateTimer = 0f
                }
            }
            MonsterState.ATTACK -> {
                monster.speed = 0f
                monster.yaw = angleToPlayer
                if (monster.stateTimer > 0.75f) {
                    monster.state = MonsterState.CHASE
                    monster.stateTimer = 0f
                }
            }
            MonsterState.RETURN -> {
                if (canSeePlayer) enterChase()
                else {
                    val nearestIdx = map.patrolWaypoints.indices.minByOrNull { idx ->
                        val wp = map.patrolWaypoints[idx]
                        hypot(monster.x - wp.first, monster.z - wp.second)
                    } ?: 0
                    val wp = map.patrolWaypoints[nearestIdx]
                    monster.targetX = wp.first
                    monster.targetZ = wp.second
                    moveMonsterAlongPath(dt, 2.3f)
                    if (hypot(monster.x - wp.first, monster.z - wp.second) < 1.2f) {
                        monster.patrolIndex = nearestIdx
                        monster.state = MonsterState.PATROL
                        monster.stateTimer = 0f
                    }
                }
            }
        }

        // Monster pushes unlocked doors open smoothly
        val mCell = HospitalMap.toCell(monster.x) to HospitalMap.toCell(monster.z)
        map.doorsByCell[mCell]?.let { d ->
            if (d.unlocked && !d.isOpen) {
                d.isOpen = true
                callbacks?.onSound(SoundEvent.DOOR_CREAK, monster.x, monster.z, 0.75f)
            }
        }
        // Check one cell ahead too
        val aheadCell = HospitalMap.toCell(monster.x + sin(monster.yaw) * 1.1f) to
            HospitalMap.toCell(monster.z - cos(monster.yaw) * 1.1f)
        map.doorsByCell[aheadCell]?.let { d ->
            if (d.unlocked && !d.isOpen) {
                d.isOpen = true
                callbacks?.onSound(SoundEvent.DOOR_CREAK, monster.x, monster.z, 0.75f)
            }
        }

        // Heavy spatial footsteps
        if (monster.speed > 0.4f) {
            monster.stepTimer += dt * monster.speed
            if (monster.stepTimer >= 1.5f) {
                monster.stepTimer -= 1.5f
                if (distToPlayer < 22f) {
                    callbacks?.onSound(SoundEvent.MONSTER_STEP, monster.x, monster.z, (1f - distToPlayer / 22f).coerceIn(0.15f, 0.9f))
                }
            }
        }
    }

    private fun enterChase() {
        val wasChasing = monster.state == MonsterState.CHASE || monster.state == MonsterState.ATTACK
        monster.state = MonsterState.CHASE
        monster.stateTimer = 0f
        monster.lastKnownX = player.x
        monster.lastKnownZ = player.z
        monster.repathTimer = 0f
        if (!wasChasing) {
            callbacks?.onSound(SoundEvent.MONSTER_ROAR, monster.x, monster.z, 1f)
            callbacks?.onHaptic(2)
        }
    }

    private fun performMonsterAttack() {
        monster.attackCooldown = 2.1f
        player.hidingSpotId = null
        seenEnteringHiding = false
        player.health = (player.health - 55f).coerceAtLeast(0f)
        damageFlash = 1f
        cameraShake = 0.85f
        if (player.health <= 0f) {
            screen = GameScreen.JUMPSCARE
            jumpscareTimer = 0f
            microScareVariant = ScareVariant.NONE
            phantom.active = false
            val variants = arrayOf(ScareVariant.FACE_LUNGE, ScareVariant.GLITCH_SNAP, ScareVariant.DOUBLE_FLASH)
            jumpscareVariant = variants[scareRng.nextInt(variants.size)]
            jumpscareDuration = 1.28f + scareRng.nextFloat() * 0.44f
            callbacks?.onSound(SoundEvent.JUMPSCARE, volume = 1f)
            callbacks?.onHaptic(3)
        } else {
            callbacks?.onSound(SoundEvent.HURT, volume = 0.95f)
            callbacks?.onHaptic(3)
            if (scareRng.nextFloat() < 0.48f) {
                val hitVar = if (scareRng.nextBoolean()) ScareVariant.GLITCH_SNAP else ScareVariant.SIDE_PEEK_RIGHT
                triggerMicroScare(hitVar, 0.36f, playStinger = true)
            }
            pushSubtitle("Ia mencakarmu! Cepat lari atau bersembunyi!", true, 2.8f)
        }
    }

    private fun moveMonsterAlongPath(dt: Float, desiredSpeed: Float) {
        if (monster.repathTimer <= 0f || monster.path.isEmpty() || monster.pathIndex >= monster.path.size) {
            val sx = HospitalMap.toCell(monster.x)
            val sz = HospitalMap.toCell(monster.z)
            val gx = HospitalMap.toCell(monster.targetX)
            val gz = HospitalMap.toCell(monster.targetZ)
            monster.path = map.findPath(sx, sz, gx, gz, ignoreLocks = false)
            monster.pathIndex = if (monster.path.size > 1) 1 else 0
            monster.repathTimer = 0.45f
        }
        val (wx, wz) = if (monster.pathIndex < monster.path.size) {
            val cell = monster.path[monster.pathIndex]
            HospitalMap.wx(cell.first + 0.5f) to HospitalMap.wz(cell.second + 0.5f)
        } else {
            monster.targetX to monster.targetZ
        }
        val dx = wx - monster.x
        val dz = wz - monster.z
        val dist = hypot(dx, dz)
        if (dist < 0.45f && monster.pathIndex < monster.path.size - 1) {
            monster.pathIndex++
        }
        if (dist > 0.05f) {
            val targetYaw = atan2(dx, -dz)
            val diff = normalizeAngle(targetYaw - monster.yaw)
            monster.yaw = normalizeAngle(monster.yaw + diff * (1f - kotlin.math.exp(-8f * dt)))
            monster.speed += (desiredSpeed - monster.speed) * (1f - kotlin.math.exp(-6.5f * dt))
            val nx = monster.x + (dx / dist) * monster.speed * dt
            val nz = monster.z + (dz / dist) * monster.speed * dt
            val resolved = map.resolveMovement(monster.x, monster.z, nx, nz, HospitalMap.MONSTER_RADIUS, forMonster = true)
            monster.x = resolved.first
            monster.z = resolved.second
        } else {
            monster.speed = 0f
        }
    }

    private fun updateSilhouette(dt: Float) {
        if (!silhouette.active) return
        silhouette.timer -= dt
        silhouette.x += 2.3f * dt
        if (silhouette.timer <= 0f) silhouette.active = false
    }

    private fun updateScareTimers(dt: Float) {
        if (microScareVariant != ScareVariant.NONE) {
            microScareTimer += dt
            if (microScareTimer >= microScareDuration) {
                microScareVariant = ScareVariant.NONE
                microScareTimer = 0f
            }
        }
        if (phantom.active) {
            phantom.timer += dt
            val d = hypot(phantom.x - player.x, phantom.z - player.z)
            if (phantom.timer >= phantom.duration || (screen == GameScreen.PLAYING && d < 1.9f)) {
                phantom.active = false
            }
        }
        if (screen == GameScreen.PLAYING) {
            scareCooldown -= dt
            if (scareCooldown <= -4f && tension < 0.35f) {
                val lullChance = if (scareCooldown < -26f) 1f else dt * 0.085f
                maybeTriggerScare(chance = lullChance, allowCorridor = true, allowFace = true)
            }
        }
    }

    private fun triggerMicroScare(variant: ScareVariant, duration: Float, playStinger: Boolean) {
        microScareVariant = variant
        microScareTimer = 0f
        microScareDuration = duration
        if (playStinger) {
            callbacks?.onSound(SoundEvent.STINGER, volume = 0.92f)
        }
    }

    private fun maybeTriggerScare(chance: Float, allowCorridor: Boolean, allowFace: Boolean) {
        if (screen != GameScreen.PLAYING || overlay != ActiveOverlay.NONE) return
        if (elapsedSeconds < 18f || !player.hasFlashlight || missionIndex < 3) return
        if (scareCooldown > 0f || microScareVariant != ScareVariant.NONE || phantom.active) return
        if (blackoutTimer > 0f || monster.state == MonsterState.CHASE || monster.state == MonsterState.ATTACK) return
        if (scareRng.nextFloat() >= chance) return

        // 26% chance of audio-only directional fakeout behind the player so scares stay truly unpredictable
        if (scareRng.nextFloat() < 0.26f) {
            val bx = player.x - sin(player.yaw) * 2.5f + (scareRng.nextFloat() - 0.5f) * 1.4f
            val bz = player.z + cos(player.yaw) * 2.5f + (scareRng.nextFloat() - 0.5f) * 1.4f
            val ev = if (scareRng.nextBoolean()) SoundEvent.WHISPER else SoundEvent.MONSTER_STEP
            callbacks?.onSound(ev, bx, bz, 0.90f)
            tension = max(tension, 0.42f)
            scareCooldown = if (monster.active) 9f + scareRng.nextFloat() * 11f else 15f + scareRng.nextFloat() * 15f
            return
        }

        val candidates = ArrayList<ScareVariant>(5)
        if (allowCorridor) candidates += ScareVariant.CORRIDOR_FLASH
        if (allowFace) {
            candidates += ScareVariant.SIDE_PEEK_LEFT
            candidates += ScareVariant.SIDE_PEEK_RIGHT
            candidates += ScareVariant.GLITCH_SNAP
            if (monster.active) candidates += ScareVariant.DOUBLE_FLASH
        }
        if (candidates.isEmpty()) return
        val filtered = if (candidates.size > 1) candidates.filter { it != lastScareVariant } else candidates
        var chosen = filtered[scareRng.nextInt(filtered.size)]

        if (chosen == ScareVariant.CORRIDOR_FLASH) {
            if (!spawnCorridorPhantom()) {
                chosen = if (scareRng.nextBoolean()) ScareVariant.SIDE_PEEK_LEFT else ScareVariant.SIDE_PEEK_RIGHT
            }
        }

        when (chosen) {
            ScareVariant.CORRIDOR_FLASH -> {
                blackoutTimer = 0.42f
                cameraShake = 0.28f
                tension = max(tension, 0.58f)
                callbacks?.onSound(if (scareRng.nextBoolean()) SoundEvent.STINGER else SoundEvent.WHISPER, phantom.x, phantom.z, 0.95f)
                callbacks?.onHaptic(1)
            }
            ScareVariant.SIDE_PEEK_LEFT, ScareVariant.SIDE_PEEK_RIGHT -> {
                triggerMicroScare(chosen, 0.34f + scareRng.nextFloat() * 0.18f, playStinger = true)
                cameraShake = 0.42f
                tension = max(tension, 0.62f)
                callbacks?.onHaptic(2)
            }
            ScareVariant.GLITCH_SNAP -> {
                triggerMicroScare(chosen, 0.28f + scareRng.nextFloat() * 0.16f, playStinger = true)
                blackoutFlash = 0.42f
                cameraShake = 0.50f
                tension = max(tension, 0.68f)
                callbacks?.onHaptic(2)
            }
            ScareVariant.DOUBLE_FLASH -> {
                triggerMicroScare(chosen, 0.52f + scareRng.nextFloat() * 0.16f, playStinger = true)
                blackoutFlash = 0.50f
                cameraShake = 0.62f
                tension = max(tension, 0.74f)
                callbacks?.onHaptic(3)
            }
            else -> Unit
        }
        lastScareVariant = chosen
        scareCooldown = if (monster.active) {
            13f + scareRng.nextFloat() * 19f
        } else {
            22f + scareRng.nextFloat() * 24f
        }
    }

    private fun spawnCorridorPhantom(): Boolean {
        val fx = sin(player.yaw)
        val fz = -cos(player.yaw)
        for (dist in floatArrayOf(6.2f, 4.9f, 3.8f)) {
            val px = player.x + fx * dist
            val pz = player.z + fz * dist
            val tile = map.getTile(HospitalMap.toCell(px), HospitalMap.toCell(pz))
            if (tile == TileType.FLOOR && map.hasLineOfSight(player.x, player.z, px, pz, dist + 0.5f)) {
                phantom.active = true
                phantom.x = px
                phantom.z = pz
                phantom.yaw = atan2(-fx, fz)
                phantom.timer = 0f
                phantom.duration = 0.55f + scareRng.nextFloat() * 0.38f
                phantom.useLunge = scareRng.nextFloat() < 0.42f
                return true
            }
        }
        return false
    }

    private fun updateEventsAndMissions(dt: Float) {
        val area = map.getArea(player.x, player.z)
        visitedAreas += area
        if (area != lastArea) {
            lastArea = area
            maybeTriggerScare(chance = 0.26f, allowCorridor = true, allowFace = true)
        }

        // Mission 1: Wake up -> once blink clears and player moves/looks slightly
        if (missionIndex == 1 && (player.movedDistance > 1.2f || elapsedSeconds > 5.0f)) {
            advanceMission(2)
        }

        // Mission 8: Avoid the monster after Lab puzzle alarm
        if (missionIndex == 8) {
            mission8EvadeTimer = (mission8EvadeTimer - dt).coerceAtLeast(0f)
            val safeNow = !monster.active ||
                (monster.state != MonsterState.CHASE && monster.state != MonsterState.ATTACK &&
                    (player.hidingSpotId != null || hypot(monster.x - player.x, monster.z - player.z) > 10.5f))
            if (mission8EvadeTimer <= 0f && safeNow) {
                advanceMission(9)
                pushSubtitle("Alarm sudah reda. Periksa bagian dalam Brankas Lab.", false, 4.0f)
            }
        }

        // Mission 11 -> 12: Reaching the west end of the Underground Tunnel / Final Exit
        if (missionIndex == 11 && area == AreaId.FINAL_EXIT) {
            advanceMission(12)
        }

        // Scripted horror events (non-repeating!)
        if (area == AreaId.MAIN_HALLWAY && player.x > HospitalMap.wx(5.5f)) {
            triggerOnce("hall_blackout") {
                blackoutTimer = 1.9f
                blackoutFlash = 1f
                callbacks?.onSound(SoundEvent.CLANG, HospitalMap.wx(13f), HospitalMap.wz(7f), 0.78f)
                pushSubtitle("Lampunya berkedip padam… ada sesuatu di ujung lorong ini.", false, 3.6f)
            }
        }
        if (area == AreaId.EMERGENCY_DEPT) {
            triggerOnce("er_crash") {
                callbacks?.onSound(SoundEvent.CLANG, HospitalMap.wx(22f), HospitalMap.wz(2f), 0.85f)
                pushSubtitle("Nampan bedah terjatuh berdentang di lantai UGD yang gelap.", false, 3.4f)
            }
        }
        if (area == AreaId.MEDICAL_LAB && player.x > HospitalMap.wx(24.0f)) {
            triggerOnce("vault_tank") {
                pushSubtitle("Tabung penahanan ini dihancurkan paksa dari dalam…", true, 3.8f)
            }
        }
        if (area == AreaId.BASEMENT) {
            triggerOnce("basement_enter") {
                callbacks?.onSound(SoundEvent.MONSTER_STEP, HospitalMap.wx(24f), HospitalMap.wz(22f), 0.8f)
                pushSubtitle("Langkah kaki basah bergema dari arah terowongan bawah.", false, 3.8f)
                // Relocate monster to Basement entrance if active & far away to keep final stretch tense
                if (monster.active && hypot(monster.x - player.x, monster.z - player.z) > 26f) {
                    monster.x = HospitalMap.wx(14.5f)
                    monster.z = HospitalMap.wz(17.5f)
                    monster.path = emptyList()
                    alertMonsterTo(HospitalMap.wx(18.5f), HospitalMap.wz(17.5f))
                }
            }
        }
        if (area == AreaId.UNDERGROUND_TUNNEL && player.x < HospitalMap.wx(21.0f)) {
            triggerOnce("tunnel_chase") {
                emergencyOverrideTimer = 25f
                callbacks?.onSound(SoundEvent.ALARM, HospitalMap.wx(25f), HospitalMap.wz(21f), 0.75f)
                if (monster.active) {
                    // Alert from behind without teleporting unfairly on top of player
                    alertMonsterTo(player.x, player.z)
                }
                pushSubtitle("Jangan menoleh ke belakang — lari ke barat menuju Pintu Darurat!", true, 4.2f)
            }
        }
    }

    private fun updateAtmosphere(dt: Float) {
        wakeFade = (wakeFade - dt * 0.45f).coerceAtLeast(0f)
        damageFlash = (damageFlash - dt * 1.4f).coerceAtLeast(0f)
        blackoutFlash = (blackoutFlash - dt * 1.6f).coerceAtLeast(0f)
        blackoutTimer = (blackoutTimer - dt).coerceAtLeast(0f)
        emergencyOverrideTimer = (emergencyOverrideTimer - dt).coerceAtLeast(0f)
        cameraShake = (cameraShake - dt * 1.9f).coerceAtLeast(0f)
        objectiveBannerTimer = (objectiveBannerTimer - dt).coerceAtLeast(0f)
        if (objectiveBannerTimer <= 0f) objectiveBanner = null

        val targetTension = if (!monster.active) {
            0.05f
        } else {
            val d = hypot(monster.x - player.x, monster.z - player.z)
            val distFactor = (1f - (d / 18f)).coerceIn(0f, 1f)
            when (monster.state) {
                MonsterState.CHASE, MonsterState.ATTACK -> max(0.75f, distFactor)
                MonsterState.SEARCH, MonsterState.INVESTIGATE -> max(0.35f, distFactor * 0.85f)
                else -> distFactor * 0.55f
            }
        }
        tension += (targetTension - tension) * (1f - kotlin.math.exp(-2.8f * dt))

        // Heartbeat pulse when tension rises or health is low
        val beatIntensity = max(tension, if (player.health < 50f) 0.55f else 0f)
        if (beatIntensity > 0.28f) {
            val bpm = 60f + beatIntensity * 92f
            val period = 60f / bpm
            heartbeatAccum += dt
            if (heartbeatAccum >= period) {
                heartbeatAccum -= period
                heartbeatPulse = 1f
                callbacks?.onSound(SoundEvent.HEARTBEAT, volume = (beatIntensity * 0.85f).coerceIn(0.2f, 0.9f))
            }
        }
        heartbeatPulse = (heartbeatPulse - dt * 4.2f).coerceAtLeast(0f)

        // Random subtle ambient water drips
        dripTimer -= dt
        if (dripTimer <= 0f) {
            dripTimer = 3.2f + Random.nextFloat() * 5.0f
            val area = map.getArea(player.x, player.z)
            val vol = if (area.isUnderground) 0.55f else 0.28f
            val ox = player.x + (Random.nextFloat() - 0.5f) * 10f
            val oz = player.z + (Random.nextFloat() - 0.5f) * 10f
            callbacks?.onSound(SoundEvent.DRIP, ox, oz, vol)
        }
    }

    private fun updateSubtitles(dt: Float) {
        if (activeTapeId != null) {
            activeTapeElapsed += dt
        }
        val cur = currentSubtitle
        if (cur != null) {
            val rem = cur.remainingSec - dt
            if (rem <= 0f) {
                currentSubtitle = subtitleQueue.removeFirstOrNull()
            } else {
                currentSubtitle = cur.copy(remainingSec = rem)
            }
        }
        val tid = activeTapeId
        if (tid != null) {
            val stillHasTapeLine = currentSubtitle?.fromTapeId == tid || subtitleQueue.any { it.fromTapeId == tid }
            if (!stillHasTapeLine) {
                activeTapeId = null
                activeTapeTitle = null
                activeTapeElapsed = 0f
                activeTapeDuration = 0f
            }
        }
    }

    private fun updateInteractPrompt() {
        if (player.hidingSpotId != null) {
            currentInteract = InteractPrompt(player.hidingSpotId!!, InteractTargetKind.HIDING, "KELUAR DARI LOKER")
            return
        }
        val fx = sin(player.yaw)
        val fz = -cos(player.yaw)
        var bestScore = Float.NEGATIVE_INFINITY
        var best: InteractPrompt? = null

        fun consider(tx: Float, tz: Float, range: Float, prompt: InteractPrompt) {
            val dx = tx - player.x
            val dz = tz - player.z
            val d = hypot(dx, dz)
            if (d > range || d < 0.05f) return
            val dot = (dx * fx + dz * fz) / d
            if (dot < 0.42f && d > 1.25f) return
            val score = dot * 2.2f - d * 0.65f
            if (score > bestScore) {
                bestScore = score
                best = prompt
            }
        }

        for (p in map.pickups) {
            if (p.collected) continue
            val verb = when (p.kind) {
                PickupKind.DOCUMENT -> "BACA"
                PickupKind.TAPE -> "AMBIL"
                else -> "AMBIL"
            }
            consider(p.x, p.z, INTERACT_RANGE, InteractPrompt(p.id, InteractTargetKind.PICKUP, "$verb ${p.label.uppercase()}"))
        }
        for (d in map.doors) {
            val cx = HospitalMap.wx(d.gridX + 0.5f)
            val cz = HospitalMap.wz(d.gridZ + 0.5f)
            val label = when {
                !d.unlocked && d.lockType == LockType.KEYPAD -> "KEYPAD — ${d.label.uppercase()}"
                !d.unlocked -> "BUKA KUNCI ${d.label.uppercase()}"
                d.isOpen -> "TUTUP ${d.label.uppercase()}"
                else -> "BUKA ${d.label.uppercase()}"
            }
            consider(cx, cz, INTERACT_RANGE + 0.25f, InteractPrompt(d.id, InteractTargetKind.DOOR, label, accentWarning = !d.unlocked))
        }
        for (h in map.hidingSpots) {
            consider(h.x, h.z, INTERACT_RANGE, InteractPrompt(h.id, InteractTargetKind.HIDING, "SEMBUNYI — ${h.label.uppercase()}"))
        }
        consider(
            map.generatorPanelPos.first, map.generatorPanelPos.second, INTERACT_RANGE + 0.2f,
            InteractPrompt("gen_panel", InteractTargetKind.GENERATOR_PANEL, if (generatorSolved) "GENERATOR AKTIF" else "OPERASIKAN GENERATOR"),
        )
        consider(
            map.reagentStationPos.first, map.reagentStationPos.second, INTERACT_RANGE + 0.2f,
            InteractPrompt("reagent", InteractTargetKind.REAGENT_STATION, if (labPuzzleSolved) "SEGEL SUDAH NETRAL" else "GUNAKAN ALAT SINTESIS"),
        )
        consider(
            map.exitTerminalPos.first, map.exitTerminalPos.second, INTERACT_RANGE + 0.45f,
            InteractPrompt("exit", InteractTargetKind.EXIT_TERMINAL, "KABUR DARI RUMAH SAKIT"),
        )

        currentInteract = best
    }

    private fun updatePlayerCamera(dt: Float) {
        val bobY = sin(player.headBobPhase) * 0.048f * player.headBobAmount
        val bobX = cos(player.headBobPhase * 0.5f) * 0.026f * player.headBobAmount
        val breathY = sin(player.breathPhase) * 0.012f
        val rx = cos(player.yaw)
        val rz = sin(player.yaw)
        val shakeX = if (cameraShake > 0f) sin(worldTime * 57f) * 0.045f * cameraShake else 0f
        val shakeY = if (cameraShake > 0f) cos(worldTime * 63f) * 0.045f * cameraShake else 0f
        val turnRoll = if (quickTurnRemaining > 0f) -sin(quickTurnRemaining) * 0.08f else 0f

        camX = player.x + rx * bobX + shakeX
        camY = player.eyeHeight + bobY + breathY + shakeY
        camZ = player.z + rz * bobX
        camYaw = player.yaw
        camPitch = player.pitch
        camRoll = player.swayX + turnRoll + (if (cameraShake > 0f) sin(worldTime * 49f) * 0.07f * cameraShake else 0f)
    }

    fun snapshot(): HudSnapshot = synchronized(stateLock) {
        val m = missions[(missionIndex - 1).coerceIn(0, missions.lastIndex)]
        val area = map.getArea(player.x, player.z)
        val trailerCap = if (screen == GameScreen.TRAILER) {
            HospitalLore.trailerCaptions.firstOrNull { trailerTime in it.first }?.second
        } else null

        val odx = m.targetX - player.x
        val odz = m.targetZ - player.z
        val objDist = hypot(odx, odz).toInt().coerceAtLeast(0)
        val objBearing = normalizeAngle(atan2(odx, -odz) - player.yaw)

        val monsterRelAngle = if (monster.active && tension > 0.24f) {
            val mdx = monster.x - player.x
            val mdz = monster.z - player.z
            normalizeAngle(atan2(mdx, -mdz) - player.yaw)
        } else null

        val stealth = when {
            monster.active && (monster.state == MonsterState.CHASE || monster.state == MonsterState.ATTACK || lastMonsterSawPlayer) -> StealthLevel.DETECTED
            player.hidingSpotId != null -> StealthLevel.HIDDEN
            player.sprinting || noiseLevel > 0.72f || (player.flashlightOn && player.flashlightFocused) -> StealthLevel.EXPOSED
            player.flashlightOn || noiseLevel > 0.35f || !player.crouching -> StealthLevel.CAUTIOUS
            else -> StealthLevel.SILENT
        }

        val tapeProg = if (activeTapeDuration > 0f && activeTapeId != null) {
            (activeTapeElapsed / activeTapeDuration).coerceIn(0f, 1f)
        } else 0f

        HudSnapshot(
            screen = screen,
            missionIndex = missionIndex,
            missionTitle = m.title,
            missionDirective = m.directive,
            areaId = area,
            areaName = area.displayName,
            health = player.health,
            stamina = player.stamina,
            hasFlashlight = player.hasFlashlight,
            flashlightOn = player.flashlightOn,
            flashlightFocused = player.flashlightFocused,
            battery = player.battery,
            crouching = player.crouching,
            sprinting = player.sprinting,
            isHiding = player.hidingSpotId != null,
            powerRestored = powerRestored,
            monsterState = monster.state,
            monsterActive = monster.active,
            tension = tension,
            damageFlash = damageFlash,
            blackoutFlash = blackoutFlash,
            wakeFade = wakeFade,
            jumpscareProgress = (jumpscareTimer / jumpscareDuration.coerceAtLeast(0.1f)).coerceIn(0f, 1f),
            jumpscareVariant = jumpscareVariant,
            jumpscareIntensity = if (screen == GameScreen.JUMPSCARE) 1f else 0f,
            microScareVariant = microScareVariant,
            microScareProgress = if (microScareVariant != ScareVariant.NONE) {
                (microScareTimer / microScareDuration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
            } else 0f,
            heartbeatPulse = heartbeatPulse,
            interactPrompt = currentInteract,
            subtitle = currentSubtitle?.text,
            subtitleWarning = currentSubtitle?.isWarning == true,
            inventoryCount = inventory.values.sum(),
            inventory = inventory.toMap(),
            readDocuments = readDocuments.toSet(),
            playedTapes = playedTapes.toSet(),
            visitedAreas = visitedAreas.toSet(),
            playerX = player.x,
            playerZ = player.z,
            playerYaw = player.yaw,
            unlockedDoors = map.doors.filter { it.unlocked }.map { it.id }.toSet(),
            hasBlackbox = (inventory[ItemIds.BLACKBOX_DRIVE] ?: 0) > 0,
            labNoteFound = ItemIds.DOC_LAB_NOTES in readDocuments,
            ending = ending,
            elapsedSeconds = elapsedSeconds,
            trailerCaption = trailerCap,
            trailerProgress = (trailerTime / TRAILER_DURATION).coerceIn(0f, 1f),
            objectiveBanner = objectiveBanner,
            stealthLevel = stealth,
            noiseLevel = noiseLevel,
            objectiveDistanceMeters = objDist,
            objectiveBearingRad = objBearing,
            monsterRelativeAngle = monsterRelAngle,
            activeTapeTitle = activeTapeTitle,
            activeTapeProgress = tapeProg,
            medkitCount = inventory[ItemIds.MEDKIT] ?: 0,
            batteryCount = inventory[ItemIds.BATTERY] ?: 0,
            quickTurnActive = quickTurnRemaining > 0.02f,
        )
    }

    private fun normalizeAngle(a: Float): Float {
        var r = a
        val twoPi = (PI * 2.0).toFloat()
        while (r > PI) r -= twoPi
        while (r < -PI) r += twoPi
        return r
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
