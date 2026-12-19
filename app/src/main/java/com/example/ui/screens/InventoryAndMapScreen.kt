package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.AreaId
import com.example.game.model.HospitalLore
import com.example.game.model.HudSnapshot
import com.example.game.model.ItemCategory
import com.example.game.model.ItemDef
import com.example.game.model.ItemIds
import com.example.game.model.MissionDef
import com.example.game.model.TileType
import com.example.game.world.HospitalMap
import com.example.ui.components.HorrorGlassPanel
import com.example.ui.components.RealisticItemArt
import com.example.ui.components.tacticalShape
import com.example.ui.theme.BioGreen
import com.example.ui.theme.CryoCyan
import com.example.ui.theme.GlassSlate
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VoidObsidian
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun InventoryOverlay(
    hud: HudSnapshot,
    onUseItem: (String) -> Unit,
    onClose: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedItemId by remember { mutableStateOf<String?>(null) }

    val (gearCount, docCount, tapeCount) = remember(hud.inventory) {
        var g = 0
        var d = 0
        var t = 0
        for ((id, qty) in hud.inventory) {
            if (qty <= 0) continue
            when (HospitalLore.items[id]?.category) {
                ItemCategory.GEAR, ItemCategory.KEY, ItemCategory.CONSUMABLE, ItemCategory.QUEST -> g += qty
                ItemCategory.DOCUMENT -> d += 1
                ItemCategory.TAPE -> t += 1
                null -> Unit
            }
        }
        Triple(g, d, t)
    }

    val entries: List<Pair<ItemDef, Int>> = remember(hud.inventory, selectedTab) {
        hud.inventory.entries.mapNotNull { (id, qty) ->
            val def = HospitalLore.items[id] ?: return@mapNotNull null
            val match = when (selectedTab) {
                0 -> def.category in listOf(ItemCategory.GEAR, ItemCategory.KEY, ItemCategory.CONSUMABLE, ItemCategory.QUEST)
                1 -> def.category == ItemCategory.DOCUMENT
                else -> def.category == ItemCategory.TAPE
            }
            if (match && qty > 0) def to qty else null
        }.sortedBy { it.first.name }
    }

    val selectedDef = selectedItemId?.let { HospitalLore.items[it] }
        ?.takeIf { def -> entries.any { it.first.id == def.id } }
        ?: entries.firstOrNull()?.first

    OverlayBackdrop(onDismiss = onClose) {
        HorrorGlassPanel(
            shape = tacticalShape(12.dp),
            bracketColor = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 780.dp)
                .fillMaxHeight(0.92f)
                .testTag("inventory_modal"),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                OverlayHeader(title = stringResource(R.string.inventory_title), onClose = onClose)
                Spacer(Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    val tabs = listOf(
                        stringResource(R.string.inventory_tab_items, gearCount),
                        stringResource(R.string.inventory_tab_docs, docCount),
                        stringResource(R.string.inventory_tab_tapes, tapeCount),
                    )
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            onClick = { selectedTab = idx; selectedItemId = null },
                            shape = tacticalShape(8.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else GlassSlate.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.72f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("inv_tab_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(8.dp))

                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val wide = maxWidth >= 440.dp
                    if (entries.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.size(36.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            val emptyText = when (selectedTab) {
                                0 -> stringResource(R.string.inventory_empty_items)
                                1 -> stringResource(R.string.inventory_empty_docs)
                                else -> stringResource(R.string.inventory_empty_tapes)
                            }
                            Text(emptyText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else if (wide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                            InventoryList(entries, selectedDef?.id, { selectedItemId = it }, Modifier.weight(0.95f).fillMaxHeight())
                            InspectPanel(selectedDef, hud, onUseItem, Modifier.weight(1.15f).fillMaxHeight())
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                            InventoryList(entries, selectedDef?.id, { selectedItemId = it }, Modifier.weight(1f).fillMaxWidth())
                            InspectPanel(selectedDef, hud, onUseItem, Modifier.weight(1f).fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryList(
    entries: List<Pair<ItemDef, Int>>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier) {
        items(entries, key = { it.first.id }) { (def, qty) ->
            val selected = def.id == selectedId
            Surface(
                onClick = { onSelect(def.id) },
                shape = tacticalShape(9.dp),
                color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else GlassSlate.copy(alpha = 0.65f),
                border = BorderStroke(1.1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("inv_item_${def.id}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(tacticalShape(7.dp))
                            .background(VoidObsidian.copy(alpha = 0.72f))
                            .border(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                tacticalShape(7.dp),
                            ),
                    ) {
                        RealisticItemArt(
                            itemId = def.id,
                            category = def.category,
                            showStage = false,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = def.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (qty > 1) {
                        Text(
                            text = "x$qty",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectPanel(
    def: ItemDef?,
    hud: HudSnapshot,
    onUseItem: (String) -> Unit,
    modifier: Modifier,
) {
    Surface(
        shape = tacticalShape(12.dp),
        color = VoidObsidian.copy(alpha = 0.68f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.68f)),
        modifier = modifier,
    ) {
        if (def == null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(18.dp)) {
                Text(stringResource(R.string.inventory_select_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(iconForItem(def), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(categoryLabelRes(def.category)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                        Text(
                            text = def.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Spacer(Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RealisticItemArt(
                        itemId = def.id,
                        category = def.category,
                        showStage = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(tacticalShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), tacticalShape(8.dp)),
                    )
                    Text(def.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if ((def.id == ItemIds.FLASHLIGHT || def.id == ItemIds.BATTERY) && hud.hasFlashlight) {
                        Text(
                            text = stringResource(R.string.inventory_charge_format, hud.battery.toInt()),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (def.id == ItemIds.MEDKIT) {
                        Text(
                            text = stringResource(R.string.inventory_health_format, hud.health.toInt()),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hud.health < 50f) MaterialTheme.colorScheme.secondary else BioGreen,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                val actionLabel = when (def.category) {
                    ItemCategory.CONSUMABLE -> stringResource(R.string.action_use)
                    ItemCategory.DOCUMENT -> stringResource(R.string.action_read)
                    ItemCategory.TAPE -> stringResource(R.string.action_play_tape)
                    else -> null
                }
                if (actionLabel != null) {
                    Button(
                        onClick = { onUseItem(def.id) },
                        shape = tacticalShape(9.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("inv_use_button"),
                    ) {
                        Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                    }
                } else if (def.category == ItemCategory.KEY || def.category == ItemCategory.QUEST) {
                    Text(
                        text = stringResource(R.string.inventory_auto_use_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
    }
}

private fun categoryLabelRes(category: ItemCategory): Int = when (category) {
    ItemCategory.GEAR -> R.string.inventory_cat_gear
    ItemCategory.KEY -> R.string.inventory_cat_key
    ItemCategory.CONSUMABLE -> R.string.inventory_cat_consumable
    ItemCategory.QUEST -> R.string.inventory_cat_quest
    ItemCategory.DOCUMENT -> R.string.inventory_cat_document
    ItemCategory.TAPE -> R.string.inventory_cat_tape
}

private fun iconForItem(def: ItemDef): ImageVector = when (def.id) {
    ItemIds.FLASHLIGHT -> Icons.Default.FlashlightOn
    ItemIds.BATTERY -> Icons.Default.BatteryChargingFull
    ItemIds.MEDKIT -> Icons.Default.MedicalServices
    ItemIds.LAB_KEYCARD -> Icons.Default.Badge
    ItemIds.BLACKBOX_DRIVE -> Icons.Default.Usb
    else -> when (def.category) {
        ItemCategory.KEY -> Icons.Default.Key
        ItemCategory.DOCUMENT -> Icons.Default.Description
        ItemCategory.TAPE -> Icons.Default.GraphicEq
        else -> Icons.Default.Inventory2
    }
}

@Composable
fun HospitalMapOverlay(
    map: HospitalMap,
    hud: HudSnapshot,
    mission: MissionDef,
    onClose: () -> Unit,
) {
    val visitedColor = Color(0xFF2F2B26)
    val unvisitedColor = Color(0xFF171615)
    val wallEdgeVisited = Color(0xFFB5ABA0)
    val wallEdgeUnvisited = Color(0xFF47423C)
    val lockedColor = MaterialTheme.colorScheme.secondary
    val unlockedColor = BioGreen
    val playerColor = MaterialTheme.colorScheme.onBackground
    val goalColor = MaterialTheme.colorScheme.secondary
    val labelColor = MaterialTheme.colorScheme.onSurface
    val compassColor = MaterialTheme.colorScheme.onSurfaceVariant

    val textMeasurer = rememberTextMeasurer()
    val roomLabelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 7.5.sp,
            letterSpacing = 0.4.sp,
        )
    }
    val compassLabelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.8.sp,
        )
    }

    val areaCentroids: Map<AreaId, Pair<Float, Float>> = remember(map) {
        val sums = mutableMapOf<AreaId, Triple<Float, Float, Int>>()
        for (z in 0 until HospitalMap.ROWS) {
            for (x in 0 until HospitalMap.COLS) {
                if (map.getTile(x, z) != TileType.FLOOR) continue
                val area = map.getAreaAtCell(x, z)
                val prev = sums[area]
                sums[area] = if (prev == null) Triple(x + 0.5f, z + 0.5f, 1)
                else Triple(prev.first + x + 0.5f, prev.second + z + 0.5f, prev.third + 1)
            }
        }
        sums.mapValues { (_, v) -> (v.first / v.third) to (v.second / v.third) }
    }

    val mapAspect = HospitalMap.COLS.toFloat() / HospitalMap.ROWS.toFloat()
    val beaconAnim = rememberInfiniteTransition(label = "map_beacon")
    val goalPulse by beaconAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "goal_pulse",
    )

    fun isWalkableRoomCell(x: Int, z: Int): Boolean {
        if (x < 0 || z < 0 || x >= HospitalMap.COLS || z >= HospitalMap.ROWS) return false
        val t = map.getTile(x, z)
        return t == TileType.FLOOR || t == TileType.DOOR || t == TileType.GLASS
    }

    OverlayBackdrop(onDismiss = onClose) {
        HorrorGlassPanel(
            shape = tacticalShape(12.dp),
            bracketColor = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 800.dp)
                .fillMaxHeight(0.92f)
                .testTag("map_modal"),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                OverlayHeader(title = stringResource(R.string.map_title), onClose = onClose)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                Spacer(Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    // Left pane: clean architectural evacuation blueprint
                    BoxWithConstraints(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1.38f)
                            .fillMaxHeight(),
                    ) {
                        val availAspect = if (maxHeight > 0.dp) maxWidth / maxHeight else mapAspect
                        val fitModifier = if (availAspect > mapAspect) {
                            Modifier.fillMaxHeight().aspectRatio(mapAspect)
                        } else {
                            Modifier.fillMaxWidth().aspectRatio(mapAspect)
                        }
                        Surface(
                            color = Color(0xFF0E0D0C),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                            shape = tacticalShape(8.dp),
                            modifier = fitModifier,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                                val cellPx = minOf(size.width / HospitalMap.COLS, size.height / HospitalMap.ROWS)
                                val ox = (size.width - cellPx * HospitalMap.COLS) * 0.5f
                                val oz = (size.height - cellPx * HospitalMap.ROWS) * 0.5f

                                // Subtle blueprint crosshair grid behind floor plan
                                val gridStep = cellPx * 4f
                                val gridCol = Color.White.copy(alpha = 0.035f)
                                var gxLine = ox
                                while (gxLine <= ox + HospitalMap.COLS * cellPx + 0.5f) {
                                    drawLine(gridCol, Offset(gxLine, oz), Offset(gxLine, oz + HospitalMap.ROWS * cellPx), strokeWidth = 0.7f)
                                    gxLine += gridStep
                                }
                                var gzLine = oz
                                while (gzLine <= oz + HospitalMap.ROWS * cellPx + 0.5f) {
                                    drawLine(gridCol, Offset(ox, gzLine), Offset(ox + HospitalMap.COLS * cellPx, gzLine), strokeWidth = 0.7f)
                                    gzLine += gridStep
                                }

                                // 1. Fill walkable floors, glass partitions, and door thresholds
                                for (z in 0 until HospitalMap.ROWS) {
                                    for (x in 0 until HospitalMap.COLS) {
                                        val t = map.getTile(x, z)
                                        val area = map.getAreaAtCell(x, z)
                                        val visited = area in hud.visitedAreas
                                        val tl = Offset(ox + x * cellPx, oz + z * cellPx)
                                        val sz = Size(cellPx + 0.6f, cellPx + 0.6f)
                                        when (t) {
                                            TileType.FLOOR -> drawRect(if (visited) visitedColor else unvisitedColor, tl, sz)
                                            TileType.GLASS -> {
                                                drawRect(Color(0xFF1F2B2E).copy(alpha = if (visited) 0.8f else 0.35f), tl, sz)
                                            }
                                            TileType.DOOR -> {
                                                drawRect(if (visited) visitedColor else unvisitedColor, tl, sz)
                                                val door = map.doorsByCell[x to z]
                                                val isUnlocked = door != null && door.id in hud.unlockedDoors
                                                val verticalDoor = isWalkableRoomCell(x - 1, z) && isWalkableRoomCell(x + 1, z)
                                                val barCol = if (isUnlocked) unlockedColor.copy(alpha = 0.85f) else lockedColor.copy(alpha = 0.95f)
                                                val barStroke = (if (isUnlocked) 1.5.dp else 2.6.dp).toPx()
                                                if (verticalDoor) {
                                                    val mx = tl.x + cellPx * 0.5f
                                                    drawLine(barCol, Offset(mx, tl.y + cellPx * 0.1f), Offset(mx, tl.y + cellPx * 0.9f), strokeWidth = barStroke)
                                                } else {
                                                    val mz = tl.y + cellPx * 0.5f
                                                    drawLine(barCol, Offset(tl.x + cellPx * 0.1f, mz), Offset(tl.x + cellPx * 0.9f, mz), strokeWidth = barStroke)
                                                }
                                            }
                                            else -> Unit
                                        }
                                    }
                                }

                                // 2. Contiguous architectural wall boundary lines strictly along room edges
                                val visitedStroke = 1.6.dp.toPx()
                                val unvisitedStroke = 1.0.dp.toPx()
                                for (z in 0 until HospitalMap.ROWS) {
                                    for (x in 0 until HospitalMap.COLS) {
                                        if (!isWalkableRoomCell(x, z)) continue
                                        val visited = map.getAreaAtCell(x, z) in hud.visitedAreas
                                        val edgeCol = if (visited) wallEdgeVisited else wallEdgeUnvisited
                                        val sw = if (visited) visitedStroke else unvisitedStroke
                                        val x0 = ox + x * cellPx
                                        val z0 = oz + z * cellPx
                                        val x1 = x0 + cellPx
                                        val z1 = z0 + cellPx
                                        if (!isWalkableRoomCell(x, z - 1)) drawLine(edgeCol, Offset(x0, z0), Offset(x1, z0), strokeWidth = sw)
                                        if (!isWalkableRoomCell(x, z + 1)) drawLine(edgeCol, Offset(x0, z1), Offset(x1, z1), strokeWidth = sw)
                                        if (!isWalkableRoomCell(x - 1, z)) drawLine(edgeCol, Offset(x0, z0), Offset(x0, z1), strokeWidth = sw)
                                        if (!isWalkableRoomCell(x + 1, z)) drawLine(edgeCol, Offset(x1, z0), Offset(x1, z1), strokeWidth = sw)
                                    }
                                }

                                // 3. Subtle room short-labels with dark backing for crisp legibility
                                if (cellPx >= 6.5f) {
                                    for ((area, centroid) in areaCentroids) {
                                        val visited = area in hud.visitedAreas
                                        val alpha = if (visited) 0.86f else 0.34f
                                        val layout = textMeasurer.measure(
                                            area.shortLabel,
                                            roomLabelStyle.copy(color = labelColor.copy(alpha = alpha)),
                                        )
                                        val lx = ox + centroid.first * cellPx - layout.size.width * 0.5f
                                        val lz = oz + centroid.second * cellPx - layout.size.height * 0.5f
                                        drawRect(
                                            color = Color(0xFF0E0D0C).copy(alpha = if (visited) 0.62f else 0.25f),
                                            topLeft = Offset(lx - 2.dp.toPx(), lz - 0.5.dp.toPx()),
                                            size = Size(layout.size.width + 4.dp.toPx(), layout.size.height + 1.dp.toPx()),
                                        )
                                        drawText(layout, topLeft = Offset(lx, lz))
                                    }
                                }

                                // 4. Pulsing crimson objective beacon
                                val gx = ox + (mission.targetX / HospitalMap.CELL) * cellPx
                                val gz = oz + (mission.targetZ / HospitalMap.CELL) * cellPx
                                drawCircle(
                                    color = goalColor.copy(alpha = (1f - goalPulse) * 0.52f),
                                    radius = cellPx * (0.7f + goalPulse * 1.65f),
                                    center = Offset(gx, gz),
                                    style = Stroke(width = 1.4.dp.toPx()),
                                )
                                drawCircle(goalColor.copy(alpha = 0.22f), radius = cellPx * 1.0f, center = Offset(gx, gz))
                                drawCircle(goalColor, radius = cellPx * 0.45f, center = Offset(gx, gz))

                                // 5. Player flashlight vision cone + crisp directional arrow
                                val px = ox + (hud.playerX / HospitalMap.CELL) * cellPx
                                val pz = oz + (hud.playerZ / HospitalMap.CELL) * cellPx
                                val fx = sin(hud.playerYaw)
                                val fz = -cos(hud.playerYaw)
                                val rx = cos(hud.playerYaw)
                                val rz = sin(hud.playerYaw)

                                val coneLen = cellPx * 3.8f
                                val coneHalf = cellPx * 1.45f
                                val conePath = Path().apply {
                                    moveTo(px, pz)
                                    lineTo(px + fx * coneLen + rx * coneHalf, pz + fz * coneLen + rz * coneHalf)
                                    lineTo(px + fx * coneLen - rx * coneHalf, pz + fz * coneLen - rz * coneHalf)
                                    close()
                                }
                                drawPath(
                                    path = conePath,
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFFF3E7C9).copy(alpha = if (hud.flashlightOn) 0.34f else 0.14f), Color.Transparent),
                                        center = Offset(px, pz),
                                        radius = coneLen,
                                    ),
                                )

                                val r = cellPx * 0.72f
                                val arrow = Path().apply {
                                    moveTo(px + fx * r, pz + fz * r)
                                    lineTo(px - fx * r * 0.55f + rx * r * 0.55f, pz - fz * r * 0.55f + rz * r * 0.55f)
                                    lineTo(px - fx * r * 0.20f, pz - fz * r * 0.20f)
                                    lineTo(px - fx * r * 0.55f - rx * r * 0.55f, pz - fz * r * 0.55f - rz * r * 0.55f)
                                    close()
                                }
                                drawPath(arrow, color = playerColor)

                                // 6. Minimalist compass rose (U = Utara) top-right corner of blueprint
                                val cx = size.width - 18.dp.toPx()
                                val cy = 18.dp.toPx()
                                drawCircle(compassColor.copy(alpha = 0.25f), radius = 11.dp.toPx(), center = Offset(cx, cy), style = Stroke(1.dp.toPx()))
                                val northLabel = textMeasurer.measure("U", compassLabelStyle.copy(color = Color(0xFFE5D8C1)))
                                drawText(
                                    northLabel,
                                    topLeft = Offset(cx - northLabel.size.width * 0.5f, cy - northLabel.size.height * 0.5f),
                                )
                            }
                        }
                    }

                    // Right pane: sector info, active mission, legend, exploration stats
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(0.88f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.map_sector_label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                            Text(hud.areaName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }

                        Surface(
                            color = GlassSlate.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.60f)),
                            shape = tacticalShape(9.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${stringResource(R.string.map_mission_label)} • ${stringResource(R.string.hud_mission_format, mission.index)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (hud.objectiveDistanceMeters > 0) {
                                        Text(
                                            text = stringResource(R.string.hud_distance_format, hud.objectiveDistanceMeters),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                        )
                                    }
                                }
                                Text(mission.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = MaterialTheme.colorScheme.onSurface)
                                Text(mission.directive, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                        Text(stringResource(R.string.map_legend_title), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                LegendDot(playerColor, stringResource(R.string.map_legend_you), modifier = Modifier.weight(1f))
                                LegendDot(goalColor, stringResource(R.string.map_legend_goal), outlineOnly = true, modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                LegendDot(lockedColor, stringResource(R.string.map_legend_locked), modifier = Modifier.weight(1f))
                                LegendDot(unlockedColor, stringResource(R.string.map_legend_unlocked), modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                LegendDot(MaterialTheme.colorScheme.tertiary, stringResource(R.string.map_legend_visited), modifier = Modifier.weight(1f))
                                LegendDot(MaterialTheme.colorScheme.outlineVariant, stringResource(R.string.map_legend_unvisited), modifier = Modifier.weight(1f))
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                        Text(stringResource(R.string.map_progress_title), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.map_stat_sectors, hud.visitedAreas.size, AreaId.entries.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.map_stat_files, hud.readDocuments.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.map_stat_tapes, hud.playedTapes.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(if (hud.hasBlackbox) R.string.map_blackbox_found else R.string.map_blackbox_missing),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hud.hasBlackbox) BioGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
    outlineOnly: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .then(
                    if (outlineOnly) Modifier.border(1.5.dp, color, CircleShape)
                    else Modifier.background(color, CircleShape),
                ),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun OverlayBackdrop(
    @Suppress("UNUSED_PARAMETER") onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian.copy(alpha = 0.80f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .displayCutoutPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        content()
    }
}

@Composable
fun OverlayHeader(
    title: String,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(20.dp)
                    .background(MaterialTheme.colorScheme.primary),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 19.sp, lineHeight = 24.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onClose, modifier = Modifier.testTag("overlay_close_button")) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.cd_close),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
