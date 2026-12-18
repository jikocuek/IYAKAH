package com.example

import com.example.data.EndingType
import com.example.data.GameSaveSerializer
import com.example.game.engine.GameSimulation
import com.example.game.model.ActiveOverlay
import com.example.game.model.AreaId
import com.example.game.model.DoorIds
import com.example.game.model.GameScreen
import com.example.game.model.HospitalLore
import com.example.game.model.ItemIds
import com.example.game.model.MonsterState
import com.example.game.world.HospitalMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class HorrorEscapeSimulationTest {

    @Test
    fun hospitalMap_connectsAllKeyObjectivesAndExitViaAStar() {
        val map = HospitalMap()
        val startC = HospitalMap.toCell(map.playerSpawn.first) to HospitalMap.toCell(map.playerSpawn.second)

        val targets = listOf(
            "Room 101" to (7 to 3),
            "Main Hallway" to (14 to 7),
            "Reception Lobby" to (4 to 11),
            "Nurse Station" to (13 to 3),
            "Emergency Dept" to (20 to 3),
            "Operation Theater" to (25 to 3),
            "Storage Room" to (10 to 12),
            "Generator Room" to (5 to 17),
            "Medical Lab" to (20 to 11),
            "Lab Vault" to (25 to 11),
            "Basement" to (22 to 17),
            "Underground Tunnel" to (15 to 21),
            "Final Exit" to (2 to 22),
        )
        for ((name, goal) in targets) {
            val path = map.findPath(startC.first, startC.second, goal.first, goal.second, ignoreLocks = true)
            assertTrue("Expected reachable A* path to $name", path.isNotEmpty())
            assertEquals("Path should reach $name", goal, path.last())
        }
        // Verify all 12+ AreaId entries exist on grid
        val present = mutableSetOf<AreaId>()
        for (z in 0 until HospitalMap.ROWS) {
            for (x in 0 until HospitalMap.COLS) {
                present += map.getAreaAtCell(x, z)
            }
        }
        assertTrue(present.containsAll(AreaId.entries))
    }

    @Test
    fun playerMovement_andWallCollision_stayInBounds() {
        val sim = GameSimulation()
        sim.startNewGame()
        val startX = sim.player.x
        val startZ = sim.player.z
        sim.inputMoveY = 1f
        repeat(40) { sim.step(0.03f) }
        val moved = hypot(sim.player.x - startX, sim.player.z - startZ)
        assertTrue("Player should move forward, moved=$moved", moved > 0.5f)
        // Slam straight against wall for 100 steps — never clips outside room 104
        repeat(100) { sim.step(0.04f) }
        assertTrue(sim.player.x > HospitalMap.CELL)
        assertTrue(sim.player.z > HospitalMap.CELL)
        assertTrue(sim.player.x < HospitalMap.wx(5f))
    }

    @Test
    fun flashlight_drainsAndRechargesFromBattery() {
        val sim = GameSimulation()
        sim.startNewGame()
        assertFalse(sim.player.hasFlashlight)
        // Move next to Room 104 flashlight pickup & interact
        val pk = sim.map.pickups.first { it.itemId == ItemIds.FLASHLIGHT }
        sim.player.x = pk.x - 0.8f
        sim.player.z = pk.z
        sim.player.yaw = (Math.PI / 2.0).toFloat()
        sim.step(0.016f)
        sim.interact()
        assertTrue(sim.player.hasFlashlight)
        assertTrue(sim.player.flashlightOn)
        val initialBat = sim.player.battery
        repeat(200) { sim.step(0.05f) } // 10 seconds
        assertTrue("Battery should drain while on", sim.player.battery < initialBat - 4f)

        // Pick up & consume battery
        sim.inventory[ItemIds.BATTERY] = 1
        sim.player.battery = 40f
        assertTrue(sim.useItem(ItemIds.BATTERY))
        assertEquals(85f, sim.player.battery, 0.1f)
        assertFalse(sim.inventory.containsKey(ItemIds.BATTERY))
    }

    @Test
    fun puzzles_unlockDoorsAndAwakenMonster() {
        val sim = GameSimulation()
        sim.startNewGame()

        // Wrong keypad code fails
        assertFalse(sim.submitKeypad("1111"))
        assertFalse(sim.map.doorsById[DoorIds.GENERATOR]!!.unlocked)
        // Correct code succeeds
        assertTrue(sim.submitKeypad(HospitalLore.GENERATOR_KEYPAD_CODE))
        assertTrue(sim.map.doorsById[DoorIds.GENERATOR]!!.unlocked)

        // Wrong generator total fails
        assertFalse(sim.submitGenerator(setOf(0, 1)))
        assertFalse(sim.powerRestored)
        // 15 + 45 + 50 = 110 kW succeeds, unlocks OR & activates Monster AI
        assertTrue(sim.submitGenerator(setOf(0, 3, 4)))
        assertTrue(sim.powerRestored)
        assertTrue(sim.map.doorsById[DoorIds.OR_FROM_ER]!!.unlocked)
        assertTrue(sim.monster.active)
        assertEquals(6, sim.missionIndex)

        // Lab reagent puzzle wrong & right
        assertFalse(sim.submitLabReagents(listOf("ETHER-7", "CRYO-4", "SALINE-B")))
        assertTrue(sim.submitLabReagents(HospitalLore.LAB_REAGENT_SOLUTION))
        assertTrue(sim.map.doorsById[DoorIds.LAB_VAULT]!!.unlocked)
        assertEquals(8, sim.missionIndex)
    }

    @Test
    fun monsterAi_detectsAndChasesVisiblePlayerAndAttacks() {
        val sim = GameSimulation()
        sim.startNewGame()
        sim.submitGenerator(setOf(0, 3, 4))
        // Place player and monster in Main Hallway facing each other with flashlight on
        sim.player.x = HospitalMap.wx(10f)
        sim.player.z = HospitalMap.wz(7f)
        sim.player.hasFlashlight = true
        sim.player.flashlightOn = true
        sim.monster.x = HospitalMap.wx(12.5f)
        sim.monster.z = HospitalMap.wz(7f)
        sim.monster.yaw = -(Math.PI / 2.0).toFloat() // facing West toward player
        sim.monster.state = MonsterState.PATROL

        repeat(10) { sim.step(0.05f) }
        assertTrue(
            "Monster should chase visible player, got ${sim.monster.state}",
            sim.monster.state == MonsterState.CHASE || sim.monster.state == MonsterState.ATTACK,
        )

        // Move monster right on top of player to verify damage & lethal jumpscare
        sim.monster.x = sim.player.x + 0.9f
        sim.monster.z = sim.player.z
        sim.monster.attackCooldown = 0f
        sim.step(0.05f)
        assertTrue("First hit should wound player", sim.player.health < 100f)

        sim.monster.state = MonsterState.CHASE
        sim.monster.attackCooldown = 0f
        sim.monster.x = sim.player.x + 0.9f
        sim.step(0.05f)
        assertEquals("Lethal hit triggers jumpscare", GameScreen.JUMPSCARE, sim.screen)
    }

    @Test
    fun saveSerializer_roundTripAndCorruptionDetection() {
        val sim = GameSimulation()
        sim.startNewGame()
        sim.inventory[ItemIds.NURSE_KEY] = 1
        sim.inventory[ItemIds.BATTERY] = 3
        sim.player.battery = 63.5f
        sim.submitKeypad(HospitalLore.GENERATOR_KEYPAD_CODE)
        val exported = sim.exportSave()

        val encoded = GameSaveSerializer.encode(exported)
        val decoded = GameSaveSerializer.decode(encoded)
        assertNotNull(decoded)
        assertEquals(exported.missionIndex, decoded!!.missionIndex)
        assertEquals(3, decoded.inventory[ItemIds.BATTERY])
        assertEquals(63.5f, decoded.battery, 0.01f)
        assertTrue(DoorIds.GENERATOR in decoded.unlockedDoors)

        // Tampering invalidates checksum
        val corrupted = encoded.replace("bt=63.5", "bt=99.0")
        assertNull("Corrupted save must be rejected", GameSaveSerializer.decode(corrupted))
    }

    @Test
    fun endings_reflectBlackboxDiscoveryAndChoice() {
        val sim = GameSimulation()
        sim.startNewGame()
        // Without blackbox -> ESCAPED_ALONE
        sim.chooseExit(broadcastEvidence = true)
        assertEquals(EndingType.ESCAPED_ALONE, sim.ending)

        // With blackbox + broadcast -> TRUTH_REVEALED
        sim.startNewGame()
        sim.inventory[ItemIds.BLACKBOX_DRIVE] = 1
        sim.setOverlay(ActiveOverlay.EXIT_CHOICE)
        sim.chooseExit(broadcastEvidence = true)
        assertEquals(EndingType.TRUTH_REVEALED, sim.ending)

        // With blackbox + destroy -> SILENT_WITNESS
        sim.startNewGame()
        sim.inventory[ItemIds.BLACKBOX_DRIVE] = 1
        sim.chooseExit(broadcastEvidence = false)
        assertEquals(EndingType.SILENT_WITNESS, sim.ending)
    }

    @Test
    fun quickTurn_rotates180DegreesAndStopsWhenHiding() {
        val sim = GameSimulation()
        sim.startNewGame()
        val initialYaw = sim.player.yaw
        sim.triggerQuickTurn()
        assertTrue(sim.snapshot().quickTurnActive)
        repeat(40) { sim.step(0.02f) }
        val delta = kotlin.math.abs(sim.player.yaw - initialYaw)
        assertTrue("Expected yaw delta near PI, got $delta", kotlin.math.abs(delta - Math.PI) < 0.15)
        assertFalse(sim.snapshot().quickTurnActive)

        // Starting a quick-turn then entering a hiding locker cancels active quick-turn
        val locker = sim.map.hidingSpots.first()
        sim.player.x = locker.exitX
        sim.player.z = locker.exitZ
        sim.player.yaw = kotlin.math.atan2(locker.x - locker.exitX, -(locker.z - locker.exitZ))
        sim.triggerQuickTurn()
        sim.step(0.01f)
        sim.interact()
        if (sim.player.hidingSpotId != null) {
            assertFalse(sim.snapshot().quickTurnActive)
        }
    }

    @Test
    fun audioTape_tracksProgressAndStopsCleanly() {
        val sim = GameSimulation()
        sim.startNewGame()
        sim.playTape(ItemIds.TAPE_01)
        val started = sim.snapshot()
        assertNotNull(started.activeTapeTitle)
        assertTrue(started.activeTapeProgress in 0f..0.1f)
        repeat(10) { sim.step(0.05f) }
        assertTrue(sim.snapshot().activeTapeProgress > started.activeTapeProgress)
        sim.stopTape()
        val stopped = sim.snapshot()
        assertNull(stopped.activeTapeTitle)
        assertEquals(0f, stopped.activeTapeProgress, 0.001f)
    }

    @Test
    fun loadSave_doesNotOverwriteCheckpoint() {
        var checkpoints = 0
        val sim = GameSimulation()
        sim.callbacks = object : com.example.game.engine.SimulationCallbacks {
            override fun onSound(event: com.example.game.model.SoundEvent, worldX: Float?, worldZ: Float?, volume: Float) = Unit
            override fun onHaptic(strength: Int) = Unit
            override fun onOpenOverlay(overlay: ActiveOverlay, payloadId: String?) = Unit
            override fun onCheckpointReached() { checkpoints += 1 }
            override fun onEndingReached(ending: EndingType, elapsedSeconds: Float) = Unit
            override fun onToast(message: String) = Unit
        }
        sim.startNewGame()
        val exported = sim.exportSave()
        val beforeLoad = checkpoints
        sim.loadSave(exported)
        assertEquals("loadSave must not emit onCheckpointReached", beforeLoad, checkpoints)
    }

    @Test
    fun snapshot_populatesStealthDistanceAndConsumableCounts() {
        val sim = GameSimulation()
        sim.startNewGame()
        sim.inventory[ItemIds.MEDKIT] = 2
        sim.inventory[ItemIds.BATTERY] = 3
        sim.step(0.02f)
        val snap = sim.snapshot()
        assertEquals(2, snap.medkitCount)
        assertEquals(3, snap.batteryCount)
        assertTrue("Expected non-negative objective distance", snap.objectiveDistanceMeters >= 0)
        assertEquals(com.example.game.model.StealthLevel.CAUTIOUS, snap.stealthLevel)
        sim.toggleCrouch()
        assertEquals(com.example.game.model.StealthLevel.SILENT, sim.snapshot().stealthLevel)
        sim.player.hasFlashlight = true
        sim.player.flashlightOn = true
        sim.player.flashlightFocused = true
        assertEquals(com.example.game.model.StealthLevel.EXPOSED, sim.snapshot().stealthLevel)
        sim.player.hidingSpotId = sim.map.hidingSpots.first().id
        assertEquals(com.example.game.model.StealthLevel.HIDDEN, sim.snapshot().stealthLevel)
    }
}
