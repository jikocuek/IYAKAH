package com.example.data

const val SAVE_SCHEMA_VERSION = 1

enum class EndingType(val id: String) {
    TRUTH_REVEALED("truth"),
    SILENT_WITNESS("coverup"),
    ESCAPED_ALONE("alone");

    companion object {
        fun fromId(id: String): EndingType = entries.firstOrNull { it.id == id } ?: ESCAPED_ALONE
    }
}

data class GameSaveData(
    val version: Int = SAVE_SCHEMA_VERSION,
    val savedAtEpochMs: Long = 0L,
    val elapsedSeconds: Float = 0f,
    val missionIndex: Int = 1,
    val areaName: String = "Patient Room 104",
    val playerX: Float = 6.5f,
    val playerZ: Float = 6.5f,
    val playerYaw: Float = 0f,
    val playerPitch: Float = 0f,
    val health: Float = 100f,
    val stamina: Float = 100f,
    val hasFlashlight: Boolean = false,
    val flashlightOn: Boolean = false,
    val flashlightFocused: Boolean = false,
    val battery: Float = 100f,
    val crouching: Boolean = false,
    val powerRestored: Boolean = false,
    val generatorSolved: Boolean = false,
    val keypadSolved: Boolean = false,
    val labPuzzleSolved: Boolean = false,
    val monsterActive: Boolean = false,
    val monsterX: Float = 65f,
    val monsterZ: Float = 6.5f,
    val monsterState: String = "IDLE",
    val inventory: Map<String, Int> = emptyMap(),
    val collectedPickups: Set<String> = emptySet(),
    val unlockedDoors: Set<String> = emptySet(),
    val openDoors: Set<String> = emptySet(),
    val readDocuments: Set<String> = emptySet(),
    val playedTapes: Set<String> = emptySet(),
    val triggeredEvents: Set<String> = emptySet(),
    val visitedAreas: Set<String> = emptySet(),
)

/**
 * Pure-Kotlin versioned key-value serializer with FNV-1a integrity checksum
 * so save data is validated reliably across app runs and JVM unit tests.
 */
object GameSaveSerializer {

    private const val CHECKSUM_PREFIX = "chk="

    fun encode(data: GameSaveData): String {
        val body = buildString {
            line("v", data.version.toString())
            line("ts", data.savedAtEpochMs.toString())
            line("el", data.elapsedSeconds.toString())
            line("m", data.missionIndex.toString())
            line("ar", escape(data.areaName))
            line("px", data.playerX.toString())
            line("pz", data.playerZ.toString())
            line("py", data.playerYaw.toString())
            line("pp", data.playerPitch.toString())
            line("hp", data.health.toString())
            line("st", data.stamina.toString())
            line("hf", if (data.hasFlashlight) "1" else "0")
            line("fo", if (data.flashlightOn) "1" else "0")
            line("ff", if (data.flashlightFocused) "1" else "0")
            line("bt", data.battery.toString())
            line("cr", if (data.crouching) "1" else "0")
            line("pw", if (data.powerRestored) "1" else "0")
            line("gs", if (data.generatorSolved) "1" else "0")
            line("ks", if (data.keypadSolved) "1" else "0")
            line("ls", if (data.labPuzzleSolved) "1" else "0")
            line("ma", if (data.monsterActive) "1" else "0")
            line("mx", data.monsterX.toString())
            line("mz", data.monsterZ.toString())
            line("ms", escape(data.monsterState))
            line("inv", data.inventory.entries.sortedBy { it.key }.joinToString(",") { "${escape(it.key)}:${it.value}" })
            line("pk", data.collectedPickups.sorted().joinToString(",") { escape(it) })
            line("ud", data.unlockedDoors.sorted().joinToString(",") { escape(it) })
            line("od", data.openDoors.sorted().joinToString(",") { escape(it) })
            line("rd", data.readDocuments.sorted().joinToString(",") { escape(it) })
            line("pt", data.playedTapes.sorted().joinToString(",") { escape(it) })
            line("ev", data.triggeredEvents.sorted().joinToString(",") { escape(it) })
            line("va", data.visitedAreas.sorted().joinToString(",") { escape(it) })
        }
        val hash = fnv1a32(body).toString(16).padStart(8, '0')
        return "$body$CHECKSUM_PREFIX$hash"
    }

    fun decode(raw: String): GameSaveData? {
        if (raw.isBlank()) return null
        val idx = raw.lastIndexOf(CHECKSUM_PREFIX)
        if (idx <= 0) return null
        val body = raw.substring(0, idx)
        val expectedHash = raw.substring(idx + CHECKSUM_PREFIX.length).trim()
        val actualHash = fnv1a32(body).toString(16).padStart(8, '0')
        if (expectedHash != actualHash) return null

        val map = mutableMapOf<String, String>()
        for (entry in body.split('\n')) {
            if (entry.isBlank()) continue
            val eq = entry.indexOf('=')
            if (eq <= 0) continue
            map[entry.substring(0, eq)] = entry.substring(eq + 1)
        }

        val version = map["v"]?.toIntOrNull() ?: return null
        if (version !in 1..SAVE_SCHEMA_VERSION) return null
        val mission = (map["m"]?.toIntOrNull() ?: return null).coerceIn(1, 12)
        val px = map["px"]?.toFloatOrNull()?.takeIf { it.isFinite() } ?: return null
        val pz = map["pz"]?.toFloatOrNull()?.takeIf { it.isFinite() } ?: return null

        return GameSaveData(
            version = version,
            savedAtEpochMs = map["ts"]?.toLongOrNull() ?: 0L,
            elapsedSeconds = (map["el"]?.toFloatOrNull() ?: 0f).coerceAtLeast(0f),
            missionIndex = mission,
            areaName = unescape(map["ar"].orEmpty()).ifBlank { "Patient Room 104" },
            playerX = px,
            playerZ = pz,
            playerYaw = map["py"]?.toFloatOrNull()?.takeIf { it.isFinite() } ?: 0f,
            playerPitch = (map["pp"]?.toFloatOrNull() ?: 0f).coerceIn(-1.2f, 1.2f),
            health = (map["hp"]?.toFloatOrNull() ?: 100f).coerceIn(1f, 100f),
            stamina = (map["st"]?.toFloatOrNull() ?: 100f).coerceIn(0f, 100f),
            hasFlashlight = map["hf"] == "1",
            flashlightOn = map["fo"] == "1",
            flashlightFocused = map["ff"] == "1",
            battery = (map["bt"]?.toFloatOrNull() ?: 100f).coerceIn(0f, 100f),
            crouching = map["cr"] == "1",
            powerRestored = map["pw"] == "1",
            generatorSolved = map["gs"] == "1",
            keypadSolved = map["ks"] == "1",
            labPuzzleSolved = map["ls"] == "1",
            monsterActive = map["ma"] == "1",
            monsterX = map["mx"]?.toFloatOrNull()?.takeIf { it.isFinite() } ?: 65f,
            monsterZ = map["mz"]?.toFloatOrNull()?.takeIf { it.isFinite() } ?: 6.5f,
            monsterState = unescape(map["ms"] ?: "IDLE"),
            inventory = parseIntMap(map["inv"].orEmpty()),
            collectedPickups = parseSet(map["pk"].orEmpty()),
            unlockedDoors = parseSet(map["ud"].orEmpty()),
            openDoors = parseSet(map["od"].orEmpty()),
            readDocuments = parseSet(map["rd"].orEmpty()),
            playedTapes = parseSet(map["pt"].orEmpty()),
            triggeredEvents = parseSet(map["ev"].orEmpty()),
            visitedAreas = parseSet(map["va"].orEmpty()),
        )
    }

    private fun StringBuilder.line(key: String, value: String) {
        append(key).append('=').append(value).append('\n')
    }

    private fun escape(s: String): String =
        s.replace("%", "%25").replace("\n", "%0A").replace(",", "%2C").replace(":", "%3A").replace("=", "%3D")

    private fun unescape(s: String): String =
        s.replace("%3D", "=").replace("%3A", ":").replace("%2C", ",").replace("%0A", "\n").replace("%25", "%")

    private fun parseSet(raw: String): Set<String> =
        if (raw.isBlank()) emptySet() else raw.split(',').filter { it.isNotEmpty() }.map { unescape(it) }.toSet()

    private fun parseIntMap(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        val result = mutableMapOf<String, Int>()
        for (pair in raw.split(',')) {
            val sep = pair.lastIndexOf(':')
            if (sep <= 0) continue
            val k = unescape(pair.substring(0, sep))
            val v = pair.substring(sep + 1).toIntOrNull() ?: continue
            if (v > 0) result[k] = v
        }
        return result
    }

    private fun fnv1a32(input: String): Long {
        var hash = 0x811c9dc5L
        for (ch in input) {
            hash = hash xor (ch.code.toLong() and 0xFFL)
            hash = (hash * 0x01000193L) and 0xFFFFFFFFL
        }
        return hash
    }
}
