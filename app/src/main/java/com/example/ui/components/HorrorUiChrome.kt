package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import com.example.ui.theme.FpsAmber
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.GlassSlate
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.OxidizedIron
import com.example.ui.theme.VoidObsidian

/**
 * Draws crisp tactical horror viewfinder corner brackets around a panel or frame.
 */
fun Modifier.horrorCornerBrackets(
    color: Color = ClinicalBone.copy(alpha = 0.28f),
    length: Dp = 10.dp,
    strokeWidth: Dp = 1.25.dp,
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
 * Shared frosted dark-slate glass container with vertical depth gradient, hairline border,
 * and optional tactical corner brackets for cohesive AAA survival-horror UI across screens.
 */
@Composable
fun HorrorGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    borderColor: Color = OxidizedIron.copy(alpha = 0.78f),
    bracketColor: Color? = null,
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
                .then(
                    if (bracketColor != null) Modifier.horrorCornerBrackets(color = bracketColor, length = 12.dp, strokeWidth = 1.5.dp, inset = 6.dp)
                    else Modifier,
                )
                .background(
                    Brush.verticalGradient(
                        listOf(
                            GlassSlate.copy(alpha = alpha),
                            VoidObsidian.copy(alpha = (alpha + 0.05f).coerceAtMost(0.98f)),
                        ),
                    ),
                )
                .drawBehind {
                    // Subtle top glass rim sheen
                    drawLine(
                        color = GlassHighlight,
                        start = Offset(12.dp.toPx(), 0.75.dp.toPx()),
                        end = Offset(size.width - 12.dp.toPx(), 0.75.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                },
            content = content,
        )
    }
}

/**
 * Compact real-time FPS & frame-time telemetry pill with color-coded health dot
 * (green >= 50 FPS, amber 30-49 FPS, red < 30 FPS).
 */
@Composable
fun FpsOverlayBadge(
    fps: Int,
    frameMs: Float,
    modifier: Modifier = Modifier,
) {
    val dotColor = when {
        fps >= 50 -> BioGreen
        fps >= 30 -> FpsAmber
        else -> BrightBlood
    }
    Surface(
        modifier = modifier.testTag("hud_fps_badge"),
        shape = RoundedCornerShape(8.dp),
        color = VoidObsidian.copy(alpha = 0.76f),
        border = BorderStroke(0.8.dp, dotColor.copy(alpha = 0.42f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor, CircleShape),
            )
            Text(
                text = stringResource(R.string.hud_fps_format, fps),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
                color = dotColor,
                maxLines = 1,
            )
            Text(
                text = "•",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MutedAsh.copy(alpha = 0.55f),
            )
            Text(
                text = stringResource(R.string.hud_ms_format, frameMs),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    letterSpacing = 0.4.sp,
                ),
                color = ClinicalBone.copy(alpha = 0.78f),
                maxLines = 1,
            )
        }
    }
}
