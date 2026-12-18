package com.example.game.render

import com.example.game.model.AreaId
import com.example.game.model.DecalDef
import com.example.game.model.DoorState
import com.example.game.model.LockType
import com.example.game.model.MonsterState
import com.example.game.model.PickupKind
import com.example.game.model.PickupState
import com.example.game.model.PropDef
import com.example.game.model.PropKind
import com.example.game.model.TileType
import com.example.game.world.HospitalMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class StaticBatch(
    val tex: TexId,
    val mesh: GpuMesh,
    val shininess: Float = 18f,
    val specStrength: Float = 0.14f,
    val wetness: Float = 0f,
    val isAlpha: Boolean = false,
)

object HospitalGeometry {

    fun buildStaticBatches(
        map: HospitalMap,
        models: Map<String, ObjMesh> = emptyMap(),
    ): List<StaticBatch> {
        val builders = HashMap<String, MeshBuilder>()
        fun get(key: String) = builders.getOrPut(key) { MeshBuilder(8192) }

        val c = HospitalMap.CELL
        val h = HospitalMap.CEILING_HEIGHT

        for (z in 0 until HospitalMap.ROWS) {
            for (x in 0 until HospitalMap.COLS) {
                val tile = map.getTile(x, z)
                if (tile == TileType.WALL || tile == TileType.VOID) continue

                val area = map.getAreaAtCell(x, z)
                val x0 = x * c; val x1 = x0 + c
                val z0 = z * c; val z1 = z0 + c

                // Floor & ceiling with baked edge Ambient Occlusion near walls
                val aoW = if (isSolid(map, x - 1, z)) 0.54f else 0.96f
                val aoE = if (isSolid(map, x + 1, z)) 0.54f else 0.96f
                val aoN = if (isSolid(map, x, z - 1)) 0.54f else 0.96f
                val aoS = if (isSolid(map, x, z + 1)) 0.54f else 0.96f
                val ao00 = (aoW + aoN) * 0.5f
                val ao10 = (aoE + aoN) * 0.5f
                val ao11 = (aoE + aoS) * 0.5f
                val ao01 = (aoW + aoS) * 0.5f

                val floorKey = when {
                    area.isUnderground || area == AreaId.GENERATOR_ROOM -> "floor_concrete"
                    map.isWet(x, z) -> "floor_tile_wet"
                    else -> "floor_tile"
                }
                get(floorKey).quad(
                    x0, 0f, z1, 0f, 1f, ao01,
                    x1, 0f, z1, 1f, 1f, ao11,
                    x1, 0f, z0, 1f, 0f, ao10,
                    x0, 0f, z0, 0f, 0f, ao00,
                    0f, 1f, 0f,
                )

                val ceilKey = if (area.isUnderground) "floor_concrete" else "ceiling"
                get(ceilKey).quad(
                    x0, h, z0, 0f, 0f, ao00 * 0.84f,
                    x1, h, z0, 1f, 0f, ao10 * 0.84f,
                    x1, h, z1, 1f, 1f, ao11 * 0.84f,
                    x0, h, z1, 0f, 1f, ao01 * 0.84f,
                    0f, -1f, 0f,
                )

                val wallKey = when {
                    area.isUnderground || area == AreaId.GENERATOR_ROOM -> "wall_concrete"
                    area == AreaId.MEDICAL_LAB || area == AreaId.OPERATION_THEATER -> "wall_lab"
                    else -> "wall_tile"
                }
                val wb = get(wallKey)
                val botAo = 0.48f
                val topAo = 0.78f

                if (isSolid(map, x, z - 1)) {
                    wb.quad(
                        x0, 0f, z0, 0f, 1f, botAo,
                        x1, 0f, z0, 1f, 1f, botAo,
                        x1, h, z0, 1f, 0f, topAo,
                        x0, h, z0, 0f, 0f, topAo,
                        0f, 0f, 1f,
                    )
                }
                if (isSolid(map, x, z + 1)) {
                    wb.quad(
                        x1, 0f, z1, 0f, 1f, botAo,
                        x0, 0f, z1, 1f, 1f, botAo,
                        x0, h, z1, 1f, 0f, topAo,
                        x1, h, z1, 0f, 0f, topAo,
                        0f, 0f, -1f,
                    )
                }
                if (isSolid(map, x - 1, z)) {
                    wb.quad(
                        x0, 0f, z1, 0f, 1f, botAo,
                        x0, 0f, z0, 1f, 1f, botAo,
                        x0, h, z0, 1f, 0f, topAo,
                        x0, h, z1, 0f, 0f, topAo,
                        1f, 0f, 0f,
                    )
                }
                if (isSolid(map, x + 1, z)) {
                    wb.quad(
                        x1, 0f, z0, 0f, 1f, botAo,
                        x1, 0f, z1, 1f, 1f, botAo,
                        x1, h, z1, 1f, 0f, topAo,
                        x1, h, z0, 0f, 0f, topAo,
                        -1f, 0f, 0f,
                    )
                }

                // Observation glass windows with lower concrete knee-wall & metal sill
                if (tile == TileType.GLASS) {
                    val alongX = isSolid(map, x - 1, z) || isSolid(map, x + 1, z) ||
                        map.getTile(x - 1, z) == TileType.DOOR || map.getTile(x + 1, z) == TileType.DOOR
                    val cx = x0 + c * 0.5f; val cz = z0 + c * 0.5f
                    val frame = get("metal")
                    if (alongX) {
                        wb.box(cx, 0.45f, cz, c, 0.9f, 0.28f)
                        frame.box(cx, 0.92f, cz, c, 0.06f, 0.34f, r = 0.45f, g = 0.48f, b = 0.48f)
                        wb.box(cx, h - 0.3f, cz, c, 0.6f, 0.28f)
                        get("glass").box(cx, 1.75f, cz, c - 0.08f, 1.7f, 0.06f)
                    } else {
                        wb.box(cx, 0.45f, cz, 0.28f, 0.9f, c)
                        frame.box(cx, 0.92f, cz, 0.34f, 0.06f, c, r = 0.45f, g = 0.48f, b = 0.48f)
                        wb.box(cx, h - 0.3f, cz, 0.28f, 0.6f, c)
                        get("glass").box(cx, 1.75f, cz, 0.06f, 1.7f, c - 0.08f)
                    }
                }

                // Door frame lintel & side jambs
                if (tile == TileType.DOOR) {
                    val door = map.doorsByCell[x to z]
                    if (door != null) {
                        val cx = x0 + c * 0.5f; val cz = z0 + c * 0.5f
                        val frame = get("metal")
                        if (door.alongX) {
                            frame.box(cx, h - 0.38f, cz, c, 0.76f, 0.34f, r = 0.52f, g = 0.56f, b = 0.56f)
                            frame.box(x0 + 0.14f, (h - 0.76f) * 0.5f, cz, 0.28f, h - 0.76f, 0.34f, r = 0.52f, g = 0.56f, b = 0.56f)
                            frame.box(x1 - 0.14f, (h - 0.76f) * 0.5f, cz, 0.28f, h - 0.76f, 0.34f, r = 0.52f, g = 0.56f, b = 0.56f)
                        } else {
                            frame.box(cx, h - 0.38f, cz, 0.34f, 0.76f, c, r = 0.52f, g = 0.56f, b = 0.56f)
                            frame.box(cx, (h - 0.76f) * 0.5f, z0 + 0.14f, 0.34f, h - 0.76f, 0.28f, r = 0.52f, g = 0.56f, b = 0.56f)
                            frame.box(cx, (h - 0.76f) * 0.5f, z1 - 0.14f, 0.34f, h - 0.76f, 0.28f, r = 0.52f, g = 0.56f, b = 0.56f)
                        }
                    }
                }
                HospitalArchitecture.appendWallTrimAndDetails(map, x, z, area, ::get)
                HospitalArchitecture.appendDoorAndGlassDetails(map, x, z, ::get)
            }
        }

        for (prop in map.props) addProp(prop, models, ::get)
        HospitalArchitecture.appendInternetObjSetDressing(models, ::get)
        for (d in map.decals) addDecal(d, get(if (d.isSymbol) "symbol" else "blood"))

        // Ceiling fixture housings (round collar for emergency beacons, beveled trough for fluorescents)
        val metal = get("metal")
        for (light in map.lights) {
            if (!light.isEmissiveTube) continue
            if (light.isEmergency) {
                metal.frustumY(light.x, light.y + 0.08f, light.z, 0.13f, 0.16f, 0.10f, segments = 8, r = 0.34f, g = 0.34f, b = 0.34f)
            } else {
                metal.box(light.x, light.y + 0.07f, light.z, 1.38f, 0.08f, 0.30f, r = 0.52f, g = 0.56f, b = 0.56f)
                metal.box(light.x - 0.66f, light.y + 0.02f, light.z, 0.06f, 0.06f, 0.24f, r = 0.36f, g = 0.38f, b = 0.38f)
                metal.box(light.x + 0.66f, light.y + 0.02f, light.z, 0.06f, 0.06f, 0.24f, r = 0.36f, g = 0.38f, b = 0.38f)
            }
        }

        val out = mutableListOf<StaticBatch>()
        fun add(key: String, tex: TexId, shin: Float = 18f, spec: Float = 0.14f, wet: Float = 0f, alpha: Boolean = false) {
            val b = builders[key] ?: return
            if (b.vertexCount == 0) return
            out += StaticBatch(tex, b.toGpuMesh(), shin, spec, wet, alpha)
        }

        add("wall_tile", TexId.WALL_TILE, shin = 24f, spec = 0.18f)
        add("wall_concrete", TexId.WALL_CONCRETE, shin = 12f, spec = 0.10f, wet = 0.20f)
        add("wall_lab", TexId.WALL_LAB, shin = 40f, spec = 0.32f)
        add("floor_tile", TexId.FLOOR_TILE, shin = 36f, spec = 0.28f, wet = 0.30f)
        add("floor_tile_wet", TexId.FLOOR_TILE, shin = 64f, spec = 0.62f, wet = 0.94f)
        add("floor_concrete", TexId.FLOOR_CONCRETE, shin = 32f, spec = 0.30f, wet = 0.68f)
        add("ceiling", TexId.CEILING, shin = 8f, spec = 0.05f)
        add("metal", TexId.METAL_RUST, shin = 48f, spec = 0.48f)
        add("fabric", TexId.FABRIC, shin = 6f, spec = 0.04f)
        add("wood", TexId.WOOD, shin = 22f, spec = 0.16f)
        add("kaykit_furn", TexId.KAYKIT_FURNITURE, shin = 16f, spec = 0.14f)
        add("kaykit_dung", TexId.KAYKIT_DUNGEON, shin = 20f, spec = 0.18f, wet = 0.14f)
        add("exit", TexId.DOOR_EXIT, shin = 36f, spec = 0.38f)
        add("blood", TexId.BLOOD, shin = 68f, spec = 0.72f, alpha = true)
        add("symbol", TexId.SYMBOL, shin = 12f, spec = 0.08f, alpha = true)
        add("glass", TexId.GLASS, shin = 72f, spec = 0.76f, alpha = true)
        return out
    }

    private fun isSolid(map: HospitalMap, x: Int, z: Int): Boolean {
        val t = map.getTile(x, z)
        return t == TileType.WALL || t == TileType.VOID
    }

    private fun addDecal(d: DecalDef, b: MeshBuilder) {
        val hx = d.sizeX * 0.5f; val hz = d.sizeZ * 0.5f
        when (d.onWallAxis) {
            0 -> b.quad(
                d.x - hx, d.y, d.z + hz, 0f, 1f, 1f,
                d.x + hx, d.y, d.z + hz, 1f, 1f, 1f,
                d.x + hx, d.y, d.z - hz, 1f, 0f, 1f,
                d.x - hx, d.y, d.z - hz, 0f, 0f, 1f,
                0f, 1f, 0f,
            )
            -1 -> b.quad(
                d.x, d.y - hz, d.z + hx, 0f, 1f, 1f,
                d.x, d.y - hz, d.z - hx, 1f, 1f, 1f,
                d.x, d.y + hz, d.z - hx, 1f, 0f, 1f,
                d.x, d.y + hz, d.z + hx, 0f, 0f, 1f,
                -1f, 0f, 0f,
            )
            2 -> b.quad(
                d.x - hx, d.y - hz, d.z, 0f, 1f, 1f,
                d.x + hx, d.y - hz, d.z, 1f, 1f, 1f,
                d.x + hx, d.y + hz, d.z, 1f, 0f, 1f,
                d.x - hx, d.y + hz, d.z, 0f, 0f, 1f,
                0f, 0f, 1f,
            )
            else -> Unit
        }
    }

    private fun addProp(p: PropDef, models: Map<String, ObjMesh>, get: (String) -> MeshBuilder) {
        val metal = get("metal")
        val fabric = get("fabric")
        val wood = get("wood")
        val furn = get("kaykit_furn")
        val dung = get("kaykit_dung")
        val yaw = Math.toRadians(p.yawDeg.toDouble()).toFloat()
        val cy = cos(yaw); val sy = sin(yaw)
        fun wx(lx: Float, lz: Float) = p.x + lx * cy + lz * sy
        fun wz(lx: Float, lz: Float) = p.z - lx * sy + lz * cy
        fun bx(b: MeshBuilder, lx: Float, y: Float, lz: Float, sx: Float, ssy: Float, sz: Float, r: Float = 1f, g: Float = 1f, bl: Float = 1f, extraYaw: Float = 0f, pitch: Float = 0f) {
            b.box(wx(lx, lz), y, wz(lx, lz), sx, ssy, sz, yaw + extraYaw, r, g, bl, pitch)
        }
        fun cylY(b: MeshBuilder, lx: Float, y: Float, lz: Float, rad: Float, h: Float, seg: Int = 8, r: Float = 1f, g: Float = 1f, bl: Float = 1f, rTop: Float = rad) {
            b.frustumY(wx(lx, lz), y, wz(lx, lz), rad, rTop, h, seg, r, g, bl)
        }
        fun cylX(b: MeshBuilder, lx: Float, y: Float, lz: Float, rad: Float, len: Float, seg: Int = 10, r: Float = 1f, g: Float = 1f, bl: Float = 1f, extraYaw: Float = 0f) {
            b.cylinderX(wx(lx, lz), y, wz(lx, lz), rad, len, seg, yaw + extraYaw, r, g, bl)
        }

        when (p.kind) {
            PropKind.BED -> {
                val bedObj = models["bed_single"]
                if (bedObj != null) {
                    bedObj.appendFitBox(
                        furn, p.x, 0f, p.z,
                        targetW = 1.12f, targetH = 0.96f, targetD = 2.02f,
                        yawRad = yaw, r = 0.88f, g = 0.90f, b = 0.88f,
                    )
                    // Raised clinical steel safety rail + caster accents around the imported bed
                    bx(metal, -0.56f, 0.72f, -0.10f, 0.03f, 0.035f, 1.18f, 0.74f, 0.80f, 0.80f)
                    cylY(metal, -0.56f, 0.56f, -0.60f, 0.015f, 0.34f, 6, 0.72f, 0.78f, 0.78f)
                    cylY(metal, -0.56f, 0.56f, 0.40f, 0.015f, 0.34f, 6, 0.72f, 0.78f, 0.78f)
                } else {
                    bx(metal, 0f, 0.36f, 0f, 1.04f, 0.10f, 1.96f, 0.78f, 0.82f, 0.82f)
                    bx(fabric, 0f, 0.52f, 0f, 0.96f, 0.22f, 1.84f, 0.96f, 0.94f, 0.90f)
                    bx(fabric, 0.02f, 0.65f, 0.38f, 0.98f, 0.07f, 0.86f, 0.48f, 0.60f, 0.58f, extraYaw = 0.05f)
                    cylX(fabric, 0f, 0.68f, -0.66f, 0.10f, 0.66f, 8, 0.95f, 0.93f, 0.86f)
                }
            }
            PropKind.GURNEY -> {
                bx(metal, 0f, 0.74f, 0f, 0.88f, 0.07f, 1.88f, 0.88f, 0.92f, 0.92f)
                // Lower tray & tubular legs + casters
                bx(metal, 0f, 0.24f, 0f, 0.66f, 0.04f, 1.38f, 0.62f, 0.66f, 0.68f)
                for (sx in listOf(-0.38f, 0.38f)) {
                    for (sz in listOf(-0.78f, 0.78f)) {
                        cylY(metal, sx, 0.42f, sz, 0.026f, 0.68f, 8, 0.82f, 0.86f, 0.86f)
                        cylX(metal, sx, 0.06f, sz, 0.06f, 0.045f, 8, 0.22f, 0.24f, 0.26f)
                    }
                    bx(metal, sx * 1.14f, 0.94f, 0f, 0.028f, 0.03f, 1.36f, 0.86f, 0.90f, 0.90f)
                }
                bx(fabric, 0f, 0.83f, 0f, 0.82f, 0.12f, 1.78f)
                cylX(fabric, 0f, 0.92f, -0.66f, 0.075f, 0.56f, 8, 0.90f, 0.88f, 0.82f)
            }
            PropKind.WHEELCHAIR -> {
                // Real round large rear wheels + hubs + small front caster wheels!
                for (sx in listOf(-0.33f, 0.33f)) {
                    cylX(metal, sx, 0.34f, 0.04f, 0.33f, 0.042f, 12, 0.20f, 0.22f, 0.24f) // rubber tire
                    cylX(metal, sx * 1.07f, 0.34f, 0.04f, 0.25f, 0.018f, 10, 0.76f, 0.80f, 0.80f) // chrome push rim
                    cylX(metal, sx, 0.34f, 0.04f, 0.07f, 0.06f, 8, 0.62f, 0.66f, 0.66f) // hub
                    cylX(metal, sx * 0.82f, 0.10f, 0.34f, 0.095f, 0.035f, 10, 0.22f, 0.24f, 0.26f) // front caster
                    cylY(metal, sx * 0.82f, 0.30f, 0.32f, 0.018f, 0.42f, 6, 0.72f, 0.76f, 0.76f)
                    cylY(metal, sx * 0.85f, 0.76f, -0.24f, 0.020f, 0.62f, 6, 0.72f, 0.76f, 0.76f)
                    bx(metal, sx * 0.88f, 0.68f, 0.02f, 0.048f, 0.045f, 0.54f, 0.28f, 0.30f, 0.32f) // armrest pad
                    metal.frustumZ(wx(sx * 0.85f, -0.34f), 1.06f, wz(sx * 0.85f, -0.34f), 0.022f, 0.022f, 0.16f, 6, yaw, 0.18f, 0.18f, 0.20f)
                }
                bx(fabric, 0f, 0.48f, 0.02f, 0.54f, 0.065f, 0.50f, 0.30f, 0.34f, 0.36f)
                bx(fabric, 0f, 0.78f, -0.24f, 0.54f, 0.54f, 0.055f, 0.30f, 0.34f, 0.36f)
                bx(metal, 0f, 0.16f, 0.42f, 0.44f, 0.025f, 0.14f, 0.52f, 0.56f, 0.56f) // footrest
            }
            PropKind.DESK -> {
                val w = maxOf(p.halfW * 2f, p.halfD * 2f)
                val tblObj = if (w >= 1.5f) models["table_long"] ?: models["table_medium"] else models["table_medium"]
                if (tblObj != null) {
                    tblObj.appendFitBox(
                        furn, p.x, 0f, p.z,
                        targetW = w, targetH = 0.82f, targetD = 0.90f,
                        yawRad = yaw, r = 0.86f, g = 0.84f, b = 0.80f,
                    )
                } else {
                    bx(wood, 0f, 0.80f, 0f, w, 0.075f, 0.88f)
                    bx(wood, -w * 0.38f, 0.39f, 0f, w * 0.22f, 0.76f, 0.80f, 0.90f, 0.88f, 0.86f)
                    bx(wood, w * 0.44f, 0.39f, 0f, 0.10f, 0.76f, 0.80f)
                    bx(wood, 0f, 0.46f, -0.36f, w - 0.16f, 0.64f, 0.06f)
                }
                // Vintage hospital CRT monitor + desk lamp + dossier stack
                if (w >= 1.5f) {
                    bx(metal, -w * 0.22f, 0.86f, -0.14f, 0.26f, 0.08f, 0.24f, 0.66f, 0.66f, 0.60f)
                    bx(metal, -w * 0.22f, 1.06f, -0.18f, 0.42f, 0.34f, 0.38f, 0.76f, 0.74f, 0.66f, extraYaw = 0.22f)
                    bx(metal, -w * 0.22f, 1.06f, -0.01f, 0.34f, 0.25f, 0.04f, 0.12f, 0.28f, 0.30f, extraYaw = 0.22f)
                    bx(metal, -w * 0.20f, 0.835f, 0.16f, 0.38f, 0.03f, 0.14f, 0.74f, 0.72f, 0.66f)
                    models["lamp_table"]?.appendFitHeight(
                        furn, wx(w * 0.34f, -0.18f), 0.82f, wz(w * 0.34f, -0.18f),
                        targetHeight = 0.42f, yawRad = yaw + 0.5f, aoFloorStrength = 0.1f,
                    )
                }
                bx(fabric, w * 0.22f, 0.835f, 0.08f, 0.28f, 0.035f, 0.22f, 0.90f, 0.86f, 0.74f, extraYaw = -0.18f)
            }
            PropKind.NIGHTSTAND -> {
                val cabObj = models["cabinet_small"]
                if (cabObj != null) {
                    cabObj.appendFitBox(
                        furn, p.x, 0f, p.z,
                        targetW = 0.68f, targetH = 0.72f, targetD = 0.58f,
                        yawRad = yaw, r = 0.88f, g = 0.86f, b = 0.82f,
                    )
                } else {
                    bx(wood, 0f, 0.34f, 0f, 0.64f, 0.68f, 0.56f, 0.88f, 0.86f, 0.82f)
                    bx(wood, 0f, 0.69f, 0f, 0.68f, 0.04f, 0.60f, 0.96f, 0.92f, 0.86f)
                    bx(metal, 0f, 0.52f, 0.29f, 0.18f, 0.032f, 0.03f, 0.78f, 0.74f, 0.64f)
                    bx(metal, 0f, 0.26f, 0.29f, 0.18f, 0.032f, 0.03f, 0.78f, 0.74f, 0.64f)
                }
                if (p.id.contains("104") || p.id.contains("or_2")) {
                    models["lamp_table"]?.appendFitHeight(
                        furn, wx(-0.14f, -0.08f), 0.72f, wz(-0.14f, -0.08f),
                        targetHeight = 0.36f, yawRad = yaw + 0.3f, aoFloorStrength = 0.1f,
                    )
                }
            }
            PropKind.CHAIR -> {
                val chObj = if ((p.id.hashCode() and 1) == 0) models["chair_a"] else models["chair_b"]
                if (chObj != null) {
                    chObj.appendFitHeight(
                        furn, p.x, 0f, p.z,
                        targetHeight = 0.92f, yawRad = yaw, rollRad = 0f,
                        r = 0.86f, g = 0.88f, b = 0.86f,
                    )
                } else {
                    bx(wood, 0f, 0.46f, 0f, 0.50f, 0.055f, 0.48f)
                    bx(wood, 0f, 0.76f, -0.22f, 0.50f, 0.42f, 0.05f, pitch = -0.08f)
                    for (sx in listOf(-0.21f, 0.21f)) {
                        for (sz in listOf(-0.19f, 0.19f)) {
                            cylY(metal, sx, 0.23f, sz, 0.02f, 0.46f, 6, 0.58f, 0.62f, 0.62f)
                        }
                    }
                }
            }
            PropKind.SHELF -> {
                for (sx in listOf(-0.38f, 0.38f)) {
                    for (sz in listOf(-0.82f, 0.82f)) {
                        cylY(metal, sx, 1.0f, sz, 0.028f, 2.0f, 6, 0.64f, 0.68f, 0.68f)
                    }
                }
                for (syOff in listOf(0.24f, 0.90f, 1.54f, 1.98f)) {
                    bx(metal, 0f, syOff, 0f, 0.82f, 0.045f, 1.72f, 0.72f, 0.76f, 0.76f)
                }
                // Imported CC0 crates, books & bottles sitting cleanly on the steel rack shelves
                val smallCrate = models["crate_small"]
                if (smallCrate != null) {
                    smallCrate.appendFitHeight(dung, wx(-0.04f, 0.38f), 0.26f, wz(-0.04f, 0.38f), 0.42f, yawRad = yaw + 0.12f)
                } else {
                    bx(wood, -0.08f, 0.44f, 0.36f, 0.48f, 0.34f, 0.44f, 0.76f, 0.66f, 0.52f)
                }
                models["book_set"]?.appendFitHeight(furn, wx(0.06f, -0.45f), 0.92f, wz(0.06f, -0.45f), 0.28f, yawRad = yaw + 1.5f)
                models["bottle_green"]?.appendFitHeight(dung, wx(0.12f, 0.35f), 1.56f, wz(0.12f, 0.35f), 0.28f, yawRad = yaw)
                models["bottle_brown"]?.appendFitHeight(dung, wx(-0.12f, 0.14f), 1.56f, wz(-0.12f, 0.14f), 0.24f, yawRad = yaw + 0.5f)
            }
            PropKind.CRATE -> {
                val crObj = models["crate_large"]
                if (crObj != null) {
                    crObj.appendFitHeight(dung, p.x, 0f, p.z, targetHeight = 0.88f, yawRad = yaw, r = 0.88f, g = 0.86f, b = 0.82f)
                    // Keep crates that hold interactive pickups flat & clear so items sit directly on the lid
                    if (p.id !in setOf("crate_b1", "crate_b2", "crate_s1")) {
                        models["crate_small"]?.appendFitHeight(
                            dung, wx(0.10f, -0.06f), 0.88f, wz(0.10f, -0.06f),
                            targetHeight = 0.44f, yawRad = yaw + 0.42f, r = 0.80f, g = 0.82f, b = 0.80f,
                        )
                    }
                } else {
                    bx(wood, 0f, 0.42f, 0f, 0.82f, 0.82f, 0.82f, 0.78f, 0.68f, 0.54f)
                    bx(wood, 0f, 0.82f, 0f, 0.88f, 0.08f, 0.88f, 0.62f, 0.52f, 0.40f)
                    bx(wood, 0f, 0.06f, 0f, 0.88f, 0.08f, 0.88f, 0.62f, 0.52f, 0.40f)
                }
            }
            PropKind.BARREL -> {
                val brObj = models["barrel_large"]
                if (brObj != null) {
                    brObj.appendFitHeight(dung, p.x, 0f, p.z, targetHeight = 0.98f, yawRad = yaw, r = 0.84f, g = 0.76f, b = 0.72f)
                } else {
                    cylY(metal, 0f, 0.48f, 0f, 0.30f, 0.96f, 10, 0.62f, 0.44f, 0.34f)
                    cylY(metal, 0f, 0.26f, 0f, 0.325f, 0.05f, 10, 0.34f, 0.30f, 0.28f)
                    cylY(metal, 0f, 0.70f, 0f, 0.325f, 0.05f, 10, 0.34f, 0.30f, 0.28f)
                    cylY(metal, 0f, 0.96f, 0f, 0.315f, 0.03f, 10, 0.28f, 0.28f, 0.28f)
                    cylY(metal, 0.14f, 0.985f, 0.06f, 0.038f, 0.03f, 6, 0.72f, 0.72f, 0.70f)
                }
            }
            PropKind.LOCKER -> {
                bx(metal, 0f, 1.12f, 0f, 0.78f, 2.24f, 0.74f, 0.54f, 0.68f, 0.66f)
                bx(metal, 0f, 1.12f, 0.365f, 0.70f, 2.12f, 0.03f, 0.46f, 0.60f, 0.58f) // inset door slab
                for (vy in listOf(1.74f, 1.85f, 1.96f, 0.36f, 0.47f)) {
                    bx(metal, 0f, vy, 0.39f, 0.48f, 0.038f, 0.025f, 0.12f, 0.16f, 0.16f)
                }
                bx(metal, 0.24f, 1.16f, 0.40f, 0.055f, 0.22f, 0.045f, 0.92f, 0.78f, 0.44f)
            }
            PropKind.GENERATOR -> {
                bx(metal, 0f, 0.12f, 0f, 2.10f, 0.20f, 1.38f, 0.26f, 0.28f, 0.28f) // skid base
                bx(metal, 0f, 0.68f, 0f, 1.92f, 1.12f, 1.20f, 0.58f, 0.54f, 0.36f) // engine casing
                cylX(metal, -0.35f, 1.36f, 0f, 0.28f, 0.92f, 10, 0.36f, 0.40f, 0.40f) // cylindrical fuel drum
                cylY(metal, -0.82f, 1.66f, -0.24f, 0.09f, 0.92f, 8, 0.28f, 0.26f, 0.24f) // exhaust stack
                bx(metal, 0.58f, 1.38f, 0f, 0.52f, 0.36f, 0.76f, 0.38f, 0.42f, 0.42f) // gauge box
                cylY(metal, 0.58f, 1.58f, 0.16f, 0.09f, 0.04f, 8, 0.86f, 0.82f, 0.68f) // pressure dial
            }
            PropKind.BREAKER_PANEL -> {
                bx(metal, 0f, 1.15f, 0f, 0.98f, 1.35f, 0.34f, 0.46f, 0.52f, 0.50f)
                bx(metal, 0f, 1.22f, 0.18f, 0.78f, 0.76f, 0.04f, 0.20f, 0.24f, 0.24f)
                cylY(metal, -0.28f, 2.25f, 0f, 0.032f, 0.92f, 6, 0.42f, 0.46f, 0.46f) // conduit pipes
                cylY(metal, 0.28f, 2.25f, 0f, 0.032f, 0.92f, 6, 0.42f, 0.46f, 0.46f)
            }
            PropKind.OPERATING_TABLE -> {
                cylY(metal, 0f, 0.08f, 0f, 0.38f, 0.14f, 10, 0.72f, 0.78f, 0.78f, rTop = 0.28f)
                cylY(metal, 0f, 0.46f, 0f, 0.16f, 0.68f, 10, 0.84f, 0.90f, 0.90f)
                bx(metal, 0f, 0.86f, 0f, 0.94f, 0.09f, 2.04f, 0.90f, 0.94f, 0.94f)
                bx(fabric, 0f, 0.93f, 0f, 0.86f, 0.06f, 1.92f, 0.26f, 0.32f, 0.34f) // dark vinyl pad
                // Circular overhead surgical lamp & ceiling mount stalk
                cylY(metal, 0f, 2.95f, 0f, 0.045f, 0.56f, 8, 0.62f, 0.66f, 0.66f)
                cylY(metal, 0f, 2.66f, 0f, 0.42f, 0.12f, 12, 0.80f, 0.86f, 0.86f, rTop = 0.24f)
            }
            PropKind.LAB_BENCH -> {
                bx(metal, 0f, 0.86f, 0f, 1.98f, 0.08f, 0.88f, 0.26f, 0.30f, 0.32f)
                bx(metal, -0.58f, 0.41f, 0f, 0.68f, 0.82f, 0.78f, 0.68f, 0.76f, 0.76f)
                bx(metal, 0.58f, 0.41f, 0f, 0.68f, 0.82f, 0.78f, 0.68f, 0.76f, 0.76f)
                // Cylindrical glass beakers & microscope silhouette
                cylY(get("glass"), -0.52f, 1.00f, 0.10f, 0.065f, 0.20f, 8, 0.75f, 0.95f, 0.92f)
                cylY(get("glass"), -0.34f, 0.97f, -0.08f, 0.05f, 0.14f, 8, 0.95f, 0.78f, 0.55f)
                cylY(metal, 0.46f, 0.92f, 0f, 0.09f, 0.05f, 8, 0.32f, 0.36f, 0.38f)
                cylY(metal, 0.46f, 1.08f, -0.04f, 0.028f, 0.28f, 6, 0.82f, 0.86f, 0.86f)
            }
            PropKind.REAGENT_STATION -> {
                bx(metal, 0f, 0.86f, 0f, 1.40f, 0.11f, 0.90f, 0.34f, 0.42f, 0.44f)
                bx(metal, 0f, 0.40f, 0f, 1.24f, 0.80f, 0.78f, 0.52f, 0.62f, 0.64f)
                bx(metal, 0f, 1.22f, -0.22f, 0.94f, 0.56f, 0.24f, 0.28f, 0.36f, 0.38f)
                for (rx in listOf(-0.28f, -0.08f, 0.12f, 0.32f)) {
                    cylY(metal, rx, 1.18f, 0.10f, 0.052f, 0.04f, 8, 0.68f, 0.74f, 0.74f)
                }
            }
            PropKind.CONTAINMENT_TANK -> {
                // Cylindrical steel containment rings + curved shattered 240° glass arc!
                cylY(metal, 0f, 0.24f, 0f, 0.76f, 0.48f, 14, 0.44f, 0.54f, 0.56f, rTop = 0.70f)
                cylY(metal, 0f, 0.50f, 0f, 0.72f, 0.08f, 14, 0.62f, 0.68f, 0.68f)
                cylY(metal, 0f, 2.74f, 0f, 0.70f, 0.46f, 14, 0.44f, 0.54f, 0.56f, rTop = 0.76f)
                cylY(metal, 0f, 2.48f, 0f, 0.72f, 0.08f, 14, 0.62f, 0.68f, 0.68f)
                // Vertical structural steel struts
                for (ang in listOf(0.55f, 2.59f, 4.71f)) {
                    cylY(metal, cos(ang) * 0.70f, 1.50f, sin(ang) * 0.70f, 0.036f, 1.98f, 6, 0.56f, 0.62f, 0.62f)
                }
                // Curved broken glass shell (front opening shattered away toward +Z!)
                get("glass").frustumY(
                    p.x, 1.50f, p.z, 0.64f, 0.64f, 1.96f,
                    segments = 9, capBottom = false, capTop = false,
                    startAngle = yaw + 2.35f, arcAngle = 4.10f,
                )
            }
            PropKind.IV_STAND -> {
                cylY(metal, 0f, 0.98f, 0f, 0.022f, 1.92f, 8, 0.84f, 0.88f, 0.88f)
                cylY(metal, 0f, 0.06f, 0f, 0.06f, 0.08f, 8, 0.56f, 0.60f, 0.60f)
                // 4 radial caster legs
                for (i in 0 until 4) {
                    val a = i * (PI / 2.0).toFloat()
                    bx(metal, cos(a) * 0.14f, 0.045f, sin(a) * 0.14f, 0.28f, 0.032f, 0.032f, 0.72f, 0.76f, 0.76f, extraYaw = -a)
                }
                cylX(metal, 0f, 1.90f, 0f, 0.014f, 0.38f, 6, 0.88f, 0.90f, 0.90f)
                // Hanging translucent saline pouch
                bx(get("glass"), 0.14f, 1.72f, 0f, 0.11f, 0.22f, 0.055f, 0.78f, 0.92f, 0.94f)
            }
            PropKind.EXIT_TERMINAL -> {
                bx(get("exit"), 0f, 1.42f, 0f, 2.4f, 2.84f, 0.34f)
            }
            PropKind.PILLAR -> {
                val h = HospitalMap.CEILING_HEIGHT
                val pObj = models["pillar"]
                if (pObj != null) {
                    pObj.appendFitBox(
                        dung, p.x, 0f, p.z,
                        targetW = p.halfW * 2.15f, targetH = h, targetD = p.halfD * 2.15f,
                        yawRad = yaw, r = 0.84f, g = 0.88f, b = 0.88f,
                    )
                } else {
                    bx(get("wall_concrete"), 0f, h * 0.5f, 0f, p.halfW * 2f, h, p.halfD * 2f)
                    bx(metal, 0f, 0.12f, 0f, p.halfW * 2f + 0.08f, 0.24f, p.halfD * 2f + 0.08f, 0.38f, 0.40f, 0.40f)
                }
            }
            PropKind.PIPE_RUN -> {
                val py = HospitalMap.CEILING_HEIGHT - 0.30f
                cylX(metal, 0f, py, 0f, 0.085f, 18f, 8, 0.46f, 0.38f, 0.34f)
                cylX(metal, 0f, py + 0.06f, 0.22f, 0.048f, 18f, 6, 0.40f, 0.46f, 0.44f)
                for (bxOff in listOf(-7.5f, -3.5f, 0.5f, 4.5f, 8.0f)) {
                    bx(metal, bxOff, py + 0.14f, 0.10f, 0.12f, 0.24f, 0.42f, 0.28f, 0.30f, 0.30f)
                }
            }
            PropKind.FILING_CABINET -> {
                val cabObj = models["cabinet_medium"]
                if (cabObj != null) {
                    cabObj.appendFitBox(
                        furn, p.x, 0f, p.z,
                        targetW = 0.82f, targetH = 1.44f, targetD = 0.68f,
                        yawRad = yaw, r = 0.82f, g = 0.86f, b = 0.86f,
                    )
                } else {
                    bx(metal, 0f, 0.72f, 0f, 0.62f, 1.44f, 0.74f, 0.60f, 0.66f, 0.62f)
                    for (dy in listOf(0.26f, 0.60f, 0.94f, 1.26f)) {
                        bx(metal, 0f, dy, 0.375f, 0.52f, 0.28f, 0.025f, 0.54f, 0.60f, 0.56f)
                        bx(metal, 0f, dy + 0.05f, 0.395f, 0.14f, 0.055f, 0.015f, 0.86f, 0.84f, 0.76f)
                        bx(metal, 0f, dy - 0.03f, 0.40f, 0.18f, 0.028f, 0.025f, 0.28f, 0.30f, 0.30f)
                    }
                }
            }
        }
    }

    fun appendDoors(
        doors: List<DoorState>,
        unlockedMesh: MeshBuilder,
        lockedMesh: MeshBuilder,
        emissiveMesh: MeshBuilder,
    ) {
        val c = HospitalMap.CELL
        val doorW = c - 0.56f
        val doorH = HospitalMap.CEILING_HEIGHT - 0.78f

        for (d in doors) {
            val baseYaw = if (d.alongX) 0f else -(PI / 2.0).toFloat()
            val swing = d.openAmount * (PI * 0.52).toFloat()
            val yaw = baseYaw + swing

            val cellX = d.gridX * c
            val cellZ = d.gridZ * c
            val hingeX = if (d.alongX) cellX + 0.28f else cellX + c * 0.5f
            val hingeZ = if (d.alongX) cellZ + c * 0.5f else cellZ + 0.28f
            val halfW = doorW * 0.5f
            val cx = hingeX + cos(yaw) * halfW
            val cz = hingeZ - sin(yaw) * halfW

            val target = if (!d.unlocked) lockedMesh else unlockedMesh
            target.box(cx, doorH * 0.5f, cz, doorW, doorH, 0.12f, yawRad = yaw)

            val lr: Float; val lg: Float; val lb: Float
            when {
                d.unlocked -> { lr = 0.26f; lg = 0.96f; lb = 0.54f }
                d.lockType == LockType.KEYPAD || d.lockType == LockType.POWER_MAGLOCK -> { lr = 1.0f; lg = 0.68f; lb = 0.18f }
                else -> { lr = 1.0f; lg = 0.18f; lb = 0.14f }
            }
            val ledOff = doorW * 0.78f
            val lx = hingeX + cos(yaw) * ledOff
            val lz = hingeZ - sin(yaw) * ledOff
            emissiveMesh.box(lx, 1.42f, lz, 0.09f, 0.15f, 0.17f, yawRad = yaw, r = lr, g = lg, b = lb)
        }
    }

    /** Multi-part realistic 3D pickups resting flush on real surfaces with grounded contact shadows and subtle glint cues. */
    fun appendPickups(
        pickups: List<PickupState>,
        worldTime: Float,
        emissiveMesh: MeshBuilder,
        metalMesh: MeshBuilder,
        shadowMesh: MeshBuilder,
    ) {
        for (p in pickups) {
            if (p.collected) continue
            // Grounded static resting orientation — zero levitation, zero arcade bobbing/spinning!
            val restYaw = ((p.x * 1.37f + p.z * 2.19f) % (PI * 2.0).toFloat())
            val cy = cos(restYaw); val sy = sin(restYaw)
            val y = p.y
            val pulse = 0.72f + 0.28f * sin(worldTime * 3.4f + p.x * 0.7f)
            fun wx(lx: Float, lz: Float) = p.x + lx * cy + lz * sy
            fun wz(lx: Float, lz: Float) = p.z - lx * sy + lz * cy

            // Tight grounded ambient contact shadow right underneath the resting item
            shadowMesh.groundQuad(p.x, y + 0.003f, p.z, 0.20f, 0.20f, 0.08f, 0.10f, 0.12f)

            when (p.kind) {
                PickupKind.FLASHLIGHT -> {
                    // Cylindrical tactical flashlight resting sideways flush on the nightstand (bezel radius = 0.062)
                    val fy = y + 0.062f
                    metalMesh.frustumZ(wx(0f, -0.02f), fy, wz(0f, -0.02f), 0.036f, 0.038f, 0.24f, 10, restYaw, 0.24f, 0.26f, 0.28f)
                    metalMesh.frustumZ(wx(0f, 0.14f), fy, wz(0f, 0.14f), 0.038f, 0.062f, 0.10f, 10, restYaw, 0.34f, 0.36f, 0.38f)
                    metalMesh.frustumZ(wx(0f, -0.15f), fy, wz(0f, -0.15f), 0.040f, 0.038f, 0.04f, 8, restYaw, 0.56f, 0.56f, 0.54f)
                    metalMesh.box(wx(0f, 0.06f), fy + 0.040f, wz(0f, 0.06f), 0.024f, 0.018f, 0.04f, restYaw, 0.88f, 0.28f, 0.22f)
                    emissiveMesh.frustumZ(wx(0f, 0.192f), fy, wz(0f, 0.192f), 0.050f, 0.050f, 0.012f, 10, restYaw, 1.0f * pulse, 0.88f * pulse, 0.52f * pulse)
                }
                PickupKind.KEY -> {
                    // Ornate brass hospital key lying flat flush on the surface
                    metalMesh.frustumY(wx(-0.09f, 0f), y + 0.011f, wz(-0.09f, 0f), 0.058f, 0.058f, 0.022f, 10, 0.96f, 0.78f, 0.28f)
                    metalMesh.frustumY(wx(-0.09f, 0f), y + 0.013f, wz(-0.09f, 0f), 0.028f, 0.028f, 0.026f, 8, 0.12f, 0.10f, 0.06f)
                    metalMesh.cylinderX(wx(0.03f, 0f), y + 0.014f, wz(0.03f, 0f), 0.014f, 0.19f, 8, restYaw, 0.96f, 0.78f, 0.28f)
                    metalMesh.box(wx(0.08f, 0.034f), y + 0.009f, wz(0.08f, 0.034f), 0.022f, 0.018f, 0.052f, restYaw, 0.96f, 0.78f, 0.28f)
                    metalMesh.box(wx(0.115f, 0.028f), y + 0.009f, wz(0.115f, 0.028f), 0.020f, 0.018f, 0.040f, restYaw, 0.96f, 0.78f, 0.28f)
                    emissiveMesh.frustumY(wx(-0.09f, 0f), y + 0.025f, wz(-0.09f, 0f), 0.030f, 0.030f, 0.006f, 8, 1.0f * pulse, 0.84f * pulse, 0.34f * pulse)
                }
                PickupKind.KEYCARD -> {
                    // Sleek PVC lab badge lying flat flush on the operating pad
                    metalMesh.box(p.x, y + 0.008f, p.z, 0.22f, 0.016f, 0.14f, restYaw, 0.88f, 0.94f, 0.96f)
                    metalMesh.box(wx(0f, -0.042f), y + 0.018f, wz(0f, -0.042f), 0.21f, 0.004f, 0.032f, restYaw, 0.16f, 0.20f, 0.24f)
                    emissiveMesh.box(wx(-0.055f, 0.018f), y + 0.019f, wz(-0.055f, 0.018f), 0.052f, 0.005f, 0.040f, restYaw, 0.36f * pulse, 0.98f * pulse, 0.94f * pulse)
                    emissiveMesh.box(wx(0.05f, 0.022f), y + 0.019f, wz(0.05f, 0.022f), 0.07f, 0.004f, 0.016f, restYaw, 0.42f * pulse, 0.96f * pulse, 0.92f * pulse)
                }
                PickupKind.BATTERY -> {
                    // Dual upright lithium cells resting flush on floor/shelf/barrel
                    for (offX in listOf(-0.048f, 0.048f)) {
                        val bx = wx(offX, 0f); val bz = wz(offX, 0f)
                        metalMesh.frustumY(bx, y + 0.058f, bz, 0.038f, 0.038f, 0.115f, 10, 0.18f, 0.20f, 0.22f)
                        metalMesh.frustumY(bx, y + 0.098f, bz, 0.0395f, 0.0395f, 0.036f, 10, 0.92f, 0.72f, 0.18f)
                        emissiveMesh.frustumY(bx, y + 0.123f, bz, 0.018f, 0.018f, 0.016f, 8, 1.0f * pulse, 0.88f * pulse, 0.34f * pulse)
                    }
                }
                PickupKind.MEDKIT -> {
                    // White molded trauma kit sitting flat flush on floor/shelf/crate
                    val ms = restYaw * 0.25f
                    val mcy = cos(ms); val msy = sin(ms)
                    metalMesh.box(p.x, y + 0.070f, p.z, 0.30f, 0.14f, 0.23f, ms, 0.96f, 0.96f, 0.94f)
                    metalMesh.box(p.x - msy * 0.135f, y + 0.070f, p.z - mcy * 0.135f, 0.12f, 0.032f, 0.036f, ms, 0.82f, 0.18f, 0.16f)
                    emissiveMesh.box(p.x, y + 0.144f, p.z, 0.15f, 0.010f, 0.046f, ms, 1.0f * pulse, 0.20f * pulse, 0.18f * pulse)
                    emissiveMesh.box(p.x, y + 0.144f, p.z, 0.046f, 0.010f, 0.15f, ms, 1.0f * pulse, 0.20f * pulse, 0.18f * pulse)
                }
                PickupKind.DOCUMENT -> {
                    // Manila folder + sheet lying flat flush on the desk
                    val ds = 0.28f
                    metalMesh.box(p.x, y + 0.007f, p.z, 0.31f, 0.014f, 0.23f, ds, 0.72f, 0.62f, 0.42f)
                    emissiveMesh.box(p.x + 0.01f, y + 0.017f, p.z + 0.01f, 0.28f, 0.007f, 0.20f, ds + 0.09f, 0.92f * pulse, 0.88f * pulse, 0.74f * pulse)
                    emissiveMesh.box(p.x - 0.04f, y + 0.022f, p.z - 0.03f, 0.11f, 0.004f, 0.035f, ds + 0.09f, 0.95f, 0.24f, 0.20f)
                }
                PickupKind.TAPE -> {
                    // Audio cassette resting flat flush on surface
                    val ts = restYaw * 0.4f
                    val tcy = cos(ts); val tsy = sin(ts)
                    metalMesh.box(p.x, y + 0.016f, p.z, 0.22f, 0.032f, 0.14f, ts, 0.20f, 0.22f, 0.25f)
                    metalMesh.box(p.x, y + 0.034f, p.z, 0.18f, 0.006f, 0.095f, ts, 0.76f, 0.82f, 0.88f)
                    emissiveMesh.frustumY(p.x - tcy * 0.046f, y + 0.039f, p.z + tsy * 0.046f, 0.024f, 0.024f, 0.006f, 8, 0.58f * pulse, 0.86f * pulse, 1.0f * pulse)
                    emissiveMesh.frustumY(p.x + tcy * 0.046f, y + 0.039f, p.z - tsy * 0.046f, 0.024f, 0.024f, 0.006f, 8, 0.58f * pulse, 0.86f * pulse, 1.0f * pulse)
                }
                PickupKind.DRIVE -> {
                    // Ruggedized Lazarus Blackbox drive sitting solidly flush on crate lid
                    metalMesh.box(p.x, y + 0.050f, p.z, 0.26f, 0.10f, 0.16f, restYaw, 0.24f, 0.26f, 0.28f)
                    metalMesh.box(p.x, y + 0.104f, p.z, 0.22f, 0.010f, 0.12f, restYaw, 0.88f, 0.52f, 0.12f)
                    emissiveMesh.box(wx(0.06f, 0.082f), y + 0.056f, wz(0.06f, 0.082f), 0.036f, 0.022f, 0.012f, restYaw, 1.0f * pulse, 0.62f * pulse, 0.14f * pulse)
                    emissiveMesh.box(wx(-0.02f, 0.082f), y + 0.056f, wz(-0.02f, 0.082f), 0.036f, 0.022f, 0.012f, restYaw, 1.0f, 0.22f, 0.16f)
                }
            }
        }
    }

    /**
     * Renders the realistic haunted patient apparition (Subject Zero) as an organically
     * undulating, camera-facing billboard mesh with billowing gown, eerie hover, head twitch,
     * automatic idle/lunge pose selection, horizontal mirror facing, and grounded shadow mist.
     *
     * @return true if placed into [lungeMesh], false if placed into [idleMesh].
     */
    fun appendGhost(
        x: Float, z: Float, yaw: Float,
        camX: Float, camZ: Float,
        animTime: Float, state: MonsterState, headYawOffset: Float,
        idleMesh: MeshBuilder, lungeMesh: MeshBuilder, shadowMesh: MeshBuilder,
        isSilhouetteOnly: Boolean = false,
        jumpscare: Boolean = false,
        forceLunge: Boolean = false,
        highDetail: Boolean = true,
        scale: Float = 1.0f,
    ): Boolean {
        val aggressive = forceLunge || jumpscare || state == MonsterState.CHASE || state == MonsterState.ATTACK
        val agitation = when {
            jumpscare -> 1.0f
            state == MonsterState.ATTACK -> 0.95f
            state == MonsterState.CHASE -> 0.78f
            state == MonsterState.INVESTIGATE || forceLunge -> 0.45f
            else -> 0.16f
        }

        // Determine ghost's lateral travel direction relative to camera right so lunge pose points naturally
        val toCamX = camX - x
        val toCamZ = camZ - z
        val len = sqrt(toCamX * toCamX + toCamZ * toCamZ).coerceAtLeast(0.001f)
        val rightX = toCamZ / len
        val rightZ = -toCamX / len
        val fwdX = sin(yaw)
        val fwdZ = -cos(yaw)
        val sideDot = fwdX * rightX + fwdZ * rightZ
        val flipU = sideDot > 0.08f
        val useLunge = aggressive || (state == MonsterState.PATROL && abs(sideDot) > 0.65f)

        val hover = if (jumpscare) 0.02f else (0.04f + sin(animTime * (1.9f + agitation * 1.4f)) * (0.045f + agitation * 0.02f))
        // Occasional sharp unnatural head-twitch snap
        val twitchWave = sin(animTime * 2.7f) * sin(animTime * 6.9f)
        val twitch = headYawOffset * 1.8f + (if (twitchWave > 0.78f || agitation > 0.7f) sin(animTime * 27f) * (0.28f + agitation * 0.25f) else 0f)
        val leanFwd = if (aggressive) 0.24f else 0.06f

        val height = (if (useLunge) 2.24f else 2.22f) * scale
        val width = (if (useLunge) 1.62f else 1.50f) * scale
        val cols = if (highDetail) 6 else 4
        val rows = if (highDetail) 10 else 6

        val tr: Float; val tg: Float; val tb: Float
        when {
            isSilhouetteOnly -> { tr = 0.56f; tg = 0.62f; tb = 0.64f }
            state == MonsterState.CHASE || state == MonsterState.ATTACK || jumpscare -> { tr = 1.04f; tg = 0.90f; tb = 0.88f }
            else -> { tr = 0.96f; tg = 0.98f; tb = 0.98f }
        }

        val target = if (useLunge) lungeMesh else idleMesh
        target.deformedBillboard(
            x = x, baseY = hover, z = z,
            camX = camX, camZ = camZ,
            width = width, height = height,
            cols = cols, rows = rows,
            time = animTime,
            agitation = agitation,
            headTwitch = twitch,
            leanFwd = leanFwd,
            flipU = flipU,
            tr = tr, tg = tg, tb = tb,
        )

        // Soft dark grounding mist pool beneath the ghost
        shadowMesh.groundQuad(x, 0.015f, z, 0.72f * scale, 0.72f * scale, 0.06f, 0.08f, 0.09f)
        return useLunge
    }
}
