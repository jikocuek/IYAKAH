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
import kotlin.math.cos
import kotlin.math.sin

data class StaticBatch(
    val tex: TexId,
    val mesh: GpuMesh,
    val shininess: Float = 18f,
    val specStrength: Float = 0.14f,
    val wetness: Float = 0f,
    val isAlpha: Boolean = false,
)

object HospitalGeometry {

    fun buildStaticBatches(map: HospitalMap): List<StaticBatch> {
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

                // Floor & ceiling with subtle baked edge Ambient Occlusion near walls
                val aoW = if (isSolid(map, x - 1, z)) 0.56f else 0.96f
                val aoE = if (isSolid(map, x + 1, z)) 0.56f else 0.96f
                val aoN = if (isSolid(map, x, z - 1)) 0.56f else 0.96f
                val aoS = if (isSolid(map, x, z + 1)) 0.56f else 0.96f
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
                    x0, h, z0, 0f, 0f, ao00 * 0.85f,
                    x1, h, z0, 1f, 0f, ao10 * 0.85f,
                    x1, h, z1, 1f, 1f, ao11 * 0.85f,
                    x0, h, z1, 0f, 1f, ao01 * 0.85f,
                    0f, -1f, 0f,
                )

                // Walls bordering solid cells
                val wallKey = when {
                    area.isUnderground || area == AreaId.GENERATOR_ROOM -> "wall_concrete"
                    area == AreaId.MEDICAL_LAB || area == AreaId.OPERATION_THEATER -> "wall_lab"
                    else -> "wall_tile"
                }
                val wb = get(wallKey)
                val botAo = 0.50f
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

                // Observation glass windows with lower concrete knee-wall & upper header
                if (tile == TileType.GLASS) {
                    val alongX = isSolid(map, x - 1, z) || isSolid(map, x + 1, z) ||
                        map.getTile(x - 1, z) == TileType.DOOR || map.getTile(x + 1, z) == TileType.DOOR
                    val cx = x0 + c * 0.5f; val cz = z0 + c * 0.5f
                    if (alongX) {
                        wb.box(cx, 0.45f, cz, c, 0.9f, 0.28f)
                        wb.box(cx, h - 0.3f, cz, c, 0.6f, 0.28f)
                        get("glass").box(cx, 1.75f, cz, c - 0.08f, 1.7f, 0.08f)
                    } else {
                        wb.box(cx, 0.45f, cz, 0.28f, 0.9f, c)
                        wb.box(cx, h - 0.3f, cz, 0.28f, 0.6f, c)
                        get("glass").box(cx, 1.75f, cz, 0.08f, 1.7f, c - 0.08f)
                    }
                }

                // Door frame lintel & side jambs
                if (tile == TileType.DOOR) {
                    val door = map.doorsByCell[x to z]
                    if (door != null) {
                        val cx = x0 + c * 0.5f; val cz = z0 + c * 0.5f
                        val frame = get("metal")
                        if (door.alongX) {
                            frame.box(cx, h - 0.38f, cz, c, 0.76f, 0.32f, r = 0.55f, g = 0.58f, b = 0.58f)
                            frame.box(x0 + 0.14f, (h - 0.76f) * 0.5f, cz, 0.28f, h - 0.76f, 0.32f, r = 0.55f, g = 0.58f, b = 0.58f)
                            frame.box(x1 - 0.14f, (h - 0.76f) * 0.5f, cz, 0.28f, h - 0.76f, 0.32f, r = 0.55f, g = 0.58f, b = 0.58f)
                        } else {
                            frame.box(cx, h - 0.38f, cz, 0.32f, 0.76f, c, r = 0.55f, g = 0.58f, b = 0.58f)
                            frame.box(cx, (h - 0.76f) * 0.5f, z0 + 0.14f, 0.32f, h - 0.76f, 0.28f, r = 0.55f, g = 0.58f, b = 0.58f)
                            frame.box(cx, (h - 0.76f) * 0.5f, z1 - 0.14f, 0.32f, h - 0.76f, 0.28f, r = 0.55f, g = 0.58f, b = 0.58f)
                        }
                    }
                }
            }
        }

        // Static props
        for (prop in map.props) {
            addProp(prop, ::get)
        }

        // Blood & scratched symbol decals
        for (d in map.decals) {
            addDecal(d, get(if (d.isSymbol) "symbol" else "blood"))
        }

        // Ceiling fixture housings for lights
        val metal = get("metal")
        for (light in map.lights) {
            if (!light.isEmissiveTube) continue
            if (light.isEmergency) {
                metal.box(light.x, light.y + 0.08f, light.z, 0.28f, 0.10f, 0.28f, r = 0.35f, g = 0.35f, b = 0.35f)
            } else {
                metal.box(light.x, light.y + 0.07f, light.z, 1.35f, 0.08f, 0.28f, r = 0.55f, g = 0.58f, b = 0.58f)
            }
        }

        val out = mutableListOf<StaticBatch>()
        fun add(key: String, tex: TexId, shin: Float = 18f, spec: Float = 0.14f, wet: Float = 0f, alpha: Boolean = false) {
            val b = builders[key] ?: return
            if (b.vertexCount == 0) return
            out += StaticBatch(tex, b.toGpuMesh(), shin, spec, wet, alpha)
        }

        add("wall_tile", TexId.WALL_TILE, shin = 22f, spec = 0.16f)
        add("wall_concrete", TexId.WALL_CONCRETE, shin = 10f, spec = 0.08f, wet = 0.18f)
        add("wall_lab", TexId.WALL_LAB, shin = 36f, spec = 0.28f)
        add("floor_tile", TexId.FLOOR_TILE, shin = 32f, spec = 0.24f, wet = 0.28f)
        add("floor_tile_wet", TexId.FLOOR_TILE, shin = 56f, spec = 0.55f, wet = 0.92f)
        add("floor_concrete", TexId.FLOOR_CONCRETE, shin = 28f, spec = 0.28f, wet = 0.65f)
        add("ceiling", TexId.CEILING, shin = 8f, spec = 0.05f)
        add("metal", TexId.METAL_RUST, shin = 42f, spec = 0.42f)
        add("fabric", TexId.FABRIC, shin = 6f, spec = 0.04f)
        add("wood", TexId.WOOD, shin = 18f, spec = 0.14f)
        add("exit", TexId.DOOR_EXIT, shin = 34f, spec = 0.35f)
        // Alpha decals & glass rendered after opaque pass
        add("blood", TexId.BLOOD, shin = 64f, spec = 0.68f, alpha = true)
        add("symbol", TexId.SYMBOL, shin = 12f, spec = 0.08f, alpha = true)
        add("glass", TexId.GLASS, shin = 68f, spec = 0.72f, alpha = true)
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

    private fun addProp(p: PropDef, get: (String) -> MeshBuilder) {
        val metal = get("metal")
        val fabric = get("fabric")
        val wood = get("wood")
        val yaw = Math.toRadians(p.yawDeg.toDouble()).toFloat()
        val cy = cos(yaw); val sy = sin(yaw)
        fun bx(b: MeshBuilder, lx: Float, y: Float, lz: Float, sx: Float, ssy: Float, sz: Float, r: Float = 1f, g: Float = 1f, bl: Float = 1f) {
            b.box(p.x + lx * cy + lz * sy, y, p.z - lx * sy + lz * cy, sx, ssy, sz, yaw, r, g, bl)
        }

        when (p.kind) {
            PropKind.BED -> {
                bx(metal, 0f, 0.36f, 0f, 1.05f, 0.12f, 2.0f)
                bx(metal, 0f, 0.72f, -0.96f, 1.05f, 0.85f, 0.08f) // headboard
                bx(metal, 0f, 0.56f, 0.96f, 1.05f, 0.52f, 0.08f) // footboard
                bx(metal, -0.48f, 0.18f, -0.92f, 0.08f, 0.36f, 0.08f)
                bx(metal, 0.48f, 0.18f, -0.92f, 0.08f, 0.36f, 0.08f)
                bx(metal, -0.48f, 0.18f, 0.92f, 0.08f, 0.36f, 0.08f)
                bx(metal, 0.48f, 0.18f, 0.92f, 0.08f, 0.36f, 0.08f)
                bx(fabric, 0f, 0.54f, 0f, 0.96f, 0.24f, 1.84f)
                bx(fabric, 0f, 0.70f, -0.68f, 0.68f, 0.12f, 0.36f, 0.92f, 0.90f, 0.84f)
            }
            PropKind.GURNEY -> {
                bx(metal, 0f, 0.74f, 0f, 0.88f, 0.08f, 1.86f, 0.88f, 0.92f, 0.92f)
                bx(metal, -0.38f, 0.37f, -0.78f, 0.06f, 0.74f, 0.06f)
                bx(metal, 0.38f, 0.37f, -0.78f, 0.06f, 0.74f, 0.06f)
                bx(metal, -0.38f, 0.37f, 0.78f, 0.06f, 0.74f, 0.06f)
                bx(metal, 0.38f, 0.37f, 0.78f, 0.06f, 0.74f, 0.06f)
                bx(metal, -0.44f, 0.92f, 0f, 0.04f, 0.18f, 1.4f, 0.85f, 0.88f, 0.88f)
                bx(fabric, 0f, 0.84f, 0f, 0.82f, 0.12f, 1.78f)
            }
            PropKind.WHEELCHAIR -> {
                bx(metal, -0.34f, 0.34f, 0.05f, 0.05f, 0.66f, 0.66f, 0.32f, 0.34f, 0.36f)
                bx(metal, 0.34f, 0.34f, 0.05f, 0.05f, 0.66f, 0.66f, 0.32f, 0.34f, 0.36f)
                bx(fabric, 0f, 0.48f, 0f, 0.56f, 0.07f, 0.52f, 0.35f, 0.38f, 0.40f)
                bx(fabric, 0f, 0.78f, -0.24f, 0.56f, 0.56f, 0.06f, 0.35f, 0.38f, 0.40f)
                bx(metal, -0.30f, 0.68f, 0f, 0.05f, 0.05f, 0.54f, 0.75f, 0.78f, 0.78f)
                bx(metal, 0.30f, 0.68f, 0f, 0.05f, 0.05f, 0.54f, 0.75f, 0.78f, 0.78f)
                bx(metal, -0.28f, 1.06f, -0.28f, 0.04f, 0.04f, 0.18f, 0.25f, 0.25f, 0.25f)
                bx(metal, 0.28f, 1.06f, -0.28f, 0.04f, 0.04f, 0.18f, 0.25f, 0.25f, 0.25f)
            }
            PropKind.DESK -> {
                val w = maxOf(p.halfW * 2f, p.halfD * 2f)
                bx(wood, 0f, 0.80f, 0f, w, 0.09f, 0.86f)
                bx(wood, -w * 0.44f, 0.39f, 0f, 0.14f, 0.78f, 0.80f)
                bx(wood, w * 0.44f, 0.39f, 0f, 0.14f, 0.78f, 0.80f)
                bx(wood, 0f, 0.44f, -0.36f, w - 0.16f, 0.68f, 0.08f)
            }
            PropKind.NIGHTSTAND -> {
                bx(wood, 0f, 0.34f, 0f, 0.64f, 0.68f, 0.56f, 0.86f, 0.84f, 0.80f)
                bx(metal, 0f, 0.50f, 0.29f, 0.18f, 0.04f, 0.04f)
            }
            PropKind.CHAIR -> {
                bx(wood, 0f, 0.46f, 0f, 0.52f, 0.06f, 0.50f)
                bx(wood, 0f, 0.74f, -0.22f, 0.52f, 0.52f, 0.06f)
                bx(metal, -0.22f, 0.23f, -0.20f, 0.05f, 0.46f, 0.05f)
                bx(metal, 0.22f, 0.23f, -0.20f, 0.05f, 0.46f, 0.05f)
                bx(metal, -0.22f, 0.23f, 0.20f, 0.05f, 0.46f, 0.05f)
                bx(metal, 0.22f, 0.23f, 0.20f, 0.05f, 0.46f, 0.05f)
            }
            PropKind.SHELF -> {
                bx(metal, -0.38f, 1.0f, -0.82f, 0.07f, 2.0f, 0.07f)
                bx(metal, 0.38f, 1.0f, -0.82f, 0.07f, 2.0f, 0.07f)
                bx(metal, -0.38f, 1.0f, 0.82f, 0.07f, 2.0f, 0.07f)
                bx(metal, 0.38f, 1.0f, 0.82f, 0.07f, 2.0f, 0.07f)
                for (syOff in listOf(0.25f, 0.92f, 1.56f, 1.98f)) {
                    bx(metal, 0f, syOff, 0f, 0.82f, 0.05f, 1.72f)
                }
            }
            PropKind.CRATE -> bx(wood, 0f, 0.42f, 0f, 0.84f, 0.84f, 0.84f, 0.78f, 0.68f, 0.56f)
            PropKind.BARREL -> {
                bx(metal, 0f, 0.48f, 0f, 0.62f, 0.96f, 0.62f, 0.68f, 0.52f, 0.42f)
                bx(metal, 0f, 0.28f, 0f, 0.66f, 0.06f, 0.66f, 0.35f, 0.32f, 0.30f)
                bx(metal, 0f, 0.72f, 0f, 0.66f, 0.06f, 0.66f, 0.35f, 0.32f, 0.30f)
            }
            PropKind.LOCKER -> {
                bx(metal, 0f, 1.12f, 0f, 0.78f, 2.24f, 0.74f, 0.56f, 0.68f, 0.66f)
                // Dark vent slats on front face so players easily recognize hiding lockers!
                for (vy in listOf(1.75f, 1.86f, 1.97f, 0.38f, 0.49f)) {
                    bx(metal, 0f, vy, 0.38f, 0.50f, 0.045f, 0.03f, 0.14f, 0.18f, 0.18f)
                }
                bx(metal, 0.24f, 1.16f, 0.39f, 0.06f, 0.20f, 0.05f, 0.90f, 0.78f, 0.48f) // amber handle highlight
            }
            PropKind.GENERATOR -> {
                bx(metal, 0f, 0.68f, 0f, 1.95f, 1.32f, 1.24f, 0.58f, 0.56f, 0.42f)
                bx(metal, -0.55f, 1.52f, 0f, 0.32f, 0.42f, 0.32f, 0.34f, 0.36f, 0.36f)
                bx(metal, 0.55f, 1.48f, 0f, 0.52f, 0.30f, 0.76f, 0.44f, 0.46f, 0.44f)
            }
            PropKind.BREAKER_PANEL -> {
                bx(metal, 0f, 1.15f, 0f, 0.98f, 1.35f, 0.34f, 0.48f, 0.54f, 0.52f)
                bx(metal, 0f, 1.22f, 0.19f, 0.76f, 0.72f, 0.04f, 0.22f, 0.26f, 0.26f)
            }
            PropKind.OPERATING_TABLE -> {
                bx(metal, 0f, 0.42f, 0f, 0.42f, 0.84f, 0.48f, 0.82f, 0.88f, 0.88f)
                bx(metal, 0f, 0.86f, 0f, 0.96f, 0.10f, 2.02f, 0.92f, 0.96f, 0.96f)
                bx(metal, 0f, 2.68f, 0f, 0.75f, 0.12f, 0.75f, 0.78f, 0.84f, 0.84f)
            }
            PropKind.LAB_BENCH -> {
                bx(metal, 0f, 0.86f, 0f, 1.95f, 0.09f, 0.86f, 0.32f, 0.36f, 0.38f)
                bx(metal, -0.58f, 0.41f, 0f, 0.68f, 0.82f, 0.78f, 0.68f, 0.76f, 0.76f)
                bx(metal, 0.58f, 0.41f, 0f, 0.68f, 0.82f, 0.78f, 0.68f, 0.76f, 0.76f)
            }
            PropKind.REAGENT_STATION -> {
                bx(metal, 0f, 0.86f, 0f, 1.38f, 0.12f, 0.88f, 0.36f, 0.44f, 0.46f)
                bx(metal, 0f, 0.40f, 0f, 1.24f, 0.80f, 0.78f, 0.52f, 0.62f, 0.64f)
                bx(metal, 0f, 1.22f, -0.22f, 0.92f, 0.56f, 0.24f, 0.28f, 0.36f, 0.38f)
            }
            PropKind.CONTAINMENT_TANK -> {
                bx(metal, 0f, 0.24f, 0f, 1.48f, 0.48f, 1.48f, 0.46f, 0.56f, 0.58f)
                bx(metal, 0f, 2.75f, 0f, 1.48f, 0.46f, 1.48f, 0.46f, 0.56f, 0.58f)
                // Jagged broken glass cylinder panels (front panel shattered away!)
                val gl = get("glass")
                bx(gl, -0.58f, 1.48f, 0f, 0.08f, 2.0f, 1.05f)
                bx(gl, 0.58f, 1.48f, 0f, 0.08f, 2.0f, 1.05f)
                bx(gl, 0f, 1.48f, -0.58f, 1.05f, 2.0f, 0.08f)
            }
            PropKind.IV_STAND -> {
                bx(metal, 0f, 0.95f, 0f, 0.05f, 1.9f, 0.05f, 0.82f, 0.86f, 0.86f)
                bx(metal, 0f, 0.04f, 0f, 0.44f, 0.06f, 0.44f, 0.72f, 0.76f, 0.76f)
                bx(metal, 0f, 1.88f, 0f, 0.36f, 0.04f, 0.04f, 0.85f, 0.88f, 0.88f)
            }
            PropKind.EXIT_TERMINAL -> {
                bx(get("exit"), 0f, 1.42f, 0f, 2.4f, 2.84f, 0.34f)
            }
            PropKind.PILLAR -> {
                val h = HospitalMap.CEILING_HEIGHT
                bx(get("wall_concrete"), 0f, h * 0.5f, 0f, p.halfW * 2f, h, p.halfD * 2f)
            }
            PropKind.PIPE_RUN -> {
                bx(metal, 0f, HospitalMap.CEILING_HEIGHT - 0.32f, 0f, 18f, 0.18f, 0.18f, 0.45f, 0.38f, 0.34f)
            }
            PropKind.FILING_CABINET -> {
                bx(metal, 0f, 0.72f, 0f, 0.62f, 1.44f, 0.74f, 0.62f, 0.68f, 0.64f)
                for (dy in listOf(0.28f, 0.62f, 0.96f, 1.26f)) {
                    bx(metal, 0f, dy, 0.38f, 0.48f, 0.03f, 0.03f, 0.25f, 0.28f, 0.28f)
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

            // Emissive status LED badge on both sides of the door panel
            val (lr, lg, lb) = when {
                d.unlocked -> Triple(0.28f, 0.95f, 0.52f)
                d.lockType == LockType.KEYPAD || d.lockType == LockType.POWER_MAGLOCK -> Triple(1.0f, 0.68f, 0.18f)
                else -> Triple(1.0f, 0.18f, 0.14f)
            }
            val ledOff = doorW * 0.78f
            val lx = hingeX + cos(yaw) * ledOff
            val lz = hingeZ - sin(yaw) * ledOff
            emissiveMesh.box(lx, 1.42f, lz, 0.10f, 0.16f, 0.18f, yawRad = yaw, r = lr, g = lg, b = lb)
        }
    }

    fun appendPickups(
        pickups: List<PickupState>,
        worldTime: Float,
        emissiveMesh: MeshBuilder,
        metalMesh: MeshBuilder,
    ) {
        for (p in pickups) {
            if (p.collected) continue
            val bob = sin(worldTime * 2.8f + p.x) * 0.045f
            val spin = worldTime * 1.1f + p.z
            val y = p.y + bob + 0.06f
            val pulse = 0.75f + 0.25f * sin(worldTime * 4.2f + p.x * 0.7f)

            when (p.kind) {
                PickupKind.FLASHLIGHT -> {
                    metalMesh.box(p.x, y, p.z, 0.10f, 0.10f, 0.34f, yawRad = spin, r = 0.9f, g = 0.9f, b = 0.9f)
                    emissiveMesh.box(p.x, y + 0.09f, p.z, 0.14f, 0.05f, 0.14f, yawRad = spin, r = 1.0f * pulse, g = 0.85f * pulse, b = 0.45f * pulse)
                }
                PickupKind.KEY -> {
                    emissiveMesh.box(p.x, y + 0.06f, p.z, 0.26f, 0.06f, 0.10f, yawRad = spin, r = 1.0f * pulse, g = 0.82f * pulse, b = 0.32f * pulse)
                }
                PickupKind.KEYCARD -> {
                    emissiveMesh.box(p.x, y + 0.06f, p.z, 0.22f, 0.04f, 0.15f, yawRad = spin, r = 0.42f * pulse, g = 0.96f * pulse, b = 0.92f * pulse)
                }
                PickupKind.BATTERY -> {
                    metalMesh.box(p.x, y + 0.06f, p.z, 0.18f, 0.14f, 0.12f, yawRad = spin, r = 0.85f, g = 0.82f, b = 0.42f)
                    emissiveMesh.box(p.x, y + 0.15f, p.z, 0.10f, 0.04f, 0.08f, yawRad = spin, r = 0.95f * pulse, g = 0.88f * pulse, b = 0.35f * pulse)
                }
                PickupKind.MEDKIT -> {
                    metalMesh.box(p.x, y + 0.08f, p.z, 0.28f, 0.16f, 0.22f, yawRad = spin * 0.4f, r = 0.95f, g = 0.95f, b = 0.95f)
                    emissiveMesh.box(p.x, y + 0.18f, p.z, 0.14f, 0.04f, 0.06f, yawRad = spin * 0.4f, r = 1.0f, g = 0.22f, b = 0.20f)
                }
                PickupKind.DOCUMENT -> {
                    emissiveMesh.box(p.x, y + 0.02f, p.z, 0.32f, 0.03f, 0.24f, yawRad = 0.3f, r = 0.92f * pulse, g = 0.88f * pulse, b = 0.72f * pulse)
                }
                PickupKind.TAPE -> {
                    emissiveMesh.box(p.x, y + 0.04f, p.z, 0.20f, 0.05f, 0.14f, yawRad = spin * 0.6f, r = 0.72f * pulse, g = 0.84f * pulse, b = 0.96f * pulse)
                }
                PickupKind.DRIVE -> {
                    emissiveMesh.box(p.x, y + 0.08f, p.z, 0.24f, 0.10f, 0.14f, yawRad = spin, r = 1.0f, g = 0.62f, b = 0.14f)
                }
            }
        }
    }

    /** Appends the tall, gaunt, articulated animated horror creature (Subject Zero). */
    fun appendMonster(
        x: Float, z: Float, yaw: Float,
        animTime: Float, state: MonsterState, headYawOffset: Float,
        skinMesh: MeshBuilder, emissiveMesh: MeshBuilder,
        isSilhouetteOnly: Boolean = false,
        jumpscare: Boolean = false,
    ) {
        val cy = cos(yaw); val sy = sin(yaw)
        // Forward in world is (sin(yaw), -cos(yaw)), right is (cos(yaw), sin(yaw))
        val fx = sy; val fz = -cy
        val rx = cy; val rz = sy

        val moving = state == MonsterState.PATROL || state == MonsterState.INVESTIGATE || state == MonsterState.CHASE || state == MonsterState.RETURN
        val strideAmp = when (state) {
            MonsterState.CHASE -> 0.68f
            MonsterState.INVESTIGATE -> 0.48f
            else -> if (moving) 0.34f else 0.02f
        }
        val stride = sin(animTime * 4.2f) * strideAmp
        val hunch = when {
            jumpscare -> 0.15f
            state == MonsterState.CHASE -> 0.36f
            state == MonsterState.ATTACK -> 0.48f
            else -> 0.20f
        }
        val bob = if (moving) kotlin.math.abs(cos(animTime * 4.2f)) * 0.08f else sin(animTime * 1.9f) * 0.025f
        val tint = if (isSilhouetteOnly) 0.12f else 0.92f
        val tr = tint; val tg = tint * 0.88f; val tb = tint * 0.88f

        fun part(m: MeshBuilder, rightOff: Float, up: Float, fwdOff: Float, sx: Float, ssy: Float, sz: Float, pitch: Float = 0f, extraYaw: Float = 0f, r: Float = tr, g: Float = tg, b: Float = tb) {
            m.box(
                cx = x + rx * rightOff + fx * fwdOff,
                cy = up + bob,
                cz = z + rz * rightOff + fz * fwdOff,
                sx = sx, sy = ssy, sz = sz,
                yawRad = -(yaw + extraYaw),
                pitchRad = pitch,
                r = r, g = g, b = b,
            )
        }

        // Elongated digitigrade-style legs
        part(skinMesh, -0.18f, 0.56f, -stride * 0.24f, 0.14f, 1.12f, 0.16f, pitch = stride)
        part(skinMesh, 0.18f, 0.56f, stride * 0.24f, 0.14f, 1.12f, 0.16f, pitch = -stride)

        // Pelvis & gaunt hunched torso + exposed rib bars
        part(skinMesh, 0f, 1.16f, 0f, 0.46f, 0.22f, 0.26f)
        part(skinMesh, 0f, 1.56f, hunch * 0.28f, 0.56f, 0.68f, 0.28f, pitch = -hunch)
        for (ry in listOf(1.38f, 1.52f, 1.66f)) {
            part(skinMesh, 0f, ry, hunch * 0.28f + 0.14f, 0.48f, 0.05f, 0.06f, pitch = -hunch, r = tr * 0.55f, g = tg * 0.42f, b = tb * 0.42f)
        }

        // Broad bony shoulders & unnaturally long clawed arms
        part(skinMesh, 0f, 1.88f, hunch * 0.44f, 0.82f, 0.16f, 0.24f)
        val armSwingL = if (state == MonsterState.ATTACK || jumpscare) -1.25f else -stride * 0.85f - 0.18f
        val armSwingR = if (state == MonsterState.ATTACK || jumpscare) -1.35f + sin(animTime * 9f) * 0.4f else stride * 0.85f - 0.18f
        part(skinMesh, -0.44f, 1.38f, hunch * 0.4f + sin(-armSwingL) * 0.34f, 0.12f, 1.04f, 0.13f, pitch = armSwingL)
        part(skinMesh, 0.44f, 1.38f, hunch * 0.4f + sin(-armSwingR) * 0.34f, 0.12f, 1.04f, 0.13f, pitch = armSwingR)
        // Jagged bloodied claws
        part(skinMesh, -0.44f, 0.86f, hunch * 0.4f + sin(-armSwingL) * 0.72f, 0.16f, 0.26f, 0.08f, r = tr * 0.65f, g = tg * 0.2f, b = tb * 0.2f)
        part(skinMesh, 0.44f, 0.86f, hunch * 0.4f + sin(-armSwingR) * 0.72f, 0.16f, 0.26f, 0.08f, r = tr * 0.65f, g = tg * 0.2f, b = tb * 0.2f)

        // Twitching elongated skull-like head & hollow glowing eyes
        val twitch = if (jumpscare) sin(animTime * 28f) * 0.25f else sin(animTime * 3.7f) * 0.07f
        val hy = if (jumpscare) 1.72f else 2.12f
        val hFwd = hunch * 0.56f + (if (jumpscare) 0.18f else 0f)
        part(skinMesh, 0f, hy, hFwd, 0.34f, 0.40f, 0.36f, extraYaw = headYawOffset + twitch)
        // Gap jaw (drops open wider during chase/attack/jumpscare)
        val jawDrop = if (jumpscare || state == MonsterState.ATTACK || state == MonsterState.CHASE) 0.10f else 0.03f
        part(skinMesh, 0f, hy - 0.18f - jawDrop, hFwd + 0.06f, 0.24f, 0.12f, 0.26f, extraYaw = headYawOffset + twitch, r = 0.24f, g = 0.08f, b = 0.08f)

        // Glowing hollow eyes visible in the dark fog
        val eyeR = 1.0f
        val eyeG = if (state == MonsterState.CHASE || jumpscare) 0.22f else 0.68f
        val eyeB = if (state == MonsterState.CHASE || jumpscare) 0.16f else 0.46f
        val eyeSize = if (jumpscare) 0.065f else 0.048f
        val eyeYaw = yaw + headYawOffset + twitch
        val efx = sin(eyeYaw); val efz = -cos(eyeYaw)
        val erx = cos(eyeYaw); val erz = sin(eyeYaw)
        val headX = x + fx * hFwd
        val headZ = z + fz * hFwd
        emissiveMesh.box(headX + erx * -0.08f + efx * 0.19f, hy + bob + 0.05f, headZ + erz * -0.08f + efz * 0.19f, eyeSize, eyeSize * 0.7f, 0.03f, yawRad = -eyeYaw, r = eyeR, g = eyeG, b = eyeB)
        emissiveMesh.box(headX + erx * 0.08f + efx * 0.19f, hy + bob + 0.05f, headZ + erz * 0.08f + efz * 0.19f, eyeSize, eyeSize * 0.7f, 0.03f, yawRad = -eyeYaw, r = eyeR, g = eyeG, b = eyeB)
    }
}
