package com.example.game.world

import com.example.game.model.AreaId
import com.example.game.model.DecalDef
import com.example.game.model.DoorIds
import com.example.game.model.DoorState
import com.example.game.model.HidingSpot
import com.example.game.model.ItemIds
import com.example.game.model.LockType
import com.example.game.model.PickupKind
import com.example.game.model.PickupState
import com.example.game.model.PointLightDef
import com.example.game.model.PropDef
import com.example.game.model.PropKind
import com.example.game.model.SurfaceType
import com.example.game.model.TileType
import java.util.PriorityQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class HospitalMap {

    companion object {
        const val COLS = 29
        const val ROWS = 24
        const val CELL = 2.6f
        const val CEILING_HEIGHT = 3.2f
        const val PLAYER_RADIUS = 0.40f
        const val MONSTER_RADIUS = 0.42f

        fun wx(gridX: Float): Float = gridX * CELL
        fun wz(gridZ: Float): Float = gridZ * CELL
        fun toCell(world: Float): Int = floor(world / CELL).toInt()
    }

    private val tiles: Array<Array<TileType>> = Array(ROWS) { Array(COLS) { TileType.WALL } }
    private val areas: Array<Array<AreaId>> = Array(ROWS) { Array(COLS) { AreaId.MAIN_HALLWAY } }
    private val wetMask: Array<BooleanArray> = Array(ROWS) { BooleanArray(COLS) }

    val doors: MutableList<DoorState> = mutableListOf()
    val doorsById: MutableMap<String, DoorState> = mutableMapOf()
    val doorsByCell: MutableMap<Pair<Int, Int>, DoorState> = mutableMapOf()
    val pickups: MutableList<PickupState> = mutableListOf()
    val hidingSpots: MutableList<HidingSpot> = mutableListOf()
    val props: MutableList<PropDef> = mutableListOf()
    val decals: MutableList<DecalDef> = mutableListOf()
    val lights: MutableList<PointLightDef> = mutableListOf()
    val patrolWaypoints: MutableList<Pair<Float, Float>> = mutableListOf()

    val generatorPanelPos = Pair(wx(5.3f), wz(16.65f))
    val reagentStationPos = Pair(wx(20.6f), wz(11.3f))
    val exitTerminalPos = Pair(wx(1.55f), wz(22.0f))

    val playerSpawn = Triple(wx(2.3f), wz(3.1f), 0.78f)
    val monsterSpawn = Pair(wx(25.7f), wz(6.8f))

    // Menu stage camera placed inside Reception Lobby looking north toward wheelchair, blood trail & monster silhouette
    val menuCamPos = Triple(wx(4.8f), 1.48f, wz(13.95f))
    val menuSilhouettePos = Pair(wx(4.9f), wz(6.7f))

    init {
        buildLayout()
        buildDoors()
        buildPropsAndHiding()
        buildPickups()
        buildDecals()
        buildLights()
        buildPatrolWaypoints()
        markWetFloors()
    }

    fun resetDynamicState() {
        for (d in doors) {
            d.unlocked = d.lockType == LockType.NONE
            d.isOpen = false
            d.openAmount = 0f
        }
        for (p in pickups) {
            p.collected = false
        }
    }

    private fun carve(xRange: IntRange, zRange: IntRange, area: AreaId) {
        for (z in zRange) {
            for (x in xRange) {
                tiles[z][x] = TileType.FLOOR
                areas[z][x] = area
            }
        }
    }

    private fun buildLayout() {
        // North wing rooms (rows 1..4)
        carve(1..4, 1..4, AreaId.PATIENT_ROOM_104)
        carve(6..9, 1..4, AreaId.PATIENT_ROOM_101)
        carve(11..16, 1..4, AreaId.NURSE_STATION)
        carve(18..22, 1..4, AreaId.EMERGENCY_DEPT)
        carve(24..27, 1..4, AreaId.OPERATION_THEATER)

        // Main Hallway spine (rows 6..7)
        carve(1..27, 6..7, AreaId.MAIN_HALLWAY)

        // Mid wing (rows 9..14)
        carve(1..7, 9..14, AreaId.RECEPTION)
        carve(9..12, 9..14, AreaId.STORAGE_ROOM)
        carve(14..15, 8..15, AreaId.MAIN_HALLWAY) // Central south hall connecting spine to south corridor
        carve(17..22, 9..14, AreaId.MEDICAL_LAB)
        carve(24..27, 9..14, AreaId.MEDICAL_LAB) // Inner containment vault

        // Wide open entrance archway from Main Hallway into Reception Lobby (also frames the menu shot!)
        tiles[8][4] = TileType.FLOOR
        areas[8][4] = AreaId.RECEPTION
        tiles[8][5] = TileType.FLOOR
        areas[8][5] = AreaId.RECEPTION

        // South wing (rows 16..19)
        carve(1..7, 16..19, AreaId.GENERATOR_ROOM)
        carve(9..15, 16..19, AreaId.MAIN_HALLWAY) // South cross-corridor
        carve(17..27, 16..19, AreaId.BASEMENT)

        // Underground tunnel & final exit (rows 21..22)
        carve(5..27, 21..22, AreaId.UNDERGROUND_TUNNEL)
        carve(1..4, 21..22, AreaId.FINAL_EXIT)

        // Observation glass partitions (dirty cracked glass — monster can be seen stalking behind it!)
        setGlass(12, 5, AreaId.NURSE_STATION)
        setGlass(15, 5, AreaId.NURSE_STATION)
        setGlass(23, 2, AreaId.OPERATION_THEATER)
        setGlass(2, 8, AreaId.RECEPTION)
        setGlass(6, 8, AreaId.RECEPTION)
        setGlass(16, 11, AreaId.MEDICAL_LAB)
        setGlass(23, 10, AreaId.MEDICAL_LAB)
        setGlass(23, 12, AreaId.MEDICAL_LAB)
    }

    private fun setGlass(x: Int, z: Int, area: AreaId) {
        tiles[z][x] = TileType.GLASS
        areas[z][x] = area
    }

    private fun addDoor(door: DoorState, area: AreaId) {
        tiles[door.gridZ][door.gridX] = TileType.DOOR
        areas[door.gridZ][door.gridX] = area
        doors.add(door)
        doorsById[door.id] = door
        doorsByCell[door.gridX to door.gridZ] = door
    }

    private fun buildDoors() {
        addDoor(DoorState(DoorIds.ROOM_104, 2, 5, true, "Pintu Kamar 104"), AreaId.PATIENT_ROOM_104)
        addDoor(DoorState(DoorIds.ROOM_101, 7, 5, true, "Pintu Kamar 101"), AreaId.PATIENT_ROOM_101)
        addDoor(
            DoorState(
                DoorIds.NURSE_STATION, 13, 5, true, "Pos Perawat",
                lockType = LockType.ITEM_KEY, requiredItemId = ItemIds.NURSE_KEY,
            ),
            AreaId.NURSE_STATION,
        )
        addDoor(DoorState(DoorIds.EMERGENCY, 20, 5, true, "Unit Gawat Darurat"), AreaId.EMERGENCY_DEPT)
        addDoor(
            DoorState(
                DoorIds.OR_FROM_ER, 23, 3, false, "Ruang Operasi",
                lockType = LockType.POWER_MAGLOCK, linkedDoorId = DoorIds.OR_FROM_HALL,
            ),
            AreaId.OPERATION_THEATER,
        )
        addDoor(
            DoorState(
                DoorIds.OR_FROM_HALL, 26, 5, true, "Pintu Koridor Operasi",
                lockType = LockType.POWER_MAGLOCK, linkedDoorId = DoorIds.OR_FROM_ER,
            ),
            AreaId.OPERATION_THEATER,
        )
        addDoor(DoorState(DoorIds.RECEPTION_TO_STORAGE, 8, 12, false, "Pintu Samping Gudang"), AreaId.STORAGE_ROOM)
        addDoor(DoorState(DoorIds.STORAGE_NORTH, 10, 8, true, "Gudang Logistik"), AreaId.STORAGE_ROOM)
        addDoor(DoorState(DoorIds.STORAGE_SOUTH, 10, 15, true, "Pintu Selatan Gudang"), AreaId.STORAGE_ROOM)
        addDoor(
            DoorState(
                DoorIds.GENERATOR, 8, 17, false, "Ruang Generator",
                lockType = LockType.KEYPAD,
            ),
            AreaId.GENERATOR_ROOM,
        )
        addDoor(
            DoorState(
                DoorIds.LAB_NORTH, 19, 8, true, "Laboratorium Medis",
                lockType = LockType.ITEM_KEY, requiredItemId = ItemIds.LAB_KEYCARD, linkedDoorId = DoorIds.LAB_WEST,
            ),
            AreaId.MEDICAL_LAB,
        )
        addDoor(
            DoorState(
                DoorIds.LAB_WEST, 16, 13, false, "Pintu Samping Lab",
                lockType = LockType.ITEM_KEY, requiredItemId = ItemIds.LAB_KEYCARD, linkedDoorId = DoorIds.LAB_NORTH,
            ),
            AreaId.MEDICAL_LAB,
        )
        addDoor(
            DoorState(
                DoorIds.LAB_VAULT, 23, 11, false, "Brankas Penahanan",
                lockType = LockType.LAB_PUZZLE,
            ),
            AreaId.MEDICAL_LAB,
        )
        addDoor(
            DoorState(
                DoorIds.BASEMENT, 16, 17, false, "Pintu Bawah Tanah",
                lockType = LockType.ITEM_KEY, requiredItemId = ItemIds.BASEMENT_KEY,
            ),
            AreaId.BASEMENT,
        )
        addDoor(DoorState(DoorIds.TUNNEL, 25, 20, true, "Terowongan Bawah Tanah"), AreaId.UNDERGROUND_TUNNEL)
    }

    private fun addLocker(id: String, gx: Float, gz: Float, exitGx: Float, exitGz: Float, yawDeg: Float, lookYaw: Float, label: String) {
        props.add(PropDef(id, PropKind.LOCKER, wx(gx), wz(gz), yawDeg, blocksMovement = true, halfW = 0.42f, halfD = 0.42f))
        hidingSpots.add(HidingSpot(id, wx(gx), wz(gz), wx(exitGx), wz(exitGz), lookYaw, label))
    }

    private fun buildPropsAndHiding() {
        // Patient Room 104 (start)
        props += PropDef("bed_104", PropKind.BED, wx(1.65f), wz(2.0f), 0f, true, 0.55f, 1.0f)
        props += PropDef("stand_104", PropKind.NIGHTSTAND, wx(3.6f), wz(1.8f), 0f, true, 0.36f, 0.36f)
        props += PropDef("iv_104", PropKind.IV_STAND, wx(1.65f), wz(3.4f), 0f, false, 0.2f, 0.2f)
        props += PropDef("chair_104", PropKind.CHAIR, wx(4.3f), wz(3.7f), -35f, true, 0.32f, 0.32f)

        // Patient Room 101
        props += PropDef("bed_101", PropKind.BED, wx(9.1f), wz(2.0f), 180f, true, 0.55f, 1.0f)
        props += PropDef("stand_101", PropKind.NIGHTSTAND, wx(7.7f), wz(2.2f), 0f, true, 0.36f, 0.36f)
        props += PropDef("wc_101", PropKind.WHEELCHAIR, wx(8.8f), wz(3.8f), 25f, true, 0.38f, 0.42f)
        addLocker("hide_101", 6.45f, 1.42f, 6.45f, 2.3f, 0f, PI.toFloat(), "Loker Besi (101)")

        // Nurse Station
        props += PropDef("desk_nurse", PropKind.DESK, wx(14.0f), wz(2.6f), 0f, true, 1.25f, 0.48f)
        props += PropDef("cab_nurse_1", PropKind.FILING_CABINET, wx(16.2f), wz(1.6f), -90f, true, 0.36f, 0.48f)
        props += PropDef("cab_nurse_2", PropKind.FILING_CABINET, wx(16.2f), wz(2.8f), -90f, true, 0.36f, 0.48f)
        props += PropDef("chair_nurse", PropKind.CHAIR, wx(14.0f), wz(1.75f), 0f, false, 0.3f, 0.3f)
        addLocker("hide_nurse", 11.55f, 1.42f, 11.55f, 2.3f, 0f, PI.toFloat(), "Loker Perawat")

        // Emergency Dept
        props += PropDef("gurney_er_1", PropKind.GURNEY, wx(19.1f), wz(2.0f), 12f, true, 0.5f, 0.95f)
        props += PropDef("gurney_er_2", PropKind.GURNEY, wx(21.4f), wz(2.0f), -8f, true, 0.5f, 0.95f)
        props += PropDef("iv_er", PropKind.IV_STAND, wx(20.1f), wz(1.6f), 0f, false, 0.2f, 0.2f)
        props += PropDef("stand_er", PropKind.NIGHTSTAND, wx(22.1f), wz(4.3f), 0f, true, 0.36f, 0.36f)
        addLocker("hide_er", 18.45f, 4.55f, 18.45f, 3.65f, 180f, 0f, "Loker UGD")

        // Operation Theater
        props += PropDef("op_table", PropKind.OPERATING_TABLE, wx(25.8f), wz(2.6f), 0f, true, 0.55f, 1.05f)
        props += PropDef("stand_or_1", PropKind.NIGHTSTAND, wx(24.7f), wz(1.6f), 0f, true, 0.36f, 0.36f)
        props += PropDef("stand_or_2", PropKind.NIGHTSTAND, wx(27.2f), wz(1.7f), 0f, true, 0.36f, 0.36f)
        props += PropDef("iv_or", PropKind.IV_STAND, wx(26.8f), wz(3.3f), 0f, false, 0.2f, 0.2f)

        // Main Hallway props (kept strictly near edges so A* & sprinting never snag!)
        props += PropDef("gurney_hall", PropKind.GURNEY, wx(16.6f), wz(6.28f), 85f, true, 0.85f, 0.36f)
        props += PropDef("wc_hall", PropKind.WHEELCHAIR, wx(23.8f), wz(7.62f), -40f, true, 0.36f, 0.36f)
        props += PropDef("chair_hall", PropKind.CHAIR, wx(11.3f), wz(7.68f), 175f, true, 0.3f, 0.3f)

        // Reception Lobby (iconic menu composition!)
        props += PropDef("desk_rec", PropKind.DESK, wx(2.7f), wz(11.2f), 90f, true, 0.52f, 1.55f)
        props += PropDef("wc_rec", PropKind.WHEELCHAIR, wx(4.15f), wz(11.55f), 28f, true, 0.38f, 0.4f)
        props += PropDef("gurney_rec", PropKind.GURNEY, wx(6.4f), wz(10.8f), -18f, true, 0.48f, 0.92f)
        props += PropDef("chair_rec_1", PropKind.CHAIR, wx(6.9f), wz(13.2f), -90f, true, 0.32f, 0.32f)
        props += PropDef("chair_rec_2", PropKind.CHAIR, wx(6.9f), wz(14.1f), -85f, true, 0.32f, 0.32f)
        props += PropDef("chair_rec_3", PropKind.CHAIR, wx(2.1f), wz(14.1f), 15f, true, 0.32f, 0.32f)
        props += PropDef("pillar_rec_1", PropKind.PILLAR, wx(3.0f), wz(9.4f), 0f, true, 0.32f, 0.32f)
        props += PropDef("pillar_rec_2", PropKind.PILLAR, wx(6.6f), wz(9.4f), 0f, true, 0.32f, 0.32f)

        // Storage Room
        props += PropDef("shelf_s1", PropKind.SHELF, wx(9.5f), wz(9.7f), 0f, true, 0.45f, 0.9f)
        props += PropDef("shelf_s2", PropKind.SHELF, wx(12.2f), wz(13.5f), 0f, true, 0.45f, 0.9f)
        props += PropDef("crate_s1", PropKind.CRATE, wx(11.9f), wz(11.4f), 8f, true, 0.44f, 0.44f)
        props += PropDef("barrel_s1", PropKind.BARREL, wx(9.6f), wz(13.9f), 0f, true, 0.34f, 0.34f)
        addLocker("hide_storage", 12.45f, 9.48f, 11.55f, 9.48f, -90f, -(PI / 2.0).toFloat(), "Loker Gudang")

        // Generator Room
        props += PropDef("gen_1", PropKind.GENERATOR, wx(3.0f), wz(17.5f), 0f, true, 1.05f, 0.68f)
        props += PropDef("gen_2", PropKind.GENERATOR, wx(3.0f), wz(19.0f), 0f, true, 1.05f, 0.68f)
        props += PropDef("breaker", PropKind.BREAKER_PANEL, generatorPanelPos.first, generatorPanelPos.second, 0f, true, 0.52f, 0.28f)
        props += PropDef("barrel_g1", PropKind.BARREL, wx(6.7f), wz(19.2f), 0f, true, 0.34f, 0.34f)
        addLocker("hide_gen", 1.55f, 16.48f, 2.45f, 16.48f, 90f, (PI / 2.0).toFloat(), "Loker Teknisi")

        // Medical Laboratory
        props += PropDef("bench_l1", PropKind.LAB_BENCH, wx(18.8f), wz(10.6f), 0f, true, 0.95f, 0.45f)
        props += PropDef("reagent", PropKind.REAGENT_STATION, reagentStationPos.first, reagentStationPos.second, 0f, true, 0.72f, 0.48f)
        props += PropDef("bench_l2", PropKind.LAB_BENCH, wx(20.6f), wz(13.9f), 0f, true, 1.15f, 0.45f)
        props += PropDef("cab_l1", PropKind.FILING_CABINET, wx(22.2f), wz(9.6f), 0f, true, 0.36f, 0.42f)
        addLocker("hide_lab", 17.55f, 9.48f, 17.55f, 10.35f, 0f, PI.toFloat(), "Loker Lab")

        // Lab Inner Vault
        props += PropDef("tank_zero", PropKind.CONTAINMENT_TANK, wx(26.4f), wz(12.6f), 0f, true, 0.75f, 0.75f)
        props += PropDef("desk_vault", PropKind.DESK, wx(25.6f), wz(10.1f), 0f, true, 0.95f, 0.42f)

        // Basement
        props += PropDef("pillar_b1", PropKind.PILLAR, wx(20.2f), wz(18.0f), 0f, true, 0.42f, 0.42f)
        props += PropDef("pillar_b2", PropKind.PILLAR, wx(23.8f), wz(18.0f), 0f, true, 0.42f, 0.42f)
        props += PropDef("crate_b1", PropKind.CRATE, wx(22.2f), wz(16.65f), 0f, true, 0.46f, 0.46f)
        props += PropDef("crate_b2", PropKind.CRATE, wx(18.4f), wz(16.65f), 14f, true, 0.44f, 0.44f)
        props += PropDef("barrel_b1", PropKind.BARREL, wx(26.6f), wz(16.7f), 0f, true, 0.34f, 0.34f)
        props += PropDef("barrel_b2", PropKind.BARREL, wx(19.1f), wz(19.3f), 0f, true, 0.34f, 0.34f)
        props += PropDef("shelf_b1", PropKind.SHELF, wx(22.4f), wz(19.3f), 90f, true, 0.9f, 0.38f)
        addLocker("hide_base", 27.38f, 18.8f, 26.45f, 18.8f, -90f, -(PI / 2.0).toFloat(), "Loker Bawah Tanah")

        // Overhead pipes in Basement & Tunnel
        props += PropDef("pipe_base", PropKind.PIPE_RUN, wx(22.0f), wz(17.0f), 0f, false, 0.1f, 0.1f)
        props += PropDef("pipe_tun_1", PropKind.PIPE_RUN, wx(16.0f), wz(21.45f), 0f, false, 0.1f, 0.1f)
        props += PropDef("pipe_tun_2", PropKind.PIPE_RUN, wx(10.0f), wz(22.55f), 0f, false, 0.1f, 0.1f)

        // Final Exit terminal
        props += PropDef("exit_term", PropKind.EXIT_TERMINAL, exitTerminalPos.first, exitTerminalPos.second, 90f, true, 0.35f, 1.35f)
    }

    private fun buildPickups() {
        // Essential mission items — exact surface heights: floor=0.0, nightstand=0.72, desk=0.82, crate=0.88, labBench=0.90, shelf=0.9225, opTable=0.96, barrel=0.98
        pickups += PickupState("pk_flashlight", ItemIds.FLASHLIGHT, PickupKind.FLASHLIGHT, "Senter Taktis", wx(3.6f) + 0.14f, 0.72f, wz(1.8f) + 0.08f)
        pickups += PickupState("pk_nurse_key", ItemIds.NURSE_KEY, PickupKind.KEY, "Kunci Pos Perawat", wx(2.85f), 0.82f, wz(11.15f))
        pickups += PickupState("pk_doc_p01", ItemIds.DOC_PATIENT_01, PickupKind.DOCUMENT, "Laporan Pasien #01", wx(14.0f) + 0.16f, 0.82f, wz(2.6f) + 0.14f)
        pickups += PickupState("pk_lab_card", ItemIds.LAB_KEYCARD, PickupKind.KEYCARD, "Kartu Akses Lab", wx(25.8f), 0.96f, wz(2.55f))
        pickups += PickupState("pk_doc_lab", ItemIds.DOC_LAB_NOTES, PickupKind.DOCUMENT, "Lembar Sintesis Reagen", wx(18.8f), 0.90f, wz(10.6f) + 0.12f)
        pickups += PickupState("pk_doc_zero", ItemIds.DOC_SUBJECT_ZERO, PickupKind.DOCUMENT, "Berkas Proyek Lazarus", wx(25.3f), 0.82f, wz(10.1f) + 0.12f)
        pickups += PickupState("pk_base_key", ItemIds.BASEMENT_KEY, PickupKind.KEY, "Kunci Bawah Tanah", wx(26.1f), 0.82f, wz(10.1f) + 0.12f)
        pickups += PickupState("pk_blackbox", ItemIds.BLACKBOX_DRIVE, PickupKind.DRIVE, "Drive Blackbox Lazarus", wx(22.2f), 0.88f, wz(16.65f))

        // Lore notes & audio tapes
        pickups += PickupState("pk_doc_101", ItemIds.DOC_NURSE_LOG, PickupKind.DOCUMENT, "Catatan Kamar 101", wx(7.7f), 0.72f, wz(2.2f))
        pickups += PickupState("pk_doc_base", ItemIds.DOC_BASEMENT_MEMO, PickupKind.DOCUMENT, "Perintah Evakuasi 09", wx(18.4f), 0.88f, wz(16.65f))
        pickups += PickupState("pk_tape_01", ItemIds.TAPE_01, PickupKind.TAPE, "Kaset 01 — Malam Triase", wx(22.1f), 0.72f, wz(4.3f))
        pickups += PickupState("pk_tape_02", ItemIds.TAPE_02, PickupKind.TAPE, "Kaset 02 — Catatan Operasi", wx(24.7f), 0.72f, wz(1.6f))
        pickups += PickupState("pk_tape_03", ItemIds.TAPE_03, PickupKind.TAPE, "Kaset 03 — Kunci Gudang", wx(9.5f), 0.9225f, wz(9.7f))
        pickups += PickupState("pk_tape_04", ItemIds.TAPE_04, PickupKind.TAPE, "Kaset 04 — Tingkat Bawah", wx(26.6f), 0.98f, wz(16.7f))

        // Batteries & medkits placed across the hospital
        pickups += PickupState("pk_bat_101", ItemIds.BATTERY, PickupKind.BATTERY, "Baterai Litium", wx(6.8f), 0.0f, wz(3.9f))
        pickups += PickupState("pk_bat_nurse", ItemIds.BATTERY, PickupKind.BATTERY, "Baterai Litium", wx(12.2f), 0.0f, wz(3.6f))
        pickups += PickupState("pk_bat_er", ItemIds.BATTERY, PickupKind.BATTERY, "Baterai Litium", wx(18.6f), 0.0f, wz(1.7f))
        pickups += PickupState("pk_bat_stor", ItemIds.BATTERY, PickupKind.BATTERY, "Baterai Litium", wx(12.2f), 0.9225f, wz(13.5f))
        pickups += PickupState("pk_bat_gen", ItemIds.BATTERY, PickupKind.BATTERY, "Baterai Litium", wx(6.7f), 0.98f, wz(19.2f))
        pickups += PickupState("pk_bat_lab", ItemIds.BATTERY, PickupKind.BATTERY, "Baterai Litium", wx(20.6f), 0.90f, wz(13.9f))
        pickups += PickupState("pk_bat_base", ItemIds.BATTERY, PickupKind.BATTERY, "Baterai Litium", wx(19.1f), 0.98f, wz(19.3f))

        pickups += PickupState("pk_med_nurse", ItemIds.MEDKIT, PickupKind.MEDKIT, "Kotak P3K", wx(15.2f), 0.0f, wz(3.8f))
        pickups += PickupState("pk_med_or", ItemIds.MEDKIT, PickupKind.MEDKIT, "Kotak P3K", wx(27.2f) + 0.14f, 0.72f, wz(1.7f) + 0.08f)
        pickups += PickupState("pk_med_stor", ItemIds.MEDKIT, PickupKind.MEDKIT, "Kotak P3K", wx(11.9f), 0.88f, wz(11.4f))
        pickups += PickupState("pk_med_base", ItemIds.MEDKIT, PickupKind.MEDKIT, "Kotak P3K", wx(22.4f), 0.9225f, wz(19.3f))
    }

    private fun buildDecals() {
        // Reception blood drag trail (leading toward main menu archway!)
        decals += DecalDef(wx(4.7f), 0.015f, wz(12.5f), 1.2f, 2.2f)
        decals += DecalDef(wx(4.9f), 0.015f, wz(10.6f), 1.0f, 2.0f)
        decals += DecalDef(wx(4.8f), 0.015f, wz(8.8f), 1.1f, 1.8f)
        // Main Hallway & side rooms blood pools
        decals += DecalDef(wx(2.5f), 0.015f, wz(4.3f), 0.9f, 0.9f)
        decals += DecalDef(wx(8.4f), 0.015f, wz(6.9f), 1.6f, 1.1f)
        decals += DecalDef(wx(14.5f), 0.015f, wz(6.8f), 1.4f, 1.4f)
        decals += DecalDef(wx(20.5f), 0.015f, wz(3.3f), 1.5f, 1.3f)
        decals += DecalDef(wx(25.8f), 0.015f, wz(3.4f), 1.9f, 1.5f)
        decals += DecalDef(wx(26.2f), 0.015f, wz(11.8f), 2.1f, 1.8f)
        decals += DecalDef(wx(14.8f), 0.015f, wz(17.2f), 1.4f, 1.1f)
        decals += DecalDef(wx(21.5f), 0.015f, wz(18.5f), 1.7f, 1.4f)
        decals += DecalDef(wx(16.0f), 0.015f, wz(22.0f), 2.0f, 1.0f)

        // Mysterious scratched crimson symbols on walls
        decals += DecalDef(wx(4.96f), 1.65f, wz(2.6f), 1.3f, 1.3f, isSymbol = true, onWallAxis = -1)
        decals += DecalDef(wx(25.8f), 1.75f, wz(1.04f), 1.6f, 1.6f, isSymbol = true, onWallAxis = 2)
        decals += DecalDef(wx(27.95f), 1.75f, wz(12.2f), 1.8f, 1.8f, isSymbol = true, onWallAxis = -1)
        decals += DecalDef(wx(22.0f), 1.65f, wz(16.04f), 1.5f, 1.5f, isSymbol = true, onWallAxis = 2)
        decals += DecalDef(wx(11.5f), 1.65f, wz(21.04f), 1.4f, 1.4f, isSymbol = true, onWallAxis = 2)
    }

    private fun addLight(
        id: String, gx: Float, gz: Float, r: Float, g: Float, b: Float,
        intensity: Float, radius: Float, flickerSpeed: Float = 0f, flickerAmt: Float = 0f,
        requiresPower: Boolean = false, isEmergency: Boolean = false, y: Float = CEILING_HEIGHT - 0.16f,
    ) {
        lights += PointLightDef(
            id = id, x = wx(gx), y = y, z = wz(gz),
            r = r, g = g, b = b, baseIntensity = intensity, radius = radius,
            flickerSpeed = flickerSpeed, flickerAmount = flickerAmt,
            requiresPower = requiresPower, isEmergency = isEmergency,
            isEmissiveTube = y >= CEILING_HEIGHT - 0.3f,
            seed = (lights.size * 1.73f) % 10f,
        )
    }

    private fun buildLights() {
        // Patient rooms (dim flickering cyan-white + warm bedside accent so start is readable & eerie!)
        addLight("l_104", 2.8f, 2.4f, 0.72f, 0.90f, 0.85f, 0.88f, 9.5f, flickerSpeed = 6.5f, flickerAmt = 0.25f)
        addLight("l_104_em", 3.6f, 1.8f, 1.0f, 0.76f, 0.42f, 0.55f, 4.2f, isEmissiveOnly = false)
        addLight("l_101", 7.8f, 2.8f, 0.68f, 0.86f, 0.82f, 0.72f, 9.0f, flickerSpeed = 9f, flickerAmt = 0.42f, requiresPower = true)
        addLight("l_101_em", 7.8f, 2.8f, 0.85f, 0.18f, 0.14f, 0.42f, 6.5f, isEmergency = true)

        // Reception Lobby (moody cinematic fluorescent + subtle red exit bulkhead)
        addLight("l_rec_1", 4.6f, 11.4f, 0.76f, 0.92f, 0.88f, 1.15f, 13.0f, flickerSpeed = 5.2f, flickerAmt = 0.34f)
        addLight("l_rec_2", 2.6f, 11.1f, 0.98f, 0.78f, 0.46f, 0.62f, 6.5f, y = 1.65f)
        addLight("l_rec_em", 5.0f, 7.3f, 0.92f, 0.20f, 0.16f, 0.68f, 10.5f, flickerSpeed = 1.8f, flickerAmt = 0.15f, isEmergency = true)

        // Main Hallway (alternating flickering fluorescents & red emergency lamps)
        addLight("l_hall_1", 2.8f, 7.0f, 0.72f, 0.88f, 0.84f, 0.75f, 10.0f, flickerSpeed = 8.4f, flickerAmt = 0.48f)
        addLight("l_hall_2", 10.2f, 7.0f, 0.72f, 0.90f, 0.86f, 0.95f, 11.5f, flickerSpeed = 4.0f, flickerAmt = 0.20f, requiresPower = true)
        addLight("l_hall_2_em", 10.2f, 7.0f, 0.92f, 0.18f, 0.14f, 0.50f, 8.5f, isEmergency = true)
        addLight("l_hall_3", 15.0f, 7.0f, 0.74f, 0.90f, 0.86f, 0.85f, 11.0f, flickerSpeed = 11.0f, flickerAmt = 0.55f)
        addLight("l_hall_4", 21.0f, 7.0f, 0.72f, 0.88f, 0.84f, 0.92f, 11.0f, requiresPower = true)
        addLight("l_hall_4_em", 21.0f, 7.0f, 0.92f, 0.18f, 0.14f, 0.48f, 8.5f, isEmergency = true)
        addLight("l_hall_5", 26.2f, 7.0f, 0.74f, 0.92f, 0.88f, 0.82f, 10.0f, flickerSpeed = 7.0f, flickerAmt = 0.35f, requiresPower = true)

        // Nurse Station
        addLight("l_nurse", 14.0f, 2.8f, 0.78f, 0.95f, 0.89f, 0.95f, 10.5f, flickerSpeed = 3.2f, flickerAmt = 0.18f)

        // Emergency Dept & Operation Theater
        addLight("l_er_em", 20.5f, 2.8f, 0.96f, 0.19f, 0.15f, 0.72f, 10.5f, flickerSpeed = 2.4f, flickerAmt = 0.25f, isEmergency = true)
        addLight("l_er_pw", 20.5f, 2.8f, 0.76f, 0.92f, 0.88f, 0.95f, 11.0f, requiresPower = true)
        addLight("l_or", 25.8f, 2.6f, 0.82f, 0.98f, 0.96f, 1.35f, 11.5f, flickerSpeed = 12f, flickerAmt = 0.12f, requiresPower = true, y = CEILING_HEIGHT - 0.16f)
        addLight("l_or_em", 25.8f, 2.6f, 0.90f, 0.18f, 0.15f, 0.42f, 8.0f, isEmergency = true)

        // Storage & South corridors
        addLight("l_stor", 11.0f, 12.0f, 0.95f, 0.74f, 0.44f, 0.65f, 9.0f, flickerSpeed = 7.8f, flickerAmt = 0.45f)
        addLight("l_shall", 15.0f, 12.5f, 0.72f, 0.88f, 0.84f, 0.78f, 10.0f, requiresPower = true)
        addLight("l_shall_em", 15.0f, 12.5f, 0.90f, 0.18f, 0.14f, 0.46f, 8.0f, isEmergency = true)
        addLight("l_scross", 12.2f, 17.8f, 0.92f, 0.20f, 0.15f, 0.55f, 9.5f, isEmergency = true)

        // Generator Room
        addLight("l_gen_em", 5.2f, 17.5f, 0.98f, 0.62f, 0.24f, 0.75f, 10.0f, flickerSpeed = 4.6f, flickerAmt = 0.22f)
        addLight("l_gen_pw", 3.2f, 18.2f, 0.95f, 0.84f, 0.54f, 1.15f, 12.0f, requiresPower = true)

        // Medical Lab & Inner Vault
        addLight("l_lab", 20.0f, 12.0f, 0.52f, 0.88f, 0.86f, 1.05f, 12.0f, flickerSpeed = 3.0f, flickerAmt = 0.12f, requiresPower = true)
        addLight("l_lab_em", 20.0f, 12.0f, 0.96f, 0.18f, 0.15f, 0.55f, 9.5f, isEmergency = true)
        addLight("l_vault", 26.2f, 12.2f, 0.36f, 0.88f, 0.92f, 1.05f, 10.5f, flickerSpeed = 2.0f, flickerAmt = 0.20f)

        // Basement, Underground Tunnel & Final Exit
        addLight("l_base_1", 19.2f, 17.8f, 0.92f, 0.18f, 0.14f, 0.68f, 10.5f, flickerSpeed = 1.9f, flickerAmt = 0.18f, isEmergency = true)
        addLight("l_base_2", 25.0f, 18.0f, 0.94f, 0.58f, 0.24f, 0.68f, 10.5f, flickerSpeed = 6.2f, flickerAmt = 0.35f)
        addLight("l_tun_1", 23.0f, 22.0f, 0.95f, 0.18f, 0.14f, 0.72f, 10.5f, isEmergency = true)
        addLight("l_tun_2", 15.5f, 22.0f, 0.95f, 0.20f, 0.15f, 0.68f, 10.5f, flickerSpeed = 5.5f, flickerAmt = 0.42f, isEmergency = true)
        addLight("l_tun_3", 8.5f, 22.0f, 0.95f, 0.20f, 0.15f, 0.68f, 10.5f, isEmergency = true)
        addLight("l_exit", 2.1f, 22.0f, 0.36f, 0.96f, 0.62f, 1.25f, 12.0f, flickerSpeed = 1.4f, flickerAmt = 0.10f)
    }

    private fun addLight(id: String, gx: Float, gz: Float, r: Float, g: Float, b: Float, intensity: Float, radius: Float, isEmissiveOnly: Boolean) {
        lights += PointLightDef(
            id = id, x = wx(gx), y = 1.05f, z = wz(gz),
            r = r, g = g, b = b, baseIntensity = intensity, radius = radius,
            isEmissiveTube = false, seed = 2.1f,
        )
    }

    private fun buildPatrolWaypoints() {
        val cells = listOf(
            24 to 7, 15 to 7, 8 to 7, 4 to 7, 5 to 11,
            10 to 12, 10 to 17, 14 to 17, 14 to 12, 19 to 7,
            20 to 3, 25 to 7,
        )
        for ((cx, cz) in cells) {
            patrolWaypoints += wx(cx + 0.5f) to wz(cz + 0.5f)
        }
    }

    private fun markWetFloors() {
        for (z in 0 until ROWS) {
            for (x in 0 until COLS) {
                val area = areas[z][x]
                wetMask[z][x] = when (area) {
                    AreaId.RECEPTION, AreaId.BASEMENT, AreaId.UNDERGROUND_TUNNEL -> true
                    AreaId.MAIN_HALLWAY -> ((x * 7 + z * 13) % 3 == 0)
                    AreaId.MEDICAL_LAB -> ((x + z) % 2 == 0)
                    else -> false
                }
            }
        }
    }

    fun getTile(cx: Int, cz: Int): TileType {
        if (cx !in 0 until COLS || cz !in 0 until ROWS) return TileType.WALL
        return tiles[cz][cx]
    }

    fun getArea(worldX: Float, worldZ: Float): AreaId {
        val cx = toCell(worldX).coerceIn(0, COLS - 1)
        val cz = toCell(worldZ).coerceIn(0, ROWS - 1)
        return areas[cz][cx]
    }

    fun getAreaAtCell(cx: Int, cz: Int): AreaId {
        if (cx !in 0 until COLS || cz !in 0 until ROWS) return AreaId.MAIN_HALLWAY
        return areas[cz][cx]
    }

    fun isWet(cx: Int, cz: Int): Boolean {
        if (cx !in 0 until COLS || cz !in 0 until ROWS) return false
        return wetMask[cz][cx]
    }

    fun getSurface(worldX: Float, worldZ: Float): SurfaceType {
        val cx = toCell(worldX).coerceIn(0, COLS - 1)
        val cz = toCell(worldZ).coerceIn(0, ROWS - 1)
        return when (areas[cz][cx]) {
            AreaId.GENERATOR_ROOM, AreaId.FINAL_EXIT -> SurfaceType.METAL
            AreaId.BASEMENT, AreaId.UNDERGROUND_TUNNEL -> SurfaceType.CONCRETE
            else -> if (wetMask[cz][cx]) SurfaceType.WET_TILE else SurfaceType.TILE
        }
    }

    fun isCellOpaqueForLight(cx: Int, cz: Int): Boolean {
        return when (getTile(cx, cz)) {
            TileType.WALL, TileType.VOID -> true
            TileType.DOOR -> (doorsByCell[cx to cz]?.openAmount ?: 0f) < 0.35f
            else -> false
        }
    }

    fun isCellPassable(cx: Int, cz: Int, forMonster: Boolean, ignoreLocks: Boolean = false): Boolean {
        return when (getTile(cx, cz)) {
            TileType.FLOOR -> true
            TileType.DOOR -> {
                val door = doorsByCell[cx to cz] ?: return false
                when {
                    ignoreLocks -> true
                    forMonster -> door.unlocked
                    else -> door.openAmount > 0.6f
                }
            }
            else -> false
        }
    }

    fun hasLineOfSight(x0: Float, z0: Float, x1: Float, z1: Float, maxDist: Float = 24f): Boolean {
        val dx = x1 - x0
        val dz = z1 - z0
        val dist = hypot(dx, dz)
        if (dist > maxDist) return false
        if (dist < 0.1f) return true
        val steps = max(2, ceil(dist / 0.25f).toInt())
        val stepX = dx / steps
        val stepZ = dz / steps
        var cx = x0
        var cz = z0
        for (i in 1 until steps) {
            cx += stepX
            cz += stepZ
            val gx = toCell(cx)
            val gz = toCell(cz)
            if (isCellOpaqueForLight(gx, gz)) return false
        }
        return true
    }

    /** Resolves circle against nearby solid grid cells, closed doors, and blocking props with smooth wall sliding. */
    fun resolveMovement(curX: Float, curZ: Float, targetX: Float, targetZ: Float, radius: Float, forMonster: Boolean): Pair<Float, Float> {
        var nx = targetX
        var nz = targetZ

        // Push out of solid grid tiles (2 iterations for corners)
        repeat(2) {
            val minC = toCell(nx - radius) - 1
            val maxC = toCell(nx + radius) + 1
            val minR = toCell(nz - radius) - 1
            val maxR = toCell(nz + radius) + 1
            for (r in minR..maxR) {
                for (c in minC..maxC) {
                    if (!isCellPassable(c, r, forMonster)) {
                        val bMinX = c * CELL
                        val bMaxX = (c + 1) * CELL
                        val bMinZ = r * CELL
                        val bMaxZ = (r + 1) * CELL
                        val pushed = pushCircleOutOfAabb(nx, nz, radius, bMinX, bMinZ, bMaxX, bMaxZ)
                        nx = pushed.first
                        nz = pushed.second
                    }
                }
            }
            // Push out of blocking props
            for (prop in props) {
                if (!prop.blocksMovement) continue
                if (abs(prop.x - nx) > prop.halfW + radius + 0.1f) continue
                if (abs(prop.z - nz) > prop.halfD + radius + 0.1f) continue
                val pushed = pushCircleOutOfAabb(
                    nx, nz, radius,
                    prop.x - prop.halfW, prop.z - prop.halfD,
                    prop.x + prop.halfW, prop.z + prop.halfD,
                )
                nx = pushed.first
                nz = pushed.second
            }
        }

        // Guard against NaN or escaping map bounds
        if (!nx.isFinite() || !nz.isFinite()) return curX to curZ
        nx = nx.coerceIn(CELL + radius, (COLS - 1) * CELL - radius)
        nz = nz.coerceIn(CELL + radius, (ROWS - 1) * CELL - radius)
        return nx to nz
    }

    private fun pushCircleOutOfAabb(
        cx: Float, cz: Float, r: Float,
        minX: Float, minZ: Float, maxX: Float, maxZ: Float,
    ): Pair<Float, Float> {
        val closestX = cx.coerceIn(minX, maxX)
        val closestZ = cz.coerceIn(minZ, maxZ)
        val dx = cx - closestX
        val dz = cz - closestZ
        val distSq = dx * dx + dz * dz
        if (distSq >= r * r) return cx to cz
        if (distSq > 1e-8f) {
            val dist = kotlin.math.sqrt(distSq)
            val overlap = r - dist
            return (cx + (dx / dist) * overlap) to (cz + (dz / dist) * overlap)
        }
        // Center is inside box — push out nearest face
        val left = abs(cx - minX)
        val right = abs(maxX - cx)
        val top = abs(cz - minZ)
        val bottom = abs(maxZ - cz)
        val m = min(min(left, right), min(top, bottom))
        return when (m) {
            left -> (minX - r) to cz
            right -> (maxX + r) to cz
            top -> cx to (minZ - r)
            else -> cx to (maxZ + r)
        }
    }

    private data class AStarNode(val x: Int, val z: Int, val g: Int, val f: Int) : Comparable<AStarNode> {
        override fun compareTo(other: AStarNode): Int = f.compareTo(other.f)
    }

    /** Computes shortest 4-connected path on the hospital grid using A*. */
    fun findPath(startX: Int, startZ: Int, goalX: Int, goalZ: Int, ignoreLocks: Boolean = false): List<Pair<Int, Int>> {
        val sx = startX.coerceIn(0, COLS - 1)
        val sz = startZ.coerceIn(0, ROWS - 1)
        val gx = goalX.coerceIn(0, COLS - 1)
        val gz = goalZ.coerceIn(0, ROWS - 1)
        if (sx == gx && sz == gz) return listOf(gx to gz)

        val open = PriorityQueue<AStarNode>()
        val gScore = IntArray(COLS * ROWS) { Int.MAX_VALUE }
        val cameFrom = IntArray(COLS * ROWS) { -1 }
        val closed = BooleanArray(COLS * ROWS)

        fun key(x: Int, z: Int) = z * COLS + x
        fun h(x: Int, z: Int) = abs(x - gx) + abs(z - gz)

        gScore[key(sx, sz)] = 0
        open.add(AStarNode(sx, sz, 0, h(sx, sz)))
        val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)

        var bestFallback = key(sx, sz)
        var bestFallbackH = h(sx, sz)

        while (open.isNotEmpty()) {
            val cur = open.poll() ?: break
            val ck = key(cur.x, cur.z)
            if (closed[ck]) continue
            closed[ck] = true
            val ch = h(cur.x, cur.z)
            if (ch < bestFallbackH) {
                bestFallbackH = ch
                bestFallback = ck
            }
            if (cur.x == gx && cur.z == gz) {
                return reconstruct(cameFrom, ck)
            }
            for ((dx, dz) in dirs) {
                val nx = cur.x + dx
                val nz = cur.z + dz
                if (nx !in 0 until COLS || nz !in 0 until ROWS) continue
                val nk = key(nx, nz)
                if (closed[nk]) continue
                if (!isCellPassable(nx, nz, forMonster = true, ignoreLocks = ignoreLocks) && !(nx == gx && nz == gz)) continue
                val tentative = cur.g + 1
                if (tentative < gScore[nk]) {
                    cameFrom[nk] = ck
                    gScore[nk] = tentative
                    open.add(AStarNode(nx, nz, tentative, tentative + h(nx, nz)))
                }
            }
        }
        return if (ignoreLocks) emptyList() else reconstruct(cameFrom, bestFallback)
    }

    private fun reconstruct(cameFrom: IntArray, endKey: Int): List<Pair<Int, Int>> {
        val path = ArrayList<Pair<Int, Int>>()
        var cur = endKey
        while (cur != -1) {
            path.add((cur % COLS) to (cur / COLS))
            cur = cameFrom[cur]
        }
        path.reverse()
        return path
    }
}
