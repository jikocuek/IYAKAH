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
import com.example.ui.components.SegmentedTelemetryBar
import com.example.ui.components.horrorCornerBrackets
import com.example.ui.components.tacticalShape
import com.example.ui.theme.BioGreen
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.ClinicalBone
import com.example.ui.theme.CryoCyan
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.FpsAmber
import com.example.ui.theme.GlassSlate
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.OxidizedIron
import com.example.ui.theme.TungstenAmber
import com.example.ui.theme.VoidObsidian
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

        // Surgical tactical center reticle (crosshair micro-ticks + lock-on diamond over interactables)
        val targeted = hud.interactPrompt != null
        val retColor = when {
            hud.interactPrompt?.accentWarning == true -> EmergencyCrimson
            targeted -> CryoCyan
            else -> ClinicalBone.copy(alpha = 0.55f)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.align(Alignment.Center),
        ) {
            if (targeted) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .rotate(45f)
                        .border(1.6.dp, retColor),
                )
                Box(
                    modifier = Modifier
                        .size(3.5.dp)
                        .background(retColor),
                )
            } else {
                Canvas(modifier = Modifier.size(14.dp)) {
                    val cx = size.width * 0.5f; val cy = size.height * 0.5f
                    drawCircle(retColor, radius = 1.6.dp.toPx(), center = Offset(cx, cy))
                    drawLine(retColor.copy(alpha = 0.45f), Offset(0f, cy), Offset(3.dp.toPx(), cy), 1.dp.toPx())
                    drawLine(retColor.copy(alpha = 0.45f), Offset(size.width - 3.dp.toPx(), cy), Offset(size.width, cy), 1.dp.toPx())
                }
            }
        }

        // Top-left: Chamfered Mission Plate + Segmented Vitals/Stamina/Stealth bars
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .displayCutoutPadding()
                .padding(start = 14.dp, top = 8.dp)
                .widthIn(max = if (wideLandscape) 264.dp else 224.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            val objShape = tacticalShape(10.dp)
            Surface(
                onClick = { objectiveExpanded = !objectiveExpanded },
                shape = objShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, OxidizedIron.copy(alpha = 0.85f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("objective_tracker"),
            ) {
                Row(
                    modifier = Modifier
                        .clip(objShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(GlassSlate.copy(alpha = 0.86f), VoidObsidian.copy(alpha = 0.90f)),
                            ),
                        )
                        .horrorCornerBrackets(
                            color = CryoCyan.copy(alpha = 0.42f),
                            length = 7.dp,
                            strokeWidth = 1.2.dp,
                            inset = 3.dp,
                        )
                        .height(IntrinsicSize.Min),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.verticalGradient(listOf(CryoCyan, EmergencyCrimson.copy(alpha = 0.72f))),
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
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CryoCyan,
                                maxLines = 1,
                            )
                            Text(
                                text = "// ${hud.areaName.uppercase()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = MutedAsh,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                imageVector = if (objectiveExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = stringResource(R.string.cd_toggle_objective),
                                tint = CryoCyan,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = hud.missionTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                lineHeight = 17.sp,
                            ),
                            color = ClinicalBone,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (objectiveExpanded) {
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = hud.missionDirective,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp, lineHeight = 13.sp),
                                color = MutedAsh,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VitalsChip(hud = hud)
                StealthNoiseChip(stealth = hud.stealthLevel, noiseLevel = hud.noiseLevel)
            }

            // Segmented stamina bar (appears while consuming/regenerating)
            if (hud.stamina < 99f) {
                SegmentedTelemetryBar(
                    valueFraction = hud.stamina / 100f,
                    activeColor = if (hud.stamina < 25f) EmergencyCrimson else CryoCyan,
                    segments = 12,
                    height = 5.dp,
                    gap = 2.dp,
                    modifier = Modifier.width(152.dp),
                )
            }
        }

        // Top-center: Cryo-Tactical Compass Tape, danger alerts, active tape player & banners
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .displayCutoutPadding()
                .padding(top = 8.dp)
                .widthIn(max = if (wideLandscape) 276.dp else 214.dp),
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
                    color = CryoCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CryoCyan),
                    shape = tacticalShape(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.hud_hiding),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CryoCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            val dangerSpec = when {
                !hud.monsterActive -> null
                hud.monsterState == MonsterState.CHASE || hud.monsterState == MonsterState.ATTACK ->
                    stringResource(R.string.hud_danger_chase) to EmergencyCrimson
                hud.monsterState == MonsterState.SEARCH || hud.tension > 0.55f ->
                    stringResource(R.string.hud_danger_search) to EmergencyCrimson
                hud.monsterState == MonsterState.INVESTIGATE ->
                    stringResource(R.string.hud_danger_investigate) to TungstenAmber
                else -> null
            }
            AnimatedVisibility(visible = dangerSpec != null, enter = fadeIn(), exit = fadeOut()) {
                dangerSpec?.let { (text, tint) ->
                    Surface(
                        color = VoidObsidian.copy(alpha = 0.88f),
                        border = BorderStroke(1.2.dp, tint.copy(alpha = 0.90f)),
                        shape = tacticalShape(6.dp),
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.6.sp,
                            ),
                            color = tint,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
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
                        color = VoidObsidian.copy(alpha = 0.90f),
                        border = BorderStroke(1.2.dp, CryoCyan),
                        shape = tacticalShape(8.dp),
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = ChakraPetchFontFamily,
                                letterSpacing = 1.8.sp,
                            ),
                            color = CryoCyan,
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
                        border = BorderStroke(1.dp, OxidizedIron),
                        shape = tacticalShape(7.dp),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = ClinicalBone,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        // Top-right: Chamfered Utility Buttons + FPS Badge + Auto-Save Chip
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

        // Bottom-center: Chamfered Interact Prompt + Subtitles + tiny sector/time watermark
        val sideClearance = when {
            hud.isHiding -> 24.dp
            wideLandscape -> 200.dp
            else -> 162.dp
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(start = sideClearance, end = sideClearance, bottom = 10.dp),
        ) {
            AnimatedVisibility(visible = hud.interactPrompt != null, enter = fadeIn(), exit = fadeOut()) {
                hud.interactPrompt?.let { prompt ->
                    val accent = if (prompt.accentWarning) EmergencyCrimson else CryoCyan
                    val icon = when (prompt.kind) {
                        InteractTargetKind.DOOR -> Icons.Default.MeetingRoom
                        InteractTargetKind.HIDING -> Icons.Default.VisibilityOff
                        InteractTargetKind.GENERATOR_PANEL -> Icons.Default.Bolt
                        InteractTargetKind.REAGENT_STATION -> Icons.Default.Science
                        InteractTargetKind.EXIT_TERMINAL, InteractTargetKind.PICKUP -> Icons.Default.TouchApp
                    }
                    val interactPulse = rememberInfiniteTransition(label = "interact_pulse")
                    val borderAlpha by interactPulse.animateFloat(
                        initialValue = 0.56f,
                        targetValue = 1.0f,
                        animationSpec = infiniteRepeatable(tween(820, easing = LinearEasing), RepeatMode.Reverse),
                        label = "interact_border_alpha",
                    )
                    val promptShape = tacticalShape(10.dp)
                    Surface(
                        onClick = onInteract,
                        shape = promptShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.5.dp, accent.copy(alpha = borderAlpha)),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .widthIn(max = 360.dp)
                            .testTag("interact_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                            modifier = Modifier
                                .clip(promptShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(VoidObsidian.copy(alpha = 0.94f), GlassSlate.copy(alpha = 0.92f)),
                                    ),
                                )
                                .horrorCornerBrackets(
                                    color = accent.copy(alpha = 0.72f),
                                    length = 8.dp,
                                    strokeWidth = 1.4.dp,
                                    inset = 4.dp,
                                )
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = stringResource(R.string.cd_interact),
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = prompt.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    fontSize = 13.sp,
                                    letterSpacing = 1.2.sp,
                                ),
                                color = ClinicalBone,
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
                        color = VoidObsidian.copy(alpha = 0.88f),
                        border = BorderStroke(
                            1.dp,
                            if (hud.subtitleWarning) EmergencyCrimson else OxidizedIron.copy(alpha = 0.72f),
                        ),
                        shape = tacticalShape(8.dp),
                        modifier = Modifier.widthIn(max = 460.dp),
                    ) {
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (hud.subtitleWarning) EmergencyCrimson else ClinicalBone,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            // Ultra-subtle bodycam footer telemetry micro-tag
            Text(
                text = "REC // ${formatRunTime(hud.elapsedSeconds)} // ${hud.areaId.shortLabel}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 1.6.sp),
                color = CryoCyan.copy(alpha = 0.42f),
                maxLines = 1,
            )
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
        shape = tacticalShape(7.dp),
        color = VoidObsidian.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, OxidizedIron.copy(alpha = 0.80f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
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
                SegmentedTelemetryBar(
                    valueFraction = hpFraction,
                    activeColor = hpColor,
                    segments = 6,
                    height = 6.dp,
                    gap = 1.8.dp,
                    modifier = Modifier.width(42.dp),
                )
            }

            if (hud.hasFlashlight) {
                val batLow = hud.battery < 22f
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(
                        imageVector = if (batLow) Icons.Default.BatteryAlert else Icons.Default.BatteryFull,
                        contentDescription = null,
                        tint = if (batLow) EmergencyCrimson else CryoCyan,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(R.string.hud_battery_format, hud.battery.toInt()),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = if (batLow) EmergencyCrimson else ClinicalBone,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("hud_battery_text"),
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = stringResource(if (hud.powerRestored) R.string.hud_power_on else R.string.hud_power_off),
                tint = if (hud.powerRestored) TungstenAmber else MutedAsh.copy(alpha = 0.45f),
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

@Composable
private fun StealthNoiseChip(stealth: StealthLevel, noiseLevel: Float) {
    val (labelRes, icon, tint) = when (stealth) {
        StealthLevel.HIDDEN -> Triple(R.string.hud_stealth_hidden, Icons.Default.VisibilityOff, CryoCyan)
        StealthLevel.SILENT -> Triple(R.string.hud_stealth_silent, Icons.Default.VisibilityOff, BioGreen)
        StealthLevel.CAUTIOUS -> Triple(R.string.hud_stealth_cautious, Icons.Default.Visibility, TungstenAmber)
        StealthLevel.EXPOSED -> Triple(R.string.hud_stealth_exposed, Icons.Default.Visibility, TungstenAmber)
        StealthLevel.DETECTED -> Triple(R.string.hud_stealth_detected, Icons.Default.Visibility, EmergencyCrimson)
    }
    Surface(
        shape = tacticalShape(7.dp),
        color = VoidObsidian.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, tint.copy(alpha = if (stealth == StealthLevel.DETECTED) 0.95f else 0.55f)),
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
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 0.4.sp, fontWeight = FontWeight.Bold),
                color = tint,
                maxLines = 1,
                softWrap = false,
            )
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
                            .background(
                                if (lit) {
                                    if (idx == 2) EmergencyCrimson else CryoCyan
                                } else {
                                    OxidizedIron.copy(alpha = 0.45f)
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
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            letterSpacing = 0.5.sp,
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            shape = tacticalShape(7.dp),
            color = VoidObsidian.copy(alpha = 0.84f),
            border = BorderStroke(1.dp, CryoCyan.copy(alpha = 0.36f)),
            modifier = Modifier
                .width(if (compact) 160.dp else 212.dp)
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
                        val cColor = if (i == 0) EmergencyCrimson else ClinicalBone
                        val layout = textMeasurer.measure(cardinal, cardinalStyle.copy(color = cColor.copy(alpha = fade)))
                        drawText(
                            textLayoutResult = layout,
                            topLeft = Offset(x - layout.size.width * 0.5f, h - layout.size.height - 2.dp.toPx()),
                        )
                    } else {
                        val tickH = if (i % 3 == 0) 6.dp.toPx() else 3.5.dp.toPx()
                        drawLine(
                            color = CryoCyan.copy(alpha = fade * 0.45f),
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
                        listOf(CryoCyan.copy(alpha = if (offEdge) 0.35f else 0.65f), Color.Transparent),
                        center = Offset(ox, oy),
                        radius = dr * 2.5f,
                    ),
                    radius = dr * 2.5f,
                    center = Offset(ox, oy),
                )
                drawPath(diamond, color = if (offEdge) TungstenAmber else CryoCyan)

                // Edge vignettes
                val edgeFadeW = w * 0.16f
                drawRect(
                    brush = Brush.horizontalGradient(listOf(VoidObsidian.copy(alpha = 0.88f), Color.Transparent), 0f, edgeFadeW),
                    size = Size(edgeFadeW, h),
                )
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, VoidObsidian.copy(alpha = 0.88f)), w - edgeFadeW, w),
                    topLeft = Offset(w - edgeFadeW, 0f),
                    size = Size(edgeFadeW, h),
                )

                // Center heading caret
                val caret = Path().apply {
                    moveTo(cx, 5.dp.toPx())
                    lineTo(cx - 3.5.dp.toPx(), 1.dp.toPx())
                    lineTo(cx + 3.5.dp.toPx(), 1.dp.toPx())
                    close()
                }
                drawPath(caret, color = CryoCyan)
            }
        }

        if (objectiveDistanceMeters > 0) {
            Surface(
                shape = tacticalShape(6.dp),
                color = VoidObsidian.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, CryoCyan.copy(alpha = 0.65f)),
                modifier = Modifier.height(26.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp)) {
                    Text(
                        text = stringResource(R.string.hud_distance_format, objectiveDistanceMeters),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = CryoCyan,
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
        shape = tacticalShape(8.dp),
        color = VoidObsidian.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, TungstenAmber.copy(alpha = 0.82f)),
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
                tint = TungstenAmber,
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
                    color = ClinicalBone,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(OxidizedIron.copy(alpha = 0.45f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(TungstenAmber),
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
                    tint = ClinicalBone,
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
    val btnShape = tacticalShape(8.dp)
    Surface(
        onClick = onClick,
        shape = btnShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, OxidizedIron.copy(alpha = 0.85f)),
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
                        listOf(GlassSlate.copy(alpha = 0.88f), VoidObsidian.copy(alpha = 0.92f)),
                    ),
                )
                .drawBehind {
                    drawLine(
                        color = CryoCyan.copy(alpha = 0.55f),
                        start = Offset(6.dp.toPx(), 1.dp.toPx()),
                        end = Offset(size.width * 0.58f, 1.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                },
        ) {
            if (badgeCount > 0) {
                BadgedBox(
                    badge = {
                        Badge(
                            containerColor = CryoCyan,
                            contentColor = VoidObsidian,
                        ) {
                            Text("$badgeCount", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    },
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = ClinicalBone,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = ClinicalBone,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    letterSpacing = 0.6.sp,
                ),
                color = CryoCyan.copy(alpha = 0.90f),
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
        shape = tacticalShape(6.dp),
        color = VoidObsidian.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, CryoCyan.copy(alpha = 0.70f)),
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
                tint = CryoCyan,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = stringResource(R.string.hud_saving),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = CryoCyan,
            )
        }
    }
}
