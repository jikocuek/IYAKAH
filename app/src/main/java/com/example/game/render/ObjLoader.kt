package com.example.game.render

import android.content.res.AssetManager
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Compact parsed Wavefront .obj mesh ready to be transformed and baked into static GPU VBO batches.
 * Coordinates are flattened per-triangle (3 vertices per face triangle).
 */
class ObjMesh(
    private val positions: FloatArray,
    private val normals: FloatArray,
    private val uvs: FloatArray,
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    val minZ: Float,
    val maxZ: Float,
) {
    val vertexCount: Int get() = positions.size / 3
    val width: Float get() = (maxX - minX).coerceAtLeast(0.001f)
    val height: Float get() = (maxY - minY).coerceAtLeast(0.001f)
    val depth: Float get() = (maxZ - minZ).coerceAtLeast(0.001f)
    val centerX: Float get() = (minX + maxX) * 0.5f
    val centerZ: Float get() = (minZ + maxZ) * 0.5f

    /**
     * Appends this mesh into [builder], centered horizontally at ([worldX], [worldZ]) with its
     * bottom (`minY`) resting flush on [worldY] (unless [centerY] is true).
     */
    fun appendInto(
        builder: MeshBuilder,
        worldX: Float,
        worldY: Float,
        worldZ: Float,
        yawRad: Float = 0f,
        scale: Float = 1f,
        pitchRad: Float = 0f,
        rollRad: Float = 0f,
        r: Float = 1f,
        g: Float = 1f,
        b: Float = 1f,
        scaleX: Float = scale,
        scaleY: Float = scale,
        scaleZ: Float = scale,
        centerY: Boolean = false,
        aoFloorStrength: Float = 0.28f,
    ) {
        val cy = cos(yawRad); val sy = sin(yawRad)
        val cp = cos(pitchRad); val sp = sin(pitchRad)
        val cr = cos(rollRad); val sr = sin(rollRad)
        val ox = centerX
        val oy = if (centerY) (minY + maxY) * 0.5f else minY
        val oz = centerZ
        val invH = 1f / height

        val count = vertexCount
        var vi = 0
        var ui = 0
        while (vi < count * 3) {
            val lx0 = (positions[vi] - ox) * scaleX
            val ly0 = (positions[vi + 1] - oy) * scaleY
            val lz0 = (positions[vi + 2] - oz) * scaleZ

            // Roll (Z) -> Pitch (X) -> Yaw (Y)
            val rx = lx0 * cr - ly0 * sr
            val ry = lx0 * sr + ly0 * cr
            val rz = lz0

            val px = rx
            val py = ry * cp - rz * sp
            val pz = ry * sp + rz * cp

            val wx = worldX + px * cy + pz * sy
            val wy = worldY + py
            val wz = worldZ - px * sy + pz * cy

            val n0x = normals[vi]
            val n0y = normals[vi + 1]
            val n0z = normals[vi + 2]

            val nrx = n0x * cr - n0y * sr
            val nry = n0x * sr + n0y * cr
            val npx = nrx
            val npy = nry * cp - n0z * sp
            val npz = nry * sp + n0z * cp

            var wnx = npx * cy + npz * sy
            var wny = npy
            var wnz = -npx * sy + npz * cy
            val nLen = sqrt(wnx * wnx + wny * wny + wnz * wnz)
            if (nLen > 1e-5f) {
                wnx /= nLen; wny /= nLen; wnz /= nLen
            } else {
                wnx = 0f; wny = 1f; wnz = 0f
            }

            // Subtle grounded height AO so bases sit heavily on dirty hospital floors
            val hNorm = ((positions[vi + 1] - minY) * invH).coerceIn(0f, 1f)
            val ao = (1f - aoFloorStrength * (1f - hNorm)).coerceIn(0.45f, 1f)

            builder.vertex(
                wx, wy, wz,
                wnx, wny, wnz,
                uvs[ui], uvs[ui + 1],
                r * ao, g * ao, b * ao,
            )
            vi += 3
            ui += 2
        }
    }

    /** Scales uniformly so the mesh height equals [targetHeight]. */
    fun appendFitHeight(
        builder: MeshBuilder,
        worldX: Float,
        worldY: Float,
        worldZ: Float,
        targetHeight: Float,
        yawRad: Float = 0f,
        pitchRad: Float = 0f,
        rollRad: Float = 0f,
        r: Float = 1f,
        g: Float = 1f,
        b: Float = 1f,
        aoFloorStrength: Float = 0.28f,
    ) {
        appendInto(
            builder = builder,
            worldX = worldX,
            worldY = worldY,
            worldZ = worldZ,
            yawRad = yawRad,
            scale = targetHeight / height,
            pitchRad = pitchRad,
            rollRad = rollRad,
            r = r,
            g = g,
            b = b,
            aoFloorStrength = aoFloorStrength,
        )
    }

    /** Scales non-uniformly so the mesh fits the exact (targetW, targetH, targetD) footprint. */
    fun appendFitBox(
        builder: MeshBuilder,
        worldX: Float,
        worldY: Float,
        worldZ: Float,
        targetW: Float,
        targetH: Float,
        targetD: Float,
        yawRad: Float = 0f,
        r: Float = 1f,
        g: Float = 1f,
        b: Float = 1f,
        aoFloorStrength: Float = 0.28f,
    ) {
        appendInto(
            builder = builder,
            worldX = worldX,
            worldY = worldY,
            worldZ = worldZ,
            yawRad = yawRad,
            scaleX = targetW / width,
            scaleY = targetH / height,
            scaleZ = targetD / depth,
            r = r,
            g = g,
            b = b,
            aoFloorStrength = aoFloorStrength,
        )
    }
}

object ObjLoader {

    private val FURNITURE_FILES = listOf(
        "bed_single",
        "chair_a",
        "chair_b",
        "armchair",
        "cabinet_medium",
        "cabinet_small",
        "shelf_big",
        "table_medium",
        "table_long",
        "lamp_standing",
        "lamp_table",
        "book_set",
        "picture_frame",
    )

    private val DUNGEON_FILES = listOf(
        "barrel_large",
        "crate_large",
        "crate_small",
        "rubble_half",
        "rubble_large",
        "pillar",
        "barrier_column",
        "table_broken",
        "bottle_green",
        "bottle_brown",
        "floor_grate",
        "key_ornate",
    )

    fun loadHospitalModels(assets: AssetManager): Map<String, ObjMesh> {
        val out = HashMap<String, ObjMesh>(FURNITURE_FILES.size + DUNGEON_FILES.size)
        for (name in FURNITURE_FILES + DUNGEON_FILES) {
            try {
                assets.open("models/$name.obj").use { stream ->
                    out[name] = parse(stream.bufferedReader())
                }
            } catch (_: Throwable) {
                // Skip gracefully if an asset cannot be opened
            }
        }
        return out
    }

    fun parse(reader: BufferedReader): ObjMesh {
        val vx = ArrayList<Float>(256)
        val vy = ArrayList<Float>(256)
        val vz = ArrayList<Float>(256)
        val vtU = ArrayList<Float>(256)
        val vtV = ArrayList<Float>(256)
        val vnX = ArrayList<Float>(256)
        val vnY = ArrayList<Float>(256)
        val vnZ = ArrayList<Float>(256)

        val outPos = ArrayList<Float>(1024)
        val outNorm = ArrayList<Float>(1024)
        val outUv = ArrayList<Float>(768)

        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY

        fun resolveIdx(raw: Int, size: Int): Int = when {
            raw > 0 -> raw - 1
            raw < 0 -> size + raw
            else -> -1
        }

        val faceV = IntArray(16)
        val faceVt = IntArray(16)
        val faceVn = IntArray(16)

        reader.useLines { lines ->
            for (rawLine in lines) {
                val line = rawLine.trim()
                if (line.isEmpty() || line[0] == '#') continue
                when {
                    line.startsWith("v ") -> {
                        val p = line.split(WHITESPACE)
                        if (p.size >= 4) {
                            val x = p[1].toFloatOrNull() ?: continue
                            val y = p[2].toFloatOrNull() ?: continue
                            val z = p[3].toFloatOrNull() ?: continue
                            vx.add(x); vy.add(y); vz.add(z)
                            minX = min(minX, x); maxX = max(maxX, x)
                            minY = min(minY, y); maxY = max(maxY, y)
                            minZ = min(minZ, z); maxZ = max(maxZ, z)
                        }
                    }
                    line.startsWith("vt ") -> {
                        val p = line.split(WHITESPACE)
                        if (p.size >= 3) {
                            val u = p[1].toFloatOrNull() ?: 0f
                            val v = p[2].toFloatOrNull() ?: 0f
                            // Flip V for Android Bitmap -> OpenGL texImage2D top-left origin
                            vtU.add(u)
                            vtV.add(1f - v)
                        }
                    }
                    line.startsWith("vn ") -> {
                        val p = line.split(WHITESPACE)
                        if (p.size >= 4) {
                            vnX.add(p[1].toFloatOrNull() ?: 0f)
                            vnY.add(p[2].toFloatOrNull() ?: 1f)
                            vnZ.add(p[3].toFloatOrNull() ?: 0f)
                        }
                    }
                    line.startsWith("f ") -> {
                        val p = line.split(WHITESPACE)
                        val vertCount = (p.size - 1).coerceAtMost(faceV.size)
                        if (vertCount < 3) continue
                        for (i in 0 until vertCount) {
                            val parts = p[i + 1].split('/')
                            faceV[i] = resolveIdx(parts[0].toIntOrNull() ?: 0, vx.size)
                            faceVt[i] = if (parts.size > 1 && parts[1].isNotEmpty()) resolveIdx(parts[1].toIntOrNull() ?: 0, vtU.size) else -1
                            faceVn[i] = if (parts.size > 2 && parts[2].isNotEmpty()) resolveIdx(parts[2].toIntOrNull() ?: 0, vnX.size) else -1
                        }
                        // Fan triangulation for triangles, quads, and convex n-gons
                        for (i in 1 until vertCount - 1) {
                            val i0 = faceV[0]; val i1 = faceV[i]; val i2 = faceV[i + 1]
                            if (i0 !in vx.indices || i1 !in vx.indices || i2 !in vx.indices) continue

                            val ax = vx[i1] - vx[i0]; val ay = vy[i1] - vy[i0]; val az = vz[i1] - vz[i0]
                            val bx = vx[i2] - vx[i0]; val by = vy[i2] - vy[i0]; val bz = vz[i2] - vz[i0]
                            var fnx = ay * bz - az * by
                            var fny = az * bx - ax * bz
                            var fnz = ax * by - ay * bx
                            val fLen = sqrt(fnx * fnx + fny * fny + fnz * fnz)
                            if (fLen > 1e-6f) {
                                fnx /= fLen; fny /= fLen; fnz /= fLen
                            } else {
                                fnx = 0f; fny = 1f; fnz = 0f
                            }

                            val corners = intArrayOf(0, i, i + 1)
                            for (c in corners) {
                                val vi = faceV[c]
                                val ti = faceVt[c]
                                val ni = faceVn[c]
                                outPos.add(vx[vi]); outPos.add(vy[vi]); outPos.add(vz[vi])
                                if (ni in vnX.indices) {
                                    outNorm.add(vnX[ni]); outNorm.add(vnY[ni]); outNorm.add(vnZ[ni])
                                } else {
                                    outNorm.add(fnx); outNorm.add(fny); outNorm.add(fnz)
                                }
                                if (ti in vtU.indices) {
                                    outUv.add(vtU[ti]); outUv.add(vtV[ti])
                                } else {
                                    outUv.add(0.5f); outUv.add(0.5f)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!minX.isFinite()) {
            minX = 0f; maxX = 1f; minY = 0f; maxY = 1f; minZ = 0f; maxZ = 1f
        }
        return ObjMesh(
            positions = outPos.toFloatArray(),
            normals = outNorm.toFloatArray(),
            uvs = outUv.toFloatArray(),
            minX = minX,
            maxX = maxX,
            minY = minY,
            maxY = maxY,
            minZ = minZ,
            maxZ = maxZ,
        )
    }

    private val WHITESPACE = Regex("\\s+")
}
