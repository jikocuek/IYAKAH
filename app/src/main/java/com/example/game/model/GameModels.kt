package com.example.game.model

import com.example.data.EndingType

enum class AreaId(val id: String, val displayName: String, val shortLabel: String, val isUnderground: Boolean = false) {
    PATIENT_ROOM_104("patient_104", "Kamar Pasien 104", "104"),
    PATIENT_ROOM_101("patient_101", "Kamar Pasien 101", "101"),
    MAIN_HALLWAY("main_hall", "Lorong Utama", "LORONG"),
    RECEPTION("reception", "Lobi Resepsionis", "LOBI"),
    NURSE_STATION("nurse_station", "Pos Perawat", "PERAWAT"),
    EMERGENCY_DEPT("emergency", "Unit Gawat Darurat", "UGD"),
    OPERATION_THEATER("operation_theater", "Ruang Operasi", "OPERASI"),
    STORAGE_ROOM("storage", "Gudang Logistik", "GUDANG"),
    GENERATOR_ROOM("generator", "Ruang Generator", "GEN"),
    MEDICAL_LAB("medical_lab", "Laboratorium Medis", "LAB"),
    BASEMENT("basement", "Ruang Bawah Tanah", "BASEMENT", isUnderground = true),
    UNDERGROUND_TUNNEL("tunnel", "Terowongan Bawah Tanah", "TEROWONGAN", isUnderground = true),
    FINAL_EXIT("final_exit", "Pintu Darurat", "KELUAR", isUnderground = true),
}

enum class TileType {
    VOID,
    WALL,
    FLOOR,
    DOOR,
    GLASS,
}

enum class SurfaceType {
    TILE,
    WET_TILE,
    CONCRETE,
    METAL,
}

enum class ItemCategory {
    GEAR,
    KEY,
    CONSUMABLE,
    QUEST,
    DOCUMENT,
    TAPE,
}

data class ItemDef(
    val id: String,
    val name: String,
    val category: ItemCategory,
    val description: String,
    val stackable: Boolean = false,
)

data class DocumentDef(
    val id: String,
    val title: String,
    val subtitle: String,
    val body: String,
    val hasXrayImage: Boolean = false,
)

data class AudioTapeLine(
    val speaker: String,
    val text: String,
    val durationSec: Float,
)

data class AudioTapeDef(
    val id: String,
    val title: String,
    val recordedDate: String,
    val transcript: List<AudioTapeLine>,
)

data class MissionDef(
    val index: Int,
    val title: String,
    val directive: String,
    val targetX: Float,
    val targetZ: Float,
)

enum class LockType {
    NONE,
    ITEM_KEY,
    KEYPAD,
    POWER_MAGLOCK,
    LAB_PUZZLE,
}

data class DoorState(
    val id: String,
    val gridX: Int,
    val gridZ: Int,
    val alongX: Boolean,
    val label: String,
    val lockType: LockType = LockType.NONE,
    val requiredItemId: String? = null,
    val linkedDoorId: String? = null,
    var unlocked: Boolean = lockType == LockType.NONE,
    var isOpen: Boolean = false,
    var openAmount: Float = 0f,
)

enum class PickupKind {
    FLASHLIGHT,
    BATTERY,
    MEDKIT,
    KEY,
    KEYCARD,
    DOCUMENT,
    TAPE,
    DRIVE,
}

data class PickupState(
    val id: String,
    val itemId: String,
    val kind: PickupKind,
    val label: String,
    val x: Float,
    val y: Float,
    val z: Float,
    var collected: Boolean = false,
)

data class HidingSpot(
    val id: String,
    val x: Float,
    val z: Float,
    val exitX: Float,
    val exitZ: Float,
    val lookYaw: Float,
    val label: String,
)

enum class PropKind {
    BED,
    GURNEY,
    WHEELCHAIR,
    DESK,
    NIGHTSTAND,
    CHAIR,
    SHELF,
    CRATE,
    BARREL,
    LOCKER,
    GENERATOR,
    BREAKER_PANEL,
    OPERATING_TABLE,
    LAB_BENCH,
    CONTAINMENT_TANK,
    REAGENT_STATION,
    IV_STAND,
    EXIT_TERMINAL,
    PILLAR,
    PIPE_RUN,
    FILING_CABINET,
}

data class PropDef(
    val id: String,
    val kind: PropKind,
    val x: Float,
    val z: Float,
    val yawDeg: Float = 0f,
    val blocksMovement: Boolean = true,
    val halfW: Float = 0.45f,
    val halfD: Float = 0.45f,
)

data class DecalDef(
    val x: Float,
    val y: Float,
    val z: Float,
    val sizeX: Float,
    val sizeZ: Float,
    val isSymbol: Boolean = false,
    val onWallAxis: Int = 0, // 0=floor, 1=+X, -1=-X, 2=+Z, -2=-Z
    val rotationDeg: Float = 0f,
)

data class PointLightDef(
    val id: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val baseIntensity: Float,
    val radius: Float,
    val flickerSpeed: Float = 0f,
    val flickerAmount: Float = 0f,
    val requiresPower: Boolean = false,
    val isEmergency: Boolean = false,
    val isEmissiveTube: Boolean = true,
    val seed: Float = 0f,
)

enum class MonsterState {
    IDLE,
    PATROL,
    INVESTIGATE,
    SEARCH,
    CHASE,
    ATTACK,
    RETURN,
}

data class MonsterEntity(
    var active: Boolean = false,
    var x: Float = 65f,
    var z: Float = 6.5f,
    var yaw: Float = 0f,
    var speed: Float = 0f,
    var state: MonsterState = MonsterState.IDLE,
    var stateTimer: Float = 0f,
    var animTime: Float = 0f,
    var targetX: Float = 65f,
    var targetZ: Float = 6.5f,
    var lastKnownX: Float = 65f,
    var lastKnownZ: Float = 6.5f,
    var alertCooldown: Float = 0f,
    var attackCooldown: Float = 0f,
    var breathTimer: Float = 0f,
    var stepTimer: Float = 0f,
    var headYawOffset: Float = 0f,
    var patrolIndex: Int = 0,
    var path: List<Pair<Int, Int>> = emptyList(),
    var pathIndex: Int = 0,
    var repathTimer: Float = 0f,
)

data class PlayerState(
    var x: Float = 6.5f,
    var z: Float = 6.5f,
    var yaw: Float = 0f,
    var pitch: Float = 0f,
    var vx: Float = 0f,
    var vz: Float = 0f,
    var eyeHeight: Float = 1.62f,
    var headBobPhase: Float = 0f,
    var headBobAmount: Float = 0f,
    var swayX: Float = 0f,
    var breathPhase: Float = 0f,
    var health: Float = 100f,
    var stamina: Float = 100f,
    var exhausted: Boolean = false,
    var hasFlashlight: Boolean = false,
    var flashlightOn: Boolean = false,
    var flashlightFocused: Boolean = false,
    var battery: Float = 100f,
    var flashlightFlicker: Float = 1f,
    var crouching: Boolean = false,
    var sprinting: Boolean = false,
    var hidingSpotId: String? = null,
    var stepAccumulator: Float = 0f,
    var movedDistance: Float = 0f,
)

enum class PuzzleType {
    KEYPAD,
    GENERATOR,
    LAB_REAGENT,
}

enum class InteractTargetKind {
    PICKUP,
    DOOR,
    HIDING,
    GENERATOR_PANEL,
    REAGENT_STATION,
    EXIT_TERMINAL,
}

data class InteractPrompt(
    val id: String,
    val kind: InteractTargetKind,
    val label: String,
    val accentWarning: Boolean = false,
)

enum class GameScreen {
    MAIN_MENU,
    TRAILER,
    PLAYING,
    PAUSED,
    JUMPSCARE,
    GAME_OVER,
    ENDING,
}

enum class ActiveOverlay {
    NONE,
    SETTINGS,
    CONTROLS,
    CREDITS,
    INVENTORY,
    MAP,
    DOCUMENT,
    PUZZLE_KEYPAD,
    PUZZLE_GENERATOR,
    PUZZLE_LAB,
    EXIT_CHOICE,
    CONFIRM_NEW_GAME,
}

enum class StealthLevel {
    HIDDEN,
    SILENT,
    CAUTIOUS,
    EXPOSED,
    DETECTED,
}

enum class SoundEvent {
    FOOTSTEP_TILE,
    FOOTSTEP_WET,
    FOOTSTEP_CONCRETE,
    FOOTSTEP_METAL,
    FLASHLIGHT_CLICK,
    DOOR_CREAK,
    DOOR_LOCKED,
    DOOR_UNLOCK,
    PICKUP,
    PAPER,
    KEYPAD_BEEP,
    KEYPAD_ERROR,
    KEYPAD_OK,
    GENERATOR_START,
    DRIP,
    WHISPER,
    CLANG,
    SLAM,
    MONSTER_ROAR,
    MONSTER_STEP,
    JUMPSCARE,
    STINGER,
    HURT,
    ALARM,
    TAPE_CLICK,
    HEARTBEAT,
}

enum class ScareVariant {
    NONE,
    FACE_LUNGE,
    SIDE_PEEK_LEFT,
    SIDE_PEEK_RIGHT,
    DOUBLE_FLASH,
    GLITCH_SNAP,
    CORRIDOR_FLASH,
}

data class SubtitleLine(
    val text: String,
    val isWarning: Boolean = false,
    val remainingSec: Float = 4f,
    val fromTapeId: String? = null,
)

data class SilhouetteProp(
    var active: Boolean = false,
    var x: Float = 0f,
    var z: Float = 0f,
    var yaw: Float = 0f,
    var timer: Float = 0f,
)

data class PhantomApparition(
    var active: Boolean = false,
    var x: Float = 0f,
    var z: Float = 0f,
    var yaw: Float = 0f,
    var timer: Float = 0f,
    var duration: Float = 0.7f,
    var useLunge: Boolean = false,
)

data class HudSnapshot(
    val screen: GameScreen = GameScreen.MAIN_MENU,
    val missionIndex: Int = 1,
    val missionTitle: String = "",
    val missionDirective: String = "",
    val areaId: AreaId = AreaId.PATIENT_ROOM_104,
    val areaName: String = AreaId.PATIENT_ROOM_104.displayName,
    val health: Float = 100f,
    val stamina: Float = 100f,
    val hasFlashlight: Boolean = false,
    val flashlightOn: Boolean = false,
    val flashlightFocused: Boolean = false,
    val battery: Float = 100f,
    val crouching: Boolean = false,
    val sprinting: Boolean = false,
    val isHiding: Boolean = false,
    val powerRestored: Boolean = false,
    val monsterState: MonsterState = MonsterState.IDLE,
    val monsterActive: Boolean = false,
    val tension: Float = 0f,
    val damageFlash: Float = 0f,
    val blackoutFlash: Float = 0f,
    val wakeFade: Float = 1f,
    val jumpscareProgress: Float = 0f,
    val jumpscareVariant: ScareVariant = ScareVariant.FACE_LUNGE,
    val jumpscareIntensity: Float = 0f,
    val microScareVariant: ScareVariant = ScareVariant.NONE,
    val microScareProgress: Float = 0f,
    val heartbeatPulse: Float = 0f,
    val interactPrompt: InteractPrompt? = null,
    val subtitle: String? = null,
    val subtitleWarning: Boolean = false,
    val inventoryCount: Int = 0,
    val inventory: Map<String, Int> = emptyMap(),
    val readDocuments: Set<String> = emptySet(),
    val playedTapes: Set<String> = emptySet(),
    val visitedAreas: Set<AreaId> = emptySet(),
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerYaw: Float = 0f,
    val unlockedDoors: Set<String> = emptySet(),
    val hasBlackbox: Boolean = false,
    val labNoteFound: Boolean = false,
    val ending: EndingType? = null,
    val elapsedSeconds: Float = 0f,
    val trailerCaption: String? = null,
    val trailerProgress: Float = 0f,
    val objectiveBanner: String? = null,
    val stealthLevel: StealthLevel = StealthLevel.SILENT,
    val noiseLevel: Float = 0f,
    val objectiveDistanceMeters: Int = 0,
    val objectiveBearingRad: Float = 0f,
    val monsterRelativeAngle: Float? = null,
    val activeTapeTitle: String? = null,
    val activeTapeProgress: Float = 0f,
    val medkitCount: Int = 0,
    val batteryCount: Int = 0,
    val quickTurnActive: Boolean = false,
)
