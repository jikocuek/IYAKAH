package com.example.game.render

import android.content.res.AssetManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

enum class TexId {
    WALL_TILE,
    WALL_CONCRETE,
    WALL_LAB,
    FLOOR_TILE,
    FLOOR_CONCRETE,
    CEILING,
    DOOR,
    DOOR_LOCKED,
    DOOR_EXIT,
    METAL_RUST,
    FABRIC,
    WOOD,
    KAYKIT_FURNITURE,
    KAYKIT_DUNGEON,
    GHOST_IDLE,
    GHOST_LUNGE,
    SHADOW_DISC,
    BLOOD,
    SYMBOL,
    GLASS,
    WHITE,
}

data class PreparedTexture(
    val id: TexId,
    val bitmap: Bitmap,
    val repeat: Boolean,
)

class ProceduralTextures {

    private val handles = HashMap<TexId, Int>()

    fun generateAll(resources: Resources, assets: AssetManager? = null) {
        release()
        val prepared = prepareAllBitmaps(resources, assets)
        for (item in prepared) {
            uploadSingle(item)
        }
    }

    /** Pure CPU bitmap decode, grading, BFS alpha keying, and procedural drawing (safe off GLThread). */
    fun prepareAllBitmaps(resources: Resources, assets: AssetManager? = null): List<PreparedTexture> {
        val wallBmp = loadScaledDrawable(resources, R.drawable.img_tex_wall_1797608438751, 512, 512) ?: makeWallTile()
        val floorBmp = loadScaledDrawable(resources, R.drawable.img_tex_floor_1797608438709, 512, 512) ?: makeFloorTile()
        val ghostIdleBmp = loadScaledDrawable(resources, R.drawable.img_ghost_apparition_1797608436216, 512, 512)
            ?.also { keyOutBlackBackground(it) } ?: makeFallbackGhost()
        val ghostLungeBmp = loadScaledDrawable(resources, R.drawable.img_ghost_lunge_1797608437290, 512, 512)
            ?.also { keyOutBlackBackground(it) } ?: makeFallbackGhost()

        val kayFurnBmp = loadGradedAssetTexture(assets, "models/furniturebits_texture.png", seed = 515, coolShift = 0.06f) ?: makeWood()
        val kayDungBmp = loadGradedAssetTexture(assets, "models/dungeon_texture.png", seed = 616, coolShift = 0.10f) ?: makeConcrete(base = 0x52, crack = false)

        return listOf(
            PreparedTexture(TexId.WALL_TILE, wallBmp, repeat = true),
            PreparedTexture(TexId.WALL_CONCRETE, makeConcrete(base = 0x4E, crack = true), repeat = true),
            PreparedTexture(TexId.WALL_LAB, makeWallLab(), repeat = true),
            PreparedTexture(TexId.FLOOR_TILE, floorBmp, repeat = true),
            PreparedTexture(TexId.FLOOR_CONCRETE, makeConcrete(base = 0x38, crack = true), repeat = true),
            PreparedTexture(TexId.CEILING, makeCeiling(), repeat = true),
            PreparedTexture(TexId.DOOR, makeDoor(locked = false), repeat = false),
            PreparedTexture(TexId.DOOR_LOCKED, makeDoor(locked = true), repeat = false),
            PreparedTexture(TexId.DOOR_EXIT, makeExitDoor(), repeat = false),
            PreparedTexture(TexId.METAL_RUST, makeRustMetal(), repeat = true),
            PreparedTexture(TexId.FABRIC, makeFabric(), repeat = true),
            PreparedTexture(TexId.WOOD, makeWood(), repeat = true),
            PreparedTexture(TexId.KAYKIT_FURNITURE, kayFurnBmp, repeat = false),
            PreparedTexture(TexId.KAYKIT_DUNGEON, kayDungBmp, repeat = false),
            PreparedTexture(TexId.GHOST_IDLE, ghostIdleBmp, repeat = false),
            PreparedTexture(TexId.GHOST_LUNGE, ghostLungeBmp, repeat = false),
            PreparedTexture(TexId.SHADOW_DISC, makeShadowDisc(), repeat = false),
            PreparedTexture(TexId.BLOOD, makeBloodDecal(), repeat = false),
            PreparedTexture(TexId.SYMBOL, makeSymbolDecal(), repeat = false),
            PreparedTexture(TexId.GLASS, makeDirtyGlass(), repeat = false),
            PreparedTexture(TexId.WHITE, makeSolidWhite(), repeat = false),
        )
    }

    /** Uploads one prepared bitmap to OpenGL ES on the GLThread and recycles the bitmap. */
    fun uploadSingle(item: PreparedTexture) {
        upload(item.id, item.bitmap, item.repeat)
    }

    /** Loads a CC0 asset atlas PNG and applies moody desaturated horror grading + subtle grime noise. */
    private fun loadGradedAssetTexture(assets: AssetManager?, path: String, seed: Int, coolShift: Float): Bitmap? {
        if (assets == null) return null
        return try {
            val raw = assets.open(path).use { stream ->
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                    inScaled = false
                }
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return null
            val bmp = if (raw.isMutable) raw else raw.copy(Bitmap.Config.ARGB_8888, true).also { raw.recycle() }
            val w = bmp.width; val h = bmp.height
            val px = IntArray(w * h)
            bmp.getPixels(px, 0, w, 0, 0, w, h)
            val rng = Random(seed)
            for (i in px.indices) {
                val c = px[i]
                val a = (c ushr 24) and 0xFF
                val r = ((c ushr 16) and 0xFF) / 255f
                val g = ((c ushr 8) and 0xFF) / 255f
                val b = (c and 0xFF) / 255f
                val luma = 0.299f * r + 0.587f * g + 0.114f * b
                // Desaturate + darken + slight surgical teal/ash horror shift
                val desat = 0.44f
                val grime = rng.nextFloat() * 0.08f - 0.04f
                val nr = ((luma * (1f - desat) + r * desat) * 0.72f + grime).coerceIn(0f, 1f)
                val ng = ((luma * (1f - desat) + g * desat) * (0.74f + coolShift * 0.35f) + grime).coerceIn(0f, 1f)
                val nb = ((luma * (1f - desat) + b * desat) * (0.76f + coolShift * 0.5f) + grime).coerceIn(0f, 1f)
                px[i] = (a shl 24) or
                    ((nr * 255f).toInt() shl 16) or
                    ((ng * 255f).toInt() shl 8) or
                    (nb * 255f).toInt()
            }
            bmp.setPixels(px, 0, w, 0, 0, w, h)
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    operator fun get(id: TexId): Int = handles[id] ?: 0

    fun release() {
        if (handles.isNotEmpty()) {
            val arr = handles.values.toIntArray()
            GLES20.glDeleteTextures(arr.size, arr, 0)
            handles.clear()
        }
    }

    private fun loadScaledDrawable(resources: Resources, resId: Int, width: Int, height: Int): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inScaled = false
            }
            val raw = BitmapFactory.decodeResource(resources, resId, opts) ?: return null
            if (raw.width == width && raw.height == height && raw.isMutable) {
                raw
            } else {
                val scaled = Bitmap.createScaledBitmap(raw, width, height, true)
                if (scaled !== raw) raw.recycle()
                if (scaled.isMutable) scaled else scaled.copy(Bitmap.Config.ARGB_8888, true).also { scaled.recycle() }
            }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Border-connected BFS flood-fill that removes pure/near-black exterior backdrop pixels
     * while keeping interior dark hair, hollow eyes, and shadowed folds completely opaque.
     * Applies a soft multi-pixel feathered brightness ramp along the silhouette edge so wispy
     * hair and tattered gown edges dissolve cleanly into the hospital fog without halos.
     */
    private fun keyOutBlackBackground(bmp: Bitmap) {
        val w = bmp.width
        val h = bmp.height
        val total = w * h
        val px = IntArray(total)
        bmp.getPixels(px, 0, w, 0, 0, w, h)

        val state = ByteArray(total) // 0=unknown/fg, 1=queued/bg, 2=feather1, 3=feather2
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun isBgSeed(c: Int): Boolean {
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val mx = max(r, max(g, b))
            val luma = (r * 77 + g * 150 + b * 29) ushr 8
            return mx <= 30 && luma <= 24
        }

        fun isBgExpand(c: Int): Boolean {
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val mx = max(r, max(g, b))
            val luma = (r * 77 + g * 150 + b * 29) ushr 8
            return mx <= 36 && luma <= 28
        }

        fun enqueue(idx: Int) {
            if (state[idx].toInt() == 0 && isBgSeed(px[idx])) {
                state[idx] = 1
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) {
            enqueue(x)
            enqueue((h - 1) * w + x)
        }
        for (y in 0 until h) {
            enqueue(y * w)
            enqueue(y * w + (w - 1))
        }

        while (head < tail) {
            val idx = queue[head++]
            val x = idx % w
            val y = idx / w
            if (x > 0) {
                val n = idx - 1
                if (state[n].toInt() == 0 && isBgExpand(px[n])) { state[n] = 1; queue[tail++] = n }
            }
            if (x + 1 < w) {
                val n = idx + 1
                if (state[n].toInt() == 0 && isBgExpand(px[n])) { state[n] = 1; queue[tail++] = n }
            }
            if (y > 0) {
                val n = idx - w
                if (state[n].toInt() == 0 && isBgExpand(px[n])) { state[n] = 1; queue[tail++] = n }
            }
            if (y + 1 < h) {
                val n = idx + w
                if (state[n].toInt() == 0 && isBgExpand(px[n])) { state[n] = 1; queue[tail++] = n }
            }
        }

        // 2-ring soft feathering around exterior boundary for smooth wispy hair/gown blending
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val i = row + x
                if (state[i].toInt() == 0 &&
                    (state[i - 1].toInt() == 1 || state[i + 1].toInt() == 1 ||
                        state[i - w].toInt() == 1 || state[i + w].toInt() == 1)
                ) {
                    state[i] = 2
                }
            }
        }
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val i = row + x
                if (state[i].toInt() == 0 &&
                    (state[i - 1].toInt() == 2 || state[i + 1].toInt() == 2 ||
                        state[i - w].toInt() == 2 || state[i + w].toInt() == 2)
                ) {
                    state[i] = 3
                }
            }
        }

        val fadeBottomStart = (h * 0.90f).toInt()
        val fadeSideW = (w * 0.04f).toInt().coerceAtLeast(1)

        for (y in 0 until h) {
            val row = y * w
            val botFade = if (y <= fadeBottomStart) 1f else {
                ((h - 1 - y).toFloat() / (h - fadeBottomStart).coerceAtLeast(1)).coerceIn(0f, 1f)
            }
            for (x in 0 until w) {
                val i = row + x
                val c = px[i]
                val st = state[i].toInt()
                if (st == 1) {
                    px[i] = 0
                    continue
                }
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val luma = (r * 77 + g * 150 + b * 29) ushr 8
                val edgeAlpha = when (st) {
                    2 -> ((luma - 18f) / 48f).coerceIn(0.08f, 0.78f)
                    3 -> ((luma - 10f) / 38f).coerceIn(0.45f, 1.0f)
                    else -> 1f
                }
                val sideFade = when {
                    x < fadeSideW -> x.toFloat() / fadeSideW
                    x >= w - fadeSideW -> (w - 1 - x).toFloat() / fadeSideW
                    else -> 1f
                }
                val a = (255f * edgeAlpha * botFade * sideFade).toInt().coerceIn(0, 255)
                px[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h)
    }

    private fun upload(id: TexId, bmp: Bitmap, repeat: Boolean) {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val tex = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        handles[id] = tex
    }

    private fun makeSolidWhite(): Bitmap =
        Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }

    private fun makeShadowDisc(): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        bmp.eraseColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            s * 0.5f, s * 0.5f, s * 0.48f,
            intArrayOf(Color.argb(210, 4, 6, 8), Color.argb(120, 6, 10, 12), Color.argb(0, 0, 0, 0)),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawCircle(s * 0.5f, s * 0.5f, s * 0.48f, p)
        return bmp
    }

    private fun makeFallbackGhost(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        bmp.eraseColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.argb(235, 195, 200, 196)
        c.drawOval(96f, 20f, 160f, 92f, p)
        c.drawOval(72f, 84f, 184f, 244f, p)
        p.color = Color.rgb(255, 210, 140)
        c.drawCircle(114f, 52f, 4f, p)
        c.drawCircle(142f, 52f, 4f, p)
        return bmp
    }

    private fun addGrimeNoise(bmp: Bitmap, rng: Random, amount: Int) {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val c = px[i]
            val d = rng.nextInt(-amount, amount + 1)
            val r = (Color.red(c) + d).coerceIn(0, 255)
            val g = (Color.green(c) + d).coerceIn(0, 255)
            val b = (Color.blue(c) + d).coerceIn(0, 255)
            px[i] = Color.argb(Color.alpha(c), r, g, b)
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h)
    }

    private fun makeWallTile(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(101)
        p.shader = LinearGradient(0f, 0f, 0f, 140f, Color.rgb(98, 108, 100), Color.rgb(126, 134, 124), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s.toFloat(), 140f, p)
        p.shader = null
        repeat(28) {
            p.color = Color.argb(rng.nextInt(18, 56), 46, 54, 48)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * 145f, rng.nextFloat() * 28f + 10f, p)
        }
        p.color = Color.rgb(66, 90, 84)
        c.drawRect(0f, 138f, s.toFloat(), s.toFloat(), p)
        p.color = Color.rgb(42, 52, 50)
        c.drawRect(0f, 132f, s.toFloat(), 141f, p)
        p.color = Color.argb(165, 22, 30, 28)
        p.strokeWidth = 2f
        for (x in 0..s step 32) c.drawLine(x.toFloat(), 141f, x.toFloat(), s.toFloat(), p)
        for (y in 141..s step 24) c.drawLine(0f, y.toFloat(), s.toFloat(), y.toFloat(), p)
        repeat(22) {
            p.color = Color.argb(rng.nextInt(25, 70), 22, 26, 20)
            p.strokeWidth = rng.nextFloat() * 3f + 1f
            val x = rng.nextFloat() * s
            c.drawLine(x, rng.nextFloat() * 100f, x + rng.nextFloat() * 4f - 2f, s.toFloat(), p)
        }
        p.color = Color.rgb(26, 30, 30)
        c.drawRect(0f, 232f, s.toFloat(), s.toFloat(), p)
        addGrimeNoise(bmp, rng, 11)
        return bmp
    }

    private fun makeWallLab(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(202)
        p.shader = LinearGradient(0f, 0f, 0f, s.toFloat(), Color.rgb(106, 128, 128), Color.rgb(134, 152, 148), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), p)
        p.shader = null
        // Tile subtle shade variation + bevel highlights
        for (row in 0 until 8) {
            for (col in 0 until 6) {
                val x0 = col * (s / 6f); val y0 = row * 32f
                val d = rng.nextInt(-10, 11)
                p.color = Color.argb(48, (118 + d).coerceIn(0, 255), (140 + d).coerceIn(0, 255), (138 + d).coerceIn(0, 255))
                c.drawRect(x0 + 1f, y0 + 1f, x0 + s / 6f - 1f, y0 + 31f, p)
                p.color = Color.argb(40, 220, 240, 238)
                c.drawLine(x0 + 1f, y0 + 1.5f, x0 + s / 6f - 2f, y0 + 1.5f, p)
            }
        }
        p.color = Color.argb(145, 34, 48, 50)
        p.strokeWidth = 2f
        for (col in 0..6) {
            val x = col * (s / 6f)
            c.drawLine(x, 0f, x, s.toFloat(), p)
        }
        for (y in 0..s step 32) c.drawLine(0f, y.toFloat(), s.toFloat(), y.toFloat(), p)
        // Bio-hazard teal-amber institutional band
        p.color = Color.rgb(42, 74, 76)
        c.drawRect(0f, 124f, s.toFloat(), 144f, p)
        p.color = Color.argb(190, 196, 138, 42)
        c.drawRect(0f, 144f, s.toFloat(), 151f, p)
        p.color = Color.argb(120, 16, 22, 24)
        c.drawRect(0f, 151f, s.toFloat(), 155f, p)
        // Baseboard & grime drips
        p.color = Color.rgb(28, 36, 38)
        c.drawRect(0f, 232f, s.toFloat(), s.toFloat(), p)
        repeat(20) {
            p.color = Color.argb(rng.nextInt(18, 48), 32, 42, 38)
            val x = rng.nextFloat() * s
            p.strokeWidth = rng.nextFloat() * 2.5f + 0.8f
            c.drawLine(x, 126f, x + rng.nextFloat() * 3f - 1.5f, s.toFloat(), p)
        }
        addGrimeNoise(bmp, rng, 10)
        return bmp
    }

    private fun makeConcrete(base: Int, crack: Boolean): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(base * 13)
        c.drawColor(Color.rgb(base, base + 4, base + 3))
        repeat(60) {
            val shade = (base + rng.nextInt(-26, 24)).coerceIn(8, 220)
            p.color = Color.argb(rng.nextInt(22, 74), shade, shade + 2, shade)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 34f + 6f, p)
        }
        // Damp vertical leak streaks
        repeat(16) {
            p.color = Color.argb(rng.nextInt(24, 68), 14, 18, 16)
            p.strokeWidth = rng.nextFloat() * 5f + 1.5f
            val x = rng.nextFloat() * s
            c.drawLine(x, rng.nextFloat() * 90f, x + rng.nextFloat() * 6f - 3f, s.toFloat(), p)
        }
        // Formwork seams + tie holes
        p.color = Color.argb(115, 12, 14, 14)
        p.strokeWidth = 2.5f
        c.drawLine(0f, 128f, s.toFloat(), 128f, p)
        c.drawLine(128f, 0f, 128f, s.toFloat(), p)
        p.color = Color.argb(38, 185, 192, 188)
        p.strokeWidth = 1f
        c.drawLine(0f, 130f, s.toFloat(), 130f, p)
        for (tx in listOf(32f, 96f, 160f, 224f)) {
            for (ty in listOf(32f, 160f)) {
                p.color = Color.argb(150, 14, 16, 16)
                c.drawCircle(tx, ty, 3f, p)
            }
        }
        if (crack) {
            p.style = Paint.Style.STROKE
            repeat(6) {
                val path = Path()
                var x = rng.nextFloat() * s
                var y = rng.nextFloat() * s
                path.moveTo(x, y)
                repeat(7) {
                    x += rng.nextFloat() * 34f - 17f
                    y += rng.nextFloat() * 34f - 17f
                    path.lineTo(x, y)
                }
                p.color = Color.argb(165, 10, 12, 12)
                p.strokeWidth = rng.nextFloat() * 1.9f + 0.7f
                c.drawPath(path, p)
            }
        }
        addGrimeNoise(bmp, rng, 14)
        return bmp
    }

    private fun makeFloorTile(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(303)
        val tile = 64
        for (row in 0 until 4) {
            for (col in 0 until 4) {
                val alt = (row + col) % 2 == 0
                val v = (if (alt) 92 else 58) + rng.nextInt(-8, 9)
                p.color = Color.rgb(v - 4, v + 3, v + 1)
                c.drawRect((col * tile).toFloat(), (row * tile).toFloat(), ((col + 1) * tile).toFloat(), ((row + 1) * tile).toFloat(), p)
            }
        }
        p.color = Color.argb(180, 18, 22, 22)
        p.strokeWidth = 2.5f
        for (i in 0..4) {
            val pos = (i * tile).toFloat()
            c.drawLine(pos, 0f, pos, s.toFloat(), p)
            c.drawLine(0f, pos, s.toFloat(), pos, p)
        }
        addGrimeNoise(bmp, rng, 8)
        return bmp
    }

    private fun makeCeiling(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(404)
        c.drawColor(Color.rgb(66, 72, 70))
        // Acoustic panel speckles + one dark water-sagging stained panel
        repeat(24) {
            p.color = Color.argb(rng.nextInt(18, 58), 32, 36, 28)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 30f + 10f, p)
        }
        p.color = Color.argb(95, 22, 24, 20)
        c.drawRect(66f, 130f, 126f, 190f, p)
        p.color = Color.rgb(30, 34, 34)
        p.strokeWidth = 4f
        for (i in 0..s step 64) {
            c.drawLine(i.toFloat(), 0f, i.toFloat(), s.toFloat(), p)
            c.drawLine(0f, i.toFloat(), s.toFloat(), i.toFloat(), p)
        }
        p.color = Color.argb(42, 160, 168, 166)
        p.strokeWidth = 1f
        for (i in 0..s step 64) {
            c.drawLine(i + 2.5f, 0f, i + 2.5f, s.toFloat(), p)
        }
        addGrimeNoise(bmp, rng, 11)
        return bmp
    }

    private fun makeDoor(locked: Boolean): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(if (locked) 505 else 506)
        val topCol = if (locked) Color.rgb(86, 56, 54) else Color.rgb(94, 86, 74)
        val botCol = if (locked) Color.rgb(54, 34, 32) else Color.rgb(60, 54, 46)
        p.shader = LinearGradient(0f, 0f, 0f, s.toFloat(), topCol, botCol, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), p)
        p.shader = null
        // Recessed inset panel border
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.color = Color.argb(120, 18, 20, 22)
        c.drawRect(26f, 24f, s - 26f, 178f, p)
        p.color = Color.argb(55, 220, 215, 200)
        c.drawRect(29f, 27f, s - 29f, 175f, p)
        // Heavy steel perimeter frame
        p.strokeWidth = 14f
        p.color = Color.rgb(28, 30, 32)
        c.drawRect(7f, 7f, s - 7f, s - 7f, p)
        // Brushed stainless kickplate with rivets
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, 186f, 0f, s - 14f, Color.rgb(72, 78, 80), Color.rgb(42, 46, 48), Shader.TileMode.CLAMP)
        c.drawRect(14f, 186f, s - 14f, s - 14f, p)
        p.shader = null
        p.color = Color.rgb(28, 32, 34)
        for (rx in listOf(24f, 80f, 176f, 232f)) {
            c.drawCircle(rx, 196f, 2.5f, p)
            c.drawCircle(rx, s - 24f, 2.5f, p)
        }
        // Wire-mesh reinforced observation window with subtle teal reflection
        p.shader = LinearGradient(102f, 36f, 154f, 118f, Color.rgb(42, 68, 72), Color.rgb(16, 26, 28), Shader.TileMode.CLAMP)
        c.drawRect(102f, 36f, 154f, 118f, p)
        p.shader = null
        p.color = Color.argb(85, 165, 195, 198)
        p.strokeWidth = 1f
        for (gx in 106..150 step 10) c.drawLine(gx.toFloat(), 36f, gx.toFloat(), 118f, p)
        for (gy in 40..114 step 10) c.drawLine(102f, gy.toFloat(), 154f, gy.toFloat(), p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 5f
        p.color = Color.rgb(36, 40, 42)
        c.drawRect(102f, 36f, 154f, 118f, p)
        // Diagonal hazard stripe on locked doors
        if (locked) {
            p.style = Paint.Style.FILL
            p.color = Color.rgb(156, 36, 28)
            c.drawRect(16f, 138f, s - 16f, 158f, p)
            p.color = Color.argb(145, 32, 14, 14)
            for (sx in 0..s step 22) {
                val path = Path().apply {
                    moveTo(sx.toFloat(), 138f)
                    lineTo(sx + 10f, 138f)
                    lineTo(sx - 2f, 158f)
                    lineTo(sx - 12f, 158f)
                    close()
                }
                c.drawPath(path, p)
            }
        }
        // Push plate + metallic lever handle
        p.style = Paint.Style.FILL
        p.color = Color.rgb(112, 114, 108)
        c.drawRect(194f, 114f, 224f, 162f, p)
        p.color = Color.rgb(198, 194, 180)
        c.drawRoundRect(178f, 132f, 220f, 144f, 4f, 4f, p)
        // Grime smudges around push zone
        repeat(10) {
            p.color = Color.argb(rng.nextInt(16, 42), 20, 18, 16)
            c.drawCircle(190f + rng.nextFloat() * 44f, 110f + rng.nextFloat() * 68f, rng.nextFloat() * 14f + 4f, p)
        }
        addGrimeNoise(bmp, rng, 10)
        return bmp
    }

    private fun makeExitDoor(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(606)
        p.shader = LinearGradient(0f, 0f, 0f, s.toFloat(), Color.rgb(60, 72, 68), Color.rgb(36, 44, 42), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), p)
        p.shader = null
        p.color = Color.rgb(26, 32, 30)
        c.drawRect(0f, 0f, s.toFloat(), 26f, p)
        c.drawRect(0f, s - 26f, s.toFloat(), s.toFloat(), p)
        // Center double-door seam
        p.strokeWidth = 3f
        c.drawLine(s / 2f, 26f, s / 2f, s - 26f, p)
        // Luminous stencil band
        p.color = Color.rgb(32, 138, 82)
        c.drawRoundRect(24f, 62f, s - 24f, 110f, 6f, 6f, p)
        p.color = Color.rgb(225, 248, 234)
        p.textSize = 36f
        p.textAlign = Paint.Align.CENTER
        p.isFakeBoldText = true
        c.drawText("KELUAR", s / 2f, 99f, p)
        // Brushed panic push bar
        p.shader = LinearGradient(0f, 140f, 0f, 160f, Color.rgb(218, 224, 220), Color.rgb(122, 128, 124), Shader.TileMode.CLAMP)
        c.drawRoundRect(34f, 140f, s - 34f, 160f, 5f, 5f, p)
        p.shader = null
        addGrimeNoise(bmp, rng, 9)
        return bmp
    }

    private fun makeRustMetal(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(707)
        c.drawColor(Color.rgb(96, 102, 104))
        // Fine brushed steel horizontal streaks
        for (y in 0 until s step 2) {
            val d = rng.nextInt(-10, 11)
            p.color = Color.argb(65, (96 + d).coerceIn(0, 255), (102 + d).coerceIn(0, 255), (104 + d).coerceIn(0, 255))
            c.drawLine(0f, y.toFloat(), s.toFloat(), y.toFloat(), p)
        }
        repeat(42) {
            p.color = Color.argb(rng.nextInt(24, 92), 104 + rng.nextInt(32), 48 + rng.nextInt(22), 26)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 22f + 4f, p)
        }
        // Subtle panel seam & rivets
        p.color = Color.argb(90, 26, 28, 30)
        p.strokeWidth = 2f
        c.drawLine(0f, 128f, s.toFloat(), 128f, p)
        for (rx in 16 until s step 48) {
            c.drawCircle(rx.toFloat(), 120f, 2.5f, p)
            c.drawCircle(rx.toFloat(), 136f, 2.5f, p)
        }
        addGrimeNoise(bmp, rng, 11)
        return bmp
    }

    private fun makeFabric(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(808)
        c.drawColor(Color.rgb(176, 170, 152))
        // Subtle woven hospital linen crosshatch
        p.strokeWidth = 1f
        for (i in 0 until s step 4) {
            p.color = Color.argb(26, 110, 104, 92)
            c.drawLine(i.toFloat(), 0f, i.toFloat(), s.toFloat(), p)
            c.drawLine(0f, i.toFloat(), s.toFloat(), i.toFloat(), p)
        }
        // Subtle mattress stripe
        p.color = Color.argb(42, 92, 118, 122)
        for (x in 0 until s step 24) c.drawRect(x.toFloat(), 0f, x + 6f, s.toFloat(), p)
        repeat(24) {
            p.color = Color.argb(rng.nextInt(18, 56), 108, 92, 64)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 34f + 8f, p)
        }
        p.color = Color.argb(105, 86, 18, 16)
        c.drawCircle(132f, 118f, 34f, p)
        addGrimeNoise(bmp, rng, 8)
        return bmp
    }

    private fun makeWood(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(909)
        c.drawColor(Color.rgb(78, 54, 38))
        for (y in 0 until s step 2) {
            val wave = (sin(y * 0.14f) * 8f).toInt() + rng.nextInt(-10, 11)
            p.color = Color.rgb((78 + wave).coerceIn(0, 255), (54 + wave).coerceIn(0, 255), (38 + wave).coerceIn(0, 255))
            c.drawRect(0f, y.toFloat(), s.toFloat(), (y + 2).toFloat(), p)
        }
        // Subtle plank joints & varnish wear
        p.color = Color.argb(95, 26, 16, 10)
        p.strokeWidth = 2f
        c.drawLine(0f, 85f, s.toFloat(), 85f, p)
        c.drawLine(0f, 170f, s.toFloat(), 170f, p)
        repeat(10) {
            p.color = Color.argb(rng.nextInt(20, 50), 118, 86, 62)
            c.drawOval(rng.nextFloat() * s - 20f, rng.nextFloat() * s - 6f, rng.nextFloat() * s + 60f, rng.nextFloat() * s + 12f, p)
        }
        addGrimeNoise(bmp, rng, 7)
        return bmp
    }

    private fun makeBloodDecal(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(999)
        bmp.eraseColor(Color.TRANSPARENT)
        p.shader = RadialGradient(
            128f, 128f, 88f,
            intArrayOf(Color.argb(230, 58, 4, 4), Color.argb(195, 96, 10, 8), Color.argb(0, 82, 8, 8)),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawOval(42f, 54f, 214f, 198f, p)
        p.shader = null
        repeat(36) {
            val ang = rng.nextFloat() * TWO_PI
            val rad = rng.nextFloat() * 88f + 18f
            val x = 128f + cos(ang) * rad
            val y = 128f + sin(ang) * rad
            p.color = Color.argb(rng.nextInt(110, 225), 76 + rng.nextInt(42), 8, 8)
            c.drawCircle(x, y, rng.nextFloat() * 14f + 2f, p)
        }
        return bmp
    }

    private fun makeSymbolDecal(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        bmp.eraseColor(Color.TRANSPARENT)
        p.style = Paint.Style.STROKE
        p.color = Color.argb(215, 148, 18, 14)
        p.strokeWidth = 9f
        c.drawCircle(128f, 128f, 88f, p)
        p.strokeWidth = 7f
        c.drawLine(128f, 24f, 128f, 232f, p)
        c.drawLine(36f, 128f, 220f, 128f, p)
        val eye = Path().apply {
            moveTo(56f, 128f)
            quadTo(128f, 68f, 200f, 128f)
            quadTo(128f, 188f, 56f, 128f)
        }
        c.drawPath(eye, p)
        p.style = Paint.Style.FILL
        c.drawCircle(128f, 128f, 18f, p)
        return bmp
    }

    private fun makeDirtyGlass(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(777)
        c.drawColor(Color.argb(66, 112, 152, 150))
        // Diagonal frosted grime sheen
        p.shader = LinearGradient(0f, 0f, s.toFloat(), s.toFloat(), Color.argb(46, 195, 228, 226), Color.argb(12, 60, 82, 80), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), p)
        p.shader = null
        repeat(28) {
            p.color = Color.argb(rng.nextInt(14, 44), 66, 86, 82)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 34f + 8f, p)
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = 14f
        p.color = Color.argb(230, 28, 34, 34)
        c.drawRect(7f, 7f, s - 7f, s - 7f, p)
        p.strokeWidth = 2.2f
        p.color = Color.argb(165, 210, 232, 230)
        c.drawLine(48f, 56f, 132f, 108f, p)
        c.drawLine(132f, 108f, 204f, 76f, p)
        c.drawLine(132f, 108f, 156f, 208f, p)
        c.drawLine(132f, 108f, 80f, 176f, p)
        c.drawLine(132f, 108f, 196f, 158f, p)
        return bmp
    }

    companion object {
        private const val TWO_PI = (PI * 2.0).toFloat()
    }
}
