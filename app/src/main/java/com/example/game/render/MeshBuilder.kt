package com.example.game.render

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

const val FLOATS_PER_VERTEX = 11 // pos(3), norm(3), uv(2), color(3)
const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4

class GpuMesh(
    val buffer: FloatBuffer,
    val vertexCount: Int,
)

class MeshBuilder(initialFloats: Int = 8192) {
    private var data = FloatArray(initialFloats)
    var floatCount = 0
        private set

    val vertexCount: Int get() = floatCount / FLOATS_PER_VERTEX

    fun clear() {
        floatCount = 0
    }

    private fun ensureCapacity(extra: Int) {
        val needed = floatCount + extra
        if (needed <= data.size) return
        var cap = data.size * 2
        while (cap < needed) cap *= 2
        data = data.copyOf(cap)
    }

    fun vertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float,
        r: Float = 1f, g: Float = 1f, b: Float = 1f,
    ) {
        ensureCapacity(FLOATS_PER_VERTEX)
        val i = floatCount
        data[i] = x; data[i + 1] = y; data[i + 2] = z
        data[i + 3] = nx; data[i + 4] = ny; data[i + 5] = nz
        data[i + 6] = u; data[i + 7] = v
        data[i + 8] = r; data[i + 9] = g; data[i + 10] = b
        floatCount += FLOATS_PER_VERTEX
    }

    /**
     * Adds a quad whose winding is automatically checked against (nx, ny, nz)
     * so backface culling never hides outward faces.
     */
    fun quad(
        x0: Float, y0: Float, z0: Float, u0: Float, v0: Float, c0: Float,
        x1: Float, y1: Float, z1: Float, u1: Float, v1: Float, c1: Float,
        x2: Float, y2: Float, z2: Float, u2: Float, v2: Float, c2: Float,
        x3: Float, y3: Float, z3: Float, u3: Float, v3: Float, c3: Float,
        nx: Float, ny: Float, nz: Float,
        tr: Float = 1f, tg: Float = 1f, tb: Float = 1f,
    ) {
        val ax = x1 - x0; val ay = y1 - y0; val az = z1 - z0
        val bx = x2 - x0; val by = y2 - y0; val bz = z2 - z0
        val cx = ay * bz - az * by
        val cy = az * bx - ax * bz
        val cz = ax * by - ay * bx
        val flip = (cx * nx + cy * ny + cz * nz) < 0f
        if (!flip) {
            vertex(x0, y0, z0, nx, ny, nz, u0, v0, c0 * tr, c0 * tg, c0 * tb)
            vertex(x1, y1, z1, nx, ny, nz, u1, v1, c1 * tr, c1 * tg, c1 * tb)
            vertex(x2, y2, z2, nx, ny, nz, u2, v2, c2 * tr, c2 * tg, c2 * tb)
            vertex(x0, y0, z0, nx, ny, nz, u0, v0, c0 * tr, c0 * tg, c0 * tb)
            vertex(x2, y2, z2, nx, ny, nz, u2, v2, c2 * tr, c2 * tg, c2 * tb)
            vertex(x3, y3, z3, nx, ny, nz, u3, v3, c3 * tr, c3 * tg, c3 * tb)
        } else {
            vertex(x0, y0, z0, nx, ny, nz, u0, v0, c0 * tr, c0 * tg, c0 * tb)
            vertex(x3, y3, z3, nx, ny, nz, u3, v3, c3 * tr, c3 * tg, c3 * tb)
            vertex(x2, y2, z2, nx, ny, nz, u2, v2, c2 * tr, c2 * tg, c2 * tb)
            vertex(x0, y0, z0, nx, ny, nz, u0, v0, c0 * tr, c0 * tg, c0 * tb)
            vertex(x2, y2, z2, nx, ny, nz, u2, v2, c2 * tr, c2 * tg, c2 * tb)
            vertex(x1, y1, z1, nx, ny, nz, u1, v1, c1 * tr, c1 * tg, c1 * tb)
        }
    }

    /** Adds a box centered at (cx, cy, cz) with size (sx, sy, sz) and optional yaw rotation (radians). */
    fun box(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        yawRad: Float = 0f,
        r: Float = 1f, g: Float = 1f, b: Float = 1f,
        pitchRad: Float = 0f,
        aoBottom: Float = 0.68f,
        aoTop: Float = 1.0f,
        uvScale: Float = 1f,
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val cyw = cos(yawRad)
        val syw = sin(yawRad)
        val cpt = cos(pitchRad)
        val spt = sin(pitchRad)

        fun tx(lx: Float, ly: Float, lz: Float): Float {
            val py = ly * cpt - lz * spt
            val pz = ly * spt + lz * cpt
            return cx + lx * cyw + pz * syw
        }
        fun ty(lx: Float, ly: Float, lz: Float): Float = cy + ly * cpt - lz * spt
        fun tz(lx: Float, ly: Float, lz: Float): Float {
            val pz = ly * spt + lz * cpt
            return cz - lx * syw + pz * cyw
        }
        fun nx(lx: Float, ly: Float, lz: Float): Float {
            val pz = ly * spt + lz * cpt
            return lx * cyw + pz * syw
        }
        fun ny(lx: Float, ly: Float, lz: Float): Float = ly * cpt - lz * spt
        fun nz(lx: Float, ly: Float, lz: Float): Float {
            val pz = ly * spt + lz * cpt
            return -lx * syw + pz * cyw
        }

        val us = uvScale
        // +Z front
        quad(
            tx(-hx, -hy, hz), ty(-hx, -hy, hz), tz(-hx, -hy, hz), 0f, us, aoBottom,
            tx(hx, -hy, hz), ty(hx, -hy, hz), tz(hx, -hy, hz), us, us, aoBottom,
            tx(hx, hy, hz), ty(hx, hy, hz), tz(hx, hy, hz), us, 0f, aoTop,
            tx(-hx, hy, hz), ty(-hx, hy, hz), tz(-hx, hy, hz), 0f, 0f, aoTop,
            nx(0f, 0f, 1f), ny(0f, 0f, 1f), nz(0f, 0f, 1f), r, g, b,
        )
        // -Z back
        quad(
            tx(hx, -hy, -hz), ty(hx, -hy, -hz), tz(hx, -hy, -hz), 0f, us, aoBottom,
            tx(-hx, -hy, -hz), ty(-hx, -hy, -hz), tz(-hx, -hy, -hz), us, us, aoBottom,
            tx(-hx, hy, -hz), ty(-hx, hy, -hz), tz(-hx, hy, -hz), us, 0f, aoTop,
            tx(hx, hy, -hz), ty(hx, hy, -hz), tz(hx, hy, -hz), 0f, 0f, aoTop,
            nx(0f, 0f, -1f), ny(0f, 0f, -1f), nz(0f, 0f, -1f), r, g, b,
        )
        // +X right
        quad(
            tx(hx, -hy, hz), ty(hx, -hy, hz), tz(hx, -hy, hz), 0f, us, aoBottom,
            tx(hx, -hy, -hz), ty(hx, -hy, -hz), tz(hx, -hy, -hz), us, us, aoBottom,
            tx(hx, hy, -hz), ty(hx, hy, -hz), tz(hx, hy, -hz), us, 0f, aoTop,
            tx(hx, hy, hz), ty(hx, hy, hz), tz(hx, hy, hz), 0f, 0f, aoTop,
            nx(1f, 0f, 0f), ny(1f, 0f, 0f), nz(1f, 0f, 0f), r * 0.92f, g * 0.92f, b * 0.92f,
        )
        // -X left
        quad(
            tx(-hx, -hy, -hz), ty(-hx, -hy, -hz), tz(-hx, -hy, -hz), 0f, us, aoBottom,
            tx(-hx, -hy, hz), ty(-hx, -hy, hz), tz(-hx, -hy, hz), us, us, aoBottom,
            tx(-hx, hy, hz), ty(-hx, hy, hz), tz(-hx, hy, hz), us, 0f, aoTop,
            tx(-hx, hy, -hz), ty(-hx, hy, -hz), tz(-hx, hy, -hz), 0f, 0f, aoTop,
            nx(-1f, 0f, 0f), ny(-1f, 0f, 0f), nz(-1f, 0f, 0f), r * 0.92f, g * 0.92f, b * 0.92f,
        )
        // +Y top
        quad(
            tx(-hx, hy, hz), ty(-hx, hy, hz), tz(-hx, hy, hz), 0f, us, aoTop,
            tx(hx, hy, hz), ty(hx, hy, hz), tz(hx, hy, hz), us, us, aoTop,
            tx(hx, hy, -hz), ty(hx, hy, -hz), tz(hx, hy, -hz), us, 0f, aoTop,
            tx(-hx, hy, -hz), ty(-hx, hy, -hz), tz(-hx, hy, -hz), 0f, 0f, aoTop,
            nx(0f, 1f, 0f), ny(0f, 1f, 0f), nz(0f, 1f, 0f), r, g, b,
        )
        // -Y bottom
        quad(
            tx(-hx, -hy, -hz), ty(-hx, -hy, -hz), tz(-hx, -hy, -hz), 0f, us, aoBottom,
            tx(hx, -hy, -hz), ty(hx, -hy, -hz), tz(hx, -hy, -hz), us, us, aoBottom,
            tx(hx, -hy, hz), ty(hx, -hy, hz), tz(hx, -hy, hz), us, 0f, aoBottom,
            tx(-hx, -hy, hz), ty(-hx, -hy, hz), tz(-hx, -hy, hz), 0f, 0f, aoBottom,
            nx(0f, -1f, 0f), ny(0f, -1f, 0f), nz(0f, -1f, 0f), r * 0.7f, g * 0.7f, b * 0.7f,
        )
    }

    fun toGpuMesh(): GpuMesh {
        val fb = ByteBuffer.allocateDirect(floatCount * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        fb.put(data, 0, floatCount)
        fb.position(0)
        return GpuMesh(fb, vertexCount)
    }

    fun copyInto(existing: FloatBuffer?): FloatBuffer {
        val target = if (existing != null && existing.capacity() >= floatCount) {
            existing
        } else {
            val cap = maxOf(floatCount, (existing?.capacity() ?: 4096) * 2)
            ByteBuffer.allocateDirect(cap * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        }
        target.clear()
        target.put(data, 0, floatCount)
        target.position(0)
        return target
    }
}
