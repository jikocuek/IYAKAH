package com.example.game.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.PI
import kotlin.math.cos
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
    MONSTER,
    BLOOD,
    SYMBOL,
    GLASS,
    WHITE,
}

class ProceduralTextures {

    private val handles = HashMap<TexId, Int>()

    fun generateAll() {
        release()
        upload(TexId.WALL_TILE, makeWallTile(), repeat = true)
        upload(TexId.WALL_CONCRETE, makeConcrete(base = 0x4A, crack = true), repeat = true)
        upload(TexId.WALL_LAB, makeWallLab(), repeat = true)
        upload(TexId.FLOOR_TILE, makeFloorTile(), repeat = true)
        upload(TexId.FLOOR_CONCRETE, makeConcrete(base = 0x36, crack = true), repeat = true)
        upload(TexId.CEILING, makeCeiling(), repeat = true)
        upload(TexId.DOOR, makeDoor(locked = false), repeat = false)
        upload(TexId.DOOR_LOCKED, makeDoor(locked = true), repeat = false)
        upload(TexId.DOOR_EXIT, makeExitDoor(), repeat = false)
        upload(TexId.METAL_RUST, makeRustMetal(), repeat = true)
        upload(TexId.FABRIC, makeFabric(), repeat = true)
        upload(TexId.WOOD, makeWood(), repeat = true)
        upload(TexId.MONSTER, makeMonsterSkin(), repeat = true)
        upload(TexId.BLOOD, makeBloodDecal(), repeat = false)
        upload(TexId.SYMBOL, makeSymbolDecal(), repeat = false)
        upload(TexId.GLASS, makeDirtyGlass(), repeat = false)
        upload(TexId.WHITE, makeSolidWhite(), repeat = false)
    }

    operator fun get(id: TexId): Int = handles[id] ?: 0

    fun release() {
        if (handles.isNotEmpty()) {
            val arr = handles.values.toIntArray()
            GLES20.glDeleteTextures(arr.size, arr, 0)
            handles.clear()
        }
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

        // Upper aged yellowed-gray plaster
        c.drawColor(Color.rgb(122, 130, 122))
        // Peeling damp water blotches
        repeat(24) {
            p.color = Color.argb(rng.nextInt(18, 52), 54, 62, 56)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * 145f, rng.nextFloat() * 28f + 10f, p)
        }
        // Lower institutional sickly green-teal ceramic tile wainscot
        p.color = Color.rgb(74, 96, 90)
        c.drawRect(0f, 138f, s.toFloat(), s.toFloat(), p)
        // Trim rail
        p.color = Color.rgb(46, 56, 54)
        c.drawRect(0f, 132f, s.toFloat(), 141f, p)
        // Tile grout grid
        p.color = Color.argb(145, 28, 36, 34)
        p.strokeWidth = 2f
        for (x in 0..s step 32) c.drawLine(x.toFloat(), 141f, x.toFloat(), s.toFloat(), p)
        for (y in 141..s step 24) c.drawLine(0f, y.toFloat(), s.toFloat(), y.toFloat(), p)
        // Subtle cracked/missing tile & vertical grime streaks
        repeat(18) {
            p.color = Color.argb(rng.nextInt(25, 65), 26, 30, 24)
            p.strokeWidth = rng.nextFloat() * 3f + 1f
            val x = rng.nextFloat() * s
            c.drawLine(x, rng.nextFloat() * 100f, x + rng.nextFloat() * 4f - 2f, s.toFloat(), p)
        }
        // Dark baseboard molding
        p.color = Color.rgb(30, 34, 34)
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

        c.drawColor(Color.rgb(126, 146, 144))
        p.color = Color.argb(120, 48, 66, 66)
        p.strokeWidth = 2f
        for (x in 0..s step 42) c.drawLine(x.toFloat(), 0f, x.toFloat(), s.toFloat(), p)
        for (y in 0..s step 32) c.drawLine(0f, y.toFloat(), s.toFloat(), y.toFloat(), p)
        // Bio-hazard faded teal-amber stripe
        p.color = Color.rgb(52, 86, 86)
        c.drawRect(0f, 128f, s.toFloat(), 144f, p)
        p.color = Color.argb(160, 178, 128, 44)
        c.drawRect(0f, 144f, s.toFloat(), 150f, p)
        p.color = Color.rgb(34, 42, 44)
        c.drawRect(0f, 234f, s.toFloat(), s.toFloat(), p)
        repeat(14) {
            p.color = Color.argb(rng.nextInt(16, 42), 38, 48, 44)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 24f + 8f, p)
        }
        addGrimeNoise(bmp, rng, 9)
        return bmp
    }

    private fun makeConcrete(base: Int, crack: Boolean): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(base * 13)

        c.drawColor(Color.rgb(base, base + 4, base + 3))
        repeat(45) {
            val shade = (base + rng.nextInt(-22, 22)).coerceIn(10, 220)
            p.color = Color.argb(rng.nextInt(25, 70), shade, shade + 2, shade)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 34f + 8f, p)
        }
        // Formwork seams
        p.color = Color.argb(85, 16, 18, 18)
        p.strokeWidth = 2f
        c.drawLine(0f, 128f, s.toFloat(), 128f, p)
        c.drawLine(128f, 0f, 128f, s.toFloat(), p)
        if (crack) {
            p.style = Paint.Style.STROKE
            repeat(5) {
                val path = Path()
                var x = rng.nextFloat() * s
                var y = rng.nextFloat() * s
                path.moveTo(x, y)
                repeat(6) {
                    x += rng.nextFloat() * 34f - 17f
                    y += rng.nextFloat() * 34f - 17f
                    path.lineTo(x, y)
                }
                p.color = Color.argb(145, 12, 14, 14)
                p.strokeWidth = rng.nextFloat() * 1.8f + 0.7f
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
        // Scuffs & damp puddles
        repeat(20) {
            p.color = Color.argb(rng.nextInt(18, 48), 16, 20, 20)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 26f + 6f, p)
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
        c.drawColor(Color.rgb(68, 74, 72))
        repeat(16) {
            p.color = Color.argb(rng.nextInt(20, 55), 34, 38, 32)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 32f + 12f, p)
        }
        p.color = Color.rgb(34, 38, 38)
        p.strokeWidth = 4f
        for (i in 0..s step 64) {
            c.drawLine(i.toFloat(), 0f, i.toFloat(), s.toFloat(), p)
            c.drawLine(0f, i.toFloat(), s.toFloat(), i.toFloat(), p)
        }
        addGrimeNoise(bmp, rng, 10)
        return bmp
    }

    private fun makeDoor(locked: Boolean): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(if (locked) 505 else 506)
        c.drawColor(if (locked) Color.rgb(78, 52, 50) else Color.rgb(86, 78, 68))
        // Frame
        p.style = Paint.Style.STROKE
        p.strokeWidth = 14f
        p.color = Color.rgb(32, 34, 36)
        c.drawRect(7f, 7f, s - 7f, s - 7f, p)
        // Reinforced kickplate
        p.style = Paint.Style.FILL
        p.color = Color.rgb(48, 52, 54)
        c.drawRect(14f, 186f, s - 14f, s - 14f, p)
        // Narrow reinforced observation slit
        p.color = Color.rgb(24, 38, 40)
        c.drawRect(102f, 36f, 154f, 118f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4f
        p.color = Color.rgb(42, 46, 48)
        c.drawRect(102f, 36f, 154f, 118f, p)
        // Hazard stripe on locked doors
        if (locked) {
            p.style = Paint.Style.FILL
            p.color = Color.rgb(168, 42, 32)
            c.drawRect(16f, 136f, s - 16f, 156f, p)
        }
        // Handle bar
        p.style = Paint.Style.FILL
        p.color = Color.rgb(165, 162, 150)
        c.drawRect(184f, 132f, 224f, 144f, p)
        addGrimeNoise(bmp, rng, 10)
        return bmp
    }

    private fun makeExitDoor(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(606)
        c.drawColor(Color.rgb(52, 62, 58))
        p.color = Color.rgb(32, 38, 36)
        c.drawRect(0f, 0f, s.toFloat(), 28f, p)
        c.drawRect(0f, s - 28f, s.toFloat(), s.toFloat(), p)
        // Glowing green stencil band
        p.color = Color.rgb(44, 152, 92)
        c.drawRect(24f, 64f, s - 24f, 108f, p)
        p.color = Color.rgb(220, 245, 230)
        p.textSize = 36f
        p.textAlign = Paint.Align.CENTER
        p.isFakeBoldText = true
        c.drawText("EXIT", s / 2f, 99f, p)
        // Push bar
        p.color = Color.rgb(185, 190, 185)
        c.drawRect(36f, 142f, s - 36f, 160f, p)
        addGrimeNoise(bmp, rng, 9)
        return bmp
    }

    private fun makeRustMetal(): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(707)
        c.drawColor(Color.rgb(88, 92, 92))
        repeat(28) {
            p.color = Color.argb(rng.nextInt(30, 95), 98 + rng.nextInt(30), 48 + rng.nextInt(20), 28)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 16f + 4f, p)
        }
        addGrimeNoise(bmp, rng, 12)
        return bmp
    }

    private fun makeFabric(): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(808)
        c.drawColor(Color.rgb(172, 166, 148))
        repeat(18) {
            p.color = Color.argb(rng.nextInt(22, 62), 112, 96, 68)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 22f + 6f, p)
        }
        // Subtle dried dark stain
        p.color = Color.argb(95, 92, 22, 18)
        c.drawCircle(68f, 58f, 20f, p)
        addGrimeNoise(bmp, rng, 8)
        return bmp
    }

    private fun makeWood(): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        val rng = Random(909)
        c.drawColor(Color.rgb(74, 52, 38))
        for (y in 0 until s step 3) {
            val d = rng.nextInt(-14, 15)
            p.color = Color.rgb((74 + d).coerceIn(0, 255), (52 + d).coerceIn(0, 255), (38 + d).coerceIn(0, 255))
            c.drawRect(0f, y.toFloat(), s.toFloat(), (y + 3).toFloat(), p)
        }
        addGrimeNoise(bmp, rng, 7)
        return bmp
    }

    private fun makeMonsterSkin(): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(666)
        c.drawColor(Color.rgb(78, 72, 74))
        repeat(30) {
            p.color = Color.argb(rng.nextInt(40, 110), 42, 32, 36)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 14f + 4f, p)
        }
        // Dark veins & dried crimson streaks
        p.style = Paint.Style.STROKE
        repeat(16) {
            p.color = Color.argb(145, 76, 16, 18)
            p.strokeWidth = rng.nextFloat() * 2.2f + 0.6f
            val x = rng.nextFloat() * s
            c.drawLine(x, rng.nextFloat() * s, x + rng.nextFloat() * 22f - 11f, rng.nextFloat() * s, p)
        }
        addGrimeNoise(bmp, rng, 14)
        return bmp
    }

    private fun makeBloodDecal(): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(999)
        bmp.eraseColor(Color.TRANSPARENT)
        p.color = Color.argb(215, 92, 10, 8)
        c.drawOval(24f, 30f, 104f, 96f, p)
        repeat(24) {
            val ang = rng.nextFloat() * TWO_PI
            val rad = rng.nextFloat() * 44f + 12f
            val x = 64f + cos(ang) * rad
            val y = 64f + sin(ang) * rad
            p.color = Color.argb(rng.nextInt(120, 225), 78 + rng.nextInt(38), 8, 8)
            c.drawCircle(x, y, rng.nextFloat() * 10f + 2f, p)
        }
        // Darker glossy core
        p.color = Color.argb(200, 48, 4, 4)
        c.drawCircle(62f, 62f, 18f, p)
        return bmp
    }

    private fun makeSymbolDecal(): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        bmp.eraseColor(Color.TRANSPARENT)
        p.style = Paint.Style.STROKE
        p.color = Color.argb(205, 138, 18, 14)
        p.strokeWidth = 5f
        c.drawCircle(64f, 64f, 44f, p)
        p.strokeWidth = 4f
        c.drawLine(64f, 12f, 64f, 116f, p)
        c.drawLine(18f, 64f, 110f, 64f, p)
        val eye = Path().apply {
            moveTo(28f, 64f)
            quadTo(64f, 34f, 100f, 64f)
            quadTo(64f, 94f, 28f, 64f)
        }
        c.drawPath(eye, p)
        p.style = Paint.Style.FILL
        c.drawCircle(64f, 64f, 9f, p)
        return bmp
    }

    private fun makeDirtyGlass(): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(777)
        c.drawColor(Color.argb(72, 112, 148, 146))
        repeat(20) {
            p.color = Color.argb(rng.nextInt(14, 42), 70, 88, 84)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 20f + 5f, p)
        }
        // Dark iron frame border
        p.style = Paint.Style.STROKE
        p.strokeWidth = 10f
        p.color = Color.argb(225, 32, 38, 38)
        c.drawRect(5f, 5f, s - 5f, s - 5f, p)
        // Hairline spider crack
        p.strokeWidth = 1.6f
        p.color = Color.argb(145, 200, 224, 222)
        c.drawLine(24f, 28f, 66f, 54f, p)
        c.drawLine(66f, 54f, 102f, 38f, p)
        c.drawLine(66f, 54f, 78f, 104f, p)
        c.drawLine(66f, 54f, 40f, 88f, p)
        return bmp
    }

    companion object {
        private const val TWO_PI = (PI * 2.0).toFloat()
    }
}
