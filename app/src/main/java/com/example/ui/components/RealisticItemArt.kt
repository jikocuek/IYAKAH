package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.model.ItemCategory
import com.example.game.model.ItemIds

/**
 * Detailed shaded vector illustration for every collectible item in the game,
 * optionally framed over a dark forensic turntable spotlight stage for the inspect panel.
 */
@Composable
fun RealisticItemArt(
    itemId: String,
    category: ItemCategory,
    modifier: Modifier = Modifier,
    showStage: Boolean = true,
) {
    val accent = when (itemId) {
        ItemIds.FLASHLIGHT -> Color(0xFFFFD88A)
        ItemIds.BATTERY -> Color(0xFFE8B949)
        ItemIds.MEDKIT -> Color(0xFFE04236)
        ItemIds.NURSE_KEY -> Color(0xFFE2B857)
        ItemIds.BASEMENT_KEY -> Color(0xFFB48C64)
        ItemIds.LAB_KEYCARD -> Color(0xFF4BE0D8)
        ItemIds.BLACKBOX_DRIVE -> Color(0xFFFF9B26)
        else -> when (category) {
            ItemCategory.DOCUMENT -> Color(0xFFD9CFAF)
            ItemCategory.TAPE -> Color(0xFF6FB7E8)
            else -> Color(0xFFA8C4BC)
        }
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f

            if (showStage) {
                // Dark forensic radial backdrop + subtle spotlight & contact shadow
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.22f), Color(0xFF0A1012), Color(0xFF050708)),
                        center = Offset(cx, cy * 0.92f),
                        radius = maxOf(w, h) * 0.68f,
                    ),
                )
                // Subtle measurement rings
                val ringR = minOf(w, h) * 0.38f
                drawCircle(accent.copy(alpha = 0.14f), ringR, Offset(cx, cy), style = Stroke(1f))
                drawCircle(accent.copy(alpha = 0.08f), ringR * 1.24f, Offset(cx, cy), style = Stroke(1f))
                drawOval(
                    brush = Brush.radialGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                        center = Offset(cx, h * 0.80f),
                        radius = w * 0.34f,
                    ),
                    topLeft = Offset(cx - w * 0.34f, h * 0.72f),
                    size = Size(w * 0.68f, h * 0.16f),
                )
            }

            when {
                itemId == ItemIds.FLASHLIGHT -> drawFlashlight(cx, cy, minOf(w, h))
                itemId == ItemIds.BATTERY -> drawBatteries(cx, cy, minOf(w, h))
                itemId == ItemIds.MEDKIT -> drawMedkit(cx, cy, minOf(w, h))
                itemId == ItemIds.NURSE_KEY -> drawKey(cx, cy, minOf(w, h), brass = true)
                itemId == ItemIds.BASEMENT_KEY -> drawKey(cx, cy, minOf(w, h), brass = false)
                itemId == ItemIds.LAB_KEYCARD -> drawKeycard(cx, cy, minOf(w, h))
                itemId == ItemIds.BLACKBOX_DRIVE -> drawBlackbox(cx, cy, minOf(w, h))
                category == ItemCategory.DOCUMENT -> drawDocument(cx, cy, minOf(w, h), isXray = itemId == ItemIds.DOC_SUBJECT_ZERO)
                category == ItemCategory.TAPE -> drawCassette(cx, cy, minOf(w, h))
                else -> drawDocument(cx, cy, minOf(w, h), isXray = false)
            }
        }
    }
}

private fun DrawScope.drawFlashlight(cx: Float, cy: Float, s: Float) {
    rotate(-26f, Offset(cx, cy)) {
        val bodyW = s * 0.56f; val bodyH = s * 0.17f
        val left = cx - bodyW * 0.58f; val top = cy - bodyH * 0.5f
        // Warm glow from lens
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x99FFE7A3), Color(0x00FFE7A3)),
                center = Offset(left + bodyW + s * 0.18f, cy),
                radius = s * 0.30f,
            ),
            radius = s * 0.30f,
            center = Offset(left + bodyW + s * 0.18f, cy),
        )
        // Tail cap
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF7B8589), Color(0xFF2B3134)), top, top + bodyH),
            topLeft = Offset(left - s * 0.06f, top - bodyH * 0.06f),
            size = Size(s * 0.08f, bodyH * 1.12f),
            cornerRadius = CornerRadius(s * 0.025f),
        )
        // Knurled dark aluminum barrel
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF5A656A), Color(0xFF1E2326), Color(0xFF0E1113)), top, top + bodyH),
            topLeft = Offset(left, top),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(s * 0.03f),
        )
        // Grip ridges
        val ridgeColor = Color(0x55000000)
        for (i in 1..6) {
            val rx = left + bodyW * (0.14f + i * 0.075f)
            drawLine(ridgeColor, Offset(rx, top + 2f), Offset(rx, top + bodyH - 2f), s * 0.012f)
        }
        // Tactical red rubber power switch
        drawRoundRect(
            color = Color(0xFFD93B2B),
            topLeft = Offset(left + bodyW * 0.72f, top - bodyH * 0.16f),
            size = Size(s * 0.065f, bodyH * 0.24f),
            cornerRadius = CornerRadius(s * 0.015f),
        )
        // Flared bezel head
        val headX = left + bodyW - s * 0.01f
        val headPath = Path().apply {
            moveTo(headX, top - bodyH * 0.04f)
            lineTo(headX + s * 0.17f, top - bodyH * 0.34f)
            lineTo(headX + s * 0.21f, top - bodyH * 0.34f)
            lineTo(headX + s * 0.21f, top + bodyH * 1.34f)
            lineTo(headX + s * 0.17f, top + bodyH * 1.34f)
            lineTo(headX, top + bodyH * 1.04f)
            close()
        }
        drawPath(headPath, Brush.verticalGradient(listOf(Color(0xFF8C979C), Color(0xFF2B3236), Color(0xFF14181A)), top - bodyH * 0.34f, top + bodyH * 1.34f))
        // Glass reflector lens
        drawOval(
            brush = Brush.radialGradient(listOf(Color(0xFFFFF8DC), Color(0xFFFFC95C), Color(0xFF8A6B2F))),
            topLeft = Offset(headX + s * 0.18f, top - bodyH * 0.28f),
            size = Size(s * 0.055f, bodyH * 1.56f),
        )
        // Specular top streak
        drawLine(Color.White.copy(alpha = 0.28f), Offset(left + s * 0.02f, top + bodyH * 0.22f), Offset(headX + s * 0.15f, top - bodyH * 0.02f), s * 0.014f, StrokeCap.Round)
    }
}

private fun DrawScope.drawBatteries(cx: Float, cy: Float, s: Float) {
    fun cell(x: Float, y: Float, rot: Float) {
        rotate(rot, Offset(x, y)) {
            val cw = s * 0.24f; val ch = s * 0.44f
            val l = x - cw * 0.5f; val t = y - ch * 0.5f
            // Positive terminal button
            drawRoundRect(
                color = Color(0xFFD5DCE0),
                topLeft = Offset(x - cw * 0.24f, t - ch * 0.08f),
                size = Size(cw * 0.48f, ch * 0.10f),
                cornerRadius = CornerRadius(s * 0.015f),
            )
            // Matte charcoal cylinder body
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF141719), Color(0xFF3A4145), Color(0xFF121517)), l, l + cw),
                topLeft = Offset(l, t),
                size = Size(cw, ch),
                cornerRadius = CornerRadius(s * 0.028f),
            )
            // Metallic copper-amber industrial top collar
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF8A6114), Color(0xFFF6CB5B), Color(0xFF7B5410)), l, l + cw),
                topLeft = Offset(l, t),
                size = Size(cw, ch * 0.30f),
                cornerRadius = CornerRadius(s * 0.028f),
            )
            // '+' emblem
            val py = t + ch * 0.15f
            val arm = cw * 0.15f
            drawLine(Color(0xFF1A1408), Offset(x - arm, py), Offset(x + arm, py), s * 0.016f, StrokeCap.Round)
            drawLine(Color(0xFF1A1408), Offset(x, py - arm), Offset(x, py + arm), s * 0.016f, StrokeCap.Round)
            // Lightning bar accent
            drawLine(Color(0xFFE8C98A), Offset(l + cw * 0.22f, t + ch * 0.60f), Offset(l + cw * 0.78f, t + ch * 0.60f), s * 0.014f, StrokeCap.Round)
            drawLine(Color(0xFF63B884), Offset(l + cw * 0.22f, t + ch * 0.72f), Offset(l + cw * 0.62f, t + ch * 0.72f), s * 0.014f, StrokeCap.Round)
        }
    }
    cell(cx - s * 0.13f, cy + s * 0.02f, -8f)
    cell(cx + s * 0.13f, cy + s * 0.02f, 10f)
}

private fun DrawScope.drawMedkit(cx: Float, cy: Float, s: Float) {
    val bw = s * 0.64f; val bh = s * 0.46f
    val l = cx - bw * 0.5f; val t = cy - bh * 0.44f
    // Carrying handle
    drawRoundRect(
        color = Color(0xFFB52B21),
        topLeft = Offset(cx - bw * 0.22f, t - bh * 0.18f),
        size = Size(bw * 0.44f, bh * 0.24f),
        cornerRadius = CornerRadius(s * 0.04f),
        style = Stroke(width = s * 0.036f),
    )
    // Molded off-white trauma case
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFF2F5F2), Color(0xFFC8D2CC)), t, t + bh),
        topLeft = Offset(l, t),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(s * 0.06f),
    )
    drawRoundRect(
        color = Color(0xFF7D8983),
        topLeft = Offset(l, t),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(s * 0.06f),
        style = Stroke(s * 0.014f),
    )
    // Side red latches
    drawRoundRect(Color(0xFFC93024), Offset(l + bw * 0.12f, t - s * 0.01f), Size(bw * 0.10f, bh * 0.14f), CornerRadius(s * 0.015f))
    drawRoundRect(Color(0xFFC93024), Offset(l + bw * 0.78f, t - s * 0.01f), Size(bw * 0.10f, bh * 0.14f), CornerRadius(s * 0.015f))
    // Center red emblem disc + crisp white/red cross
    val cw = s * 0.22f; val ct = s * 0.072f
    drawRoundRect(Color(0xFFD93025), Offset(cx - cw * 0.5f, t + bh * 0.52f - ct * 0.5f), Size(cw, ct), CornerRadius(s * 0.012f))
    drawRoundRect(Color(0xFFD93025), Offset(cx - ct * 0.5f, t + bh * 0.52f - cw * 0.5f), Size(ct, cw), CornerRadius(s * 0.012f))
}

private fun DrawScope.drawKey(cx: Float, cy: Float, s: Float, brass: Boolean) {
    val hi = if (brass) Color(0xFFFBE08B) else Color(0xFFD2C8BE)
    val mid = if (brass) Color(0xFFC99832) else Color(0xFF7B736B)
    val lo = if (brass) Color(0xFF6B4C12) else Color(0xFF3A342F)
    rotate(-32f, Offset(cx, cy)) {
        val brush = Brush.verticalGradient(listOf(hi, mid, lo), cy - s * 0.18f, cy + s * 0.18f)
        val bowX = cx - s * 0.22f
        val bowR = s * 0.145f
        drawCircle(brush, bowR, Offset(bowX, cy), style = Stroke(s * 0.052f))
        // Collar
        drawRoundRect(brush, Offset(bowX + bowR - s * 0.01f, cy - s * 0.048f), Size(s * 0.05f, s * 0.096f), CornerRadius(s * 0.018f))
        // Shaft
        drawRoundRect(brush, Offset(bowX + bowR + s * 0.02f, cy - s * 0.028f), Size(s * 0.40f, s * 0.056f), CornerRadius(s * 0.018f))
        // Teeth
        drawRoundRect(brush, Offset(cx + s * 0.14f, cy + s * 0.01f), Size(s * 0.048f, s * 0.12f), CornerRadius(s * 0.01f))
        drawRoundRect(brush, Offset(cx + s * 0.23f, cy + s * 0.01f), Size(s * 0.048f, s * 0.095f), CornerRadius(s * 0.01f))
        drawRoundRect(brush, Offset(cx + s * 0.295f, cy + s * 0.01f), Size(s * 0.042f, s * 0.13f), CornerRadius(s * 0.01f))
    }
}

private fun DrawScope.drawKeycard(cx: Float, cy: Float, s: Float) {
    rotate(-10f, Offset(cx, cy)) {
        val cw = s * 0.68f; val ch = s * 0.42f
        val l = cx - cw * 0.5f; val t = cy - ch * 0.5f
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFFECF4F4), Color(0xFFAEC6C6)), Offset(l, t), Offset(l + cw, t + ch)),
            topLeft = Offset(l, t),
            size = Size(cw, ch),
            cornerRadius = CornerRadius(s * 0.045f),
        )
        // Teal security header stripe
        drawRoundRect(Color(0xFF143C40), Offset(l, t), Size(cw, ch * 0.24f), CornerRadius(s * 0.045f))
        // Lanyard slot
        drawRoundRect(Color(0xFF060A0C), Offset(cx - cw * 0.12f, t + ch * 0.07f), Size(cw * 0.24f, ch * 0.08f), CornerRadius(s * 0.018f))
        // Glowing gold-cyan RFID chip
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF5CF2E8), Color(0xFF28A8A2))),
            topLeft = Offset(l + cw * 0.10f, t + ch * 0.42f),
            size = Size(cw * 0.20f, ch * 0.28f),
            cornerRadius = CornerRadius(s * 0.02f),
        )
        // Level 3 clearance bars
        drawRoundRect(Color(0xFF1F383C), Offset(l + cw * 0.38f, t + ch * 0.46f), Size(cw * 0.48f, ch * 0.09f), CornerRadius(s * 0.01f))
        drawRoundRect(Color(0xFF426A6E), Offset(l + cw * 0.38f, t + ch * 0.62f), Size(cw * 0.32f, ch * 0.07f), CornerRadius(s * 0.01f))
        // Subtle dried crimson smudge on corner
        drawCircle(Color(0x888F1410), s * 0.055f, Offset(l + cw * 0.86f, t + ch * 0.82f))
    }
}

private fun DrawScope.drawBlackbox(cx: Float, cy: Float, s: Float) {
    val bw = s * 0.64f; val bh = s * 0.44f
    val l = cx - bw * 0.5f; val t = cy - bh * 0.5f
    // Rugged charcoal armor chassis
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF3E454A), Color(0xFF181C1F)), t, t + bh),
        topLeft = Offset(l, t),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(s * 0.06f),
    )
    // Industrial amber telemetry faceplate
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color(0xFFFFA92E), Color(0xFFD16D0A)), Offset(l, t), Offset(l + bw, t + bh)),
        topLeft = Offset(l + bw * 0.08f, t + bh * 0.14f),
        size = Size(bw * 0.84f, bh * 0.72f),
        cornerRadius = CornerRadius(s * 0.035f),
    )
    // Recessed screen + waveform bar
    drawRoundRect(Color(0xFF14181A), Offset(l + bw * 0.16f, t + bh * 0.28f), Size(bw * 0.44f, bh * 0.44f), CornerRadius(s * 0.02f))
    drawLine(Color(0xFF63E6A0), Offset(l + bw * 0.20f, cy), Offset(l + bw * 0.54f, cy), s * 0.014f, StrokeCap.Round)
    // Twin status LEDs (amber + crimson)
    drawCircle(Color(0xFFFFF099), s * 0.028f, Offset(l + bw * 0.74f, t + bh * 0.40f))
    drawCircle(Color(0xFFFF4236), s * 0.028f, Offset(l + bw * 0.74f, t + bh * 0.60f))
}

private fun DrawScope.drawDocument(cx: Float, cy: Float, s: Float, isXray: Boolean) {
    rotate(-7f, Offset(cx, cy)) {
        val fw = s * 0.50f; val fh = s * 0.62f
        val l = cx - fw * 0.5f; val t = cy - fh * 0.5f
        // Manila folder backing
        drawRoundRect(Color(0xFF8A7248), Offset(l - s * 0.03f, t + s * 0.02f), Size(fw, fh), CornerRadius(s * 0.025f))
        // Aged dossier sheet or dark x-ray film
        val sheetBrush = if (isXray) {
            Brush.verticalGradient(listOf(Color(0xFF1A2E34), Color(0xFF0C181C)), t, t + fh)
        } else {
            Brush.verticalGradient(listOf(Color(0xFFECE4CE), Color(0xFFC8BCA0)), t, t + fh)
        }
        drawRoundRect(sheetBrush, Offset(l, t), Size(fw, fh), CornerRadius(s * 0.02f))
        // Header & typed lines
        val ink = if (isXray) Color(0x999CE6F0) else Color(0xAA2B2A26)
        drawRoundRect(Color(0xFFC42D24), Offset(l + fw * 0.14f, t + fh * 0.12f), Size(fw * 0.44f, fh * 0.07f), CornerRadius(s * 0.01f))
        for (i in 0..4) {
            val ly = t + fh * (0.30f + i * 0.12f)
            val lw = fw * if (i == 4) 0.45f else 0.72f
            drawLine(ink, Offset(l + fw * 0.14f, ly), Offset(l + fw * 0.14f + lw, ly), s * 0.016f, StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawCassette(cx: Float, cy: Float, s: Float) {
    rotate(6f, Offset(cx, cy)) {
        val cw = s * 0.68f; val ch = s * 0.44f
        val l = cx - cw * 0.5f; val t = cy - ch * 0.5f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF343A40), Color(0xFF16191C)), t, t + ch),
            topLeft = Offset(l, t),
            size = Size(cw, ch),
            cornerRadius = CornerRadius(s * 0.04f),
        )
        // Label sticker
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF426A85), Color(0xFFE0E6E8)), t + ch * 0.12f, t + ch * 0.70f),
            topLeft = Offset(l + cw * 0.08f, t + ch * 0.12f),
            size = Size(cw * 0.84f, ch * 0.58f),
            cornerRadius = CornerRadius(s * 0.02f),
        )
        // Dark tape viewing window + twin reels
        drawRoundRect(Color(0xFF101316), Offset(l + cw * 0.20f, t + ch * 0.28f), Size(cw * 0.60f, ch * 0.28f), CornerRadius(s * 0.06f))
        val ry = t + ch * 0.42f
        val rOuter = ch * 0.105f
        for (rx in listOf(l + cw * 0.34f, l + cw * 0.66f)) {
            drawCircle(Color(0xFF9ACCE8), rOuter, Offset(rx, ry))
            drawCircle(Color(0xFF101316), rOuter * 0.45f, Offset(rx, ry))
        }
        // Bottom magnetic head trapezoid bar
        drawRoundRect(Color(0xFF22272B), Offset(l + cw * 0.18f, t + ch * 0.78f), Size(cw * 0.64f, ch * 0.18f), CornerRadius(s * 0.02f))
    }
}
