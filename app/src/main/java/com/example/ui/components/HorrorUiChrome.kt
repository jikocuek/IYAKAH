package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BrightBlood
import com.example.ui.theme.ClinicalBone
import com.example.ui.theme.CryoCyan
import com.example.ui.theme.FpsAmber
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.GlassSlate
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.OxidizedIron
import com.example.ui.theme.VoidObsidian

/** Standard asymmetric chamfered armor-plate shape for the Cryo-Tactical UI redesign. */
fun tacticalShape(cut: Dp = 10.dp): Shape = CutCornerShape(topStart = cut, bottomEnd = cut)

/**
 * Draws sharp surgical viewfinder corner brackets around a panel or live camera feed.
 */
fun Modifier.horrorCornerBrackets(
    color: Color = CryoCyan.copy(alpha = 0.50f),
    length: Dp = 11.dp,
    strokeWidth: Dp = 1.5.dp,
    inset: Dp = 0.dp,
): Modifier = drawWithContent {
    drawContent()
    val len = length.toPx()
    val sw = strokeWidth.toPx()
    val pad = inset.toPx()
    val w = size.width
    val h = size.height

    // Top-left
    drawLine(color, Offset(pad, pad), Offset(pad + len, pad), sw)
    drawLine(color, Offset(pad, pad), Offset(pad, pad + len), sw)
    // Top-right
    drawLine(color, Offset(w - pad, pad), Offset(w - pad - len, pad), sw)
    drawLine(color, Offset(w - pad, pad), Offset(w - pad, pad + len), sw)
    // Bottom-left
    drawLine(color, Offset(pad, h - pad), Offset(pad + len, h - pad), sw)
    drawLine(color, Offset(pad, h - pad), Offset(pad, h - pad - len), sw)
    // Bottom-right
    drawLine(color, Offset(w - pad, h - pad), Offset(w - pad - len, h - pad), sw)
    drawLine(color, Offset(w - pad, h - pad), Offset(w - pad, h - pad - len), sw)
}

/**
 * Chamfered dark-titanium tactical plate with phosphor cyan top rail highlight,
 * vertical depth gradient, subtle scan-line hatch texture, and optional corner ticks.
 */
@Composable
fun HorrorGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = tacticalShape(12.dp),
    borderColor: Color = OxidizedIron.copy(alpha = 0.88f),
    bracketColor: Color? = CryoCyan.copy(alpha = 0.34f),
    accentRailColor: Color = CryoCyan.copy(alpha = 0.65f),
    alpha: Float = 0.90f,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 10.dp,
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            GlassSlate.copy(alpha = alpha),
                            VoidObsidian.copy(alpha = (alpha + 0.06f).coerceAtMost(0.98f)),
                        ),
                    ),
                )
                .drawBehind {
                    // Top glowing tactical phosphor edge bar
                    drawLine(
                        color = accentRailColor,
                        start = Offset(10.dp.toPx(), 1.dp.toPx()),
                        end = Offset(size.width * 0.42f, 1.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                    )
                    // Subtle secondary specular hairline
                    drawLine(
                        color = GlassHighlight,
                        start = Offset(size.width * 0.45f, 0.8.dp.toPx()),
                        end = Offset(size.width - 10.dp.toPx(), 0.8.dp.toPx()),
                        strokeWidth = 0.8.dp.toPx(),
                    )
                    // Micro horizontal scanline texture
                    val step = 6.dp.toPx()
                    var y = step
                    val scanColor = Color.White.copy(alpha = 0.016f)
                    while (y < size.height) {
                        drawLine(scanColor, Offset(0f, y), Offset(size.width, y), 1f)
                        y += step
                    }
                }
                .then(
                    if (bracketColor != null) {
                        Modifier.horrorCornerBrackets(
                            color = bracketColor,
                            length = 9.dp,
                            strokeWidth = 1.4.dp,
                            inset = 5.dp,
                        )
                    } else {
                        Modifier
                    },
                ),
            content = content,
        )
    }
}

/**
 * Diagonal industrial hazard-stripe accent divider bar used in tactical headers & warnings.
 */
@Composable
fun HazardStripeBar(
    modifier: Modifier = Modifier,
    color: Color = CryoCyan.copy(alpha = 0.55f),
    height: Dp = 4.dp,
    stripeWidth: Dp = 7.dp,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val sw = stripeWidth.toPx()
        val gap = sw * 1.1f
        val skew = size.height * 0.9f
        var x = -size.height
        while (x < size.width + size.height) {
            val path = Path().apply {
                moveTo(x, size.height)
                lineTo(x + skew, 0f)
                lineTo(x + skew + sw, 0f)
                lineTo(x + sw, size.height)
                close()
            }
            drawPath(path, color)
            x += sw + gap
        }
    }
}

/**
 * Discrete armored segmented telemetry bar for HP, Stamina, and Battery.
 */
@Composable
fun SegmentedTelemetryBar(
    valueFraction: Float,
    activeColor: Color,
    modifier: Modifier = Modifier,
    segments: Int = 10,
    trackColor: Color = Color.White.copy(alpha = 0.09f),
    height: Dp = 6.dp,
    gap: Dp = 2.dp,
) {
    val clamped = valueFraction.coerceIn(0f, 1f)
    Row(
        modifier = modifier.height(height),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until segments) {
            val segStart = i.toFloat() / segments
            val fill = ((clamped - segStart) * segments).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(height)
                    .clip(CutCornerShape(topStart = 2.dp, bottomEnd = 2.dp))
                    .background(
                        when {
                            fill >= 0.98f -> activeColor
                            fill > 0.05f -> activeColor.copy(alpha = 0.35f + fill * 0.65f)
                            else -> trackColor
                        },
                    ),
            )
        }
    }
}

/**
 * Sharp chamfered real-time FPS & frame-time telemetry badge with live color status indicator.
 */
@Composable
fun FpsOverlayBadge(
    fps: Int,
    frameMs: Float,
    modifier: Modifier = Modifier,
) {
    val accent = when {
        fps >= 50 -> BioGreen
        fps >= 30 -> FpsAmber
        else -> BrightBlood
    }
    Surface(
        modifier = modifier.testTag("hud_fps_badge"),
        shape = tacticalShape(6.dp),
        color = VoidObsidian.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp, 9.dp)
                    .background(accent),
            )
            Text(
                text = stringResource(R.string.hud_fps_format, fps),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
                color = accent,
                maxLines = 1,
            )
            Text(
                text = "|",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MutedAsh.copy(alpha = 0.45f),
            )
            Text(
                text = stringResource(R.string.hud_ms_format, frameMs),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    letterSpacing = 0.4.sp,
                ),
                color = ClinicalBone.copy(alpha = 0.82f),
                maxLines = 1,
            )
        }
    }
}
