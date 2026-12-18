package com.example.game.render

import com.example.game.model.AreaId
import com.example.game.model.TileType
import com.example.game.world.HospitalMap
import kotlin.math.PI

/**
 * Adds rich structural 3D hospital architecture and grounded CC0 OBJ set-dressing:
 * baseboards, crash-rail bumper guards, crown molding, ceiling structural I-beams,
 * corner pilasters, conduit junction boxes, fire-alarm pulls, ceiling vents,
 * overhead hanging cable runs, illuminated EXIT bulkheads, drainage grates,
 * collapsed rubble, wall picture frames, and scattered room props.
 */
object HospitalArchitecture {

    fun appendWallTrimAndDetails(
        map: HospitalMap,
        x: Int,
        z: Int,
        area: AreaId,
        get: (String) -> MeshBuilder,
    ) {
        val c = HospitalMap.CELL
        val h = HospitalMap.CEILING_HEIGHT
        val x0 = x * c; val x1 = x0 + c
        val z0 = z * c; val z1 = z0 + c
        val cx = x0 + c * 0.5f
        val cz = z0 + c * 0.5f

        val solidN = isSolid(map, x, z - 1)
        val solidS = isSolid(map, x, z + 1)
        val solidW = isSolid(map, x - 1, z)
        val solidE = isSolid(map, x + 1, z)

        val metal = get("metal")
        val trimCol = when {
            area.isUnderground || area == AreaId.GENERATOR_ROOM -> Triple(0.24f, 0.27f, 0.28f)
            area == AreaId.MEDICAL_LAB || area == AreaId.OPERATION_THEATER -> Triple(0.32f, 0.48f, 0.48f)
            else -> Triple(0.28f, 0.36f, 0.35f)
        }
        val railCol = when {
            area == AreaId.MEDICAL_LAB -> Triple(0.30f, 0.58f, 0.58f)
            area.isUnderground -> Triple(0.36f, 0.28f, 0.24f)
            else -> Triple(0.46f, 0.52f, 0.50f)
        }

        // Baseboard plinth + mid-wall hospital bumper crash rail + upper crown molding
        fun addTrimOnWall(px: Float, pz: Float, sx: Float, sz: Float, alongX: Boolean) {
            val baseLen = if (alongX) c else 0.06f
            val baseDep = if (alongX) 0.06f else c
            // Rubber/steel baseboard plinth
            metal.box(px, 0.08f, pz, baseLen, 0.16f, baseDep, r = 0.16f, g = 0.18f, b = 0.19f)
            // Crown soffit ledge near ceiling
            metal.box(px, h - 0.07f, pz, baseLen, 0.14f, baseDep, r = trimCol.first, g = trimCol.second, b = trimCol.third)
            // Mid-wall bumper guard rail (corridors, lobby, patient rooms, lab)
            if (!area.isUnderground && area != AreaId.GENERATOR_ROOM) {
                metal.box(px, 1.00f, pz, sx, 0.085f, sz, r = railCol.first, g = railCol.second, b = railCol.third)
            }
        }

        if (solidN) addTrimOnWall(cx, z0 + 0.03f, c, 0.065f, alongX = true)
        if (solidS) addTrimOnWall(cx, z1 - 0.03f, c, 0.065f, alongX = true)
        if (solidW) addTrimOnWall(x0 + 0.03f, cz, 0.065f, c, alongX = false)
        if (solidE) addTrimOnWall(x1 - 0.03f, cz, 0.065f, c, alongX = false)

        // Vertical corner pilasters at inner room corners
        fun pilaster(px: Float, pz: Float) {
            metal.box(px, h * 0.5f, pz, 0.18f, h, 0.18f, r = trimCol.first * 0.92f, g = trimCol.second * 0.92f, b = trimCol.third * 0.92f)
            metal.box(px, 0.12f, pz, 0.24f, 0.24f, 0.24f, r = 0.20f, g = 0.22f, b = 0.24f)
            metal.box(px, h - 0.10f, pz, 0.24f, 0.20f, 0.24f, r = 0.34f, g = 0.38f, b = 0.38f)
        }
        if (solidN && solidW) pilaster(x0 + 0.09f, z0 + 0.09f)
        if (solidN && solidE) pilaster(x1 - 0.09f, z0 + 0.09f)
        if (solidS && solidW) pilaster(x0 + 0.09f, z1 - 0.09f)
        if (solidS && solidE) pilaster(x1 - 0.09f, z1 - 0.09f)

        // Exposed structural ceiling I-beam ribs every 2 cells along hallways & basement
        val isCorridorRib = (area == AreaId.MAIN_HALLWAY && x % 2 == 0 && z == 6) ||
            (area == AreaId.UNDERGROUND_TUNNEL && x % 2 == 0 && z == 21)
        if (isCorridorRib) {
            val spanZ = c * 2f
            val beamZ = z0 + c
            metal.box(cx, h - 0.10f, beamZ, 0.24f, 0.20f, spanZ, r = 0.28f, g = 0.32f, b = 0.34f)
            metal.box(cx, h - 0.21f, beamZ, 0.32f, 0.045f, spanZ, r = 0.20f, g = 0.24f, b = 0.25f)
            // Twin side bracket plates resting on wall tops
            metal.box(cx, h - 0.26f, z0 + 0.12f, 0.34f, 0.30f, 0.22f, r = 0.24f, g = 0.26f, b = 0.27f)
            metal.box(cx, h - 0.26f, z0 + spanZ - 0.12f, 0.34f, 0.30f, 0.22f, r = 0.24f, g = 0.26f, b = 0.27f)
        }
        // Lobby & Basement cross-ribs
        if ((area == AreaId.RECEPTION && x == 4 && (z == 10 || z == 13)) ||
            (area == AreaId.GENERATOR_ROOM && x == 4 && z == 17)
        ) {
            metal.box(cx, h - 0.12f, cz, c * 4.5f, 0.24f, 0.28f, r = 0.25f, g = 0.28f, b = 0.30f)
        }

        // Ceiling air-vent grilles & fire-sprinkler heads (deterministic sparse placement)
        val hash = (x * 73 + z * 139) and 0x7FFF
        if (hash % 11 == 0 && map.getTile(x, z) == TileType.FLOOR) {
            metal.box(cx, h - 0.02f, cz, 0.62f, 0.04f, 0.62f, r = 0.26f, g = 0.30f, b = 0.31f)
            for (sl in listOf(-0.20f, -0.07f, 0.07f, 0.20f)) {
                metal.box(cx, h - 0.042f, cz + sl, 0.50f, 0.015f, 0.045f, r = 0.10f, g = 0.12f, b = 0.13f)
            }
        }
        if (hash % 9 == 3 && map.getTile(x, z) == TileType.FLOOR) {
            metal.frustumY(cx + 0.55f, h - 0.045f, cz - 0.45f, 0.045f, 0.025f, 0.09f, 6, r = 0.62f, g = 0.66f, b = 0.66f)
        }

        // Industrial vertical conduit pipes & red emergency fire-alarm pull boxes on select walls
        if (solidN && hash % 7 == 0) {
            val px = x0 + 0.48f
            metal.frustumY(px, h * 0.5f, z0 + 0.06f, 0.028f, 0.028f, h, 6, r = 0.34f, g = 0.38f, b = 0.39f)
            metal.box(px, 1.38f, z0 + 0.09f, 0.22f, 0.26f, 0.09f, r = 0.38f, g = 0.42f, b = 0.42f)
        }
        if (solidS && hash % 13 == 2) {
            // Fire-alarm box + small glowing red status pill
            metal.box(cx + 0.35f, 1.34f, z1 - 0.06f, 0.16f, 0.20f, 0.07f, r = 0.78f, g = 0.14f, b = 0.12f)
            metal.box(cx + 0.35f, 1.36f, z1 - 0.10f, 0.08f, 0.045f, 0.02f, r = 0.92f, g = 0.92f, b = 0.88f)
        }

        // Hanging sagging electrical cable loop near ceiling in spooky corridors
        if ((area == AreaId.MAIN_HALLWAY && z == 6 && x in listOf(6, 12, 18, 23)) ||
            (area == AreaId.UNDERGROUND_TUNNEL && z == 21 && x in listOf(9, 17, 22))
        ) {
            val segs = 5
            for (i in 0 until segs) {
                val t = i.toFloat() / (segs - 1)
                val sag = kotlin.math.sin(t * PI.toFloat()) * 0.42f
                val lz = z0 + 0.25f + t * (c * 1.75f)
                metal.box(cx + 0.25f, h - 0.18f - sag, lz, 0.025f, 0.025f, 0.96f, r = 0.08f, g = 0.09f, b = 0.10f)
            }
        }
    }

    /**
     * Adds illuminated sector / EXIT bulkhead signs above doorways and mullion dividers on glass.
     */
    fun appendDoorAndGlassDetails(map: HospitalMap, x: Int, z: Int, get: (String) -> MeshBuilder) {
        val c = HospitalMap.CELL
        val h = HospitalMap.CEILING_HEIGHT
        val x0 = x * c; val z0 = z * c
        val cx = x0 + c * 0.5f; val cz = z0 + c * 0.5f
        val tile = map.getTile(x, z)
        val metal = get("metal")

        if (tile == TileType.GLASS) {
            val alongX = isSolid(map, x - 1, z) || isSolid(map, x + 1, z) ||
                map.getTile(x - 1, z) == TileType.DOOR || map.getTile(x + 1, z) == TileType.DOOR
            if (alongX) {
                metal.box(cx, h - 0.58f, cz, c, 0.08f, 0.34f, r = 0.38f, g = 0.42f, b = 0.42f)
                metal.box(cx - c * 0.25f, 1.75f, cz, 0.06f, 1.72f, 0.12f, r = 0.34f, g = 0.38f, b = 0.38f)
                metal.box(cx + c * 0.25f, 1.75f, cz, 0.06f, 1.72f, 0.12f, r = 0.34f, g = 0.38f, b = 0.38f)
            } else {
                metal.box(cx, h - 0.58f, cz, 0.34f, 0.08f, c, r = 0.38f, g = 0.42f, b = 0.42f)
                metal.box(cx, 1.75f, cz - c * 0.25f, 0.12f, 1.72f, 0.06f, r = 0.34f, g = 0.38f, b = 0.38f)
                metal.box(cx, 1.75f, cz + c * 0.25f, 0.12f, 1.72f, 0.06f, r = 0.34f, g = 0.38f, b = 0.38f)
            }
        }

        if (tile == TileType.DOOR) {
            val door = map.doorsByCell[x to z] ?: return
            val signW = 0.62f; val signH = 0.20f
            val signCol = if (door.unlocked) Triple(0.18f, 0.85f, 0.62f) else Triple(0.92f, 0.24f, 0.18f)
            if (door.alongX) {
                metal.box(cx, h - 0.22f, cz + 0.21f, signW + 0.08f, signH + 0.06f, 0.10f, r = 0.16f, g = 0.18f, b = 0.20f)
                metal.box(cx, h - 0.22f, cz + 0.27f, signW, signH, 0.02f, r = signCol.first, g = signCol.second, b = signCol.third)
                metal.box(cx, h - 0.22f, cz - 0.21f, signW + 0.08f, signH + 0.06f, 0.10f, r = 0.16f, g = 0.18f, b = 0.20f)
                metal.box(cx, h - 0.22f, cz - 0.27f, signW, signH, 0.02f, r = signCol.first, g = signCol.second, b = signCol.third)
            } else {
                metal.box(cx + 0.21f, h - 0.22f, cz, 0.10f, signH + 0.06f, signW + 0.08f, r = 0.16f, g = 0.18f, b = 0.20f)
                metal.box(cx + 0.27f, h - 0.22f, cz, 0.02f, signH, signW, r = signCol.first, g = signCol.second, b = signCol.third)
                metal.box(cx - 0.21f, h - 0.22f, cz, 0.10f, signH + 0.06f, signW + 0.08f, r = 0.16f, g = 0.18f, b = 0.20f)
                metal.box(cx - 0.27f, h - 0.22f, cz, 0.02f, signH, signW, r = signCol.first, g = signCol.second, b = signCol.third)
            }
        }
    }

    /**
     * Scatters non-blocking CC0 internet OBJ architectural & hospital dressing along edges
     * so every corridor, lobby, room, and basement tunnel feels deeply lived-in and detailed.
     */
    fun appendInternetObjSetDressing(
        models: Map<String, ObjMesh>,
        get: (String) -> MeshBuilder,
    ) {
        val furn = get("kaykit_furn")
        val dung = get("kaykit_dung")
        val halfPi = (PI * 0.5).toFloat()
        val pi = PI.toFloat()

        // --- Floor drainage grates (Basement, Generator Room, Underground Tunnel) ---
        models["floor_grate"]?.let { grate ->
            val spots = listOf(
                Triple(5.0f, 17.8f, 0f),
                Triple(12.2f, 17.8f, halfPi),
                Triple(20.5f, 17.5f, 0f),
                Triple(24.5f, 18.6f, 0f),
                Triple(22.0f, 22.0f, 0f),
                Triple(15.2f, 22.0f, 0f),
                Triple(8.4f, 22.0f, 0f),
            )
            for ((gx, gz, yaw) in spots) {
                grate.appendFitBox(
                    dung,
                    HospitalMap.wx(gx), 0.002f, HospitalMap.wz(gz),
                    targetW = 1.6f, targetH = 0.045f, targetD = 0.88f,
                    yawRad = yaw, r = 0.72f, g = 0.78f, b = 0.78f, aoFloorStrength = 0.1f,
                )
            }
        }

        // --- Collapsed concrete rubble piles tucked safely against walls/corners ---
        models["rubble_half"]?.let { rubble ->
            val spots = listOf(
                Triple(1.38f, 19.45f, 0.3f),
                Triple(27.55f, 16.45f, 2.2f),
                Triple(17.55f, 19.45f, -0.5f),
                Triple(12.4f, 21.35f, 0.1f),
                Triple(6.4f, 22.65f, 3.0f),
                Triple(19.6f, 22.65f, -2.8f),
                Triple(27.4f, 6.35f, 1.8f),
            )
            for ((gx, gz, yaw) in spots) {
                rubble.appendFitHeight(
                    dung, HospitalMap.wx(gx), 0f, HospitalMap.wz(gz),
                    targetHeight = 0.62f, yawRad = yaw, r = 0.78f, g = 0.80f, b = 0.78f,
                )
            }
        }
        models["rubble_large"]?.let { rubble ->
            rubble.appendFitHeight(
                dung, HospitalMap.wx(26.6f), 0f, HospitalMap.wz(22.55f),
                targetHeight = 0.78f, yawRad = 0.15f, r = 0.72f, g = 0.74f, b = 0.72f,
            )
        }

        // --- Low concrete barrier columns flanking the Lobby Archway & Exit ---
        models["barrier_column"]?.let { bc ->
            bc.appendFitHeight(
                dung, HospitalMap.wx(3.2f), 0f, HospitalMap.wz(8.35f),
                targetHeight = 0.82f, yawRad = 0f, r = 0.80f, g = 0.84f, b = 0.84f,
            )
            bc.appendFitHeight(
                dung, HospitalMap.wx(6.4f), 0f, HospitalMap.wz(8.35f),
                targetHeight = 0.82f, yawRad = pi, r = 0.80f, g = 0.84f, b = 0.84f,
            )
        }

        // --- Reception Lobby standing floor lamp + armchairs + wall portrait frames ---
        models["lamp_standing"]?.let { lamp ->
            lamp.appendFitHeight(
                furn, HospitalMap.wx(1.48f), 0f, HospitalMap.wz(9.55f),
                targetHeight = 1.92f, yawRad = 0.4f, r = 0.88f, g = 0.86f, b = 0.80f,
            )
            lamp.appendFitHeight(
                furn, HospitalMap.wx(16.1f), 0f, HospitalMap.wz(4.35f),
                targetHeight = 1.88f, yawRad = -0.6f, r = 0.82f, g = 0.86f, b = 0.84f,
            )
        }
        models["armchair"]?.let { ac ->
            ac.appendFitHeight(
                furn, HospitalMap.wx(1.62f), 0f, HospitalMap.wz(12.8f),
                targetHeight = 0.94f, yawRad = halfPi + 0.14f, r = 0.76f, g = 0.84f, b = 0.82f,
            )
            ac.appendFitHeight(
                furn, HospitalMap.wx(11.6f), 0f, HospitalMap.wz(4.25f),
                targetHeight = 0.92f, yawRad = pi - 0.25f, r = 0.78f, g = 0.80f, b = 0.78f,
            )
        }

        // --- Wall-mounted crooked hospital picture / chart frames (mounted flush against walls) ---
        models["picture_frame"]?.let { frame ->
            val frames = listOf(
                Triple(4.8f, 9.028f, 0f) to 0.04f,
                Triple(1.028f, 11.4f, halfPi) to -0.09f,
                Triple(7.8f, 1.028f, 0f) to 0.07f,
                Triple(14.0f, 1.028f, 0f) to -0.03f,
                Triple(10.0f, 6.028f, 0f) to 0.14f,
                Triple(18.0f, 6.028f, 0f) to -0.11f,
                Triple(22.2f, 6.028f, 0f) to 0.08f,
            )
            for ((pos, tilt) in frames) {
                frame.appendFitHeight(
                    furn, HospitalMap.wx(pos.first), 1.48f, HospitalMap.wz(pos.second),
                    targetHeight = 0.76f, yawRad = pos.third, rollRad = tilt,
                    r = 0.82f, g = 0.84f, b = 0.82f, aoFloorStrength = 0.0f,
                )
            }
        }

        // --- Broken overturned table in corner of ER / Storage ---
        models["table_broken"]?.let { tbl ->
            tbl.appendFitHeight(
                dung, HospitalMap.wx(22.1f), 0f, HospitalMap.wz(1.55f),
                targetHeight = 0.76f, yawRad = 0.55f, r = 0.76f, g = 0.72f, b = 0.68f,
            )
        }

        // --- Scattered apothecary reagent glass bottles on lab benches & shelves ---
        val bottleG = models["bottle_green"]
        val bottleB = models["bottle_brown"]
        val bottleSpots = listOf(
            Triple(18.4f, 0.90f, 10.45f) to true,
            Triple(18.55f, 0.90f, 10.68f) to false,
            Triple(19.2f, 0.90f, 10.52f) to true,
            Triple(20.2f, 0.90f, 13.78f) to false,
            Triple(21.0f, 0.90f, 13.86f) to true,
            Triple(14.6f, 0.82f, 2.52f) to false,
            Triple(25.1f, 0.82f, 10.02f) to true,
        )
        for ((pos, isGreen) in bottleSpots) {
            val bModel = if (isGreen) bottleG else bottleB
            bModel?.appendFitHeight(
                dung, HospitalMap.wx(pos.first), pos.second, HospitalMap.wz(pos.third),
                targetHeight = 0.24f, yawRad = pos.first * 1.3f,
                r = if (isGreen) 0.72f else 0.90f,
                g = if (isGreen) 0.98f else 0.78f,
                b = if (isGreen) 0.88f else 0.64f,
                aoFloorStrength = 0.1f,
            )
        }

        // --- Stacked books / medical dossier stacks on desks ---
        models["book_set"]?.let { books ->
            books.appendFitHeight(
                furn, HospitalMap.wx(2.75f), 0.82f, HospitalMap.wz(11.65f),
                targetHeight = 0.20f, yawRad = 1.2f, r = 0.82f, g = 0.80f, b = 0.76f, aoFloorStrength = 0.08f,
            )
            books.appendFitHeight(
                furn, HospitalMap.wx(13.45f), 0.82f, HospitalMap.wz(2.48f),
                targetHeight = 0.22f, yawRad = -0.35f, r = 0.84f, g = 0.82f, b = 0.78f, aoFloorStrength = 0.08f,
            )
            books.appendFitHeight(
                furn, HospitalMap.wx(25.85f), 0.82f, HospitalMap.wz(10.05f),
                targetHeight = 0.20f, yawRad = 0.6f, r = 0.78f, g = 0.84f, b = 0.82f, aoFloorStrength = 0.08f,
            )
        }
    }

    private fun isSolid(map: HospitalMap, x: Int, z: Int): Boolean {
        val t = map.getTile(x, z)
        return t == TileType.WALL || t == TileType.VOID
    }
}
