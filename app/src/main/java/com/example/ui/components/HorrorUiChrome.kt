package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.FpsAmber
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.GlassSlate
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.OxidizedIron
import com.example.ui.theme.VoidObsidian

/** Subtle sharp cinematic panel shape — replaces sci-fi cut corners with classic horror framing. */
fun tacticalShape(cut: Dp = 4.dp): Shape = RoundedCornerShape((cut.value * 0.35f).coerceIn(2f, 5f).dp)

/**
 * Draws whisper-thin archival hairline corner ticks used sparingly on formal modals/documents.
 */
fun Modifier.horrorCornerBrackets(
    color: Color = OxidizedIron.copy(alpha = 0.52f),
    length: Dp = 10.dp,
    strokeWidth: Dp = 1.dp,
    inset: Dp = 0.dp,
): Modifier = drawWithContent {
    drawContent()
    val len = length.toPx()
    val sw = strokeWidth.toPx()
    val pad = inset.toPx()
    val w = size.width
    val h = size.height

    drawLine(color, Offset(pad, pad), Offset(pad + len, pad), sw)
    drawLine(color, Offset(pad, pad), Offset(pad, pad + len), sw)

    drawLine(color, Offset(w - pad, pad), Offset(w - pad - len, pad), sw)
    drawLine(color, Offset(w - pad, pad), Offset(w - pad, pad + len), sw)

    drawLine(color, Offset(pad, h - pad), Offset(pad + len, h - pad), sw)
    drawLine(color, Offset(pad, h - pad), Offset(pad, h - pad - len), sw)

    drawLine(color, Offset(w - pad, h - pad), Offset(w - pad - len, h - pad), sw)
    drawLine(color, Offset(w - pad, h - pad), Offset(w - pad, h - pad - len), sw)
}

/**
 * Smoked dark archival horror panel with delicate warm-ash hairline border, subtle blood-red
 * ember top line, and soft radial depth shadow (zero sci-fi scanlines or neon glow).
 */
@Composable
fun HorrorGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(4.dp),
    borderColor: Color = OxidizedIron.copy(alpha = 0.72f),
    bracketColor: Color? = ClinicalBone.copy(alpha = 0.16f),
    accentRailColor: Color = EmergencyCrimson.copy(alpha = 0.72f),
    alpha: Float = 0.94f,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = 18.dp,
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            GlassSlate.copy(alpha = alpha),
                            VoidObsidian.copy(alpha = (alpha + 0.04f).coerceAtMost(0.98f)),
                        ),
                    ),
                )
                .drawBehind {
                    // Subtle fading crimson/rust top hairline
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0.0f to Color.Transparent,
                            0.20f to accentRailColor,
                            0.55f to accentRailColor.copy(alpha = 0.35f),
                            1.0f to Color.Transparent,
                        ),
                        topLeft = Offset.Zero,
                        size = size.copy(height = 1.6.dp.toPx()),
                    )
                    // Faint bone bevel along inner edge
                    drawLine(
                        color = GlassHighlight.copy(alpha = 0.12f),
                        start = Offset(0f, 2.dp.toPx()),
                        end = Offset(size.width, 2.dp.toPx()),
                        strokeWidth = 0.8f,
                    )
                }
                .then(
                    if (bracketColor != null) {
                        Modifier.horrorCornerBrackets(
                            color = bracketColor,
                            length = 8.dp,
                            strokeWidth = 1.dp,
                            inset = 6.dp,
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
 * Weathered bleeding-hairline divider bar (replaces diagonal industrial hazard stripes with
 * authentic survival horror aesthetic).
 */
@Composable
fun HazardStripeBar(
    modifier: Modifier = Modifier,
    color: Color = EmergencyCrimson.copy(alpha = 0.78f),
    height: Dp = 2.dp,
    @Suppress("UNUSED_PARAMETER") stripeWidth: Dp = 7.dp,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height.coerceAtMost(2.5.dp)),
    ) {
        drawRect(
            brush = Brush.horizontalGradient(
                0.0f to color,
                0.55f to color.copy(alpha = 0.45f),
                1.0f to Color.Transparent,
            ),
            topLeft = Offset.Zero,
            size = size,
        )
    }
}

/**
 * Smooth diegetic horror gauge bar for HP / Stamina (no blocky sci-fi segmented tiles).
 */
@Composable
fun SegmentedTelemetryBar(
    valueFraction: Float,
    activeColor: Color,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") segments: Int = 10,
    trackColor: Color = Color.White.copy(alpha = 0.11f),
    height: Dp = 4.dp,
    @Suppress("UNUSED_PARAMETER") gap: Dp = 0.dp,
) {
    val clamped = valueFraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(2.dp))
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .background(
                    Brush.horizontalGradient(
                        listOf(activeColor.copy(alpha = 0.78f), activeColor),
                    ),
                ),
        )
    }
}

/**
 * Discreet minimalist real-time FPS badge for players who enable it in Settings.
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
        shape = RoundedCornerShape(3.dp),
        color = VoidObsidian.copy(alpha = 0.72f),
        border = BorderStroke(0.7.dp, OxidizedIron.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(accent, RoundedCornerShape(50)),
            )
            Text(
                text = stringResource(R.string.hud_fps_format, fps),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                ),
                color = ClinicalBone.copy(alpha = 0.88f),
                maxLines = 1,
            )
            Text(
                text = "·",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MutedAsh.copy(alpha = 0.5f),
            )
            Text(
                text = stringResource(R.string.hud_ms_format, frameMs),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    letterSpacing = 0.3.sp,
                ),
                color = MutedAsh.copy(alpha = 0.78f),
                maxLines = 1,
            )
        }
    }
}
