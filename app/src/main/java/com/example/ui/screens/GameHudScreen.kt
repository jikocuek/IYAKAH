package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.HudSnapshot
import com.example.game.model.InteractTargetKind
import com.example.game.model.MonsterState
import com.example.game.model.StealthLevel
import com.example.ui.components.FirstPersonTouchControls
import com.example.ui.components.FpsOverlayBadge
import com.example.ui.components.horrorCornerBrackets
import com.example.ui.theme.BioGreen
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.FpsAmber
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.GlassSlate
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.VoidObsidian
import com.example.ui.theme.WarmFilament
import kotlin.math.PI
import kotlin.math.abs

@Composable
fun GameHudScreen(
    hud: HudSnapshot,
    subtitlesEnabled: Boolean,
    showCompass: Boolean,
    isSaving: Boolean,
    toastMessage: String?,
    onMove: (Float, Float) -> Unit,
    onLookDrag: (Float, Float) -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleBeam: () -> Unit,
    onToggleCrouch: () -> Unit,
    onSprintChanged: (Boolean) -> Unit,
    onQuickTurn: () -> Unit,
    onQuickHeal: () -> Unit,
    onQuickRecharge: () -> Unit,
    onInteract: () -> Unit,
    onStopTape: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenMap: () -> Unit,
    onPause: () -> Unit,
    showFps: Boolean = false,
    fps: Int = 60,
    frameMs: Float = 16.7f,
    modifier: Modifier = Modifier,
) {
    var objectiveExpanded by remember { mutableStateOf(true) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wideLandscape = maxWidth >= 760.dp

        // Touch-look, virtual joystick, and right-hand FPS buttons sit behind HUD overlays
        FirstPersonTouchControls(
            hasFlashlight = hud.hasFlashlight,
            flashlightOn = hud.flashlightOn,
            flashlightFocused = hud.flashlightFocused,
            crouching = hud.crouching,
            sprinting = hud.sprinting,
            isHiding = hud.isHiding,
            health = hud.health,
            battery = hud.battery,
            medkitCount = hud.medkitCount,
            batteryCount = hud.batteryCount,
            onMove = onMove,
            onLookDrag = onLookDrag,
            onToggleFlashlight = onToggleFlashlight,
            onToggleBeam = onToggleBeam,
            onToggleCrouch = onToggleCrouch,
            onSprintChanged = onSprintChanged,
            onQuickTurn = onQuickTurn,
            onQuickHeal = onQuickHeal,
            onQuickRecharge = onQuickRecharge,
        )

        // Subtle center reticle (expands into rotated tungsten diamond over interactables)
        val targeted = hud.interactPrompt != null
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(if (targeted) 12.dp else 4.5.dp)
                .rotate(if (targeted) 45f else 0f)
                .then(
                    if (targeted) {
                        val ringColor = if (hud.interactPrompt?.accentWarning == true) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                        Modifier.border(1.5.dp, ringColor)
                    } else {
                        Modifier.background(Color.White.copy(alpha = 0.50f), CircleShape)
                    },
                ),
        )

        // Top-left: Collapsible objective card + compact vitals & stealth/noise indicators
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .displayCutoutPadding()
                .padding(start = 14.dp, top = 8.dp)
                .widthIn(max = if (wideLandscape) 256.dp else 218.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            val objShape = RoundedCornerShape(10.dp)
            Surface(
                onClick = { objectiveExpanded = !objectiveExpanded },
                shape = objShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.78f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("objective_tracker"),
            ) {
                Row(
                    modifier = Modifier
                        .clip(objShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(GlassSlate.copy(alpha = 0.84f), VoidObsidian.copy(alpha = 0.88f)),
                            ),
                        )
                        .horrorCornerBrackets(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            length = 7.dp,
                            strokeWidth = 1.dp,
                            inset = 3.dp,
                        )
                        .height(IntrinsicSize.Min),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.verticalGradient(
                                    listOf(WarmFilament, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.hud_mission_format, hud.missionIndex),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                            Text(
                                text = "• ${hud.areaName.uppercase()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.tertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                imageVector = if (objectiveExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = stringResource(R.string.cd_toggle_objective),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = hud.missionTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp, lineHeight = 17.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (objectiveExpanded) {
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = hud.missionDirective,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 13.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Vitals chip + Stealth/Noise chip
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VitalsChip(hud = hud)
                StealthNoiseChip(stealth = hud.stealthLevel, noiseLevel = hud.noiseLevel)
            }

            // Slim stamina bar (only visible while regenerating/consuming)
            if (hud.stamina < 99f) {
                Box(
                    modifier = Modifier
                        .width(134.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(VoidObsidian.copy(alpha = 0.65f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((hud.stamina / 100f).coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, WarmFilament))),
                    )
                }
            }
        }

        // Top-center: Mini-compass, hiding/danger status, active audio tape mini-player, banners, toast
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .displayCutoutPadding()
                .padding(top = 8.dp)
                .widthIn(max = if (wideLandscape) 268.dp else 210.dp),
        ) {
            if (showCompass && !hud.isHiding) {
                MiniCompassBar(
                    playerYaw = hud.playerYaw,
                    objectiveBearingRad = hud.objectiveBearingRad,
                    objectiveDistanceMeters = hud.objectiveDistanceMeters,
                    compact = !wideLandscape,
                )
            }

            AnimatedVisibility(visible = hud.isHiding, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                    shape = RoundedCornerShape(9.dp),
                ) {
                    Text(
                        text = stringResource(R.string.hud_hiding),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            val dangerSpec = when {
                !hud.monsterActive -> null
                hud.monsterState == MonsterState.CHASE || hud.monsterState == MonsterState.ATTACK ->
                    stringResource(R.string.hud_danger_chase) to MaterialTheme.colorScheme.error
                hud.monsterState == MonsterState.SEARCH || hud.tension > 0.55f ->
                    stringResource(R.string.hud_danger_search) to MaterialTheme.colorScheme.error
                hud.monsterState == MonsterState.INVESTIGATE ->
                    stringResource(R.string.hud_danger_investigate) to MaterialTheme.colorScheme.primary
                else -> null
            }
            AnimatedVisibility(visible = dangerSpec != null, enter = fadeIn(), exit = fadeOut()) {
                dangerSpec?.let { (text, tint) ->
                    Surface(
                        color = GlassSlate.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, tint.copy(alpha = 0.82f)),
                        shape = RoundedCornerShape(9.dp),
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.5.sp),
                            color = tint,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = hud.activeTapeTitle != null, enter = fadeIn(), exit = fadeOut()) {
                hud.activeTapeTitle?.let { title ->
                    ActiveTapeMiniPlayer(
                        title = title,
                        progress = hud.activeTapeProgress,
                        onStop = onStopTape,
                    )
                }
            }

            AnimatedVisibility(visible = hud.objectiveBanner != null, enter = fadeIn(), exit = fadeOut()) {
                hud.objectiveBanner?.let { banner ->
                    Surface(
                        color = GlassSlate.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = toastMessage != null, enter = fadeIn(), exit = fadeOut()) {
                toastMessage?.let { msg ->
                    Surface(
                        color = GlassSlate.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.72f)),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        // Top-right: Utility buttons (TAS, PETA, JEDA) + pulsing auto-save indicator below
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .displayCutoutPadding()
                .padding(end = 14.dp, top = 8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudUtilityButton(
                    icon = Icons.Default.Backpack,
                    label = stringResource(R.string.hud_btn_inv),
                    contentDescription = stringResource(R.string.cd_inventory),
                    badgeCount = hud.inventoryCount,
                    onClick = onOpenInventory,
                    testTag = "hud_inventory_button",
                )
                HudUtilityButton(
                    icon = Icons.Default.Map,
                    label = stringResource(R.string.hud_btn_map),
                    contentDescription = stringResource(R.string.cd_map),
                    onClick = onOpenMap,
                    testTag = "hud_map_button",
                )
                HudUtilityButton(
                    icon = Icons.Default.Pause,
                    label = stringResource(R.string.hud_btn_pause),
                    contentDescription = stringResource(R.string.cd_pause),
                    onClick = onPause,
                    testTag = "hud_pause_button",
                )
            }

            if (showFps) {
                FpsOverlayBadge(fps = fps, frameMs = frameMs)
            }

            AnimatedVisibility(visible = isSaving, enter = fadeIn(), exit = fadeOut()) {
                SavingPulseChip()
            }
        }

        // Bottom-center: Contextual Interact Pill stacked cleanly above Subtitles (zero overlap)
        val sideClearance = when {
            hud.isHiding -> 24.dp
            wideLandscape -> 196.dp
            else -> 158.dp
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(start = sideClearance, end = sideClearance, bottom = 12.dp),
        ) {
            AnimatedVisibility(visible = hud.interactPrompt != null, enter = fadeIn(), exit = fadeOut()) {
                hud.interactPrompt?.let { prompt ->
                    val accent = if (prompt.accentWarning) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                    val icon = when (prompt.kind) {
                        InteractTargetKind.DOOR -> Icons.Default.MeetingRoom
                        InteractTargetKind.HIDING -> Icons.Default.VisibilityOff
                        InteractTargetKind.GENERATOR_PANEL -> Icons.Default.Bolt
                        InteractTargetKind.REAGENT_STATION -> Icons.Default.Science
                        InteractTargetKind.EXIT_TERMINAL, InteractTargetKind.PICKUP -> Icons.Default.TouchApp
                    }
                    val interactPulse = rememberInfiniteTransition(label = "interact_pulse")
                    val borderAlpha by interactPulse.animateFloat(
                        initialValue = 0.58f,
                        targetValue = 1.0f,
                        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
                        label = "interact_border_alpha",
                    )
                    val promptShape = RoundedCornerShape(12.dp)
                    Surface(
                        onClick = onInteract,
                        shape = promptShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.4.dp, accent.copy(alpha = borderAlpha)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .widthIn(max = 360.dp)
                            .testTag("interact_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(promptShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(GlassSlate.copy(alpha = 0.92f), VoidObsidian.copy(alpha = 0.94f)),
                                    ),
                                )
                                .horrorCornerBrackets(
                                    color = accent.copy(alpha = 0.58f),
                                    length = 8.dp,
                                    strokeWidth = 1.2.dp,
                                    inset = 4.dp,
                                )
                                .padding(horizontal = 17.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = stringResource(R.string.cd_interact),
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = prompt.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp, letterSpacing = 1.sp),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = subtitlesEnabled && !hud.subtitle.isNullOrBlank(),
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                hud.subtitle?.let { line ->
                    Surface(
                        color = GlassSlate.copy(alpha = 0.88f),
                        border = BorderStroke(
                            1.dp,
                            if (hud.subtitleWarning) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.62f),
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.widthIn(max = 460.dp),
                    ) {
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (hud.subtitleWarning) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VitalsChip(hud: HudSnapshot) {
    val hpFraction by animateFloatAsState(
        targetValue = (hud.health / 100f).coerceIn(0f, 1f),
        animationSpec = tween(240),
        label = "hp_bar_frac",
    )
    val hpColor = when {
        hud.health >= 60f -> BioGreen
        hud.health >= 35f -> FpsAmber
        else -> EmergencyCrimson
    }
    val heartScale = if (hud.health < 45f) {
        val beat = rememberInfiniteTransition(label = "hp_beat")
        beat.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.24f,
            animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
            label = "hp_beat_scale",
        ).value
    } else 1.0f

    Surface(
        shape = RoundedCornerShape(9.dp),
        color = GlassSlate.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.62f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = stringResource(R.string.hud_health),
                    tint = hpColor,
                    modifier = Modifier
                        .size(12.dp)
                        .scale(heartScale),
                )
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(hpFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(hpColor),
                    )
                }
            }

            if (hud.hasFlashlight) {
                val batLow = hud.battery < 22f
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(
                        imageVector = if (batLow) Icons.Default.BatteryAlert else Icons.Default.BatteryFull,
                        contentDescription = null,
                        tint = if (batLow) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(R.string.hud_battery_format, hud.battery.toInt()),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = if (batLow) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("hud_battery_text"),
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = stringResource(if (hud.powerRestored) R.string.hud_power_on else R.string.hud_power_off),
                tint = if (hud.powerRestored) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

@Composable
private fun StealthNoiseChip(stealth: StealthLevel, noiseLevel: Float) {
    val (labelRes, icon, tint) = when (stealth) {
        StealthLevel.HIDDEN -> Triple(R.string.hud_stealth_hidden, Icons.Default.VisibilityOff, MaterialTheme.colorScheme.tertiary)
        StealthLevel.SILENT -> Triple(R.string.hud_stealth_silent, Icons.Default.VisibilityOff, BioGreen)
        StealthLevel.CAUTIOUS -> Triple(R.string.hud_stealth_cautious, Icons.Default.Visibility, MaterialTheme.colorScheme.primary)
        StealthLevel.EXPOSED -> Triple(R.string.hud_stealth_exposed, Icons.Default.Visibility, WarmFilament)
        StealthLevel.DETECTED -> Triple(R.string.hud_stealth_detected, Icons.Default.Visibility, MaterialTheme.colorScheme.error)
    }
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = GlassSlate.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, tint.copy(alpha = if (stealth == StealthLevel.DETECTED) 0.92f else 0.52f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(labelRes),
                tint = tint,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 0.4.sp),
                color = tint,
                maxLines = 1,
                softWrap = false,
            )
            // 3-bar mini noise gauge
            val n = noiseLevel.coerceIn(0f, 1f)
            Row(
                horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(10.dp),
            ) {
                val thresholds = listOf(0.18f, 0.50f, 0.78f)
                val heights = listOf(4.dp, 7.dp, 10.dp)
                thresholds.forEachIndexed { idx, th ->
                    val lit = n >= th
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(heights[idx])
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(
                                if (lit) {
                                    if (idx == 2) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                },
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniCompassBar(
    playerYaw: Float,
    objectiveBearingRad: Float,
    objectiveDistanceMeters: Int,
    compact: Boolean,
) {
    val labelN = stringResource(R.string.hud_compass_n)
    val labelE = stringResource(R.string.hud_compass_e)
    val labelS = stringResource(R.string.hud_compass_s)
    val labelW = stringResource(R.string.hud_compass_w)
    val textMeasurer = rememberTextMeasurer()
    val cardinalStyle = remember {
        TextStyle(
            fontFamily = IbmPlexMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            letterSpacing = 0.5.sp,
        )
    }
    val tickColor = MaterialTheme.colorScheme.outlineVariant
    val boneColor = MaterialTheme.colorScheme.onSurface
    val accentColor = MaterialTheme.colorScheme.primary
    val northColor = MaterialTheme.colorScheme.secondary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = GlassSlate.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.66f)),
            modifier = Modifier
                .width(if (compact) 156.dp else 208.dp)
                .height(26.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val halfW = w * 0.46f
                val halfFov = 1.05f
                val step = (PI / 12.0).toFloat()

                for (i in 0 until 24) {
                    val angle = i * step
                    val rel = wrapCompassAngle(angle - playerYaw)
                    if (abs(rel) > halfFov) continue
                    val x = cx + (rel / halfFov) * halfW
                    val fade = (1f - (abs(rel) / halfFov) * 0.65f).coerceIn(0.25f, 1f)
                    val cardinal = when (i) {
                        0 -> labelN
                        6 -> labelE
                        12 -> labelS
                        18 -> labelW
                        else -> null
                    }
                    if (cardinal != null) {
                        val cColor = if (i == 0) northColor else boneColor
                        val layout = textMeasurer.measure(cardinal, cardinalStyle.copy(color = cColor.copy(alpha = fade)))
                        drawText(
                            textLayoutResult = layout,
                            topLeft = Offset(x - layout.size.width * 0.5f, h - layout.size.height - 2.dp.toPx()),
                        )
                    } else {
                        val tickH = if (i % 3 == 0) 6.dp.toPx() else 3.5.dp.toPx()
                        drawLine(
                            color = tickColor.copy(alpha = fade * 0.8f),
                            start = Offset(x, h - tickH - 2.dp.toPx()),
                            end = Offset(x, h - 2.dp.toPx()),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                }

                // Objective bearing diamond
                val edgePad = 8.dp.toPx()
                val clamped = objectiveBearingRad.coerceIn(-halfFov, halfFov)
                val ox = cx + (clamped / halfFov) * (halfW - edgePad)
                val oy = 8.dp.toPx()
                val dr = 4.dp.toPx()
                val offEdge = abs(objectiveBearingRad) > halfFov
                val diamond = Path().apply {
                    moveTo(ox, oy - dr)
                    lineTo(ox + dr, oy)
                    lineTo(ox, oy + dr)
                    lineTo(ox - dr, oy)
                    close()
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accentColor.copy(alpha = if (offEdge) 0.32f else 0.55f), Color.Transparent),
                        center = Offset(ox, oy),
                        radius = dr * 2.5f,
                    ),
                    radius = dr * 2.5f,
                    center = Offset(ox, oy),
                )
                drawPath(diamond, color = accentColor.copy(alpha = if (offEdge) 0.7f else 1f))

                // Soft horizontal fade-out vignette on compass left/right edges
                val edgeFadeW = w * 0.16f
                drawRect(
                    brush = Brush.horizontalGradient(listOf(VoidObsidian.copy(alpha = 0.85f), Color.Transparent), 0f, edgeFadeW),
                    size = Size(edgeFadeW, h),
                )
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, VoidObsidian.copy(alpha = 0.85f)), w - edgeFadeW, w),
                    topLeft = Offset(w - edgeFadeW, 0f),
                    size = Size(edgeFadeW, h),
                )

                // Center heading caret at top
                val caret = Path().apply {
                    moveTo(cx, 5.dp.toPx())
                    lineTo(cx - 3.5.dp.toPx(), 1.dp.toPx())
                    lineTo(cx + 3.5.dp.toPx(), 1.dp.toPx())
                    close()
                }
                drawPath(caret, color = boneColor.copy(alpha = 0.85f))
            }
        }

        if (objectiveDistanceMeters > 0) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = GlassSlate.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                modifier = Modifier.height(26.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                    Text(
                        text = stringResource(R.string.hud_distance_format, objectiveDistanceMeters),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

private fun wrapCompassAngle(rad: Float): Float {
    var a = rad
    val twoPi = (PI * 2.0).toFloat()
    val pi = PI.toFloat()
    while (a > pi) a -= twoPi
    while (a < -pi) a += twoPi
    return a
}

@Composable
private fun ActiveTapeMiniPlayer(
    title: String,
    progress: Float,
    onStop: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = GlassSlate.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.78f)),
        modifier = Modifier
            .widthIn(min = 190.dp, max = 256.dp)
            .testTag("active_tape_player"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp),
        ) {
            Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = stringResource(R.string.hud_tape_playing),
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(7.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.tertiary),
                    )
                }
            }
            IconButton(
                onClick = onStop,
                modifier = Modifier.testTag("stop_tape_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = stringResource(R.string.cd_stop_tape),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun HudUtilityButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    badgeCount: Int = 0,
) {
    val btnShape = RoundedCornerShape(10.dp)
    Surface(
        onClick = onClick,
        shape = btnShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.74f)),
        modifier = Modifier
            .size(width = 50.dp, height = 48.dp)
            .testTag(testTag),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(btnShape)
                .background(
                    Brush.verticalGradient(
                        listOf(GlassSlate.copy(alpha = 0.84f), VoidObsidian.copy(alpha = 0.88f)),
                    ),
                )
                .drawBehind {
                    drawLine(
                        color = GlassHighlight,
                        start = Offset(8.dp.toPx(), 0.75.dp.toPx()),
                        end = Offset(size.width - 8.dp.toPx(), 0.75.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                },
        ) {
            if (badgeCount > 0) {
                BadgedBox(
                    badge = {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) {
                            Text("$badgeCount", fontSize = 8.sp)
                        }
                    },
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 9.sp, letterSpacing = 0.4.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SavingPulseChip() {
    val pulse = rememberInfiniteTransition(label = "saving_pulse")
    val alpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Reverse),
        label = "saving_alpha",
    )
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = GlassSlate.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
        modifier = Modifier
            .alpha(alpha)
            .testTag("hud_saving_indicator"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Save,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = stringResource(R.string.hud_saving),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}
