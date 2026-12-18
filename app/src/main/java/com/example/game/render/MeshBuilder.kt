package com.example.game.render

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

const val FLOATS_PER_VERTEX = 11 // pos(3), norm(3), uv(2), color(3)
const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
private const val TWO_PI_F = (PI * 2.0).toFloat()

class GpuMesh(
    val buffer: FloatBuffer,
    val vertexCount: Int,
    var vboId: Int = 0,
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

    /** Adds a smooth quad with explicit per-vertex normals (for curved/organic surfaces). */
    private fun smoothQuad(
        x0: Float, y0: Float, z0: Float, nx0: Float, ny0: Float, nz0: Float, u0: Float, v0: Float, c0: Float,
        x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float, u1: Float, v1: Float, c1: Float,
        x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float, u2: Float, v2: Float, c2: Float,
        x3: Float, y3: Float, z3: Float, nx3: Float, ny3: Float, nz3: Float, u3: Float, v3: Float, c3: Float,
        tr: Float, tg: Float, tb: Float,
    ) {
        vertex(x0, y0, z0, nx0, ny0, nz0, u0, v0, c0 * tr, c0 * tg, c0 * tb)
        vertex(x1, y1, z1, nx1, ny1, nz1, u1, v1, c1 * tr, c1 * tg, c1 * tb)
        vertex(x2, y2, z2, nx2, ny2, nz2, u2, v2, c2 * tr, c2 * tg, c2 * tb)
        vertex(x0, y0, z0, nx0, ny0, nz0, u0, v0, c0 * tr, c0 * tg, c0 * tb)
        vertex(x2, y2, z2, nx2, ny2, nz2, u2, v2, c2 * tr, c2 * tg, c2 * tb)
        vertex(x3, y3, z3, nx3, ny3, nz3, u3, v3, c3 * tr, c3 * tg, c3 * tb)
    }

    /** Adds a box centered at (cx, cy, cz) with size (sx, sy, sz) and optional yaw/pitch rotation (radians). */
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
            val pz = ly * spt + lz * cpt
            return cx + lx * cyw + pz * syw
        }
        fun ty(ly: Float, lz: Float): Float = cy + ly * cpt - lz * spt
        fun tz(lx: Float, ly: Float, lz: Float): Float {
            val pz = ly * spt + lz * cpt
            return cz - lx * syw + pz * cyw
        }
        fun nx(lx: Float, ly: Float, lz: Float): Float {
            val pz = ly * spt + lz * cpt
            return lx * cyw + pz * syw
        }
        fun ny(ly: Float, lz: Float): Float = ly * cpt - lz * spt
        fun nz(lx: Float, ly: Float, lz: Float): Float {
            val pz = ly * spt + lz * cpt
            return -lx * syw + pz * cyw
        }

        val us = uvScale
        quad(
            tx(-hx, -hy, hz), ty(-hy, hz), tz(-hx, -hy, hz), 0f, us, aoBottom,
            tx(hx, -hy, hz), ty(-hy, hz), tz(hx, -hy, hz), us, us, aoBottom,
            tx(hx, hy, hz), ty(hy, hz), tz(hx, hy, hz), us, 0f, aoTop,
            tx(-hx, hy, hz), ty(hy, hz), tz(-hx, hy, hz), 0f, 0f, aoTop,
            nx(0f, 0f, 1f), ny(0f, 1f), nz(0f, 0f, 1f), r, g, b,
        )
        quad(
            tx(hx, -hy, -hz), ty(-hy, -hz), tz(hx, -hy, -hz), 0f, us, aoBottom,
            tx(-hx, -hy, -hz), ty(-hy, -hz), tz(-hx, -hy, -hz), us, us, aoBottom,
            tx(-hx, hy, -hz), ty(hy, -hz), tz(-hx, hy, -hz), us, 0f, aoTop,
            tx(hx, hy, -hz), ty(hy, -hz), tz(hx, hy, -hz), 0f, 0f, aoTop,
            nx(0f, 0f, -1f), ny(0f, -1f), nz(0f, 0f, -1f), r, g, b,
        )
        quad(
            tx(hx, -hy, hz), ty(-hy, hz), tz(hx, -hy, hz), 0f, us, aoBottom,
            tx(hx, -hy, -hz), ty(-hy, -hz), tz(hx, -hy, -hz), us, us, aoBottom,
            tx(hx, hy, -hz), ty(hy, -hz), tz(hx, hy, -hz), us, 0f, aoTop,
            tx(hx, hy, hz), ty(hy, hz), tz(hx, hy, hz), 0f, 0f, aoTop,
            nx(1f, 0f, 0f), ny(0f, 0f), nz(1f, 0f, 0f), r * 0.92f, g * 0.92f, b * 0.92f,
        )
        quad(
            tx(-hx, -hy, -hz), ty(-hy, -hz), tz(-hx, -hy, -hz), 0f, us, aoBottom,
            tx(-hx, -hy, hz), ty(-hy, hz), tz(-hx, -hy, hz), us, us, aoBottom,
            tx(-hx, hy, hz), ty(hy, hz), tz(-hx, hy, hz), us, 0f, aoTop,
            tx(-hx, hy, -hz), ty(hy, -hz), tz(-hx, hy, -hz), 0f, 0f, aoTop,
            nx(-1f, 0f, 0f), ny(0f, 0f), nz(-1f, 0f, 0f), r * 0.92f, g * 0.92f, b * 0.92f,
        )
        quad(
            tx(-hx, hy, hz), ty(hy, hz), tz(-hx, hy, hz), 0f, us, aoTop,
            tx(hx, hy, hz), ty(hy, hz), tz(hx, hy, hz), us, us, aoTop,
            tx(hx, hy, -hz), ty(hy, -hz), tz(hx, hy, -hz), us, 0f, aoTop,
            tx(-hx, hy, -hz), ty(hy, -hz), tz(-hx, hy, -hz), 0f, 0f, aoTop,
            nx(0f, 1f, 0f), ny(1f, 0f), nz(0f, 1f, 0f), r, g, b,
        )
        quad(
            tx(-hx, -hy, -hz), ty(-hy, -hz), tz(-hx, -hy, -hz), 0f, us, aoBottom,
            tx(hx, -hy, -hz), ty(-hy, -hz), tz(hx, -hy, -hz), us, us, aoBottom,
            tx(hx, -hy, hz), ty(-hy, hz), tz(hx, -hy, hz), us, 0f, aoBottom,
            tx(-hx, -hy, hz), ty(-hy, hz), tz(-hx, -hy, hz), 0f, 0f, aoBottom,
            nx(0f, -1f, 0f), ny(-1f, 0f), nz(0f, -1f, 0f), r * 0.7f, g * 0.7f, b * 0.7f,
        )
    }

    /** Vertical smooth cylinder / frustum (Y-axis) centered at (cx, cy, cz). */
    fun frustumY(
        cx: Float, cy: Float, cz: Float,
        rBottom: Float, rTop: Float, height: Float,
        segments: Int = 10,
        r: Float = 1f, g: Float = 1f, b: Float = 1f,
        aoBottom: Float = 0.68f, aoTop: Float = 1.0f,
        capBottom: Boolean = true, capTop: Boolean = true,
        startAngle: Float = 0f, arcAngle: Float = TWO_PI_F,
    ) {
        val y0 = cy - height * 0.5f
        val y1 = cy + height * 0.5f
        val slopeY = (rBottom - rTop)
        val nLen = hypot(height, slopeY).coerceAtLeast(0.0001f)
        val ny = slopeY / nLen
        val nRad = height / nLen

        for (i in 0 until segments) {
            val t0 = i.toFloat() / segments
            val t1 = (i + 1).toFloat() / segments
            val a0 = startAngle + t0 * arcAngle
            val a1 = startAngle + t1 * arcAngle
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val nx0 = c0 * nRad; val nz0 = s0 * nRad
            val nx1 = c1 * nRad; val nz1 = s1 * nRad
            // Outward CCW around +Y: a1 -> a0 along bottom? Cross (x1-x0,0,z1-z0) x (0,h,0) = (-h*dz, 0, h*dx)
            smoothQuad(
                cx + c1 * rBottom, y0, cz + s1 * rBottom, nx1, ny, nz1, t1, 1f, aoBottom,
                cx + c0 * rBottom, y0, cz + s0 * rBottom, nx0, ny, nz0, t0, 1f, aoBottom,
                cx + c0 * rTop, y1, cz + s0 * rTop, nx0, ny, nz0, t0, 0f, aoTop,
                cx + c1 * rTop, y1, cz + s1 * rTop, nx1, ny, nz1, t1, 0f, aoTop,
                r, g, b,
            )
            if (capTop && rTop > 0.0005f) {
                vertex(cx, y1, cz, 0f, 1f, 0f, 0.5f, 0.5f, r * aoTop, g * aoTop, b * aoTop)
                vertex(cx + c1 * rTop, y1, cz + s1 * rTop, 0f, 1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f, r * aoTop, g * aoTop, b * aoTop)
                vertex(cx + c0 * rTop, y1, cz + s0 * rTop, 0f, 1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f, r * aoTop, g * aoTop, b * aoTop)
            }
            if (capBottom && rBottom > 0.0005f) {
                vertex(cx, y0, cz, 0f, -1f, 0f, 0.5f, 0.5f, r * aoBottom * 0.72f, g * aoBottom * 0.72f, b * aoBottom * 0.72f)
                vertex(cx + c0 * rBottom, y0, cz + s0 * rBottom, 0f, -1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f, r * aoBottom * 0.72f, g * aoBottom * 0.72f, b * aoBottom * 0.72f)
                vertex(cx + c1 * rBottom, y0, cz + s1 * rBottom, 0f, -1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f, r * aoBottom * 0.72f, g * aoBottom * 0.72f, b * aoBottom * 0.72f)
            }
        }
    }

    /** Horizontal smooth cylinder oriented along local X-axis (great for wheels, pipes, generator drums). */
    fun cylinderX(
        cx: Float, cy: Float, cz: Float,
        radius: Float, length: Float,
        segments: Int = 10,
        yawRad: Float = 0f,
        r: Float = 1f, g: Float = 1f, b: Float = 1f,
        cap: Boolean = true,
    ) {
        val hl = length * 0.5f
        val cyw = cos(yawRad); val syw = sin(yawRad)
        fun wx(lx: Float, lz: Float) = cx + lx * cyw + lz * syw
        fun wz(lx: Float, lz: Float) = cz - lx * syw + lz * cyw
        fun wnx(lx: Float, lz: Float) = lx * cyw + lz * syw
        fun wnz(lx: Float, lz: Float) = -lx * syw + lz * cyw

        for (i in 0 until segments) {
            val t0 = i.toFloat() / segments
            val t1 = (i + 1).toFloat() / segments
            val a0 = t0 * TWO_PI_F; val a1 = t1 * TWO_PI_F
            val ny0 = cos(a0); val nz0 = sin(a0)
            val ny1 = cos(a1); val nz1 = sin(a1)
            val ly0 = ny0 * radius; val lz0 = nz0 * radius
            val ly1 = ny1 * radius; val lz1 = nz1 * radius
            val shade0 = 0.74f + 0.26f * ny0
            val shade1 = 0.74f + 0.26f * ny1
            quad(
                wx(-hl, lz0), cy + ly0, wz(-hl, lz0), 0f, t0, shade0,
                wx(hl, lz0), cy + ly0, wz(hl, lz0), 1f, t0, shade0,
                wx(hl, lz1), cy + ly1, wz(hl, lz1), 1f, t1, shade1,
                wx(-hl, lz1), cy + ly1, wz(-hl, lz1), 0f, t1, shade1,
                wnx(0f, (nz0 + nz1) * 0.5f), (ny0 + ny1) * 0.5f, wnz(0f, (nz0 + nz1) * 0.5f),
                r, g, b,
            )
            if (cap) {
                val pnx = wnx(1f, 0f); val pnz = wnz(1f, 0f)
                val capR = r * 0.90f; val capG = g * 0.90f; val capB = b * 0.90f
                vertex(wx(hl, 0f), cy, wz(hl, 0f), pnx, 0f, pnz, 0.5f, 0.5f, capR, capG, capB)
                vertex(wx(hl, lz0), cy + ly0, wz(hl, lz0), pnx, 0f, pnz, 0.5f + ny0 * 0.5f, 0.5f + nz0 * 0.5f, capR * shade0, capG * shade0, capB * shade0)
                vertex(wx(hl, lz1), cy + ly1, wz(hl, lz1), pnx, 0f, pnz, 0.5f + ny1 * 0.5f, 0.5f + nz1 * 0.5f, capR * shade1, capG * shade1, capB * shade1)

                val nnx = -pnx; val nnz = -pnz
                vertex(wx(-hl, 0f), cy, wz(-hl, 0f), nnx, 0f, nnz, 0.5f, 0.5f, capR, capG, capB)
                vertex(wx(-hl, lz1), cy + ly1, wz(-hl, lz1), nnx, 0f, nnz, 0.5f + ny1 * 0.5f, 0.5f + nz1 * 0.5f, capR * shade1, capG * shade1, capB * shade1)
                vertex(wx(-hl, lz0), cy + ly0, wz(-hl, lz0), nnx, 0f, nnz, 0.5f + ny0 * 0.5f, 0.5f + nz0 * 0.5f, capR * shade0, capG * shade0, capB * shade0)
            }
        }
    }

    /** Horizontal tapered cylinder along local Z-axis (great for flashlight body/bezel & horizontal tubes). */
    fun frustumZ(
        cx: Float, cy: Float, cz: Float,
        rBack: Float, rFront: Float, length: Float,
        segments: Int = 10,
        yawRad: Float = 0f,
        r: Float = 1f, g: Float = 1f, b: Float = 1f,
        capBack: Boolean = true, capFront: Boolean = true,
    ) {
        val hl = length * 0.5f
        val cyw = cos(yawRad); val syw = sin(yawRad)
        fun wx(lx: Float, lz: Float) = cx + lx * cyw + lz * syw
        fun wz(lx: Float, lz: Float) = cz - lx * syw + lz * cyw
        fun wnx(lx: Float, lz: Float) = lx * cyw + lz * syw
        fun wnz(lx: Float, lz: Float) = -lx * syw + lz * cyw

        for (i in 0 until segments) {
            val t0 = i.toFloat() / segments
            val t1 = (i + 1).toFloat() / segments
            val a0 = t0 * TWO_PI_F; val a1 = t1 * TWO_PI_F
            val nx0 = cos(a0); val ny0 = sin(a0)
            val nx1 = cos(a1); val ny1 = sin(a1)
            val s0 = 0.72f + 0.28f * ny0
            val s1 = 0.72f + 0.28f * ny1
            quad(
                wx(nx0 * rBack, -hl), cy + ny0 * rBack, wz(nx0 * rBack, -hl), 0f, t0, s0,
                wx(nx0 * rFront, hl), cy + ny0 * rFront, wz(nx0 * rFront, hl), 1f, t0, s0,
                wx(nx1 * rFront, hl), cy + ny1 * rFront, wz(nx1 * rFront, hl), 1f, t1, s1,
                wx(nx1 * rBack, -hl), cy + ny1 * rBack, wz(nx1 * rBack, -hl), 0f, t1, s1,
                wnx((nx0 + nx1) * 0.5f, 0f), (ny0 + ny1) * 0.5f, wnz((nx0 + nx1) * 0.5f, 0f),
                r, g, b,
            )
            if (capFront && rFront > 0.0005f) {
                val fnx = wnx(0f, 1f); val fnz = wnz(0f, 1f)
                vertex(wx(0f, hl), cy, wz(0f, hl), fnx, 0f, fnz, 0.5f, 0.5f, r, g, b)
                vertex(wx(nx0 * rFront, hl), cy + ny0 * rFront, wz(nx0 * rFront, hl), fnx, 0f, fnz, 0.5f + nx0 * 0.5f, 0.5f + ny0 * 0.5f, r * s0, g * s0, b * s0)
                vertex(wx(nx1 * rFront, hl), cy + ny1 * rFront, wz(nx1 * rFront, hl), fnx, 0f, fnz, 0.5f + nx1 * 0.5f, 0.5f + ny1 * 0.5f, r * s1, g * s1, b * s1)
            }
            if (capBack && rBack > 0.0005f) {
                val bnx = wnx(0f, -1f); val bnz = wnz(0f, -1f)
                vertex(wx(0f, -hl), cy, wz(0f, -hl), bnx, 0f, bnz, 0.5f, 0.5f, r * 0.85f, g * 0.85f, b * 0.85f)
                vertex(wx(nx1 * rBack, -hl), cy + ny1 * rBack, wz(nx1 * rBack, -hl), bnx, 0f, bnz, 0.5f + nx1 * 0.5f, 0.5f + ny1 * 0.5f, r * 0.85f * s1, g * 0.85f * s1, b * 0.85f * s1)
                vertex(wx(nx0 * rBack, -hl), cy + ny0 * rBack, wz(nx0 * rBack, -hl), bnx, 0f, bnz, 0.5f + nx0 * 0.5f, 0.5f + ny0 * 0.5f, r * 0.85f * s0, g * 0.85f * s0, b * 0.85f * s0)
            }
        }
    }

    /** Flat horizontal quad (used for soft ground contact shadows & subtle glow pools). */
    fun groundQuad(
        cx: Float, y: Float, cz: Float,
        halfW: Float, halfD: Float,
        r: Float = 1f, g: Float = 1f, b: Float = 1f,
    ) {
        vertex(cx - halfW, y, cz + halfD, 0f, 1f, 0f, 0f, 1f, r, g, b)
        vertex(cx + halfW, y, cz + halfD, 0f, 1f, 0f, 1f, 1f, r, g, b)
        vertex(cx + halfW, y, cz - halfD, 0f, 1f, 0f, 1f, 0f, r, g, b)
        vertex(cx - halfW, y, cz + halfD, 0f, 1f, 0f, 0f, 1f, r, g, b)
        vertex(cx + halfW, y, cz - halfD, 0f, 1f, 0f, 1f, 0f, r, g, b)
        vertex(cx - halfW, y, cz - halfD, 0f, 1f, 0f, 0f, 0f, r, g, b)
    }

    /**
     * Subdivided Y-axis cylindrical billboard mesh with organic cloth-billow,
     * eerie torso sway, and unnatural head-twitch deformation for the realistic ghost.
     */
    fun deformedBillboard(
        x: Float, baseY: Float, z: Float,
        camX: Float, camZ: Float,
        width: Float, height: Float,
        cols: Int, rows: Int,
        time: Float,
        agitation: Float,
        headTwitch: Float,
        leanFwd: Float,
        flipU: Boolean,
        tr: Float, tg: Float, tb: Float,
    ) {
        var toCamX = camX - x
        var toCamZ = camZ - z
        val len = sqrt(toCamX * toCamX + toCamZ * toCamZ).coerceAtLeast(0.001f)
        toCamX /= len
        toCamZ /= len
        // Camera-facing right vector (cross up=(0,1,0) with toCam)
        val rightX = toCamZ
        val rightZ = -toCamX

        val halfW = width * 0.5f
        val billowAmp = 0.055f + agitation * 0.075f
        val swayAmp = 0.045f + agitation * 0.04f
        val breathe = 1.0f + sin(time * (2.1f + agitation * 2.5f)) * 0.018f
        val h = height * breathe

        // Curve depth slightly backward at edges so billboard feels subtly 3D under flashlight
        fun px(u: Float, v: Float): Float {
            val centered = (u - 0.5f) * 2f // -1..1
            val hem = v * v // 0 at head, 1 at feet
            val headMask = ((0.30f - v) / 0.30f).coerceIn(0f, 1f)
            val sway = sin(time * (1.85f + agitation * 2.8f) + v * 3.1f) * swayAmp * (0.35f + 0.65f * v)
            val billowX = sin(time * (3.7f + agitation * 5.2f) + v * 6.4f + u * 2.8f) * billowAmp * hem
            val jitter = if (agitation > 0.55f) sin(time * 41f + v * 17f) * 0.022f * agitation else 0f
            val localX = centered * halfW + sway + billowX + headTwitch * headMask * 0.14f + jitter
            val depth = -(centered * centered) * 0.16f + (1f - v) * leanFwd +
                cos(time * (2.9f + agitation * 4.4f) + u * 5.2f + v * 4.0f) * billowAmp * 0.85f * hem
            return x + rightX * localX + toCamX * depth
        }

        fun py(v: Float): Float = baseY + (1f - v) * h

        fun pz(u: Float, v: Float): Float {
            val centered = (u - 0.5f) * 2f
            val hem = v * v
            val headMask = ((0.30f - v) / 0.30f).coerceIn(0f, 1f)
            val sway = sin(time * (1.85f + agitation * 2.8f) + v * 3.1f) * swayAmp * (0.35f + 0.65f * v)
            val billowX = sin(time * (3.7f + agitation * 5.2f) + v * 6.4f + u * 2.8f) * billowAmp * hem
            val jitter = if (agitation > 0.55f) sin(time * 41f + v * 17f) * 0.022f * agitation else 0f
            val localX = centered * halfW + sway + billowX + headTwitch * headMask * 0.14f + jitter
            val depth = -(centered * centered) * 0.16f + (1f - v) * leanFwd +
                cos(time * (2.9f + agitation * 4.4f) + u * 5.2f + v * 4.0f) * billowAmp * 0.85f * hem
            return z + rightZ * localX + toCamZ * depth
        }

        // Subtle curved cylindrical normal so flashlight wraps organically across her face/shoulders
        fun nrmX(u: Float): Float {
            val c = (u - 0.5f) * 0.85f
            return toCamX * 0.90f + rightX * c
        }
        fun nrmZ(u: Float): Float {
            val c = (u - 0.5f) * 0.85f
            return toCamZ * 0.90f + rightZ * c
        }

        for (ry in 0 until rows) {
            val v0 = ry.toFloat() / rows
            val v1 = (ry + 1).toFloat() / rows
            // Subtle vertical shading (slightly darker hem grounded in floor shadow)
            val sh0 = 0.94f + 0.08f * (1f - v0)
            val sh1 = 0.94f + 0.08f * (1f - v1)
            for (cxIdx in 0 until cols) {
                val u0 = cxIdx.toFloat() / cols
                val u1 = (cxIdx + 1).toFloat() / cols
                val tu0 = if (flipU) 1f - u0 else u0
                val tu1 = if (flipU) 1f - u1 else u1

                val x00 = px(u0, v1); val y00 = py(v1); val z00 = pz(u0, v1)
                val x10 = px(u1, v1); val y10 = py(v1); val z10 = pz(u1, v1)
                val x11 = px(u1, v0); val y11 = py(v0); val z11 = pz(u1, v0)
                val x01 = px(u0, v0); val y01 = py(v0); val z01 = pz(u0, v0)
                val nx0 = nrmX(u0); val nz0 = nrmZ(u0)
                val nx1 = nrmX(u1); val nz1 = nrmZ(u1)

                smoothQuad(
                    x00, y00, z00, nx0, 0.05f, nz0, tu0, v1, sh1,
                    x10, y10, z10, nx1, 0.05f, nz1, tu1, v1, sh1,
                    x11, y11, z11, nx1, 0.12f, nz1, tu1, v0, sh0,
                    x01, y01, z01, nx0, 0.12f, nz0, tu0, v0, sh0,
                    tr, tg, tb,
                )
            }
        }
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
